/**
 * RUAK Fluid 60fps Atmospheric Backdrop Engine
 * Strictly zero stray floating dots or glitch particles.
 */
window.RUAKBackground = (function () {
  let canvas, ctx, width = 0, height = 0, dpr = 1, time = 0;
  let theme = window.RUAKConfig.getTheme('chrono_obsidian');
  let intensity = 0.90;

  function rgba(rgb, a) {
    return `rgba(${rgb[0]},${rgb[1]},${rgb[2]},${a.toFixed(4)})`;
  }

  function resize() {
    if (!canvas) return;
    dpr = Math.min(window.devicePixelRatio || 1, 2);
    width = window.innerWidth;
    height = window.innerHeight;
    canvas.width = Math.floor(width * dpr);
    canvas.height = Math.floor(height * dpr);
    canvas.style.width = width + 'px';
    canvas.style.height = height + 'px';
    ctx.setTransform(dpr, 0, 0, dpr, 0, 0);
  }

  function init(el) {
    canvas = el;
    ctx = canvas.getContext('2d', { alpha: false });
    resize();
    window.addEventListener('resize', resize);
  }

  function setTheme(id) { theme = window.RUAKConfig.getTheme(id); }
  function setIntensity(v) { intensity = Math.max(0, Math.min(1, Number(v))); }

  function render(dt) {
    if (!ctx) return;
    time += dt;
    const k = intensity;
    const baseVoid = theme.bgVoid || '#05070a';

    ctx.fillStyle = baseVoid;
    ctx.fillRect(0, 0, width, height);

    const vig = ctx.createRadialGradient(width * 0.5, height * 0.28, 12, width * 0.5, height * 0.34, Math.max(width, height) * 0.78);
    vig.addColorStop(0, theme.ambient);
    vig.addColorStop(1, baseVoid);
    ctx.fillStyle = vig;
    ctx.fillRect(0, 0, width, height);

    if (k <= 0.01) return;

    if (theme.bgStyle === 'chrono') {
      const breathe = 0.5 + 0.5 * Math.sin(time * 0.45);
      const g = ctx.createRadialGradient(width * 0.5, height * 0.34, 20, width * 0.5, height * 0.34, Math.max(width, height) * 0.56);
      g.addColorStop(0, rgba(theme.primaryRgb, (0.06 + 0.025 * breathe) * k));
      g.addColorStop(0.55, rgba(theme.secondaryRgb, 0.025 * k));
      g.addColorStop(1, 'rgba(0,0,0,0)');
      ctx.fillStyle = g;
      ctx.fillRect(0, 0, width, height);
    } else if (theme.bgStyle === 'cipher') {
      const horizonY = height * 0.64;
      const vpX = width * 0.5;
      const glow = ctx.createRadialGradient(vpX, horizonY, 20, vpX, horizonY, Math.max(width, height) * 0.55);
      glow.addColorStop(0, rgba(theme.primaryRgb, 0.14 * k));
      glow.addColorStop(1, 'rgba(0,0,0,0)');
      ctx.fillStyle = glow;
      ctx.fillRect(0, 0, width, height);

      for (let i = 0; i < 12; i++) {
        if (i % 3 === 1) continue;
        const x = ((i + 0.5) / 12) * width;
        const frac = ((time * (0.09 + (i % 3) * 0.03) + i * 0.21) % 1.25) - 0.2;
        const y0 = Math.max(0, frac * horizonY);
        const y1 = Math.min(horizonY, (frac + 0.15) * horizonY);
        if (y1 > y0) {
          const lg = ctx.createLinearGradient(x, y0, x, y1);
          lg.addColorStop(0, 'rgba(0,0,0,0)');
          lg.addColorStop(1, rgba(theme.primaryRgb, 0.20 * k));
          ctx.strokeStyle = lg;
          ctx.lineWidth = 1.1;
          ctx.beginPath();
          ctx.moveTo(x, y0);
          ctx.lineTo(x, y1);
          ctx.stroke();
        }
      }

      ctx.save();
      ctx.beginPath();
      ctx.rect(0, horizonY, width, height - horizonY);
      ctx.clip();
      ctx.strokeStyle = rgba(theme.primaryRgb, 0.28 * k);
      ctx.beginPath();
      ctx.moveTo(0, horizonY);
      ctx.lineTo(width, horizonY);
      ctx.stroke();
      ctx.strokeStyle = rgba(theme.secondaryRgb, 0.15 * k);
      for (let i = -12; i <= 12; i++) {
        ctx.beginPath();
        ctx.moveTo(vpX + i * 22, horizonY);
        ctx.lineTo(vpX + i * width * 0.16, height + 20);
        ctx.stroke();
      }
      const scroll = (time * 0.34 * (0.4 + 0.6 * k)) % 1;
      for (let r = 0; r < 10; r++) {
        const p = Math.pow((r + scroll) / 10, 2.25);
        const y = horizonY + p * (height - horizonY + 18);
        ctx.strokeStyle = rgba(theme.primaryRgb, (0.03 + 0.18 * p) * k);
        ctx.beginPath();
        ctx.moveTo(0, y);
        ctx.lineTo(width, y);
        ctx.stroke();
      }
      ctx.restore();
    } else if (theme.bgStyle === 'void') {
      const mx = width * (0.5 + Math.sin(time * 0.22) * 0.12);
      const my = height * 0.36;
      const g = ctx.createRadialGradient(mx, my, 12, mx, my, Math.max(width, height) * 0.56);
      g.addColorStop(0, rgba(theme.secondaryRgb, 0.12 * k));
      g.addColorStop(0.55, rgba(theme.primaryRgb, 0.045 * k));
      g.addColorStop(1, 'rgba(0,0,0,0)');
      ctx.fillStyle = g;
      ctx.fillRect(0, 0, width, height);
    } else if (theme.bgStyle === 'noir') {
      const drift = Math.sin(time * 0.18) * 30;
      const g = ctx.createLinearGradient(width * 0.2 + drift, 0, width * 0.55 + drift, height * 0.88);
      g.addColorStop(0, rgba(theme.secondaryRgb, 0.08 * k));
      g.addColorStop(0.4, rgba(theme.primaryRgb, 0.05 * k));
      g.addColorStop(1, 'rgba(0,0,0,0)');
      ctx.fillStyle = g;
      ctx.beginPath();
      ctx.moveTo(width * 0.08 + drift, 0);
      ctx.lineTo(width * 0.36 + drift, 0);
      ctx.lineTo(width * 0.74 + drift, height * 0.88);
      ctx.lineTo(width * 0.22 + drift, height * 0.88);
      ctx.closePath();
      ctx.fill();
    } else if (theme.bgStyle === 'sweep') {
      const sx = (((time * 0.08) % 1.8) - 0.4) * width;
      const g = ctx.createLinearGradient(sx - width * 0.25, 0, sx + width * 0.25, height);
      g.addColorStop(0, 'rgba(0,0,0,0)');
      g.addColorStop(0.5, rgba(theme.primaryRgb, 0.075 * k));
      g.addColorStop(1, 'rgba(0,0,0,0)');
      ctx.fillStyle = g;
      ctx.fillRect(0, 0, width, height);
    } else {
      const mx = width * (0.36 + Math.sin(time * 0.14) * 0.09);
      const g = ctx.createRadialGradient(mx, height * 0.32, 20, mx, height * 0.32, Math.max(width, height) * 0.58);
      g.addColorStop(0, rgba(theme.primaryRgb, 0.09 * k));
      g.addColorStop(0.6, rgba(theme.secondaryRgb, 0.03 * k));
      g.addColorStop(1, 'rgba(0,0,0,0)');
      ctx.fillStyle = g;
      ctx.fillRect(0, 0, width, height);
    }
  }

  return { init, setTheme, setIntensity, render };
})();
