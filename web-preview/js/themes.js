/**
 * RUAK Chrono-Architect Registry (Part 3 Final) — Exact 1:1 parity with Android AkModels.kt & ArchitectProfile.kt
 */
window.RUAKConfig = (function () {
  const THEMES = [
    {
      id: 'chrono_obsidian',
      name: 'Chrono Obsidian',
      desc: 'Crushed obsidian black with brushed tungsten gold and subtle overhead studio depth.',
      bgStyle: 'chrono', bgVoid: '#05070a', ambient: '#0b0f17', surface: '#11161f',
      primary: '#e2b46e', primaryRgb: [226, 180, 110], secondary: '#63d2ff', secondaryRgb: [99, 210, 255]
    },
    {
      id: 'cipher_grid',
      name: 'Cipher Grid',
      desc: 'Deep dark sci-fi perspective hologram floor with subtle cascading encrypted data traces and cold teal accents.',
      bgStyle: 'cipher', bgVoid: '#030707', ambient: '#071314', surface: '#0d1b1c',
      primary: '#39e8cc', primaryRgb: [57, 232, 204], secondary: '#63d2ff', secondaryRgb: [99, 210, 255]
    },
    {
      id: 'event_horizon',
      name: 'Event Horizon',
      desc: 'Pure deep space void with cold silver-white light arcs and deep ultraviolet accents.',
      bgStyle: 'void', bgVoid: '#010104', ambient: '#080814', surface: '#101120',
      primary: '#d6e0f0', primaryRgb: [214, 224, 240], secondary: '#7d74ff', secondaryRgb: [125, 116, 255]
    },
    {
      id: 'solar_bronze',
      name: 'Solar Bronze',
      desc: 'Warm matte charcoal with weathered antique bronze highlights and ambient ember glow.',
      bgStyle: 'ambient', bgVoid: '#060402', ambient: '#120c07', surface: '#19120b',
      primary: '#dc9c5b', primaryRgb: [220, 156, 91], secondary: '#f0c68a', secondaryRgb: [240, 198, 138]
    },
    {
      id: 'crimson_stealth',
      name: 'Crimson Stealth',
      desc: 'Forged carbon obsidian with sharp tactical crimson-amber highlights.',
      bgStyle: 'noir', bgVoid: '#050304', ambient: '#12090c', surface: '#191014',
      primary: '#d9646a', primaryRgb: [217, 100, 106], secondary: '#e2b46e', secondaryRgb: [226, 180, 110]
    },
    {
      id: 'twilight_slate',
      name: 'Twilight Slate',
      desc: 'Midnight indigo depth with soft muted violet ambient refraction.',
      bgStyle: 'ambient', bgVoid: '#040308', ambient: '#0d0b18', surface: '#141122',
      primary: '#a79bff', primaryRgb: [167, 155, 255], secondary: '#63d2ff', secondaryRgb: [99, 210, 255]
    },
    {
      id: 'titanium_mist',
      name: 'Titanium Mist',
      desc: 'Brushed dark steel atmosphere with crisp platinum-silver edges.',
      bgStyle: 'sweep', bgVoid: '#05070a', ambient: '#0e131b', surface: '#141a24',
      primary: '#cbd8e8', primaryRgb: [203, 216, 232], secondary: '#8fb2d1', secondaryRgb: [143, 178, 209]
    },
    {
      id: 'void_cyan',
      name: 'Void Cyan',
      desc: 'Pure pitch obsidian with electric ice-cyan and sapphire geometry.',
      bgStyle: 'void', bgVoid: '#000000', ambient: '#070c14', surface: '#0c1420',
      primary: '#5fe1ff', primaryRgb: [95, 225, 255], secondary: '#5c8cff', secondaryRgb: [92, 140, 255]
    }
  ];

  const AVATARS = [
    { id: 'astrolabe', name: 'Kinetic Astrolabe', summary: 'Counter-rotating titanium and tungsten-gold gyro rings around a breathing nucleus.' },
    { id: 'ferrofluid', name: 'Obsidian Ferrofluid', summary: 'Liquid-metal magnetic sphere with organic ripples and molten-gold inner veins.' },
    { id: 'event_horizon', name: 'Event Horizon', summary: 'Pitch-black gravitational singularity bending silver and deep indigo light arcs.' },
    { id: 'aether_monolith', name: 'Aether Monolith', summary: 'Faceted smoked-obsidian crystal sculpture with subtle ice-silver optical caustics.' },
    { id: 'stealth_core', name: 'Stealth Core', summary: 'Forged-carbon aerodynamic artifact with brushed tungsten plates and amber optics.' },
    { id: 'cipher_entity', name: 'Cipher Entity', summary: 'Volumetric holographic scan-planes, depth rings, and cold emerald-cyan telemetry.' },
    { id: 'bat', name: 'Bat', summary: 'Razor-sharp matte-titanium winged mechanical entity with glowing optical accents.' }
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

  const MEMORY_CATEGORIES = ['Identity', 'Preferences', 'Projects', 'Moments', 'Notes'];

  function normalizeCategory(raw) {
    const s = String(raw || '').trim();
    if (s === 'Core Identity' || s === 'Identity') return 'Identity';
    if (s === 'Routine & Preferences' || s === 'Preferences') return 'Preferences';
    if (s === 'Active Projects' || s === 'Projects') return 'Projects';
    if (s === 'Key Moments' || s === 'Moments') return 'Moments';
    return 'Notes';
  }

  const ARCHITECT = {
    name: 'AFTAB KHAN',
    subtitle: 'SYSTEMS ARCHITECT • FULL-STACK & CYBERSECURITY',
    motto: 'MY LIFE — MY RULE',
    pills: ['BSc CS', 'INTJ • 136 IQ', 'BREAK. LEARN. REBUILD.'],
    summary: 'Turning raw futuristic and philosophical concepts into tangible digital systems—from full-stack platforms and native Android apps to analytical engines and digital archives.',
    chapters: [
      {
        num: 1,
        era: 'CHAPTER 1 • AGES 4–7',
        title: 'Maktab, Worship & Childhood Solitude',
        preview: 'Early discipline, quiet madrasa years, and foundational isolation.',
        body: 'Born into a deeply religious home where his father was a respected Maulana, maktab founder, and school principal. Placed under a strict religious routine at age 4 and sent to a strict madrasa hostel by ages 6–7, where evening hours were spent sitting alone near a quiet graveyard holding his parents\' photograph—forging an early internal silence.'
      },
      {
        num: 2,
        era: 'CHAPTER 2 • AGES 10–12',
        title: '27 Paras, Fauqania & Sudden Loss',
        preview: 'Urdu Fauqania, memorization, and the passing of his father.',
        body: 'Completed Urdu Fauqania and memorized 27 Paras of the Quran before turning 12—grounding his later questioning in deep familiarity rather than ignorance. Shortly after, the passing of his father shattered the household, leaving behind sudden grief alongside unguided freedom.'
      },
      {
        num: 3,
        era: 'CHAPTER 3 • PUNJAB',
        title: 'Darkness, Survival & Self-Made Resurgence',
        preview: 'Overcoming near-fatal adversity, self-taught systems, and BSc CS.',
        body: 'Fell into a severe 3-year struggle with addiction and alcohol that brought him to the brink of death. Never begged for help—self-taught mobile hardware repair, phone flashing, and financial operations, funded himself, and completed his BSc in Computer Science despite relentless societal judgment.'
      },
      {
        num: 4,
        era: 'CHAPTER 4 • INTJ MIND',
        title: 'Code, Humans & Nature\'s Real Equation',
        preview: 'Cybersecurity, pattern recognition, and seeing beyond masks.',
        body: 'Entering cybersecurity, penetration testing, and malware analysis unlocked his INTJ (136 IQ) analytical lens. Dissecting broken systems exposed the hidden patterns behind human behavior, evolution, and unspoken transactional expectations—making false masks impossible to wear.'
      },
      {
        num: 5,
        era: 'CHAPTER 5 • MY MOTHER',
        title: 'Where Every Cold Theory Failed',
        preview: 'Unconditional endurance that pulled him back from the brink.',
        body: 'Every cynical equation broke before one person—his mother. Through three years of near-fatal darkness, she endured every wound without condition or bargain and pulled him back from death—a silent debt no logic or philosophy can ever repay.'
      },
      {
        num: 6,
        era: 'CHAPTER 6 • SOCRATES & MACHIAVELLI',
        title: 'Silence of the Room vs. The World\'s Noise',
        preview: 'Choosing reason, focus, and independent inquiry over conformity.',
        body: 'Lives an introverted, focused life absorbed in building and independent inquiry, choosing reason and evidence over blind conformity. As history proved with Socrates and Machiavelli, society rarely grants peace to anyone who reads patterns and dares to question.'
      },
      {
        num: 7,
        era: 'CHAPTER 7 • THE AFTAB ARCHIVE',
        title: 'Break. Learn. Rebuild.',
        preview: 'Channeling solitude and systems thinking into a living legacy.',
        body: 'Refused to waste solitude, 27-para memory, survival, system-level thinking, and cosmic curiosity fighting noise—channeling all of it into a living legacy built so honest thinkers can keep questioning long after he is gone.'
      }
    ],
    nazmOriginal:
      'Kamre ki khamoshi mein bhi logon ko meri aahat chubhti rahi,\n' +
      'Main bheed se alag kya chala, har zuban par meri kahani badalti rahi.\n' +
      'Sattais paaron ki tilawat se lekar brahmand ke sawalon tak,\n' +
      'Har rishta zaroorat ka sauda laga — bas ek Maa thi, jo maut ke munh se mujhe kheench laayi.\n' +
      'Machiavelli ho ya Socrates, is duniya ka dastoor purana hai —\n' +
      'Jo pattern padh le aur sawal utha de, use zamana kabhi chain se jeene nahi deta.',
    nazmEnglish:
      'Even in the silence of my room, my footsteps unsettled people,\n' +
      'The moment I stepped away from the crowd, every tongue rewrote my story.\n' +
      'From reciting twenty-seven chapters to questioning the cosmos itself,\n' +
      'Every bond felt like a trade of need — only a Mother pulled me back from death\'s edge.\n' +
      'Whether Machiavelli or Socrates, this world runs on an ancient rule —\n' +
      'Whoever reads the patterns and dares to ask, the world never lets live in peace.',
    builds: [
      {
        name: 'The Aftab Archive',
        handle: 'the-aftab-archive.vercel.app',
        url: 'https://the-aftab-archive.vercel.app',
        quote: 'From Singularity to Consciousness — A Mind, A Universe.',
        desc: 'Digital legacy platform preserving philosophy and human consciousness.'
      },
      {
        name: 'Personal Portfolio',
        handle: 'aftab-portfolio-eta.vercel.app',
        url: 'https://aftab-portfolio-eta.vercel.app',
        quote: null,
        desc: '2050 cyber-architect interactive portfolio and identity vault.'
      },
      {
        name: 'Orbit-AI',
        handle: 'orbit-ai',
        url: null,
        quote: null,
        desc: 'Active AI analytics & tactical console ecosystem.'
      },
      {
        name: 'Aftab Art Blog',
        handle: 'aftab.art.blog',
        url: 'https://aftab.art.blog',
        quote: null,
        desc: 'Personal dark-philosophy and independent writing publication.'
      },
      {
        name: 'RUAK',
        handle: 'ruak-companion',
        url: null,
        quote: null,
        desc: 'Flagship personal AI companion & device automation system.'
      }
    ]
  };

  return {
    THEMES, AVATARS, MODES, PAUSE_SENSITIVITIES, ROUTES, PERMISSION_GROUPS,
    MEMORY_CATEGORIES, normalizeCategory, ARCHITECT,
    getTheme: (id) => THEMES.find(t => t.id === id) || THEMES[0],
    getMode: (id) => MODES.find(m => m.id === id) || MODES[0],
    getAvatar: (id) => AVATARS.find(a => a.id === id) || AVATARS[0]
  };
})();
