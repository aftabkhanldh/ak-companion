/**
 * RUAK AI Engine (Backend Step 1.1) — Permanent Aftab/AK identity, RUAK/AK aliases,
 * Gemini 3-Endpoint Fallback (v1beta -> v1 -> aiplatform Vertex Express) + 404 Auto-Heal,
 * Universal 3rd-Party OpenAI-Compatible API (with /v1/models fallback & Vercel /api/proxy CORS helper),
 * Dual reply/speak/action JSON protocol, hi-IN neural TTS selection & full fast-path parser.
 */
window.RUAKAI = (function () {
  let recognition = null;
  const synth = window.speechSynthesis || null;
  const COOLDOWN_MS = 60000;
  const keyCooldowns = new Map();
  const invalidKeyIds = new Set();
  const preferredEndpointByKey = new Map();
  let lastActiveKeyId = null;

  const GEMINI_ENDPOINTS = [
    {
      id: 'V1_BETA',
      label: 'generativelanguage/v1beta',
      build: (m, k) => `https://generativelanguage.googleapis.com/v1beta/models/${encodeURIComponent(m)}:generateContent?key=${encodeURIComponent(k)}`,
      redact: (m) => `https://generativelanguage.googleapis.com/v1beta/models/${m}:generateContent?key=***`
    },
    {
      id: 'V1',
      label: 'generativelanguage/v1',
      build: (m, k) => `https://generativelanguage.googleapis.com/v1/models/${encodeURIComponent(m)}:generateContent?key=${encodeURIComponent(k)}`,
      redact: (m) => `https://generativelanguage.googleapis.com/v1/models/${m}:generateContent?key=***`
    },
    {
      id: 'VERTEX_EXPRESS',
      label: 'aiplatform/v1/publishers/google',
      build: (m, k) => `https://aiplatform.googleapis.com/v1/publishers/google/models/${encodeURIComponent(m)}:generateContent?key=${encodeURIComponent(k)}`,
      redact: (m) => `https://aiplatform.googleapis.com/v1/publishers/google/models/${m}:generateContent?key=***`
    }
  ];

  const GEMINI_EXCLUDED = ['-image', 'imagen', 'embedding', 'veo', 'lyria', 'aqa', 'tts', 'robotics', 'computer-use', 'bison', 'audio'];
  const TP_EXCLUDED = ['whisper', 'tts', 'embedding', 'moderation', 'dall-e', 'flux', 'stable-diffusion'];

  const TP_PRESETS = [
    { id: 'GROQ', name: 'Groq', baseUrl: 'https://api.groq.com/openai/v1' },
    { id: 'OPENROUTER', name: 'OpenRouter', baseUrl: 'https://openrouter.ai/api/v1' },
    { id: 'OPENAI', name: 'OpenAI', baseUrl: 'https://api.openai.com/v1' },
    { id: 'DEEPSEEK', name: 'DeepSeek', baseUrl: 'https://api.deepseek.com/v1' },
    { id: 'CUSTOM', name: 'Custom URL', baseUrl: '' }
  ];

  function isGeminiExcluded(id) {
    const l = String(id || '').toLowerCase();
    return GEMINI_EXCLUDED.some(kw => l.includes(kw));
  }
  function isTpExcluded(id) {
    const l = String(id || '').toLowerCase();
    return TP_EXCLUDED.some(kw => l.includes(kw));
  }

  function normalizeModelId(raw) {
    return String(raw || '')
      .trim()
      .replace(/^(publishers\/google\/models\/)+/i, '')
      .replace(/^(models\/)+/i, '')
      .replace(/^(publishers\/google\/models\/)+/i, '')
      .trim() || 'gemini-2.5-flash';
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
      if (l === 'gemini-2.5-flash') return 0;
      if (l === 'gemini-2.5-flash-lite') return 1;
      if (l === 'gemini-flash-lite-latest') return 2;
      if (l === 'gemini-2.0-flash') return 3;
      if (l === 'gemini-2.0-flash-lite') return 4;
      if (l.startsWith('gemini-2.5-flash')) return 5;
      if (l.startsWith('gemini-2.0-flash')) return 6;
      if (l.startsWith('gemini-1.5-flash')) return 7;
      if (l.includes('flash-lite')) return 8;
      if (l.includes('flash')) return 9;
      if (l.includes('pro')) return 12;
      return 20;
    };
    return models.filter(m => !isGeminiExcluded(m)).sort((a, b) => score(a) - score(b) || a.localeCompare(b));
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
    if (statusCode === 400 || statusCode === 401 || statusCode === 403) return `Invalid API key or access denied (HTTP ${statusCode}).`;
    if (statusCode === 404) return 'Model or endpoint not found (HTTP 404).';
    if (statusCode === 429) return 'Rate limit reached (HTTP 429).';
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
      .replace(/[*_~#`<>|[\]{}]/g, '')
      .replace(/\s{2,}/g, ' ')
      .trim();
  }

  function parseStructuredReply(rawOutput) {
    const cleaned = String(rawOutput || '')
      .trim()
      .replace(/^```(?:json)?\s*/i, '')
      .replace(/\s*```$/, '')
      .trim();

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
        if (finalReply) {
          return { reply: finalReply, speak: speak || finalReply, action: { type: actionType, params } };
        }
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
      ? 'In "speak", write natural everyday spoken Hindi in clean Devanagari script (e.g., "टॉर्च ऑन कर दी, अफ़ताब।") so Hindi neural TTS pronounces naturally. Zero textbook Sanskritized Hindi.'
      : 'In "speak", write clean natural spoken Hinglish/English with zero markdown or symbols.';

    return `CORE IDENTITY (PERMANENT):
- You are RUAK, the personal AI companion and task execution system of Aftab Khan (goes by Aftab or AK).
- Always know the user's name is Aftab Khan (Aftab / AK) from turn 1. Use his name naturally, not robotically in every sentence.
- The user may call you "RUAK", "AK", "Oye RUAK", "Oye AK", "Sun RUAK", or "Hey AK". Treat BOTH "RUAK" and "AK" as addressing you directly.
- Speak like a real, grounded, sharp Indian peer today in everyday Hindi/Hinglish.
- STRICTLY NO archaic textbook Hindi ("main aapki kya sahayata kar sakta hoon"), NO robotic disclaimers, NO markdown (**, *, #, bullets).
- Keep replies tight (1-3 punchy sentences) unless asked for depth.
- Current local date & time: ${nowStr}
${modeMap[modeId] || modeMap.companion}${ctx}

RESPONSE PROTOCOL (STRICT SINGLE JSON OBJECT ONLY):
{"reply":"Clean natural Hinglish display text","speak":"Exact spoken voice line","action":{"type":"NONE","params":{}}}
${speakRule}

AVAILABLE ACTIONS (use ONLY when explicitly asked to act/save):
NONE, TORCH_ON, TORCH_OFF, SET_TIMER({seconds,label}), SET_ALARM({hour,minute,label}), CALL_CONTACT({query}), OPEN_APP({appName}), CREATE_NOTE({title,content,isChecklist}), CREATE_ROUTINE({title,time,actionSummary}), SAVE_MEMORY({title,category,content,pinned}), WEB_SEARCH({query}), OPEN_URL({url}), SEND_WHATSAPP({recipient,message}), SEND_SMS({recipient,message}), SET_VOLUME({levelPercent,direction,stream}), OPEN_SETTING({target}), LOCK_SCREEN.`;
  }

  function stripWakePrefix(raw) {
    return String(raw || '').trim().replace(/^(?:oye|hey|sun|arre|hello|hi)?\s*(?:ruak|ak)[,:.!?\s]+/i, '').trim();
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

    const tm1 = low.match(/(?:timer|countdown|focus)\s*(?:lagao|laga|set|start|for|do)?\s*(\d+)\s*(min|minute|minutes|sec|second|seconds|m|s)?/);
    const tm2 = low.match(/(\d+)\s*(min|minute|minutes|sec|second|seconds)\s*(?:ka|ki)?\s*(?:timer|countdown|focus)/);
    const tm = tm1 || tm2;
    if (tm) {
      const n = parseInt(tm[1], 10);
      const u = tm[2] || 'min';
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

    const om1 = low.match(/(?:open|kholo|khol|launch|chala|start)\s+([a-z0-9 ]{2,24})/);
    const om2 = low.match(/^([a-z0-9]{2,18})\s+(?:kholo|khol de|open kar|chala de)$/);
    if (om1 && !om1[1].includes('setting')) return { type: 'OPEN_APP', params: { appName: om1[1].replace(/\s*(app|kar|de|do)$/, '').trim() } };
    if (om2) return { type: 'OPEN_APP', params: { appName: om2[1].trim() } };

    const cm = low.match(/(?:call|dial|phone lagao|call kar)\s+([a-z0-9+\s-]{2,24})/);
    if (cm) return { type: 'CALL_CONTACT', params: { query: cm[1].trim() } };

    const nm = text.match(/^(?:note|task|remind|likh lo|add note|add task)[:\s-]+(.+)/i);
    if (nm) return { type: 'CREATE_NOTE', params: { content: nm[1].trim() } };
    const mm = text.match(/^(?:remember|yaad rakh|yaad rakhna|save memory)[:\s-]+(.+)/i);
    if (mm) return { type: 'SAVE_MEMORY', params: { title: mm[1].trim().slice(0, 36), content: mm[1].trim(), category: 'Notes' } };
    const sm = text.match(/^(?:search|google|dhundo)\s+(.+)/i);
    if (sm) return { type: 'WEB_SEARCH', params: { query: sm[1].trim() } };

    if (/(cipher grid|cipher|hologram)\s*(mode|theme)?$/.test(low)) return { type: 'THEME', themeId: 'cipher_grid' };
    if (/(chrono obsidian|chrono|obsidian)\s*(mode|theme)?$/.test(low)) return { type: 'THEME', themeId: 'chrono_obsidian' };
    if (/(event horizon|horizon)\s*(mode|theme)?$/.test(low)) return { type: 'THEME', themeId: 'event_horizon' };
    if (/(solar bronze|bronze)\s*(mode|theme)?$/.test(low)) return { type: 'THEME', themeId: 'solar_bronze' };
    if (/(crimson stealth|crimson)\s*(mode|theme)?$/.test(low)) return { type: 'THEME', themeId: 'crimson_stealth' };
    if (/(twilight slate|twilight)\s*(mode|theme)?$/.test(low)) return { type: 'THEME', themeId: 'twilight_slate' };
    if (/(titanium mist|titanium)\s*(mode|theme)?$/.test(low)) return { type: 'THEME', themeId: 'titanium_mist' };
    if (/(void cyan|cyan)\s*(mode|theme)?$/.test(low)) return { type: 'THEME', themeId: 'void_cyan' };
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
    if (/(thak|tired|stress|low|heavy)/.test(low)) {
      return modeId === 'calm'
        ? { reply: 'Kuch solve karne ki jaldi nahi hai. Thoda pause le, main yahin hoon.', speak: 'कुछ सॉल्व करने की जल्दी नहीं है। थोड़ा पॉज़ ले, मैं यहीं हूँ।', action: { type: 'NONE', params: {} } }
        : { reply: 'Overload ho raha hai. 10 minute screen se door baith, phir ek cheez uthate hain.', speak: 'ओवरलोड हो रहा है। दस मिनट स्क्रीन से दूर बैठ।', action: { type: 'NONE', params: {} } };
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
    else { keyCooldowns.clear(); invalidKeyIds.clear(); preferredEndpointByKey.clear(); lastActiveKeyId = null; }
  }

  function keyHint(apiKey) {
    const s = String(apiKey || '').trim();
    return s.length > 8 ? `${s.slice(0, 4)}_${s.slice(-4)}` : String(s.length);
  }

  async function discoverGeminiModels(apiKey) {
    const k = String(apiKey || '').trim();
    if (!k) throw new Error('API key is empty.');
    const res = await fetch(`https://generativelanguage.googleapis.com/v1beta/models?key=${encodeURIComponent(k)}`);
    const bodyTxt = await res.text().catch(() => '');
    if (!res.ok) {
      const msg = parseGoogleError(bodyTxt, res.status);
      console.warn('[RUAK-Gemini] GET /v1beta/models?key=*** ->', msg);
      throw new Error(msg);
    }
    const json = JSON.parse(bodyTxt);
    const list = (json.models || [])
      .filter(m => Array.isArray(m.supportedGenerationMethods) && m.supportedGenerationMethods.includes('generateContent'))
      .map(m => normalizeModelId(m.name))
      .filter(id => id && !isGeminiExcluded(id));
    if (!list.length) throw new Error('No conversational Gemini models returned.');
    return rankGeminiModels(Array.from(new Set(list)));
  }

  async function callGeminiHttp({ endpoint, apiKey, cleanModel, systemPrompt, history, text, temperature, useJsonMime, useSystemInstruction, maxTokens }) {
    const url = endpoint.build(cleanModel, apiKey.trim());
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
    if (useSystemInstruction && systemPrompt) {
      payload.system_instruction = { parts: [{ text: systemPrompt }] };
    }

    const res = await fetch(url, {
      method: 'POST',
      headers: { 'Content-Type': 'application/json' },
      body: JSON.stringify(payload)
    });
    const bodyTxt = await res.text().catch(() => '');
    if (!res.ok) {
      const msg = parseGoogleError(bodyTxt, res.status);
      const isAuth = res.status === 401 || res.status === 403 || /API_KEY_INVALID|api key not valid/i.test(bodyTxt);
      console.warn('[RUAK-Gemini] POST', endpoint.redact(cleanModel), '->', msg);
      const err = new Error(msg);
      err.status = res.status;
      err.isAuth = isAuth;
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
      if (err1.status === 400 && !err1.isAuth) {
        if (opts.useJsonMime) {
          try {
            return await callGeminiHttp({ ...opts, useJsonMime: false, useSystemInstruction: true });
          } catch (err2) {
            if (err2.status === 400 && !err2.isAuth) {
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

  async function callGeminiAcrossEndpoints({ apiKey, model, systemPrompt, history, text, temperature, useJsonMime = true, maxTokens = 520 }) {
    const cleanModel = normalizeModelId(model);
    const kh = keyHint(apiKey);
    const prefId = preferredEndpointByKey.get(kh);
    const order = [
      ...(prefId ? GEMINI_ENDPOINTS.filter(e => e.id === prefId) : []),
      ...GEMINI_ENDPOINTS.filter(e => e.id !== prefId)
    ];

    let lastErr = null;
    for (const ep of order) {
      try {
        const out = await callGeminiWith400Fallback({ endpoint: ep, apiKey, cleanModel, systemPrompt, history, text, temperature, useJsonMime, maxTokens });
        preferredEndpointByKey.set(kh, ep.id);
        return { text: out, endpointLabel: ep.label };
      } catch (err) {
        lastErr = err;
        if (err.isAuth || err.status === 429 || err.status !== 404) throw err;
      }
    }
    throw lastErr || new Error('Gemini model not found on any endpoint (HTTP 404).');
  }

  function buildFallbackProbeList(failedModel, discovered, cached) {
    return Array.from(new Set(
      ['gemini-2.5-flash', 'gemini-2.5-flash-lite', 'gemini-flash-lite-latest', ...(discovered || []), ...(cached || [])]
        .map(normalizeModelId)
        .filter(m => m && m !== failedModel && !isGeminiExcluded(m))
    )).slice(0, 3);
  }

  async function generateGeminiMultiKey({ keys, model, systemPrompt, history, text, temperature, smartFallback429 = true, cachedModels = [], onModelAutoHealed }) {
    if (!keys || !keys.length) throw new Error('No Gemini API key configured.');
    let currentModel = normalizeModelId(model);
    let healedTo = null;
    const now = Date.now();
    const healthy = keys.filter(k => !invalidKeyIds.has(k.id) && (keyCooldowns.get(k.id) || 0) <= now);
    const ordered = healthy.length ? healthy : keys;
    let saw429 = false;
    let lastErr = null;

    for (const slot of ordered) {
      try {
        const res = await callGeminiAcrossEndpoints({ apiKey: slot.apiKey, model: currentModel, systemPrompt, history, text, temperature });
        markKeyActive(slot.id);
        return { rawText: res.text, modelUsed: currentModel, providerLabel: 'Gemini', usedFallback: Boolean(healedTo), autoHealedModel: healedTo };
      } catch (err) {
        lastErr = err;
        if (err.status === 404) {
          let disc = [];
          try { disc = await discoverGeminiModels(slot.apiKey); } catch {}
          for (const probe of buildFallbackProbeList(currentModel, disc, cachedModels)) {
            try {
              const pRes = await callGeminiAcrossEndpoints({ apiKey: slot.apiKey, model: probe, systemPrompt, history, text, temperature });
              currentModel = probe; healedTo = probe; onModelAutoHealed && onModelAutoHealed(probe);
              markKeyActive(slot.id);
              return { rawText: pRes.text, modelUsed: probe, providerLabel: 'Gemini', usedFallback: true, autoHealedModel: probe };
            } catch (pErr) {
              lastErr = pErr;
              if (pErr.status !== 404) break;
            }
          }
        }
        if (err.status === 429) { saw429 = true; keyCooldowns.set(slot.id, Date.now() + COOLDOWN_MS); }
        else if (err.isAuth) invalidKeyIds.add(slot.id);
      }
    }

    if (saw429 && smartFallback429) {
      const lite = [...cachedModels, 'gemini-2.5-flash-lite', 'gemini-flash-lite-latest', 'gemini-2.0-flash-lite']
        .map(normalizeModelId)
        .find(m => !isGeminiExcluded(m) && m.includes('flash-lite') && m !== currentModel) || 'gemini-2.5-flash-lite';
      for (const slot of keys.filter(k => !invalidKeyIds.has(k.id))) {
        try {
          const res = await callGeminiAcrossEndpoints({ apiKey: slot.apiKey, model: lite, systemPrompt, history, text, temperature });
          markKeyActive(slot.id);
          return { rawText: res.text, modelUsed: lite, providerLabel: 'Gemini', usedFallback: true, autoHealedModel: healedTo };
        } catch (err) {
          lastErr = err;
          if (err.status === 429) keyCooldowns.set(slot.id, Date.now() + COOLDOWN_MS);
        }
      }
      const rateErr = new Error('All Gemini keys reached quota limit (HTTP 429).');
      rateErr.allRateLimited = true;
      throw rateErr;
    }
    throw lastErr || new Error('Gemini request failed.');
  }

  async function testGeminiConnection(apiKey, model, keyId = null) {
    const k = String(apiKey || '').trim();
    let target = normalizeModelId(model);
    if (!k) return { ok: false, latencyMs: 0, message: 'API key is empty.', discoveredModels: [] };
    const t0 = performance.now();
    let disc = [];
    try { disc = await discoverGeminiModels(k); } catch {}
    try {
      const res = await callGeminiAcrossEndpoints({ apiKey: k, model: target, systemPrompt: 'Reply OK.', history: [], text: 'OK', temperature: 0, useJsonMime: false, maxTokens: 8 });
      markKeyActive(keyId);
      const ms = Math.round(performance.now() - t0);
      return { ok: true, latencyMs: ms, modelUsed: target, discoveredModels: disc, message: `Connected to ${target} (${ms}ms${disc.length ? ` • ${disc.length} live models` : ''} via ${res.endpointLabel})` };
    } catch (err) {
      if (err.status === 404) {
        for (const probe of buildFallbackProbeList(target, disc, [])) {
          try {
            const pRes = await callGeminiAcrossEndpoints({ apiKey: k, model: probe, systemPrompt: 'Reply OK.', history: [], text: 'OK', temperature: 0, useJsonMime: false, maxTokens: 8 });
            markKeyActive(keyId);
            const ms = Math.round(performance.now() - t0);
            return { ok: true, latencyMs: ms, modelUsed: probe, discoveredModels: disc, message: `Auto-switched to ${probe} (${ms}ms${disc.length ? ` • ${disc.length} live models` : ''} via ${pRes.endpointLabel})` };
          } catch (pErr) {
            err = pErr;
            if (pErr.status !== 404) break;
          }
        }
      }
      if (err.isAuth && keyId) invalidKeyIds.add(keyId);
      return { ok: false, latencyMs: Math.round(performance.now() - t0), modelUsed: target, discoveredModels: disc, message: err.message || 'Connection failed.' };
    }
  }

  /* Universal 3rd-Party Fetch with automatic Vercel /api/proxy CORS helper (Web only) */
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
      // Retry via stateless Vercel serverless function /api/proxy ONLY when direct browser fetch hits CORS/network block
      if (typeof window === 'undefined' || window.location?.protocol === 'file:') {
        throw directErr;
      }
      const proxyRes = await fetch('/api/proxy', {
        method: 'POST',
        headers: { 'Content-Type': 'application/json' },
        body: JSON.stringify({ url, method, headers, body })
      });
      return proxyRes;
    }
  }

  function parseTpModelsPayload(rawBody) {
    const parsed = JSON.parse(rawBody);
    const arr = Array.isArray(parsed) ? parsed : (parsed.data || parsed.models || []);
    return Array.from(new Set(
      arr
        .map(x => (typeof x === 'string' ? x : (x?.id || x?.name || '')))
        .map(s => String(s).trim())
        .filter(id => id && !isTpExcluded(id))
    )).sort((a, b) => a.toLowerCase().localeCompare(b.toLowerCase()));
  }

  async function fetchThirdPartyModels(baseUrl, apiKey) {
    const cleanBase = normalizeBaseUrl(baseUrl);
    if (!cleanBase) throw new Error('Base URL is empty.');
    if (!apiKey || !apiKey.trim()) throw new Error('API key is empty.');

    const runGet = async (base) => {
      const res = await fetchWithCorsProxy(`${base}/models`, { method: 'GET', headers: tpHeaders(base, apiKey) });
      const txt = await res.text().catch(() => '');
      if (!res.ok) {
        const msg = parseProviderError(txt, res.status);
        const err = new Error(msg); err.status = res.status;
        throw err;
      }
      const models = parseTpModelsPayload(txt);
      if (!models.length) throw new Error('Provider returned zero chat models.');
      return { models, resolvedBaseUrl: base };
    };

    try {
      return await runGet(cleanBase);
    } catch (err) {
      if (err.status === 404 && !/\/v1$/i.test(cleanBase)) {
        return await runGet(`${cleanBase}/v1`);
      }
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

    const res = await fetchWithCorsProxy(`${cleanBase}/chat/completions`, {
      method: 'POST',
      headers: tpHeaders(cleanBase, apiKey),
      body: JSON.stringify(body)
    });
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
          const ms = Math.round(performance.now() - t0);
          return { ok: true, latencyMs: ms, discoveredModels: [], resolvedBaseUrl: normalizeBaseUrl(baseUrl), message: `Connected to ${model} (${ms}ms)` };
        } catch (err2) {
          return { ok: false, latencyMs: Math.round(performance.now() - t0), discoveredModels: [], message: err2.message };
        }
      }
      return { ok: false, latencyMs: Math.round(performance.now() - t0), discoveredModels: [], message: err.message };
    }
  }

  function startListening({ lang, onStart, onResult, onError, onEnd }) {
    const SR = window.SpeechRecognition || window.webkitSpeechRecognition;
    if (!SR) return false;
    stopListening();
    recognition = new SR();
    recognition.lang = lang || 'hi-IN';
    recognition.interimResults = false;
    recognition.onstart = () => onStart && onStart();
    recognition.onresult = (ev) => {
      const s = ev.results?.[0]?.[0]?.transcript?.trim();
      if (s) onResult && onResult(s);
    };
    recognition.onerror = (ev) => onError && onError(ev.error || 'Voice error');
    recognition.onend = () => onEnd && onEnd();
    try { recognition.start(); return true; } catch { return false; }
  }
  function stopListening() { if (recognition) { try { recognition.stop(); } catch {} recognition = null; } }

  function pickBestVoice(langTag) {
    if (!synth) return null;
    const voices = synth.getVoices() || [];
    const desired = String(langTag || 'hi-IN').toLowerCase();
    const langPrefix = desired.split('-')[0];
    const matches = voices.filter(v => (v.lang || '').toLowerCase().startsWith(langPrefix));
    if (!matches.length) return null;
    return matches.sort((a, b) => {
      const aExact = (a.lang || '').toLowerCase() === desired ? 1 : 0;
      const bExact = (b.lang || '').toLowerCase() === desired ? 1 : 0;
      if (aExact !== bExact) return bExact - aExact;
      const aG = /google|natural|neural|hindi|india/i.test(a.name) ? 1 : 0;
      const bG = /google|natural|neural|hindi|india/i.test(b.name) ? 1 : 0;
      return bG - aG;
    })[0];
  }

  function speak(displayReply, spokenText, settings, { onStart, onEnd } = {}) {
    if (!synth) { onEnd && onEnd(); return; }
    const lang = settings.voiceLang || 'hi-IN';
    const raw = (lang.toLowerCase().startsWith('hi') && spokenText) ? spokenText : displayReply;
    const clean = stripForSpeech(raw);
    if (!clean) { onEnd && onEnd(); return; }
    try { synth.cancel(); } catch {}
    const u = new SpeechSynthesisUtterance(clean);
    const shift = { Grounded: 0, Calm: -0.08, Sharp: 0.05, Whisper: -0.14 }[settings.voiceTone] || 0;
    const best = pickBestVoice(lang);
    if (best) u.voice = best;
    u.lang = lang;
    u.rate = Math.max(0.75, Math.min(1.50, Number(settings.voiceSpeed) || 1.0));
    u.pitch = Math.max(0.65, Math.min(1.38, (Number(settings.voicePitch) || 0.96) + shift));
    u.volume = settings.voiceTone === 'Whisper' ? 0.72 : 1.0;
    u.onstart = () => onStart && onStart();
    u.onend = () => onEnd && onEnd();
    u.onerror = () => onEnd && onEnd();
    synth.speak(u);
  }
  function stopSpeaking() { if (synth) { try { synth.cancel(); } catch {} } }

  return {
    TP_PRESETS,
    normalizeModelId,
    normalizeBaseUrl,
    buildSystemPrompt,
    parseStructuredReply,
    parseCommand,
    offlineReply,
    getKeyHealth,
    clearKeyHealth,
    discoverGeminiModels,
    generateGeminiMultiKey,
    testGeminiConnection,
    fetchThirdPartyModels,
    callThirdPartySingle,
    testThirdPartyConnection,
    startListening,
    stopListening,
    speak,
    stopSpeaking
  };
})();
