const test = require('node:test');
const assert = require('node:assert/strict');
const fs = require('node:fs');

test('Workers supports redirect rejection for duty schedules, institutional Drive and DSF', () => {
  const cfg = JSON.parse(fs.readFileSync('wrangler.jsonc', 'utf8'));
  const flags = cfg.compatibility_flags ?? [];
  assert(!flags.includes('no_fetch_redirect_error'));
  assert(cfg.compatibility_date >= '2026-12-22' || flags.includes('fetch_redirect_error'));
  for (const path of ['pharmacies-gardes/published', 'dsf/transport', 'backup/institutional-drive']) {
    assert.match(fs.readFileSync('src/lib/' + path + '.ts','utf8'), /redirect:\s*["']error["']/);
  }
});
