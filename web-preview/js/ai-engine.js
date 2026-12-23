/**
 * RUAK AI Engine (Part 3 Final) — Hinglish persona engine, command parser, 14-turn sliding window, smart HTTP 429 fallback & live testConnection
 */
window.RUAKAI = (function () {
  let recognition = null;
  const synth = window.speechSynthesis || null;
  const FALLBACK_MODEL = 'gemini-2.5-flash-lite';

  function buildSystemPrompt(modeId, contextMemories) {
    const ctx = contextMemories.length
      ? '\nSaved Vault context (use naturally when relevant, never recite robotically):\n' +
        contextMemories.map(m => `- [${m.category}] ${m.title}: ${m.content}`).join('\n')
      : '';
    const map = {
      companion: 'Mode: Companion. Natural, sharp, loyal friend talking in contemporary Romanized Hinglish. Direct, warm, zero robotic phrasing, zero motivational clichés.',
      calm: 'Mode: Calm. Gentle, unhurried, deeply empathetic listener in warm Romanized Hinglish. Validate feelings quietly, zero unsolicited lectures or bullet lists.',
      night: 'Mode: Night. Deep late-night philosophical, honest, quiet conversational tone in concise Romanized Hinglish.',
      command: 'Mode: Command. Crisp, fast action-oriented mode. Confirm actions briefly in Hinglish, zero filler.'
    };
    return `You are RUAK, a luxury personal AI companion built for Aftab Khan.\nSpeak in natural Romanized Hinglish. Keep replies focused (1-3 sentences unless asked for depth).\n${map[modeId] || map.companion}${ctx}`;
  }

  function parseCommand(raw) {
    const t = raw.trim();
    const low = t.toLowerCase();
    if (/(lock screen|screen lock|lock phone|phone lock)/.test(low)) return { type: 'lock' };
    if (/(flashlight|torch|light)/.test(low) && /(on|chalu|jala|start)/.test(low)) return { type: 'torch', on: true };
    if (/(flashlight|torch|light)/.test(low) && /(off|band|bujha|stop)/.test(low)) return { type: 'torch', on: false };
    const tm = low.match(/(?:timer|countdown|focus)\s*(?:lagao|set|start|for)?\s*(\d+)\s*(min|minute|sec|second|m|s)?/);
    if (tm) {
      const n = parseInt(tm[1], 10); const u = tm[2] || 'min';
      return { type: 'timer', seconds: u.startsWith('s') ? n : n * 60, label: `${n} ${u.startsWith('s') ? 'sec' : 'min'}` };
    }
    const nm = t.match(/^(?:note|task|remind|add note|add task)[:\s-]+(.+)/i);
    if (nm) return { type: 'add_task', text: nm[1].trim() };
    const mm = t.match(/^(?:remember|yaad rakh|save memory)[:\s-]+(.+)/i);
    if (mm) return { type: 'add_memory', content: mm[1].trim() };
    const sm = t.match(/^(?:search|google)[:\s-]+(.+)/i);
    if (sm) return { type: 'search', query: sm[1].trim() };
    if (/(cipher grid|cipher|grid)/.test(low)) return { type: 'theme', themeId: 'cipher_grid' };
    if (/(chrono obsidian|obsidian|gold)/.test(low)) return { type: 'theme', themeId: 'chrono_obsidian' };
    if (/(event horizon|horizon)/.test(low)) return { type: 'theme', themeId: 'event_horizon' };
    if (/(solar bronze|bronze)/.test(low)) return { type: 'theme', themeId: 'solar_bronze' };
    if (/(crimson stealth|crimson)/.test(low)) return { type: 'theme', themeId: 'crimson_stealth' };
    if (/(twilight slate|twilight)/.test(low)) return { type: 'theme', themeId: 'twilight_slate' };
    if (/(titanium mist|titanium)/.test(low)) return { type: 'theme', themeId: 'titanium_mist' };
    if (/(void cyan|cyan)/.test(low)) return { type: 'theme', themeId: 'void_cyan' };
    return null;
  }

  function offlineReply(text, modeId) {
    const low = text.toLowerCase();
    if (/^(hi|hello|hey|sun|oye|yo)\b/.test(low)) {
      return {
        companion: 'Sun raha hoon. Seedha bol kya scene hai.',
        calm: 'Yahin hoon. Araam se bol.',
        night: 'Raat gehri hai. Bol kya chal raha hai dimag mein.',
        command: 'Ready. Seedha kaam bata.'
      }[modeId] || 'Sun raha hoon.';
    }
    if (/(time|samay|waqt)/.test(low)) return `Abhi ${new Date().toLocaleTimeString([], { hour: '2-digit', minute: '2-digit' })} baj rahe hain.`;
    if (/(thak|tired|stress|low|heavy)/.test(low)) {
      return modeId === 'calm'
        ? 'Kuch solve karne ki jaldi nahi hai. Thoda pause le, main yahin hoon.'
        : 'Overload lag raha hai. 10 minute screen se door baith, phir ek cheez uthate hain.';
    }
    if (/(project|orbit|archive|aftab)/.test(low)) {
      return 'Ecosystem mein paanch builds hain: The Aftab Archive, Personal Portfolio, Orbit-AI, Aftab Art Blog, aur RUAK.';
    }
    return {
      companion: 'Samajh gaya. Next move kya rakhna hai?',
      calm: 'Sun liya. Har cheez ka jawab aaj zaroori nahi.',
      night: 'Sannate mein jo sawaal tikta hai, wahi real hota hai.',
      command: 'Logged. Try "timer 5 min", "torch on", "lock screen", ya "note: ...".'
    }[modeId] || 'Samajh gaya.';
  }

  async function callGemini({ text, modeId, history, contextMemories, apiKey, model }) {
    const url = `https://generativelanguage.googleapis.com/v1beta/models/${encodeURIComponent(model)}:generateContent?key=${encodeURIComponent(apiKey)}`;
    // Sliding-window: last 14 turns
    const contents = history.slice(-14).map(m => ({ role: m.role === 'user' ? 'user' : 'model', parts: [{ text: m.text }] }));
    contents.push({ role: 'user', parts: [{ text }] });
    const res = await fetch(url, {
      method: 'POST',
      headers: { 'Content-Type': 'application/json' },
      body: JSON.stringify({
        system_instruction: { parts: [{ text: buildSystemPrompt(modeId, contextMemories) }] },
        contents,
        generationConfig: { temperature: modeId === 'command' ? 0.35 : 0.72, maxOutputTokens: 360 }
      })
    });
    if (!res.ok) {
      const err = new Error(`HTTP ${res.status}`);
      err.status = res.status;
      throw err;
    }
    const data = await res.json();
    const out = data?.candidates?.[0]?.content?.parts?.[0]?.text?.trim();
    if (!out) throw new Error('Empty response');
    return out;
  }

  async function generateReply({ text, modeId, history, contextMemories, apiKey, model, smartFallback429 = true }) {
    if (!apiKey) return { text: offlineReply(text, modeId), modelUsed: 'offline', usedFallback: false };
    const primary = (model || 'gemini-2.5-flash').trim();
    try {
      const out = await callGemini({ text, modeId, history, contextMemories, apiKey, model: primary });
      return { text: out, modelUsed: primary, usedFallback: false };
    } catch (err) {
      if (err.status === 429 && smartFallback429 && primary !== FALLBACK_MODEL) {
        const out = await callGemini({ text, modeId, history, contextMemories, apiKey, model: FALLBACK_MODEL });
        return { text: out, modelUsed: FALLBACK_MODEL, usedFallback: true };
      }
      throw err;
    }
  }

  async function testConnection(apiKey, model) {
    const key = String(apiKey || '').trim();
    const target = String(model || 'gemini-2.5-flash').trim() || 'gemini-2.5-flash';
    if (!key) return { ok: false, latencyMs: 0, message: 'API key is empty.' };
    const t0 = performance.now();
    try {
      const url = `https://generativelanguage.googleapis.com/v1beta/models/${encodeURIComponent(target)}:generateContent?key=${encodeURIComponent(key)}`;
      const res = await fetch(url, {
        method: 'POST',
        headers: { 'Content-Type': 'application/json' },
        body: JSON.stringify({
          contents: [{ role: 'user', parts: [{ text: 'Reply with OK' }] }],
          generationConfig: { temperature: 0, maxOutputTokens: 8 }
        })
      });
      const ms = Math.round(performance.now() - t0);
      if (!res.ok) {
        const hint = res.status === 400 || res.status === 401 || res.status === 403
          ? `Invalid API key or access denied (HTTP ${res.status}).`
          : res.status === 404
            ? `Model not found: ${target} (HTTP 404).`
            : res.status === 429
              ? 'Rate limit reached (HTTP 429).'
              : `Request failed (HTTP ${res.status}).`;
        return { ok: false, latencyMs: ms, message: hint };
      }
      return { ok: true, latencyMs: ms, message: `Connected to ${target} (${ms}ms)` };
    } catch {
      const ms = Math.round(performance.now() - t0);
      return { ok: false, latencyMs: ms, message: 'Network error reaching AI endpoint.' };
    }
  }

  function startListening({ lang, onStart, onResult, onError, onEnd }) {
    const SR = window.SpeechRecognition || window.webkitSpeechRecognition;
    if (!SR) return false;
    stopListening();
    recognition = new SR();
    recognition.lang = lang || 'en-IN';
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
  function stopListening() {
    if (recognition) { try { recognition.stop(); } catch {} recognition = null; }
  }
  function speak(text, settings, { onStart, onEnd } = {}) {
    if (!synth || !text) { onEnd && onEnd(); return; }
    try { synth.cancel(); } catch {}
    const u = new SpeechSynthesisUtterance(text);
    const shift = { Grounded: 0, Calm: -0.08, Sharp: 0.05, Whisper: -0.14 }[settings.voiceTone] || 0;
    u.lang = settings.voiceLang || 'en-IN';
    u.rate = Math.max(0.75, Math.min(1.50, Number(settings.voiceSpeed) || 1.0));
    u.pitch = Math.max(0.65, Math.min(1.40, (Number(settings.voicePitch) || 0.96) + shift));
    u.onstart = () => onStart && onStart();
    u.onend = () => onEnd && onEnd();
    u.onerror = () => onEnd && onEnd();
    synth.speak(u);
  }
  function stopSpeaking() { if (synth) { try { synth.cancel(); } catch {} } }

  return { parseCommand, generateReply, testConnection, startListening, stopListening, speak, stopSpeaking };
})();
