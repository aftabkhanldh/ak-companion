/**
 * AK AI Layer — Natural Hinglish Command Parser, Gemini REST Client,
 * Calm/Sharp Offline Persona Engine & Web Speech API Voice I/O.
 */
window.AKAIEngine = (function () {
  let recognition = null;
  let synth = window.speechSynthesis || null;

  function buildSystemPrompt(modeId, pinnedMemories) {
    const memContext = pinnedMemories.length
      ? '\nKnown context:\n' + pinnedMemories.map(m => `- [${m.category}] ${m.title}: ${m.content}`).join('\n')
      : '';

    const modeRules = {
      yaar: 'Mode: Yaar. Sharp, casual, real Hinglish (Romanized Hindi + English). Loyal dost energy — calm, zero drama, zero motivational fluff.',
      sukoon: 'Mode: Sukoon. Ultra-calm, quiet, grounded presence. Short soothing Hinglish lines. Listen deeply, zero lectures, zero unsolicited advice.',
      night_owl: 'Mode: Night Owl. Late-night depth, existential clarity, philosophical realism. Concise nocturnal Hinglish.',
      command: 'Mode: Command. Ultra-crisp execution mode. Direct answers, bullet precision, zero filler.'
    };

    return `You are AK, a luxury-grade 2050 personal AI companion built for Aftab Khan.
Personality: Cold, calm, grounded, razor-sharp, fiercely loyal friend. Natural Romanized Hinglish.
Never use sycophantic clichés, cheesy greetings, or hype. Keep replies concise (1-4 sentences unless asked for detail).
${modeRules[modeId] || modeRules.yaar}${memContext}`;
  }

  /* Natural Hinglish intent parser — routes tasks before hitting LLM */
  function parseCommand(rawText) {
    const t = rawText.trim();
    const low = t.toLowerCase();

    // Flashlight / Torch
    if (/(flashlight|torch|light)/.test(low) && /(on|chalu|jala|start)/.test(low)) {
      return { type: 'torch', on: true };
    }
    if (/(flashlight|torch|light)/.test(low) && /(off|band|bujha|stop)/.test(low)) {
      return { type: 'torch', on: false };
    }

    // Timer
    const timerMatch = low.match(/(?:timer|countdown|focus)\s*(?:lagao|set|start|for)?\s*(\d+)\s*(min|minute|minutes|sec|second|seconds|m|s)?/);
    if (timerMatch) {
      const n = parseInt(timerMatch[1], 10);
      const unit = timerMatch[2] || 'min';
      const seconds = unit.startsWith('s') ? n : n * 60;
      return { type: 'timer', seconds, label: `${n} ${unit.startsWith('s') ? 'sec' : 'min'}` };
    }

    // Alarm
    const alarmMatch = low.match(/alarm.*?(\d{1,2})(?::(\d{2}))?\s*(am|pm)?/);
    if (alarmMatch) {
      let hh = parseInt(alarmMatch[1], 10);
      const mm = alarmMatch[2] ? parseInt(alarmMatch[2], 10) : 0;
      const mer = (alarmMatch[3] || '').toUpperCase();
      return { type: 'alarm', hour: hh, minute: mm, meridiem: mer };
    }

    // Open app
    const openMatch = low.match(/(?:open|kholo|launch|chala)\s+(whatsapp|youtube|camera|spotify|maps|chrome|settings|instagram|clock)/);
    if (openMatch) {
      return { type: 'open_app', app: openMatch[1] };
    }

    // Call / Dial
    const callMatch = low.match(/(?:call|dial|phone lagao)\s+([a-z0-9+\s-]{2,20})/);
    if (callMatch) {
      return { type: 'call', target: callMatch[1].trim() };
    }

    // Add quick note / task
    const noteMatch = t.match(/^(?:note|task|remind|likh lo|add note|add task)[:\s-]+(.+)/i);
    if (noteMatch) {
      return { type: 'add_task', text: noteMatch[1].trim() };
    }

    // Save to memory vault
    const memMatch = t.match(/^(?:remember|yaad rakh|yaad rakhna|save memory)[:\s-]+(.+)/i);
    if (memMatch) {
      return { type: 'add_memory', content: memMatch[1].trim() };
    }

    // Web search
    const searchMatch = t.match(/^(?:search|google|dhundo)\s+(.+)/i);
    if (searchMatch) {
      return { type: 'search', query: searchMatch[1].trim() };
    }

    // Battery / Telemetry
    if (/(battery|status|telemetry|charge)/.test(low)) {
      return { type: 'telemetry' };
    }

    // Theme switch via chat
    if (/(matrix|hologram)\s*(mode|theme|world)?/.test(low)) {
      return { type: 'theme', themeId: 'matrix_hologram' };
    }
    if (/(dark hollywood|hollywood|noir)\s*(mode|theme)?/.test(low)) {
      return { type: 'theme', themeId: 'dark_hollywood' };
    }

    return null;
  }

  /* Offline sharp Hinglish persona fallback when no API key is configured */
  function offlineReply(userText, modeId) {
    const low = userText.toLowerCase();

    if (/^(hi|hello|hey|sun|oye|yo)\b/.test(low)) {
      const greet = {
        yaar: 'Sun raha hoon. Seedha bol kya plan hai.',
        sukoon: 'Yahoon. Araam se bol.',
        night_owl: 'Raat apni hai. Bol kya chal raha hai dimag mein.',
        command: 'Ready. Instruction do.'
      };
      return greet[modeId] || greet.yaar;
    }

    if (/(thak|tired|stress|dimag kharab|heavy|low|udaas|neend)/.test(low)) {
      if (modeId === 'sukoon') return 'Kuch solve karne ki jaldi nahi hai abhi. Screen thodi der chhod, paani pee, saans settle kar. Main yahin hoon.';
      if (modeId === 'night_owl') return 'Dimag jab bhaari hota hai, tab har thought bada lagta hai. Aaj sirf survive aur pause karna bhi kaafi hai.';
      return 'Overload ho raha hai. Ek kaam kar — 10 min bina phone ke baith. Phir ek hi cheez uthayenge.';
    }

    if (/(kaun ho|who are you|about you|kya kar sakte)/.test(low)) {
      return 'Main AK hoon — tera Phase 1 companion aur task execution core. Voice/text commands, Memory Vault, focus timer, aur system intents yahin se handle hote hain. Studio mein Gemini key daaloge to full cloud reasoning bhi active ho jaayegi.';
    }

    if (/(time|samay|waqt|kitne baje)/.test(low)) {
      return `Abhi ${new Date().toLocaleTimeString([], { hour: '2-digit', minute: '2-digit' })} baj rahe hain.`;
    }

    if (/(date|aaj kya din|tarikh)/.test(low)) {
      return `Aaj ${new Date().toLocaleDateString('en-IN', { weekday: 'long', day: 'numeric', month: 'long', year: 'numeric' })} hai.`;
    }

    if (/(project|orbit|archive|aftab)/.test(low)) {
      return 'Teen core builds active hain dossier mein: The Aftab Archive, Orbit-AI, aur Aftab Art Blog. Memory Vault mein update add karna ho to "remember: ..." bol dena.';
    }

    if (/(meaning|zindagi|life|philosophy|soch|raat)/.test(low)) {
      return 'Zyada shor se door rehna hi clarity hai. Log validation dhoondhte hain; tu architecture bana raha hai.';
    }

    const pool = {
      yaar: [
        'Samajh gaya. Next move kya rakhna hai?',
        'Point solid hai. Ise Memory Vault mein pin karoon ya seedha action plan nikalein?',
        'Seedhi baat hai — noise kam kar aur ek target lock kar. Studio mein key add karoge to deep thread bhi khulega.'
      ],
      sukoon: [
        'Sun liya. Har cheez ka jawab aaj hi zaroori nahi.',
        'Shaant rehna bhi ek move hai. Jab bolna ho, yahin hoon.',
        'Tez mat bhag. Abhi bas halka reh.'
      ],
      night_owl: [
        'Aadhi raat ke thoughts raw hote hain. Inhe Memory Vault mein likh rakh — kal subah filter karna.',
        'Sannate mein jo sawaal tikta hai, wahi real hota hai.',
        'Control us pe rakh jo tere haath mein hai. Baaki sab static noise hai.'
      ],
      command: [
        'Logged locally. Try: "timer 5 min", "torch on", "open youtube", "note: ...", or "remember: ...".',
        'Parsed. No live Gemini key detected in Studio — offline execution engine active.',
        'Direct action ready. Command Core se 8 modules turant run kar sakte ho.'
      ]
    };
    const arr = pool[modeId] || pool.yaar;
    return arr[Math.abs(userText.length + new Date().getSeconds()) % arr.length];
  }

  /* Gemini REST client (user-supplied key from localStorage only) */
  async function generateReply({ text, modeId, history, pinnedMemories, apiKey, model }) {
    if (!apiKey) {
      return { text: offlineReply(text, modeId), source: 'LOCAL CORE' };
    }

    const chosenModel = (model || 'gemini-2.5-flash').trim();
    const endpoint = `https://generativelanguage.googleapis.com/v1beta/models/${encodeURIComponent(chosenModel)}:generateContent?key=${encodeURIComponent(apiKey)}`;

    const contents = history.slice(-8).map(m => ({
      role: m.role === 'user' ? 'user' : 'model',
      parts: [{ text: m.text }]
    }));
    contents.push({ role: 'user', parts: [{ text }] });

    const res = await fetch(endpoint, {
      method: 'POST',
      headers: { 'Content-Type': 'application/json' },
      body: JSON.stringify({
        system_instruction: { parts: [{ text: buildSystemPrompt(modeId, pinnedMemories) }] },
        contents,
        generationConfig: {
          temperature: modeId === 'command' ? 0.35 : 0.72,
          maxOutputTokens: 280
        }
      })
    });

    if (!res.ok) {
      const errText = await res.text().catch(() => '');
      throw new Error(`Gemini HTTP ${res.status}: ${errText.slice(0, 120)}`);
    }

    const data = await res.json();
    const out = data?.candidates?.[0]?.content?.parts?.[0]?.text?.trim();
    if (!out) throw new Error('Empty response from Gemini API');
    return { text: out, source: chosenModel.toUpperCase() };
  }

  /* Web Speech API Voice Recognition */
  function isSpeechInputSupported() {
    return Boolean(window.SpeechRecognition || window.webkitSpeechRecognition);
  }

  function startListening({ lang, onStart, onResult, onError, onEnd }) {
    const SR = window.SpeechRecognition || window.webkitSpeechRecognition;
    if (!SR) {
      onError && onError('Browser speech recognition unsupported — use chat drawer.');
      return false;
    }
    stopListening();
    recognition = new SR();
    recognition.lang = lang || 'en-IN';
    recognition.interimResults = false;
    recognition.maxAlternatives = 1;
    recognition.onstart = () => onStart && onStart();
    recognition.onresult = (ev) => {
      const transcript = ev.results?.[0]?.[0]?.transcript || '';
      if (transcript.trim()) onResult && onResult(transcript.trim());
    };
    recognition.onerror = (ev) => onError && onError(ev.error || 'mic_error');
    recognition.onend = () => onEnd && onEnd();
    try {
      recognition.start();
      return true;
    } catch (e) {
      onError && onError(e.message);
      return false;
    }
  }

  function stopListening() {
    if (recognition) {
      try { recognition.stop(); } catch {}
      recognition = null;
    }
  }

  /* Web Speech Synthesis TTS */
  function speak(text, settings, { onStart, onEnd } = {}) {
    if (!synth || !text) {
      onEnd && onEnd();
      return;
    }
    try { synth.cancel(); } catch {}
    const utter = new SpeechSynthesisUtterance(text);
    const tonePitchShift = { Grounded: 0, Calm: -0.08, Sharp: 0.05, Whisper: -0.14 };
    const shift = tonePitchShift[settings.voiceTone] || 0;
    utter.lang = settings.voiceLang || 'en-IN';
    utter.rate = Math.max(0.7, Math.min(1.5, Number(settings.voiceSpeed) || 1.0));
    utter.pitch = Math.max(0.6, Math.min(1.4, (Number(settings.voicePitch) || 0.96) + shift));
    utter.volume = settings.voiceTone === 'Whisper' ? 0.55 : 0.92;

    const voices = synth.getVoices ? synth.getVoices() : [];
    const match = voices.find(v => v.lang && v.lang.toLowerCase() === utter.lang.toLowerCase())
      || voices.find(v => v.lang && v.lang.startsWith(utter.lang.slice(0, 2)))
      || voices.find(v => v.lang && v.lang.includes('en'));
    if (match) utter.voice = match;

    utter.onstart = () => onStart && onStart();
    utter.onend = () => onEnd && onEnd();
    utter.onerror = () => onEnd && onEnd();
    synth.speak(utter);
  }

  function stopSpeaking() {
    if (synth) {
      try { synth.cancel(); } catch {}
    }
  }

  return {
    parseCommand,
    generateReply,
    isSpeechInputSupported,
    startListening,
    stopListening,
    speak,
    stopSpeaking
  };
})();
