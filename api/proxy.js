/**
 * Stateless CORS-helper proxy for Vercel Web Preview ONLY.
 * Android APK sends 100% of requests directly from the device (zero proxy).
 * Forwards HTTPS GET/POST to the user-supplied AI endpoint with zero logging or storage.
 */
module.exports = async function handler(req, res) {
  res.setHeader('Access-Control-Allow-Origin', '*');
  res.setHeader('Access-Control-Allow-Methods', 'POST, OPTIONS');
  res.setHeader('Access-Control-Allow-Headers', 'Content-Type');

  if (req.method === 'OPTIONS') {
    return res.status(204).end();
  }
  if (req.method !== 'POST') {
    return res.status(405).json({ error: { message: 'Use POST with { url, method, headers, body }.' } });
  }

  let payload = req.body;
  if (typeof payload === 'string') {
    try { payload = JSON.parse(payload); } catch { return res.status(400).json({ error: { message: 'Invalid JSON body.' } }); }
  }
  payload = payload || {};

  const targetUrl = String(payload.url || '').trim();
  const method = String(payload.method || 'GET').toUpperCase();
  if (!targetUrl || (method !== 'GET' && method !== 'POST')) {
    return res.status(400).json({ error: { message: 'Invalid url or method (HTTPS GET/POST only).' } });
  }

  let parsed;
  try { parsed = new URL(targetUrl); } catch {
    return res.status(400).json({ error: { message: 'Malformed target URL.' } });
  }
  if (parsed.protocol !== 'https:') {
    return res.status(400).json({ error: { message: 'Only HTTPS target URLs are allowed.' } });
  }
  const host = parsed.hostname.toLowerCase();
  if (
    host === 'localhost' ||
    host === '127.0.0.1' ||
    host === '0.0.0.0' ||
    host.endsWith('.local') ||
    host.startsWith('10.') ||
    host.startsWith('192.168.') ||
    /^172\.(1[6-9]|2\d|3[01])\./.test(host) ||
    host === '169.254.169.254' ||
    host === '::1' ||
    host === '[::1]' ||
    host.startsWith('[fc') ||
    host.startsWith('[fd') ||
    host.startsWith('[fe80')
  ) {
    return res.status(403).json({ error: { message: 'Private or loopback hosts are blocked.' } });
  }

  const outHeaders = {};
  const allowedHeaderNames = ['authorization', 'content-type', 'http-referer', 'x-title', 'accept'];
  if (payload.headers && typeof payload.headers === 'object') {
    for (const [k, v] of Object.entries(payload.headers)) {
      if (allowedHeaderNames.includes(k.toLowerCase()) && typeof v === 'string' && v.trim()) {
        outHeaders[k] = v;
      }
    }
  }

  try {
    const fetchOpts = { method, headers: outHeaders };
    if (method === 'POST' && payload.body !== undefined) {
      fetchOpts.body = typeof payload.body === 'string' ? payload.body : JSON.stringify(payload.body);
      if (!outHeaders['Content-Type'] && !outHeaders['content-type']) {
        fetchOpts.headers['Content-Type'] = 'application/json';
      }
    }
    const upstream = await fetch(parsed.toString(), fetchOpts);
    const text = await upstream.text();
    const ct = upstream.headers.get('content-type') || 'application/json; charset=utf-8';
    res.setHeader('Content-Type', ct);
    return res.status(upstream.status).send(text);
  } catch (err) {
    return res.status(502).json({ error: { message: 'Upstream request failed: ' + (err && err.message ? err.message : 'network error') } });
  }
};
