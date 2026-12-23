/**
 * RUAK Local Storage Persistence (Part 2) — Clean empty starts, zero fake seed data.
 */
window.RUAKStore = (function () {
  const KEYS = {
    MEMORIES: 'ruak_p1_memories_v1',
    TASKS: 'ruak_p1_tasks_v1',
    ROUTINES: 'ruak_p2_routines_v1',
    SETTINGS: 'ruak_p1_settings_v1',
    PERMISSIONS: 'ruak_p2_permissions_v1',
    CHAT: 'ruak_p1_chat_v1',
    API_KEY: 'ruak_p1_gemini_key'
  };

  function nowIso() { return new Date().toISOString(); }
  function makeId(p) { return `${p}_${Date.now().toString(36)}_${Math.random().toString(36).slice(2, 7)}`; }

  const DEFAULT_SETTINGS = {
    themeId: 'chrono_obsidian',
    avatarId: 'astrolabe',
    modeId: 'companion',
    bgIntensity: 0.90,
    voiceSpeed: 1.0,
    voicePitch: 0.96,
    voiceTone: 'Grounded',
    voiceLang: 'en-IN',
    pauseSensitivity: 'Balanced',
    autoTalk: false,
    lowPowerMode: false,
    bgServiceEnabled: false,
    lockScreenMode: false,
    floatingOverlayEnabled: false,
    autoStartOnBoot: false,
    keepScreenAwake: false,
    geminiModel: 'gemini-2.5-flash'
  };

  const DEFAULT_PERMISSIONS = {
    microphone: false,
    notifications: false,
    phone: false,
    contacts: false,
    camera: false,
    overlay: false,
    batteryUnrestricted: false,
    accessibility: false,
    notificationAccess: false,
    deviceAdmin: false
  };

  function migrateTheme(id) {
    const map = {
      chrono_gold: 'chrono_obsidian',
      obsidian_noir: 'chrono_obsidian',
      dark_hollywood: 'chrono_obsidian',
      eclipse_gold: 'solar_bronze',
      amber_dusk: 'solar_bronze',
      titanium: 'titanium_mist'
    };
    return map[id] || id || 'chrono_obsidian';
  }

  function migrateAvatar(id) {
    const map = {
      resonator: 'ferrofluid',
      orb: 'ferrofluid',
      singularity: 'event_horizon',
      prism: 'aether_monolith',
      helix: 'aether_monolith',
      pod: 'stealth_core',
      hologram: 'cipher_entity'
    };
    return map[id] || id || 'astrolabe';
  }

  function readJson(k, fb) {
    try { const r = localStorage.getItem(k); return r ? JSON.parse(r) : fb; } catch { return fb; }
  }
  function writeJson(k, v) {
    try { localStorage.setItem(k, JSON.stringify(v)); } catch {}
  }

  return {
    getSettings: () => {
      const merged = Object.assign({}, DEFAULT_SETTINGS, readJson(KEYS.SETTINGS, {}));
      merged.themeId = migrateTheme(merged.themeId);
      merged.avatarId = migrateAvatar(merged.avatarId);
      merged.voiceSpeed = Math.max(0.75, Math.min(1.50, Number(merged.voiceSpeed) || 1.0));
      merged.voicePitch = Math.max(0.75, Math.min(1.35, Number(merged.voicePitch) || 0.96));
      return merged;
    },
    saveSettings: (patch) => {
      const next = Object.assign({}, DEFAULT_SETTINGS, readJson(KEYS.SETTINGS, {}), patch);
      next.themeId = migrateTheme(next.themeId);
      next.avatarId = migrateAvatar(next.avatarId);
      writeJson(KEYS.SETTINGS, next);
      return next;
    },

    getPermissions: () => Object.assign({}, DEFAULT_PERMISSIONS, readJson(KEYS.PERMISSIONS, {})),
    setPermission: (id, granted) => {
      const next = Object.assign({}, DEFAULT_PERMISSIONS, readJson(KEYS.PERMISSIONS, {}), { [id]: Boolean(granted) });
      writeJson(KEYS.PERMISSIONS, next);
      return next;
    },

    getApiKey: () => { try { return localStorage.getItem(KEYS.API_KEY) || ''; } catch { return ''; } },
    setApiKey: (key) => {
      try {
        if (key && key.trim()) localStorage.setItem(KEYS.API_KEY, key.trim());
        else localStorage.removeItem(KEYS.API_KEY);
      } catch {}
    },

    listMemories: () => readJson(KEYS.MEMORIES, []).sort((a, b) => {
      if (Boolean(a.is_pinned) !== Boolean(b.is_pinned)) return a.is_pinned ? -1 : 1;
      return (b.updated_at || '').localeCompare(a.updated_at || '');
    }),
    addMemory: ({ category, title, content, is_pinned = false }) => {
      const all = readJson(KEYS.MEMORIES, []);
      const rec = { id: makeId('mem'), category, title: title.trim(), content: content.trim(), is_pinned: Boolean(is_pinned), updated_at: nowIso() };
      all.unshift(rec);
      writeJson(KEYS.MEMORIES, all);
      return rec;
    },
    updateMemory: (id, patch) => {
      const all = readJson(KEYS.MEMORIES, []).map(m => m.id === id ? Object.assign({}, m, patch, { updated_at: nowIso() }) : m);
      writeJson(KEYS.MEMORIES, all);
    },
    deleteMemory: (id) => writeJson(KEYS.MEMORIES, readJson(KEYS.MEMORIES, []).filter(m => m.id !== id)),
    togglePinMemory: (id) => writeJson(KEYS.MEMORIES, readJson(KEYS.MEMORIES, []).map(m => m.id === id ? Object.assign({}, m, { is_pinned: !m.is_pinned, updated_at: nowIso() }) : m)),

    listTasks: () => readJson(KEYS.TASKS, []),
    addTask: (text) => {
      const all = readJson(KEYS.TASKS, []);
      const t = { id: makeId('tsk'), text: text.trim(), done: false, created_at: nowIso() };
      all.unshift(t);
      writeJson(KEYS.TASKS, all);
      return t;
    },
    updateTask: (id, text) => writeJson(KEYS.TASKS, readJson(KEYS.TASKS, []).map(t => t.id === id ? Object.assign({}, t, { text: text.trim() }) : t)),
    toggleTask: (id) => writeJson(KEYS.TASKS, readJson(KEYS.TASKS, []).map(t => t.id === id ? Object.assign({}, t, { done: !t.done }) : t)),
    deleteTask: (id) => writeJson(KEYS.TASKS, readJson(KEYS.TASKS, []).filter(t => t.id !== id)),

    listRoutines: () => readJson(KEYS.ROUTINES, []),
    addRoutine: ({ title, timeLabel, actionHint }) => {
      const all = readJson(KEYS.ROUTINES, []);
      const rec = {
        id: makeId('rtn'),
        title: title.trim(),
        timeLabel: (timeLabel || 'Anytime').trim() || 'Anytime',
        actionHint: (actionHint || 'Reminder').trim() || 'Reminder',
        isEnabled: true,
        created_at: nowIso()
      };
      all.unshift(rec);
      writeJson(KEYS.ROUTINES, all);
      return rec;
    },
    toggleRoutine: (id) => writeJson(KEYS.ROUTINES, readJson(KEYS.ROUTINES, []).map(r => r.id === id ? Object.assign({}, r, { isEnabled: !r.isEnabled }) : r)),
    deleteRoutine: (id) => writeJson(KEYS.ROUTINES, readJson(KEYS.ROUTINES, []).filter(r => r.id !== id)),

    listChat: () => readJson(KEYS.CHAT, []),
    saveChat: (msgs) => writeJson(KEYS.CHAT, msgs.slice(-60)),
    clearChat: () => writeJson(KEYS.CHAT, [])
  };
})();
