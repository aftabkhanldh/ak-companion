/**
 * RUAK Tasks & Hardware Simulation Controls
 */
window.RUAKTasks = (function () {
  let timerInterval = null, timerRemaining = 25 * 60, timerRunning = false, torchOn = false, volume = 68;

  function formatDuration(sec) {
    const s = Math.max(0, Math.floor(sec));
    return `${String(Math.floor(s / 60)).padStart(2, '0')}:${String(s % 60).padStart(2, '0')}`;
  }
  function setTimer(sec, onTick) {
    stopTimer(); timerRemaining = Math.max(1, sec);
    onTick && onTick(formatDuration(timerRemaining), false);
  }
  function startTimer(onTick, onDone) {
    if (timerRunning) return;
    timerRunning = true;
    onTick && onTick(formatDuration(timerRemaining), true);
    timerInterval = setInterval(() => {
      timerRemaining -= 1;
      if (timerRemaining <= 0) {
        stopTimer(); timerRemaining = 0;
        onTick && onTick('00:00', false);
        onDone && onDone();
      } else onTick && onTick(formatDuration(timerRemaining), true);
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
    setTimer, startTimer, stopTimer,
    isTorchOn: () => torchOn,
    toggleTorch,
    getVolume: () => volume,
    setVolume: (v) => { volume = Math.max(0, Math.min(100, Number(v))); return volume; },
    getApps: () => ['WhatsApp', 'YouTube', 'Camera', 'Spotify', 'Maps', 'Chrome', 'Instagram', 'Settings', 'Clock']
  };
})();
