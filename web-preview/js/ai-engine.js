/**
 * RUAK AI Engine — Hinglish live replies, command parser, optional Gemini client & Web Speech API
 */
window.RUAKAI = (function () {
  let recognition = null;
  const synth = window.speechSynthesis || null;

  function buildSystemPrompt(modeId, pinned) {
    const ctx = pinned.length ? '\nKnown context:\n' + pinned.map(m => `- [${m.category}] ${m.title}: ${m.content}`).join('\n') : '';
    const map = {
      companion: 'Mode: Companion. Sharp, casual, grounded Hinglish. Zero fluff.',
      calm: 'Mode: Calm. Quiet, soothing, short Hinglish lines. Zero lectures.',
      night: 'Mode: Night. Late-night depth, clear realistic Hinglish.',
      command: 'Mode: Command. Ultra-crisp direct responses.'
    };
    return `You are RUAK, a luxury futuristic AI companion built for Aftab Khan. Natural Romanized Hinglish. Keep replies concise (1-3 sentences).\n${map[modeId] || map.companion}${ctx}`;
  }

  function parseCommand(raw) {
    const t = raw.trim();
    const low = t.toLowerCase();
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
        calm: 'Yahoon. Araam se bol.',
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
    return {
      companion: 'Samajh gaya. Next move kya rakhna hai?',
      calm: 'Sun liya. Har cheez ka jawab aaj zaroori nahi.',
      night: 'Sannate mein jo sawaal tikta hai, wahi real hota hai.',
      command: 'Logged. Try "timer 5 min", "torch on", ya "note: ...".'
    }[modeId] || 'Samajh gaya.';
  }

  async function generateReply({ text, modeId, history, pinned, apiKey, model }) {
    if (!apiKey) return offlineReply(text, modeId);
    const url = `https://generativelanguage.googleapis.com/v1beta/models/${encodeURIComponent(model || 'gemini-2.5-flash')}:generateContent?key=${encodeURIComponent(apiKey)}`;
    const contents = history.slice(-8).map(m => ({ role: m.role === 'user' ? 'user' : 'model', parts: [{ text: m.text }] }));
    contents.push({ role: 'user', parts: [{ text }] });
    const res = await fetch(url, {
      method: 'POST',
      headers: { 'Content-Type': 'application/json' },
      body: JSON.stringify({
        system_instruction: { parts: [{ text: buildSystemPrompt(modeId, pinned) }] },
        contents,
        generationConfig: { temperature: modeId === 'command' ? 0.35 : 0.72, maxOutputTokens: 280 }
      })
    });
    if (!res.ok) throw new Error(`HTTP ${res.status}`);
    const data = await res.json();
    const out = data?.candidates?.[0]?.content?.parts?.[0]?.text?.trim();
    if (!out) throw new Error('Empty response');
    return out;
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

  return { parseCommand, generateReply, startListening, stopListening, speak, stopSpeaking };
})();
