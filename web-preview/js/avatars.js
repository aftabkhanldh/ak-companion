/**
 * AK — 7 Procedural Voice & State-Reactive Morph Avatars
 * Shared renderer for Hero HUD canvas + Studio interactive mini-previews.
 * States: idle | listening | thinking | speaking | sukoon
 */
window.AKAvatars = (function () {
  function rgba(rgb, a) {
    return `rgba(${rgb[0]},${rgb[1]},${rgb[2]},${Math.max(0, Math.min(1, a)).toFixed(4)})`;
  }

  function getStateEnergy(state, t, audioLevel) {
    const breath = 0.5 + 0.5 * Math.sin(t * (state === 'sukoon' ? 1.1 : 1.9));
    switch (state) {
      case 'listening': return { speed: 1.5, pulse: 0.45 + breath * 0.25 + audioLevel * 0.9, eyeGlow: 0.95 };
      case 'thinking':  return { speed: 2.3, pulse: 0.3 + Math.abs(Math.sin(t * 4.2)) * 0.45, eyeGlow: 0.85 };
      case 'speaking':  return { speed: 1.8, pulse: 0.35 + audioLevel * 1.15 + Math.abs(Math.sin(t * 8.5)) * 0.25, eyeGlow: 1.0 };
      case 'sukoon':    return { speed: 0.55, pulse: breath * 0.28, eyeGlow: 0.55 };
      default:          return { speed: 1.0, pulse: breath * 0.22, eyeGlow: 0.72 };
    }
  }

  function drawVisualizerRing(ctx, cx, cy, r, t, theme, state, audioLevel) {
    const bars = 64;
    const baseR = r * 0.88;
    const energy = state === 'speaking' ? (0.4 + audioLevel * 1.1) : state === 'listening' ? (0.35 + audioLevel * 0.95) : state === 'thinking' ? 0.32 : 0.12;

    // Outer razor hairline
    ctx.strokeStyle = rgba(theme.secondaryRgb, 0.12);
    ctx.lineWidth = 1;
    ctx.beginPath();
    ctx.arc(cx, cy, baseR, 0, Math.PI * 2);
    ctx.stroke();

    // Rotating arc segment
    ctx.save();
    ctx.translate(cx, cy);
    ctx.rotate(t * (state === 'thinking' ? 1.9 : 0.22));
    ctx.strokeStyle = rgba(theme.primaryRgb, state === 'thinking' ? 0.55 : 0.28);
    ctx.lineWidth = 1.25;
    ctx.beginPath();
    ctx.arc(0, 0, baseR + 6, -0.45, 0.9);
    ctx.stroke();
    ctx.beginPath();
    ctx.arc(0, 0, baseR + 6, Math.PI - 0.3, Math.PI + 0.55);
    ctx.stroke();
    ctx.restore();

    // Waveform ticks
    for (let i = 0; i < bars; i++) {
      const a = (i / bars) * Math.PI * 2 - Math.PI / 2;
      const wave =
        Math.sin(a * 6 + t * 4.2) * 0.5 +
        Math.sin(a * 11 - t * 2.8) * 0.35 +
        0.5;
      const len = (2 + wave * 15 * energy) * (state === 'sukoon' ? 0.55 : 1);
      const r0 = baseR + 10;
      const r1 = r0 + len;
      ctx.strokeStyle = i % 2 === 0
        ? rgba(theme.primaryRgb, 0.22 + wave * 0.45 * energy)
        : rgba(theme.secondaryRgb, 0.14 + wave * 0.3 * energy);
      ctx.lineWidth = 1.2;
      ctx.beginPath();
      ctx.moveTo(cx + Math.cos(a) * r0, cy + Math.sin(a) * r0);
      ctx.lineTo(cx + Math.cos(a) * r1, cy + Math.sin(a) * r1);
      ctx.stroke();
    }
  }

  /* 1. BAT MECH CORE (DEFAULT) */
  function drawBatMechCore(ctx, cx, cy, s, t, theme, state, e) {
    const hoverY = Math.sin(t * 1.5) * s * 0.035;
    const flap = Math.sin(t * (state === 'speaking' ? 5.2 : 1.7)) * (0.04 + e.pulse * 0.07);
    const lean = state === 'listening' ? 1.05 : 1.0;

    ctx.save();
    ctx.translate(cx, cy + hoverY);
    ctx.scale(lean, lean);

    // Subtle dark aura backplate
    const aura = ctx.createRadialGradient(0, 0, s * 0.1, 0, 0, s * 0.92);
    aura.addColorStop(0, rgba(theme.primaryRgb, 0.16 + e.pulse * 0.14));
    aura.addColorStop(0.55, rgba(theme.secondaryRgb, 0.06));
    aura.addColorStop(1, 'rgba(0,0,0,0)');
    ctx.fillStyle = aura;
    ctx.beginPath();
    ctx.arc(0, 0, s * 0.92, 0, Math.PI * 2);
    ctx.fill();

    // Mechanical ragged wing silhouette (left & right mirrored)
    for (const side of [-1, 1]) {
      ctx.save();
      ctx.scale(side, 1);
      ctx.rotate(flap);

      // Outer matte titanium wing blade
      const wg = ctx.createLinearGradient(0, -s * 0.3, s * 0.88, s * 0.25);
      wg.addColorStop(0, '#1e242f');
      wg.addColorStop(0.5, '#0b0e14');
      wg.addColorStop(1, '#141922');
      ctx.fillStyle = wg;
      ctx.strokeStyle = rgba(theme.primaryRgb, 0.58 + e.pulse * 0.28);
      ctx.lineWidth = Math.max(1, s * 0.015);
      ctx.beginPath();
      ctx.moveTo(s * 0.14, -s * 0.13);
      ctx.lineTo(s * 0.44, -s * 0.26);
      ctx.lineTo(s * 0.88, -s * 0.42);
      ctx.lineTo(s * 0.72, -s * 0.10);
      ctx.lineTo(s * 0.82, s * 0.09);
      ctx.lineTo(s * 0.56, s * 0.05);
      ctx.lineTo(s * 0.48, s * 0.24);
      ctx.lineTo(s * 0.28, s * 0.14);
      ctx.lineTo(s * 0.16, s * 0.28);
      ctx.closePath();
      ctx.fill();
      ctx.stroke();

      // Internal armor wing rib telemetry
      ctx.strokeStyle = rgba(theme.secondaryRgb, 0.38 + e.pulse * 0.2);
      ctx.lineWidth = Math.max(0.8, s * 0.009);
      ctx.beginPath();
      ctx.moveTo(s * 0.19, -s * 0.04);
      ctx.lineTo(s * 0.62, -s * 0.19);
      ctx.moveTo(s * 0.23, s * 0.05);
      ctx.lineTo(s * 0.51, s * 0.02);
      ctx.stroke();

      ctx.restore();
    }

    // Central armored cowl / mech chassis
    const cg = ctx.createLinearGradient(0, -s * 0.42, 0, s * 0.42);
    cg.addColorStop(0, '#262d3a');
    cg.addColorStop(0.5, '#0c0f15');
    cg.addColorStop(1, '#1a1f29');
    ctx.fillStyle = cg;
    ctx.strokeStyle = rgba(theme.secondaryRgb, 0.55);
    ctx.lineWidth = Math.max(1, s * 0.014);
    ctx.beginPath();
    ctx.moveTo(0, -s * 0.28);
    ctx.lineTo(-s * 0.11, -s * 0.44);
    ctx.lineTo(-s * 0.20, -s * 0.16);
    ctx.lineTo(-s * 0.22, s * 0.10);
    ctx.lineTo(-s * 0.10, s * 0.30);
    ctx.lineTo(0, s * 0.44);
    ctx.lineTo(s * 0.10, s * 0.30);
    ctx.lineTo(s * 0.22, s * 0.10);
    ctx.lineTo(s * 0.20, -s * 0.16);
    ctx.lineTo(s * 0.11, -s * 0.44);
    ctx.closePath();
    ctx.fill();
    ctx.stroke();

    // Subtle curved minimal light-eyes (blink occasionally)
    const blinkCycle = (t % 5.6);
    const isBlink = blinkCycle > 5.38 && state === 'idle';
    const eyeH = isBlink ? 0.01 : (state === 'sukoon' ? 0.035 : 0.045 + e.pulse * 0.02);
    const eyeColor = state === 'listening' ? [126, 240, 214] : theme.primaryRgb;

    for (const side of [-1, 1]) {
      ctx.save();
      ctx.scale(side, 1);
      ctx.strokeStyle = rgba(eyeColor, e.eyeGlow);
      ctx.shadowColor = rgba(eyeColor, 0.7);
      ctx.shadowBlur = s * 0.12;
      ctx.lineWidth = Math.max(1.8, s * 0.036);
      ctx.lineCap = 'round';
      ctx.beginPath();
      if (state === 'sukoon') {
        ctx.moveTo(s * 0.045, -s * 0.04);
        ctx.quadraticCurveTo(s * 0.095, -s * 0.015, s * 0.145, -s * 0.05);
      } else {
        ctx.moveTo(s * 0.042, -s * 0.03);
        ctx.quadraticCurveTo(s * 0.095, -s * (0.065 + eyeH * 0.35), s * 0.15, -s * 0.062);
      }
      ctx.stroke();
      ctx.restore();
    }

    // Core chest telemetry slit
    ctx.fillStyle = rgba(theme.primaryRgb, 0.45 + e.pulse * 0.55);
    ctx.shadowColor = rgba(theme.primaryRgb, 0.8);
    ctx.shadowBlur = s * 0.1;
    ctx.fillRect(-s * 0.018, s * 0.12, s * 0.036, s * (0.14 + e.pulse * 0.05));
    ctx.shadowBlur = 0;

    // Fine horizon orbital ring in thinking mode
    if (state === 'thinking') {
      ctx.rotate(t * 2.2);
      ctx.strokeStyle = rgba(theme.secondaryRgb, 0.5);
      ctx.lineWidth = 1;
      ctx.beginPath();
      ctx.ellipse(0, 0, s * 0.58, s * 0.14, 0.25, 0, Math.PI * 1.4);
      ctx.stroke();
    }

    ctx.restore();
  }

  /* 2. HOLOGRAM ENTITY (VOLUMETRIC SCI-FI PROJECTION) */
  function drawHologramEntity(ctx, cx, cy, s, t, theme, state, e) {
    const hoverY = Math.sin(t * 1.7) * s * 0.035;
    const holoRgb = state === 'listening' ? [126, 240, 214] : theme.primaryRgb;

    ctx.save();
    ctx.translate(cx, cy + hoverY);

    // Volumetric glow core
    const g = ctx.createRadialGradient(0, -s * 0.05, s * 0.04, 0, 0, s * 0.82);
    g.addColorStop(0, rgba(holoRgb, 0.24 + e.pulse * 0.14));
    g.addColorStop(0.5, rgba(theme.secondaryRgb, 0.07));
    g.addColorStop(1, 'rgba(0,0,0,0)');
    ctx.fillStyle = g;
    ctx.beginPath();
    ctx.arc(0, 0, s * 0.82, 0, Math.PI * 2);
    ctx.fill();

    // Tilted orbital data rings
    for (let r = 0; r < 2; r++) {
      ctx.save();
      ctx.rotate((r === 0 ? 0.22 : -0.28) + Math.sin(t * 0.5 + r) * 0.08);
      ctx.strokeStyle = rgba(r === 0 ? holoRgb : theme.secondaryRgb, 0.34 + e.pulse * 0.2);
      ctx.lineWidth = Math.max(0.9, s * 0.012);
      const rx = s * (0.68 + r * 0.1);
      const ry = s * (0.16 + r * 0.04);
      ctx.beginPath();
      ctx.ellipse(0, s * 0.04, rx, ry, 0, 0, Math.PI * 2);
      ctx.stroke();

      // Orbiting data node
      const a = t * (r === 0 ? 1.4 : -1.1) * e.speed;
      ctx.fillStyle = rgba([230, 255, 250], 0.9);
      ctx.beginPath();
      ctx.arc(Math.cos(a) * rx, s * 0.04 + Math.sin(a) * ry, Math.max(1.8, s * 0.024), 0, Math.PI * 2);
      ctx.fill();
      ctx.restore();
    }

    // Horizontal holographic scan-line neural head silhouette
    const slices = 22;
    const headTop = -s * 0.54;
    const headH = s * 1.06;
    for (let i = 0; i < slices; i++) {
      const u = i / (slices - 1); // 0 top, 1 bottom
      const y = headTop + u * headH;
      // Sculpted angular futuristic head/torso profile
      let w;
      if (u < 0.12) w = Math.sin((u / 0.12) * Math.PI * 0.5) * 0.28;
      else if (u < 0.42) w = 0.28 + Math.sin(((u - 0.12) / 0.30) * Math.PI) * 0.11;
      else if (u < 0.68) w = 0.36 - ((u - 0.42) / 0.26) * 0.19;
      else if (u < 0.78) w = 0.17 + ((u - 0.68) / 0.1) * 0.04;
      else w = 0.21 + ((u - 0.78) / 0.22) * 0.28;

      const rx = w * s * (1 + Math.sin(t * 5 + i * 0.5) * 0.018 * (e.pulse + 0.2));
      const ry = rx * 0.22;
      const scanWave = 0.5 + 0.5 * Math.sin(t * 3.6 - u * 7);
      const alpha = 0.18 + scanWave * (0.38 + e.pulse * 0.28);

      ctx.strokeStyle = rgba(holoRgb, alpha);
      ctx.lineWidth = Math.max(0.8, s * 0.011);
      ctx.beginPath();
      ctx.ellipse(0, y, rx, ry, 0, 0, Math.PI * 2);
      ctx.stroke();
    }

    // Minimal meridian wireframe ribs
    ctx.strokeStyle = rgba(theme.secondaryRgb, 0.22);
    ctx.lineWidth = Math.max(0.8, s * 0.009);
    for (const f of [-0.55, 0, 0.55]) {
      ctx.beginPath();
      ctx.moveTo(0, headTop);
      ctx.quadraticCurveTo(f * s * 0.58, -s * 0.05, f * s * 0.38, s * 0.50);
      ctx.stroke();
    }

    // Inner luminous neural eyes
    ctx.fillStyle = rgba([230, 255, 252], e.eyeGlow);
    ctx.shadowColor = rgba(holoRgb, 0.9);
    ctx.shadowBlur = s * 0.14;
    ctx.fillRect(-s * 0.15, -s * 0.09, s * 0.09, s * 0.025);
    ctx.fillRect(s * 0.06, -s * 0.09, s * 0.09, s * 0.025);
    ctx.shadowBlur = 0;

    // Emitter projection cone below
    const base = ctx.createLinearGradient(0, s * 0.52, 0, s * 0.72);
    base.addColorStop(0, rgba(holoRgb, 0.35 + e.pulse * 0.2));
    base.addColorStop(1, 'rgba(0,0,0,0)');
    ctx.fillStyle = base;
    ctx.beginPath();
    ctx.ellipse(0, s * 0.62, s * 0.42, s * 0.075, 0, 0, Math.PI * 2);
    ctx.fill();

    ctx.restore();
  }

  /* 3. SENTIENT ORB */
  function drawSentientOrb(ctx, cx, cy, s, t, theme, state, e) {
    const r = s * (0.45 + e.pulse * 0.04);
    ctx.save();
    ctx.translate(cx, cy + Math.sin(t * 1.4) * s * 0.025);

    // Outer ambient bloom
    const glow = ctx.createRadialGradient(0, 0, r * 0.4, 0, 0, s * 0.88);
    glow.addColorStop(0, rgba(theme.primaryRgb, 0.22 + e.pulse * 0.18));
    glow.addColorStop(0.6, rgba(theme.secondaryRgb, 0.07));
    glow.addColorStop(1, 'rgba(0,0,0,0)');
    ctx.fillStyle = glow;
    ctx.beginPath();
    ctx.arc(0, 0, s * 0.88, 0, Math.PI * 2);
    ctx.fill();

    // 3 thin counter-rotating orbital rings
    const configs = [
      { rx: 0.72, ry: 0.22, tilt: 0.35, spd: 0.55 },
      { rx: 0.66, ry: 0.20, tilt: -0.62, spd: -0.45 },
      { rx: 0.80, ry: 0.14, tilt: 0.05, spd: 0.28 }
    ];
    configs.forEach((cfg, idx) => {
      ctx.save();
      ctx.rotate(cfg.tilt + t * cfg.spd * 0.25 * e.speed);
      ctx.strokeStyle = rgba(idx === 0 ? theme.primaryRgb : theme.secondaryRgb, 0.32 + e.pulse * 0.2);
      ctx.lineWidth = Math.max(0.9, s * 0.012);
      ctx.beginPath();
      ctx.ellipse(0, 0, s * cfg.rx, s * cfg.ry, 0, 0, Math.PI * 2);
      ctx.stroke();
      const a = t * cfg.spd * 1.8 * e.speed + idx * 2;
      ctx.fillStyle = rgba(theme.primaryRgb, 0.9);
      ctx.beginPath();
      ctx.arc(Math.cos(a) * s * cfg.rx, Math.sin(a) * s * cfg.ry, Math.max(1.8, s * 0.025), 0, Math.PI * 2);
      ctx.fill();
      ctx.restore();
    });

    // Obsidian glass sphere
    const og = ctx.createRadialGradient(-r * 0.34, -r * 0.34, r * 0.05, 0, 0, r);
    og.addColorStop(0, '#27303e');
    og.addColorStop(0.35, '#0c0f15');
    og.addColorStop(0.85, '#040507');
    og.addColorStop(1, rgba(theme.primaryRgb, 0.48));
    ctx.fillStyle = og;
    ctx.beginPath();
    ctx.arc(0, 0, r, 0, Math.PI * 2);
    ctx.fill();

    // Specular rim arc
    ctx.strokeStyle = rgba([230, 240, 252], 0.28);
    ctx.lineWidth = Math.max(1, s * 0.016);
    ctx.beginPath();
    ctx.arc(0, 0, r * 0.88, -2.55, -1.6);
    ctx.stroke();

    // Minimal expressive light eyes
    const eyeCol = state === 'listening' ? [126, 240, 214] : theme.primaryRgb;
    ctx.strokeStyle = rgba(eyeCol, e.eyeGlow);
    ctx.shadowColor = rgba(eyeCol, 0.8);
    ctx.shadowBlur = s * 0.14;
    ctx.lineWidth = Math.max(2, s * 0.042);
    ctx.lineCap = 'round';
    const spread = r * 0.34;
    const eyeH = state === 'sukoon' ? -r * 0.06 : r * (0.1 + e.pulse * 0.06);
    for (const side of [-1, 1]) {
      ctx.beginPath();
      ctx.moveTo(side * spread - r * 0.09, 0);
      ctx.quadraticCurveTo(side * spread, -eyeH, side * spread + r * 0.09, 0);
      ctx.stroke();
    }
    ctx.shadowBlur = 0;

    ctx.restore();
  }

  /* 4. HOLOGRAPHIC PRISM (3D ROTATING OCTAHEDRON) */
  function drawPrism(ctx, cx, cy, s, t, theme, state, e) {
    ctx.save();
    ctx.translate(cx, cy + Math.sin(t * 1.4) * s * 0.03);

    const rotY = t * 0.72 * e.speed;
    const rotX = 0.42 + Math.sin(t * 0.45) * 0.18;
    const verts = [
      [0, -1, 0], [1, 0, 0], [0, 0, 1], [-1, 0, 0], [0, 0, -1], [0, 1, 0]
    ];
    const faces = [
      [0, 1, 2], [0, 2, 3], [0, 3, 4], [0, 4, 1],
      [5, 2, 1], [5, 3, 2], [5, 4, 3], [5, 1, 4]
    ];

    function project(v, scale) {
      let [x, y, z] = v;
      const cy1 = Math.cos(rotY), sy1 = Math.sin(rotY);
      const x1 = x * cy1 - z * sy1;
      const z1 = x * sy1 + z * cy1;
      const cx1 = Math.cos(rotX), sx1 = Math.sin(rotX);
      const y2 = y * cx1 - z1 * sx1;
      const z2 = y * sx1 + z1 * cx1;
      const p = 3.2 / (3.2 - z2);
      return [x1 * scale * p, y2 * scale * p, z2];
    }

    const scale = s * (0.52 + e.pulse * 0.04);
    const pv = verts.map(v => project(v, scale));

    // Inner glow core
    const g = ctx.createRadialGradient(0, 0, 2, 0, 0, s * 0.65);
    g.addColorStop(0, rgba(theme.primaryRgb, 0.32 + e.pulse * 0.25));
    g.addColorStop(0.55, rgba(theme.secondaryRgb, 0.08));
    g.addColorStop(1, 'rgba(0,0,0,0)');
    ctx.fillStyle = g;
    ctx.beginPath();
    ctx.arc(0, 0, s * 0.65, 0, Math.PI * 2);
    ctx.fill();

    // Depth-sorted translucent obsidian crystal faces
    const sorted = faces
      .map(f => ({ f, z: (pv[f[0]][2] + pv[f[1]][2] + pv[f[2]][2]) / 3 }))
      .sort((a, b) => a.z - b.z);

    sorted.forEach(({ f, z }, idx) => {
      const a = pv[f[0]], b = pv[f[1]], c = pv[f[2]];
      const alpha = 0.22 + (z + 1) * 0.22;
      ctx.fillStyle = idx % 2 === 0
        ? `rgba(14,19,27,${(alpha * 0.9).toFixed(3)})`
        : rgba(theme.secondaryRgb, alpha * 0.22);
      ctx.strokeStyle = z > 0
        ? rgba(theme.primaryRgb, 0.58 + e.pulse * 0.25)
        : rgba(theme.secondaryRgb, 0.28);
      ctx.lineWidth = Math.max(0.9, s * 0.013);
      ctx.beginPath();
      ctx.moveTo(a[0], a[1]);
      ctx.lineTo(b[0], b[1]);
      ctx.lineTo(c[0], c[1]);
      ctx.closePath();
      ctx.fill();
      ctx.stroke();
    });

    // Core refraction diamond
    ctx.fillStyle = rgba([240, 246, 255], 0.68 + e.pulse * 0.25);
    ctx.shadowColor = rgba(theme.primaryRgb, 0.8);
    ctx.shadowBlur = s * 0.12;
    ctx.beginPath();
    ctx.arc(0, 0, Math.max(2.5, s * (0.045 + e.pulse * 0.02)), 0, Math.PI * 2);
    ctx.fill();
    ctx.shadowBlur = 0;

    ctx.restore();
  }

  /* 5. STEALTH POD (LEVITATING VISOR DRONE) */
  function drawStealthPod(ctx, cx, cy, s, t, theme, state, e) {
    const hover = Math.sin(t * 1.6) * s * 0.04;
    ctx.save();
    ctx.translate(cx, cy + hover);

    // Thruster underglow
    const thr = ctx.createRadialGradient(0, s * 0.36, 4, 0, s * 0.42, s * 0.42);
    thr.addColorStop(0, rgba(theme.secondaryRgb, 0.28 + e.pulse * 0.2));
    thr.addColorStop(1, 'rgba(0,0,0,0)');
    ctx.fillStyle = thr;
    ctx.beginPath();
    ctx.ellipse(0, s * 0.42, s * 0.42, s * 0.14, 0, 0, Math.PI * 2);
    ctx.fill();

    // Side stabilizer fins
    ctx.fillStyle = '#0f131a';
    ctx.strokeStyle = rgba(theme.secondaryRgb, 0.38);
    ctx.lineWidth = Math.max(0.9, s * 0.012);
    for (const side of [-1, 1]) {
      ctx.beginPath();
      ctx.moveTo(side * s * 0.52, -s * 0.08);
      ctx.lineTo(side * s * 0.72, -s * 0.02);
      ctx.lineTo(side * s * 0.66, s * 0.14);
      ctx.lineTo(side * s * 0.48, s * 0.10);
      ctx.closePath();
      ctx.fill();
      ctx.stroke();
    }

    // Main matte-black stealth hull
    const hg = ctx.createLinearGradient(0, -s * 0.36, 0, s * 0.3);
    hg.addColorStop(0, '#222834');
    hg.addColorStop(0.55, '#0b0e14');
    hg.addColorStop(1, '#141922');
    ctx.fillStyle = hg;
    ctx.strokeStyle = rgba(theme.primaryRgb, 0.42);
    ctx.lineWidth = Math.max(1.1, s * 0.016);
    ctx.beginPath();
    ctx.moveTo(-s * 0.36, -s * 0.28);
    ctx.lineTo(s * 0.36, -s * 0.28);
    ctx.lineTo(s * 0.56, -s * 0.06);
    ctx.lineTo(s * 0.48, s * 0.20);
    ctx.lineTo(s * 0.20, s * 0.30);
    ctx.lineTo(-s * 0.20, s * 0.30);
    ctx.lineTo(-s * 0.48, s * 0.20);
    ctx.lineTo(-s * 0.56, -s * 0.06);
    ctx.closePath();
    ctx.fill();
    ctx.stroke();

    // Recessed dark glass visor slit
    ctx.fillStyle = '#040507';
    ctx.beginPath();
    ctx.roundRect(-s * 0.38, -s * 0.07, s * 0.76, s * 0.13, s * 0.065);
    ctx.fill();

    // Reactive LED optic strip inside visor
    const opticColor = state === 'listening' ? [126, 240, 214] : theme.primaryRgb;
    const segments = 9;
    for (let i = 0; i < segments; i++) {
      const dist = Math.abs(i - 4) / 4;
      const scan = state === 'thinking'
        ? (Math.sin(t * 7 - i * 0.7) * 0.5 + 0.5)
        : (1 - dist * 0.65) * (0.45 + e.pulse * 0.65);
      const sx = -s * 0.28 + i * (s * 0.07);
      const sh = s * (0.022 + scan * 0.036);
      ctx.fillStyle = rgba(opticColor, 0.25 + scan * 0.75);
      ctx.fillRect(sx - s * 0.018, -sh / 2, s * 0.036, sh);
    }

    ctx.restore();
  }

  /* 6. QUANTUM SINGULARITY (EVENT HORIZON VORTEX) */
  function drawSingularity(ctx, cx, cy, s, t, theme, state, e) {
    ctx.save();
    ctx.translate(cx, cy);

    const diskW = s * 0.78;
    const diskH = s * 0.18;
    const bhR = s * (0.28 + e.pulse * 0.02);

    // Gravitational lensing halo behind void
    const lens = ctx.createRadialGradient(0, 0, bhR * 0.85, 0, 0, s * 0.66);
    lens.addColorStop(0, rgba(theme.primaryRgb, 0.55 + e.pulse * 0.25));
    lens.addColorStop(0.28, rgba(theme.secondaryRgb, 0.18));
    lens.addColorStop(1, 'rgba(0,0,0,0)');
    ctx.fillStyle = lens;
    ctx.beginPath();
    ctx.arc(0, 0, s * 0.66, 0, Math.PI * 2);
    ctx.fill();

    // Rear accretion disk arc
    ctx.save();
    ctx.rotate(-0.18);
    ctx.strokeStyle = rgba(theme.primaryRgb, 0.42);
    ctx.lineWidth = Math.max(2.5, s * 0.055);
    ctx.beginPath();
    ctx.ellipse(0, 0, diskW, diskH, 0, Math.PI, Math.PI * 2);
    ctx.stroke();
    ctx.restore();

    // Curved top/bottom lensed arcs
    ctx.strokeStyle = rgba([245, 232, 206], 0.42 + e.pulse * 0.2);
    ctx.lineWidth = Math.max(1.2, s * 0.018);
    ctx.beginPath();
    ctx.arc(0, 0, bhR + s * 0.04, -Math.PI * 0.85, -Math.PI * 0.15);
    ctx.stroke();

    // Pure pitch-black event horizon void
    ctx.fillStyle = '#010102';
    ctx.beginPath();
    ctx.arc(0, 0, bhR, 0, Math.PI * 2);
    ctx.fill();
    ctx.strokeStyle = rgba(theme.primaryRgb, 0.72 + e.pulse * 0.2);
    ctx.lineWidth = Math.max(1, s * 0.015);
    ctx.stroke();

    // Front razor accretion disk
    ctx.save();
    ctx.rotate(-0.18);
    ctx.strokeStyle = rgba(theme.primaryRgb, 0.92);
    ctx.shadowColor = rgba(theme.primaryRgb, 0.9);
    ctx.shadowBlur = s * 0.16;
    ctx.lineWidth = Math.max(2, s * 0.04);
    ctx.beginPath();
    ctx.ellipse(0, 0, diskW, diskH, 0, 0, Math.PI);
    ctx.stroke();
    ctx.shadowBlur = 0;

    // Swirling light particles on accretion ring
    for (let i = 0; i < 16; i++) {
      const a = t * (0.65 + (i % 3) * 0.2) * e.speed + i * 0.42;
      const px = Math.cos(a) * diskW * (0.62 + (i % 4) * 0.1);
      const py = Math.sin(a) * diskH * (0.72 + (i % 3) * 0.14);
      if (Math.sin(a) < -0.1) continue;
      ctx.fillStyle = rgba([255, 244, 224], 0.7);
      ctx.beginPath();
      ctx.arc(px, py, Math.max(1, s * 0.016), 0, Math.PI * 2);
      ctx.fill();
    }
    ctx.restore();

    ctx.restore();
  }

  /* 7. CHRONOS HELIX (INTERLOCKING GYROSCOPIC RINGS + CORE) */
  function drawChronosHelix(ctx, cx, cy, s, t, theme, state, e) {
    ctx.save();
    ctx.translate(cx, cy);

    // Core glow
    const g = ctx.createRadialGradient(0, 0, 2, 0, 0, s * 0.56);
    g.addColorStop(0, rgba(theme.primaryRgb, 0.34 + e.pulse * 0.28));
    g.addColorStop(1, 'rgba(0,0,0,0)');
    ctx.fillStyle = g;
    ctx.beginPath();
    ctx.arc(0, 0, s * 0.56, 0, Math.PI * 2);
    ctx.fill();

    // 3 interlocking metallic gyro rings
    const rings = [
      { r: 0.64, rx: 0.26, spd: 0.55, col: theme.primaryRgb },
      { r: 0.52, rx: 0.52, spd: -0.78, col: theme.secondaryRgb },
      { r: 0.40, rx: 0.20, spd: 1.05, col: [215, 226, 238] }
    ];
    rings.forEach((rg, idx) => {
      ctx.save();
      ctx.rotate(t * rg.spd * e.speed + idx * 1.1);
      ctx.strokeStyle = rgba(rg.col, 0.58);
      ctx.lineWidth = Math.max(1.1, s * 0.02);
      ctx.beginPath();
      ctx.ellipse(0, 0, s * rg.r, s * rg.rx, 0, 0, Math.PI * 2);
      ctx.stroke();

      // Precision calibration ticks
      for (let k = 0; k < 8; k++) {
        const a = (k / 8) * Math.PI * 2;
        ctx.fillStyle = rgba(rg.col, 0.85);
        ctx.beginPath();
        ctx.arc(Math.cos(a) * s * rg.r, Math.sin(a) * s * rg.rx, Math.max(1, s * 0.015), 0, Math.PI * 2);
        ctx.fill();
      }
      ctx.restore();
    });

    // Subtle rotating double-helix dots inside core
    for (let i = -3; i <= 3; i++) {
      const y = i * s * 0.075;
      const x = Math.sin(t * 2.4 * e.speed + i * 0.8) * s * 0.14;
      ctx.fillStyle = rgba(theme.primaryRgb, 0.72);
      ctx.beginPath();
      ctx.arc(x, y, Math.max(1.2, s * 0.018), 0, Math.PI * 2);
      ctx.fill();
      ctx.fillStyle = rgba(theme.secondaryRgb, 0.62);
      ctx.beginPath();
      ctx.arc(-x, y, Math.max(1.2, s * 0.018), 0, Math.PI * 2);
      ctx.fill();
    }

    // Center crystal nucleus
    ctx.fillStyle = rgba([240, 245, 255], 0.88);
    ctx.shadowColor = rgba(theme.primaryRgb, 0.9);
    ctx.shadowBlur = s * 0.14;
    ctx.beginPath();
    ctx.arc(0, 0, s * (0.08 + e.pulse * 0.025), 0, Math.PI * 2);
    ctx.fill();
    ctx.shadowBlur = 0;

    ctx.restore();
  }

  function renderAvatar(canvas, options) {
    if (!canvas) return;
    const dpr = Math.min(window.devicePixelRatio || 1, 2);
    const rect = canvas.getBoundingClientRect();
    const w = Math.max(40, Math.floor(rect.width));
    const h = Math.max(40, Math.floor(rect.height));
    if (canvas.width !== Math.floor(w * dpr) || canvas.height !== Math.floor(h * dpr)) {
      canvas.width = Math.floor(w * dpr);
      canvas.height = Math.floor(h * dpr);
    }

    const ctx = canvas.getContext('2d');
    ctx.setTransform(dpr, 0, 0, dpr, 0, 0);
    ctx.clearRect(0, 0, w, h);

    const cx = w * 0.5;
    const cy = h * 0.5;
    const r = Math.min(w, h) * 0.48;
    const s = options.withRing ? r * 0.72 : r * 0.92;
    const t = options.time || 0;
    const theme = options.theme || window.AKConfig.getTheme('dark_hollywood');
    const state = options.state || 'idle';
    const audioLevel = options.audioLevel || 0;
    const e = getStateEnergy(state, t, audioLevel);

    if (options.withRing) {
      drawVisualizerRing(ctx, cx, cy, r, t, theme, state, audioLevel);
    }

    switch (options.avatarId) {
      case 'hologram_entity':     drawHologramEntity(ctx, cx, cy, s, t, theme, state, e); break;
      case 'sentient_orb':        drawSentientOrb(ctx, cx, cy, s, t, theme, state, e); break;
      case 'holographic_prism':   drawPrism(ctx, cx, cy, s, t, theme, state, e); break;
      case 'stealth_pod':         drawStealthPod(ctx, cx, cy, s, t, theme, state, e); break;
      case 'quantum_singularity': drawSingularity(ctx, cx, cy, s, t, theme, state, e); break;
      case 'chronos_helix':       drawChronosHelix(ctx, cx, cy, s, t, theme, state, e); break;
      case 'bat_mech_core':
      default:                    drawBatMechCore(ctx, cx, cy, s, t, theme, state, e); break;
    }
  }

  return { renderAvatar };
})();
