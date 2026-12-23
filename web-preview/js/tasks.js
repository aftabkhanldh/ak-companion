/**
 * RUAK Tasks & Hardware Simulation Controls (Part 2)
 */
window.RUAKTasks = (function () {
  let timerInterval = null;
  let timerRemaining = 25 * 60;
  let timerRunning = false;
  let torchOn = false;
  let mediaVolume = 68;
  let ringVolume = 75;

  const APPS = [
    { label: 'WhatsApp', scheme: 'https://web.whatsapp.com' },
    { label: 'YouTube', scheme: 'https://www.youtube.com' },
    { label: 'Camera', scheme: null },
    { label: 'Spotify', scheme: 'https://open.spotify.com' },
    { label: 'Maps', scheme: 'https://maps.google.com' },
    { label: 'Chrome', scheme: null },
    { label: 'Instagram', scheme: 'https://www.instagram.com' },
    { label: 'Settings', scheme: null },
    { label: 'Clock', scheme: null },
    { label: 'Calendar', scheme: 'https://calendar.google.com' },
    { label: 'Files', scheme: null },
    { label: 'Calculator', scheme: null }
  ];

  function formatDuration(sec) {
    const s = Math.max(0, Math.floor(sec));
    return `${String(Math.floor(s / 60)).padStart(2, '0')}:${String(s % 60).padStart(2, '0')}`;
  }
  function setTimer(sec, onTick) {
    stopTimer();
    timerRemaining = Math.max(1, sec);
    onTick && onTick(formatDuration(timerRemaining), false);
  }
  function startTimer(onTick, onDone) {
    if (timerRunning) return;
    timerRunning = true;
    onTick && onTick(formatDuration(timerRemaining), true);
    timerInterval = setInterval(() => {
      timerRemaining -= 1;
      if (timerRemaining <= 0) {
        stopTimer();
        timerRemaining = 0;
        onTick && onTick('00:00', false);
        onDone && onDone();
      } else {
        onTick && onTick(formatDuration(timerRemaining), true);
      }
    }, 1000);
  }
  function stopTimer() {
    timerRunning = false;
    if (timerInterval) { clearInterval(timerInterval); timerInterval = null; }
  }
  function toggleTorch(force) {
    torchOn = typeof force === 'boolean' ? force : !torchOn;
    const o = document.getElementById('torch-overlay');
    if (o) o.classList.toggle('active', torchOn);
    return torchOn;
  }

  return {
    formatDuration,
    getTimerState: () => ({ remaining: timerRemaining, running: timerRunning }),
    setTimer,
    startTimer,
    stopTimer,
    isTorchOn: () => torchOn,
    toggleTorch,
    getMediaVolume: () => mediaVolume,
    setMediaVolume: (v) => { mediaVolume = Math.max(0, Math.min(100, Number(v))); return mediaVolume; },
    getRingVolume: () => ringVolume,
    setRingVolume: (v) => { ringVolume = Math.max(0, Math.min(100, Number(v))); return ringVolume; },
    getApps: () => APPS.slice()
  };
})();
