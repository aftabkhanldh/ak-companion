/**
 * AK Environment Themes, Modes & Avatar Metadata Registry
 */
window.AKConfig = (function () {
  const THEMES = [
    {
      id: 'dark_hollywood',
      name: 'Dark Hollywood',
      tag: 'DEFAULT',
      desc: 'Obsidian mist, moonlight rays, bronze rim',
      bgStyle: 'hollywood',
      primary: '#c49e63',
      primaryRgb: [196, 158, 99],
      secondary: '#8fb2d1',
      secondaryRgb: [143, 178, 209],
      baseTop: '#080b10',
      baseBottom: '#030406',
      swatch: 'linear-gradient(135deg, #090d14 0%, #243242 52%, #c49e63 100%)'
    },
    {
      id: 'matrix_hologram',
      name: 'Matrix Hologram',
      tag: 'SCI-FI',
      desc: 'Encrypted streams, 3D holo floor, scanlines',
      bgStyle: 'matrix',
      primary: '#38e1c8',
      primaryRgb: [56, 225, 200],
      secondary: '#1ca68e',
      secondaryRgb: [28, 166, 142],
      baseTop: '#040e0d',
      baseBottom: '#020505',
      swatch: 'linear-gradient(135deg, #030a09 0%, #0d3a33 55%, #38e1c8 100%)'
    },
    {
      id: 'obsidian_gold',
      name: 'Obsidian Gold',
      tag: 'SPECTRUM',
      desc: 'Matte onyx & antique brass dust',
      bgStyle: 'mist',
      primary: '#d4af6e',
      primaryRgb: [212, 175, 110],
      secondary: '#8f7446',
      secondaryRgb: [143, 116, 70],
      baseTop: '#0b0906',
      baseBottom: '#040302',
      swatch: 'linear-gradient(135deg, #0a0805 0%, #4b3a1f 58%, #d4af6e 100%)'
    },
    {
      id: 'cyber_cyan',
      name: 'Cyber Cyan',
      tag: 'SPECTRUM',
      desc: 'Stealth navy & cold coordinate rays',
      bgStyle: 'radar',
      primary: '#67d3f2',
      primaryRgb: [103, 211, 242],
      secondary: '#3b7ea1',
      secondaryRgb: [59, 126, 161],
      baseTop: '#060c14',
      baseBottom: '#020508',
      swatch: 'linear-gradient(135deg, #050b14 0%, #1d4b64 56%, #67d3f2 100%)'
    },
    {
      id: 'twilight_violet',
      name: 'Twilight Violet',
      tag: 'SPECTRUM',
      desc: 'Nocturnal plum haze & moonlight calm',
      bgStyle: 'mist',
      primary: '#a792d9',
      primaryRgb: [167, 146, 217],
      secondary: '#6c619c',
      secondaryRgb: [108, 97, 156],
      baseTop: '#0a0712',
      baseBottom: '#040307',
      swatch: 'linear-gradient(135deg, #090611 0%, #3d315c 58%, #a792d9 100%)'
    },
    {
      id: 'crimson_noir',
      name: 'Crimson Noir',
      tag: 'SPECTRUM',
      desc: 'Dark slate & low ember flare',
      bgStyle: 'hollywood',
      primary: '#c95858',
      primaryRgb: [201, 88, 88],
      secondary: '#8c6a6a',
      secondaryRgb: [140, 106, 106],
      baseTop: '#100708',
      baseBottom: '#050304',
      swatch: 'linear-gradient(135deg, #0d0506 0%, #4e1f22 56%, #c95858 100%)'
    },
    {
      id: 'astral_steel',
      name: 'Astral Steel',
      tag: 'SPECTRUM',
      desc: 'Brushed titanium & starlight sweep',
      bgStyle: 'starfield',
      primary: '#b8c8dc',
      primaryRgb: [184, 200, 220],
      secondary: '#6d7f96',
      secondaryRgb: [109, 127, 150],
      baseTop: '#0b0e14',
      baseBottom: '#040508',
      swatch: 'linear-gradient(135deg, #0a0d12 0%, #3c4857 58%, #b8c8dc 100%)'
    },
    {
      id: 'solar_amber',
      name: 'Solar Amber',
      tag: 'SPECTRUM',
      desc: 'Warm charcoal & calm amber glow',
      bgStyle: 'mist',
      primary: '#d99b52',
      primaryRgb: [217, 155, 82],
      secondary: '#9c6f3e',
      secondaryRgb: [156, 111, 62],
      baseTop: '#100a05',
      baseBottom: '#050402',
      swatch: 'linear-gradient(135deg, #0d0804 0%, #5c3b1a 58%, #d99b52 100%)'
    }
  ];

  const AVATARS = [
    { id: 'bat_mech_core', name: 'BAT Mech Core', tag: 'DEFAULT' },
    { id: 'hologram_entity', name: 'Hologram Entity', tag: 'SCI-FI' },
    { id: 'sentient_orb', name: 'Sentient Orb', tag: 'OPTIC' },
    { id: 'holographic_prism', name: 'Holographic Prism', tag: 'CRYSTAL' },
    { id: 'stealth_pod', name: 'Stealth Pod', tag: 'RECON' },
    { id: 'quantum_singularity', name: 'Quantum Singularity', tag: 'VOID' },
    { id: 'chronos_helix', name: 'Chronos Helix', tag: 'GYRO' }
  ];

  const MODES = [
    { id: 'yaar', label: 'Yaar', tint: 'rgba(143, 178, 209, 0.00)', greeting: 'Bol. Kya scene hai aaj?' },
    { id: 'sukoon', label: 'Sukoon', tint: 'rgba(167, 118, 72, 0.08)', greeting: 'Shanti se baith. Bolna hai to bol, warna silent reh.' },
    { id: 'night_owl', label: 'Night Owl', tint: 'rgba(3, 4, 8, 0.34)', greeting: 'Raat gehri hai. Dimag mein jo chal raha hai, seedha rakh.' },
    { id: 'command', label: 'Command', tint: 'rgba(56, 225, 200, 0.04)', greeting: 'Execution channel active. Task batao.' }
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
    codename: 'AK',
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

  function getTheme(id) {
    return THEMES.find(t => t.id === id) || THEMES[0];
  }

  function getMode(id) {
    return MODES.find(m => m.id === id) || MODES[0];
  }

  function getAvatar(id) {
    return AVATARS.find(a => a.id === id) || AVATARS[0];
  }

  return { THEMES, AVATARS, MODES, MEMORY_CATEGORIES, ARCHITECT, getTheme, getMode, getAvatar };
})();
