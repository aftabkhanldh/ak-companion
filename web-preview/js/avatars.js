/**
 * RUAK (Part 2) — Exact 1:1 60fps Multi-Layered Morph Avatars, Fluid Waveform & Theme Swatch Renderer
 * Matches Android MorphAvatarCanvas.kt 1:1 across all 7 avatars.
 */
window.RUAKAvatars = (function () {
  function rgba(rgb, a) {
    return `rgba(${rgb[0]},${rgb[1]},${rgb[2]},${Math.max(0, Math.min(1, a)).toFixed(4)})`;
  }

  function computeAmp(state, t, audioLevel) {
    const breath = 0.5 + 0.5 * Math.sin(t * (state === 'calm' ? 1.05 : 1.75));
    if (state === 'speaking') return Math.min(1.25, 0.42 + Math.abs(Math.sin(t * 9.2)) * 0.42 + audioLevel * 0.45);
    if (state === 'listening') return Math.min(1.25, 0.30 + audioLevel * 0.95 + breath * 0.14);
    if (state === 'thinking') return 0.34 + Math.abs(Math.sin(t * 4.4)) * 0.30;
    if (state === 'calm') return breath * 0.24;
    return breath * 0.28;
  }

  /* 1. KINETIC ASTROLABE (DEFAULT) */
  function drawKineticAstrolabe(ctx, cx, cy, s, t, theme, state, amp, speed) {
    const gold = theme.primaryRgb;
    const cyan = theme.secondaryRgb;
    const thinking = state === 'thinking';
    const nucPulse = 1 + (state === 'listening' ? amp * 0.22 : state === 'speaking' ? amp * 0.16 : Math.sin(t * 1.65) * 0.055);

    ctx.save();
    ctx.translate(cx, cy);

    const halo = ctx.createRadialGradient(0, 0, s * 0.08, 0, 0, s * 1.08);
    halo.addColorStop(0, rgba(thinking ? cyan : gold, 0.21 + amp * 0.12));
    halo.addColorStop(0.5, rgba(gold, 0.065));
    halo.addColorStop(1, 'rgba(0,0,0,0)');
    ctx.fillStyle = halo;
    ctx.beginPath(); ctx.arc(0, 0, s * 1.08, 0, Math.PI * 2); ctx.fill();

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
    ctx.beginPath(); ctx.arc(0, 0, bezelR, 0, Math.PI * 2); ctx.stroke();

    ctx.strokeStyle = rgba(gold, 0.26);
    ctx.lineWidth = 1;
    ctx.beginPath(); ctx.arc(0, 0, bezelR + Math.max(2.5, s * 0.025), 0, Math.PI * 2); ctx.stroke();

    ctx.strokeStyle = '#1a222e';
    ctx.lineWidth = 1.4;
    ctx.beginPath(); ctx.arc(0, 0, bezelR - bezStroke * 0.85, 0, Math.PI * 2); ctx.stroke();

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

    ctx.save();
    ctx.rotate((t * speed * (thinking ? 54 : 11)) * Math.PI / 180);
    const trackR = s * 0.82;
    ctx.strokeStyle = rgba(thinking ? cyan : gold, thinking ? 0.82 : 0.36);
    ctx.lineWidth = 1.7;
    ctx.beginPath(); ctx.arc(0, 0, trackR, -0.66, thinking ? 0.86 : 0.28); ctx.stroke();
    ctx.strokeStyle = 'rgba(138,153,176,0.32)';
    ctx.lineWidth = 1.2;
    ctx.beginPath(); ctx.arc(0, 0, trackR, 2.48, 3.38); ctx.stroke();
    ctx.restore();

    // Ring A: Brushed Dark Titanium
    ctx.save();
    ctx.rotate((24 + t * 18 * speed) * Math.PI / 180);
    const rxA = s * 0.76, ryA = s * (0.29 + Math.sin(t * 0.55 * speed) * 0.08);
    const gA = ctx.createLinearGradient(-rxA, -ryA, rxA, ryA);
    gA.addColorStop(0, '#1f2733'); gA.addColorStop(0.35, '#8e9fb6'); gA.addColorStop(0.65, '#283242'); gA.addColorStop(1, '#6b7b93');
    ctx.strokeStyle = gA;
    ctx.lineWidth = Math.max(3.4, s * 0.042);
    ctx.beginPath(); ctx.ellipse(0, 0, rxA, ryA, 0, 0, Math.PI * 2); ctx.stroke();
    ctx.strokeStyle = 'rgba(243,247,252,0.44)';
    ctx.lineWidth = 1.5;
    ctx.beginPath(); ctx.ellipse(0, 0, rxA, ryA, 0, -0.96, 0.02); ctx.stroke();
    for (let k = 0; k < 8; k++) {
      const a = k * Math.PI / 4;
      const px = Math.cos(a) * rxA, py = Math.sin(a) * ryA;
      ctx.fillStyle = '#0a0f16';
      ctx.beginPath(); ctx.arc(px, py, Math.max(1.8, s * 0.016), 0, Math.PI * 2); ctx.fill();
      ctx.fillStyle = rgba(gold, 0.62);
      ctx.beginPath(); ctx.arc(px, py, Math.max(0.9, s * 0.008), 0, Math.PI * 2); ctx.fill();
    }
    ctx.restore();

    // Ring B: Matte Carbon + Ice Cyan
    ctx.save();
    ctx.rotate((-38 - t * 26 * speed) * Math.PI / 180);
    const rxB = s * 0.64, ryB = s * (0.38 + Math.cos(t * 0.68 * speed) * 0.11);
    const gB = ctx.createLinearGradient(-rxB, ryB, rxB, -ryB);
    gB.addColorStop(0, '#141a24'); gB.addColorStop(0.5, '#475469'); gB.addColorStop(1, rgba(cyan, 0.55));
    ctx.strokeStyle = gB;
    ctx.lineWidth = Math.max(2.6, s * 0.032);
    ctx.beginPath(); ctx.ellipse(0, 0, rxB, ryB, 0, 0, Math.PI * 2); ctx.stroke();
    ctx.strokeStyle = rgba(cyan, thinking ? 0.92 : 0.56);
    ctx.lineWidth = 1.9;
    ctx.beginPath(); ctx.ellipse(0, 0, rxB, ryB, 0, 1.92, thinking ? 3.52 : 2.86); ctx.stroke();
    ctx.restore();

    // Ring C: Warm Tungsten-Gold
    ctx.save();
    ctx.rotate((62 + t * 38 * speed) * Math.PI / 180);
    const rxC = s * 0.50, ryC = s * (0.24 + Math.abs(Math.sin(t * 0.85 * speed)) * 0.18);
    const gC = ctx.createLinearGradient(-rxC, -ryC, rxC, ryC);
    gC.addColorStop(0, rgba(gold, 0.25)); gC.addColorStop(0.45, rgba(gold, 1)); gC.addColorStop(0.75, '#8c6b38'); gC.addColorStop(1, rgba(gold, 0.92));
    ctx.strokeStyle = gC;
    ctx.lineWidth = Math.max(2, s * 0.025);
    ctx.beginPath(); ctx.ellipse(0, 0, rxC, ryC, 0, 0, Math.PI * 2); ctx.stroke();
    ctx.strokeStyle = 'rgba(255,244,220,0.74)';
    ctx.lineWidth = 1.4;
    ctx.beginPath(); ctx.ellipse(0, 0, rxC, ryC, 0, 3.49, 4.26); ctx.stroke();
    ctx.restore();

    if (state === 'listening' || state === 'speaking') {
      ctx.strokeStyle = rgba(state === 'listening' ? cyan : gold, Math.min(0.48, 0.34 * amp));
      ctx.lineWidth = 1.5;
      ctx.beginPath(); ctx.arc(0, 0, s * (0.34 + amp * 0.34), 0, Math.PI * 2); ctx.stroke();
    }

    const glowR = s * 0.38 * nucPulse;
    const cg = ctx.createRadialGradient(0, 0, 2, 0, 0, glowR);
    cg.addColorStop(0, rgba(gold, 0.58)); cg.addColorStop(0.45, rgba(thinking ? cyan : gold, 0.24)); cg.addColorStop(1, 'rgba(0,0,0,0)');
    ctx.fillStyle = cg;
    ctx.beginPath(); ctx.arc(0, 0, glowR, 0, Math.PI * 2); ctx.fill();

    const coreR = s * 0.165 * nucPulse;
    const nuc = ctx.createRadialGradient(-coreR * 0.18, -coreR * 0.18, 1, 0, 0, coreR * 1.15);
    nuc.addColorStop(0, '#ffffff'); nuc.addColorStop(0.38, '#ffe5b4'); nuc.addColorStop(0.75, theme.primary); nuc.addColorStop(1, '#422f15');
    ctx.fillStyle = nuc;
    ctx.beginPath(); ctx.arc(0, 0, coreR, 0, Math.PI * 2); ctx.fill();

    ctx.fillStyle = 'rgba(255,248,231,0.88)';
    ctx.beginPath(); ctx.arc(0, 0, coreR * 0.42, 0, Math.PI * 2); ctx.fill();
    ctx.restore();
  }

  /* 2. OBSIDIAN FERROFLUID — Organic Liquid-Metal Magnetic Sphere + Molten-Gold Veins */
  function drawObsidianFerrofluid(ctx, cx, cy, s, t, theme, state, amp, speed) {
    const gold = theme.primaryRgb;
    const waveAmp = (state === 'speaking' || state === 'listening') ? 0.16 + amp * 0.14 : 0.085;
    const baseR = s * 0.56;

    ctx.save();
    ctx.translate(cx, cy);

    const corona = ctx.createRadialGradient(0, 0, 4, 0, 0, s * 0.98);
    corona.addColorStop(0, rgba(gold, 0.26 + amp * 0.16));
    corona.addColorStop(0.55, 'rgba(62,44,18,0.14)');
    corona.addColorStop(1, 'rgba(0,0,0,0)');
    ctx.fillStyle = corona;
    ctx.beginPath(); ctx.arc(0, 0, s * 0.98, 0, Math.PI * 2); ctx.fill();

    const pts = 72;
    ctx.beginPath();
    for (let i = 0; i <= pts; i++) {
      const a = (i / pts) * Math.PI * 2;
      const spike = Math.sin(a * 5 + t * 2.1 * speed) * 0.55 +
        Math.sin(a * 9 - t * 2.9 * speed) * 0.30 +
        Math.cos(a * 3 + t * 1.3 * speed) * 0.15;
      const r = baseR * (1 + spike * waveAmp);
      const px = Math.cos(a) * r, py = Math.sin(a) * r;
      if (i === 0) ctx.moveTo(px, py); else ctx.lineTo(px, py);
    }
    ctx.closePath();

    const shellFill = ctx.createRadialGradient(-baseR * 0.26, -baseR * 0.30, 2, 0, 0, baseR * 1.45);
    shellFill.addColorStop(0, '#3b4352');
    shellFill.addColorStop(0.48, '#101319');
    shellFill.addColorStop(1, '#040508');
    ctx.fillStyle = shellFill;
    ctx.fill();

    const rimGrad = ctx.createLinearGradient(-baseR, -baseR, baseR, baseR);
    rimGrad.addColorStop(0, rgba(gold, 0.85));
    rimGrad.addColorStop(0.32, '#7b8b9e');
    rimGrad.addColorStop(0.65, rgba(gold, 0.28));
    rimGrad.addColorStop(1, '#ffe0a0');
    ctx.strokeStyle = rimGrad;
    ctx.lineWidth = Math.max(2, s * 0.022);
    ctx.stroke();

    // Molten-gold internal veins
    for (let v = 0; v < 3; v++) {
      const phase = t * (1.5 + v * 0.4) * speed + v * 2.1;
      ctx.beginPath();
      for (let k = 0; k <= 28; k++) {
        const u = k / 28;
        const a = phase + u * Math.PI * 1.45;
        const rad = baseR * (0.28 + v * 0.16 + Math.sin(u * 9 + t * 3) * 0.09);
        const px = Math.cos(a) * rad, py = Math.sin(a) * rad * 0.72;
        if (k === 0) ctx.moveTo(px, py); else ctx.lineTo(px, py);
      }
      ctx.strokeStyle = rgba(gold, 0.45 + (v === 0 ? 0.35 : 0.15));
      ctx.lineWidth = Math.max(1.4, s * (0.018 - v * 0.003));
      ctx.lineCap = 'round';
      ctx.stroke();
    }

    // Crisp liquid-metal specular crescent
    ctx.strokeStyle = 'rgba(243,247,252,0.55)';
    ctx.lineWidth = Math.max(2.2, s * 0.025);
    ctx.lineCap = 'round';
    ctx.beginPath();
    ctx.arc(0, 0, baseR * 0.74, -2.53, -1.40);
    ctx.stroke();

    // Molten heart
    const heart = ctx.createRadialGradient(0, 0, 1, 0, 0, baseR * 0.28);
    heart.addColorStop(0, '#fff0c8');
    heart.addColorStop(0.5, theme.primary);
    heart.addColorStop(1, 'rgba(0,0,0,0)');
    ctx.fillStyle = heart;
    ctx.beginPath(); ctx.arc(0, 0, baseR * (0.24 + amp * 0.06), 0, Math.PI * 2); ctx.fill();

    ctx.restore();
  }

  /* 3. EVENT HORIZON — Gravitational Singularity Bending Silver & Deep Indigo Arcs */
  function drawEventHorizon(ctx, cx, cy, s, t, theme, state, amp, speed) {
    const silver = [220, 230, 247];
    const indigo = [107, 99, 255];
    const bhR = s * (0.31 + (state === 'listening' ? amp * 0.03 : 0));
    const diskW = s * 0.90, diskH = s * 0.19;

    ctx.save();
    ctx.translate(cx, cy);

    const field = ctx.createRadialGradient(0, 0, bhR * 0.6, 0, 0, s * 0.98);
    field.addColorStop(0, rgba(indigo, 0.34 + amp * 0.12));
    field.addColorStop(0.55, rgba(silver, 0.12));
    field.addColorStop(1, 'rgba(0,0,0,0)');
    ctx.fillStyle = field;
    ctx.beginPath(); ctx.arc(0, 0, s * 0.98, 0, Math.PI * 2); ctx.fill();

    // Upper gravitationally lensed arc
    const lensGrad = ctx.createLinearGradient(-bhR * 1.4, -bhR, bhR * 1.4, bhR);
    lensGrad.addColorStop(0, 'rgba(0,0,0,0)');
    lensGrad.addColorStop(0.35, rgba(silver, 0.9));
    lensGrad.addColorStop(0.7, rgba(indigo, 0.85));
    lensGrad.addColorStop(1, 'rgba(0,0,0,0)');
    ctx.strokeStyle = lensGrad;
    ctx.lineWidth = Math.max(3.2, s * 0.038);
    ctx.lineCap = 'round';
    ctx.beginPath(); ctx.arc(0, -bhR * 0.14, bhR * 1.38, 3.40, 6.02); ctx.stroke();

    ctx.strokeStyle = rgba(silver, 0.42);
    ctx.lineWidth = Math.max(2, s * 0.022);
    ctx.beginPath(); ctx.arc(0, bhR * 0.09, bhR * 1.24, 0.35, 2.79); ctx.stroke();

    // Back accretion plane
    ctx.save();
    ctx.rotate(-0.227);
    const backGrad = ctx.createLinearGradient(-diskW, 0, diskW, 0);
    backGrad.addColorStop(0, rgba(indigo, 0.25));
    backGrad.addColorStop(0.5, rgba(silver, 0.72));
    backGrad.addColorStop(1, rgba(indigo, 0.65));
    ctx.strokeStyle = backGrad;
    ctx.lineWidth = Math.max(4, s * 0.052);
    ctx.beginPath(); ctx.ellipse(0, 0, diskW, diskH, 0, 0, Math.PI * 2); ctx.stroke();
    ctx.restore();

    // Event horizon void sphere
    ctx.fillStyle = '#000000';
    ctx.beginPath(); ctx.arc(0, 0, bhR, 0, Math.PI * 2); ctx.fill();
    ctx.strokeStyle = rgba(silver, 0.90);
    ctx.lineWidth = Math.max(1.6, s * 0.018);
    ctx.stroke();

    // Front relativistic accretion band + shimmer arc
    ctx.save();
    ctx.rotate(-0.227);
    const frontGrad = ctx.createLinearGradient(-diskW, 0, diskW, 0);
    frontGrad.addColorStop(0, rgba(indigo, 0.95));
    frontGrad.addColorStop(0.35, rgba(silver, 0.96));
    frontGrad.addColorStop(0.6, '#ffffff');
    frontGrad.addColorStop(1, rgba(indigo, 0.92));
    ctx.strokeStyle = frontGrad;
    ctx.lineWidth = Math.max(3.4, s * 0.044);
    ctx.beginPath(); ctx.ellipse(0, 0, diskW, diskH, 0, 0, Math.PI); ctx.stroke();

    const head = ((t * 68 * speed) % 150) * Math.PI / 180;
    ctx.strokeStyle = 'rgba(255,255,255,0.92)';
    ctx.lineWidth = Math.max(2, s * 0.022);
    ctx.lineCap = 'round';
    ctx.beginPath(); ctx.ellipse(0, 0, diskW * 0.95, diskH * 0.95, 0, head, head + 0.52); ctx.stroke();
    ctx.restore();

    ctx.restore();
  }

  /* 4. AETHER MONOLITH — Rotating Faceted Smoked-Obsidian Crystal Sculpture */
  function drawAetherMonolith(ctx, cx, cy, s, t, theme, state, amp, speed) {
    const rotY = t * 0.58 * speed;
    const rotX = 0.28 + Math.sin(t * 0.42) * 0.14;
    const ice = [216, 232, 255];
    const twilight = [140, 127, 255];

    const verts = [
      [0, -1.18, 0],
      [0.58, -0.25, 0.36], [0, -0.25, 0.66], [-0.58, -0.25, 0.36],
      [-0.58, -0.25, -0.36], [0, -0.25, -0.66], [0.58, -0.25, -0.36],
      [0.46, 0.48, 0.28], [0, 0.48, 0.52], [-0.46, 0.48, 0.28],
      [-0.46, 0.48, -0.28], [0, 0.48, -0.52], [0.46, 0.48, -0.28],
      [0, 1.15, 0]
    ];
    const scale = s * (0.64 + amp * 0.04);
    const pv = verts.map(([x, y, z]) => {
      const x1 = x * Math.cos(rotY) - z * Math.sin(rotY);
      const z1 = x * Math.sin(rotY) + z * Math.cos(rotY);
      const y2 = y * Math.cos(rotX) - z1 * Math.sin(rotX);
      const z2 = y * Math.sin(rotX) + z1 * Math.cos(rotX);
      const pr = 3.6 / (3.6 - z2);
      return [x1 * scale * pr, y2 * scale * pr, z2];
    });

    ctx.save();
    ctx.translate(cx, cy + Math.sin(t * 1.4) * s * 0.03);

    const glow = ctx.createRadialGradient(0, 0, 4, 0, 0, s * 0.90);
    glow.addColorStop(0, rgba(twilight, 0.26 + amp * 0.14));
    glow.addColorStop(0.55, rgba(ice, 0.10));
    glow.addColorStop(1, 'rgba(0,0,0,0)');
    ctx.fillStyle = glow;
    ctx.beginPath(); ctx.arc(0, 0, s * 0.90, 0, Math.PI * 2); ctx.fill();

    ctx.strokeStyle = rgba(ice, 0.22);
    ctx.lineWidth = 1.1;
    ctx.beginPath(); ctx.ellipse(0, s * 0.58, s * 0.72, s * 0.10, 0, 0, Math.PI * 2); ctx.stroke();

    const faces = [];
    for (let i = 0; i < 6; i++) {
      const n = (i + 1) % 6;
      faces.push([0, 1 + i, 1 + n]);
      faces.push([1 + i, 7 + i, 7 + n, 1 + n]);
      faces.push([13, 7 + n, 7 + i]);
    }

    faces
      .map((f, idx) => ({ f, idx, z: f.reduce((acc, v) => acc + pv[v][2], 0) / f.length }))
      .sort((a, b) => a.z - b.z)
      .forEach(({ f, idx, z }) => {
        ctx.beginPath();
        ctx.moveTo(pv[f[0]][0], pv[f[0]][1]);
        for (let j = 1; j < f.length; j++) ctx.lineTo(pv[f[j]][0], pv[f[j]][1]);
        ctx.closePath();
        ctx.fillStyle = z > 0.25 ? 'rgba(31,39,59,0.88)' : idx % 2 === 0 ? 'rgba(16,21,34,0.82)' : rgba(twilight, 0.18);
        ctx.fill();
        ctx.strokeStyle = rgba(z > 0.15 ? ice : twilight, 0.56 + amp * 0.22);
        ctx.lineWidth = Math.max(1.1, s * 0.015);
        ctx.stroke();
      });

    ctx.strokeStyle = rgba(ice, 0.72);
    ctx.lineWidth = Math.max(1.8, s * 0.022);
    ctx.lineCap = 'round';
    ctx.beginPath(); ctx.moveTo(0, -s * 0.45); ctx.lineTo(0, s * 0.42); ctx.stroke();

    const core = ctx.createRadialGradient(0, 0, 1, 0, 0, s * 0.24);
    core.addColorStop(0, '#ffffff');
    core.addColorStop(0.45, rgba(twilight, 0.55));
    core.addColorStop(1, 'rgba(0,0,0,0)');
    ctx.fillStyle = core;
    ctx.beginPath(); ctx.arc(0, 0, s * (0.20 + amp * 0.05), 0, Math.PI * 2); ctx.fill();

    ctx.restore();
  }

  /* 5. STEALTH CORE — Angular Forged-Carbon Artifact + Amber-Crimson Optical Slits */
  function drawStealthCore(ctx, cx, cy, s, t, theme, state, amp, speed) {
    const amber = [255, 154, 77];
    const crimson = [217, 83, 79];

    ctx.save();
    ctx.translate(cx, cy + Math.sin(t * 1.6) * s * 0.032);

    const hover = ctx.createRadialGradient(0, s * 0.46, 2, 0, s * 0.46, s * 0.46);
    hover.addColorStop(0, rgba(amber, 0.30 + amp * 0.16));
    hover.addColorStop(1, 'rgba(0,0,0,0)');
    ctx.fillStyle = hover;
    ctx.beginPath(); ctx.ellipse(0, s * 0.45, s * 0.46, s * 0.15, 0, 0, Math.PI * 2); ctx.fill();

    // Side aerodynamic tungsten stabilizer fins
    for (const side of [-1, 1]) {
      ctx.beginPath();
      ctx.moveTo(side * s * 0.34, -s * 0.18);
      ctx.lineTo(side * s * 0.78, -s * 0.06);
      ctx.lineTo(side * s * 0.68, s * 0.18);
      ctx.lineTo(side * s * 0.30, s * 0.14);
      ctx.closePath();
      const fg = ctx.createLinearGradient(0, -s * 0.18, 0, s * 0.18);
      fg.addColorStop(0, '#28303d'); fg.addColorStop(1, '#0e1117');
      ctx.fillStyle = fg; ctx.fill();
      ctx.strokeStyle = 'rgba(107,123,146,0.55)'; ctx.lineWidth = 1.4; ctx.lineJoin = 'miter'; ctx.stroke();
    }

    // Main angular forged-carbon core chassis
    ctx.beginPath();
    ctx.moveTo(0, -s * 0.42);
    ctx.lineTo(s * 0.44, -s * 0.24);
    ctx.lineTo(s * 0.56, 0);
    ctx.lineTo(s * 0.38, s * 0.32);
    ctx.lineTo(0, s * 0.42);
    ctx.lineTo(-s * 0.38, s * 0.32);
    ctx.lineTo(-s * 0.56, 0);
    ctx.lineTo(-s * 0.44, -s * 0.24);
    ctx.closePath();
    const hg = ctx.createLinearGradient(0, -s * 0.42, 0, s * 0.42);
    hg.addColorStop(0, '#232b38'); hg.addColorStop(0.55, '#0b0e14'); hg.addColorStop(1, '#141922');
    ctx.fillStyle = hg; ctx.fill();
    const hBorder = ctx.createLinearGradient(-s * 0.5, -s * 0.4, s * 0.5, s * 0.4);
    hBorder.addColorStop(0, '#8c9bb2'); hBorder.addColorStop(0.5, '#2e3b50'); hBorder.addColorStop(1, rgba(amber, 0.72));
    ctx.strokeStyle = hBorder; ctx.lineWidth = Math.max(1.8, s * 0.02); ctx.stroke();

    // Recessed tactical visor plate
    ctx.beginPath();
    ctx.moveTo(-s * 0.36, -s * 0.09); ctx.lineTo(s * 0.36, -s * 0.09);
    ctx.lineTo(s * 0.42, s * 0.01); ctx.lineTo(s * 0.34, s * 0.09);
    ctx.lineTo(-s * 0.34, s * 0.09); ctx.lineTo(-s * 0.42, s * 0.01);
    ctx.closePath();
    ctx.fillStyle = '#040507'; ctx.fill();
    ctx.strokeStyle = rgba(amber, 0.32); ctx.lineWidth = 1; ctx.stroke();

    // Amber-crimson optical segments
    const count = 7;
    for (let i = 0; i < count; i++) {
      const dist = Math.abs(i - 3) / 3;
      const scan = state === 'thinking'
        ? (Math.sin(t * 7 * speed - i * 0.85) * 0.5 + 0.5)
        : (1 - dist * 0.52) * (0.48 + amp * 0.52);
      const x = -s * 0.26 + i * (s * 0.52 / (count - 1));
      const h = s * (0.032 + scan * 0.048);
      ctx.fillStyle = i === 3 ? rgba(amber, 1) : rgba(crimson, 0.35 + scan * 0.65);
      ctx.fillRect(x - s * 0.022, -h / 2, s * 0.044, h);
    }
    ctx.restore();
  }

  /* 6. CIPHER ENTITY — Volumetric Holographic Scan-Planes + Cold Emerald-Cyan Telemetry */
  function drawCipherEntity(ctx, cx, cy, s, t, theme, state, amp, speed) {
    const teal = [57, 232, 204];
    const ice = [140, 255, 240];

    ctx.save();
    ctx.translate(cx, cy + Math.sin(t * 1.6) * s * 0.025);

    const halo = ctx.createRadialGradient(0, 0, 4, 0, 0, s * 0.92);
    halo.addColorStop(0, rgba(teal, 0.24 + amp * 0.14));
    halo.addColorStop(1, 'rgba(0,0,0,0)');
    ctx.fillStyle = halo;
    ctx.beginPath(); ctx.arc(0, 0, s * 0.92, 0, Math.PI * 2); ctx.fill();

    for (let r = 0; r < 2; r++) {
      ctx.save();
      ctx.rotate(((r === 0 ? 15 : -18) + Math.sin(t * 0.5 + r) * 5) * Math.PI / 180);
      const rx = s * (0.72 + r * 0.10), ry = s * (0.16 + r * 0.04);
      ctx.strokeStyle = rgba(r === 0 ? teal : [99, 210, 255], 0.45);
      ctx.lineWidth = 1.3;
      ctx.beginPath(); ctx.ellipse(0, s * 0.06, rx, ry, 0, 0, Math.PI * 2); ctx.stroke();
      const a = t * (r === 0 ? 1.4 : -1.1) * speed;
      ctx.fillStyle = rgba(ice, 1);
      ctx.beginPath(); ctx.arc(Math.cos(a) * rx, s * 0.06 + Math.sin(a) * ry, Math.max(2.4, s * 0.025), 0, Math.PI * 2); ctx.fill();
      ctx.restore();
    }

    const slices = 22;
    for (let i = 0; i < slices; i++) {
      const u = i / (slices - 1);
      const y = -s * 0.54 + u * s * 1.04;
      let w;
      if (u < 0.12) w = Math.sin((u / 0.12) * Math.PI * 0.5) * 0.27;
      else if (u < 0.40) w = 0.27 + Math.sin(((u - 0.12) / 0.28) * Math.PI) * 0.12;
      else if (u < 0.66) w = 0.36 - ((u - 0.40) / 0.26) * 0.19;
      else if (u < 0.78) w = 0.17 + ((u - 0.66) / 0.12) * 0.04;
      else w = 0.21 + ((u - 0.78) / 0.22) * 0.30;
      const rx = w * s * (1 + Math.sin(t * 4.5 + i * 0.45) * 0.015 * (amp + 0.15));
      const ry = rx * 0.21;
      const wave = 0.5 + 0.5 * Math.sin(t * 3.8 * speed - u * 6.5);
      ctx.strokeStyle = rgba(teal, 0.20 + wave * (0.42 + amp * 0.24));
      ctx.lineWidth = 1.3;
      ctx.beginPath(); ctx.ellipse(0, y, rx, ry, 0, 0, Math.PI * 2); ctx.stroke();
    }

    ctx.fillStyle = rgba(ice, 1);
    ctx.fillRect(-s * 0.15, -s * 0.10, s * 0.095, s * 0.028);
    ctx.fillRect(s * 0.055, -s * 0.10, s * 0.095, s * 0.028);

    const base = ctx.createRadialGradient(0, s * 0.60, 2, 0, s * 0.60, s * 0.46);
    base.addColorStop(0, rgba(teal, 0.38)); base.addColorStop(1, 'rgba(0,0,0,0)');
    ctx.fillStyle = base;
    ctx.beginPath(); ctx.ellipse(0, s * 0.60, s * 0.44, s * 0.08, 0, 0, Math.PI * 2); ctx.fill();

    ctx.restore();
  }

  /* 7. BAT — Matte-Titanium Winged Mechanical Entity (selectable avatar only) */
  function drawBat(ctx, cx, cy, s, t, theme, state, amp) {
    const flapDeg = Math.sin(t * (state === 'speaking' ? 4.6 : 1.5)) * (2 + amp * 4) * Math.PI / 180;
    const rim = theme.primaryRgb;

    ctx.save();
    ctx.translate(cx, cy + Math.sin(t * 1.4) * s * 0.03);

    const halo = ctx.createRadialGradient(0, 0, 4, 0, 0, s * 0.92);
    halo.addColorStop(0, rgba(rim, 0.18 + amp * 0.12));
    halo.addColorStop(1, 'rgba(0,0,0,0)');
    ctx.fillStyle = halo;
    ctx.beginPath(); ctx.arc(0, 0, s * 0.92, 0, Math.PI * 2); ctx.fill();

    for (const side of [-1, 1]) {
      ctx.save();
      ctx.scale(side, 1);
      ctx.rotate(flapDeg);
      ctx.beginPath();
      ctx.moveTo(s * 0.13, -s * 0.12); ctx.lineTo(s * 0.44, -s * 0.25); ctx.lineTo(s * 0.90, -s * 0.42);
      ctx.lineTo(s * 0.72, -s * 0.08); ctx.lineTo(s * 0.85, s * 0.12); ctx.lineTo(s * 0.57, s * 0.06);
      ctx.lineTo(s * 0.48, s * 0.25); ctx.lineTo(s * 0.27, s * 0.15); ctx.lineTo(s * 0.15, s * 0.30);
      ctx.closePath();
      const wg = ctx.createLinearGradient(0, -s * 0.4, s * 0.9, s * 0.3);
      wg.addColorStop(0, '#283242'); wg.addColorStop(0.55, '#0e1218'); wg.addColorStop(1, '#19202b');
      ctx.fillStyle = wg; ctx.fill();
      ctx.strokeStyle = rgba(rim, 0.72); ctx.lineWidth = Math.max(1.6, s * 0.017); ctx.lineJoin = 'miter'; ctx.stroke();
      ctx.strokeStyle = 'rgba(140,155,178,0.40)'; ctx.lineWidth = 1.2;
      ctx.beginPath(); ctx.moveTo(s * 0.18, -s * 0.04); ctx.lineTo(s * 0.64, -s * 0.20); ctx.stroke();
      ctx.restore();
    }

    ctx.beginPath();
    ctx.moveTo(0, -s * 0.27); ctx.lineTo(-s * 0.11, -s * 0.44); ctx.lineTo(-s * 0.20, -s * 0.16);
    ctx.lineTo(-s * 0.22, s * 0.11); ctx.lineTo(-s * 0.10, s * 0.31); ctx.lineTo(0, s * 0.44);
    ctx.lineTo(s * 0.10, s * 0.31); ctx.lineTo(s * 0.22, s * 0.11); ctx.lineTo(s * 0.20, -s * 0.16);
    ctx.lineTo(s * 0.11, -s * 0.44);
    ctx.closePath();
    const cg = ctx.createLinearGradient(0, -s * 0.44, 0, s * 0.44);
    cg.addColorStop(0, '#313c4e'); cg.addColorStop(0.5, '#0d1117'); cg.addColorStop(1, '#1a222e');
    ctx.fillStyle = cg; ctx.fill();
    ctx.strokeStyle = 'rgba(243,247,252,0.45)'; ctx.lineWidth = 1.4; ctx.stroke();

    ctx.strokeStyle = theme.primary;
    ctx.lineWidth = Math.max(2.4, s * 0.034);
    ctx.lineCap = 'round';
    for (const side of [-1, 1]) {
      ctx.beginPath();
      ctx.moveTo(side * s * 0.045, -s * 0.03);
      ctx.quadraticCurveTo(side * s * 0.095, -s * (0.068 + amp * 0.018), side * s * 0.148, -s * 0.056);
      ctx.stroke();
    }
    ctx.fillStyle = rgba(rim, 0.72);
    ctx.fillRect(-s * 0.018, s * 0.12, s * 0.036, s * (0.14 + amp * 0.04));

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
      case 'ferrofluid': drawObsidianFerrofluid(ctx, cx, cy, s, t, theme, state, amp, speed); break;
      case 'event_horizon': drawEventHorizon(ctx, cx, cy, s, t, theme, state, amp, speed); break;
      case 'aether_monolith': drawAetherMonolith(ctx, cx, cy, s, t, theme, state, amp, speed); break;
      case 'stealth_core': drawStealthCore(ctx, cx, cy, s, t, theme, state, amp, speed); break;
      case 'cipher_entity': drawCipherEntity(ctx, cx, cy, s, t, theme, state, amp, speed); break;
      case 'bat': drawBat(ctx, cx, cy, s, t, theme, state, amp); break;
      case 'astrolabe':
      default: drawKineticAstrolabe(ctx, cx, cy, s, t, theme, state, amp, speed); break;
    }
  }

  function renderThemeSwatch(canvas, theme) {
    if (!canvas) return;
    const dpr = Math.min(window.devicePixelRatio || 1, 2);
    const rect = canvas.getBoundingClientRect();
    const w = Math.max(80, Math.floor(rect.width)), h = Math.max(40, Math.floor(rect.height));
    if (canvas.width !== Math.floor(w * dpr) || canvas.height !== Math.floor(h * dpr)) {
      canvas.width = Math.floor(w * dpr); canvas.height = Math.floor(h * dpr);
    }
    const ctx = canvas.getContext('2d');
    ctx.setTransform(dpr, 0, 0, dpr, 0, 0);
    const bg = ctx.createLinearGradient(0, 0, w, h);
    bg.addColorStop(0, theme.bgVoid);
    bg.addColorStop(0.55, theme.ambient);
    bg.addColorStop(1, theme.surface);
    ctx.fillStyle = bg;
    ctx.fillRect(0, 0, w, h);

    const glow = ctx.createRadialGradient(w * 0.72, h * 0.4, 2, w * 0.72, h * 0.4, w * 0.62);
    glow.addColorStop(0, rgba(theme.primaryRgb, 0.52));
    glow.addColorStop(1, 'rgba(0,0,0,0)');
    ctx.fillStyle = glow;
    ctx.fillRect(0, 0, w, h);

    if (theme.bgStyle === 'cipher') {
      ctx.strokeStyle = rgba(theme.primaryRgb, 0.25);
      ctx.lineWidth = 0.8;
      for (let i = 1; i < 4; i++) {
        ctx.beginPath(); ctx.moveTo(0, h * (0.55 + i * 0.12)); ctx.lineTo(w, h * (0.55 + i * 0.12)); ctx.stroke();
      }
    }

    ctx.strokeStyle = rgba(theme.secondaryRgb, 0.48);
    ctx.lineWidth = 1.4;
    ctx.beginPath(); ctx.arc(w * 0.74, h * 0.5, h * 0.28, 0, Math.PI * 2); ctx.stroke();

    ctx.fillStyle = theme.primary;
    ctx.beginPath(); ctx.arc(w * 0.74, h * 0.5, h * 0.14, 0, Math.PI * 2); ctx.fill();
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

  return { renderAvatar, renderThemeSwatch, renderWaveform };
})();
