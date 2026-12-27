// Depuis docs/naxa-services/operations/bulk-v7/ avec Node 24
import { test } from 'node:test';
import assert from 'node:assert/strict';
import { parseSubscriptionCredit } from '../../../../supabase/functions/naxa-services-auth/subscription_credit_contract.ts';

const date = '2026-12-01T09:00:01Z';
const destination = '600000001';
const samples = {
  orange_money: amount => 'payment de 237600000001 TEST par 600000002 CLIENT reussi. informations detaillees: ID transaction: TEST1234, montant transaction: ' + amount + ' fcfa',
  mtn_momo: amount => 'Vous avez reçu ' + amount + ' FCFA de TEST (237600000002) sur votre compte Mobile Money à 2026-12-01 10:00:00. Financial transaction id: TEST1234'
};
for (const [channel, sample] of Object.entries(samples)) {
  const parse = sms => parseSubscriptionCredit(sms, channel, destination, date);
  for (const amount of [3000, 30000, 10000, 100000, 5000, 50000, 15000, 150000]) {
    test(channel + ' / ' + amount + ' XAF', () => {
      const grouped = amount.toLocaleString('fr-FR');
      for (const display of [String(amount), grouped, grouped + ',00']) {
        const result = parse(sample(display));
        assert.equal(result?.amount, amount);
        assert.equal(result?.payer, '600000002');
        assert.equal(result?.ref, 'TEST1234');
        assert.equal(result?.destination, destination);
      }
    });
  }
  const sms = sample('3000');
  const other = channel === 'mtn_momo' ? 'orange_money' : 'mtn_momo';
  for (const [label, input] of [
    ['zéro', sample('0')], ['fraction', sample('3000,50')],
    ['groupement irrégulier', sample('30 00')], ['deux SMS', sms + ' ' + sms],
    ['autre canal', samples[other]('3000')], ['référence manquante', sms.replace('TEST1234', '')]
  ]) test(channel + ' / refus ' + label, () => assert.equal(parse(input), null));
}
test('Orange / autre destination', () => {
  assert.equal(parseSubscriptionCredit(samples.orange_money('3000'), 'orange_money', '600000003', date), null);
});
test('MTN / crédit trop ancien', () => {
  assert.equal(parseSubscriptionCredit(samples.mtn_momo('3000'), 'mtn_momo', destination, '2026-12-03T09:01:00Z'), null);
});
