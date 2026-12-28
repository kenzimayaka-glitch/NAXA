import {test} from 'node:test';
import assert from 'node:assert/strict';
import {displaySubscription} from '../server/school-family-window.mjs';
const july=Date.parse('2026-07-01T00:00:00+01:00');
const october=Date.parse('2026-10-01T00:00:00+01:00');
const summer=(at,overrides={})=>({serverNow:at,validThrough:october+120000,source:'summer',plan:'access',until:october,...overrides});
test('Douala boundaries, final recheck, both plans and no carry-over',()=>{
  for(const plan of ['premium','access']) {
    for (const t of [july,july+1,october-1000,october-1]) {
      const view=displaySubscription(summer(t,{plan}),t,Math.min(t+400,october));
      assert.deepEqual(view,{serverNow:t,until:october,source:'summer',plan,trialStart:null});
    }
    for (const t of [july-1,october,october+1])assert.equal(displaySubscription(summer(t,{plan,until:october+500}),t,t+100),null);
    assert.equal(displaySubscription(summer(july-1,{plan}),july,july+50),null);
    assert.equal(displaySubscription(summer(july,{plan,until:october+1}),july,july+500),null);
    assert.equal(displaySubscription(summer(october-1,{plan}),october,october+100),null);
    assert.equal(displaySubscription(summer(october-1,{plan}),october-1,october+100),null);
    assert.equal(displaySubscription(summer(july,{plan,until:Date.parse('2027-09-01')}),july,july+1),null);
    assert.equal(displaySubscription(summer(july,{plan,until:Number.MAX_SAFE_INTEGER}),july,july+1),null);
    assert.equal(displaySubscription(summer(july,{plan,trialStart:july}),july,july+1),null);
  }
});
test('free, paid and trial remain independent of the summer exception',()=>{
  const end=october+10000;
  assert.equal(displaySubscription(summer(october,{source:'free',plan:'free',until:null}),october,end).plan,'free');
  assert.equal(displaySubscription(summer(october,{source:'paid',until:end}),october,end).source,'paid');
  const trial=summer(october,{source:'trial',plan:'premium',trialStart:october,until:october+168*3600000});
  assert.equal(displaySubscription(trial,october,end).source,'trial');
  assert.equal(displaySubscription({...trial,until:trial.until+1},october,end),null);
  assert.equal(displaySubscription(summer(july,{plan:'free'}),july,july+1),null);
  assert.equal(displaySubscription(summer(july,{serverNow:july+1}),july,july+5),null);
  assert.equal(displaySubscription(summer(july,{validThrough:july}),july,july+5),null);
  assert.equal(displaySubscription(null,july,july+1),null);
});
