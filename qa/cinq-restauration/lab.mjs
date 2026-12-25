import assert from 'node:assert/strict';
import {readFileSync} from 'node:fs';
import {execFileSync} from 'node:child_process';
import {zippleLab} from '../jobly-liaison-caisse/zipple-lab.mjs';

assert.equal(process.env.RUNNER_ENVIRONMENT,'github-hosted');
assert.equal(process.env.PGHOST,process.env.RUNNER_TEMP+'/cinq-restauration');
globalThis.fetch=()=>{throw Error('No network')};
const read=name=>readFileSync(name,'utf8');
const drafts='integration/FAMILLE-NAXA/supabase/drafts/';
const source=read('integration/historique-valide/FAMILLE-NAXA/20261203085412_zipple_business_filiere_initiale.sql');
const payroll=read(drafts+'grillad_commercial_extensions_v1.sql');
const tender=read(drafts+'grillad_connect_tenders_v1.sql');
// Load only named, existing business functions into a disposable database,
// never a migration, deployment guard or complete draft.
function fn(sql,name){
 const start=sql.split('\n').findLastIndex(s=>s.startsWith('create ')&&s.includes('function '+name+'('));
 assert.ok(start>=0,name);
 const text=sql.split('\n').slice(start).join('\n');
 const opener=/\bas\s+(\$\w*\$)/i.exec(text);
 assert.ok(opener&&opener.index<500,name);
 const end=text.indexOf(opener[1]+';',opener.index+opener[0].length);
 assert.ok(end>0,name);
 const result=text.slice(0,end+opener[1].length+1);
 assert.equal(result.split(opener[1]).length,3);
 return result;
}
const id=n=>'00000000-0000-4000-8000-'+String(n).padStart(12,'0');
const kitchen=zippleLab({org:id(1),site:id(2),actor:id(3),item:id(4),guestHash:'guest-fixture',
 accessHash:'staff-fixture',session:id(5),table:id(6)});
const sql=['begin;',kitchen,read('qa/six-zipple-delta/fixture.sql'),
 ...['can_operate','can_prepare','advance_line'].map(name=>fn(source,'public.zp_'+name)),
 read('qa/cinq-restauration/fixtures.sql'),
 fn(tender,'grillad_private.connect_transition_method'),
 fn(payroll,'grillad_private.team_bonus'),fn(payroll,'grillad_private.payroll_award'),
 read('qa/cinq-restauration/scenarios.sql'),'rollback;'].join('\n');
execFileSync('psql',['-Xq','-v','ON_ERROR_STOP=1','-v','qr=lab','-v','cash='+id(7)],
 {input:sql,stdio:['pipe','inherit','inherit']});
