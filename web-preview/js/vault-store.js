/**
 * RUAK Local Storage Persistence (Part 3 Final) — Clean empty starts, zero fake seed data.
 */
window.RUAKStore = (function () {
  const { normalizeCategory } = window.RUAKConfig;
  const KEYS = {
    MEMORIES: 'ruak_p1_memories_v1',
    TASKS: 'ruak_p1_tasks_v1',
    ROUTINES: 'ruak_p2_routines_v1',
    SESSIONS: 'ruak_p3_sessions_v1',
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
    showLiveTranscript: true,
    hapticFeedback: true,
    biometricVaultLock: false,
    smartFallback429: true,
    geminiModel: 'gemini-2.5-flash'
  };

  const DEFAULT_PERMISSIONS = {
    microphone: false, notifications: false, phone: false, contacts: false, camera: false,
    overlay: false, batteryUnrestricted: false, accessibility: false, notificationAccess: false, deviceAdmin: false
  };

  function migrateTheme(id) {
    const map = {
      chrono_gold: 'chrono_obsidian', obsidian_noir: 'chrono_obsidian', dark_hollywood: 'chrono_obsidian',
      eclipse_gold: 'solar_bronze', amber_dusk: 'solar_bronze', titanium: 'titanium_mist'
    };
    return map[id] || id || 'chrono_obsidian';
  }
  function migrateAvatar(id) {
    const map = {
      resonator: 'ferrofluid', orb: 'ferrofluid', singularity: 'event_horizon',
      prism: 'aether_monolith', helix: 'aether_monolith', pod: 'stealth_core', hologram: 'cipher_entity'
    };
    return map[id] || id || 'astrolabe';
  }

  function readJson(k, fb) {
    try { const r = localStorage.getItem(k); return r ? JSON.parse(r) : fb; } catch { return fb; }
  }
  function writeJson(k, v) {
    try { localStorage.setItem(k, JSON.stringify(v)); } catch {}
  }

  function listMemories() {
    return readJson(KEYS.MEMORIES, [])
      .map(m => Object.assign({}, m, { category: normalizeCategory(m.category) }))
      .sort((a, b) => {
        if (Boolean(a.is_pinned) !== Boolean(b.is_pinned)) return a.is_pinned ? -1 : 1;
        return (b.updated_at || '').localeCompare(a.updated_at || '');
      });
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

    listMemories,
    getRelevantContext: (query, limit = 8) => {
      const all = listMemories();
      if (!all.length) return [];
      const pinned = all.filter(m => m.is_pinned).slice(0, limit);
      const tokens = new Set(String(query || '').toLowerCase().split(/[^a-z0-9]+/).filter(x => x.length >= 3));
      if (!tokens.size || pinned.length >= limit) return pinned;
      const pinnedIds = new Set(pinned.map(m => m.id));
      const matched = all
        .filter(m => !pinnedIds.has(m.id))
        .map(m => {
          const hay = `${m.category} ${m.title} ${m.content}`.toLowerCase();
          let hits = 0;
          tokens.forEach(tok => { if (hay.includes(tok)) hits++; });
          return { m, hits };
        })
        .filter(x => x.hits > 0)
        .sort((a, b) => b.hits - a.hits)
        .slice(0, limit - pinned.length)
        .map(x => x.m);
      return pinned.concat(matched);
    },
    addMemory: ({ category, title, content, is_pinned = false }) => {
      const all = readJson(KEYS.MEMORIES, []);
      const rec = { id: makeId('mem'), category: normalizeCategory(category), title: title.trim(), content: content.trim(), is_pinned: Boolean(is_pinned), updated_at: nowIso() };
      all.unshift(rec);
      writeJson(KEYS.MEMORIES, all);
      return rec;
    },
    updateMemory: (id, patch) => {
      const clean = Object.assign({}, patch, { updated_at: nowIso() });
      if (clean.category) clean.category = normalizeCategory(clean.category);
      const all = readJson(KEYS.MEMORIES, []).map(m => m.id === id ? Object.assign({}, m, clean) : m);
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
      const rec = { id: makeId('rtn'), title: title.trim(), timeLabel: (timeLabel || 'Anytime').trim() || 'Anytime', actionHint: (actionHint || 'Reminder').trim() || 'Reminder', isEnabled: true, created_at: nowIso() };
      all.unshift(rec);
      writeJson(KEYS.ROUTINES, all);
      return rec;
    },
    toggleRoutine: (id) => writeJson(KEYS.ROUTINES, readJson(KEYS.ROUTINES, []).map(r => r.id === id ? Object.assign({}, r, { isEnabled: !r.isEnabled }) : r)),
    deleteRoutine: (id) => writeJson(KEYS.ROUTINES, readJson(KEYS.ROUTINES, []).filter(r => r.id !== id)),

    // Conversation Sessions
    listSessions: () => readJson(KEYS.SESSIONS, []).sort((a, b) => (b.updatedAt || 0) - (a.updatedAt || 0)),
    upsertSession: ({ id, mode, messages, createdAt }) => {
      if (!messages || !messages.length) return;
      const all = readJson(KEYS.SESSIONS, []).filter(s => s.id !== id);
      const firstUser = messages.find(m => m.role === 'user');
      all.unshift({
        id,
        title: (firstUser ? firstUser.text : messages[0].text).slice(0, 64),
        mode: mode || 'companion',
        messages: messages.slice(-60),
        messageCount: messages.length,
        createdAt: createdAt || Date.now(),
        updatedAt: Date.now()
      });
      writeJson(KEYS.SESSIONS, all.slice(0, 80));
    },
    deleteSession: (id) => writeJson(KEYS.SESSIONS, readJson(KEYS.SESSIONS, []).filter(s => s.id !== id)),
    clearSessions: () => writeJson(KEYS.SESSIONS, []),

    listChat: () => readJson(KEYS.CHAT, []),
    saveChat: (msgs) => writeJson(KEYS.CHAT, msgs.slice(-60)),
    clearChat: () => writeJson(KEYS.CHAT, []),

    exportBackup: () => JSON.stringify({
      app: 'RUAK',
      version: '1.0',
      exportedAt: Date.now(),
      memories: listMemories(),
      tasks: readJson(KEYS.TASKS, []),
      routines: readJson(KEYS.ROUTINES, [])
    }, null, 2),

    importBackup: (raw) => {
      const data = JSON.parse(raw);
      let count = 0;
      if (Array.isArray(data.memories)) {
        const existing = readJson(KEYS.MEMORIES, []);
        const byId = new Map(existing.map(m => [m.id, m]));
        data.memories.forEach(m => {
          if (!m || !m.title || !m.content) return;
          const id = m.id || makeId('mem');
          byId.set(id, {
            id,
            category: normalizeCategory(m.category),
            title: String(m.title).trim(),
            content: String(m.content).trim(),
            is_pinned: Boolean(m.is_pinned || m.isPinned),
            updated_at: m.updated_at || nowIso()
          });
          count++;
        });
        writeJson(KEYS.MEMORIES, Array.from(byId.values()));
      }
      if (Array.isArray(data.tasks)) {
        const existing = readJson(KEYS.TASKS, []);
        data.tasks.forEach(t => {
          if (!t || !t.text) return;
          existing.unshift({ id: t.id || makeId('tsk'), text: String(t.text).trim(), done: Boolean(t.done || t.isDone), created_at: nowIso() });
          count++;
        });
        writeJson(KEYS.TASKS, existing);
      }
      if (Array.isArray(data.routines)) {
        const existing = readJson(KEYS.ROUTINES, []);
        data.routines.forEach(r => {
          if (!r || !r.title) return;
          existing.unshift({ id: r.id || makeId('rtn'), title: String(r.title).trim(), timeLabel: String(r.timeLabel || 'Anytime'), actionHint: String(r.actionHint || 'Reminder'), isEnabled: r.isEnabled !== false, created_at: nowIso() });
          count++;
        });
        writeJson(KEYS.ROUTINES, existing);
      }
      return count;
    }
  };
})();
