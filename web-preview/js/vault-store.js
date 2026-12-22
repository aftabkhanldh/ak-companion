/**
 * AK Local-First Persistence Layer (Supabase-Ready Schema)
 * Stores Memory Vault CRUD, Quick Notes/Tasks, Studio Settings, and optional client-side Gemini API key.
 */
window.AKStore = (function () {
  const KEYS = {
    MEMORIES: 'ak_phase1_memories_v1',
    TASKS: 'ak_phase1_tasks_v1',
    SETTINGS: 'ak_phase1_settings_v1',
    CHAT: 'ak_phase1_chat_v1',
    API_KEY: 'ak_phase1_gemini_key_local'
  };

  function nowIso() {
    return new Date().toISOString();
  }

  function makeId(prefix = 'mem') {
    return `${prefix}_${Date.now().toString(36)}_${Math.random().toString(36).slice(2, 7)}`;
  }

  const DEFAULT_SETTINGS = {
    themeId: 'dark_hollywood',
    avatarId: 'bat_mech_core',
    modeId: 'yaar',
    bgIntensity: 0.85,
    voiceSpeed: 1.0,
    voicePitch: 0.96,
    voiceTone: 'Grounded',
    voiceLang: 'en-IN',
    autoTalk: false,
    geminiModel: 'gemini-2.5-flash'
  };

  const DEFAULT_MEMORIES = [
    {
      id: 'mem_seed_identity',
      remote_id: null,
      category: 'Core Identity',
      title: 'Architect Profile',
      content: 'Aftab Khan (AK) — Full-Stack Web & App Builder, Data Analyst, Systems Architect. Motto: MY LIFE — MY RULE.',
      is_pinned: true,
      is_synced: false,
      is_deleted: false,
      created_at: '2026-12-20T10:00:00.000Z',
      updated_at: '2026-12-20T10:00:00.000Z'
    },
    {
      id: 'mem_seed_projects',
      remote_id: null,
      category: 'Active Projects',
      title: 'Core Ecosystem',
      content: 'The Aftab Archive (the-aftab-archive.vercel.app), Orbit-AI (active systems build), and Aftab Art Blog (aftab.art.blog).',
      is_pinned: true,
      is_synced: false,
      is_deleted: false,
      created_at: '2026-12-21T08:30:00.000Z',
      updated_at: '2026-12-21T08:30:00.000Z'
    },
    {
      id: 'mem_seed_pref',
      remote_id: null,
      category: 'Routine & Preferences',
      title: 'Design & Dialogue Standard',
      content: 'Dark Hollywood noir default aesthetic. Seedha natural Hinglish tone — calm, grounded, sharp. Zero drama, zero fluff.',
      is_pinned: false,
      is_synced: false,
      is_deleted: false,
      created_at: '2026-12-21T19:15:00.000Z',
      updated_at: '2026-12-21T19:15:00.000Z'
    },
    {
      id: 'mem_seed_moment',
      remote_id: null,
      category: 'Key Moments',
      title: 'Phase 1 Initialization',
      content: 'AK Companion dual-target architecture initiated: native Android Jetpack Compose app + instant static web twin.',
      is_pinned: false,
      is_synced: false,
      is_deleted: false,
      created_at: '2026-12-22T09:00:00.000Z',
      updated_at: '2026-12-22T09:00:00.000Z'
    }
  ];

  const DEFAULT_TASKS = [
    { id: 'tsk_1', text: 'Phase 1 Android Debug APK test karna device pe', done: false, created_at: nowIso() },
    { id: 'tsk_2', text: 'Gemini API key connect karke Yaar + Sukoon modes verify karna', done: false, created_at: nowIso() },
    { id: 'tsk_3', text: 'Phase 2 Supabase sync schema finalize karna', done: false, created_at: nowIso() }
  ];

  function readJson(key, fallback) {
    try {
      const raw = localStorage.getItem(key);
      if (!raw) return fallback;
      return JSON.parse(raw);
    } catch {
      return fallback;
    }
  }

  function writeJson(key, value) {
    try {
      localStorage.setItem(key, JSON.stringify(value));
    } catch (err) {
      console.warn('Storage write failed:', err);
    }
  }

  /* Settings */
  function getSettings() {
    return Object.assign({}, DEFAULT_SETTINGS, readJson(KEYS.SETTINGS, {}));
  }
  function saveSettings(partial) {
    const next = Object.assign(getSettings(), partial);
    writeJson(KEYS.SETTINGS, next);
    return next;
  }

  /* API Key (never hardcoded, browser-local only) */
  function getApiKey() {
    try { return localStorage.getItem(KEYS.API_KEY) || ''; } catch { return ''; }
  }
  function setApiKey(key) {
    try {
      if (key && key.trim()) localStorage.setItem(KEYS.API_KEY, key.trim());
      else localStorage.removeItem(KEYS.API_KEY);
    } catch {}
  }

  /* Memory Vault CRUD */
  function listMemories() {
    const stored = readJson(KEYS.MEMORIES, null);
    const items = Array.isArray(stored) ? stored : DEFAULT_MEMORIES.slice();
    if (!stored) writeJson(KEYS.MEMORIES, items);
    return items
      .filter(m => !m.is_deleted)
      .sort((a, b) => {
        if (Boolean(a.is_pinned) !== Boolean(b.is_pinned)) return a.is_pinned ? -1 : 1;
        return (b.updated_at || '').localeCompare(a.updated_at || '');
      });
  }

  function addMemory({ category, title, content, is_pinned = false }) {
    const all = readJson(KEYS.MEMORIES, DEFAULT_MEMORIES.slice());
    const item = {
      id: makeId('mem'),
      remote_id: null,
      category: category || 'Custom Notes',
      title: title.trim(),
      content: content.trim(),
      is_pinned: Boolean(is_pinned),
      is_synced: false,
      is_deleted: false,
      created_at: nowIso(),
      updated_at: nowIso()
    };
    all.unshift(item);
    writeJson(KEYS.MEMORIES, all);
    return item;
  }

  function updateMemory(id, patch) {
    const all = readJson(KEYS.MEMORIES, DEFAULT_MEMORIES.slice());
    const idx = all.findIndex(m => m.id === id);
    if (idx === -1) return null;
    all[idx] = Object.assign({}, all[idx], patch, {
      updated_at: nowIso(),
      is_synced: false
    });
    writeJson(KEYS.MEMORIES, all);
    return all[idx];
  }

  function deleteMemory(id) {
    const all = readJson(KEYS.MEMORIES, DEFAULT_MEMORIES.slice());
    const filtered = all.filter(m => m.id !== id);
    writeJson(KEYS.MEMORIES, filtered);
    return true;
  }

  function togglePinMemory(id) {
    const all = readJson(KEYS.MEMORIES, DEFAULT_MEMORIES.slice());
    const idx = all.findIndex(m => m.id === id);
    if (idx === -1) return null;
    all[idx].is_pinned = !all[idx].is_pinned;
    all[idx].updated_at = nowIso();
    all[idx].is_synced = false;
    writeJson(KEYS.MEMORIES, all);
    return all[idx];
  }

  function exportMemoriesJson() {
    return JSON.stringify({
      schema: 'ak.memory.v1.supabase_ready',
      exported_at: nowIso(),
      records: listMemories()
    }, null, 2);
  }

  /* Quick Notes & Tasks Checklist */
  function listTasks() {
    const stored = readJson(KEYS.TASKS, null);
    if (!stored) {
      writeJson(KEYS.TASKS, DEFAULT_TASKS);
      return DEFAULT_TASKS.slice();
    }
    return stored;
  }
  function addTask(text) {
    const list = listTasks();
    const item = { id: makeId('tsk'), text: text.trim(), done: false, created_at: nowIso() };
    list.unshift(item);
    writeJson(KEYS.TASKS, list);
    return item;
  }
  function toggleTask(id) {
    const list = listTasks().map(t => t.id === id ? Object.assign({}, t, { done: !t.done }) : t);
    writeJson(KEYS.TASKS, list);
    return list;
  }
  function deleteTask(id) {
    const list = listTasks().filter(t => t.id !== id);
    writeJson(KEYS.TASKS, list);
    return list;
  }

  /* Chat History */
  function listChat() {
    const stored = readJson(KEYS.CHAT, null);
    if (Array.isArray(stored) && stored.length) return stored;
    return [
      {
        id: 'msg_boot',
        role: 'ak',
        text: 'System online. Bol Aftab — kya scene hai?',
        mode: 'yaar',
        ts: new Date().toLocaleTimeString([], { hour: '2-digit', minute: '2-digit' })
      }
    ];
  }
  function saveChat(messages) {
    writeJson(KEYS.CHAT, messages.slice(-60));
  }

  return {
    getSettings, saveSettings,
    getApiKey, setApiKey,
    listMemories, addMemory, updateMemory, deleteMemory, togglePinMemory, exportMemoriesJson,
    listTasks, addTask, toggleTask, deleteTask,
    listChat, saveChat
  };
})();
