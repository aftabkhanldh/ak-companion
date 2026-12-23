/**
 * RUAK Local Storage Persistence (Upgraded) — 10 Gemini keys, Studio Voice, Wake Word, 3rd-party profiles.
 */
window.RUAKStore = (function () {
  const { normalizeCategory } = window.RUAKConfig;
  const MAX_GEMINI_KEYS = 10;
  const DEFAULT_CHAT_MODEL = 'gemini-3.1-flash-lite';
  const DEFAULT_TTS_MODEL = 'gemini-2.5-flash-preview-tts';
  const DEAD_EXACT = new Set(['gemini-2.5-flash', 'gemini-2.5-flash-preview-04-17', 'gemini-2.5-flash-preview-05-20']);
  const DEAD_KW = ['-image', 'imagen', 'embedding', 'veo', 'lyria', 'tts', 'native-audio', 'audio', 'aqa', 'robotics', 'computer-use', 'bison', 'learnlm', 'vision', 'nano', 'gemma-2b', 'deep-research'];

  function cleanModelId(raw) {
    return String(raw || '')
      .trim()
      .replace(/^(publishers\/google\/models\/)+/i, '')
      .replace(/^(models\/)+/i, '')
      .replace(/^(publishers\/google\/models\/)+/i, '')
      .trim() || DEFAULT_CHAT_MODEL;
  }
  function isDeadChatModel(raw) {
    const l = cleanModelId(raw).toLowerCase();
    if (DEAD_EXACT.has(l)) return true;
    if (/^gemini-(2\.0|1\.5|1\.0)-/.test(l)) return true;
    return DEAD_KW.some(k => l.includes(k));
  }

  const KEYS = {
    MEMORIES: 'ruak_p1_memories_v1',
    TASKS: 'ruak_p1_tasks_v1',
    ROUTINES: 'ruak_p2_routines_v1',
    SESSIONS: 'ruak_p3_sessions_v1',
    SETTINGS: 'ruak_p1_settings_v1',
    PERMISSIONS: 'ruak_p2_permissions_v1',
    CHAT: 'ruak_p1_chat_v1',
    API_KEY: 'ruak_p1_gemini_key',
    GEMINI_KEYS: 'ruak_b1_gemini_keys_v1',
    TP_KEYS: 'ruak_b1_tp_keys_v1'
  };

  function nowIso() { return new Date().toISOString(); }
  function makeId(p) { return `${p}_${Date.now().toString(36)}_${Math.random().toString(36).slice(2, 7)}`; }
  function maskKey(k) {
    const s = String(k || '').trim();
    if (s.length <= 8) return s ? '••••' : '';
    return `${s.slice(0, 4)}…${s.slice(-4)}`;
  }

  const DEFAULT_SETTINGS = {
    themeId: 'chrono_obsidian',
    avatarId: 'astrolabe',
    modeId: 'companion',
    bgIntensity: 0.90,
    voiceSpeed: 0.98,
    voicePitch: 1.00,
    voiceTone: 'Grounded',
    voiceLang: 'hi-IN',
    pauseSensitivity: 'Balanced',
    voiceEngineMode: 'gemini_studio',
    studioVoice: 'Puck',
    preferredDeviceVoice: '',
    autoTalk: false,
    lowPowerMode: false,
    bgServiceEnabled: false,
    wakeWordEnabled: false,
    lockScreenMode: false,
    floatingOverlayEnabled: false,
    autoStartOnBoot: false,
    keepScreenAwake: false,
    showLiveTranscript: true,
    hapticFeedback: true,
    biometricVaultLock: false,
    smartFallback429: true,
    activeAiProvider: 'gemini',
    autoFallbackToThirdParty: true,
    geminiModel: DEFAULT_CHAT_MODEL,
    activeTtsModel: DEFAULT_TTS_MODEL,
    cachedTtsModels: [],
    cachedGeminiModels: [],
    thirdPartyProfiles: [],
    activeThirdPartyProfileId: '',
    cachedThirdPartyModels: []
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

  function getGeminiKeys() {
    let arr = readJson(KEYS.GEMINI_KEYS, null);
    if (!Array.isArray(arr)) {
      const legacy = (() => { try { return (localStorage.getItem(KEYS.API_KEY) || '').trim(); } catch { return ''; } })();
      arr = legacy ? [{ id: 'gem_legacy_1', label: 'Key 1', apiKey: legacy }] : [];
      if (arr.length) writeJson(KEYS.GEMINI_KEYS, arr);
    }
    return arr.filter(x => x && x.apiKey && String(x.apiKey).trim()).slice(0, MAX_GEMINI_KEYS);
  }
  function saveGeminiKeys(list) {
    const clean = list.slice(0, MAX_GEMINI_KEYS);
    writeJson(KEYS.GEMINI_KEYS, clean);
    try {
      if (clean.length) localStorage.setItem(KEYS.API_KEY, clean[0].apiKey);
      else localStorage.removeItem(KEYS.API_KEY);
    } catch {}
    return clean;
  }

  function getTpKeyMap() { return readJson(KEYS.TP_KEYS, {}) || {}; }
  function getThirdPartyKey(profileId) { return profileId ? String(getTpKeyMap()[profileId] || '').trim() : ''; }
  function setThirdPartyKey(profileId, key) {
    if (!profileId) return;
    const map = getTpKeyMap();
    const clean = String(key || '').trim();
    if (clean) map[profileId] = clean; else delete map[profileId];
    writeJson(KEYS.TP_KEYS, map);
  }
  function removeThirdPartyKey(profileId) { setThirdPartyKey(profileId, ''); }

  function getSettings() {
    const merged = Object.assign({}, DEFAULT_SETTINGS, readJson(KEYS.SETTINGS, {}));
    merged.themeId = migrateTheme(merged.themeId);
    merged.avatarId = migrateAvatar(merged.avatarId);
    merged.voiceSpeed = Math.max(0.75, Math.min(1.50, Number(merged.voiceSpeed) || 0.98));
    merged.voicePitch = Math.max(0.75, Math.min(1.35, Number(merged.voicePitch) || 1.00));
    const cm = cleanModelId(merged.geminiModel);
    merged.geminiModel = isDeadChatModel(cm) ? DEFAULT_CHAT_MODEL : cm;
    merged.activeTtsModel = String(merged.activeTtsModel || DEFAULT_TTS_MODEL).trim().replace(/^(models\/)+/i, '') || DEFAULT_TTS_MODEL;
    if (!Array.isArray(merged.cachedTtsModels)) merged.cachedTtsModels = [];
    if (!Array.isArray(merged.cachedGeminiModels)) merged.cachedGeminiModels = [];
    merged.cachedGeminiModels = merged.cachedGeminiModels.filter(m => !isDeadChatModel(m));
    if (!Array.isArray(merged.thirdPartyProfiles)) merged.thirdPartyProfiles = [];
    if (!Array.isArray(merged.cachedThirdPartyModels)) merged.cachedThirdPartyModels = [];
    return merged;
  }

  function hasActiveKey() {
    const s = getSettings();
    if (s.activeAiProvider === 'third_party') {
      const p = s.thirdPartyProfiles.find(x => x.id === s.activeThirdPartyProfileId) || s.thirdPartyProfiles[0];
      return Boolean(p && p.baseUrl && p.model && getThirdPartyKey(p.id));
    }
    return getGeminiKeys().length > 0;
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
    MAX_GEMINI_KEYS,
    DEFAULT_CHAT_MODEL,
    DEFAULT_TTS_MODEL,
    maskKey,
    getSettings,
    saveSettings: (patch) => {
      const next = Object.assign({}, getSettings(), patch);
      next.themeId = migrateTheme(next.themeId);
      next.avatarId = migrateAvatar(next.avatarId);
      const cm = cleanModelId(next.geminiModel);
      next.geminiModel = isDeadChatModel(cm) ? DEFAULT_CHAT_MODEL : cm;
      next.cachedGeminiModels = (next.cachedGeminiModels || []).filter(m => !isDeadChatModel(m));
      writeJson(KEYS.SETTINGS, next);
      return next;
    },

    getPermissions: () => Object.assign({}, DEFAULT_PERMISSIONS, readJson(KEYS.PERMISSIONS, {})),
    setPermission: (id, granted) => {
      const next = Object.assign({}, DEFAULT_PERMISSIONS, readJson(KEYS.PERMISSIONS, {}), { [id]: Boolean(granted) });
      writeJson(KEYS.PERMISSIONS, next);
      return next;
    },

    getGeminiKeys,
    addOrUpdateGeminiKey: (apiKey, label) => {
      const clean = String(apiKey || '').trim();
      if (!clean) throw new Error('API key is empty.');
      const cur = getGeminiKeys();
      const dup = cur.findIndex(x => x.apiKey === clean);
      if (dup >= 0) {
        if (label && label.trim()) cur[dup].label = label.trim();
        saveGeminiKeys(cur);
        return cur[dup];
      }
      if (cur.length >= MAX_GEMINI_KEYS) throw new Error(`Maximum ${MAX_GEMINI_KEYS} Gemini keys allowed.`);
      const item = { id: makeId('gem'), label: (label || '').trim() || `Key ${cur.length + 1}`, apiKey: clean };
      cur.push(item);
      saveGeminiKeys(cur);
      return item;
    },
    removeGeminiKey: (id) => saveGeminiKeys(getGeminiKeys().filter(x => x.id !== id)),
    promoteGeminiKey: (id) => {
      const cur = getGeminiKeys();
      const idx = cur.findIndex(x => x.id === id);
      if (idx > 0) { const [item] = cur.splice(idx, 1); cur.unshift(item); saveGeminiKeys(cur); }
    },
    clearAllGeminiKeys: () => saveGeminiKeys([]),
    getApiKey: () => (getGeminiKeys()[0] ? getGeminiKeys()[0].apiKey : ''),
    setApiKey: (key) => {
      const clean = String(key || '').trim();
      if (!clean) saveGeminiKeys([]);
      else saveGeminiKeys([{ id: 'gem_1', label: 'Key 1', apiKey: clean }]);
    },

    getThirdPartyKey,
    setThirdPartyKey,
    removeThirdPartyKey,
    hasActiveKey,

    listMemories,
    getPromptMemories: () => {
      const all = listMemories();
      const pinned = all.filter(m => m.is_pinned);
      const pinnedIds = new Set(pinned.map(m => m.id));
      const recent = all.filter(m => !pinnedIds.has(m.id)).slice(0, 6);
      return { pinned, recent };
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
      version: '1.0.4',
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
