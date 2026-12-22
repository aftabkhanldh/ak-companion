/**
 * AK Command Core — Interactive Web Preview Task Simulation Engine
 * Mirrors all 8 real Android Intent / Hardware modules cleanly.
 */
window.AKTasks = (function () {
  let timerInterval = null;
  let timerRemaining = 25 * 60;
  let timerRunning = false;
  let torchOn = false;
  let simVolume = 68;
  const logs = [];
  let batteryState = { level: 84, charging: false };

  function pushLog(msg) {
    const t = new Date().toLocaleTimeString([], { hour: '2-digit', minute: '2-digit', second: '2-digit' });
    logs.unshift({ t, msg });
    if (logs.length > 24) logs.pop();
    return logs;
  }

  async function initBatteryTelemetry(onUpdate) {
    if (navigator.getBattery) {
      try {
        const b = await navigator.getBattery();
        const sync = () => {
          batteryState = { level: Math.round(b.level * 100), charging: Boolean(b.charging) };
          onUpdate && onUpdate(batteryState);
        };
        sync();
        b.addEventListener('levelchange', sync);
        b.addEventListener('chargingchange', sync);
        return;
      } catch {}
    }
    onUpdate && onUpdate(batteryState);
  }

  function formatDuration(sec) {
    const s = Math.max(0, Math.floor(sec));
    const m = Math.floor(s / 60);
    const r = s % 60;
    return `${String(m).padStart(2, '0')}:${String(r).padStart(2, '0')}`;
  }

  function setTimer(seconds, onTick) {
    stopTimer();
    timerRemaining = Math.max(1, seconds);
    onTick && onTick(formatDuration(timerRemaining), false);
    pushLog(`TIMER SET -> ${formatDuration(timerRemaining)}`);
  }

  function startTimer(onTick, onDone) {
    if (timerRunning) return;
    timerRunning = true;
    pushLog(`FOCUS TIMER STARTED (${formatDuration(timerRemaining)})`);
    onTick && onTick(formatDuration(timerRemaining), true);
    timerInterval = setInterval(() => {
      timerRemaining -= 1;
      if (timerRemaining <= 0) {
        stopTimer();
        timerRemaining = 0;
        pushLog('FOCUS TIMER COMPLETE');
        onTick && onTick('00:00', false);
        onDone && onDone();
      } else {
        onTick && onTick(formatDuration(timerRemaining), true);
      }
    }, 1000);
  }

  function stopTimer() {
    timerRunning = false;
    if (timerInterval) {
      clearInterval(timerInterval);
      timerInterval = null;
    }
  }

  function toggleTorch(forceState) {
    torchOn = typeof forceState === 'boolean' ? forceState : !torchOn;
    const overlay = document.getElementById('torch-overlay');
    if (overlay) overlay.classList.toggle('active', torchOn);
    pushLog(`TORCH ${torchOn ? 'ENGAGED (Android CameraManager / Web Beam)' : 'DISENGAGED'}`);
    return torchOn;
  }

  function setVolume(val) {
    simVolume = Math.max(0, Math.min(100, Number(val)));
    pushLog(`MEDIA VOLUME -> ${simVolume}%`);
    return simVolume;
  }

  function getAppIntentMap() {
    return [
      { id: 'whatsapp', label: 'WhatsApp', pkg: 'com.whatsapp', url: 'https://web.whatsapp.com' },
      { id: 'youtube', label: 'YouTube', pkg: 'com.google.android.youtube', url: 'https://www.youtube.com' },
      { id: 'camera', label: 'Camera', pkg: 'android.media.action.STILL_IMAGE_CAMERA', url: null },
      { id: 'spotify', label: 'Spotify', pkg: 'com.spotify.music', url: 'https://open.spotify.com' },
      { id: 'maps', label: 'Maps', pkg: 'com.google.android.apps.maps', url: 'https://maps.google.com' },
      { id: 'chrome', label: 'Chrome', pkg: 'com.android.chrome', url: 'https://www.google.com' },
      { id: 'instagram', label: 'Instagram', pkg: 'com.instagram.android', url: 'https://www.instagram.com' },
      { id: 'settings', label: 'Settings', pkg: 'android.settings.SETTINGS', url: null },
      { id: 'clock', label: 'Clock', pkg: 'android.intent.action.SHOW_ALARMS', url: null }
    ];
  }

  return {
    logs,
    pushLog,
    initBatteryTelemetry,
    getBattery: () => batteryState,
    formatDuration,
    getTimerState: () => ({ remaining: timerRemaining, running: timerRunning }),
    setTimer,
    startTimer,
    stopTimer,
    isTorchOn: () => torchOn,
    toggleTorch,
    getVolume: () => simVolume,
    setVolume,
    getAppIntentMap
  };
})();
