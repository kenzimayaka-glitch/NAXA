import test from 'node:test';
import assert from 'node:assert/strict';
import { createFcmTransport } from './fcm-transport.mjs';
import { dispatchNotification } from './delivery-worker.mjs';

// A zero status represents a transport exception after the request was sent.
const cases = [
  ['no-target', [], 'failed'],
  ['quota', [429], 'unknown'],
  ['server-error', [503], 'unknown'],
  ['lost-response', [0], 'unknown'],
  ['permission', [403], 'failed'],
  ['missing-receipt', [204], 'failed'],
  ['partial', [503, 200], 'accepted'],
  ['stale', [410, 200], 'accepted'],
  ['revoked-during-send', [200, 401], 'accepted'],
];

for (const [id, statuses, expected] of cases) {
  test(id, async () => {
    let finished = 0;
    const bodies = [];
    const removed = [];
    const receipt = 'projects/loyable-5a66e/messages/example';
    const rpc = async (name, args) => {
      switch (name) {
        case 'ly_n6_delivery_claim':
          return { event_id: 'lease-private', account_id: 'private', kind: 'rent', locale: 'fr' };
        case 'ly_n6_delivery_authorize':
          return id !== 'revoked-during-send' || bodies.length === 0;
        case 'ly_n6_push_targets':
          return statuses.map((_, i) => ({ token: 'test-' + i, device_id: i }));
        case 'ly_n6_push_invalid':
          removed.push(args.p_token);
          return true;
        case 'ly_n6_delivery_finish':
          assert.equal(args.p_state, expected);
          assert.equal(args.p_provider, expected === 'accepted' ? receipt : null);
          finished++;
          return true;
        default:
          throw new Error(name);
      }
    };
    const sendPush = createFcmTransport({
      rpc,
      accessToken: async () => 'fixture',
      fetcher: async (_url, request) => {
        const status = statuses[bodies.length];
        bodies.push(JSON.parse(request.body));
        if (!status) throw new Error('offline');
        let payload = {};
        if (status === 200) payload = { name: receipt };
        if (status === 410) payload = { error: { details: [{ errorCode: 'UNREGISTERED' }] } };
        return { ok: status < 300, status, json: async () => payload };
      },
    });
    assert.equal(await dispatchNotification({ rpc, sendPush }), expected);
    assert.equal(finished, 1);
    assert.deepEqual(removed, id === 'stale' ? ['test-0'] : []);
    assert.equal(bodies.length, id === 'revoked-during-send' ? 1 : statuses.length);
    for (const body of bodies) {
      assert.deepEqual(body.message.data, { app: 'loyable', kind: 'inbox' });
    }
  });
}
