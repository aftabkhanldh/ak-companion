/**
 * AK Companion — Phase 1 Web Preview Orchestrator
 * Manages 60fps loop, 6 screens, live studio morph previews, chat/voice HUD,
 * Command Core modules, Memory Vault CRUD, and Architect Dossier.
 */
(function () {
  const { THEMES, AVATARS, MODES, MEMORY_CATEGORIES, ARCHITECT, getTheme, getMode, getAvatar } = window.AKConfig;
  const Store = window.AKStore;
  const Bg = window.AKBackground;
  const Av = window.AKAvatars;
  const AI = window.AKAIEngine;
  const Tasks = window.AKTasks;

  let settings = Store.getSettings();
  let chatHistory = Store.listChat();
  let activeScreen = 'hud';
  let voiceState = 'idle'; // idle | listening | thinking | speaking | sukoon
  let audioLevel = 0;
  let audioTarget = 0;
  let animTime = 0;
  let lastTs = 0;
  let toastTimer = null;
  let selectedCategory = 'ALL';
  let editingMemoryId = null;
  let studioCanvases = [];

  // DOM helpers
  const $ = (sel) => document.querySelector(sel);
  const $$ = (sel) => Array.from(document.querySelectorAll(sel));

  function escapeHtml(str) {
    return String(str || '')
      .replace(/&/g, '&amp;')
      .replace(/</g, '&lt;')
      .replace(/>/g, '&gt;')
      .replace(/"/g, '&quot;');
  }

  function showToast(msg, duration = 2600) {
    const el = $('#toast');
    if (!el) return;
    el.textContent = msg;
    el.classList.add('show');
    clearTimeout(toastTimer);
    toastTimer = setTimeout(() => el.classList.remove('show'), duration);
  }

  /* ========================================================================
     LOGOS & STATIC BOOTSTRAP
     ======================================================================== */
  function injectLogos() {
    $('#boot-logo').innerHTML = window.AKLogo.createSvg({ width: '100%' });
    $('#topbar-logo').innerHTML = window.AKLogo.createSvg({ width: '44px', showScan: false });
    $('#dossier-logo').innerHTML = window.AKLogo.createSvg({ width: '100%' });
  }

  function runBootSequence() {
    const boot = $('#boot-screen');
    const status = $('#boot-status');
    const bar = $('#boot-progress');
    const steps = [
      { pct: 24, text: 'OPTICS ONLINE' },
      { pct: 58, text: 'MEMORY VAULT MOUNTED' },
      { pct: 86, text: 'VOICE CORE STANDBY' },
      { pct: 100, text: 'AK ONLINE' }
    ];
    let done = false;
    const finish = () => {
      if (done) return;
      done = true;
      boot.classList.add('hidden');
      setTimeout(() => { boot.style.display = 'none'; }, 600);
    };

    steps.forEach((st, idx) => {
      setTimeout(() => {
        if (done) return;
        bar.style.width = st.pct + '%';
        status.textContent = st.text;
      }, 320 * (idx + 1));
    });

    const autoTimer = setTimeout(finish, 1850);
    $('#boot-skip-btn').addEventListener('click', () => {
      clearTimeout(autoTimer);
      finish();
    });
    boot.addEventListener('click', (e) => {
      if (e.target === boot) {
        clearTimeout(autoTimer);
        finish();
      }
    });
  }

  /* ========================================================================
     THEME, MODE & VOICE STATE
     ======================================================================== */
  function applyTheme(themeId) {
    const theme = getTheme(themeId);
    settings = Store.saveSettings({ themeId: theme.id });
    document.documentElement.setAttribute('data-theme', theme.id);
    Bg.setTheme(theme.id);
    $('#topbar-env').textContent = theme.name.toUpperCase();
    renderThemeGrid();
  }

  function applyMode(modeId, announce = false) {
    const mode = getMode(modeId);
    settings = Store.saveSettings({ modeId: mode.id });
    document.documentElement.style.setProperty('--mode-tint', mode.tint);
    $$('.mode-pill').forEach(btn => btn.classList.toggle('active', btn.dataset.mode === mode.id));
    if (mode.id === 'sukoon' && voiceState === 'idle') setVoiceState('sukoon');
    else if (mode.id !== 'sukoon' && voiceState === 'sukoon') setVoiceState('idle');

    if (announce) {
      updateHudLine(mode.greeting);
      appendChat('ak', mode.greeting, mode.id, 'MODE SHIFT');
      if (settings.autoTalk) speakOut(mode.greeting);
      showToast(`${mode.label.toUpperCase()} MODE ACTIVE`);
    }
  }

  function setVoiceState(state) {
    voiceState = state;
    const dot = $('#state-dot');
    const lbl = $('#state-label');
    const mic = $('#mic-btn');
    if (dot) dot.className = 'state-dot ' + state;
    if (lbl) lbl.textContent = state === 'idle' ? 'STANDBY' : state.toUpperCase();
    if (mic) mic.classList.toggle('listening', state === 'listening');

    if (state === 'listening') audioTarget = 0.72;
    else if (state === 'speaking') audioTarget = 0.85;
    else if (state === 'thinking') audioTarget = 0.35;
    else audioTarget = 0.0;
  }

  function updateHudLine(text) {
    const el = $('#hud-last-line');
    if (el) el.textContent = text;
  }

  function updateAvatarCaption() {
    const av = getAvatar(settings.avatarId);
    const mode = getMode(settings.modeId);
    $('#hud-avatar-name').textContent = av.name.toUpperCase();
    $('#hud-mode-tag').textContent = mode.label.toUpperCase();
  }

  /* ========================================================================
     NAVIGATION
     ======================================================================== */
  function navigate(screenId) {
    activeScreen = screenId;
    $$('.screen').forEach(s => s.classList.toggle('active', s.id === `screen-${screenId}`));
    $$('.dock-item').forEach(d => d.classList.toggle('active', d.dataset.screen === screenId));
    if (screenId !== 'hud') toggleDrawer(false);
    if (screenId === 'vault') renderMemories();
    if (screenId === 'command') renderCommandLog();
  }

  /* ========================================================================
     CHAT DRAWER, AI & VOICE
     ======================================================================== */
  function toggleDrawer(force) {
    const drawer = $('#chat-drawer');
    const isOpen = typeof force === 'boolean' ? force : !drawer.classList.contains('open');
    drawer.classList.toggle('open', isOpen);
    $('#drawer-toggle-btn').classList.toggle('active', isOpen);
    if (isOpen) {
      const box = $('#chat-messages');
      box.scrollTop = box.scrollHeight;
      setTimeout(() => $('#chat-input').focus(), 200);
    }
  }

  function renderEngineBadge() {
    const hasKey = Boolean(Store.getApiKey());
    const badge = $('#drawer-engine-badge');
    if (badge) {
      badge.textContent = hasKey ? (settings.geminiModel || 'GEMINI').toUpperCase() : 'LOCAL CORE';
      badge.style.color = hasKey ? 'var(--accent)' : 'var(--text-muted)';
    }
  }

  function renderChat() {
    const box = $('#chat-messages');
    box.innerHTML = chatHistory.map(m => `
      <div class="msg ${m.role === 'user' ? 'user' : 'ak'}">
        <div>${escapeHtml(m.text)}</div>
        <div class="msg-meta">
          <span>${m.role === 'user' ? 'YOU' : 'AK'}</span>
          <span>${escapeHtml(m.mode || '').toUpperCase()}</span>
          ${m.source ? `<span>${escapeHtml(m.source)}</span>` : ''}
          <span>${escapeHtml(m.ts || '')}</span>
        </div>
      </div>
    `).join('');
    box.scrollTop = box.scrollHeight;
  }

  function appendChat(role, text, mode, source) {
    const msg = {
      id: 'm_' + Date.now() + '_' + Math.random().toString(36).slice(2, 5),
      role,
      text,
      mode: mode || settings.modeId,
      source: source || '',
      ts: new Date().toLocaleTimeString([], { hour: '2-digit', minute: '2-digit' })
    };
    chatHistory.push(msg);
    Store.saveChat(chatHistory);
    renderChat();
    return msg;
  }

  function speakOut(text) {
    setVoiceState('speaking');
    AI.speak(text, settings, {
      onStart: () => setVoiceState('speaking'),
      onEnd: () => {
        setVoiceState(settings.modeId === 'sukoon' ? 'sukoon' : 'idle');
        if (settings.autoTalk && activeScreen === 'hud' && AI.isSpeechInputSupported()) {
          setTimeout(() => {
            if (settings.autoTalk && voiceState !== 'speaking') triggerMic();
          }, 420);
        }
      }
    });
  }

  async function executeParsedCommand(cmd) {
    switch (cmd.type) {
      case 'torch': {
        const on = Tasks.toggleTorch(cmd.on);
        updateTorchButton();
        renderCommandLog();
        return on ? 'Torch beam engaged.' : 'Torch beam disengaged.';
      }
      case 'timer': {
        Tasks.setTimer(cmd.seconds, updateTimerUi);
        Tasks.startTimer(updateTimerUi, () => {
          showToast('FOCUS TIMER COMPLETE');
          speakOut('Timer complete.');
        });
        renderCommandLog();
        return `Timer lock: ${cmd.label}. Background mein chal raha hai.`;
      }
      case 'alarm': {
        const mm = String(cmd.minute).padStart(2, '0');
        Tasks.pushLog(`ALARM INTENT -> ${cmd.hour}:${mm} ${cmd.meridiem}`);
        renderCommandLog();
        return `Alarm intent queued for ${cmd.hour}:${mm} ${cmd.meridiem || ''}. Android app pe seedha system Clock trigger hoga.`;
      }
      case 'open_app': {
        const app = Tasks.getAppIntentMap().find(a => a.id === cmd.app);
        Tasks.pushLog(`APP LAUNCH INTENT -> ${app ? app.pkg : cmd.app}`);
        renderCommandLog();
        return app
          ? `${app.label} intent dispatched (${app.pkg}).`
          : `${cmd.app} launch intent logged.`;
      }
      case 'call': {
        Tasks.pushLog(`DIAL INTENT -> tel:${cmd.target}`);
        renderCommandLog();
        return `Dialer ready for ${cmd.target}. Android pe ACTION_DIAL launch hoga.`;
      }
      case 'add_task': {
        Store.addTask(cmd.text);
        renderTasks();
        Tasks.pushLog(`QUICK NOTE ADDED -> "${cmd.text}"`);
        renderCommandLog();
        return `Checklist mein add kar diya: "${cmd.text}".`;
      }
      case 'add_memory': {
        Store.addMemory({
          category: 'Custom Notes',
          title: cmd.content.slice(0, 34) + (cmd.content.length > 34 ? '…' : ''),
          content: cmd.content,
          is_pinned: false
        });
        renderMemories();
        Tasks.pushLog('MEMORY VAULT UPDATED');
        renderCommandLog();
        return 'Memory Vault mein lock kar diya.';
      }
      case 'search': {
        const url = `https://www.google.com/search?q=${encodeURIComponent(cmd.query)}`;
        Tasks.pushLog(`WEB SEARCH -> "${cmd.query}"`);
        renderCommandLog();
        window.open(url, '_blank', 'noopener,noreferrer');
        return `Search launched for "${cmd.query}".`;
      }
      case 'telemetry': {
        const bat = Tasks.getBattery();
        return `Battery ${bat.level}%${bat.charging ? ' (charging)' : ''} • Media Vol ${Tasks.getVolume()}% • Mode ${getMode(settings.modeId).label}.`;
      }
      case 'theme': {
        applyTheme(cmd.themeId);
        return `Environment shifted to ${getTheme(cmd.themeId).name}.`;
      }
      default:
        return null;
    }
  }

  async function handleUserMessage(rawText) {
    const text = (rawText || '').trim();
    if (!text) return;
    appendChat('user', text, settings.modeId);
    updateHudLine(`“${text}”`);

    const cmd = AI.parseCommand(text);
    if (cmd) {
      setVoiceState('thinking');
      const reply = await executeParsedCommand(cmd);
      appendChat('ak', reply, settings.modeId, 'TASK CORE');
      updateHudLine(reply);
      if (settings.autoTalk) speakOut(reply);
      else setVoiceState(settings.modeId === 'sukoon' ? 'sukoon' : 'idle');
      return;
    }

    setVoiceState('thinking');
    try {
      const pinned = Store.listMemories().filter(m => m.is_pinned).slice(0, 6);
      const res = await AI.generateReply({
        text,
        modeId: settings.modeId,
        history: chatHistory,
        pinnedMemories: pinned,
        apiKey: Store.getApiKey(),
        model: settings.geminiModel
      });
      appendChat('ak', res.text, settings.modeId, res.source);
      updateHudLine(res.text);
      if (settings.autoTalk) speakOut(res.text);
      else setVoiceState(settings.modeId === 'sukoon' ? 'sukoon' : 'idle');
    } catch (err) {
      const msg = `API error — ${err.message}. Local Core active.`;
      appendChat('ak', msg, settings.modeId, 'FALLBACK');
      updateHudLine(msg);
      showToast('Gemini connection failed — check Studio key');
      setVoiceState(settings.modeId === 'sukoon' ? 'sukoon' : 'idle');
    }
  }

  function triggerMic() {
    if (voiceState === 'listening') {
      AI.stopListening();
      setVoiceState(settings.modeId === 'sukoon' ? 'sukoon' : 'idle');
      return;
    }
    AI.stopSpeaking();
    const ok = AI.startListening({
      lang: settings.voiceLang,
      onStart: () => setVoiceState('listening'),
      onResult: (transcript) => {
        setVoiceState('thinking');
        handleUserMessage(transcript);
      },
      onError: (err) => {
        setVoiceState(settings.modeId === 'sukoon' ? 'sukoon' : 'idle');
        showToast(typeof err === 'string' && err.length > 16 ? err : 'Mic unavailable — Chat Drawer se type karo');
      },
      onEnd: () => {
        if (voiceState === 'listening') {
          setVoiceState(settings.modeId === 'sukoon' ? 'sukoon' : 'idle');
        }
      }
    });
    if (!ok) {
      toggleDrawer(true);
    }
  }

  /* ========================================================================
     SCREEN 3 — AK STUDIO
     ======================================================================== */
  function renderAvatarGrid() {
    const grid = $('#avatar-grid');
    grid.innerHTML = AVATARS.map(a => `
      <button type="button" class="avatar-card ${settings.avatarId === a.id ? 'active' : ''}" data-avatar="${a.id}">
        <canvas data-preview-avatar="${a.id}"></canvas>
        <div class="avatar-card-name">${escapeHtml(a.name)}</div>
        <div class="avatar-card-tag">${escapeHtml(a.tag)}</div>
      </button>
    `).join('');

    studioCanvases = $$('[data-preview-avatar]').map(c => ({
      canvas: c,
      avatarId: c.dataset.previewAvatar
    }));

    $$('.avatar-card').forEach(btn => {
      btn.addEventListener('click', () => {
        settings = Store.saveSettings({ avatarId: btn.dataset.avatar });
        updateAvatarCaption();
        renderAvatarGrid();
        showToast(`AVATAR: ${getAvatar(settings.avatarId).name.toUpperCase()}`);
      });
    });
  }

  function renderThemeGrid() {
    const grid = $('#theme-grid');
    if (!grid) return;
    grid.innerHTML = THEMES.map(t => `
      <button type="button" class="theme-card ${settings.themeId === t.id ? 'active' : ''}" data-theme-id="${t.id}">
        <div class="theme-swatch" style="background:${t.swatch}"></div>
        <div class="theme-info">
          <div class="theme-name">${escapeHtml(t.name)}</div>
          <div class="theme-desc">${escapeHtml(t.desc)}</div>
        </div>
      </button>
    `).join('');

    $$('.theme-card').forEach(btn => {
      btn.addEventListener('click', () => {
        applyTheme(btn.dataset.themeId);
        showToast(`ENV: ${getTheme(btn.dataset.themeId).name.toUpperCase()}`);
      });
    });
  }

  function bindStudioControls() {
    const speedSlider = $('#voice-speed');
    const pitchSlider = $('#voice-pitch');
    const intensitySlider = $('#bg-intensity');

    speedSlider.value = settings.voiceSpeed;
    pitchSlider.value = settings.voicePitch;
    intensitySlider.value = Math.round(settings.bgIntensity * 100);
    $('#voice-speed-val').textContent = `${Number(settings.voiceSpeed).toFixed(2)}x`;
    $('#voice-pitch-val').textContent = Number(settings.voicePitch).toFixed(2);
    $('#bg-intensity-val').textContent = `${Math.round(settings.bgIntensity * 100)}%`;

    speedSlider.addEventListener('input', () => {
      const v = parseFloat(speedSlider.value);
      settings = Store.saveSettings({ voiceSpeed: v });
      $('#voice-speed-val').textContent = `${v.toFixed(2)}x`;
    });
    pitchSlider.addEventListener('input', () => {
      const v = parseFloat(pitchSlider.value);
      settings = Store.saveSettings({ voicePitch: v });
      $('#voice-pitch-val').textContent = v.toFixed(2);
    });
    intensitySlider.addEventListener('input', () => {
      const pct = parseInt(intensitySlider.value, 10);
      settings = Store.saveSettings({ bgIntensity: pct / 100 });
      Bg.setIntensity(pct / 100);
      $('#bg-intensity-val').textContent = `${pct}%`;
    });

    // Tone & Lang pills
    $$('[data-tone]').forEach(btn => {
      btn.classList.toggle('active', btn.dataset.tone === settings.voiceTone);
      btn.addEventListener('click', () => {
        settings = Store.saveSettings({ voiceTone: btn.dataset.tone });
        $$('[data-tone]').forEach(b => b.classList.toggle('active', b.dataset.tone === settings.voiceTone));
      });
    });
    $$('[data-lang]').forEach(btn => {
      btn.classList.toggle('active', btn.dataset.lang === settings.voiceLang);
      btn.addEventListener('click', () => {
        settings = Store.saveSettings({ voiceLang: btn.dataset.lang });
        $$('[data-lang]').forEach(b => b.classList.toggle('active', b.dataset.lang === settings.voiceLang));
      });
    });

    $('#test-voice-btn').addEventListener('click', () => {
      speakOut('AK voice engine online. Tone aur speed lock ho gaye hain.');
    });

    // API Key config (browser localStorage only)
    const keyInput = $('#gemini-key-input');
    const modelInput = $('#gemini-model-input');
    keyInput.value = Store.getApiKey();
    modelInput.value = settings.geminiModel || 'gemini-2.5-flash';

    $('#save-key-btn').addEventListener('click', () => {
      Store.setApiKey(keyInput.value);
      settings = Store.saveSettings({ geminiModel: modelInput.value.trim() || 'gemini-2.5-flash' });
      renderEngineBadge();
      showToast(keyInput.value.trim() ? 'Gemini key saved locally in browser' : 'Switched to Local Core');
    });
    $('#clear-key-btn').addEventListener('click', () => {
      keyInput.value = '';
      Store.setApiKey('');
      renderEngineBadge();
      showToast('API key cleared');
    });
  }

  /* ========================================================================
     SCREEN 4 — COMMAND CORE
     ======================================================================== */
  function updateTimerUi(display, running) {
    $('#timer-readout').textContent = display;
    $('#timer-start-btn').textContent = running ? 'Pause' : 'Start';
  }

  function updateTorchButton() {
    const on = Tasks.isTorchOn();
    const btn = $('#torch-toggle-btn');
    if (btn) {
      btn.textContent = on ? 'Torch: ON' : 'Torch: OFF';
      btn.classList.toggle('active', on);
    }
  }

  function renderTasks() {
    const list = Store.listTasks();
    const box = $('#quick-task-list');
    box.innerHTML = list.map(t => `
      <div class="task-item ${t.done ? 'done' : ''}">
        <input type="checkbox" class="task-check" data-task-toggle="${t.id}" ${t.done ? 'checked' : ''} />
        <span>${escapeHtml(t.text)}</span>
        <button type="button" class="task-del" data-task-del="${t.id}" aria-label="Delete task">&times;</button>
      </div>
    `).join('');

    $$('[data-task-toggle]').forEach(el => el.addEventListener('change', () => {
      Store.toggleTask(el.dataset.taskToggle);
      renderTasks();
    }));
    $$('[data-task-del]').forEach(el => el.addEventListener('click', () => {
      Store.deleteTask(el.dataset.taskDel);
      renderTasks();
    }));
  }

  function renderCommandLog() {
    const el = $('#exec-log');
    if (!el) return;
    if (!Tasks.logs.length) {
      el.innerHTML = `<div class="exec-log-line"><span class="exec-log-time">--:--</span><span class="exec-log-msg">Command Core idle. Android device pe real intents trigger hote hain; web preview simulate karta hai.</span></div>`;
      return;
    }
    el.innerHTML = Tasks.logs.map(l => `
      <div class="exec-log-line">
        <span class="exec-log-time">${escapeHtml(l.t)}</span>
        <span class="exec-log-msg">${escapeHtml(l.msg)}</span>
      </div>
    `).join('');
  }

  function bindCommandCore() {
    // Battery telemetry
    Tasks.initBatteryTelemetry((bat) => {
      $('#tele-battery').textContent = `${bat.level}%`;
      $('#tele-charging').textContent = bat.charging ? 'CHARGING' : 'DISCHARGING';
      $('#top-bat').textContent = `${bat.level}%`;
    });

    // 1. Timer & Alarm
    $('#timer-readout').textContent = Tasks.formatDuration(Tasks.getTimerState().remaining);
    $$('[data-timer-preset]').forEach(btn => {
      btn.addEventListener('click', () => {
        Tasks.setTimer(parseInt(btn.dataset.timerPreset, 10), updateTimerUi);
        renderCommandLog();
      });
    });
    $('#timer-start-btn').addEventListener('click', () => {
      if (Tasks.getTimerState().running) {
        Tasks.stopTimer();
        updateTimerUi(Tasks.formatDuration(Tasks.getTimerState().remaining), false);
        Tasks.pushLog('FOCUS TIMER PAUSED');
      } else {
        Tasks.startTimer(updateTimerUi, () => {
          showToast('FOCUS TIMER COMPLETE');
          speakOut('Focus session complete.');
        });
      }
      renderCommandLog();
    });
    $('#timer-reset-btn').addEventListener('click', () => {
      Tasks.setTimer(25 * 60, updateTimerUi);
      renderCommandLog();
    });
    $('#alarm-set-btn').addEventListener('click', () => {
      const val = $('#alarm-time-input').value || '07:00';
      Tasks.pushLog(`ALARM INTENT -> ${val} (AlarmClock.ACTION_SET_ALARM)`);
      renderCommandLog();
      showToast(`Alarm simulated for ${val}`);
    });

    // 2. Direct Call / Dialer
    $('#dial-btn').addEventListener('click', () => {
      const num = $('#dial-input').value.trim();
      if (!num) return showToast('Enter phone number or contact');
      Tasks.pushLog(`DIALER INTENT -> tel:${num}`);
      renderCommandLog();
      window.location.href = `tel:${encodeURIComponent(num)}`;
      showToast(`Dialer intent: ${num}`);
    });

    // 3. Torch
    $('#torch-toggle-btn').addEventListener('click', () => {
      Tasks.toggleTorch();
      updateTorchButton();
      renderCommandLog();
    });
    $('#torch-off-btn').addEventListener('click', () => {
      Tasks.toggleTorch(false);
      updateTorchButton();
      renderCommandLog();
    });

    // 4. App Launcher Grid
    const appGrid = $('#app-launch-grid');
    appGrid.innerHTML = Tasks.getAppIntentMap().map(a => `
      <button type="button" class="app-tile" data-launch-pkg="${a.pkg}" data-launch-name="${a.label}" data-launch-url="${a.url || ''}">
        ${escapeHtml(a.label)}
      </button>
    `).join('');
    $$('[data-launch-pkg]').forEach(btn => {
      btn.addEventListener('click', () => {
        const name = btn.dataset.launchName;
        const pkg = btn.dataset.launchPkg;
        Tasks.pushLog(`LAUNCH -> ${name} (${pkg})`);
        renderCommandLog();
        showToast(`${name} intent simulated`);
      });
    });

    // 5. Quick Notes / Checklist
    renderTasks();
    const addTaskAction = () => {
      const inp = $('#new-task-input');
      const v = inp.value.trim();
      if (!v) return;
      Store.addTask(v);
      inp.value = '';
      renderTasks();
      Tasks.pushLog(`NOTE ADDED -> "${v}"`);
      renderCommandLog();
    };
    $('#add-task-btn').addEventListener('click', addTaskAction);
    $('#new-task-input').addEventListener('keydown', (e) => { if (e.key === 'Enter') addTaskAction(); });

    // 6. System Volume & Shortcuts
    const volSlider = $('#sys-volume-slider');
    volSlider.value = Tasks.getVolume();
    $('#tele-volume').textContent = `${Tasks.getVolume()}%`;
    volSlider.addEventListener('input', () => {
      const v = Tasks.setVolume(volSlider.value);
      $('#tele-volume').textContent = `${v}%`;
      renderCommandLog();
    });
    $$('[data-sys-panel]').forEach(btn => {
      btn.addEventListener('click', () => {
        Tasks.pushLog(`SETTINGS PANEL -> ${btn.dataset.sysPanel}`);
        renderCommandLog();
        showToast(`Android shortcut: ${btn.dataset.sysPanel}`);
      });
    });

    // 7. Quick Web Search
    const runSearch = () => {
      const q = $('#web-search-input').value.trim();
      if (!q) return;
      const target = /^https?:\/\//i.test(q) ? q : `https://www.google.com/search?q=${encodeURIComponent(q)}`;
      Tasks.pushLog(`ACTION_VIEW -> ${q}`);
      renderCommandLog();
      window.open(target, '_blank', 'noopener,noreferrer');
    };
    $('#web-search-btn').addEventListener('click', runSearch);
    $('#web-search-input').addEventListener('keydown', (e) => { if (e.key === 'Enter') runSearch(); });

    // 8. WhatsApp / SMS Draft
    $('#wa-draft-btn').addEventListener('click', () => {
      const num = $('#draft-phone').value.replace(/[^\d]/g, '');
      const msg = $('#draft-message').value.trim();
      if (!msg) return showToast('Message draft khali hai');
      const url = `https://wa.me/${num}?text=${encodeURIComponent(msg)}`;
      Tasks.pushLog(`WHATSAPP DRAFT -> ${num || 'contact picker'}`);
      renderCommandLog();
      window.open(url, '_blank', 'noopener,noreferrer');
    });
    $('#sms-draft-btn').addEventListener('click', () => {
      const num = $('#draft-phone').value.trim();
      const msg = $('#draft-message').value.trim();
      if (!msg) return showToast('Message draft khali hai');
      Tasks.pushLog(`SMS DRAFT -> smsto:${num}`);
      renderCommandLog();
      window.location.href = `sms:${encodeURIComponent(num)}?body=${encodeURIComponent(msg)}`;
    });

    renderCommandLog();
  }

  /* ========================================================================
     SCREEN 5 — MEMORY VAULT CRUD
     ======================================================================== */
  function renderMemoryCategories() {
    const bar = $('#vault-cat-bar');
    const cats = ['ALL', ...MEMORY_CATEGORIES];
    bar.innerHTML = cats.map(c => `
      <button type="button" class="option-pill ${selectedCategory === c ? 'active' : ''}" data-vault-cat="${escapeHtml(c)}">
        ${escapeHtml(c)}
      </button>
    `).join('');
    $$('[data-vault-cat]').forEach(btn => {
      btn.addEventListener('click', () => {
        selectedCategory = btn.dataset.vaultCat;
        renderMemoryCategories();
        renderMemories();
      });
    });
  }

  function renderMemories() {
    const q = ($('#vault-search').value || '').trim().toLowerCase();
    let list = Store.listMemories();
    if (selectedCategory !== 'ALL') {
      list = list.filter(m => m.category === selectedCategory);
    }
    if (q) {
      list = list.filter(m =>
        m.title.toLowerCase().includes(q) ||
        m.content.toLowerCase().includes(q) ||
        m.category.toLowerCase().includes(q)
      );
    }

    const total = Store.listMemories().length;
    $('#vault-count').textContent = `${list.length} / ${total} RECORDS`;

    const grid = $('#vault-grid');
    if (!list.length) {
      grid.innerHTML = `<div class="glass-panel" style="padding:24px;border-radius:16px;text-align:center;color:var(--text-muted);grid-column:1/-1;">Koi memory record match nahi hua.</div>`;
      return;
    }

    grid.innerHTML = list.map(m => {
      const dateStr = (m.updated_at || '').slice(0, 10);
      return `
        <article class="glass-panel memory-card ${m.is_pinned ? 'pinned' : ''}">
          <div class="memory-head">
            <div>
              <div class="memory-cat">${escapeHtml(m.category)} ${m.is_pinned ? '• PINNED' : ''}</div>
              <h3 class="memory-title">${escapeHtml(m.title)}</h3>
            </div>
          </div>
          <p class="memory-content">${escapeHtml(m.content)}</p>
          <div class="memory-foot">
            <span>LOCAL • ${dateStr}</span>
            <div class="memory-actions">
              <button type="button" class="mini-action ${m.is_pinned ? 'active' : ''}" data-mem-pin="${m.id}">${m.is_pinned ? 'Unpin' : 'Pin'}</button>
              <button type="button" class="mini-action" data-mem-edit="${m.id}">Edit</button>
              <button type="button" class="mini-action del" data-mem-del="${m.id}">Del</button>
            </div>
          </div>
        </article>
      `;
    }).join('');

    $$('[data-mem-pin]').forEach(b => b.addEventListener('click', () => {
      Store.togglePinMemory(b.dataset.memPin);
      renderMemories();
    }));
    $$('[data-mem-edit]').forEach(b => b.addEventListener('click', () => {
      const rec = Store.listMemories().find(m => m.id === b.dataset.memEdit);
      if (rec) openMemoryModal(rec);
    }));
    $$('[data-mem-del]').forEach(b => b.addEventListener('click', () => {
      Store.deleteMemory(b.dataset.memDel);
      renderMemories();
      showToast('Memory deleted');
    }));
  }

  function openMemoryModal(record = null) {
    editingMemoryId = record ? record.id : null;
    $('#mem-modal-title').textContent = record ? 'EDIT MEMORY' : 'NEW MEMORY';
    $('#mem-title-input').value = record ? record.title : '';
    $('#mem-content-input').value = record ? record.content : '';
    $('#mem-cat-select').value = record ? record.category : MEMORY_CATEGORIES[0];
    $('#mem-pin-check').checked = record ? Boolean(record.is_pinned) : false;
    $('#memory-modal').classList.add('open');
    setTimeout(() => $('#mem-title-input').focus(), 80);
  }

  function closeMemoryModal() {
    $('#memory-modal').classList.remove('open');
    editingMemoryId = null;
  }

  function bindVault() {
    const catSelect = $('#mem-cat-select');
    catSelect.innerHTML = MEMORY_CATEGORIES.map(c => `<option value="${escapeHtml(c)}">${escapeHtml(c)}</option>`).join('');
    renderMemoryCategories();
    renderMemories();

    $('#vault-search').addEventListener('input', renderMemories);
    $('#vault-add-btn').addEventListener('click', () => openMemoryModal(null));
    $('#mem-cancel-btn').addEventListener('click', closeMemoryModal);
    $('#memory-modal').addEventListener('click', (e) => {
      if (e.target === $('#memory-modal')) closeMemoryModal();
    });

    $('#mem-save-btn').addEventListener('click', () => {
      const title = $('#mem-title-input').value.trim();
      const content = $('#mem-content-input').value.trim();
      const category = $('#mem-cat-select').value;
      const is_pinned = $('#mem-pin-check').checked;
      if (!title || !content) return showToast('Title aur content dono zaroori hain');

      if (editingMemoryId) {
        Store.updateMemory(editingMemoryId, { title, content, category, is_pinned });
        showToast('Memory updated');
      } else {
        Store.addMemory({ title, content, category, is_pinned });
        showToast('Memory saved locally');
      }
      closeMemoryModal();
      renderMemories();
    });

    $('#vault-export-btn').addEventListener('click', () => {
      const blob = new Blob([Store.exportMemoriesJson()], { type: 'application/json' });
      const a = document.createElement('a');
      a.href = URL.createObjectURL(blob);
      a.download = `ak-memory-vault-${new Date().toISOString().slice(0, 10)}.json`;
      a.click();
      URL.revokeObjectURL(a.href);
      showToast('Vault JSON exported');
    });
  }

  /* ========================================================================
     SCREEN 6 — ARCHITECT DOSSIER
     ======================================================================== */
  function renderDossier() {
    $('#dossier-name').textContent = ARCHITECT.name;
    $('#dossier-identity').textContent = ARCHITECT.identity;
    $('#dossier-motto').textContent = ARCHITECT.motto;

    $('#builds-grid').innerHTML = ARCHITECT.builds.map((b, i) => `
      <div class="build-card">
        <div>
          <div class="micro-label">NODE 0${i + 1}</div>
          <div class="build-name" style="margin-top:6px;">${escapeHtml(b.name)}</div>
          <span class="build-url">${escapeHtml(b.handle)}</span>
          ${b.quote ? `<div style="font-size:11.5px;color:var(--text-primary);font-style:italic;margin-top:8px;opacity:0.86;">“${escapeHtml(b.quote)}”</div>` : ''}
          <p class="build-desc">${escapeHtml(b.desc)}</p>
        </div>
        ${b.url ? `<a href="${b.url}" target="_blank" rel="noopener noreferrer" class="ak-btn secondary" style="width:100%;font-size:10px;">Open Endpoint ↗</a>` : `<span class="micro-label" style="color:var(--accent);">ACTIVE DEVELOPMENT</span>`}
      </div>
    `).join('');
  }

  /* ========================================================================
     60FPS MAIN RENDER LOOP
     ======================================================================== */
  function tick(ts) {
    if (!lastTs) lastTs = ts;
    const dt = Math.min(0.05, (ts - lastTs) / 1000);
    lastTs = ts;
    animTime += dt;

    // Smooth voice amplitude envelope
    const synthMod = voiceState === 'speaking'
      ? (0.35 + Math.abs(Math.sin(animTime * 9.5)) * 0.45 + Math.abs(Math.sin(animTime * 15.2)) * 0.25)
      : voiceState === 'listening'
        ? (0.30 + Math.abs(Math.sin(animTime * 4.2)) * 0.35)
        : 0;
    const target = Math.max(audioTarget * 0.55, synthMod);
    audioLevel += (target - audioLevel) * Math.min(1, dt * 10);

    const theme = getTheme(settings.themeId);

    // 1. Live animated background
    Bg.render(dt);

    // 2. Hero avatar on HUD
    if (activeScreen === 'hud') {
      Av.renderAvatar($('#hud-avatar-canvas'), {
        avatarId: settings.avatarId,
        theme,
        state: voiceState,
        audioLevel,
        time: animTime,
        withRing: true
      });
    }

    // 3. Live mini-previews in AK Studio
    if (activeScreen === 'studio' && studioCanvases.length) {
      for (let i = 0; i < studioCanvases.length; i++) {
        const item = studioCanvases[i];
        Av.renderAvatar(item.canvas, {
          avatarId: item.avatarId,
          theme,
          state: item.avatarId === settings.avatarId ? voiceState : 'idle',
          audioLevel: item.avatarId === settings.avatarId ? audioLevel : 0,
          time: animTime + i * 0.45,
          withRing: false
        });
      }
    }

    requestAnimationFrame(tick);
  }

  /* ========================================================================
     CLOCK & EVENT WIRING
     ======================================================================== */
  function startClock() {
    const update = () => {
      const now = new Date();
      $('#top-clock').textContent = now.toLocaleTimeString([], { hour: '2-digit', minute: '2-digit', hour12: false });
    };
    update();
    setInterval(update, 10000);
  }

  function init() {
    injectLogos();
    Bg.init($('#bg-canvas'));
    Bg.setIntensity(settings.bgIntensity);
    applyTheme(settings.themeId);
    applyMode(settings.modeId, false);
    updateAvatarCaption();
    renderChat();
    renderEngineBadge();
    renderAvatarGrid();
    renderThemeGrid();
    bindStudioControls();
    bindCommandCore();
    bindVault();
    renderDossier();
    startClock();
    runBootSequence();

    // Topbar brand -> Architect Dossier
    $('#brand-btn').addEventListener('click', () => navigate('dossier'));

    // Bottom Dock navigation
    $$('.dock-item').forEach(btn => {
      btn.addEventListener('click', () => navigate(btn.dataset.screen));
    });

    // Mode Pills
    $$('.mode-pill').forEach(btn => {
      btn.addEventListener('click', () => applyMode(btn.dataset.mode, true));
    });

    // Auto-Talk toggle
    const autoBtn = $('#auto-talk-btn');
    autoBtn.classList.toggle('active', Boolean(settings.autoTalk));
    autoBtn.addEventListener('click', () => {
      settings = Store.saveSettings({ autoTalk: !settings.autoTalk });
      autoBtn.classList.toggle('active', settings.autoTalk);
      showToast(settings.autoTalk ? 'Hands-Free Auto-Talk ON' : 'Hands-Free Auto-Talk OFF');
    });

    // Mic Core Button
    $('#mic-btn').addEventListener('click', triggerMic);

    // Chat Drawer Toggle & Input
    $('#drawer-toggle-btn').addEventListener('click', () => toggleDrawer());
    $('#drawer-close-btn').addEventListener('click', () => toggleDrawer(false));

    const sendChat = () => {
      const inp = $('#chat-input');
      const v = inp.value.trim();
      if (!v) return;
      inp.value = '';
      handleUserMessage(v);
    };
    $('#chat-send-btn').addEventListener('click', sendChat);
    $('#chat-input').addEventListener('keydown', (e) => {
      if (e.key === 'Enter' && !e.shiftKey) {
        e.preventDefault();
        sendChat();
      }
    });

    // Quick Chat Chips
    $$('[data-chip]').forEach(chip => {
      chip.addEventListener('click', () => {
        const val = chip.dataset.chip;
        if (val.endsWith(': ')) {
          const inp = $('#chat-input');
          inp.value = val;
          inp.focus();
        } else {
          handleUserMessage(val);
        }
      });
    });

    // Initial HUD greeting
    const lastAk = [...chatHistory].reverse().find(m => m.role === 'ak');
    if (lastAk) updateHudLine(lastAk.text);

    requestAnimationFrame(tick);
  }

  document.addEventListener('DOMContentLoaded', init);
})();
