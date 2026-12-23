/**
 * RUAK Local Storage Persistence — Strictly clean empty starts (zero fake seed data).
 */
window.RUAKStore = (function () {
  const KEYS = {
    MEMORIES: 'ruak_p1_memories_v1',
    TASKS: 'ruak_p1_tasks_v1',
    SETTINGS: 'ruak_p1_settings_v1',
    CHAT: 'ruak_p1_chat_v1',
    API_KEY: 'ruak_p1_gemini_key'
  };

  function nowIso() { return new Date().toISOString(); }
  function makeId(p) { return `${p}_${Date.now().toString(36)}_${Math.random().toString(36).slice(2, 7)}`; }

  const DEFAULT_SETTINGS = {
    themeId: 'chrono_gold',
    avatarId: 'astrolabe',
    modeId: 'companion',
    bgIntensity: 0.90,
    voiceSpeed: 1.0,
    voicePitch: 0.96,
    voiceTone: 'Grounded',
    voiceLang: 'en-IN',
    autoTalk: false,
    geminiModel: 'gemini-2.5-flash'
  };

  function readJson(k, fb) {
    try { const r = localStorage.getItem(k); return r ? JSON.parse(r) : fb; } catch { return fb; }
  }
  function writeJson(k, v) {
    try { localStorage.setItem(k, JSON.stringify(v)); } catch {}
  }

  return {
    getSettings: () => Object.assign({}, DEFAULT_SETTINGS, readJson(KEYS.SETTINGS, {})),
    saveSettings: (patch) => {
      const next = Object.assign({}, DEFAULT_SETTINGS, readJson(KEYS.SETTINGS, {}), patch);
      writeJson(KEYS.SETTINGS, next);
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
    toggleTask: (id) => writeJson(KEYS.TASKS, readJson(KEYS.TASKS, []).map(t => t.id === id ? Object.assign({}, t, { done: !t.done }) : t)),
    deleteTask: (id) => writeJson(KEYS.TASKS, readJson(KEYS.TASKS, []).filter(t => t.id !== id)),

    listChat: () => readJson(KEYS.CHAT, []),
    saveChat: (msgs) => writeJson(KEYS.CHAT, msgs.slice(-60)),
    clearChat: () => writeJson(KEYS.CHAT, [])
  };
})();
