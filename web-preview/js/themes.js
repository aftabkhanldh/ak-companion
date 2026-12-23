/**
 * RUAK Chrono-Architect Registry — Themes, Avatars, Modes, Routes & Verified Architect Profile
 */
window.RUAKConfig = (function () {
  const THEMES = [
    {
      id: 'chrono_gold',
      name: 'Chrono Gold',
      desc: 'Obsidian canvas, tungsten gold and titanium',
      bgStyle: 'chrono',
      primary: '#e2b46e',
      primaryRgb: [226, 180, 110],
      secondary: '#63d2ff',
      secondaryRgb: [99, 210, 255],
      ambient: '#0b0f17',
      swatch: 'linear-gradient(135deg, #05070a 0%, #1c2432 55%, #e2b46e 100%)'
    },
    {
      id: 'obsidian_noir',
      name: 'Obsidian Noir',
      desc: 'Matte obsidian depth with silver-bronze light',
      bgStyle: 'noir',
      primary: '#cbb082',
      primaryRgb: [203, 176, 130],
      secondary: '#8fb2d1',
      secondaryRgb: [143, 178, 209],
      ambient: '#0d1118',
      swatch: 'linear-gradient(135deg, #05070a 0%, #2b3544 55%, #cbb082 100%)'
    },
    {
      id: 'cipher_grid',
      name: 'Cipher Grid',
      desc: 'Holographic horizon grid and depth streams',
      bgStyle: 'cipher',
      primary: '#39e8cc',
      primaryRgb: [57, 232, 204],
      secondary: '#63d2ff',
      secondaryRgb: [99, 210, 255],
      ambient: '#071314',
      swatch: 'linear-gradient(135deg, #030707 0%, #0f3a3a 55%, #39e8cc 100%)'
    },
    {
      id: 'void_cyan',
      name: 'Void Cyan',
      desc: 'Pure OLED black, ice cyan and deep violet',
      bgStyle: 'void',
      primary: '#5fe1ff',
      primaryRgb: [95, 225, 255],
      secondary: '#8b7cff',
      secondaryRgb: [139, 124, 255],
      ambient: '#070c14',
      swatch: 'linear-gradient(135deg, #000000 0%, #18324a 55%, #5fe1ff 100%)'
    },
    {
      id: 'twilight_slate',
      name: 'Twilight Slate',
      desc: 'Midnight indigo haze and muted violet',
      bgStyle: 'ambient',
      primary: '#a79bff',
      primaryRgb: [167, 155, 255],
      secondary: '#63d2ff',
      secondaryRgb: [99, 210, 255],
      ambient: '#0d0b18',
      swatch: 'linear-gradient(135deg, #05070a 0%, #2a2448 55%, #a79bff 100%)'
    },
    {
      id: 'crimson_stealth',
      name: 'Crimson Stealth',
      desc: 'Obsidian slate with muted crimson horizon',
      bgStyle: 'noir',
      primary: '#d9646a',
      primaryRgb: [217, 100, 106],
      secondary: '#e2b46e',
      secondaryRgb: [226, 180, 110],
      ambient: '#12090c',
      swatch: 'linear-gradient(135deg, #05070a 0%, #4b1e26 55%, #d9646a 100%)'
    },
    {
      id: 'titanium',
      name: 'Titanium',
      desc: 'Dark graphite sweep and cold silver light',
      bgStyle: 'sweep',
      primary: '#c8d6e8',
      primaryRgb: [200, 214, 232],
      secondary: '#63d2ff',
      secondaryRgb: [99, 210, 255],
      ambient: '#0e1219',
      swatch: 'linear-gradient(135deg, #05070a 0%, #374355 55%, #c8d6e8 100%)'
    },
    {
      id: 'amber_dusk',
      name: 'Amber Dusk',
      desc: 'Deep charcoal glow with calm warm amber',
      bgStyle: 'ambient',
      primary: '#ffb547',
      primaryRgb: [255, 181, 71],
      secondary: '#e2b46e',
      secondaryRgb: [226, 180, 110],
      ambient: '#120d08',
      swatch: 'linear-gradient(135deg, #05070a 0%, #543714 55%, #ffb547 100%)'
    }
  ];

  const AVATARS = [
    { id: 'astrolabe', name: 'Kinetic Astrolabe' },
    { id: 'resonator', name: 'Resonator' },
    { id: 'bat', name: 'Bat' },
    { id: 'hologram', name: 'Hologram' },
    { id: 'orb', name: 'Orb' },
    { id: 'prism', name: 'Prism' },
    { id: 'pod', name: 'Pod' },
    { id: 'singularity', name: 'Singularity' },
    { id: 'helix', name: 'Helix' }
  ];

  const MODES = [
    { id: 'companion', label: 'COMPANION', tint: 'rgba(0,0,0,0)' },
    { id: 'calm', label: 'CALM', tint: 'rgba(245,166,35,0.03)' },
    { id: 'night', label: 'NIGHT', tint: 'rgba(0,0,0,0.28)' },
    { id: 'command', label: 'COMMAND', tint: 'rgba(99,210,255,0.025)' }
  ];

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
    THEMES, AVATARS, MODES, ROUTES, MEMORY_CATEGORIES, ARCHITECT,
    getTheme: (id) => THEMES.find(t => t.id === id) || THEMES[0],
    getMode: (id) => MODES.find(m => m.id === id) || MODES[0],
    getAvatar: (id) => AVATARS.find(a => a.id === id) || AVATARS[0]
  };
})();
