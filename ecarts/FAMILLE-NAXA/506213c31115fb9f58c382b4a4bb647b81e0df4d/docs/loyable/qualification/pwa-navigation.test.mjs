import test from 'node:test';
import assert from 'node:assert/strict';
import { readFileSync } from 'node:fs';
import { runInNewContext } from 'node:vm';

const origin = 'https://loyable.naxa.cm';
function worker(name, online = false) {
  const handlers = {};
  const saved = new Map();
  const deleted = [];
  const requests = [];
  const source = new URL('../../../apps/web/loyable/public/' + name + '-sw.js', import.meta.url);
  runInNewContext(readFileSync(source, 'utf8'), {
    URL, Response,
    self: {
      location: { origin }, skipWaiting() {}, clients: { claim() {} },
      addEventListener(type, handler) { handlers[type] = handler; },
    },
    caches: {
      keys: async () => ['loyable-marketplace-offline-v1', 'other'],
      delete: async key => deleted.push(key),
      open: async () => ({
        match: async key => saved.get(key)?.clone(),
        put: async (key, value) => saved.set(key, value),
      }),
    },
    fetch: async (request, opts) => {
      requests.push([request, opts]);
      if (typeof request === 'string') {
        return new Response('public offline', { headers: { 'content-type': 'text/html' } });
      }
      if (!online) throw new Error('offline');
      return new Response('private content');
    },
  });
  function navigate(path, overrides = {}) {
    let response;
    const request = { method: 'GET', mode: 'navigate', headers: new Headers(),
      url: origin + path, ...overrides };
    handlers.fetch({ request, respondWith(value) { response = value; } });
    return response;
  }
  function lifecycle(type) {
    let pending;
    handlers[type]({ waitUntil(value) { pending = value; } });
    return pending;
  }
  return { navigate, lifecycle, saved, deleted, requests };
}

for (const [name, path] of [['tenant', '/locataire/'], ['marketplace', '/marketplace/']]) {
  test(name + ' bypasses privileged and unrelated requests', () => {
    const w = worker(name);
    for (const overrides of [
      { method: 'POST' }, { mode: 'cors' }, { url: 'https://example.invalid' + path },
      { headers: new Headers({ Authorization: 'Bearer fixture' }) },
    ]) assert.equal(w.navigate(path, overrides), undefined);
    assert.equal(w.navigate('/session/refresh'), undefined);
    assert.equal(w.navigate(path + 'private'), undefined);
    assert.equal(w.requests.length, 0);
  });

  test(name + ' never persists live responses', async () => {
    const w = worker(name, true);
    const response = await w.navigate(path);
    assert.equal(await response.text(), 'private content');
    assert.equal(w.requests[0][1].cache, name === 'tenant' ? 'no-store' : 'no-cache');
    assert.equal(w.saved.size, 0);
  });

  test(name + ' safe fallback on first failure', async () => {
    const w = worker(name);
    const response = await w.navigate(path + '?ref=private-id');
    assert.match(response.headers.get('content-type'), /text\/html/);
    if (name === 'tenant') {
      assert.equal(response.status, 503);
      assert.equal(response.headers.get('cache-control'), 'no-store');
    }
    const html = await response.text();
    assert.match(html, /Connexion indisponible/);
    assert.doesNotMatch(html, /private-id/);
    assert.equal(w.saved.size, 0);
  });
}

test('marketplace caches only anonymous offline HTML and cleans only its old cache', async () => {
  const w = worker('marketplace');
  await w.lifecycle('install');
  await w.lifecycle('activate');
  assert.equal(w.requests[0][1].credentials, 'omit');
  assert.deepEqual(w.deleted, ['loyable-marketplace-offline-v1']);
  for (const suffix of ['', 'contact', 'faq/']) {
    const response = await w.navigate('/marketplace/' + suffix);
    assert.equal(await response.text(), 'public offline');
  }
  assert.deepEqual([...w.saved.keys()], ['/marketplace-offline.html']);
});
