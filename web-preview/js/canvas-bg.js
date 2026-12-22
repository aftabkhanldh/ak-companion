/**
 * AK Procedural 60fps Live Animated Background Engine
 * Supports: Dark Hollywood Noir, Matrix / Sci-Fi Hologram World, + 6 Spectrum Themes
 * Lightweight Canvas 2D — zero heavy 3D libraries, adaptive DPR cap for crisp smooth motion.
 */
window.AKBackground = (function () {
  let canvas, ctx;
  let width = 0, height = 0, dpr = 1;
  let theme = window.AKConfig.getTheme('dark_hollywood');
  let intensity = 0.85;
  let time = 0;

  // Pre-allocated pools (no per-frame garbage collection)
  const DUST_COUNT = 54;
  const dust = [];
  const MIST_COUNT = 5;
  const mist = [];
  const GLYPHS = '0123456789ABCDEFアイウエオカキクケコサシスセソタチツテト◇◈△▽'.split('');
  let columns = [];

  function rand(min, max) {
    return min + Math.random() * (max - min);
  }

  function initPools() {
    dust.length = 0;
    for (let i = 0; i < DUST_COUNT; i++) {
      dust.push({
        x: Math.random(),
        y: Math.random(),
        r: rand(0.55, 1.8),
        vx: rand(-0.004, 0.007),
        vy: rand(-0.009, -0.0018),
        alpha: rand(0.14, 0.58),
        phase: rand(0, Math.PI * 2),
        warm: Math.random() > 0.58
      });
    }

    mist.length = 0;
    for (let i = 0; i < MIST_COUNT; i++) {
      mist.push({
        x: rand(0.1, 0.9),
        y: rand(0.15, 0.85),
        rx: rand(0.32, 0.58),
        speed: rand(0.08, 0.16) * (i % 2 === 0 ? 1 : -1),
        phase: rand(0, Math.PI * 2),
        alpha: rand(0.045, 0.095)
      });
    }

    rebuildColumns();
  }

  function rebuildColumns() {
    const colSpacing = 26;
    const count = Math.max(18, Math.ceil(width / colSpacing));
    columns = [];
    for (let i = 0; i < count; i++) {
      columns.push({
        x: i * colSpacing + colSpacing * 0.5,
        y: rand(-height, height),
        speed: rand(32, 86),
        len: Math.floor(rand(7, 17)),
        alpha: rand(0.08, 0.34),
        seed: Math.floor(Math.random() * 1000)
      });
    }
  }

  function resize() {
    if (!canvas) return;
    dpr = Math.min(window.devicePixelRatio || 1, 1.75);
    width = window.innerWidth;
    height = window.innerHeight;
    canvas.width = Math.floor(width * dpr);
    canvas.height = Math.floor(height * dpr);
    canvas.style.width = width + 'px';
    canvas.style.height = height + 'px';
    ctx.setTransform(dpr, 0, 0, dpr, 0, 0);
    rebuildColumns();
  }

  function init(canvasEl) {
    canvas = canvasEl;
    ctx = canvas.getContext('2d', { alpha: false });
    resize();
    initPools();
    window.addEventListener('resize', resize);
  }

  function setTheme(themeId) {
    theme = window.AKConfig.getTheme(themeId);
  }

  function setIntensity(val) {
    intensity = Math.max(0, Math.min(1, Number(val)));
  }

  function rgba(rgb, a) {
    return `rgba(${rgb[0]},${rgb[1]},${rgb[2]},${a.toFixed(4)})`;
  }

  function drawBaseGradient() {
    const grad = ctx.createLinearGradient(0, 0, 0, height);
    grad.addColorStop(0, theme.baseTop);
    grad.addColorStop(0.55, '#05070a');
    grad.addColorStop(1, theme.baseBottom);
    ctx.fillStyle = grad;
    ctx.fillRect(0, 0, width, height);
  }

  function drawMist(alphaScale) {
    for (let i = 0; i < mist.length; i++) {
      const m = mist[i];
      const cx = (m.x + Math.sin(time * m.speed + m.phase) * 0.14) * width;
      const cy = (m.y + Math.cos(time * m.speed * 0.7 + m.phase) * 0.08) * height;
      const rad = Math.max(width, height) * m.rx;
      const rgb = i % 2 === 0 ? theme.secondaryRgb : theme.primaryRgb;
      const g = ctx.createRadialGradient(cx, cy, rad * 0.04, cx, cy, rad);
      g.addColorStop(0, rgba(rgb, m.alpha * alphaScale));
      g.addColorStop(0.5, rgba(rgb, m.alpha * 0.35 * alphaScale));
      g.addColorStop(1, 'rgba(0,0,0,0)');
      ctx.fillStyle = g;
      ctx.fillRect(0, 0, width, height);
    }
  }

  function drawHollywoodNoir(dt, k) {
    // Volumetric moonlight shafts from upper-left
    ctx.save();
    ctx.globalCompositeOperation = 'screen';
    const rays = [
      { ox: width * 0.12, spread: 0.24, angle: 0.36, alpha: 0.085 * k, rgb: theme.secondaryRgb },
      { ox: width * 0.34, spread: 0.17, angle: 0.32, alpha: 0.055 * k, rgb: theme.secondaryRgb },
      { ox: width * 0.78, spread: 0.20, angle: -0.28, alpha: 0.042 * k, rgb: theme.primaryRgb }
    ];
    rays.forEach((ray, idx) => {
      const drift = Math.sin(time * 0.18 + idx * 1.9) * 32;
      const x0 = ray.ox + drift;
      const x1 = x0 + Math.tan(ray.angle) * height;
      const wTop = width * ray.spread * 0.32;
      const wBot = width * ray.spread * 1.15;
      const g = ctx.createLinearGradient(x0, 0, x1, height * 0.92);
      g.addColorStop(0, rgba(ray.rgb, ray.alpha));
      g.addColorStop(0.45, rgba(ray.rgb, ray.alpha * 0.42));
      g.addColorStop(1, 'rgba(0,0,0,0)');
      ctx.fillStyle = g;
      ctx.beginPath();
      ctx.moveTo(x0 - wTop, -20);
      ctx.lineTo(x0 + wTop, -20);
      ctx.lineTo(x1 + wBot, height * 0.95);
      ctx.lineTo(x1 - wBot, height * 0.95);
      ctx.closePath();
      ctx.fill();
    });
    ctx.restore();

    drawMist(0.95 * k);

    // Subtle weathered bronze/gold horizon rim blending with BAT Mech Core
    const rimGrad = ctx.createRadialGradient(
      width * 0.5, height * 0.98, 10,
      width * 0.5, height * 0.98, Math.max(width * 0.65, 360)
    );
    rimGrad.addColorStop(0, rgba(theme.primaryRgb, 0.11 * k));
    rimGrad.addColorStop(0.55, rgba(theme.primaryRgb, 0.03 * k));
    rimGrad.addColorStop(1, 'rgba(0,0,0,0)');
    ctx.fillStyle = rimGrad;
    ctx.fillRect(0, 0, width, height);

    drawDust(dt, k);

    // Ultra-subtle filmic architectural corner crosshairs
    ctx.strokeStyle = rgba(theme.secondaryRgb, 0.09 * k);
    ctx.lineWidth = 1;
    const m = 22, l = 14;
    ctx.beginPath();
    ctx.moveTo(m, m + l); ctx.lineTo(m, m); ctx.lineTo(m + l, m);
    ctx.moveTo(width - m - l, m); ctx.lineTo(width - m, m); ctx.lineTo(width - m, m + l);
    ctx.stroke();
  }

  function drawMatrixHologram(dt, k) {
    const horizonY = height * 0.62;
    const vpX = width * 0.5;

    // Cold ambient teal-cyan volumetric glow at horizon
    const glow = ctx.createRadialGradient(vpX, horizonY, 20, vpX, horizonY, Math.max(width, height) * 0.58);
    glow.addColorStop(0, rgba(theme.primaryRgb, 0.14 * k));
    glow.addColorStop(0.42, rgba(theme.secondaryRgb, 0.06 * k));
    glow.addColorStop(1, 'rgba(0,0,0,0)');
    ctx.fillStyle = glow;
    ctx.fillRect(0, 0, width, height);

    // Sparse cascading vertical encrypted glyph streams (cinema-grade, restrained)
    ctx.font = '11px "JetBrains Mono", monospace';
    ctx.textAlign = 'center';
    for (let i = 0; i < columns.length; i++) {
      const col = columns[i];
      col.y += col.speed * dt * (0.35 + k * 0.65);
      if (col.y - col.len * 15 > horizonY + 120) {
        col.y = rand(-height * 0.4, -20);
        col.speed = rand(28, 78);
      }
      // Skip alternate columns subtly for clean negative space
      if (i % 3 === 1) continue;

      for (let j = 0; j < col.len; j++) {
        const gy = col.y - j * 15;
        if (gy < -16 || gy > height) continue;
        const fade = (1 - j / col.len) * col.alpha * k;
        const horizonFade = gy > horizonY ? Math.max(0, 1 - (gy - horizonY) / 140) : 1;
        const a = fade * horizonFade;
        if (a < 0.015) continue;

        const glyphIdx = Math.abs(Math.floor(col.seed + j * 7 + time * (j === 0 ? 6 : 0.8))) % GLYPHS.length;
        ctx.fillStyle = j === 0
          ? rgba([210, 255, 245], Math.min(0.72 * k, a * 2.2))
          : rgba(theme.primaryRgb, a);
        ctx.fillText(GLYPHS[glyphIdx], col.x, gy);
      }
    }

    // 3D Perspective Holographic Grid Floor
    ctx.save();
    ctx.beginPath();
    ctx.rect(0, horizonY, width, height - horizonY);
    ctx.clip();

    // Horizon line
    ctx.strokeStyle = rgba(theme.primaryRgb, 0.28 * k);
    ctx.lineWidth = 1;
    ctx.beginPath();
    ctx.moveTo(0, horizonY + 0.5);
    ctx.lineTo(width, horizonY + 0.5);
    ctx.stroke();

    // Perspective vertical meridians
    const meridianCount = 16;
    ctx.strokeStyle = rgba(theme.secondaryRgb, 0.16 * k);
    for (let i = -meridianCount; i <= meridianCount; i++) {
      const topX = vpX + i * 24;
      const botX = vpX + i * (width * 0.15);
      ctx.beginPath();
      ctx.moveTo(topX, horizonY);
      ctx.lineTo(botX, height + 20);
      ctx.stroke();
    }

    // Animated receding horizontal depth lines
    const speed = (time * 0.42 * (0.4 + 0.6 * k)) % 1;
    const rows = 14;
    for (let r = 0; r < rows; r++) {
      const t = (r + speed) / rows;
      const p = Math.pow(t, 2.35);
      const y = horizonY + p * (height - horizonY + 24);
      ctx.strokeStyle = rgba(theme.primaryRgb, (0.04 + 0.20 * p) * k);
      ctx.beginPath();
      ctx.moveTo(0, y);
      ctx.lineTo(width, y);
      ctx.stroke();
    }
    ctx.restore();

    // Cold telemetry pulse rings expanding from horizon center
    const pulseCount = 2;
    for (let p = 0; p < pulseCount; p++) {
      const phase = ((time * 0.18 + p * 0.5) % 1);
      const rx = 60 + phase * Math.min(width * 0.46, 440);
      const ry = rx * 0.26;
      ctx.strokeStyle = rgba(theme.primaryRgb, (1 - phase) * 0.14 * k);
      ctx.lineWidth = 1;
      ctx.beginPath();
      ctx.ellipse(vpX, horizonY, rx, ry, 0, 0, Math.PI * 2);
      ctx.stroke();
    }

    // Subtle cinema optical scanlines
    ctx.fillStyle = `rgba(0,0,0,${(0.11 * k).toFixed(3)})`;
    for (let y = 0; y < height; y += 4) {
      ctx.fillRect(0, y, width, 1);
    }
  }

  function drawRadar(dt, k) {
    drawMist(0.75 * k);
    const cx = width * 0.5;
    const cy = height * 0.46;
    const maxR = Math.max(width, height) * 0.46;

    ctx.strokeStyle = rgba(theme.primaryRgb, 0.065 * k);
    ctx.lineWidth = 1;
    for (let i = 1; i <= 4; i++) {
      ctx.beginPath();
      ctx.arc(cx, cy, (maxR / 4) * i, 0, Math.PI * 2);
      ctx.stroke();
    }

    // Subtle sweeping ray
    const angle = time * 0.34;
    ctx.save();
    ctx.translate(cx, cy);
    ctx.rotate(angle);
    const sg = ctx.createLinearGradient(0, 0, maxR, 0);
    sg.addColorStop(0, rgba(theme.primaryRgb, 0.0));
    sg.addColorStop(1, rgba(theme.primaryRgb, 0.13 * k));
    ctx.strokeStyle = sg;
    ctx.beginPath();
    ctx.moveTo(0, 0);
    ctx.lineTo(maxR, 0);
    ctx.stroke();
    ctx.restore();

    drawDust(dt, k * 0.85);
  }

  function drawStarfield(dt, k) {
    drawMist(0.65 * k);
    // Diagonal titanium sheen
    const sheenX = ((time * 0.06) % 1.6 - 0.3) * width;
    const sheen = ctx.createLinearGradient(sheenX - 220, 0, sheenX + 220, height);
    sheen.addColorStop(0, 'rgba(0,0,0,0)');
    sheen.addColorStop(0.5, rgba(theme.primaryRgb, 0.045 * k));
    sheen.addColorStop(1, 'rgba(0,0,0,0)');
    ctx.fillStyle = sheen;
    ctx.fillRect(0, 0, width, height);
    drawDust(dt, k * 1.15);
  }

  function drawDust(dt, k) {
    for (let i = 0; i < dust.length; i++) {
      const p = dust[i];
      p.x += p.vx * dt * (0.4 + k * 0.6);
      p.y += p.vy * dt * (0.4 + k * 0.6);
      if (p.y < -0.02) { p.y = 1.02; p.x = Math.random(); }
      if (p.x < -0.02) p.x = 1.02;
      if (p.x > 1.02) p.x = -0.02;

      const twinkle = 0.55 + 0.45 * Math.sin(time * 1.4 + p.phase);
      const rgb = p.warm ? theme.primaryRgb : theme.secondaryRgb;
      ctx.fillStyle = rgba(rgb, p.alpha * twinkle * k);
      ctx.beginPath();
      ctx.arc(p.x * width, p.y * height, p.r, 0, Math.PI * 2);
      ctx.fill();
    }
  }

  function render(dt) {
    if (!ctx) return;
    time += dt;
    drawBaseGradient();
    const k = intensity;
    if (k <= 0.01) return;

    if (theme.bgStyle === 'matrix') {
      drawMatrixHologram(dt, k);
    } else if (theme.bgStyle === 'hollywood') {
      drawHollywoodNoir(dt, k);
    } else if (theme.bgStyle === 'radar') {
      drawRadar(dt, k);
    } else if (theme.bgStyle === 'starfield') {
      drawStarfield(dt, k);
    } else {
      drawMist(1.1 * k);
      drawDust(dt, k);
    }
  }

  return { init, setTheme, setIntensity, render };
})();
