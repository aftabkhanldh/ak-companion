/**
 * RUAK Part 3 Final — 1:1 Interactive Web Preview Controller
 */
(function () {
  const { THEMES, AVATARS, MODES, ROUTES, PERMISSION_GROUPS, MEMORY_CATEGORIES, normalizeCategory, ARCHITECT, getTheme, getMode, getAvatar } = window.RUAKConfig;
  const Store = window.RUAKStore;
  const Bg = window.RUAKBackground;
  const Av = window.RUAKAvatars;
  const AI = window.RUAKAI;
  const Tasks = window.RUAKTasks;

  let settings = Store.getSettings();
  let perms = Store.getPermissions();
  let chatHistory = Store.listChat();
  let activeSessionId = `ses_${Date.now().toString(36)}_${Math.random().toString(36).slice(2, 6)}`;
  let activeSessionCreatedAt = Date.now();
  let activeRoute = 'home';
  let activeStudioTab = 'avatars';
  let carouselIndex = Math.max(0, AVATARS.findIndex(a => a.id === settings.avatarId));
  let carouselCanvases = [];
  let themeCanvases = [];
  let voiceState = 'idle';
  let audioLevel = 0, audioTarget = 0, animTime = 0, lastTs = 0;
  let selectedVaultCat = 'All';
  let vaultUnlocked = !settings.biometricVaultLock;
  let editingMemId = null;
  let editingTaskId = null;
  let expandedChapter = null;
  let nazmEnglish = false;
  let viewingSessionId = null;
  let aiStatus = Store.getApiKey() ? 'SAVED' : 'KEY_REQUIRED';
  let aiDetail = Store.getApiKey() ? 'Tap Test Connection to verify live access.' : 'Add your Gemini API key to enable cloud replies.';
  let aiTesting = false;
  let confirmCallback = null;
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

  function buzz() {
    if (settings.hapticFeedback && navigator.vibrate) {
      try { navigator.vibrate(14); } catch {}
    }
  }

  function openConfirm(title, msg, okLabel, onOk) {
    $('#confirm-title').textContent = title;
    $('#confirm-msg').textContent = msg;
    $('#confirm-ok').textContent = okLabel || 'Delete';
    confirmCallback = onOk;
    $('#confirm-modal').classList.add('open');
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
     NAVIGATION & DRAWER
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
    const routeMeta = ROUTES.find(r => r.id === activeRoute) || ROUTES[0];
    $('#dock-menu-btn').classList.toggle('active', show || routeMeta.tab === null);
  }

  function handleBackStep() {
    if ($('#confirm-modal').classList.contains('open')) {
      $('#confirm-modal').classList.remove('open');
      confirmCallback = null;
      return true;
    }
    if ($('#memory-modal').classList.contains('open')) {
      $('#memory-modal').classList.remove('open');
      return true;
    }
    if ($('#chat-sheet').classList.contains('open')) {
      openChatSheet(false);
      return true;
    }
    if ($('#tool-sheet').classList.contains('open')) {
      closeToolSheet();
      return true;
    }
    if ($('#nav-drawer').classList.contains('open')) {
      openDrawer(false);
      return true;
    }
    if (activeRoute === 'notes' || activeRoute === 'routines') {
      navigateRoute('tasks', false);
      return true;
    }
    if (activeRoute !== 'home') {
      navigateRoute('home', false);
      return true;
    }
    return false;
  }

  function navigateRoute(routeId, pushHist = true) {
    const prevRoute = activeRoute;
    activeRoute = routeId;
    if (pushHist && routeId !== prevRoute && routeId !== 'home' && window.history && window.history.pushState) {
      try { window.history.pushState({ ruakRoute: routeId }, ''); } catch {}
    }
    if (routeId !== 'history') viewingSessionId = null;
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
    const isMenuRoute = routeMeta.tab === null;
    $$('.dock-item[data-tab]').forEach(b => b.classList.toggle('active', b.dataset.tab === routeMeta.tab));
    $('#dock-menu-btn').classList.toggle('active', isMenuRoute);
    if (screen === 'module') renderModuleRoute(routeId);
    if (screen === 'vault') renderMemories();
    if (screen === 'studio' && activeStudioTab === 'themes') paintThemeSwatches();
    renderDrawer();
  }

  /* ========================================================================
     STUDIO — SEGMENTED HUB
     ======================================================================== */
  function selectStudioTab(tab, updateRoute = true) {
    activeStudioTab = tab;
    if (updateRoute) activeRoute = tab === 'themes' ? 'environments' : tab === 'voice' ? 'voice_lab' : 'studio';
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
     REPLY SLOT, CHAT SHEET, SESSIONS & VOICE
     ======================================================================== */
  function updateReplySlot() {
    const slot = $('#reply-slot');
    const lastReply = [...chatHistory].reverse().find(m => m.role === 'ruak');
    if (settings.showLiveTranscript && lastReply && lastReply.text) {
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
    chatHistory = chatHistory.slice(-60);
    Store.saveChat(chatHistory);
    Store.upsertSession({ id: activeSessionId, mode: settings.modeId, messages: chatHistory, createdAt: activeSessionCreatedAt });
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
      if (cmd.type === 'lock') {
        reply = perms.deviceAdmin || perms.accessibility ? 'Screen locked.' : 'Enable Device Administrator in Permissions first.';
      } else if (cmd.type === 'torch') {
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
        Store.addMemory({ category: 'Notes', title: cmd.content.slice(0, 32), content: cmd.content });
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
      const apiKey = Store.getApiKey();
      const contextMemories = Store.getRelevantContext(text, 8);
      const res = await AI.generateReply({
        text,
        modeId: settings.modeId,
        history: chatHistory.slice(0, -1),
        contextMemories,
        apiKey,
        model: settings.geminiModel,
        smartFallback429: settings.smartFallback429 !== false
      });
      if (apiKey) {
        aiStatus = 'CONNECTED';
        aiDetail = res.usedFallback ? `Active via fallback (${res.modelUsed})` : `Active (${res.modelUsed})`;
      }
      appendChat('ruak', res.text);
      if (settings.autoTalk) speakOut(res.text);
      else setVoiceState('idle');
    } catch (err) {
      aiStatus = 'ERROR';
      aiDetail = err && err.message ? err.message : 'Request failed';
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
    buzz();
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
     TASKS, NOTES & ROUTINES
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
        </div>`;
      $$('[data-tpreset]').forEach(b => b.addEventListener('click', () => Tasks.setTimer(parseInt(b.dataset.tpreset, 10), updateTimerUi)));
      $('#sheet-custom-set').addEventListener('click', () => { const m = parseInt($('#sheet-custom-min').value, 10); if (m > 0) { Tasks.setTimer(m * 60, updateTimerUi); showToast(`Timer set for ${m} min`); } });
      $('#sheet-timer-start').addEventListener('click', () => {
        if (Tasks.getTimerState().running) { Tasks.stopTimer(); updateTimerUi(Tasks.formatDuration(Tasks.getTimerState().remaining), false); }
        else Tasks.startTimer(updateTimerUi, () => showToast('Timer complete'));
      });
      $('#sheet-timer-reset').addEventListener('click', () => Tasks.setTimer(25 * 60, updateTimerUi));
      $('#sheet-alarm-set').addEventListener('click', () => showToast(`Alarm prepared for ${$('#sheet-alarm-time').value || '07:00'}`));
    } else if (kind === 'dialer') {
      titleEl.textContent = 'Dialer & Calls';
      body.innerHTML = `<div class="row-gap"><input id="sheet-dial-input" class="ruak-input" placeholder="Name or phone number" /><button type="button" id="sheet-dial-btn" class="ruak-btn solid">Call</button></div><div style="font-size:14px;color:var(--text-secondary)">Grant Contacts access in Permissions to search saved contacts on device.</div>`;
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
      body.innerHTML = `<input id="sheet-app-search" class="ruak-input" placeholder="Search installed apps" /><div id="sheet-app-list" style="display:flex;flex-direction:column;gap:7px"></div>`;
      const paint = (q = '') => {
        const hits = allApps.filter(a => !q.trim() || a.label.toLowerCase().includes(q.trim().toLowerCase()));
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
        <div class="slider-row"><div class="slider-meta"><span>Media Volume</span><span id="sheet-mvol-val" style="color:var(--accent)">${Tasks.getMediaVolume()}%</span></div><input id="sheet-mvol" class="ruak-slider" type="range" min="0" max="100" value="${Tasks.getMediaVolume()}" /></div>
        <div class="slider-row"><div class="slider-meta"><span>Ring Volume</span><span id="sheet-rvol-val" style="color:var(--accent)">${Tasks.getRingVolume()}%</span></div><input id="sheet-rvol" class="ruak-slider" type="range" min="0" max="100" value="${Tasks.getRingVolume()}" /></div>
        <button type="button" id="sheet-lock-btn" class="ruak-btn" style="width:100%">LOCK SCREEN NOW</button>
        <div class="pill-wrap">${['Wi-Fi', 'Bluetooth', 'Display', 'Sound', 'Battery'].map(s => `<button type="button" class="pill-btn" data-sys-panel="${s}">${s}</button>`).join('')}</div>`;
      $('#sheet-mvol').addEventListener('input', (e) => { const v = Tasks.setMediaVolume(e.target.value); $('#sheet-mvol-val').textContent = `${v}%`; $('#tele-vol-val').textContent = `${v}%`; });
      $('#sheet-rvol').addEventListener('input', (e) => { $('#sheet-rvol-val').textContent = `${Tasks.setRingVolume(e.target.value)}%`; });
      $('#sheet-lock-btn').addEventListener('click', () => showToast(perms.deviceAdmin || perms.accessibility ? 'Screen lock command sent' : 'Enable Device Administrator in Permissions first'));
      $$('[data-sys-panel]').forEach(b => b.addEventListener('click', () => showToast(`Opened ${b.dataset.sysPanel} panel`)));
    } else if (kind === 'web') {
      titleEl.textContent = 'Web & Search';
      body.innerHTML = `<div class="row-gap"><input id="sheet-web-input" class="ruak-input" placeholder="Search query or URL" /><button type="button" id="sheet-web-open" class="ruak-btn solid">Open</button></div>`;
      const go = () => { const q = $('#sheet-web-input').value.trim(); if (!q) return; window.open(/^https?:\/\//i.test(q) ? q : `https://www.google.com/search?q=${encodeURIComponent(q)}`, '_blank', 'noopener,noreferrer'); closeToolSheet(); };
      $('#sheet-web-open').addEventListener('click', go);
      $('#sheet-web-input').addEventListener('keydown', (e) => { if (e.key === 'Enter') go(); });
    } else if (kind === 'messaging') {
      titleEl.textContent = 'Messaging';
      body.innerHTML = `<input id="sheet-msg-phone" class="ruak-input" placeholder="Phone number (optional)" /><input id="sheet-msg-body" class="ruak-input" placeholder="Message draft" /><div class="row-gap"><button type="button" id="sheet-wa-btn" class="ruak-btn solid" style="flex:1">WhatsApp</button><button type="button" id="sheet-sms-btn" class="ruak-btn secondary" style="flex:1">SMS</button></div>`;
      $('#sheet-wa-btn').addEventListener('click', () => { const num = $('#sheet-msg-phone').value.replace(/\D/g, ''); const txt = encodeURIComponent($('#sheet-msg-body').value.trim()); window.open(`https://wa.me/${num}${txt ? `?text=${txt}` : ''}`, '_blank', 'noopener,noreferrer'); closeToolSheet(); });
      $('#sheet-sms-btn').addEventListener('click', () => { const num = $('#sheet-msg-phone').value.replace(/[^\d+]/g, ''); const txt = encodeURIComponent($('#sheet-msg-body').value.trim()); window.location.href = `sms:${num}${txt ? `?body=${txt}` : ''}`; closeToolSheet(); });
    }
    $('#tool-sheet').classList.add('open');
    $('#tool-sheet-backdrop').classList.add('open');
  }
  function closeToolSheet() {
    $('#tool-sheet').classList.remove('open');
    $('#tool-sheet-backdrop').classList.remove('open');
  }

  function renderTasks() {
    const list = Store.listTasks();
    const box = $('#task-list');
    if (!list.length) {
      box.innerHTML = `<div class="ceramic-panel empty-box"><div>No notes or tasks yet</div><button type="button" class="ruak-btn" id="notes-empty-cta">+ New Note</button></div>`;
      const btn = $('#notes-empty-cta');
      if (btn) btn.addEventListener('click', () => $('#new-task-input').focus());
      return;
    }
    box.innerHTML = list.map(t => `<div class="task-item ${t.done ? 'done' : ''}"><input type="checkbox" class="task-check" data-t-toggle="${t.id}" ${t.done ? 'checked' : ''} /><span style="flex:1">${esc(t.text)}</span><button type="button" class="pill-btn" data-t-edit="${t.id}" style="padding:4px 8px">Edit</button><button type="button" data-t-del="${t.id}" style="color:var(--text-secondary);font-size:18px;padding:0 4px">&times;</button></div>`).join('');
    $$('[data-t-toggle]').forEach(el => el.addEventListener('change', () => { Store.toggleTask(el.dataset.tToggle); renderTasks(); }));
    $$('[data-t-edit]').forEach(el => el.addEventListener('click', () => { const hit = list.find(x => x.id === el.dataset.tEdit); if (!hit) return; editingTaskId = hit.id; $('#new-task-input').value = hit.text; $('#add-task-btn').textContent = 'Save'; $('#new-task-input').focus(); }));
    $$('[data-t-del]').forEach(el => el.addEventListener('click', () => { Store.deleteTask(el.dataset.tDel); renderTasks(); refreshTaskSubtitles(); }));
  }

  function renderRoutines() {
    const list = Store.listRoutines();
    const box = $('#routine-list');
    const formVisible = $('#routine-form-wrap').style.display !== 'none';
    if (!list.length) {
      box.innerHTML = formVisible ? '' : `<div class="ceramic-panel empty-box"><div>No routines yet</div><button type="button" class="ruak-btn" id="rtn-empty-cta">+ Create Routine</button></div>`;
      const btn = $('#rtn-empty-cta');
      if (btn) btn.addEventListener('click', () => { $('#routine-form-wrap').style.display = 'flex'; renderRoutines(); });
      return;
    }
    box.innerHTML = (formVisible ? '' : `<button type="button" class="ruak-btn" id="rtn-new-cta" style="width:100%">+ Create Routine</button>`) +
      list.map(r => `<div class="ceramic-tile toggle-ceramic-row ${r.isEnabled ? 'active' : ''}"><div style="flex:1"><div class="perm-title">${esc(r.title)}</div><div class="perm-sub">${esc(r.timeLabel)} · ${esc(r.actionHint)}</div></div><button type="button" class="ruak-switch ${r.isEnabled ? 'on' : ''}" data-rtn-toggle="${r.id}" aria-label="Toggle routine"></button><button type="button" data-rtn-del="${r.id}" style="color:var(--text-secondary);font-size:18px">&times;</button></div>`).join('');
    const nbtn = $('#rtn-new-cta');
    if (nbtn) nbtn.addEventListener('click', () => { $('#routine-form-wrap').style.display = 'flex'; renderRoutines(); });
    $$('[data-rtn-toggle]').forEach(b => b.addEventListener('click', () => { Store.toggleRoutine(b.dataset.rtnToggle); renderRoutines(); }));
    $$('[data-rtn-del]').forEach(b => b.addEventListener('click', () => { Store.deleteRoutine(b.dataset.rtnDel); renderRoutines(); refreshTaskSubtitles(); showToast('Routine deleted'); }));
  }

  /* ========================================================================
     MEMORY VAULT — CHRONOLOGICAL 3D TIMELINE + LOCK GATE + CONFIRM DELETE
     ======================================================================== */
  function renderMemories() {
    const locked = Boolean(settings.biometricVaultLock && !vaultUnlocked);
    $('#vault-lock-gate').style.display = locked ? 'flex' : 'none';
    $('#vault-unlocked-area').style.display = locked ? 'none' : 'flex';
    const all = Store.listMemories();
    $('#vault-count').textContent = locked ? '' : all.length;
    if (locked) return;

    const q = ($('#vault-search').value || '').trim().toLowerCase();
    const list = all.filter(m =>
      (selectedVaultCat === 'All' || m.category === selectedVaultCat) &&
      (!q || m.title.toLowerCase().includes(q) || m.content.toLowerCase().includes(q) || m.category.toLowerCase().includes(q))
    );
    const box = $('#vault-list');
    if (!list.length) {
      box.innerHTML = `
        <div class="ceramic-panel empty-box">
          <div>${all.length ? 'No matching memories found.' : 'Your Memory Vault is empty. Save facts, preferences, or notes so RUAK remembers them across conversations.'}</div>
          <button type="button" class="ruak-btn solid" id="vault-empty-add">${all.length ? '+ New Memory' : '+ Add First Memory'}</button>
        </div>`;
      const btn = $('#vault-empty-add');
      if (btn) btn.addEventListener('click', () => openMemModal(null));
      return;
    }

    box.innerHTML = list.map((m, idx) => {
      const isLast = idx === list.length - 1;
      return `
        <div class="tl-row ${m.is_pinned ? 'active' : 'vault-normal'}">
          <div class="tl-rail">
            <div class="tl-line-top"></div>
            <div class="tl-node"></div>
            ${isLast ? '' : '<div class="tl-line-bot"></div>'}
          </div>
          <div class="tl-card-wrap">
            <div class="tl-card-inner">
              <div style="display:flex;justify-content:space-between;align-items:center">
                <span class="tl-era" style="${m.is_pinned ? '' : 'color:var(--accent-secondary)'}">${esc(m.category.toUpperCase())}${m.is_pinned ? ' · PINNED' : ''}</span>
                <span style="font-family:var(--font-display);font-size:11px;color:var(--text-secondary)">${esc((m.updated_at || '').slice(0, 10))}</span>
              </div>
              <div class="tl-title">${esc(m.title)}</div>
              <div style="font-size:15px;color:var(--text-secondary);line-height:1.45">${esc(m.content)}</div>
              <div class="row-gap" style="margin-top:6px">
                <button type="button" class="pill-btn ${m.is_pinned ? 'active' : ''}" data-m-pin="${m.id}">${m.is_pinned ? 'Unpin' : 'Pin'}</button>
                <button type="button" class="pill-btn" data-m-edit="${m.id}">Edit</button>
                <button type="button" class="pill-btn danger-text" data-m-del="${m.id}">Delete</button>
              </div>
            </div>
          </div>
        </div>
      `;
    }).join('');
    $$('[data-m-pin]').forEach(b => b.addEventListener('click', () => { Store.togglePinMemory(b.dataset.mPin); renderMemories(); }));
    $$('[data-m-edit]').forEach(b => b.addEventListener('click', () => { const m = all.find(x => x.id === b.dataset.mEdit); if (m) openMemModal(m); }));
    $$('[data-m-del]').forEach(b => b.addEventListener('click', () => {
      const m = all.find(x => x.id === b.dataset.mDel);
      openConfirm('Delete Memory', `Remove "${m ? m.title : 'this memory'}" permanently from your Vault?`, 'Delete', () => {
        Store.deleteMemory(b.dataset.mDel);
        renderMemories();
        showToast('Memory deleted');
      });
    }));
  }

  function openMemModal(rec) {
    editingMemId = rec ? rec.id : null;
    $('#mem-modal-title').textContent = rec ? 'Edit Memory' : 'New Memory';
    $('#mem-cat').value = rec ? normalizeCategory(rec.category) : MEMORY_CATEGORIES[0];
    $('#mem-title').value = rec ? rec.title : '';
    $('#mem-content').value = rec ? rec.content : '';
    $('#mem-pin').checked = rec ? Boolean(rec.is_pinned) : false;
    $('#memory-modal').classList.add('open');
  }

  /* ========================================================================
     DEVELOPER DOSSIER — 3D FRAME + 7 CHAPTERS + NAZM + 5 ECOSYSTEM BUILDS
     ======================================================================== */
  function renderDossier() {
    $('#dossier-name').textContent = ARCHITECT.name;
    $('#dossier-subtitle').textContent = ARCHITECT.subtitle;
    $('#dossier-pills').innerHTML = ARCHITECT.pills.map(p => `<span class="dossier-cred-pill">${esc(p)}</span>`).join('');
    $('#dossier-summary').textContent = ARCHITECT.summary;

    renderDossierChapters();
    renderDossierNazm();

    $('#dossier-builds').innerHTML = ARCHITECT.builds.map(b => {
      const inner = `
        <div style="display:flex;justify-content:space-between;align-items:center">
          <span style="font-family:var(--font-display);font-size:16px;font-weight:600;color:var(--text-primary)">${esc(b.name)}</span>
          <span class="page-eyebrow">${b.url ? '↗' : 'ACTIVE'}</span>
        </div>
        <div class="page-eyebrow">${esc(b.handle)}</div>
        ${b.quote ? `<div style="font-style:italic;font-size:14px;color:var(--text-primary)">“${esc(b.quote)}”</div>` : ''}
        <div style="font-size:14.5px;color:var(--text-secondary)">${esc(b.desc)}</div>`;
      return b.url
        ? `<a class="eco-card" href="${b.url}" target="_blank" rel="noopener noreferrer">${inner}</a>`
        : `<div class="eco-card static">${inner}</div>`;
    }).join('');
  }

  function renderDossierChapters() {
    $('#dossier-chapters').innerHTML = ARCHITECT.chapters.map((c, idx) => {
      const isAct = expandedChapter === c.num;
      const isLast = idx === ARCHITECT.chapters.length - 1;
      return `
        <div class="tl-row ${isAct ? 'active' : ''}">
          <div class="tl-rail">
            <div class="tl-line-top"></div>
            <div class="tl-node"></div>
            ${isLast ? '' : '<div class="tl-line-bot"></div>'}
          </div>
          <div class="tl-card-wrap">
            <button type="button" class="tl-card-inner" data-ch-num="${c.num}">
              <div style="display:flex;justify-content:space-between;align-items:center;width:100%">
                <span class="tl-era">${esc(c.era)}</span>
                <span style="color:${isAct ? 'var(--accent)' : 'var(--text-secondary)'};font-size:16px">${isAct ? '⌃' : '⌄'}</span>
              </div>
              <div class="tl-title">${esc(c.title)}</div>
              <div class="tl-preview">${esc(c.preview)}</div>
              <div class="tl-body">${esc(c.body)}</div>
            </button>
          </div>
        </div>
      `;
    }).join('');
    $$('[data-ch-num]').forEach(btn => btn.addEventListener('click', () => {
      const n = parseInt(btn.dataset.chNum, 10);
      expandedChapter = expandedChapter === n ? null : n;
      renderDossierChapters();
    }));
  }

  function renderDossierNazm() {
    const txt = nazmEnglish ? ARCHITECT.nazmEnglish : ARCHITECT.nazmOriginal;
    $('#dossier-nazm').innerHTML = `
      <div class="nazm-inner">
        <div style="display:flex;justify-content:space-between;align-items:center">
          <span class="page-eyebrow">SIGNATURE NAZM</span>
          <div class="row-gap">
            <button type="button" class="pill-btn" id="nazm-lang-btn">${nazmEnglish ? 'Original' : 'English'}</button>
            <button type="button" class="pill-btn" id="nazm-copy-btn">Copy</button>
          </div>
        </div>
        <div class="nazm-text">“${esc(txt)}”</div>
        <div class="page-eyebrow" style="letter-spacing:0.18em">${esc(ARCHITECT.motto)}</div>
      </div>
    `;
    $('#nazm-lang-btn').addEventListener('click', () => { nazmEnglish = !nazmEnglish; renderDossierNazm(); });
    $('#nazm-copy-btn').addEventListener('click', () => {
      if (navigator.clipboard) navigator.clipboard.writeText(txt).catch(() => {});
      showToast('Nazm copied');
    });
  }

  /* ========================================================================
     FLOATING ORB & SYSTEM MODULES (HISTORY, AI ENGINE, PERMS, OVERLAY, PREFS)
     ======================================================================== */
  function syncFloatingOrb() {
    $('#floating-core-orb').classList.toggle('visible', Boolean(settings.floatingOverlayEnabled));
  }
  function bindFloatingOrb() {
    const orb = $('#floating-core-orb');
    let drag = false, moved = false, startX = 0, startY = 0, origRight = 16, origTop = 160, downAt = 0;
    orb.addEventListener('pointerdown', (e) => { drag = true; moved = false; downAt = Date.now(); startX = e.clientX; startY = e.clientY; origRight = parseFloat(orb.style.right) || 16; origTop = parseFloat(orb.style.top) || 160; orb.setPointerCapture(e.pointerId); });
    orb.addEventListener('pointermove', (e) => { if (!drag) return; const dx = startX - e.clientX, dy = e.clientY - startY; if (Math.abs(dx) > 6 || Math.abs(dy) > 6) moved = true; orb.style.right = Math.max(8, Math.min(window.innerWidth - 62, origRight + dx)) + 'px'; orb.style.top = Math.max(8, Math.min(window.innerHeight - 62, origTop + dy)) + 'px'; });
    orb.addEventListener('pointerup', () => {
      if (!drag) return; drag = false;
      if (!moved && Date.now() - downAt >= 650) { settings = Store.saveSettings({ floatingOverlayEnabled: false }); syncFloatingOrb(); if (activeRoute === 'overlay') renderModuleRoute('overlay'); showToast('Floating Core Orb hidden'); }
      else if (!moved) { navigateRoute('home'); showToast('Summoned RUAK'); }
    });
  }

  function bucketLabel(ts) {
    const now = new Date(), d = new Date(ts);
    const todayStart = new Date(now.getFullYear(), now.getMonth(), now.getDate()).getTime();
    if (d.getTime() >= todayStart) return 'Today';
    if (d.getTime() >= todayStart - 86400000) return 'Yesterday';
    return 'Earlier';
  }

  function downloadBackup() {
    const blob = new Blob([Store.exportBackup()], { type: 'application/json' });
    const a = document.createElement('a');
    a.href = URL.createObjectURL(blob);
    a.download = 'ruak-backup.json';
    a.click();
    setTimeout(() => URL.revokeObjectURL(a.href), 1500);
    showToast('Backup exported');
  }

  function renderModuleRoute(routeId) {
    const meta = ROUTES.find(r => r.id === routeId) || ROUTES[0];
    $('#module-eyebrow').textContent = meta.category;
    $('#module-title').textContent = meta.label;
    const body = $('#module-body');

    if (routeId === 'history') {
      const sessions = Store.listSessions();
      if (viewingSessionId) {
        const s = sessions.find(x => x.id === viewingSessionId);
        if (!s) { viewingSessionId = null; renderModuleRoute('history'); return; }
        body.innerHTML = `
          <div class="row-gap" style="justify-content:space-between">
            <button type="button" class="ruak-btn secondary" id="hist-back-btn">← Sessions</button>
            <button type="button" class="pill-btn danger-text" id="hist-del-ses">Delete</button>
          </div>
          ${s.messages.map(m => `
            <div class="ceramic-tile panel-pad" style="border-color:${m.role === 'user' ? 'rgba(var(--accent-rgb),0.55)' : 'var(--border)'}">
              <div style="font-size:15px">${esc(m.text)}</div>
              <div style="display:flex;justify-content:space-between;align-items:center">
                <span class="page-eyebrow">${m.role === 'user' ? 'You' : 'RUAK'} · ${esc(m.ts)}</span>
                <button type="button" class="pill-btn" data-copy-msg="${esc(m.text)}">Copy</button>
              </div>
            </div>
          `).join('')}
          <button type="button" id="hist-continue-btn" class="activate-cta">CONTINUE IN CHAT</button>
        `;
        $('#hist-back-btn').addEventListener('click', () => { viewingSessionId = null; renderModuleRoute('history'); });
        $('#hist-del-ses').addEventListener('click', () => openConfirm('Delete Session', 'Remove this conversation permanently?', 'Delete', () => {
          Store.deleteSession(s.id);
          if (activeSessionId === s.id) { chatHistory = []; Store.clearChat(); updateReplySlot(); }
          viewingSessionId = null;
          renderModuleRoute('history');
          showToast('Session deleted');
        }));
        $$('[data-copy-msg]').forEach(b => b.addEventListener('click', () => {
          if (navigator.clipboard) navigator.clipboard.writeText(b.dataset.copyMsg).catch(() => {});
          showToast('Message copied');
        }));
        $('#hist-continue-btn').addEventListener('click', () => {
          activeSessionId = s.id;
          activeSessionCreatedAt = s.createdAt || Date.now();
          chatHistory = s.messages.slice();
          Store.saveChat(chatHistory);
          updateReplySlot();
          navigateRoute('home');
          openChatSheet(true);
        });
        return;
      }

      if (!sessions.length) {
        body.innerHTML = `<div class="ceramic-panel empty-box">No conversations recorded yet. Start speaking or open Chat on Home.</div>`;
        return;
      }
      const paintList = (q = '') => {
        const ql = q.trim().toLowerCase();
        const hits = sessions.filter(s => !ql || s.title.toLowerCase().includes(ql) || s.mode.toLowerCase().includes(ql) || s.messages.some(m => m.text.toLowerCase().includes(ql)));
        if (!hits.length) { $('#hist-list-box').innerHTML = `<div class="ceramic-panel empty-box">No matching conversations found.</div>`; return; }
        const groups = { Today: [], Yesterday: [], Earlier: [] };
        hits.forEach(s => groups[bucketLabel(s.updatedAt)].push(s));
        $('#hist-list-box').innerHTML = ['Today', 'Yesterday', 'Earlier'].filter(k => groups[k].length).map(k => `
          <div class="sec-label" style="margin-top:6px">${k}</div>
          ${groups[k].map(s => `
            <button type="button" class="ceramic-tile panel-pad" style="text-align:left;width:100%" data-open-ses="${s.id}">
              <div style="display:flex;justify-content:space-between;width:100%"><span class="page-eyebrow">${esc(s.mode.toUpperCase())}</span><span style="font-size:11.5px;color:var(--text-secondary)">${esc(new Date(s.updatedAt).toLocaleTimeString([], { hour: '2-digit', minute: '2-digit' }))}</span></div>
              <div style="font-size:15px;color:var(--text-primary)">${esc(s.title)}</div>
              <div style="font-size:12px;color:var(--text-secondary)">${s.messageCount} ${s.messageCount === 1 ? 'message' : 'messages'}</div>
            </button>
          `).join('')}
        `).join('');
        $$('[data-open-ses]').forEach(b => b.addEventListener('click', () => { viewingSessionId = b.dataset.openSes; renderModuleRoute('history'); }));
      };
      body.innerHTML = `<input id="hist-search" class="ruak-input" placeholder="Search conversations..." /><div id="hist-list-box" style="display:flex;flex-direction:column;gap:8px"></div>`;
      paintList();
      $('#hist-search').addEventListener('input', (e) => paintList(e.target.value));
    } else if (routeId === 'ai_setup') {
      const hasKey = Boolean(Store.getApiKey());
      const curModel = settings.geminiModel || 'gemini-2.5-flash';
      let modeChoice = (curModel === 'gemini-2.5-flash' || curModel === 'gemini-2.5-flash-lite') ? curModel : 'Custom';
      const dotColor = aiStatus === 'CONNECTED' ? 'var(--granted)' : aiStatus === 'ERROR' ? 'var(--danger)' : 'var(--warning)';
      const statusText = aiStatus === 'CONNECTED' ? 'Connected' : aiStatus === 'ERROR' ? 'Connection Error' : hasKey ? 'Key Saved' : 'Key Required';

      body.innerHTML = `
        <div class="ceramic-tile" style="padding:14px;display:flex;justify-content:space-between;align-items:center;border-color:${dotColor}">
          <div style="display:flex;align-items:center;gap:10px">
            <span style="width:9px;height:9px;border-radius:50%;background:${dotColor}"></span>
            <div>
              <div style="font-family:var(--font-display);font-size:15px;font-weight:600">${statusText}</div>
              <div style="font-size:12.5px;color:var(--text-secondary)">${esc(aiDetail)}</div>
            </div>
          </div>
          <span class="page-eyebrow">${esc(curModel)}</span>
        </div>
        <div class="ceramic-panel panel-pad">
          <div class="sec-label">Gemini API Key</div>
          <div class="input-eye-wrap">
            <input id="mod-api-key" type="password" class="ruak-input" placeholder="${hasKey ? 'Key saved — enter a new key to replace' : 'Paste your Gemini API key'}" />
            <button type="button" id="mod-eye-btn" class="eye-toggle-btn" aria-label="Show or hide key">
              <svg width="18" height="18" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.75"><path d="M2 12s4-7 10-7 10 7 10 7-4 7-10 7S2 12 2 12z"/><circle cx="12" cy="12" r="3"/></svg>
            </button>
          </div>
          <div style="font-size:13px;color:var(--text-secondary)">Stored privately on this device. Used only for live AI responses.</div>

          <div class="sec-label" style="margin-top:4px">Primary Model</div>
          <div class="pill-wrap">
            <button type="button" class="pill-btn ${modeChoice === 'gemini-2.5-flash' ? 'active' : ''}" data-mchoice="gemini-2.5-flash">gemini-2.5-flash (Recommended)</button>
            <button type="button" class="pill-btn ${modeChoice === 'gemini-2.5-flash-lite' ? 'active' : ''}" data-mchoice="gemini-2.5-flash-lite">gemini-2.5-flash-lite (Fast)</button>
            <button type="button" class="pill-btn ${modeChoice === 'Custom' ? 'active' : ''}" data-mchoice="Custom">Custom</button>
          </div>
          <input id="mod-model" type="text" class="ruak-input" value="${esc(curModel)}" placeholder="Enter model name" style="display:${modeChoice === 'Custom' ? 'block' : 'none'}" />

          <div style="height:1px;background:var(--border)"></div>
          <button type="button" class="toggle-ceramic-row" style="padding:4px 0" id="mod-fallback-toggle">
            <div>
              <div class="perm-title">Smart Rate-Limit Fallback</div>
              <div class="perm-sub">Automatically switches to gemini-2.5-flash-lite if HTTP 429 occurs during long conversations.</div>
            </div>
            <span class="ruak-switch ${settings.smartFallback429 !== false ? 'on' : ''}"></span>
          </button>

          <div class="row-gap">
            <button type="button" class="ruak-btn solid" id="mod-save-key" style="flex:1">Save</button>
            <button type="button" class="ruak-btn secondary" id="mod-test-key" style="flex:1.2">${aiTesting ? 'Testing...' : 'Test Connection'}</button>
          </div>
          <button type="button" class="ruak-btn secondary" id="mod-clear-key" style="width:100%">Clear Key</button>
        </div>
      `;
      $('#mod-eye-btn').addEventListener('click', () => {
        const inp = $('#mod-api-key');
        inp.type = inp.type === 'password' ? 'text' : 'password';
      });
      $$('[data-mchoice]').forEach(b => b.addEventListener('click', () => {
        modeChoice = b.dataset.mchoice;
        $$('[data-mchoice]').forEach(x => x.classList.toggle('active', x.dataset.mchoice === modeChoice));
        const customInp = $('#mod-model');
        customInp.style.display = modeChoice === 'Custom' ? 'block' : 'none';
        if (modeChoice !== 'Custom') customInp.value = modeChoice;
      }));
      $('#mod-fallback-toggle').addEventListener('click', () => {
        settings = Store.saveSettings({ smartFallback429: settings.smartFallback429 === false });
        renderModuleRoute('ai_setup');
      });
      $('#mod-save-key').addEventListener('click', () => {
        const k = $('#mod-api-key').value.trim();
        if (k) Store.setApiKey(k);
        const chosen = modeChoice === 'Custom' ? ($('#mod-model').value.trim() || 'gemini-2.5-flash') : modeChoice;
        settings = Store.saveSettings({ geminiModel: chosen });
        const saved = Boolean(Store.getApiKey());
        aiStatus = saved ? 'SAVED' : 'KEY_REQUIRED';
        aiDetail = saved ? `Model set to ${chosen}. Test Connection to verify.` : 'Key required for cloud AI.';
        updateStatusCapsule();
        renderModuleRoute('ai_setup');
        showToast(saved ? 'AI configuration saved' : 'Key required for cloud AI');
      });
      $('#mod-test-key').addEventListener('click', async () => {
        if (aiTesting) return;
        const k = $('#mod-api-key').value.trim() || Store.getApiKey();
        const chosen = modeChoice === 'Custom' ? ($('#mod-model').value.trim() || 'gemini-2.5-flash') : modeChoice;
        aiTesting = true;
        renderModuleRoute('ai_setup');
        const res = await AI.testConnection(k, chosen);
        aiTesting = false;
        aiStatus = res.ok ? 'CONNECTED' : 'ERROR';
        aiDetail = res.message;
        renderModuleRoute('ai_setup');
        showToast(res.message);
      });
      $('#mod-clear-key').addEventListener('click', () => {
        Store.setApiKey('');
        aiStatus = 'KEY_REQUIRED';
        aiDetail = 'Add your Gemini API key to enable cloud replies.';
        updateStatusCapsule();
        renderModuleRoute('ai_setup');
        showToast('API key removed');
      });
    } else if (routeId === 'permissions') {
      body.innerHTML = PERMISSION_GROUPS.map(g => `
        <div class="sec-label" style="margin-top:4px">${esc(g.label)}</div>
        ${g.items.map(item => {
          const granted = Boolean(perms[item.id]);
          return `<div class="perm-row ${granted ? 'granted' : ''}"><div style="flex:1"><div class="perm-title">${esc(item.title)}</div><div class="perm-sub">${esc(item.subtitle)}</div></div><button type="button" class="perm-badge-btn ${granted ? 'granted' : ''}" data-perm-btn="${item.id}">${granted ? 'GRANTED' : 'ENABLE'}</button></div>`;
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
        return `<button type="button" class="ceramic-tile toggle-ceramic-row ${on ? 'active' : ''}" data-bg-toggle="${t.key}"><div style="flex:1"><div class="perm-title">${esc(t.title)}</div><div class="perm-sub">${esc(t.sub)}</div></div><span class="ruak-switch ${on ? 'on' : ''}"></span></button>`;
      }).join('');
      $$('[data-bg-toggle]').forEach(btn => btn.addEventListener('click', () => {
        const k = btn.dataset.bgToggle;
        if (k === 'floatingOverlayEnabled' && !settings[k] && !perms.overlay) perms = Store.setPermission('overlay', true);
        settings = Store.saveSettings({ [k]: !settings[k] });
        syncFloatingOrb();
        renderModuleRoute('overlay');
        showToast(`${btn.querySelector('.perm-title').textContent} ${settings[k] ? 'enabled' : 'disabled'}`);
      }));
    } else if (routeId === 'preferences') {
      const prefRow = (key, title, sub) => {
        const on = Boolean(settings[key]);
        return `<button type="button" class="ceramic-tile toggle-ceramic-row ${on ? 'active' : ''}" data-pref-toggle="${key}"><div style="flex:1"><div class="perm-title">${esc(title)}</div><div class="perm-sub">${esc(sub)}</div></div><span class="ruak-switch ${on ? 'on' : ''}"></span></button>`;
      };
      body.innerHTML = `
        <div class="sec-label">Experience</div>
        <button type="button" class="ruak-btn" id="mod-replay-splash" style="width:100%">Replay Intro Sequence</button>
        ${prefRow('showLiveTranscript', 'Show Live Transcript on Home', 'Displays the latest reply gently below the mode dial.')}
        ${prefRow('hapticFeedback', 'Haptic Feedback', 'Subtle tactile confirmation for mic and key controls.')}
        ${prefRow('biometricVaultLock', 'Biometric Lock for Memory Vault', 'Requires device authentication to open Vault.')}
        ${prefRow('lowPowerMode', 'Reduced Motion', 'Slows ambient and avatar animations to conserve power.')}
        <div class="sec-label" style="margin-top:6px">Data Management</div>
        <div class="ceramic-panel panel-pad">
          <button type="button" class="ruak-btn secondary" id="pref-export-btn" style="width:100%">Export Vault &amp; Notes (JSON)</button>
          <button type="button" class="ruak-btn secondary" id="pref-import-btn" style="width:100%">Import Backup (JSON)</button>
          <button type="button" class="ruak-btn secondary danger-text" id="pref-clear-hist" style="width:100%">Clear Conversation History</button>
        </div>
        <div class="about-footer">RUAK • v1.0</div>
      `;
      $('#mod-replay-splash').addEventListener('click', () => startSplash());
      $$('[data-pref-toggle]').forEach(btn => btn.addEventListener('click', () => {
        const k = btn.dataset.prefToggle;
        settings = Store.saveSettings({ [k]: !settings[k] });
        if (k === 'biometricVaultLock') vaultUnlocked = !settings[k];
        if (k === 'showLiveTranscript') updateReplySlot();
        renderModuleRoute('preferences');
      }));
      $('#pref-export-btn').addEventListener('click', downloadBackup);
      $('#pref-import-btn').addEventListener('click', () => $('#import-json-input').click());
      $('#pref-clear-hist').addEventListener('click', () => openConfirm('Clear Conversation History', 'All recorded voice and text conversations will be removed permanently.', 'Clear All', () => {
        chatHistory = [];
        Store.clearChat();
        Store.clearSessions();
        activeSessionId = `ses_${Date.now().toString(36)}`;
        activeSessionCreatedAt = Date.now();
        updateReplySlot();
        renderChat();
        showToast('Conversation history cleared');
      }));
    }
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

    const synthMod = voiceState === 'speaking' ? 0.4 + Math.abs(Math.sin(animTime * 9.5)) * 0.45 : voiceState === 'listening' ? 0.35 + Math.abs(Math.sin(animTime * 5.2)) * 0.45 : 0;
    audioLevel += (Math.max(audioTarget * 0.55, synthMod) - audioLevel) * Math.min(1, dt * 10);

    const theme = getTheme(settings.themeId);
    Bg.render(dt);

    if (activeRoute === 'home') {
      Av.renderAvatar($('#hero-core-canvas'), { avatarId: settings.avatarId, theme, state: voiceState, audioLevel, time: animTime });
      Av.renderWaveform($('#waveform-canvas'), { theme, state: voiceState, audioLevel, time: animTime });
    }
    if ((activeRoute === 'studio' || activeRoute === 'environments' || activeRoute === 'voice_lab') && activeStudioTab === 'avatars') {
      const current = carouselCanvases[carouselIndex];
      if (current) Av.renderAvatar(current.canvas, { avatarId: current.avatarId, theme, state: current.avatarId === settings.avatarId ? voiceState : 'idle', audioLevel, time: animTime });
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

    // Vault Categories & Lock
    $('#vault-cat-bar').innerHTML = ['All', ...MEMORY_CATEGORIES].map(c => `<button type="button" class="pill-btn ${c === 'All' ? 'active' : ''}" data-vcat="${esc(c)}">${esc(c)}</button>`).join('');
    $('#mem-cat').innerHTML = MEMORY_CATEGORIES.map(c => `<option value="${esc(c)}">${esc(c)}</option>`).join('');
    $$('[data-vcat]').forEach(b => b.addEventListener('click', () => {
      selectedVaultCat = b.dataset.vcat;
      $$('[data-vcat]').forEach(x => x.classList.toggle('active', x.dataset.vcat === selectedVaultCat));
      renderMemories();
    }));
    $('#vault-unlock-btn').addEventListener('click', () => { vaultUnlocked = true; renderMemories(); showToast('Vault unlocked'); });
    renderMemories();

    // Splash
    $('#splash-enter-btn').addEventListener('click', enterFromSplash);
    $('#drawer-replay-btn').addEventListener('click', () => { openDrawer(false); startSplash(); });
    startSplash();

    // Drawers & Topbar
    $('#open-drawer-btn').addEventListener('click', () => openDrawer(true));
    $$('.drawer-trigger').forEach(b => b.addEventListener('click', () => openDrawer(true)));
    $('#drawer-backdrop').addEventListener('click', () => openDrawer(false));
    $('#status-capsule').addEventListener('click', () => navigateRoute('ai_setup'));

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

    // Studio Controls
    $$('[data-studio-tab]').forEach(b => b.addEventListener('click', () => selectStudioTab(b.dataset.studioTab)));
    $('#avatar-prev-btn').addEventListener('click', () => goCarousel(carouselIndex - 1));
    $('#avatar-next-btn').addEventListener('click', () => goCarousel(carouselIndex + 1));

    const spd = $('#voice-speed'), pit = $('#voice-pitch'), bi = $('#bg-intensity');
    spd.value = settings.voiceSpeed; pit.value = settings.voicePitch; bi.value = Math.round(settings.bgIntensity * 100);
    $('#voice-speed-val').textContent = `${Number(settings.voiceSpeed).toFixed(2)}x`;
    $('#voice-pitch-val').textContent = Number(settings.voicePitch).toFixed(2);
    $('#bg-intensity-val').textContent = `${Math.round(settings.bgIntensity * 100)}%`;
    spd.addEventListener('input', () => { settings = Store.saveSettings({ voiceSpeed: parseFloat(spd.value) }); $('#voice-speed-val').textContent = `${Number(settings.voiceSpeed).toFixed(2)}x`; });
    pit.addEventListener('input', () => { settings = Store.saveSettings({ voicePitch: parseFloat(pit.value) }); $('#voice-pitch-val').textContent = Number(settings.voicePitch).toFixed(2); });
    bi.addEventListener('input', () => { const p = parseInt(bi.value, 10); settings = Store.saveSettings({ bgIntensity: p / 100 }); Bg.setIntensity(p / 100); $('#bg-intensity-val').textContent = `${p}%`; });
    $$('[data-tone]').forEach(b => { b.classList.toggle('active', b.dataset.tone === settings.voiceTone); b.addEventListener('click', () => { settings = Store.saveSettings({ voiceTone: b.dataset.tone }); $$('[data-tone]').forEach(x => x.classList.toggle('active', x.dataset.tone === settings.voiceTone)); }); });
    $$('[data-lang]').forEach(b => { b.classList.toggle('active', b.dataset.lang === settings.voiceLang); b.addEventListener('click', () => { settings = Store.saveSettings({ voiceLang: b.dataset.lang }); $$('[data-lang]').forEach(x => x.classList.toggle('active', x.dataset.lang === settings.voiceLang)); }); });
    $$('[data-pause]').forEach(b => { b.classList.toggle('active', b.dataset.pause === settings.pauseSensitivity); b.addEventListener('click', () => { settings = Store.saveSettings({ pauseSensitivity: b.dataset.pause }); $$('[data-pause]').forEach(x => x.classList.toggle('active', x.dataset.pause === settings.pauseSensitivity)); }); });
    $('#test-voice-btn').addEventListener('click', () => speakOut('RUAK voice calibrated. Tone aur speed set hain.'));

    // Tasks Hub & Tool Sheet
    $$('[data-tool]').forEach(b => b.addEventListener('click', () => openToolSheet(b.dataset.tool)));
    $$('[data-nav]').forEach(b => b.addEventListener('click', () => navigateRoute(b.dataset.nav)));
    $('#tool-torch-tile').addEventListener('click', () => { const on = Tasks.toggleTorch(); syncTorchUi(on); });
    $('#torch-off-btn').addEventListener('click', () => { Tasks.toggleTorch(false); syncTorchUi(false); });
    $('#tool-sheet-close').addEventListener('click', closeToolSheet);
    $('#tool-sheet-backdrop').addEventListener('click', closeToolSheet);

    // Notes & Routines
    $('#notes-back-btn').addEventListener('click', () => navigateRoute('tasks'));
    const saveTask = () => {
      const v = $('#new-task-input').value.trim();
      if (!v) return;
      if (editingTaskId) { Store.updateTask(editingTaskId, v); editingTaskId = null; $('#add-task-btn').textContent = 'Add'; }
      else Store.addTask(v);
      $('#new-task-input').value = '';
      renderTasks();
      refreshTaskSubtitles();
    };
    $('#add-task-btn').addEventListener('click', saveTask);
    $('#new-task-input').addEventListener('keydown', (e) => { if (e.key === 'Enter') saveTask(); });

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

    // Confirm Modal
    $('#confirm-cancel').addEventListener('click', () => { $('#confirm-modal').classList.remove('open'); confirmCallback = null; });
    $('#confirm-ok').addEventListener('click', () => {
      $('#confirm-modal').classList.remove('open');
      const cb = confirmCallback;
      confirmCallback = null;
      if (cb) cb();
    });

    // JSON Import File Input
    $('#import-json-input').addEventListener('change', (e) => {
      const file = e.target.files && e.target.files[0];
      if (!file) return;
      const reader = new FileReader();
      reader.onload = () => {
        try {
          const n = Store.importBackup(String(reader.result || ''));
          renderMemories();
          renderTasks();
          renderRoutines();
          refreshTaskSubtitles();
          showToast(`Imported ${n} items`);
        } catch {
          showToast('Invalid backup file');
        }
        e.target.value = '';
      };
      reader.readAsText(file);
    });

    // Module & Dossier back + browser Back / Escape hierarchy
    $('#module-home-btn').addEventListener('click', () => navigateRoute('home'));
    $('#dossier-back-btn').addEventListener('click', () => navigateRoute('home'));
    window.addEventListener('popstate', () => { handleBackStep(); });
    window.addEventListener('keydown', (e) => {
      if (e.key === 'Escape' && handleBackStep()) e.preventDefault();
    });

    requestAnimationFrame(tick);
  }

  document.addEventListener('DOMContentLoaded', init);
})();
