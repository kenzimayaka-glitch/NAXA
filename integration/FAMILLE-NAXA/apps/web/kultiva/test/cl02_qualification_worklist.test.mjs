import test from 'node:test';import assert from 'node:assert/strict';import {readFileSync} from 'node:fs';import {qualificationWorklist} from '../../../kultiva/backend-candidate/qualification-worklist.mjs';
test('CL02 individual closure worklist enumerates all 76 criteria and 1140 evidence slots without promotion',()=>{const matrix={...JSON.parse(readFileSync(new URL('../../../../docs/apps/kultiva/MATRICE_QUALIFICATION_CL02.json',import.meta.url))),activePlatforms:['web','android']};const r=qualificationWorklist('a'.repeat(40),matrix);assert.equal(r.rows.length,76);assert.equal(r.totalTasks,1140);assert.equal(r.qualified,0);assert.equal(r.releaseAuthorized,false);assert.ok(r.rows.every(x=>x.tasks.length===15&&x.criterion&&x.candidateFiles.length));});

test('CL02 evidence tasks have unique stable requirement-specific keys and no implied proof',()=>{const matrix={...JSON.parse(readFileSync(new URL('../../../../docs/apps/kultiva/MATRICE_QUALIFICATION_CL02.json',import.meta.url))),activePlatforms:['web','android']};const r=qualificationWorklist('b'.repeat(40),matrix);const keys=r.rows.flatMap(x=>x.tasks.map(t=>t.key));assert.equal(new Set(keys).size,1140);assert.ok(r.rows.every(x=>x.tasks.every(t=>t.key===x.id+':'+t.gate&&t.status==='proof_required')));});

test('CL02 respects the live Android-only scope without granting approval',()=>{
  const matrix=JSON.parse(readFileSync(new URL('../../../../docs/apps/kultiva/MATRICE_QUALIFICATION_CL02.json', import.meta.url)));
  assert.deepEqual(matrix.activePlatforms,['android']);
  const plan=qualificationWorklist('c'.repeat(40),matrix);
  assert.equal(plan.rows.length,76);
  assert.equal(plan.qualified,0);
  assert.equal(plan.releaseAuthorized,false);
  assert.ok(plan.rows.every(row=>row.tasks.some(t=>t.gate==='G1:android:nominal') &&
    row.tasks.every(t=>t.status==='proof_required'&&!t.gate.includes(':web'))));
});
