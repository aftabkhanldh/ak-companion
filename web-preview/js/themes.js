/**
 * RUAK Chrono-Architect Registry (Part 2) — Exact 1:1 parity with Android AkModels.kt
 */
window.RUAKConfig = (function () {
  const THEMES = [
    {
      id: 'chrono_obsidian',
      name: 'Chrono Obsidian',
      desc: 'Crushed obsidian black with brushed tungsten gold and subtle overhead studio depth.',
      bgStyle: 'chrono',
      bgVoid: '#05070a',
      ambient: '#0b0f17',
      surface: '#11161f',
      primary: '#e2b46e',
      primaryRgb: [226, 180, 110],
      secondary: '#63d2ff',
      secondaryRgb: [99, 210, 255]
    },
    {
      id: 'cipher_grid',
      name: 'Cipher Grid',
      desc: 'Deep dark sci-fi perspective hologram floor with subtle cascading encrypted data traces and cold teal accents.',
      bgStyle: 'cipher',
      bgVoid: '#030707',
      ambient: '#071314',
      surface: '#0d1b1c',
      primary: '#39e8cc',
      primaryRgb: [57, 232, 204],
      secondary: '#63d2ff',
      secondaryRgb: [99, 210, 255]
    },
    {
      id: 'event_horizon',
      name: 'Event Horizon',
      desc: 'Pure deep space void with cold silver-white light arcs and deep ultraviolet accents.',
      bgStyle: 'void',
      bgVoid: '#010104',
      ambient: '#080814',
      surface: '#101120',
      primary: '#d6e0f0',
      primaryRgb: [214, 224, 240],
      secondary: '#7d74ff',
      secondaryRgb: [125, 116, 255]
    },
    {
      id: 'solar_bronze',
      name: 'Solar Bronze',
      desc: 'Warm matte charcoal with weathered antique bronze highlights and ambient ember glow.',
      bgStyle: 'ambient',
      bgVoid: '#060402',
      ambient: '#120c07',
      surface: '#19120b',
      primary: '#dc9c5b',
      primaryRgb: [220, 156, 91],
      secondary: '#f0c68a',
      secondaryRgb: [240, 198, 138]
    },
    {
      id: 'crimson_stealth',
      name: 'Crimson Stealth',
      desc: 'Forged carbon obsidian with sharp tactical crimson-amber highlights.',
      bgStyle: 'noir',
      bgVoid: '#050304',
      ambient: '#12090c',
      surface: '#191014',
      primary: '#d9646a',
      primaryRgb: [217, 100, 106],
      secondary: '#e2b46e',
      secondaryRgb: [226, 180, 110]
    },
    {
      id: 'twilight_slate',
      name: 'Twilight Slate',
      desc: 'Midnight indigo depth with soft muted violet ambient refraction.',
      bgStyle: 'ambient',
      bgVoid: '#040308',
      ambient: '#0d0b18',
      surface: '#141122',
      primary: '#a79bff',
      primaryRgb: [167, 155, 255],
      secondary: '#63d2ff',
      secondaryRgb: [99, 210, 255]
    },
    {
      id: 'titanium_mist',
      name: 'Titanium Mist',
      desc: 'Brushed dark steel atmosphere with crisp platinum-silver edges.',
      bgStyle: 'sweep',
      bgVoid: '#05070a',
      ambient: '#0e131b',
      surface: '#141a24',
      primary: '#cbd8e8',
      primaryRgb: [203, 216, 232],
      secondary: '#8fb2d1',
      secondaryRgb: [143, 178, 209]
    },
    {
      id: 'void_cyan',
      name: 'Void Cyan',
      desc: 'Pure pitch obsidian with electric ice-cyan and sapphire geometry.',
      bgStyle: 'void',
      bgVoid: '#000000',
      ambient: '#070c14',
      surface: '#0c1420',
      primary: '#5fe1ff',
      primaryRgb: [95, 225, 255],
      secondary: '#5c8cff',
      secondaryRgb: [92, 140, 255]
    }
  ];

  const AVATARS = [
    {
      id: 'astrolabe',
      name: 'Kinetic Astrolabe',
      summary: 'Counter-rotating titanium and tungsten-gold gyro rings around a breathing nucleus.'
    },
    {
      id: 'ferrofluid',
      name: 'Obsidian Ferrofluid',
      summary: 'Liquid-metal magnetic sphere with organic ripples and molten-gold inner veins.'
    },
    {
      id: 'event_horizon',
      name: 'Event Horizon',
      summary: 'Pitch-black gravitational singularity bending silver and deep indigo light arcs.'
    },
    {
      id: 'aether_monolith',
      name: 'Aether Monolith',
      summary: 'Faceted smoked-obsidian crystal sculpture with subtle ice-silver optical caustics.'
    },
    {
      id: 'stealth_core',
      name: 'Stealth Core',
      summary: 'Forged-carbon aerodynamic artifact with brushed tungsten plates and amber optics.'
    },
    {
      id: 'cipher_entity',
      name: 'Cipher Entity',
      summary: 'Volumetric holographic scan-planes, depth rings, and cold emerald-cyan telemetry.'
    },
    {
      id: 'bat',
      name: 'Bat',
      summary: 'Razor-sharp matte-titanium winged mechanical entity with glowing optical accents.'
    }
  ];

  const MODES = [
    { id: 'companion', label: 'COMPANION', tint: 'rgba(0,0,0,0)' },
    { id: 'calm', label: 'CALM', tint: 'rgba(245,166,35,0.03)' },
    { id: 'night', label: 'NIGHT', tint: 'rgba(0,0,0,0.28)' },
    { id: 'command', label: 'COMMAND', tint: 'rgba(99,210,255,0.025)' }
  ];

  const PAUSE_SENSITIVITIES = ['Fast', 'Balanced', 'Relaxed'];

  const ROUTES = [
    { id: 'home', label: 'Home HUD', category: 'COMPANION', tab: 'home' },
    { id: 'studio', label: 'Morph Lab', category: 'COMPANION', tab: 'studio' },
    { id: 'environments', label: 'Environments & Themes', category: 'COMPANION', tab: 'studio' },
    { id: 'voice_lab', label: 'Voice & Audio Lab', category: 'COMPANION', tab: 'studio' },
    { id: 'tasks', label: 'Task Tools', category: 'UTILITIES', tab: 'tasks' },
    { id: 'notes', label: 'Notes & Checklists', category: 'UTILITIES', tab: 'tasks' },
    { id: 'routines', label: 'Routines & Reminders', category: 'UTILITIES', tab: 'tasks' },
    { id: 'vault', label: 'Memory Vault', category: 'MEMORY & INTELLIGENCE', tab: 'vault' },
    { id: 'history', label: 'Conversation History', category: 'MEMORY & INTELLIGENCE', tab: null },
    { id: 'ai_setup', label: 'AI Engine & API Setup', category: 'MEMORY & INTELLIGENCE', tab: null },
    { id: 'permissions', label: 'Permissions & Device Access', category: 'SYSTEM', tab: null },
    { id: 'overlay', label: 'Background & Overlay', category: 'SYSTEM', tab: null },
    { id: 'preferences', label: 'Preferences', category: 'SYSTEM', tab: null },
    { id: 'dossier', label: 'Developer Dossier', category: 'SYSTEM', tab: null }
  ];

  const PERMISSION_GROUPS = [
    {
      label: 'Voice & Core',
      items: [
        { id: 'microphone', title: 'Microphone', subtitle: 'Voice capture and hands-free talk' },
        { id: 'notifications', title: 'Notifications', subtitle: 'Background active status and alerts' }
      ]
    },
    {
      label: 'Device Tasks',
      items: [
        { id: 'phone', title: 'Phone & Dialer', subtitle: 'Direct call and dialer access' },
        { id: 'contacts', title: 'Contacts', subtitle: 'Search saved contacts when dialing' },
        { id: 'camera', title: 'Camera (Flashlight)', subtitle: 'Hardware torch control' }
      ]
    },
    {
      label: 'Advanced System Access',
      items: [
        { id: 'overlay', title: 'Overlay Over Apps', subtitle: 'Floating summon orb above other apps' },
        { id: 'batteryUnrestricted', title: 'Battery Optimization Bypass', subtitle: 'Keep voice readiness active reliably' },
        { id: 'accessibility', title: 'Accessibility Engine', subtitle: 'Quick home, back, shade, and lock actions' },
        { id: 'notificationAccess', title: 'Notification Access', subtitle: 'Read incoming alert summaries' },
        { id: 'deviceAdmin', title: 'Device Administrator', subtitle: 'Enables instant voice/tap screen locking and system security controls.' }
      ]
    }
  ];

  const MEMORY_CATEGORIES = [
    'Core Identity',
    'Routine & Preferences',
    'Active Projects',
    'Key Moments',
    'Custom Notes'
  ];

  const ARCHITECT = {
    name: 'Aftab Khan',
    identity: 'Full-Stack Web & App Builder • Data Analyst • Systems Architect • Concept-to-Reality Designer',
    motto: 'MY LIFE — MY RULE',
    builds: [
      {
        name: 'The Aftab Archive',
        handle: 'the-aftab-archive.vercel.app',
        url: 'https://the-aftab-archive.vercel.app',
        quote: 'From Singularity to Consciousness — A Mind, A Universe.',
        desc: 'Digital legacy platform preserving human thoughts and philosophy beyond mortality.'
      },
      {
        name: 'Orbit-AI',
        handle: 'orbit-ai',
        url: null,
        quote: null,
        desc: 'Active AI & systems development project.'
      },
      {
        name: 'Aftab Art Blog',
        handle: 'aftab.art.blog',
        url: 'https://aftab.art.blog',
        quote: null,
        desc: 'Personal writing and dark-philosophy publication.'
      }
    ]
  };

  return {
    THEMES, AVATARS, MODES, PAUSE_SENSITIVITIES, ROUTES, PERMISSION_GROUPS, MEMORY_CATEGORIES, ARCHITECT,
    getTheme: (id) => THEMES.find(t => t.id === id) || THEMES[0],
    getMode: (id) => MODES.find(m => m.id === id) || MODES[0],
    getAvatar: (id) => AVATARS.find(a => a.id === id) || AVATARS[0]
  };
})();
