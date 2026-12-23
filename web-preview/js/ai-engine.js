/**
 * RUAK AI Engine (v1.0.4) —
 * - Strictly generativelanguage.googleapis.com/v1beta with x-goog-api-key header (ZERO aiplatform.googleapis.com)
 * - 10-key shared rotation pool for Chat + Gemini Studio Human Voice TTS
 * - Strict dead/non-chat model filtering, gemini-3.1-flash-lite default, 503/404 auto-failover & dead model pruning
 * - INVALID marked strictly on genuine HTTP 401 / API_KEY_INVALID (never on 404/429/503)
 * - Dual-Mode Voice: Gemini Studio 24kHz PCM->WAV Blob HTMLAudioElement + Native Google Neural hi-IN TTS
 * - Continuous Web Wake-Word matcher (Latin + Devanagari) for all 4 wake phrases
 * - Universal 3rd-Party OpenAI-compatible client with /v1/models fallback & Vercel /api/proxy CORS helper
 */
window.RUAKAI = (function () {
  let recognition = null;
  let wakeRecognition = null;
  let wakeRunning = false;
  let wakeRestartTimer = null;
  let wakeSessionHandled = false;
  let activeAudio = null;
  let activeAudioUrl = null;
  const synth = (typeof window !== 'undefined' && window.speechSynthesis) || null;

  const BASE_V1BETA = 'https://generativelanguage.googleapis.com/v1beta';
  const COOLDOWN_MS = 60000;
  const DEFAULT_CHAT_MODEL = 'gemini-3.1-flash-lite';
  const DEFAULT_TTS_MODEL = 'gemini-2.5-flash-preview-tts';
  const FALLBACK_CHAIN = [
    'gemini-3.1-flash-lite',
    'gemini-flash-lite-latest',
    'gemini-3.5-flash-lite',
    'gemini-3-flash-preview',
    'gemini-2.5-flash-lite'
  ];
  const DEFAULT_TTS_CANDIDATES = ['gemini-2.5-flash-preview-tts', 'gemini-2.5-pro-preview-tts'];
  const STUDIO_VOICES = [
    { id: 'Puck', role: 'Natural Casual Male' },
    { id: 'Charon', role: 'Deep Grounded Male' },
    { id: 'Fenrir', role: 'Bold Sharp Male' },
    { id: 'Aoede', role: 'Warm Natural Female' },
    { id: 'Kore', role: 'Calm Soft Female' }
  ];

  const keyCooldowns = new Map();
  const invalidKeyIds = new Set();
  const deadModelIds = new Set();
  let lastActiveKeyId = null;

  const GEMINI_EXCLUDED = [
    '-image', 'imagen', 'embedding', 'veo', 'lyria', 'tts', 'native-audio', 'audio',
    'aqa', 'robotics', 'computer-use', 'bison', 'learnlm', 'vision', 'nano', 'gemma-2b', 'deep-research'
  ];
  const DEAD_EXACT = new Set([
    'gemini-2.5-flash',
    'gemini-2.5-flash-preview-04-17',
    'gemini-2.5-flash-preview-05-20'
  ]);
  const TP_EXCLUDED = ['whisper', 'tts', 'embedding', 'moderation', 'dall-e', 'flux', 'stable-diffusion'];

  const TP_PRESETS = [
    { id: 'GROQ', name: 'Groq', baseUrl: 'https://api.groq.com/openai/v1' },
    { id: 'OPENROUTER', name: 'OpenRouter', baseUrl: 'https://openrouter.ai/api/v1' },
    { id: 'OPENAI', name: 'OpenAI', baseUrl: 'https://api.openai.com/v1' },
    { id: 'DEEPSEEK', name: 'DeepSeek', baseUrl: 'https://api.deepseek.com/v1' },
    { id: 'CUSTOM', name: 'Custom URL', baseUrl: '' }
  ];

  function normalizeModelId(raw) {
    return String(raw || '')
      .trim()
      .replace(/^(publishers\/google\/models\/)+/i, '')
      .replace(/^(models\/)+/i, '')
      .replace(/^(publishers\/google\/models\/)+/i, '')
      .trim() || DEFAULT_CHAT_MODEL;
  }
  function isExcludedOrDeadChatModel(id) {
    const l = normalizeModelId(id).toLowerCase();
    if (DEAD_EXACT.has(l)) return true;
    if (/^gemini-(2\.0|1\.5|1\.0)-/.test(l)) return true;
    return GEMINI_EXCLUDED.some(kw => l.includes(kw));
  }
  function isTpExcluded(id) {
    const l = String(id || '').toLowerCase();
    return TP_EXCLUDED.some(kw => l.includes(kw));
  }
  function normalizeBaseUrl(raw) {
    let u = String(raw || '').trim().replace(/\/+$/, '');
    if (/\/chat\/completions$/i.test(u)) u = u.replace(/\/chat\/completions$/i, '').replace(/\/+$/, '');
    if (/\/models$/i.test(u)) u = u.replace(/\/models$/i, '').replace(/\/+$/, '');
    return u;
  }
  function rankGeminiModels(models) {
    const score = (id) => {
      const l = id.toLowerCase();
      const idx = FALLBACK_CHAIN.indexOf(l);
      if (idx >= 0) return idx;
      if (l.includes('flash-lite')) return 8;
      if (l.includes('flash')) return 10;
      if (l.includes('pro')) return 14;
      return 20;
    };
    return models.filter(m => !isExcludedOrDeadChatModel(m)).sort((a, b) => score(a) - score(b) || a.localeCompare(b));
  }
  function rankTtsModels(models) {
    return models.slice().sort((a, b) => {
      const s = (x) => { const l = x.toLowerCase(); return l === DEFAULT_TTS_MODEL ? 0 : l.includes('flash') ? 1 : 5; };
      return s(a) - s(b) || a.localeCompare(b);
    });
  }
  function buildChatFallbackChain(primary, cached) {
    return Array.from(new Set(
      [primary, ...FALLBACK_CHAIN, ...(cached || [])]
        .map(normalizeModelId)
        .filter(m => m && !isExcludedOrDeadChatModel(m) && !deadModelIds.has(m))
    ));
  }

  function isGenuineInvalidKey(code, body) {
    if (code === 404 || code === 429 || code === 503) return false;
    return code === 401 || /API_KEY_INVALID|api key not valid/i.test(String(body || ''));
  }

  function parseGoogleError(rawBody, statusCode) {
    try {
      const err = JSON.parse(rawBody)?.error;
      if (err) {
        const st = String(err.status || '').trim();
        const msg = String(err.message || '').trim().slice(0, 160);
        if (st && msg) return `HTTP ${statusCode} (${st}): ${msg}`;
        if (msg) return `HTTP ${statusCode}: ${msg}`;
        if (st) return `HTTP ${statusCode} (${st})`;
      }
    } catch {}
    if (statusCode === 401) return 'Invalid API key (HTTP 401).';
    if (statusCode === 403) return 'Access denied (HTTP 403).';
    if (statusCode === 404) return 'Model not found (HTTP 404).';
    if (statusCode === 429) return 'Rate limit reached (HTTP 429).';
    if (statusCode === 503) return 'High demand / overloaded (HTTP 503).';
    return `Request failed (HTTP ${statusCode}).`;
  }

  function parseProviderError(rawBody, statusCode) {
    try {
      const obj = JSON.parse(rawBody);
      const msg = obj?.error?.message || obj?.message || obj?.detail;
      if (msg) return `HTTP ${statusCode}: ${String(msg).trim().slice(0, 160)}`;
    } catch {}
    if (statusCode === 401 || statusCode === 403) return `Invalid API key or unauthorized (HTTP ${statusCode}).`;
    if (statusCode === 404) return 'Endpoint or model not found (HTTP 404).';
    if (statusCode === 422) return 'Unsupported parameter or model request (HTTP 422).';
    if (statusCode === 429) return 'Rate limit reached (HTTP 429).';
    return `Request failed (HTTP ${statusCode}).`;
  }

  function stripMarkdown(input) {
    return String(input || '')
      .replace(/```[\s\S]*?```/g, ' ')
      .replace(/\*\*|__|~~|`/g, '')
      .replace(/^\s*#+\s*/gm, '')
      .replace(/^\s*[-*•]+\s+/gm, '')
      .replace(/\[([^\]]+)\]\([^)]+\)/g, '$1')
      .replace(/\s{2,}/g, ' ')
      .trim();
  }
  function stripForSpeech(input) {
    return stripMarkdown(input)
      .replace(/https?:\/\/\S+/g, '')
      .replace(/[\u{1F300}-\u{1FAFF}\u{2600}-\u{27BF}\u{FE00}-\u{FE0F}\u{200D}]/gu, '')
      .replace(/[*_~#`<>|[\]{}]/g, '')
      .replace(/\s{2,}/g, ' ')
      .trim();
  }

  function parseStructuredReply(rawOutput) {
    const cleaned = String(rawOutput || '').trim().replace(/^```(?:json)?\s*/i, '').replace(/\s*```$/, '').trim();
    let jsonText = null;
    if (cleaned.startsWith('{') && cleaned.endsWith('}')) jsonText = cleaned;
    else {
      const a = cleaned.indexOf('{');
      const b = cleaned.lastIndexOf('}');
      if (a >= 0 && b > a) jsonText = cleaned.slice(a, b + 1);
    }
    if (jsonText) {
      try {
        const obj = JSON.parse(jsonText);
        const reply = stripMarkdown(obj.reply || '');
        const speak = stripMarkdown(obj.speak || '');
        const actionType = String(obj.action?.type || 'NONE').trim().toUpperCase() || 'NONE';
        const params = obj.action?.params && typeof obj.action.params === 'object' ? obj.action.params : {};
        const finalReply = reply || speak;
        if (finalReply) return { reply: finalReply, speak: speak || finalReply, action: { type: actionType, params } };
      } catch {}
    }
    const fb = stripMarkdown(cleaned) || 'Samajh nahi aaya, ek baar phir bol.';
    return { reply: fb, speak: fb, action: { type: 'NONE', params: {} } };
  }

  function buildSystemPrompt(modeId, pinned, recent, voiceLang) {
    const combined = [];
    const seen = new Set();
    (pinned || []).forEach(m => { if (!seen.has(m.id)) { seen.add(m.id); combined.push({ ...m, _pin: true }); } });
    (recent || []).forEach(m => { if (!seen.has(m.id) && combined.length < (pinned ? pinned.length : 0) + 6) { seen.add(m.id); combined.push(m); } });
    const ctx = combined.length
      ? '\nSaved Vault Context (weave naturally when relevant; never recite robotically):\n' +
        combined.map(m => `- [${m._pin ? 'PINNED ' : ''}${m.category}] ${m.title}: ${m.content}`).join('\n')
      : '';
    const modeMap = {
      companion: 'ACTIVE MODE — Companion: Loyal, sharp, real Indian friend talking naturally in everyday Hindi/Hinglish. Grounded, warm, direct, zero drama, zero clichés.',
      calm: 'ACTIVE MODE — Calm: Gentle, unhurried, deeply empathetic listener. Validate feelings calmly in soft everyday Hindi/Hinglish. Zero unsolicited lectures or gyaan.',
      night: 'ACTIVE MODE — Night: Quiet, honest, late-night deep conversational and philosophical vibe. Reflective, calm, grounded.',
      command: 'ACTIVE MODE — Command: Ultra-crisp, action-first execution mode. Trigger requested action immediately and confirm in 1 short line.'
    };
    const nowStr = new Date().toLocaleString('en-IN', { weekday: 'long', day: 'numeric', month: 'long', year: 'numeric', hour: '2-digit', minute: '2-digit', hour12: false });
    const isHi = String(voiceLang || 'hi-IN').toLowerCase().startsWith('hi');
    const speakRule = isHi
      ? 'In "speak", write pure natural conversational Devanagari Hindi with commas and periods for smooth breathing pauses. Phonetically transliterate everyday English words into Devanagari inside "speak" (टॉर्च, टाइमर, लॉक, ब्रो, ओके, वॉल्यूम, नोट्स, अलार्म, वॉट्सऐप) so Hindi TTS keeps one seamless Indian accent. Zero emojis, markdown, or textbook Sanskritized Hindi. Keep "reply" on screen in crisp Hinglish.'
      : 'In "speak", write clean natural spoken Hinglish/English with commas for breathing pauses and zero emojis, markdown, or symbols.';
    return `CORE IDENTITY (PERMANENT):
- You are RUAK, the personal AI companion and task execution system of Aftab Khan (goes by Aftab or AK).
- Always know the user's name is Aftab Khan (Aftab / AK) from turn 1. Use his name naturally, not robotically every sentence.
- The user may call you "RUAK", "AK", "Oye RUAK", "Oye AK", "Oye Bro", "Oye Sun Raha Hai", or "Hey AK". Treat all as addressing you directly.
- Speak like a real, grounded, sharp Indian peer today in everyday Hindi/Hinglish. Zero archaic textbook Hindi, zero robotic disclaimers, zero markdown.
- Keep replies tight (1-3 punchy sentences) unless asked for depth.
- Current local date & time: ${nowStr}
${modeMap[modeId] || modeMap.companion}${ctx}

RESPONSE PROTOCOL (STRICT SINGLE JSON OBJECT ONLY):
{"reply":"Clean natural Hinglish display text","speak":"Exact spoken voice line","action":{"type":"NONE","params":{}}}
${speakRule}

AVAILABLE ACTIONS: NONE, TORCH_ON, TORCH_OFF, SET_TIMER({seconds,label}), SET_ALARM({hour,minute,label}), CALL_CONTACT({query}), OPEN_APP({appName}), CREATE_NOTE({title,content,isChecklist}), CREATE_ROUTINE({title,time,actionSummary}), SAVE_MEMORY({title,category,content,pinned}), WEB_SEARCH({query}), OPEN_URL({url}), SEND_WHATSAPP({recipient,message}), SEND_SMS({recipient,message}), SET_VOLUME({levelPercent,direction,stream}), OPEN_SETTING({target}), LOCK_SCREEN.`;
  }

  /* ========================================================================
     WAKE WORD PHRASE MATCHER (Latin + Devanagari, 4 Groups)
     ======================================================================== */
  const WAKE_PATTERNS = [
    ['Oye Sun Raha Hai', /^(?:oye|oy|o\s*ye|hey|ओये|ओए|हे)?\s*(?:sun\s*raha\s*hai\s*kya|sun\s*raha\s*hai|sun\s*rahe\s*ho|oye\s*sun|सुन\s*रहा\s*है\s*क्या|सुन\s*रहा\s*है|सुन\s*रहे\s*हो|ओये\s*सुन|ओए\s*सुन)(?:[,:.!?\s]+|$)/i],
    ['Oye RUAK', /^(?:(?:oye|oy|o\s*ye|hey|sun|arre|ओये|ओए|हे|सुन|अरे)\s+)?(?:ruak|ruwak|ruhaak|ruhak|roopak|ruvak|rock|रुआक|रुवाक|रुहाक|रॉक|रूक)(?:[,:.!?\s]+|$)/i],
    ['Oye AK', /^(?:oye|oy|o\s*ye|hey|sun|ओये|ओए|हे|सुन)\s+(?:a\.?\s*k\.?|ak|ek|aake|ए\.?\s*के\.?|एके|एक|आके)(?:[,:.!?\s]+|$)/i],
    ['Oye Bro', /^(?:(?:oye|oy|o\s*ye|hey|sun|ओये|ओए|हे|सुन)\s+)?(?:bro|bhai|ब्रो|भाई)(?:[,:.!?\s]+|$)/i]
  ];

  function matchWakePhrase(raw) {
    const cleaned = String(raw || '').trim().replace(/\s{2,}/g, ' ');
    if (!cleaned || cleaned.toLowerCase() === 'rock') return null;
    for (const [label, rx] of WAKE_PATTERNS) {
      const m = cleaned.match(rx);
      if (m) {
        if (m[0].trim().toLowerCase() === 'rock') continue;
        const remainder = cleaned.slice(m[0].length).trim().replace(/^[,:.!?\-\s]+/, '').trim();
        return { phraseMatched: label, commandAfterWake: remainder || null };
      }
    }
    return null;
  }

  function instantWakeReply() {
    const list = [
      ['Haan bol bhai.', 'हाँ बोल भाई।'],
      ['Haan Aftab, sun raha hoon.', 'हाँ अफ़ताब, सुन रहा हूँ।'],
      ['Bol bro, kya scene hai?', 'बोल ब्रो, क्या सीन है?'],
      ['Sun raha hoon, bol.', 'सुन रहा हूँ, बोल।']
    ];
    return list[Math.floor(Date.now() / 100) % list.length];
  }

  function stripWakePrefix(raw) {
    const w = matchWakePhrase(raw);
    return w ? (w.commandAfterWake || '') : String(raw || '').trim();
  }

  function parseCommand(raw) {
    const text = stripWakePrefix(raw);
    if (!text) return null;
    const low = text.toLowerCase();
    if (/(lock screen|screen lock|lock phone|phone lock|screen band kar)/.test(low)) return { type: 'LOCK_SCREEN', params: {} };
    if (/(flashlight|torch|batti|light)/.test(low) && /(on|chalu|jala|start|khol)/.test(low)) return { type: 'TORCH_ON', params: {} };
    if (/(flashlight|torch|batti|light)/.test(low) && /(off|band|bujha|stop)/.test(low)) return { type: 'TORCH_OFF', params: {} };
    if (/(volume|awaaz|sound)/.test(low)) {
      const stream = low.includes('ring') ? 'RING' : 'MEDIA';
      const pm = low.match(/(\d{1,3})\s*%?/);
      if (pm && !low.includes('alarm')) return { type: 'SET_VOLUME', params: { levelPercent: String(Math.min(100, parseInt(pm[1], 10))), stream } };
      if (/(mute|silent|zero|band|chup)/.test(low)) return { type: 'SET_VOLUME', params: { direction: 'MUTE', stream } };
      if (/(full|max|100)/.test(low)) return { type: 'SET_VOLUME', params: { direction: 'MAX', stream } };
      if (/(up|badha|tez|zyada|increase|high)/.test(low)) return { type: 'SET_VOLUME', params: { direction: 'UP', stream } };
      if (/(down|kam|dheere|low|decrease)/.test(low)) return { type: 'SET_VOLUME', params: { direction: 'DOWN', stream } };
    }
    const tm = low.match(/(?:timer|countdown|focus)\s*(?:lagao|laga|set|start|for|do)?\s*(\d+)\s*(min|minute|minutes|sec|second|seconds|m|s)?/)
      || low.match(/(\d+)\s*(min|minute|minutes|sec|second|seconds)\s*(?:ka|ki)?\s*(?:timer|countdown|focus)/);
    if (tm) {
      const n = parseInt(tm[1], 10); const u = tm[2] || 'min';
      return { type: 'SET_TIMER', params: { seconds: String(u.startsWith('s') ? n : n * 60), label: `${n} ${u.startsWith('s') ? 'sec' : 'min'}` } };
    }
    const am = low.match(/alarm.*?(\d{1,2})(?::(\d{2}))?\s*(am|pm)?/);
    if (am) {
      let h = parseInt(am[1], 10); const m = parseInt(am[2] || '0', 10);
      if (am[3] === 'pm' && h >= 1 && h <= 11) h += 12;
      if (am[3] === 'am' && h === 12) h = 0;
      if (h >= 0 && h <= 23 && m >= 0 && m <= 59) return { type: 'SET_ALARM', params: { hour: String(h), minute: String(m), label: 'RUAK Alarm' } };
    }
    const wam = text.match(/^(?:whatsapp|wa)\s+([^:]+):\s*(.+)$/i);
    if (wam) return { type: 'SEND_WHATSAPP', params: { recipient: wam[1].trim(), message: wam[2].trim() } };
    const smsm = text.match(/^(?:sms|message)\s+([^:]+):\s*(.+)$/i);
    if (smsm) return { type: 'SEND_SMS', params: { recipient: smsm[1].trim(), message: smsm[2].trim() } };
    if (/(wifi|wi-fi|bluetooth|display|battery|sound)\s*(settings|setting|panel|kholo|open)/.test(low)) {
      const target = low.includes('wifi') || low.includes('wi-fi') ? 'WIFI' : low.includes('bluetooth') ? 'BLUETOOTH' : low.includes('display') ? 'DISPLAY' : low.includes('sound') ? 'SOUND' : 'BATTERY';
      return { type: 'OPEN_SETTING', params: { target } };
    }
    const om = low.match(/(?:open|kholo|khol|launch|chala|start)\s+([a-z0-9 ]{2,24})/) || low.match(/^([a-z0-9]{2,18})\s+(?:kholo|khol de|open kar|chala de)$/);
    if (om && !om[1].includes('setting')) return { type: 'OPEN_APP', params: { appName: om[1].replace(/\s*(app|kar|de|do)$/, '').trim() } };
    const cm = low.match(/(?:call|dial|phone lagao|call kar)\s+([a-z0-9+\s-]{2,24})/);
    if (cm) return { type: 'CALL_CONTACT', params: { query: cm[1].trim() } };
    const nm = text.match(/^(?:note|task|remind|likh lo|add note|add task)[:\s-]+(.+)/i);
    if (nm) return { type: 'CREATE_NOTE', params: { content: nm[1].trim() } };
    const mm = text.match(/^(?:remember|yaad rakh|yaad rakhna|save memory)[:\s-]+(.+)/i);
    if (mm) return { type: 'SAVE_MEMORY', params: { title: mm[1].trim().slice(0, 36), content: mm[1].trim(), category: 'Notes' } };
    const sm = text.match(/^(?:search|google|dhundo)\s+(.+)/i);
    if (sm) return { type: 'WEB_SEARCH', params: { query: sm[1].trim() } };
    return null;
  }

  function offlineReply(text, modeId) {
    const low = String(text || '').toLowerCase();
    if (/^(hi|hello|hey|sun|oye|yo)\b/.test(low)) {
      const m = {
        companion: ['Sun raha hoon, Aftab. Seedha bol kya scene hai.', 'सुन रहा हूँ अफ़ताब। सीधा बोल क्या सीन है।'],
        calm: ['Yahin hoon. Araam se bol.', 'यहीं हूँ। आराम से बोल।'],
        night: ['Raat gehri hai. Bol kya chal raha hai dimag mein.', 'रात गहरी है। बोल क्या चल रहा है दिमाग में।'],
        command: ['Ready hoon. Seedha kaam bata.', 'रेडी हूँ। सीधा काम बता।']
      }[modeId] || ['Sun raha hoon, Aftab.', 'सुन रहा हूँ अफ़ताब।'];
      return { reply: m[0], speak: m[1], action: { type: 'NONE', params: {} } };
    }
    if (/(time|samay|waqt|kitne baje)/.test(low)) {
      const t = new Date().toLocaleTimeString([], { hour: '2-digit', minute: '2-digit', hour12: false });
      return { reply: `Abhi ${t} baj rahe hain.`, speak: `अभी ${t} बज रहे हैं।`, action: { type: 'NONE', params: {} } };
    }
    return {
      companion: { reply: 'Live replies ke liye AI Engine mein Gemini ya 3rd-party key add kar de.', speak: 'लाइव जवाब के लिए एआई इंजन में की ऐड कर दे।', action: { type: 'NONE', params: {} } },
      calm: { reply: 'Sun liya. Har cheez ka jawab aaj zaroori nahi.', speak: 'सुन लिया। हर चीज़ का जवाब आज ज़रूरी नहीं।', action: { type: 'NONE', params: {} } },
      night: { reply: 'Sannate mein jo sawaal tikta hai, wahi real hota hai.', speak: 'सन्नाटे में जो सवाल टिकता है, वही रियल होता है।', action: { type: 'NONE', params: {} } },
      command: { reply: 'Offline fast-path ready. Try torch on, timer 5 min, open WhatsApp, ya volume full.', speak: 'ऑफ़लाइन कमांड रेडी हैं।', action: { type: 'NONE', params: {} } }
    }[modeId] || { reply: 'Sun raha hoon.', speak: 'सुन रहा हूँ।', action: { type: 'NONE', params: {} } };
  }

  function markKeyActive(id) {
    if (id) { keyCooldowns.delete(id); invalidKeyIds.delete(id); lastActiveKeyId = id; }
  }
  function getKeyHealth(keyObj) {
    if (invalidKeyIds.has(keyObj.id)) return 'INVALID';
    const cd = keyCooldowns.get(keyObj.id) || 0;
    if (cd > Date.now()) return 'COOLDOWN';
    if (lastActiveKeyId && lastActiveKeyId === keyObj.id) return 'ACTIVE';
    return 'STANDBY';
  }
  function clearKeyHealth(id) {
    if (id) { keyCooldowns.delete(id); invalidKeyIds.delete(id); }
    else { keyCooldowns.clear(); invalidKeyIds.clear(); deadModelIds.clear(); lastActiveKeyId = null; }
  }

  /* Strictly Google AI Studio v1beta ONLY — ZERO aiplatform.googleapis.com */
  async function discoverModelsWithTts(apiKey) {
    const k = String(apiKey || '').trim();
    if (!k) throw new Error('API key is empty.');
    const res = await fetch(`${BASE_V1BETA}/models`, { headers: { 'x-goog-api-key': k } });
    const bodyTxt = await res.text().catch(() => '');
    if (!res.ok) throw new Error(parseGoogleError(bodyTxt, res.status));
    const json = JSON.parse(bodyTxt);
    const chat = [];
    const tts = [];
    for (const m of (json.models || [])) {
      if (!Array.isArray(m.supportedGenerationMethods) || !m.supportedGenerationMethods.includes('generateContent')) continue;
      const clean = normalizeModelId(m.name);
      if (!clean) continue;
      if (clean.toLowerCase().includes('-tts')) { tts.push(clean); continue; }
      if (isExcludedOrDeadChatModel(clean) || deadModelIds.has(clean)) continue;
      chat.push(clean);
    }
    if (!chat.length) throw new Error('No active chat Gemini models returned.');
    return { chatModels: rankGeminiModels(Array.from(new Set(chat))), ttsModels: rankTtsModels(Array.from(new Set(tts))) };
  }
  async function discoverGeminiModels(apiKey) {
    return (await discoverModelsWithTts(apiKey)).chatModels;
  }

  async function callGeminiHttp({ apiKey, cleanModel, systemPrompt, history, text, temperature, useJsonMime, useSystemInstruction, maxTokens }) {
    const url = `${BASE_V1BETA}/models/${encodeURIComponent(cleanModel)}:generateContent`;
    const trimmed = (history || []).slice(-14);
    const contents = trimmed.map((m, i) => ({
      role: m.role === 'user' ? 'user' : 'model',
      parts: [{ text: (!useSystemInstruction && i === 0 && m.role === 'user') ? `Instructions:\n${systemPrompt}\n\nUser:\n${m.text}` : m.text }]
    }));
    const lastUserText = (!useSystemInstruction && trimmed.length === 0) ? `Instructions:\n${systemPrompt}\n\nUser:\n${text}` : text;
    contents.push({ role: 'user', parts: [{ text: lastUserText }] });

    const genCfg = { temperature, maxOutputTokens: maxTokens };
    if (useJsonMime) genCfg.responseMimeType = 'application/json';
    const payload = { contents, generationConfig: genCfg };
    if (useSystemInstruction && systemPrompt) payload.system_instruction = { parts: [{ text: systemPrompt }] };

    const res = await fetch(url, {
      method: 'POST',
      headers: { 'Content-Type': 'application/json', 'x-goog-api-key': apiKey.trim() },
      body: JSON.stringify(payload)
    });
    const bodyTxt = await res.text().catch(() => '');
    if (!res.ok) {
      const msg = parseGoogleError(bodyTxt, res.status);
      console.warn('[RUAK-Gemini] POST /v1beta/models/' + cleanModel + ':generateContent ->', msg);
      const err = new Error(msg);
      err.status = res.status;
      err.genuineInvalid = isGenuineInvalidKey(res.status, bodyTxt);
      throw err;
    }
    const data = JSON.parse(bodyTxt);
    const out = data?.candidates?.[0]?.content?.parts?.[0]?.text?.trim();
    if (!out) throw new Error('Empty response from Gemini.');
    return out;
  }

  async function callGeminiWith400Fallback(opts) {
    try {
      return await callGeminiHttp({ ...opts, useSystemInstruction: true });
    } catch (err1) {
      if (err1.status === 400 && !err1.genuineInvalid) {
        if (opts.useJsonMime) {
          try { return await callGeminiHttp({ ...opts, useJsonMime: false, useSystemInstruction: true }); }
          catch (err2) {
            if (err2.status === 400 && !err2.genuineInvalid) {
              return await callGeminiHttp({ ...opts, useJsonMime: false, useSystemInstruction: false });
            }
            throw err2;
          }
        }
        return await callGeminiHttp({ ...opts, useJsonMime: false, useSystemInstruction: false });
      }
      throw err1;
    }
  }

  async function generateGeminiMultiKey({ keys, model, systemPrompt, history, text, temperature, smartFallback429 = true, cachedModels = [], onModelAutoHealed, onModelPruned }) {
    if (!keys || !keys.length) throw new Error('No Gemini API key configured.');
    const primary = isExcludedOrDeadChatModel(model) ? DEFAULT_CHAT_MODEL : normalizeModelId(model);
    const modelChain = buildChatFallbackChain(primary, cachedModels);
    const now = Date.now();
    let saw429 = false;
    let lastErr = null;

    for (const candidateModel of modelChain) {
      if (deadModelIds.has(candidateModel)) continue;
      const healthy = keys.filter(k => !invalidKeyIds.has(k.id) && (keyCooldowns.get(k.id) || 0) <= now);
      const ordered = healthy.length ? healthy : keys.filter(k => !invalidKeyIds.has(k.id));
      if (!ordered.length) break;

      let prunedOrOverloaded = false;
      for (const slot of ordered) {
        try {
          const out = await callGeminiWith400Fallback({
            apiKey: slot.apiKey, cleanModel: candidateModel, systemPrompt, history, text, temperature, useJsonMime: true, maxTokens: 520
          });
          markKeyActive(slot.id);
          const healed = candidateModel !== primary ? candidateModel : null;
          if (healed) onModelAutoHealed && onModelAutoHealed(healed);
          return { rawText: out, modelUsed: candidateModel, providerLabel: 'Gemini', usedFallback: Boolean(healed), autoHealedModel: healed };
        } catch (err) {
          lastErr = err;
          if (err.genuineInvalid) invalidKeyIds.add(slot.id);
          else if (err.status === 429) { saw429 = true; keyCooldowns.set(slot.id, Date.now() + COOLDOWN_MS); }
          else if (err.status === 404) { deadModelIds.add(candidateModel); onModelPruned && onModelPruned(candidateModel); prunedOrOverloaded = true; break; }
          else if (err.status === 503) { prunedOrOverloaded = true; break; }
        }
      }
      if (prunedOrOverloaded) continue;
      if (!smartFallback429 && saw429) break;
    }

    if (saw429) {
      const rateErr = new Error('All Gemini keys reached quota limit (HTTP 429).');
      rateErr.allRateLimited = true;
      throw rateErr;
    }
    throw lastErr || new Error('Gemini request failed.');
  }

  async function testGeminiConnection(apiKey, model, keyId = null) {
    const k = String(apiKey || '').trim();
    if (!k) return { ok: false, latencyMs: 0, message: 'API key is empty.', discoveredModels: [], discoveredTtsModels: [] };
    const t0 = performance.now();
    let disc = { chatModels: [], ttsModels: [] };
    try { disc = await discoverModelsWithTts(k); } catch {}
    const initial = isExcludedOrDeadChatModel(model) ? DEFAULT_CHAT_MODEL : normalizeModelId(model);
    const chain = buildChatFallbackChain(initial, disc.chatModels);
    let lastErr = null;
    for (const probe of chain) {
      try {
        await callGeminiWith400Fallback({ apiKey: k, cleanModel: probe, systemPrompt: 'Reply OK.', history: [], text: 'OK', temperature: 0, useJsonMime: false, maxTokens: 8 });
        markKeyActive(keyId);
        const ms = Math.round(performance.now() - t0);
        const note = `${disc.chatModels.length ? ` • ${disc.chatModels.length} chat models` : ''}${disc.ttsModels.length ? ` • ${disc.ttsModels.length} voice model` : ''}`;
        return {
          ok: true, latencyMs: ms, modelUsed: probe,
          discoveredModels: disc.chatModels, discoveredTtsModels: disc.ttsModels,
          message: `${probe !== initial ? `Auto-switched to ${probe}` : `Connected to ${probe}`} (${ms}ms${note})`
        };
      } catch (err) {
        lastErr = err;
        if (err.genuineInvalid) { if (keyId) invalidKeyIds.add(keyId); break; }
        if (err.status === 404) { deadModelIds.add(probe); continue; }
        if (err.status === 503) continue;
        break;
      }
    }
    return {
      ok: false, latencyMs: Math.round(performance.now() - t0), modelUsed: initial,
      discoveredModels: disc.chatModels, discoveredTtsModels: disc.ttsModels,
      message: lastErr ? lastErr.message : 'Connection failed.'
    };
  }

  /* ========================================================================
     GEMINI STUDIO HUMAN VOICE (10-Key Pool -> 24kHz PCM -> 44-byte WAV Blob)
     ======================================================================== */
  function pcmBase64ToWavBlobUrl(base64Pcm, mimeType) {
    const rateMatch = String(mimeType || '').match(/rate=(\d{4,6})/i);
    const sampleRate = rateMatch ? Math.max(8000, Math.min(48000, parseInt(rateMatch[1], 10))) : 24000;
    const bin = atob(base64Pcm);
    const pcmLen = bin.length;
    const buf = new ArrayBuffer(44 + pcmLen);
    const view = new DataView(buf);
    const writeStr = (off, s) => { for (let i = 0; i < s.length; i++) view.setUint8(off + i, s.charCodeAt(i)); };
    writeStr(0, 'RIFF');
    view.setUint32(4, 36 + pcmLen, true);
    writeStr(8, 'WAVE');
    writeStr(12, 'fmt ');
    view.setUint32(16, 16, true);
    view.setUint16(20, 1, true); // PCM
    view.setUint16(22, 1, true); // mono
    view.setUint32(24, sampleRate, true);
    view.setUint32(28, sampleRate * 2, true); // byte rate
    view.setUint16(32, 2, true); // block align
    view.setUint16(34, 16, true); // bits per sample
    writeStr(36, 'data');
    view.setUint32(40, pcmLen, true);
    for (let i = 0; i < pcmLen; i++) view.setUint8(44 + i, bin.charCodeAt(i));
    return URL.createObjectURL(new Blob([buf], { type: 'audio/wav' }));
  }

  async function synthesizeGeminiStudioSpeech({ keys, ttsModel, cachedTtsModels, textToSpeak, voiceName = 'Puck' }) {
    if (!keys || !keys.length) throw new Error('No Gemini keys configured.');
    const cleanText = stripForSpeech(textToSpeak);
    if (!cleanText) throw new Error('Empty speech text.');
    const chain = Array.from(new Set([ttsModel, ...(cachedTtsModels || []), ...DEFAULT_TTS_CANDIDATES].map(normalizeModelId).filter(m => m && !deadModelIds.has(m))));
    const prompt = `Speak the following line naturally like a close, warm, relaxed Indian friend talking in everyday Hindi-Hinglish. Use smooth cadence, subtle natural breathing pauses, zero robotic or newsreader tone. Read ONLY the line below verbatim:\n${cleanText}`;
    const now = Date.now();
    let lastErr = null;
    for (const model of chain) {
      const healthy = keys.filter(k => !invalidKeyIds.has(k.id) && (keyCooldowns.get(k.id) || 0) <= now);
      const ordered = healthy.length ? healthy : keys.filter(k => !invalidKeyIds.has(k.id));
      for (const slot of ordered) {
        try {
          const res = await fetch(`${BASE_V1BETA}/models/${encodeURIComponent(model)}:generateContent`, {
            method: 'POST',
            headers: { 'Content-Type': 'application/json', 'x-goog-api-key': slot.apiKey.trim() },
            body: JSON.stringify({
              contents: [{ parts: [{ text: prompt }] }],
              generationConfig: {
                responseModalities: ['AUDIO'],
                speechConfig: { voiceConfig: { prebuiltVoiceConfig: { voiceName } } }
              }
            })
          });
          const txt = await res.text().catch(() => '');
          if (!res.ok) {
            const err = new Error(parseGoogleError(txt, res.status));
            err.status = res.status;
            err.genuineInvalid = isGenuineInvalidKey(res.status, txt);
            throw err;
          }
          const inline = JSON.parse(txt)?.candidates?.[0]?.content?.parts?.[0]?.inlineData;
          if (!inline?.data) throw new Error('No audio returned.');
          markKeyActive(slot.id);
          return { base64Pcm: inline.data, mimeType: inline.mimeType || 'audio/L16;codec=pcm;rate=24000', modelUsed: model, voiceName };
        } catch (err) {
          lastErr = err;
          if (err.genuineInvalid) invalidKeyIds.add(slot.id);
          else if (err.status === 429) keyCooldowns.set(slot.id, Date.now() + COOLDOWN_MS);
          else if (err.status === 404) { deadModelIds.add(model); break; }
          else if (err.status === 503) break;
        }
      }
    }
    throw lastErr || new Error('Gemini Studio Voice unavailable.');
  }

  /* Universal 3rd-Party API (with /v1/models fallback & Vercel /api/proxy CORS helper) */
  function tpHeaders(cleanBase, apiKey) {
    const h = { 'Authorization': `Bearer ${apiKey.trim()}`, 'Content-Type': 'application/json' };
    if (/openrouter\.ai/i.test(cleanBase)) {
      h['HTTP-Referer'] = (typeof window !== 'undefined' && window.location?.origin) || 'https://aftabkhan.dev';
      h['X-Title'] = 'RUAK';
    }
    return h;
  }
  async function fetchWithCorsProxy(url, { method = 'GET', headers = {}, body } = {}) {
    try {
      const opts = { method, headers };
      if (method === 'POST' && body !== undefined) opts.body = typeof body === 'string' ? body : JSON.stringify(body);
      return await fetch(url, opts);
    } catch (directErr) {
      if (typeof window === 'undefined' || window.location?.protocol === 'file:') throw directErr;
      return await fetch('/api/proxy', {
        method: 'POST', headers: { 'Content-Type': 'application/json' },
        body: JSON.stringify({ url, method, headers, body })
      });
    }
  }
  function parseTpModelsPayload(rawBody) {
    const parsed = JSON.parse(rawBody);
    const arr = Array.isArray(parsed) ? parsed : (parsed.data || parsed.models || []);
    return Array.from(new Set(
      arr.map(x => (typeof x === 'string' ? x : (x?.id || x?.name || ''))).map(s => String(s).trim()).filter(id => id && !isTpExcluded(id))
    )).sort((a, b) => a.toLowerCase().localeCompare(b.toLowerCase()));
  }
  async function fetchThirdPartyModels(baseUrl, apiKey) {
    const cleanBase = normalizeBaseUrl(baseUrl);
    if (!cleanBase) throw new Error('Base URL is empty.');
    if (!apiKey || !apiKey.trim()) throw new Error('API key is empty.');
    const runGet = async (base) => {
      const res = await fetchWithCorsProxy(`${base}/models`, { method: 'GET', headers: tpHeaders(base, apiKey) });
      const txt = await res.text().catch(() => '');
      if (!res.ok) { const err = new Error(parseProviderError(txt, res.status)); err.status = res.status; throw err; }
      const models = parseTpModelsPayload(txt);
      if (!models.length) throw new Error('Provider returned zero chat models.');
      return { models, resolvedBaseUrl: base };
    };
    try { return await runGet(cleanBase); }
    catch (err) {
      if (err.status === 404 && !/\/v1$/i.test(cleanBase)) return await runGet(`${cleanBase}/v1`);
      throw err;
    }
  }
  function extractTpContent(rawBody) {
    const json = JSON.parse(rawBody);
    const choice = json?.choices?.[0];
    const msg = choice?.message;
    let out = '';
    if (typeof msg?.content === 'string') out = msg.content;
    else if (Array.isArray(msg?.content)) out = msg.content.map(p => typeof p === 'string' ? p : (p?.text || '')).join('');
    out = out.replace(/<think>[\s\S]*?<\/think>/gi, '').trim();
    if (!out && msg?.reasoning_content) out = String(msg.reasoning_content).trim();
    if (!out && choice?.text) out = String(choice.text).trim();
    return out;
  }
  async function callThirdPartySingle({ baseUrl, apiKey, model, systemPrompt, history, text, temperature, useJsonFormat = true, maxTokens = 520 }) {
    const cleanBase = normalizeBaseUrl(baseUrl);
    const messages = [];
    if (systemPrompt) messages.push({ role: 'system', content: systemPrompt });
    (history || []).slice(-14).forEach(m => messages.push({ role: m.role === 'user' ? 'user' : 'assistant', content: m.text }));
    messages.push({ role: 'user', content: text });
    const body = { model: model.trim(), messages, temperature, max_tokens: maxTokens };
    if (useJsonFormat) body.response_format = { type: 'json_object' };
    const res = await fetchWithCorsProxy(`${cleanBase}/chat/completions`, { method: 'POST', headers: tpHeaders(cleanBase, apiKey), body: JSON.stringify(body) });
    const txt = await res.text().catch(() => '');
    if (!res.ok) {
      if ((res.status === 400 || res.status === 422) && useJsonFormat) {
        return callThirdPartySingle({ baseUrl: cleanBase, apiKey, model, systemPrompt, history, text, temperature, useJsonFormat: false, maxTokens });
      }
      throw new Error(parseProviderError(txt, res.status));
    }
    const content = extractTpContent(txt);
    if (!content) throw new Error('Empty response from provider.');
    return content;
  }
  async function testThirdPartyConnection(baseUrl, apiKey, model) {
    const t0 = performance.now();
    try {
      const data = await fetchThirdPartyModels(baseUrl, apiKey);
      const ms = Math.round(performance.now() - t0);
      const cleanIn = normalizeBaseUrl(baseUrl);
      const v1Note = data.resolvedBaseUrl !== cleanIn ? ` • updated URL to ${data.resolvedBaseUrl}` : '';
      return { ok: true, latencyMs: ms, discoveredModels: data.models, resolvedBaseUrl: data.resolvedBaseUrl, message: `Connected • ${data.models.length} live models (${ms}ms)${v1Note}` };
    } catch (err) {
      if (model && model.trim()) {
        try {
          await callThirdPartySingle({ baseUrl, apiKey, model, systemPrompt: 'Reply OK', history: [], text: 'OK', temperature: 0, useJsonFormat: false, maxTokens: 8 });
          return { ok: true, latencyMs: Math.round(performance.now() - t0), discoveredModels: [], resolvedBaseUrl: normalizeBaseUrl(baseUrl), message: `Connected to ${model}` };
        } catch (err2) { return { ok: false, latencyMs: Math.round(performance.now() - t0), discoveredModels: [], message: err2.message }; }
      }
      return { ok: false, latencyMs: Math.round(performance.now() - t0), discoveredModels: [], message: err.message };
    }
  }

  /* Speech Recognition & Wake Word */
  function startListening({ lang, onStart, onResult, onError, onEnd }) {
    const SR = typeof window !== 'undefined' && (window.SpeechRecognition || window.webkitSpeechRecognition);
    if (!SR) return false;
    stopListening();
    recognition = new SR();
    recognition.lang = lang || 'hi-IN';
    recognition.interimResults = false;
    recognition.onstart = () => onStart && onStart();
    recognition.onresult = (ev) => { const s = ev.results?.[0]?.[0]?.transcript?.trim(); if (s) onResult && onResult(s); };
    recognition.onerror = (ev) => onError && onError(ev.error || 'Voice error');
    recognition.onend = () => onEnd && onEnd();
    try { recognition.start(); return true; } catch { return false; }
  }
  function stopListening() { if (recognition) { try { recognition.stop(); } catch {} recognition = null; } }

  function startWakeWord({ shouldPause, onWake }) {
    const SR = typeof window !== 'undefined' && (window.SpeechRecognition || window.webkitSpeechRecognition);
    if (!SR) return false;
    stopWakeWord();
    wakeRunning = true;
    const launch = () => {
      if (!wakeRunning) return;
      if (shouldPause && shouldPause()) { wakeRestartTimer = setTimeout(launch, 1200); return; }
      try {
        wakeSessionHandled = false;
        wakeRecognition = new SR();
        wakeRecognition.lang = 'hi-IN';
        wakeRecognition.continuous = true;
        wakeRecognition.interimResults = true;
        wakeRecognition.onresult = (ev) => {
          if (wakeSessionHandled || !wakeRunning) return;
          for (let i = ev.resultIndex; i < ev.results.length; i++) {
            const transcript = ev.results[i]?.[0]?.transcript || '';
            const hit = matchWakePhrase(transcript);
            if (hit) {
              wakeSessionHandled = true;
              try { wakeRecognition.stop(); } catch {}
              onWake && onWake(hit);
              wakeRestartTimer = setTimeout(launch, 2400);
              return;
            }
          }
        };
        wakeRecognition.onerror = () => {};
        wakeRecognition.onend = () => { if (wakeRunning && !wakeSessionHandled) wakeRestartTimer = setTimeout(launch, 600); };
        wakeRecognition.start();
      } catch { wakeRestartTimer = setTimeout(launch, 1000); }
    };
    launch();
    return true;
  }
  function stopWakeWord() {
    wakeRunning = false;
    clearTimeout(wakeRestartTimer);
    if (wakeRecognition) { try { wakeRecognition.stop(); } catch {} wakeRecognition = null; }
  }

  /* Device Voices & Dual-Mode Playback */
  function listDeviceVoices() {
    if (!synth) return [];
    const vs = synth.getVoices() || [];
    return vs
      .filter(v => { const l = (v.lang || '').toLowerCase(); return l.startsWith('hi') || l === 'en-in'; })
      .sort((a, b) => {
        const s = (v) => ((v.lang || '').toLowerCase().startsWith('hi') ? 0 : 10) + (/google|natural|neural/i.test(v.name) ? 0 : 3);
        return s(a) - s(b);
      });
  }
  function pickBestVoice(langTag, preferredName) {
    if (!synth) return null;
    const voices = synth.getVoices() || [];
    if (preferredName) { const exact = voices.find(v => v.name === preferredName); if (exact) return exact; }
    const desired = String(langTag || 'hi-IN').toLowerCase();
    const prefix = desired.split('-')[0];
    const matches = voices.filter(v => (v.lang || '').toLowerCase().startsWith(prefix));
    if (!matches.length) return null;
    return matches.sort((a, b) => {
      const aE = (a.lang || '').toLowerCase() === desired ? 1 : 0;
      const bE = (b.lang || '').toLowerCase() === desired ? 1 : 0;
      if (aE !== bE) return bE - aE;
      return (/google|natural|neural|hindi|india/i.test(b.name) ? 1 : 0) - (/google|natural|neural|hindi|india/i.test(a.name) ? 1 : 0);
    })[0];
  }

  function stopSpeaking() {
    if (activeAudio) {
      try { activeAudio.pause(); activeAudio.src = ''; } catch {}
      activeAudio = null;
    }
    if (activeAudioUrl) {
      try { URL.revokeObjectURL(activeAudioUrl); } catch {}
      activeAudioUrl = null;
    }
    if (synth) { try { synth.cancel(); } catch {} }
  }

  function playStudioAudioWav({ base64Pcm, mimeType, onStart, onEnd }) {
    stopSpeaking();
    const url = pcmBase64ToWavBlobUrl(base64Pcm, mimeType);
    activeAudioUrl = url;
    const audio = new Audio(url);
    activeAudio = audio;
    audio.onplay = () => onStart && onStart();
    audio.onended = () => { stopSpeaking(); onEnd && onEnd(); };
    audio.onerror = () => { stopSpeaking(); onEnd && onEnd(); };
    audio.play().catch(() => { stopSpeaking(); onEnd && onEnd(); });
  }

  function speakNative(displayReply, spokenText, settings, { onStart, onEnd } = {}) {
    if (!synth) { onEnd && onEnd(); return; }
    const lang = settings.voiceLang || 'hi-IN';
    const raw = (lang.toLowerCase().startsWith('hi') && spokenText) ? spokenText : displayReply;
    const clean = stripForSpeech(raw);
    if (!clean) { onEnd && onEnd(); return; }
    stopSpeaking();
    const u = new SpeechSynthesisUtterance(clean);
    const shift = { Grounded: 0, Calm: -0.08, Sharp: 0.05, Whisper: -0.14 }[settings.voiceTone] || 0;
    const best = pickBestVoice(lang, settings.preferredDeviceVoice);
    if (best) u.voice = best;
    u.lang = lang;
    u.rate = Math.max(0.75, Math.min(1.50, Number(settings.voiceSpeed) || 0.98));
    u.pitch = Math.max(0.65, Math.min(1.38, (Number(settings.voicePitch) || 1.00) + shift));
    u.volume = settings.voiceTone === 'Whisper' ? 0.72 : 1.0;
    u.onstart = () => onStart && onStart();
    u.onend = () => onEnd && onEnd();
    u.onerror = () => onEnd && onEnd();
    synth.speak(u);
  }

  return {
    DEFAULT_CHAT_MODEL, DEFAULT_TTS_MODEL, FALLBACK_CHAIN, STUDIO_VOICES, TP_PRESETS,
    normalizeModelId, isExcludedOrDeadChatModel, normalizeBaseUrl,
    buildSystemPrompt, parseStructuredReply, parseCommand, offlineReply,
    matchWakePhrase, instantWakeReply, startWakeWord, stopWakeWord,
    getKeyHealth, clearKeyHealth,
    discoverModelsWithTts, discoverGeminiModels, generateGeminiMultiKey, testGeminiConnection,
    synthesizeGeminiStudioSpeech, pcmBase64ToWavBlobUrl, playStudioAudioWav,
    fetchThirdPartyModels, callThirdPartySingle, testThirdPartyConnection,
    startListening, stopListening, listDeviceVoices, speakNative, stopSpeaking
  };
})();
