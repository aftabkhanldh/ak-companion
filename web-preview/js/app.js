/**
 * RUAK Part 2 — 1:1 Interactive Web Preview Controller
 */
(function () {
  const { THEMES, AVATARS, MODES, ROUTES, PERMISSION_GROUPS, MEMORY_CATEGORIES, ARCHITECT, getTheme, getMode, getAvatar } = window.RUAKConfig;
  const Store = window.RUAKStore;
  const Bg = window.RUAKBackground;
  const Av = window.RUAKAvatars;
  const AI = window.RUAKAI;
  const Tasks = window.RUAKTasks;

  let settings = Store.getSettings();
  let perms = Store.getPermissions();
  let chatHistory = Store.listChat();
  let activeRoute = 'home';
  let activeStudioTab = 'avatars';
  let carouselIndex = Math.max(0, AVATARS.findIndex(a => a.id === settings.avatarId));
  let carouselCanvases = [];
  let themeCanvases = [];
  let voiceState = 'idle'; // idle | listening | thinking | speaking | calm
  let audioLevel = 0, audioTarget = 0, animTime = 0, lastTs = 0;
  let selectedVaultCat = 'All';
  let editingMemId = null;
  let editingTaskId = null;
  let activeToolSheet = null;
  let toastTimer = null;
  let splashRaf = null;
  let micSimTimer = null;

  const $ = (s) => document.querySelector(s);
  const $$ = (s) => Array.from(document.querySelectorAll(s));
  const esc = (s) => String(s || '').replace(/&/g, '&amp;').replace(/</g, '&lt;').replace(/>/g, '&gt;').replace(/"/g, '&quot;');

  function showToast(msg, ms = 2400) {
    const el = $('#toast');
    if (!el) return;
    el.textContent = msg;
    el.classList.add('show');
    clearTimeout(toastTimer);
    toastTimer = setTimeout(() => el.classList.remove('show'), ms);
  }

  /* ========================================================================
     3.5-SECOND CINEMATIC INTRO SPLASH (ZERO LOADING BAR)
     ======================================================================== */
  function drawSplashRings(progress) {
    const c = $('#splash-ring-canvas');
    if (!c) return;
    const dpr = Math.min(window.devicePixelRatio || 1, 2);
    const sz = 268;
    if (c.width !== sz * dpr) { c.width = sz * dpr; c.height = sz * dpr; }
    const ctx = c.getContext('2d');
    ctx.setTransform(dpr, 0, 0, dpr, 0, 0);
    ctx.clearRect(0, 0, sz, sz);
    if (progress <= 0) return;

    const ease = 1 - Math.pow(1 - progress, 3);
    const cx = sz / 2, cy = sz / 2;
    const rOuter = sz * 0.48, rMid = sz * 0.42, rInner = sz * 0.36;
    const sweep = Math.PI * 2 * ease;

    ctx.save(); ctx.translate(cx, cy); ctx.rotate((-55 + 55 * ease) * Math.PI / 180);
    ctx.strokeStyle = `rgba(124,138,158,${(0.42 * ease).toFixed(3)})`; ctx.lineWidth = 1;
    ctx.beginPath(); ctx.arc(0, 0, rOuter, -Math.PI / 2, -Math.PI / 2 + sweep); ctx.stroke();
    ctx.restore();

    ctx.save(); ctx.translate(cx, cy); ctx.rotate((75 - 75 * ease) * Math.PI / 180);
    ctx.strokeStyle = `rgba(226,180,110,${(0.55 * ease).toFixed(3)})`; ctx.lineWidth = 1.3;
    ctx.beginPath(); ctx.arc(0, 0, rMid, 0, sweep * 0.72); ctx.stroke();
    ctx.restore();

    ctx.strokeStyle = `rgba(46,59,80,${(0.75 * ease).toFixed(3)})`; ctx.lineWidth = 0.9;
    ctx.beginPath(); ctx.arc(cx, cy, rInner, Math.PI / 2, Math.PI / 2 + sweep); ctx.stroke();

    const visibleTicks = Math.floor(60 * ease);
    for (let i = 0; i < visibleTicks; i++) {
      const a = (i * 6 - 90) * Math.PI / 180;
      const major = i % 5 === 0;
      const r0 = rOuter - (major ? 9 : 4), r1 = rOuter + 1;
      ctx.strokeStyle = major ? `rgba(226,180,110,${(0.68 * ease).toFixed(3)})` : `rgba(124,138,158,${(0.32 * ease).toFixed(3)})`;
      ctx.lineWidth = major ? 1.3 : 0.8;
      ctx.beginPath();
      ctx.moveTo(cx + Math.cos(a) * r0, cy + Math.sin(a) * r0);
      ctx.lineTo(cx + Math.cos(a) * r1, cy + Math.sin(a) * r1);
      ctx.stroke();
    }
  }

  function startSplash() {
    const splash = $('#splash-screen');
    splash.classList.remove('hidden', 'exiting', 'playing');
    void splash.offsetWidth;
    splash.classList.add('playing');
    const start = performance.now();
    if (splashRaf) cancelAnimationFrame(splashRaf);
    const loop = (now) => {
      const elapsed = now - start;
      const ringP = Math.max(0, Math.min(1, (elapsed - 500) / 1300));
      drawSplashRings(ringP);
      if (elapsed < 2200) splashRaf = requestAnimationFrame(loop);
    };
    splashRaf = requestAnimationFrame(loop);
  }

  function enterFromSplash() {
    const splash = $('#splash-screen');
    splash.classList.add('exiting');
    setTimeout(() => { splash.classList.add('hidden'); }, 440);
  }

  /* ========================================================================
     STATUS CAPSULE & MODE DIAL
     ======================================================================== */
  function updateStatusCapsule() {
    const cap = $('#status-capsule');
    const lbl = $('#status-label');
    const hasKey = Boolean(Store.getApiKey());
    let text = 'KEY REQUIRED';
    let cls = 'status-capsule';
    if (voiceState === 'listening') { text = 'LISTENING'; cls += ' listening'; }
    else if (voiceState === 'thinking') { text = 'THINKING'; cls += ' thinking'; }
    else if (voiceState === 'speaking') { text = 'SPEAKING'; }
    else if (hasKey) { text = 'STANDBY'; }
    else { text = 'KEY REQUIRED'; cls += ' key-required'; }
    cap.className = cls;
    lbl.textContent = text;
  }

  function setVoiceState(s) {
    voiceState = s;
    $('#mic-btn').classList.toggle('listening', s === 'listening');
    audioTarget = s === 'listening' ? 0.85 : s === 'speaking' ? 0.90 : s === 'thinking' ? 0.35 : 0;
    updateStatusCapsule();
  }

  function renderModeDial() {
    const idx = Math.max(0, MODES.findIndex(m => m.id === settings.modeId));
    const arc = $('#mode-dial-active-arc');
    const totalLen = arc.dataset.len ? parseFloat(arc.dataset.len) : $('#mode-dial-base-arc').getTotalLength();
    arc.dataset.len = totalLen;
    const segLen = totalLen / 4;
    const pad = segLen * 0.14;
    arc.style.strokeDasharray = `${(segLen - pad * 2).toFixed(1)} ${totalLen.toFixed(1)}`;
    arc.style.strokeDashoffset = `${(-(idx * segLen + pad)).toFixed(1)}`;
    $$('.mode-stop').forEach(b => b.classList.toggle('active', b.dataset.mode === settings.modeId));
    document.documentElement.style.setProperty('--mode-tint', getMode(settings.modeId).tint);
  }

  /* ========================================================================
     NAVIGATION & CATEGORIZED DRAWER
     ======================================================================== */
  const ICONS = {
    home: '<path d="M3 10.5L12 3l9 7.5V20a1 1 0 0 1-1 1h-5v-6H9v6H4a1 1 0 0 1-1-1z"/>',
    studio: '<rect x="3" y="3" width="8" height="8"/><rect x="13" y="3" width="8" height="8"/><rect x="3" y="13" width="8" height="8"/><rect x="13" y="13" width="8" height="8"/>',
    environments: '<circle cx="12" cy="12" r="9"/><path d="M12 3v18M3 12h18"/>',
    voice_lab: '<path d="M3 12h2M7 8v8M11 5v14M15 8v8M19 10v4"/>',
    tasks: '<rect x="4" y="4" width="16" height="16"/><path d="M8 12l3 3 5-6"/>',
    notes: '<path d="M5 4h14v16H5zM9 9h6M9 13h6M9 17h4"/>',
    routines: '<circle cx="12" cy="12" r="9"/><path d="M12 7v5l3 2"/>',
    vault: '<path d="M12 3l8 3.5V12c0 4.8-3.4 8-8 9.5C7.4 20 4 16.8 4 12V6.5z"/>',
    history: '<circle cx="12" cy="12" r="9"/><path d="M12 8v4l2.5 2.5"/>',
    ai_setup: '<circle cx="8" cy="15" r="4"/><path d="M11 12l8-8M16 7l2 2"/>',
    permissions: '<rect x="5" y="11" width="14" height="9"/><path d="M8 11V8a4 4 0 0 1 8 0v3"/>',
    overlay: '<polygon points="12 3 21 8 12 13 3 8"/><path d="M3 12.5l9 5 9-5M3 17l9 5 9-5"/>',
    preferences: '<path d="M4 6h16M4 12h16M4 18h16"/><circle cx="9" cy="6" r="2"/><circle cx="15" cy="12" r="2"/><circle cx="10" cy="18" r="2"/>',
    dossier: '<circle cx="12" cy="8" r="4"/><path d="M5 20a7 7 0 0 1 14 0"/>'
  };

  function renderDrawer() {
    const groups = ['COMPANION', 'UTILITIES', 'MEMORY & INTELLIGENCE', 'SYSTEM'];
    $('#drawer-groups').innerHTML = groups.map(cat => `
      <div class="drawer-group">
        <div class="drawer-group-label">${cat}</div>
        ${ROUTES.filter(r => r.category === cat).map(r => `
          <button type="button" class="drawer-item ${activeRoute === r.id ? 'active' : ''}" data-route="${r.id}">
            <svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.75" stroke-linecap="square">${ICONS[r.id] || ICONS.home}</svg>
            <span>${esc(r.label)}</span>
          </button>
        `).join('')}
      </div>
    `).join('');
    $$('[data-route]').forEach(btn => btn.addEventListener('click', () => {
      openDrawer(false);
      navigateRoute(btn.dataset.route);
    }));
  }

  function openDrawer(show) {
    $('#nav-drawer').classList.toggle('open', show);
    $('#drawer-backdrop').classList.toggle('open', show);
    $('#dock-menu-btn').classList.toggle('active', show);
  }

  function navigateRoute(routeId) {
    activeRoute = routeId;
    const screenMap = {
      home: 'home',
      studio: 'studio', environments: 'studio', voice_lab: 'studio',
      tasks: 'tasks', notes: 'tasks', routines: 'tasks',
      vault: 'vault',
      dossier: 'dossier',
      ai_setup: 'module', history: 'module', permissions: 'module', overlay: 'module', preferences: 'module'
    };
    const screen = screenMap[routeId] || 'home';
    $$('.screen').forEach(el => {
      const isTarget = el.id === `screen-${screen}`;
      el.classList.toggle('active', isTarget);
      if (isTarget) el.scrollTop = 0;
    });
    window.scrollTo(0, 0);

    if (routeId === 'studio') selectStudioTab('avatars', false);
    if (routeId === 'environments') selectStudioTab('themes', false);
    if (routeId === 'voice_lab') selectStudioTab('voice', false);

    if (screen === 'tasks') {
      $('#tasks-hub-view').style.display = routeId === 'tasks' ? 'flex' : 'none';
      $('#notes-view').style.display = routeId === 'notes' ? 'flex' : 'none';
      $('#routines-view').style.display = routeId === 'routines' ? 'flex' : 'none';
      refreshTaskSubtitles();
      if (routeId === 'notes') renderTasks();
      if (routeId === 'routines') renderRoutines();
    }

    const routeMeta = ROUTES.find(r => r.id === routeId) || ROUTES[0];
    $$('.dock-item[data-tab]').forEach(b => b.classList.toggle('active', b.dataset.tab === routeMeta.tab));
    if (screen === 'module') renderModuleRoute(routeId);
    if (screen === 'vault') renderMemories();
    if (screen === 'studio' && activeStudioTab === 'themes') paintThemeSwatches();
    renderDrawer();
  }

  /* ========================================================================
     STUDIO — SEGMENTED HUB (AVATARS CAROUSEL | THEMES 2-COL | VOICE LAB)
     ======================================================================== */
  function selectStudioTab(tab, updateRoute = true) {
    activeStudioTab = tab;
    if (updateRoute) {
      activeRoute = tab === 'themes' ? 'environments' : tab === 'voice' ? 'voice_lab' : 'studio';
    }
    $$('[data-studio-tab]').forEach(b => b.classList.toggle('active', b.dataset.studioTab === tab));
    $$('.studio-pane').forEach(p => p.classList.toggle('active', p.id === `studio-pane-${tab}`));
    if (tab === 'avatars') updateCarouselTransform();
    if (tab === 'themes') requestAnimationFrame(paintThemeSwatches);
    if (updateRoute) renderDrawer();
  }

  function renderAvatarCarousel() {
    const track = $('#avatar-carousel-track');
    track.innerHTML = AVATARS.map(a => {
      const isAct = settings.avatarId === a.id;
      return `
        <div class="avatar-slide">
          <div class="ceramic-panel avatar-stage-box ${isAct ? 'active' : ''}">
            <canvas data-carousel-avatar="${a.id}"></canvas>
            ${isAct ? '<span class="active-corner-badge">ACTIVE</span>' : ''}
          </div>
          <div class="avatar-meta">
            <div class="avatar-meta-name">${esc(a.name)}</div>
            <div class="avatar-meta-desc">${esc(a.summary)}</div>
          </div>
          <button type="button" class="activate-cta ${isAct ? 'is-active' : ''}" data-activate-avatar="${a.id}" ${isAct ? 'disabled' : ''}>
            ${isAct ? 'ACTIVE ON HOME' : 'ACTIVATE'}
          </button>
        </div>
      `;
    }).join('');

    carouselCanvases = $$('[data-carousel-avatar]').map(c => ({ canvas: c, avatarId: c.dataset.carouselAvatar }));
    $$('[data-activate-avatar]').forEach(btn => btn.addEventListener('click', () => {
      const id = btn.dataset.activateAvatar;
      settings = Store.saveSettings({ avatarId: id });
      renderAvatarCarousel();
      showToast(`${getAvatar(id).name} activated`);
    }));

    $('#avatar-dots').innerHTML = AVATARS.map((_, i) => `<button type="button" class="rail-dot ${i === carouselIndex ? 'active' : ''}" data-dot="${i}" aria-label="Avatar ${i + 1}"></button>`).join('');
    $$('[data-dot]').forEach(d => d.addEventListener('click', () => goCarousel(parseInt(d.dataset.dot, 10))));
    updateCarouselTransform();
  }

  function goCarousel(idx) {
    carouselIndex = Math.max(0, Math.min(AVATARS.length - 1, idx));
    updateCarouselTransform();
  }

  function updateCarouselTransform() {
    const track = $('#avatar-carousel-track');
    if (track) track.style.transform = `translateX(${-carouselIndex * 100}%)`;
    $$('[data-dot]').forEach((d, i) => d.classList.toggle('active', i === carouselIndex));
    const prev = $('#avatar-prev-btn'), next = $('#avatar-next-btn');
    if (prev) prev.disabled = carouselIndex === 0;
    if (next) next.disabled = carouselIndex === AVATARS.length - 1;
  }

  function bindCarouselSwipe() {
    const vp = $('#avatar-carousel-viewport');
    let startX = null;
    vp.addEventListener('pointerdown', (e) => { startX = e.clientX; });
    vp.addEventListener('pointerup', (e) => {
      if (startX === null) return;
      const dx = e.clientX - startX;
      startX = null;
      if (dx < -45) goCarousel(carouselIndex + 1);
      else if (dx > 45) goCarousel(carouselIndex - 1);
    });
    vp.addEventListener('pointercancel', () => { startX = null; });
  }

  function applyTheme(id) {
    const t = getTheme(id);
    settings = Store.saveSettings({ themeId: t.id });
    document.documentElement.setAttribute('data-theme', t.id);
    Bg.setTheme(t.id);
    renderThemes();
  }

  function renderThemes() {
    $('#theme-grid').innerHTML = THEMES.map(t => `
      <button type="button" class="ceramic-tile theme-swatch-card ${settings.themeId === t.id ? 'active' : ''}" data-theme-pick="${t.id}">
        <canvas class="theme-swatch-canvas" data-theme-canvas="${t.id}"></canvas>
        <div class="theme-card-title">${esc(t.name)}</div>
        <div class="theme-card-desc">${esc(t.desc)}</div>
      </button>
    `).join('');
    themeCanvases = $$('[data-theme-canvas]').map(c => ({ canvas: c, theme: getTheme(c.dataset.themeCanvas) }));
    $$('[data-theme-pick]').forEach(b => b.addEventListener('click', () => {
      applyTheme(b.dataset.themePick);
      showToast(`${getTheme(b.dataset.themePick).name} applied`);
    }));
    paintThemeSwatches();
  }

  function paintThemeSwatches() {
    themeCanvases.forEach(item => Av.renderThemeSwatch(item.canvas, item.theme));
  }

  /* ========================================================================
     REPLY SLOT, CHAT SHEET & VOICE INTERACTION
     ======================================================================== */
  function updateReplySlot() {
    const slot = $('#reply-slot');
    const lastReply = [...chatHistory].reverse().find(m => m.role === 'ruak');
    if (lastReply && lastReply.text) {
      slot.textContent = lastReply.text;
      slot.classList.add('visible');
    } else {
      slot.textContent = '';
      slot.classList.remove('visible');
    }
  }

  function renderChat() {
    const box = $('#chat-messages');
    if (!chatHistory.length) {
      box.innerHTML = `<div class="chat-empty">No messages yet. Speak or type below to start.</div>`;
      return;
    }
    box.innerHTML = chatHistory.map(m => `
      <div class="msg ${m.role === 'user' ? 'user' : ''}">
        <div>${esc(m.text)}</div>
        <div class="msg-meta">${m.role === 'user' ? 'You' : 'RUAK'} · ${esc(m.ts)}</div>
      </div>
    `).join('');
    box.scrollTop = box.scrollHeight;
  }

  function appendChat(role, text) {
    const msg = {
      id: Date.now() + '_' + Math.random().toString(36).slice(2, 6),
      role,
      text,
      ts: new Date().toLocaleTimeString([], { hour: '2-digit', minute: '2-digit', hour12: false })
    };
    chatHistory.push(msg);
    Store.saveChat(chatHistory);
    renderChat();
    updateReplySlot();
  }

  function openChatSheet(show) {
    $('#chat-sheet').classList.toggle('open', show);
    $('#chat-sheet-backdrop').classList.toggle('open', show);
    if (show) { renderChat(); setTimeout(() => $('#chat-input').focus(), 200); }
  }

  async function handleUserMessage(raw) {
    const text = (raw || '').trim();
    if (!text) return;
    appendChat('user', text);

    const cmd = AI.parseCommand(text);
    if (cmd) {
      let reply = '';
      if (cmd.type === 'torch') {
        const on = Tasks.toggleTorch(cmd.on);
        syncTorchUi(on);
        reply = on ? 'Flashlight on kar di.' : 'Flashlight band kar di.';
      } else if (cmd.type === 'timer') {
        Tasks.setTimer(cmd.seconds, updateTimerUi);
        Tasks.startTimer(updateTimerUi, () => showToast('Timer complete'));
        reply = `Timer set hai: ${cmd.label}.`;
      } else if (cmd.type === 'add_task') {
        Store.addTask(cmd.text); renderTasks(); refreshTaskSubtitles();
        reply = `Notes mein add kar diya: "${cmd.text}"`;
      } else if (cmd.type === 'add_memory') {
        Store.addMemory({ category: 'Custom Notes', title: cmd.content.slice(0, 32), content: cmd.content });
        renderMemories();
        reply = 'Vault mein save kar diya.';
      } else if (cmd.type === 'search') {
        window.open(`https://www.google.com/search?q=${encodeURIComponent(cmd.query)}`, '_blank', 'noopener,noreferrer');
        reply = `Search khol diya: ${cmd.query}.`;
      } else if (cmd.type === 'theme') {
        applyTheme(cmd.themeId);
        reply = `Theme shift kar diya: ${getTheme(cmd.themeId).name}.`;
      }
      appendChat('ruak', reply);
      if (settings.autoTalk) speakOut(reply);
      return;
    }

    setVoiceState('thinking');
    try {
      const pinned = Store.listMemories().filter(m => m.is_pinned).slice(0, 6);
      const reply = await AI.generateReply({
        text,
        modeId: settings.modeId,
        history: chatHistory,
        pinned,
        apiKey: Store.getApiKey(),
        model: settings.geminiModel
      });
      appendChat('ruak', reply);
      if (settings.autoTalk) speakOut(reply);
      else setVoiceState('idle');
    } catch {
      appendChat('ruak', 'Connection error aaya hai. Key ya network check karo.');
      showToast('Could not reach AI service');
      setVoiceState('idle');
    }
  }

  function speakOut(text) {
    setVoiceState('speaking');
    AI.speak(text, settings, {
      onStart: () => setVoiceState('speaking'),
      onEnd: () => setVoiceState('idle')
    });
  }

  function handleMicTap() {
    clearTimeout(micSimTimer);
    if (voiceState === 'listening') {
      AI.stopListening();
      setVoiceState('idle');
      return;
    }
    AI.stopSpeaking();
    const started = AI.startListening({
      lang: settings.voiceLang,
      onStart: () => setVoiceState('listening'),
      onResult: (t) => handleUserMessage(t),
      onError: () => setVoiceState('idle'),
      onEnd: () => { if (voiceState === 'listening') setVoiceState('idle'); }
    });
    if (!started) {
      setVoiceState('listening');
      showToast('Listening preview — tap again to stop');
      micSimTimer = setTimeout(() => {
        setVoiceState('thinking');
        micSimTimer = setTimeout(() => {
          setVoiceState('speaking');
          micSimTimer = setTimeout(() => setVoiceState('idle'), 1800);
        }, 1200);
      }, 2200);
    }
  }

  /* ========================================================================
     TASKS TELEMETRY, 9-TOOL GRID, TOOL SHEETS, NOTES & ROUTINES
     ======================================================================== */
  function readRealBattery() {
    if (!navigator.getBattery) return;
    navigator.getBattery().then(b => {
      const update = () => {
        $('#tele-batt-lbl').textContent = b.charging ? 'CHARGING' : 'BATTERY';
        $('#tele-batt-val').textContent = `${Math.round(b.level * 100)}%`;
      };
      update();
      b.addEventListener('levelchange', update);
      b.addEventListener('chargingchange', update);
    }).catch(() => {});
  }

  function syncTorchUi(on) {
    $('#tele-torch-val').textContent = on ? 'ON' : 'OFF';
    $('#tele-torch-wrap').classList.toggle('lit', on);
    $('#tool-torch-tile').classList.toggle('active', on);
    $('#tool-torch-sub').textContent = on ? 'Active' : 'Tap to toggle';
  }

  function updateTimerUi(disp, running) {
    const sub = $('#tool-timer-sub');
    if (sub) sub.textContent = running ? disp : 'Countdown';
    const readout = $('#sheet-timer-readout');
    if (readout) readout.textContent = disp;
    const btn = $('#sheet-timer-start');
    if (btn) btn.textContent = running ? 'Pause' : 'Start';
  }

  function refreshTaskSubtitles() {
    const tasks = Store.listTasks();
    const routines = Store.listRoutines();
    $('#tele-vol-val').textContent = `${Tasks.getMediaVolume()}%`;
    $('#tool-apps-sub').textContent = `${Tasks.getApps().length} apps`;
    $('#tool-notes-sub').textContent = tasks.length ? `${tasks.length} items` : 'Empty';
    $('#tool-routines-sub').textContent = routines.length ? `${routines.length} saved` : 'No routines yet';
    syncTorchUi(Tasks.isTorchOn());
  }

  function openToolSheet(kind) {
    activeToolSheet = kind;
    const titleEl = $('#tool-sheet-title');
    const body = $('#tool-sheet-body');

    if (kind === 'alarm') {
      titleEl.textContent = 'Alarm & Timer';
      const ts = Tasks.getTimerState();
      body.innerHTML = `
        <div id="sheet-timer-readout" style="font-family:var(--font-display);font-size:38px;font-weight:600;color:var(--accent)">${Tasks.formatDuration(ts.remaining)}</div>
        <div class="pill-wrap">
          <button type="button" class="pill-btn" data-tpreset="300">5m</button>
          <button type="button" class="pill-btn" data-tpreset="900">15m</button>
          <button type="button" class="pill-btn" data-tpreset="1500">25m</button>
          <button type="button" class="pill-btn" data-tpreset="3000">50m</button>
        </div>
        <div class="row-gap">
          <input id="sheet-custom-min" type="number" min="1" max="240" class="ruak-input" placeholder="Custom minutes" />
          <button type="button" id="sheet-custom-set" class="ruak-btn secondary">Set</button>
        </div>
        <div class="row-gap">
          <button type="button" id="sheet-timer-start" class="ruak-btn solid" style="flex:1">${ts.running ? 'Pause' : 'Start'}</button>
          <button type="button" id="sheet-timer-reset" class="ruak-btn secondary">Reset</button>
        </div>
        <div style="height:1px;background:var(--border);margin:4px 0"></div>
        <div class="row-gap">
          <input id="sheet-alarm-time" type="time" class="ruak-input" value="07:00" />
          <button type="button" id="sheet-alarm-set" class="ruak-btn secondary">Set Alarm</button>
        </div>
      `;
      $$('[data-tpreset]').forEach(b => b.addEventListener('click', () => Tasks.setTimer(parseInt(b.dataset.tpreset, 10), updateTimerUi)));
      $('#sheet-custom-set').addEventListener('click', () => {
        const m = parseInt($('#sheet-custom-min').value, 10);
        if (m > 0) { Tasks.setTimer(m * 60, updateTimerUi); showToast(`Timer set for ${m} min`); }
      });
      $('#sheet-timer-start').addEventListener('click', () => {
        if (Tasks.getTimerState().running) {
          Tasks.stopTimer(); updateTimerUi(Tasks.formatDuration(Tasks.getTimerState().remaining), false);
        } else {
          Tasks.startTimer(updateTimerUi, () => showToast('Timer complete'));
        }
      });
      $('#sheet-timer-reset').addEventListener('click', () => Tasks.setTimer(25 * 60, updateTimerUi));
      $('#sheet-alarm-set').addEventListener('click', () => showToast(`Alarm prepared for ${$('#sheet-alarm-time').value || '07:00'}`));
    } else if (kind === 'dialer') {
      titleEl.textContent = 'Dialer & Calls';
      body.innerHTML = `
        <div class="row-gap">
          <input id="sheet-dial-input" class="ruak-input" placeholder="Name or phone number" />
          <button type="button" id="sheet-dial-btn" class="ruak-btn solid">Call</button>
        </div>
        <div style="font-size:14px;color:var(--text-secondary)">Grant Contacts access in Permissions to search saved contacts on device.</div>
      `;
      $('#sheet-dial-btn').addEventListener('click', () => {
        const val = $('#sheet-dial-input').value.trim();
        if (!val) return showToast('Enter a number first');
        const digits = val.replace(/[^\d+]/g, '');
        if (digits) window.location.href = `tel:${digits}`;
        showToast(`Dialing ${val}`);
      });
    } else if (kind === 'apps') {
      titleEl.textContent = 'App Launcher';
      const allApps = Tasks.getApps();
      body.innerHTML = `
        <input id="sheet-app-search" class="ruak-input" placeholder="Search installed apps" />
        <div id="sheet-app-list" style="display:flex;flex-direction:column;gap:7px"></div>
      `;
      const paint = (q = '') => {
        const ql = q.trim().toLowerCase();
        const hits = allApps.filter(a => !ql || a.label.toLowerCase().includes(ql));
        $('#sheet-app-list').innerHTML = hits.length
          ? hits.map(a => `<button type="button" class="tool-list-row" data-launch-app="${esc(a.label)}"><span>${esc(a.label)}</span><span class="page-eyebrow">Open</span></button>`).join('')
          : `<div style="color:var(--text-secondary)">No matching apps</div>`;
        $$('[data-launch-app]').forEach(b => b.addEventListener('click', () => {
          const app = allApps.find(x => x.label === b.dataset.launchApp);
          closeToolSheet();
          if (app && app.scheme) window.open(app.scheme, '_blank', 'noopener,noreferrer');
          showToast(`Opened ${b.dataset.launchApp}`);
        }));
      };
      paint();
      $('#sheet-app-search').addEventListener('input', (e) => paint(e.target.value));
    } else if (kind === 'controls') {
      titleEl.textContent = 'Device Controls';
      body.innerHTML = `
        <div class="slider-row">
          <div class="slider-meta"><span>Media Volume</span><span id="sheet-mvol-val" style="color:var(--accent)">${Tasks.getMediaVolume()}%</span></div>
          <input id="sheet-mvol" class="ruak-slider" type="range" min="0" max="100" value="${Tasks.getMediaVolume()}" />
        </div>
        <div class="slider-row">
          <div class="slider-meta"><span>Ring Volume</span><span id="sheet-rvol-val" style="color:var(--accent)">${Tasks.getRingVolume()}%</span></div>
          <input id="sheet-rvol" class="ruak-slider" type="range" min="0" max="100" value="${Tasks.getRingVolume()}" />
        </div>
        <button type="button" id="sheet-lock-btn" class="ruak-btn" style="width:100%">LOCK SCREEN NOW</button>
        <div class="pill-wrap">
          ${['Wi-Fi', 'Bluetooth', 'Display', 'Sound', 'Battery'].map(s => `<button type="button" class="pill-btn" data-sys-panel="${s}">${s}</button>`).join('')}
        </div>
      `;
      $('#sheet-mvol').addEventListener('input', (e) => {
        const v = Tasks.setMediaVolume(e.target.value);
        $('#sheet-mvol-val').textContent = `${v}%`;
        $('#tele-vol-val').textContent = `${v}%`;
      });
      $('#sheet-rvol').addEventListener('input', (e) => {
        const v = Tasks.setRingVolume(e.target.value);
        $('#sheet-rvol-val').textContent = `${v}%`;
      });
      $('#sheet-lock-btn').addEventListener('click', () => {
        showToast(perms.deviceAdmin || perms.accessibility ? 'Screen lock command sent' : 'Enable Device Administrator in Permissions first');
      });
      $$('[data-sys-panel]').forEach(b => b.addEventListener('click', () => showToast(`Opened ${b.dataset.sysPanel} panel`)));
    } else if (kind === 'web') {
      titleEl.textContent = 'Web & Search';
      body.innerHTML = `
        <div class="row-gap">
          <input id="sheet-web-input" class="ruak-input" placeholder="Search query or URL" />
          <button type="button" id="sheet-web-open" class="ruak-btn solid">Open</button>
        </div>
      `;
      const go = () => {
        const q = $('#sheet-web-input').value.trim();
        if (!q) return;
        const url = /^https?:\/\//i.test(q) ? q : `https://www.google.com/search?q=${encodeURIComponent(q)}`;
        window.open(url, '_blank', 'noopener,noreferrer');
        closeToolSheet();
      };
      $('#sheet-web-open').addEventListener('click', go);
      $('#sheet-web-input').addEventListener('keydown', (e) => { if (e.key === 'Enter') go(); });
    } else if (kind === 'messaging') {
      titleEl.textContent = 'Messaging';
      body.innerHTML = `
        <input id="sheet-msg-phone" class="ruak-input" placeholder="Phone number (optional)" />
        <input id="sheet-msg-body" class="ruak-input" placeholder="Message draft" />
        <div class="row-gap">
          <button type="button" id="sheet-wa-btn" class="ruak-btn solid" style="flex:1">WhatsApp</button>
          <button type="button" id="sheet-sms-btn" class="ruak-btn secondary" style="flex:1">SMS</button>
        </div>
      `;
      $('#sheet-wa-btn').addEventListener('click', () => {
        const num = $('#sheet-msg-phone').value.replace(/\D/g, '');
        const txt = encodeURIComponent($('#sheet-msg-body').value.trim());
        window.open(`https://wa.me/${num}${txt ? `?text=${txt}` : ''}`, '_blank', 'noopener,noreferrer');
        closeToolSheet();
      });
      $('#sheet-sms-btn').addEventListener('click', () => {
        const num = $('#sheet-msg-phone').value.replace(/[^\d+]/g, '');
        const txt = encodeURIComponent($('#sheet-msg-body').value.trim());
        window.location.href = `sms:${num}${txt ? `?body=${txt}` : ''}`;
        closeToolSheet();
      });
    }

    $('#tool-sheet').classList.add('open');
    $('#tool-sheet-backdrop').classList.add('open');
  }

  function closeToolSheet() {
    activeToolSheet = null;
    $('#tool-sheet').classList.remove('open');
    $('#tool-sheet-backdrop').classList.remove('open');
  }

  function renderTasks() {
    const list = Store.listTasks();
    const box = $('#task-list');
    if (!list.length) {
      box.innerHTML = `
        <div class="ceramic-panel empty-box">
          <div>No notes or tasks yet</div>
          <button type="button" class="ruak-btn" id="notes-empty-cta">+ New Note</button>
        </div>
      `;
      const btn = $('#notes-empty-cta');
      if (btn) btn.addEventListener('click', () => $('#new-task-input').focus());
      return;
    }
    box.innerHTML = list.map(t => `
      <div class="task-item ${t.done ? 'done' : ''}">
        <input type="checkbox" class="task-check" data-t-toggle="${t.id}" ${t.done ? 'checked' : ''} />
        <span style="flex:1">${esc(t.text)}</span>
        <button type="button" class="pill-btn" data-t-edit="${t.id}" style="padding:4px 8px">Edit</button>
        <button type="button" data-t-del="${t.id}" style="color:var(--text-secondary);font-size:18px;padding:0 4px">&times;</button>
      </div>
    `).join('');
    $$('[data-t-toggle]').forEach(el => el.addEventListener('change', () => { Store.toggleTask(el.dataset.tToggle); renderTasks(); }));
    $$('[data-t-edit]').forEach(el => el.addEventListener('click', () => {
      const hit = list.find(x => x.id === el.dataset.tEdit);
      if (!hit) return;
      editingTaskId = hit.id;
      $('#new-task-input').value = hit.text;
      $('#add-task-btn').textContent = 'Save';
      $('#new-task-input').focus();
    }));
    $$('[data-t-del]').forEach(el => el.addEventListener('click', () => { Store.deleteTask(el.dataset.tDel); renderTasks(); refreshTaskSubtitles(); }));
  }

  function renderRoutines() {
    const list = Store.listRoutines();
    const box = $('#routine-list');
    const formVisible = $('#routine-form-wrap').style.display !== 'none';
    if (!list.length) {
      box.innerHTML = formVisible ? '' : `
        <div class="ceramic-panel empty-box">
          <div>No routines yet</div>
          <button type="button" class="ruak-btn" id="rtn-empty-cta">+ Create Routine</button>
        </div>
      `;
      const btn = $('#rtn-empty-cta');
      if (btn) btn.addEventListener('click', () => { $('#routine-form-wrap').style.display = 'flex'; renderRoutines(); });
      return;
    }
    box.innerHTML = (formVisible ? '' : `<button type="button" class="ruak-btn" id="rtn-new-cta" style="width:100%">+ Create Routine</button>`) +
      list.map(r => `
        <div class="ceramic-tile toggle-ceramic-row ${r.isEnabled ? 'active' : ''}">
          <div style="flex:1">
            <div class="perm-title">${esc(r.title)}</div>
            <div class="perm-sub">${esc(r.timeLabel)} · ${esc(r.actionHint)}</div>
          </div>
          <button type="button" class="ruak-switch ${r.isEnabled ? 'on' : ''}" data-rtn-toggle="${r.id}" aria-label="Toggle routine"></button>
          <button type="button" data-rtn-del="${r.id}" style="color:var(--text-secondary);font-size:18px">&times;</button>
        </div>
      `).join('');
    const nbtn = $('#rtn-new-cta');
    if (nbtn) nbtn.addEventListener('click', () => { $('#routine-form-wrap').style.display = 'flex'; renderRoutines(); });
    $$('[data-rtn-toggle]').forEach(b => b.addEventListener('click', () => { Store.toggleRoutine(b.dataset.rtnToggle); renderRoutines(); }));
    $$('[data-rtn-del]').forEach(b => b.addEventListener('click', () => { Store.deleteRoutine(b.dataset.rtnDel); renderRoutines(); refreshTaskSubtitles(); showToast('Routine deleted'); }));
  }

  /* ========================================================================
     VAULT, DOSSIER & SYSTEM ROUTES (PERMISSIONS / BACKGROUND & OVERLAY)
     ======================================================================== */
  function renderMemories() {
    const q = ($('#vault-search').value || '').trim().toLowerCase();
    const all = Store.listMemories();
    const list = all.filter(m =>
      (selectedVaultCat === 'All' || m.category === selectedVaultCat) &&
      (!q || m.title.toLowerCase().includes(q) || m.content.toLowerCase().includes(q) || m.category.toLowerCase().includes(q))
    );
    $('#vault-count').textContent = all.length;
    const grid = $('#vault-list');
    if (!list.length) {
      grid.innerHTML = `
        <div class="ceramic-panel empty-box">
          <div>${all.length ? 'No matching memories found.' : 'No memories saved yet.'}</div>
          <button type="button" class="ruak-btn" id="vault-empty-add">+ Add Memory</button>
        </div>
      `;
      const btn = $('#vault-empty-add');
      if (btn) btn.addEventListener('click', () => openMemModal(null));
      return;
    }
    grid.innerHTML = list.map(m => `
      <article class="ceramic-panel memory-card ${m.is_pinned ? 'pinned' : ''}">
        <div class="page-eyebrow">${esc(m.category)}${m.is_pinned ? ' · Pinned' : ''}</div>
        <div style="font-family:var(--font-display);font-size:16px;font-weight:600">${esc(m.title)}</div>
        <div style="font-size:15px;color:var(--text-secondary)">${esc(m.content)}</div>
        <div class="memory-foot">
          <span>${esc((m.updated_at || '').slice(0, 10))}</span>
          <div class="row-gap">
            <button type="button" class="pill-btn ${m.is_pinned ? 'active' : ''}" data-m-pin="${m.id}">${m.is_pinned ? 'Unpin' : 'Pin'}</button>
            <button type="button" class="pill-btn" data-m-edit="${m.id}">Edit</button>
            <button type="button" class="pill-btn" data-m-del="${m.id}">Delete</button>
          </div>
        </div>
      </article>
    `).join('');
    $$('[data-m-pin]').forEach(b => b.addEventListener('click', () => { Store.togglePinMemory(b.dataset.mPin); renderMemories(); }));
    $$('[data-m-edit]').forEach(b => b.addEventListener('click', () => {
      const m = all.find(x => x.id === b.dataset.mEdit); if (m) openMemModal(m);
    }));
    $$('[data-m-del]').forEach(b => b.addEventListener('click', () => { Store.deleteMemory(b.dataset.mDel); renderMemories(); showToast('Memory deleted'); }));
  }

  function openMemModal(rec) {
    editingMemId = rec ? rec.id : null;
    $('#mem-modal-title').textContent = rec ? 'Edit Memory' : 'New Memory';
    $('#mem-cat').value = rec ? rec.category : MEMORY_CATEGORIES[0];
    $('#mem-title').value = rec ? rec.title : '';
    $('#mem-content').value = rec ? rec.content : '';
    $('#mem-pin').checked = rec ? Boolean(rec.is_pinned) : false;
    $('#memory-modal').classList.add('open');
  }

  function syncFloatingOrb() {
    $('#floating-core-orb').classList.toggle('visible', Boolean(settings.floatingOverlayEnabled));
  }

  function bindFloatingOrb() {
    const orb = $('#floating-core-orb');
    let drag = false, moved = false, startX = 0, startY = 0, origRight = 16, origTop = 160, downAt = 0;
    orb.addEventListener('pointerdown', (e) => {
      drag = true; moved = false; downAt = Date.now();
      startX = e.clientX; startY = e.clientY;
      origRight = parseFloat(orb.style.right) || 16;
      origTop = parseFloat(orb.style.top) || 160;
      orb.setPointerCapture(e.pointerId);
    });
    orb.addEventListener('pointermove', (e) => {
      if (!drag) return;
      const dx = startX - e.clientX, dy = e.clientY - startY;
      if (Math.abs(dx) > 6 || Math.abs(dy) > 6) moved = true;
      orb.style.right = Math.max(8, Math.min(window.innerWidth - 62, origRight + dx)) + 'px';
      orb.style.top = Math.max(8, Math.min(window.innerHeight - 62, origTop + dy)) + 'px';
    });
    orb.addEventListener('pointerup', () => {
      if (!drag) return;
      drag = false;
      if (!moved && Date.now() - downAt >= 650) {
        settings = Store.saveSettings({ floatingOverlayEnabled: false });
        syncFloatingOrb();
        if (activeRoute === 'overlay') renderModuleRoute('overlay');
        showToast('Floating Core Orb hidden');
      } else if (!moved) {
        navigateRoute('home');
        showToast('Summoned RUAK');
      }
    });
  }

  function renderModuleRoute(routeId) {
    const meta = ROUTES.find(r => r.id === routeId) || ROUTES[0];
    $('#module-eyebrow').textContent = meta.category;
    $('#module-title').textContent = meta.label;
    const body = $('#module-body');

    if (routeId === 'permissions') {
      body.innerHTML = PERMISSION_GROUPS.map(g => `
        <div class="sec-label" style="margin-top:4px">${esc(g.label)}</div>
        ${g.items.map(item => {
          const granted = Boolean(perms[item.id]);
          return `
            <div class="perm-row ${granted ? 'granted' : ''}">
              <div style="flex:1">
                <div class="perm-title">${esc(item.title)}</div>
                <div class="perm-sub">${esc(item.subtitle)}</div>
              </div>
              <button type="button" class="perm-badge-btn ${granted ? 'granted' : ''}" data-perm-btn="${item.id}">
                ${granted ? 'GRANTED' : 'ENABLE'}
              </button>
            </div>
          `;
        }).join('')}
      `).join('');
      $$('[data-perm-btn]').forEach(btn => btn.addEventListener('click', () => {
        const id = btn.dataset.permBtn;
        const nextVal = !perms[id];
        perms = Store.setPermission(id, nextVal);
        renderModuleRoute('permissions');
        showToast(nextVal ? 'Permission granted (preview)' : 'Permission revoked (preview)');
      }));
    } else if (routeId === 'overlay') {
      const toggles = [
        { key: 'bgServiceEnabled', title: 'Background Service', sub: 'Keeps RUAK active with a quiet persistent notification.' },
        { key: 'lockScreenMode', title: 'Lock-Screen Companion Mode', sub: 'Allows RUAK to wake and display over the lock screen.' },
        { key: 'floatingOverlayEnabled', title: 'Floating Overlay Core', sub: 'Draggable quick-summon orb shown above other apps.' },
        { key: 'autoStartOnBoot', title: 'Auto-Start on Boot', sub: 'Automatically restores background readiness after restart.' },
        { key: 'keepScreenAwake', title: 'Keep Screen Awake on Home', sub: 'Prevents screen sleep during desk or bedside conversations.' }
      ];
      body.innerHTML = toggles.map(t => {
        const on = Boolean(settings[t.key]);
        return `
          <button type="button" class="ceramic-tile toggle-ceramic-row ${on ? 'active' : ''}" data-bg-toggle="${t.key}">
            <div style="flex:1">
              <div class="perm-title">${esc(t.title)}</div>
              <div class="perm-sub">${esc(t.sub)}</div>
            </div>
            <span class="ruak-switch ${on ? 'on' : ''}"></span>
          </button>
        `;
      }).join('');
      $$('[data-bg-toggle]').forEach(btn => btn.addEventListener('click', () => {
        const k = btn.dataset.bgToggle;
        if (k === 'floatingOverlayEnabled' && !settings[k] && !perms.overlay) {
          perms = Store.setPermission('overlay', true);
        }
        settings = Store.saveSettings({ [k]: !settings[k] });
        syncFloatingOrb();
        renderModuleRoute('overlay');
        showToast(`${btn.querySelector('.perm-title').textContent} ${settings[k] ? 'enabled' : 'disabled'}`);
      }));
    } else if (routeId === 'ai_setup') {
      const hasKey = Boolean(Store.getApiKey());
      body.innerHTML = `
        <div class="ceramic-panel panel-pad">
          <div style="font-size:15px;color:${hasKey ? 'var(--text-primary)' : 'var(--warning)'}">
            ${hasKey ? 'Gemini API key is saved in this browser.' : 'No API key configured. Add your Gemini key below to enable cloud responses.'}
          </div>
          <input id="mod-api-key" type="password" class="ruak-input" placeholder="${hasKey ? 'Key saved — enter a new key to replace' : 'Paste API key'}" />
          <input id="mod-model" type="text" class="ruak-input" value="${esc(settings.geminiModel)}" placeholder="gemini-2.5-flash" />
          <div class="row-gap">
            <button type="button" class="ruak-btn" id="mod-save-key" style="flex:1">Save Key</button>
            <button type="button" class="ruak-btn secondary" id="mod-clear-key">Clear</button>
          </div>
        </div>
      `;
      $('#mod-save-key').addEventListener('click', () => {
        const k = $('#mod-api-key').value.trim();
        if (k) Store.setApiKey(k);
        settings = Store.saveSettings({ geminiModel: $('#mod-model').value.trim() || 'gemini-2.5-flash' });
        updateStatusCapsule();
        renderModuleRoute('ai_setup');
        showToast(Store.getApiKey() ? 'API key saved' : 'Key required for cloud AI');
      });
      $('#mod-clear-key').addEventListener('click', () => {
        Store.setApiKey('');
        updateStatusCapsule();
        renderModuleRoute('ai_setup');
        showToast('API key removed');
      });
    } else if (routeId === 'history') {
      body.innerHTML = chatHistory.length
        ? `<button type="button" class="ruak-btn secondary" id="mod-clear-hist">Clear History</button>` +
          [...chatHistory].reverse().map(m => `<div class="ceramic-tile panel-pad"><div class="page-eyebrow">${m.role === 'user' ? 'You' : 'RUAK'} · ${esc(m.ts)}</div><div>${esc(m.text)}</div></div>`).join('')
        : `<div class="ceramic-panel empty-box">No conversations yet.</div>`;
      const clr = $('#mod-clear-hist');
      if (clr) clr.addEventListener('click', () => { chatHistory = []; Store.clearChat(); updateReplySlot(); renderChat(); renderModuleRoute('history'); showToast('History cleared'); });
    } else if (routeId === 'preferences') {
      body.innerHTML = `
        <div class="ceramic-panel panel-pad">
          <div style="display:flex;justify-content:space-between;align-items:center"><span>Hands-Free Voice Call</span><button type="button" class="pill-btn ${settings.autoTalk ? 'active' : ''}" id="mod-toggle-auto">${settings.autoTalk ? 'ON' : 'OFF'}</button></div>
          <div style="display:flex;justify-content:space-between;align-items:center"><span>Reduced Motion</span><button type="button" class="pill-btn ${settings.lowPowerMode ? 'active' : ''}" id="mod-toggle-low">${settings.lowPowerMode ? 'ON' : 'OFF'}</button></div>
          <button type="button" class="ruak-btn secondary" id="mod-replay-splash">Replay Intro Sequence</button>
        </div>
      `;
      $('#mod-toggle-auto').addEventListener('click', () => { toggleAutoTalk(); renderModuleRoute('preferences'); });
      $('#mod-toggle-low').addEventListener('click', () => { settings = Store.saveSettings({ lowPowerMode: !settings.lowPowerMode }); renderModuleRoute('preferences'); });
      $('#mod-replay-splash').addEventListener('click', () => startSplash());
    }
  }

  function renderDossier() {
    $('#dossier-name').textContent = ARCHITECT.name;
    $('#dossier-identity').textContent = ARCHITECT.identity;
    $('#dossier-motto').textContent = ARCHITECT.motto;
    $('#dossier-builds').innerHTML = ARCHITECT.builds.map(b => `
      <div class="ceramic-tile panel-pad">
        <div style="font-family:var(--font-display);font-size:16px;font-weight:600">${esc(b.name)}</div>
        <div class="page-eyebrow">${esc(b.handle)}</div>
        ${b.quote ? `<div style="font-style:italic">“${esc(b.quote)}”</div>` : ''}
        <div style="color:var(--text-secondary)">${esc(b.desc)}</div>
        ${b.url ? `<a class="ruak-btn secondary" href="${b.url}" target="_blank" rel="noopener noreferrer">Open</a>` : `<span class="page-eyebrow">In development</span>`}
      </div>
    `).join('');
  }

  function toggleAutoTalk() {
    settings = Store.saveSettings({ autoTalk: !settings.autoTalk });
    $('#tile-voice-call').classList.toggle('active', settings.autoTalk);
    showToast(settings.autoTalk ? 'Hands-Free enabled' : 'Hands-Free disabled');
  }

  /* ========================================================================
     60FPS MAIN LOOP
     ======================================================================== */
  function tick(ts) {
    if (!lastTs) lastTs = ts;
    const dt = Math.min(0.05, (ts - lastTs) / 1000);
    lastTs = ts;
    animTime += settings.lowPowerMode ? dt * 0.45 : dt;

    const synthMod = voiceState === 'speaking'
      ? 0.4 + Math.abs(Math.sin(animTime * 9.5)) * 0.45
      : voiceState === 'listening'
        ? 0.35 + Math.abs(Math.sin(animTime * 5.2)) * 0.45
        : 0;
    audioLevel += (Math.max(audioTarget * 0.55, synthMod) - audioLevel) * Math.min(1, dt * 10);

    const theme = getTheme(settings.themeId);
    Bg.render(dt);

    if (activeRoute === 'home') {
      Av.renderAvatar($('#hero-core-canvas'), { avatarId: settings.avatarId, theme, state: voiceState, audioLevel, time: animTime });
      Av.renderWaveform($('#waveform-canvas'), { theme, state: voiceState, audioLevel, time: animTime });
    }
    if ((activeRoute === 'studio' || activeRoute === 'environments' || activeRoute === 'voice_lab') && activeStudioTab === 'avatars') {
      const current = carouselCanvases[carouselIndex];
      if (current) {
        Av.renderAvatar(current.canvas, { avatarId: current.avatarId, theme, state: current.avatarId === settings.avatarId ? voiceState : 'idle', audioLevel, time: animTime });
      }
      // Keep neighboring slides warm so swipe transitions feel instant and live
      [carouselIndex - 1, carouselIndex + 1].forEach(ni => {
        const nb = carouselCanvases[ni];
        if (nb) Av.renderAvatar(nb.canvas, { avatarId: nb.avatarId, theme, state: 'idle', audioLevel: 0, time: animTime + ni * 0.4 });
      });
    }
    requestAnimationFrame(tick);
  }

  function init() {
    Bg.init($('#bg-canvas'));
    Bg.setIntensity(settings.bgIntensity);
    applyTheme(settings.themeId);
    renderModeDial();
    renderDrawer();
    renderAvatarCarousel();
    bindCarouselSwipe();
    renderThemes();
    renderTasks();
    renderRoutines();
    refreshTaskSubtitles();
    renderDossier();
    updateReplySlot();
    updateStatusCapsule();
    syncFloatingOrb();
    bindFloatingOrb();
    readRealBattery();
    $('#tile-voice-call').classList.toggle('active', Boolean(settings.autoTalk));

    // Memory categories
    $('#vault-cat-bar').innerHTML = ['All', ...MEMORY_CATEGORIES].map(c => `<button type="button" class="pill-btn ${c === 'All' ? 'active' : ''}" data-vcat="${esc(c)}">${esc(c)}</button>`).join('');
    $('#mem-cat').innerHTML = MEMORY_CATEGORIES.map(c => `<option value="${esc(c)}">${esc(c)}</option>`).join('');
    $$('[data-vcat]').forEach(b => b.addEventListener('click', () => {
      selectedVaultCat = b.dataset.vcat;
      $$('[data-vcat]').forEach(x => x.classList.toggle('active', x.dataset.vcat === selectedVaultCat));
      renderMemories();
    }));
    renderMemories();

    // Splash
    $('#splash-enter-btn').addEventListener('click', enterFromSplash);
    $('#drawer-replay-btn').addEventListener('click', () => { openDrawer(false); startSplash(); });
    startSplash();

    // Drawers & Topbar
    $('#open-drawer-btn').addEventListener('click', () => openDrawer(true));
    $$('.drawer-trigger').forEach(b => b.addEventListener('click', () => openDrawer(true)));
    $('#drawer-backdrop').addEventListener('click', () => openDrawer(false));
    $('#status-capsule').addEventListener('click', () => {
      if (!Store.getApiKey()) navigateRoute('ai_setup');
    });

    // Bottom Dock
    $$('.dock-item[data-tab]').forEach(b => b.addEventListener('click', () => navigateRoute(b.dataset.tab)));
    $('#dock-menu-btn').addEventListener('click', () => openDrawer(true));

    // Mode Dial
    $$('.mode-stop').forEach(b => b.addEventListener('click', () => {
      settings = Store.saveSettings({ modeId: b.dataset.mode });
      renderModeDial();
      showToast(`${b.textContent} mode active`);
    }));

    // 2x2 Quick Grid
    $('#tile-voice-call').addEventListener('click', toggleAutoTalk);
    $('#tile-quick-task').addEventListener('click', () => navigateRoute('tasks'));
    $('#tile-memory').addEventListener('click', () => navigateRoute('vault'));
    $('#tile-morph').addEventListener('click', () => navigateRoute('studio'));

    // Voice Console + Chat Sheet
    $('#mic-btn').addEventListener('click', handleMicTap);
    $('#console-chat-btn').addEventListener('click', () => openChatSheet(true));
    $('#reply-slot').addEventListener('click', () => openChatSheet(true));
    $('#chat-close-btn').addEventListener('click', () => openChatSheet(false));
    $('#chat-sheet-backdrop').addEventListener('click', () => openChatSheet(false));
    const send = () => { const v = $('#chat-input').value.trim(); if (!v) return; $('#chat-input').value = ''; handleUserMessage(v); };
    $('#chat-send-btn').addEventListener('click', send);
    $('#chat-input').addEventListener('keydown', (e) => { if (e.key === 'Enter') send(); });

    // Studio Segmented Tabs & Carousel Arrows
    $$('[data-studio-tab]').forEach(b => b.addEventListener('click', () => selectStudioTab(b.dataset.studioTab)));
    $('#avatar-prev-btn').addEventListener('click', () => goCarousel(carouselIndex - 1));
    $('#avatar-next-btn').addEventListener('click', () => goCarousel(carouselIndex + 1));

    // Voice Lab Controls
    const spd = $('#voice-speed'), pit = $('#voice-pitch'), bi = $('#bg-intensity');
    spd.value = settings.voiceSpeed; pit.value = settings.voicePitch; bi.value = Math.round(settings.bgIntensity * 100);
    $('#voice-speed-val').textContent = `${Number(settings.voiceSpeed).toFixed(2)}x`;
    $('#voice-pitch-val').textContent = Number(settings.voicePitch).toFixed(2);
    $('#bg-intensity-val').textContent = `${Math.round(settings.bgIntensity * 100)}%`;
    spd.addEventListener('input', () => { settings = Store.saveSettings({ voiceSpeed: parseFloat(spd.value) }); $('#voice-speed-val').textContent = `${Number(settings.voiceSpeed).toFixed(2)}x`; });
    pit.addEventListener('input', () => { settings = Store.saveSettings({ voicePitch: parseFloat(pit.value) }); $('#voice-pitch-val').textContent = Number(settings.voicePitch).toFixed(2); });
    bi.addEventListener('input', () => { const p = parseInt(bi.value, 10); settings = Store.saveSettings({ bgIntensity: p / 100 }); Bg.setIntensity(p / 100); $('#bg-intensity-val').textContent = `${p}%`; });
    $$('[data-tone]').forEach(b => {
      b.classList.toggle('active', b.dataset.tone === settings.voiceTone);
      b.addEventListener('click', () => {
        settings = Store.saveSettings({ voiceTone: b.dataset.tone });
        $$('[data-tone]').forEach(x => x.classList.toggle('active', x.dataset.tone === settings.voiceTone));
      });
    });
    $$('[data-lang]').forEach(b => {
      b.classList.toggle('active', b.dataset.lang === settings.voiceLang);
      b.addEventListener('click', () => {
        settings = Store.saveSettings({ voiceLang: b.dataset.lang });
        $$('[data-lang]').forEach(x => x.classList.toggle('active', x.dataset.lang === settings.voiceLang));
      });
    });
    $$('[data-pause]').forEach(b => {
      b.classList.toggle('active', b.dataset.pause === settings.pauseSensitivity);
      b.addEventListener('click', () => {
        settings = Store.saveSettings({ pauseSensitivity: b.dataset.pause });
        $$('[data-pause]').forEach(x => x.classList.toggle('active', x.dataset.pause === settings.pauseSensitivity));
      });
    });
    $('#test-voice-btn').addEventListener('click', () => speakOut('RUAK voice calibrated. Tone aur speed set hain.'));

    // Tasks Hub & Tool Bottom Sheet
    $$('[data-tool]').forEach(b => b.addEventListener('click', () => openToolSheet(b.dataset.tool)));
    $$('[data-nav]').forEach(b => b.addEventListener('click', () => navigateRoute(b.dataset.nav)));
    $('#tool-torch-tile').addEventListener('click', () => { const on = Tasks.toggleTorch(); syncTorchUi(on); });
    $('#torch-off-btn').addEventListener('click', () => { Tasks.toggleTorch(false); syncTorchUi(false); });
    $('#tool-sheet-close').addEventListener('click', closeToolSheet);
    $('#tool-sheet-backdrop').addEventListener('click', closeToolSheet);

    // Notes & Checklists
    $('#notes-back-btn').addEventListener('click', () => navigateRoute('tasks'));
    const saveTask = () => {
      const v = $('#new-task-input').value.trim();
      if (!v) return;
      if (editingTaskId) {
        Store.updateTask(editingTaskId, v);
        editingTaskId = null;
        $('#add-task-btn').textContent = 'Add';
      } else {
        Store.addTask(v);
      }
      $('#new-task-input').value = '';
      renderTasks();
      refreshTaskSubtitles();
    };
    $('#add-task-btn').addEventListener('click', saveTask);
    $('#new-task-input').addEventListener('keydown', (e) => { if (e.key === 'Enter') saveTask(); });

    // Routines & Reminders
    $('#routines-back-btn').addEventListener('click', () => navigateRoute('tasks'));
    $('#rtn-cancel-btn').addEventListener('click', () => { $('#routine-form-wrap').style.display = 'none'; renderRoutines(); });
    $('#rtn-save-btn').addEventListener('click', () => {
      const title = $('#rtn-title').value.trim();
      if (!title) return showToast('Enter a routine name');
      Store.addRoutine({ title, timeLabel: $('#rtn-time').value, actionHint: $('#rtn-action').value });
      $('#rtn-title').value = ''; $('#rtn-time').value = ''; $('#rtn-action').value = '';
      $('#routine-form-wrap').style.display = 'none';
      renderRoutines();
      refreshTaskSubtitles();
      showToast('Routine saved');
    });

    // Vault Modal
    $('#vault-search').addEventListener('input', renderMemories);
    $('#vault-add-btn').addEventListener('click', () => openMemModal(null));
    $('#mem-cancel').addEventListener('click', () => $('#memory-modal').classList.remove('open'));
    $('#mem-save').addEventListener('click', () => {
      const title = $('#mem-title').value.trim(), content = $('#mem-content').value.trim();
      if (!title || !content) return showToast('Enter both title and details');
      const payload = { category: $('#mem-cat').value, title, content, is_pinned: $('#mem-pin').checked };
      if (editingMemId) Store.updateMemory(editingMemId, payload);
      else Store.addMemory(payload);
      $('#memory-modal').classList.remove('open');
      renderMemories();
      showToast(editingMemId ? 'Memory updated' : 'Memory saved');
    });

    // Module back
    $('#module-home-btn').addEventListener('click', () => navigateRoute('home'));

    requestAnimationFrame(tick);
  }

  document.addEventListener('DOMContentLoaded', init);
})();
