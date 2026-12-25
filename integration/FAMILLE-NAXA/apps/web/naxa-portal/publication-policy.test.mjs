import test from 'node:test';
import assert from 'node:assert/strict';
import {publicationBlockers, requiredReviews} from './publication-policy.mjs';

const approvals = Object.fromEntries(requiredReviews.map(id => [id, {reference: 'test'}]));
const media = {assets:[{rights:'existing-commercial-approved'}]};
const releases = new Map([['a',{}]]);
const apps = [{slug:'a'}];
const check = (a=approvals,m=media,r=releases,p=apps) => publicationBlockers({approvals:a},m,r,p);
test('each named review is compulsory', () => {
  assert.equal(requiredReviews.length,8);
  assert.deepEqual(check(),[]);
  assert.deepEqual(check({}),requiredReviews);
  for (const key of requiredReviews) {
    const partial={...approvals};
    delete partial[key];
    assert.deepEqual(check(partial),[key]);
    assert.deepEqual(check({...partial,[key]:{reference:' '}}),[key]);
  }
});
test('empty inventory and incomplete media review cannot pass',()=>{
  for (const m of [null,{}, {assets:[]},{assets:[{}]}])
    assert.deepEqual(check(approvals,m),['media-rights']);
});
test('empty, substituted and duplicated product lists are rejected',()=>{
  const e=['product-release-coverage'];
  assert.deepEqual(check(approvals,media,new Map(),[]),e);
  assert.deepEqual(check(approvals,media,releases,[{slug:'b'}]),e);
  assert.deepEqual(check(approvals,media,new Map([['a',{}],['b',{}]]),[...apps,...apps]),e);
});
