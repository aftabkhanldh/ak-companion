/**
 * RUAK — Living 60fps Kinetic Astrolabe Core, Selectable Morph Avatars & Dual-Layer Fluid Sine Waveform
 */
window.RUAKAvatars = (function () {
  function rgba(rgb, a) {
    return `rgba(${rgb[0]},${rgb[1]},${rgb[2]},${Math.max(0, Math.min(1, a)).toFixed(4)})`;
  }

  function computeAmp(state, t, audioLevel) {
    const breath = 0.5 + 0.5 * Math.sin(t * (state === 'calm' ? 1.05 : 1.75));
    if (state === 'speaking') return Math.min(1.25, 0.42 + Math.abs(Math.sin(t * 9.2)) * 0.42 + audioLevel * 0.45);
    if (state === 'listening') return Math.min(1.25, 0.32 + audioLevel * 0.95 + breath * 0.14);
    if (state === 'thinking') return 0.34 + Math.abs(Math.sin(t * 4.4)) * 0.30;
    return breath * 0.28;
  }

  function drawKineticAstrolabe(ctx, cx, cy, s, t, theme, state, amp, speed) {
    const gold = theme.primaryRgb;
    const cyan = theme.secondaryRgb;
    const thinking = state === 'thinking';
    const nucPulse = 1 + (state === 'listening' ? amp * 0.22 : state === 'speaking' ? amp * 0.16 : Math.sin(t * 1.65) * 0.055);

    ctx.save();
    ctx.translate(cx, cy);

    // 1. Deep volumetric halo behind astrolabe
    const halo = ctx.createRadialGradient(0, 0, s * 0.08, 0, 0, s * 1.08);
    halo.addColorStop(0, rgba(thinking ? cyan : gold, 0.21 + amp * 0.12));
    halo.addColorStop(0.5, rgba(gold, 0.065));
    halo.addColorStop(1, 'rgba(0,0,0,0)');
    ctx.fillStyle = halo;
    ctx.beginPath();
    ctx.arc(0, 0, s * 1.08, 0, Math.PI * 2);
    ctx.fill();

    // 2. Outer precision engraved brushed-titanium bezel ring
    const bezelR = s * 0.94;
    const bezStroke = Math.max(4, s * 0.048);
    const bezGrad = ctx.createLinearGradient(-bezelR, -bezelR, bezelR, bezelR);
    bezGrad.addColorStop(0, '#2b3442');
    bezGrad.addColorStop(0.28, '#8a9ab0');
    bezGrad.addColorStop(0.5, '#181f29');
    bezGrad.addColorStop(0.75, '#7c8a9e');
    bezGrad.addColorStop(1, '#2b3442');
    ctx.strokeStyle = bezGrad;
    ctx.lineWidth = bezStroke;
    ctx.beginPath();
    ctx.arc(0, 0, bezelR, 0, Math.PI * 2);
    ctx.stroke();

    ctx.strokeStyle = rgba(gold, 0.26);
    ctx.lineWidth = 1;
    ctx.beginPath();
    ctx.arc(0, 0, bezelR + Math.max(2.5, s * 0.025), 0, Math.PI * 2);
    ctx.stroke();

    ctx.strokeStyle = '#1a222e';
    ctx.lineWidth = 1.4;
    ctx.beginPath();
    ctx.arc(0, 0, bezelR - bezStroke * 0.85, 0, Math.PI * 2);
    ctx.stroke();

    // 360° degree ticks & cardinal notches
    for (let i = 0; i < 72; i++) {
      const a = ((i * 5) - 90) * Math.PI / 180;
      const cardinal = i % 18 === 0;
      const major = i % 6 === 0;
      const rIn = bezelR - (cardinal ? s * 0.11 : major ? s * 0.08 : s * 0.055);
      const rOut = bezelR - s * 0.028;
      ctx.strokeStyle = cardinal
        ? rgba(gold, 0.94)
        : major
          ? 'rgba(159,176,199,0.72)'
          : 'rgba(77,92,114,0.45)';
      ctx.lineWidth = cardinal ? 2.1 : major ? 1.3 : 0.85;
      ctx.beginPath();
      ctx.moveTo(Math.cos(a) * rIn, Math.sin(a) * rIn);
      ctx.lineTo(Math.cos(a) * rOut, Math.sin(a) * rOut);
      ctx.stroke();
    }

    // Tracking arc
    ctx.save();
    ctx.rotate((t * speed * (thinking ? 54 : 11)) * Math.PI / 180);
    const trackR = s * 0.82;
    ctx.strokeStyle = rgba(thinking ? cyan : gold, thinking ? 0.82 : 0.36);
    ctx.lineWidth = 1.7;
    ctx.beginPath();
    ctx.arc(0, 0, trackR, -0.66, thinking ? 0.86 : 0.28);
    ctx.stroke();
    ctx.strokeStyle = 'rgba(138,153,176,0.32)';
    ctx.lineWidth = 1.2;
    ctx.beginPath();
    ctx.arc(0, 0, trackR, 2.48, 3.38);
    ctx.stroke();
    ctx.restore();

    // 3. Layered counter-rotating 3D-projected gyroscopic rings
    // Ring A: Brushed Dark Titanium
    ctx.save();
    ctx.rotate((24 + t * 18 * speed) * Math.PI / 180);
    const rxA = s * 0.76, ryA = s * (0.29 + Math.sin(t * 0.55 * speed) * 0.08);
    const gA = ctx.createLinearGradient(-rxA, -ryA, rxA, ryA);
    gA.addColorStop(0, '#1f2733');
    gA.addColorStop(0.35, '#8e9fb6');
    gA.addColorStop(0.65, '#283242');
    gA.addColorStop(1, '#6b7b93');
    ctx.strokeStyle = gA;
    ctx.lineWidth = Math.max(3.4, s * 0.042);
    ctx.beginPath();
    ctx.ellipse(0, 0, rxA, ryA, 0, 0, Math.PI * 2);
    ctx.stroke();
    ctx.strokeStyle = 'rgba(243,247,252,0.44)';
    ctx.lineWidth = 1.5;
    ctx.beginPath();
    ctx.ellipse(0, 0, rxA, ryA, 0, -0.96, 0.02);
    ctx.stroke();
    for (let k = 0; k < 8; k++) {
      const a = k * Math.PI / 4;
      const px = Math.cos(a) * rxA, py = Math.sin(a) * ryA;
      ctx.fillStyle = '#0a0f16';
      ctx.beginPath(); ctx.arc(px, py, Math.max(1.8, s * 0.016), 0, Math.PI * 2); ctx.fill();
      ctx.fillStyle = rgba(gold, 0.62);
      ctx.beginPath(); ctx.arc(px, py, Math.max(0.9, s * 0.008), 0, Math.PI * 2); ctx.fill();
    }
    ctx.restore();

    // Ring B: Matte Carbon + Ice Cyan micro-accent
    ctx.save();
    ctx.rotate((-38 - t * 26 * speed) * Math.PI / 180);
    const rxB = s * 0.64, ryB = s * (0.38 + Math.cos(t * 0.68 * speed) * 0.11);
    const gB = ctx.createLinearGradient(-rxB, ryB, rxB, -ryB);
    gB.addColorStop(0, '#141a24');
    gB.addColorStop(0.5, '#475469');
    gB.addColorStop(1, rgba(cyan, 0.55));
    ctx.strokeStyle = gB;
    ctx.lineWidth = Math.max(2.6, s * 0.032);
    ctx.beginPath();
    ctx.ellipse(0, 0, rxB, ryB, 0, 0, Math.PI * 2);
    ctx.stroke();
    ctx.strokeStyle = rgba(cyan, thinking ? 0.92 : 0.56);
    ctx.lineWidth = 1.9;
    ctx.beginPath();
    ctx.ellipse(0, 0, rxB, ryB, 0, 1.92, thinking ? 3.52 : 2.86);
    ctx.stroke();
    ctx.restore();

    // Ring C: Warm Tungsten-Gold inner horology ring
    ctx.save();
    ctx.rotate((62 + t * 38 * speed) * Math.PI / 180);
    const rxC = s * 0.50, ryC = s * (0.24 + Math.abs(Math.sin(t * 0.85 * speed)) * 0.18);
    const gC = ctx.createLinearGradient(-rxC, -ryC, rxC, ryC);
    gC.addColorStop(0, rgba(gold, 0.25));
    gC.addColorStop(0.45, rgba(gold, 1));
    gC.addColorStop(0.75, '#8c6b38');
    gC.addColorStop(1, rgba(gold, 0.92));
    ctx.strokeStyle = gC;
    ctx.lineWidth = Math.max(2, s * 0.025);
    ctx.beginPath();
    ctx.ellipse(0, 0, rxC, ryC, 0, 0, Math.PI * 2);
    ctx.stroke();
    ctx.strokeStyle = 'rgba(255,244,220,0.74)';
    ctx.lineWidth = 1.4;
    ctx.beginPath();
    ctx.ellipse(0, 0, rxC, ryC, 0, 3.49, 4.26);
    ctx.stroke();
    ctx.restore();

    // Listening / Speaking acoustic expansion ring
    if (state === 'listening' || state === 'speaking') {
      ctx.strokeStyle = rgba(state === 'listening' ? cyan : gold, Math.min(0.48, 0.34 * amp));
      ctx.lineWidth = 1.5;
      ctx.beginPath();
      ctx.arc(0, 0, s * (0.34 + amp * 0.34), 0, Math.PI * 2);
      ctx.stroke();
    }

    // 4. Multi-layered tungsten-white & warm gold central energy nucleus
    const glowR = s * 0.38 * nucPulse;
    const cg = ctx.createRadialGradient(0, 0, 2, 0, 0, glowR);
    cg.addColorStop(0, rgba(gold, 0.58));
    cg.addColorStop(0.45, rgba(thinking ? cyan : gold, 0.24));
    cg.addColorStop(1, 'rgba(0,0,0,0)');
    ctx.fillStyle = cg;
    ctx.beginPath();
    ctx.arc(0, 0, glowR, 0, Math.PI * 2);
    ctx.fill();

    const coreR = s * 0.165 * nucPulse;
    const nuc = ctx.createRadialGradient(-coreR * 0.18, -coreR * 0.18, 1, 0, 0, coreR * 1.15);
    nuc.addColorStop(0, '#ffffff');
    nuc.addColorStop(0.38, '#ffe5b4');
    nuc.addColorStop(0.75, theme.primary);
    nuc.addColorStop(1, '#422f15');
    ctx.fillStyle = nuc;
    ctx.beginPath();
    ctx.arc(0, 0, coreR, 0, Math.PI * 2);
    ctx.fill();

    ctx.fillStyle = 'rgba(255,248,231,0.88)';
    ctx.beginPath();
    ctx.arc(0, 0, coreR * 0.42, 0, Math.PI * 2);
    ctx.fill();

    ctx.restore();
  }

  function drawResonator(ctx, cx, cy, s, t, theme, state, amp, speed) {
    const col = state === 'thinking' ? theme.secondaryRgb : theme.primaryRgb;
    ctx.save(); ctx.translate(cx, cy);
    const g = ctx.createRadialGradient(0, 0, 4, 0, 0, s * 0.94);
    g.addColorStop(0, rgba(col, 0.26 + amp * 0.12)); g.addColorStop(1, 'rgba(0,0,0,0)');
    ctx.fillStyle = g; ctx.beginPath(); ctx.arc(0, 0, s * 0.94, 0, Math.PI * 2); ctx.fill();
    ctx.save(); ctx.rotate(t * speed * 0.32);
    ctx.strokeStyle = rgba(col, 0.65); ctx.lineWidth = 2.6;
    for (let i = 0; i < 3; i++) {
      ctx.beginPath(); ctx.arc(0, 0, s * 0.70, i * 2.09, i * 2.09 + 1.08); ctx.stroke();
    }
    ctx.restore();
    for (let i = 0; i < 36; i++) {
      const a = (i / 36) * Math.PI * 2;
      const w = Math.abs(Math.sin(a * 4 + t * 5));
      const r0 = s * 0.40, r1 = r0 + s * (0.04 + w * (0.05 + amp * 0.14));
      ctx.strokeStyle = rgba(col, 0.42 + w * 0.5); ctx.lineWidth = 1.8;
      ctx.beginPath(); ctx.moveTo(Math.cos(a) * r0, Math.sin(a) * r0); ctx.lineTo(Math.cos(a) * r1, Math.sin(a) * r1); ctx.stroke();
    }
    ctx.fillStyle = '#11161f'; ctx.strokeStyle = rgba(col, 0.85); ctx.lineWidth = 1.8;
    ctx.beginPath(); ctx.arc(0, 0, s * 0.30, 0, Math.PI * 2); ctx.fill(); ctx.stroke();
    ctx.fillStyle = '#fff8e8'; ctx.beginPath(); ctx.arc(0, 0, s * (0.10 + amp * 0.04), 0, Math.PI * 2); ctx.fill();
    ctx.restore();
  }

  function drawBat(ctx, cx, cy, s, t, theme, state, amp) {
    const flap = Math.sin(t * (state === 'speaking' ? 4.6 : 1.5)) * (0.04 + amp * 0.06);
    ctx.save(); ctx.translate(cx, cy + Math.sin(t * 1.4) * s * 0.03);
    for (const side of [-1, 1]) {
      ctx.save(); ctx.scale(side, 1); ctx.rotate(flap);
      ctx.fillStyle = '#141a24'; ctx.strokeStyle = rgba(theme.primaryRgb, 0.68); ctx.lineWidth = 1.6;
      ctx.beginPath();
      ctx.moveTo(s * 0.13, -s * 0.12); ctx.lineTo(s * 0.44, -s * 0.25); ctx.lineTo(s * 0.88, -s * 0.42);
      ctx.lineTo(s * 0.72, -s * 0.08); ctx.lineTo(s * 0.84, s * 0.11); ctx.lineTo(s * 0.57, s * 0.06);
      ctx.lineTo(s * 0.48, s * 0.25); ctx.lineTo(s * 0.27, s * 0.15); ctx.lineTo(s * 0.15, s * 0.30); ctx.closePath();
      ctx.fill(); ctx.stroke(); ctx.restore();
    }
    ctx.fillStyle = '#19212e'; ctx.strokeStyle = 'rgba(243,247,252,0.42)'; ctx.lineWidth = 1.4;
    ctx.beginPath();
    ctx.moveTo(0, -s * 0.27); ctx.lineTo(-s * 0.11, -s * 0.44); ctx.lineTo(-s * 0.20, -s * 0.16);
    ctx.lineTo(-s * 0.22, s * 0.11); ctx.lineTo(-s * 0.10, s * 0.31); ctx.lineTo(0, s * 0.44);
    ctx.lineTo(s * 0.10, s * 0.31); ctx.lineTo(s * 0.22, s * 0.11); ctx.lineTo(s * 0.20, -s * 0.16);
    ctx.lineTo(s * 0.11, -s * 0.44); ctx.closePath(); ctx.fill(); ctx.stroke();
    ctx.strokeStyle = theme.primary; ctx.lineWidth = Math.max(2, s * 0.032); ctx.lineCap = 'round';
    for (const side of [-1, 1]) {
      ctx.beginPath(); ctx.moveTo(side * s * 0.045, -s * 0.03); ctx.quadraticCurveTo(side * s * 0.095, -s * 0.07, side * s * 0.148, -s * 0.056); ctx.stroke();
    }
    ctx.restore();
  }

  function drawHologram(ctx, cx, cy, s, t, theme) {
    ctx.save(); ctx.translate(cx, cy + Math.sin(t * 1.6) * s * 0.025);
    const col = theme.secondaryRgb;
    for (let r = 0; r < 2; r++) {
      ctx.save(); ctx.rotate((r === 0 ? 0.24 : -0.3) + Math.sin(t * 0.5 + r) * 0.07);
      ctx.strokeStyle = rgba(r === 0 ? col : theme.primaryRgb, 0.44); ctx.lineWidth = 1.2;
      ctx.beginPath(); ctx.ellipse(0, s * 0.06, s * (0.7 + r * 0.1), s * (0.15 + r * 0.04), 0, 0, Math.PI * 2); ctx.stroke(); ctx.restore();
    }
    for (let i = 0; i < 20; i++) {
      const u = i / 19; const y = -s * 0.52 + u * s * 1.02;
      const w = u < 0.12 ? Math.sin(u / 0.12 * Math.PI * 0.5) * 0.27 : u < 0.4 ? 0.27 + Math.sin((u - 0.12) / 0.28 * Math.PI) * 0.11 : u < 0.66 ? 0.35 - (u - 0.4) / 0.26 * 0.18 : u < 0.78 ? 0.17 + (u - 0.66) / 0.12 * 0.04 : 0.21 + (u - 0.78) / 0.22 * 0.30;
      const rx = w * s;
      ctx.strokeStyle = rgba(col, 0.22 + (0.5 + 0.5 * Math.sin(t * 3.4 - u * 6.5)) * 0.46); ctx.lineWidth = 1.2;
      ctx.beginPath(); ctx.ellipse(0, y, rx, rx * 0.21, 0, 0, Math.PI * 2); ctx.stroke();
    }
    ctx.fillStyle = '#f3f7fc'; ctx.fillRect(-s * 0.15, -s * 0.10, s * 0.095, s * 0.028); ctx.fillRect(s * 0.055, -s * 0.10, s * 0.095, s * 0.028);
    ctx.restore();
  }

  function drawOrb(ctx, cx, cy, s, t, theme, state, amp, speed) {
    const r = s * (0.48 + amp * 0.04);
    ctx.save(); ctx.translate(cx, cy);
    ctx.save(); ctx.rotate(0.35 + t * 0.24 * speed);
    ctx.strokeStyle = rgba(theme.primaryRgb, 0.48); ctx.lineWidth = 1.5;
    ctx.beginPath(); ctx.ellipse(0, 0, s * 0.76, s * 0.22, 0, 0, Math.PI * 2); ctx.stroke(); ctx.restore();
    const og = ctx.createRadialGradient(-r * 0.3, -r * 0.3, 2, 0, 0, r * 1.2);
    og.addColorStop(0, '#283448'); og.addColorStop(0.5, '#11161f'); og.addColorStop(1, '#04060a');
    ctx.fillStyle = og; ctx.beginPath(); ctx.arc(0, 0, r, 0, Math.PI * 2); ctx.fill();
    ctx.strokeStyle = theme.primary; ctx.lineWidth = 2.4; ctx.lineCap = 'round';
    for (const side of [-1, 1]) {
      ctx.beginPath(); ctx.moveTo(side * r * 0.34 - r * 0.09, 0); ctx.quadraticCurveTo(side * r * 0.34, state === 'calm' ? r * 0.06 : -r * 0.12, side * r * 0.34 + r * 0.09, 0); ctx.stroke();
    }
    ctx.restore();
  }

  function drawPrism(ctx, cx, cy, s, t, theme, amp, speed) {
    const ry = t * 0.72 * speed, rx = 0.42 + Math.sin(t * 0.45) * 0.15;
    const verts = [[0,-1,0],[1,0,0],[0,0,1],[-1,0,0],[0,0,-1],[0,1,0]];
    const faces = [[0,1,2],[0,2,3],[0,3,4],[0,4,1],[5,2,1],[5,3,2],[5,4,3],[5,1,4]];
    const scale = s * (0.58 + amp * 0.04);
    const pv = verts.map(([x, y, z]) => {
      const x1 = x * Math.cos(ry) - z * Math.sin(ry), z1 = x * Math.sin(ry) + z * Math.cos(ry);
      const y2 = y * Math.cos(rx) - z1 * Math.sin(rx), z2 = y * Math.sin(rx) + z1 * Math.cos(rx);
      const p = 3.2 / (3.2 - z2);
      return [x1 * scale * p, y2 * scale * p, z2];
    });
    ctx.save(); ctx.translate(cx, cy);
    faces.map(f => ({ f, z: (pv[f[0]][2] + pv[f[1]][2] + pv[f[2]][2]) / 3 })).sort((a, b) => a.z - b.z).forEach(({ f }, i) => {
      ctx.fillStyle = i % 2 === 0 ? 'rgba(17,22,31,0.85)' : rgba(theme.secondaryRgb, 0.22);
      ctx.strokeStyle = rgba(theme.primaryRgb, 0.72); ctx.lineWidth = 1.3;
      ctx.beginPath(); ctx.moveTo(pv[f[0]][0], pv[f[0]][1]); ctx.lineTo(pv[f[1]][0], pv[f[1]][1]); ctx.lineTo(pv[f[2]][0], pv[f[2]][1]); ctx.closePath(); ctx.fill(); ctx.stroke();
    });
    ctx.fillStyle = '#f3f7fc'; ctx.beginPath(); ctx.arc(0, 0, Math.max(2.5, s * 0.05), 0, Math.PI * 2); ctx.fill();
    ctx.restore();
  }

  function drawPod(ctx, cx, cy, s, t, theme, state, amp) {
    ctx.save(); ctx.translate(cx, cy + Math.sin(t * 1.5) * s * 0.03);
    ctx.fillStyle = '#141a24'; ctx.strokeStyle = rgba(theme.primaryRgb, 0.6); ctx.lineWidth = 1.5;
    ctx.beginPath(); ctx.moveTo(-s * 0.38, -s * 0.28); ctx.lineTo(s * 0.38, -s * 0.28); ctx.lineTo(s * 0.58, -s * 0.06); ctx.lineTo(s * 0.50, s * 0.20); ctx.lineTo(s * 0.20, s * 0.30); ctx.lineTo(-s * 0.20, s * 0.30); ctx.lineTo(-s * 0.50, s * 0.20); ctx.lineTo(-s * 0.58, -s * 0.06); ctx.closePath(); ctx.fill(); ctx.stroke();
    ctx.fillStyle = '#030507'; ctx.fillRect(-s * 0.4, -s * 0.075, s * 0.8, s * 0.14);
    for (let i = 0; i < 9; i++) {
      const scan = state === 'thinking' ? Math.sin(t * 7 - i * 0.7) * 0.5 + 0.5 : 0.45 + amp * 0.55;
      const sx = -s * 0.28 + i * s * 0.07, sh = s * (0.025 + scan * 0.04);
      ctx.fillStyle = rgba(theme.primaryRgb, 0.35 + scan * 0.65); ctx.fillRect(sx - s * 0.018, -sh / 2, s * 0.036, sh);
    }
    ctx.restore();
  }

  function drawSingularity(ctx, cx, cy, s, t, theme, amp, speed) {
    const bhR = s * 0.30, dw = s * 0.84, dh = s * 0.19;
    ctx.save(); ctx.translate(cx, cy);
    ctx.save(); ctx.rotate(-0.19); ctx.strokeStyle = rgba(theme.secondaryRgb, 0.48); ctx.lineWidth = 3.5; ctx.beginPath(); ctx.ellipse(0, 0, dw, dh, 0, 0, Math.PI * 2); ctx.stroke(); ctx.restore();
    ctx.fillStyle = '#000000'; ctx.strokeStyle = rgba(theme.primaryRgb, 0.85); ctx.lineWidth = 1.5;
    ctx.beginPath(); ctx.arc(0, 0, bhR, 0, Math.PI * 2); ctx.fill(); ctx.stroke();
    ctx.save(); ctx.rotate(-0.19); ctx.strokeStyle = theme.primary; ctx.lineWidth = 3;
    ctx.beginPath(); ctx.ellipse(0, 0, dw, dh, 0, 0, Math.PI); ctx.stroke(); ctx.restore();
    ctx.restore();
  }

  function drawHelix(ctx, cx, cy, s, t, theme, amp, speed) {
    ctx.save(); ctx.translate(cx, cy);
    [[0.70, 0.27, theme.primaryRgb], [0.55, 0.55, theme.secondaryRgb], [0.42, 0.20, [243, 247, 252]]].forEach(([rx, ry, col], i) => {
      ctx.save(); ctx.rotate(t * speed * (i % 2 === 0 ? 0.52 : -0.66) + i);
      ctx.strokeStyle = rgba(col, 0.65); ctx.lineWidth = 1.4;
      ctx.beginPath(); ctx.ellipse(0, 0, s * rx, s * ry, 0, 0, Math.PI * 2); ctx.stroke(); ctx.restore();
    });
    for (const sign of [1, -1]) {
      ctx.strokeStyle = rgba(sign === 1 ? theme.primaryRgb : theme.secondaryRgb, 0.9); ctx.lineWidth = 1.8;
      ctx.beginPath();
      for (let i = 0; i <= 20; i++) {
        const u = i / 20, y = -s * 0.34 + u * s * 0.68, x = sign * Math.sin(t * 2.5 * speed + u * 5.2) * s * 0.16;
        if (i === 0) ctx.moveTo(x, y); else ctx.lineTo(x, y);
      }
      ctx.stroke();
    }
    ctx.fillStyle = '#f3f7fc'; ctx.beginPath(); ctx.arc(0, 0, s * (0.075 + amp * 0.02), 0, Math.PI * 2); ctx.fill();
    ctx.restore();
  }

  function renderAvatar(canvas, opts) {
    if (!canvas) return;
    const dpr = Math.min(window.devicePixelRatio || 1, 2);
    const rect = canvas.getBoundingClientRect();
    const w = Math.max(40, Math.floor(rect.width)), h = Math.max(40, Math.floor(rect.height));
    if (canvas.width !== Math.floor(w * dpr) || canvas.height !== Math.floor(h * dpr)) {
      canvas.width = Math.floor(w * dpr); canvas.height = Math.floor(h * dpr);
    }
    const ctx = canvas.getContext('2d');
    ctx.setTransform(dpr, 0, 0, dpr, 0, 0);
    ctx.clearRect(0, 0, w, h);

    const cx = w * 0.5, cy = h * 0.5, s = Math.min(w, h) * 0.46;
    const t = opts.time || 0, theme = opts.theme, state = opts.state || 'idle', audio = opts.audioLevel || 0;
    const amp = computeAmp(state, t, audio);
    const speed = state === 'thinking' ? 2.35 : state === 'speaking' ? 1.65 : state === 'listening' ? 1.35 : state === 'calm' ? 0.65 : 1.0;

    switch (opts.avatarId) {
      case 'resonator': drawResonator(ctx, cx, cy, s, t, theme, state, amp, speed); break;
      case 'bat': drawBat(ctx, cx, cy, s, t, theme, state, amp); break;
      case 'hologram': drawHologram(ctx, cx, cy, s, t, theme); break;
      case 'orb': drawOrb(ctx, cx, cy, s, t, theme, state, amp, speed); break;
      case 'prism': drawPrism(ctx, cx, cy, s, t, theme, amp, speed); break;
      case 'pod': drawPod(ctx, cx, cy, s, t, theme, state, amp); break;
      case 'singularity': drawSingularity(ctx, cx, cy, s, t, theme, amp, speed); break;
      case 'helix': drawHelix(ctx, cx, cy, s, t, theme, amp, speed); break;
      case 'astrolabe':
      default: drawKineticAstrolabe(ctx, cx, cy, s, t, theme, state, amp, speed); break;
    }
  }

  function renderWaveform(canvas, opts) {
    if (!canvas) return;
    const dpr = Math.min(window.devicePixelRatio || 1, 2);
    const rect = canvas.getBoundingClientRect();
    const w = Math.max(40, Math.floor(rect.width)), h = Math.max(20, Math.floor(rect.height));
    if (canvas.width !== Math.floor(w * dpr) || canvas.height !== Math.floor(h * dpr)) {
      canvas.width = Math.floor(w * dpr); canvas.height = Math.floor(h * dpr);
    }
    const ctx = canvas.getContext('2d');
    ctx.setTransform(dpr, 0, 0, dpr, 0, 0);
    ctx.clearRect(0, 0, w, h);

    const midY = h / 2, t = opts.time || 0, theme = opts.theme, state = opts.state || 'idle', audio = opts.audioLevel || 0;
    const energy = state === 'speaking' ? 0.72 + audio * 0.55 : state === 'listening' ? 0.45 + audio * 0.90 : state === 'thinking' ? 0.40 : state === 'calm' ? 0.16 : 0.18;
    const freq = state === 'speaking' ? 1.6 : state === 'listening' ? 1.35 : state === 'thinking' ? 1.8 : 1.0;

    // Secondary fluid cyan sine wave
    const gradB = ctx.createLinearGradient(0, 0, w, 0);
    gradB.addColorStop(0, 'rgba(0,0,0,0)');
    gradB.addColorStop(0.5, rgba(theme.secondaryRgb, 0.58));
    gradB.addColorStop(1, 'rgba(0,0,0,0)');
    ctx.strokeStyle = gradB; ctx.lineWidth = 1.6;
    ctx.beginPath();
    for (let i = 0; i <= 80; i++) {
      const u = i / 80, env = Math.sin(u * Math.PI);
      const y = midY + Math.sin(u * 7.2 * freq + t * 2.6 * freq + 1.4) * (h * 0.25) * energy * env;
      if (i === 0) ctx.moveTo(u * w, y); else ctx.lineTo(u * w, y);
    }
    ctx.stroke();

    // Primary fluid tungsten-gold sine wave
    const gradA = ctx.createLinearGradient(0, 0, w, 0);
    gradA.addColorStop(0, 'rgba(0,0,0,0)');
    gradA.addColorStop(0.5, rgba(theme.primaryRgb, 0.88));
    gradA.addColorStop(1, 'rgba(0,0,0,0)');
    ctx.strokeStyle = gradA; ctx.lineWidth = 2.0;
    ctx.beginPath();
    for (let i = 0; i <= 80; i++) {
      const u = i / 80, env = Math.sin(u * Math.PI);
      const y = midY + Math.sin(u * 10.5 * freq - t * 3.8 * freq) * (h * 0.35) * energy * env;
      if (i === 0) ctx.moveTo(u * w, y); else ctx.lineTo(u * w, y);
    }
    ctx.stroke();
  }

  return { renderAvatar, renderWaveform };
})();
