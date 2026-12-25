import assert from 'node:assert/strict'
import {readFileSync} from 'node:fs'
import {execFileSync} from 'node:child_process'
assert.equal(process.env.RUNNER_ENVIRONMENT,'github-hosted')
assert.equal(process.env.PGHOST,process.env.RUNNER_TEMP+'/annonce')
const read=p=>readFileSync('../../integration/FAMILLE-NAXA/docs/loyable/qualification/'+p,'utf8')
const accounts=read('n5/application-test.sql').split(' insert into public.ly_n5_provider(')[0]
assert.ok(accounts.includes('Vacant fixture')&&!accounts.includes('maintenance_create'))
const start=accounts.indexOf('do $test$')
assert.ok(start>0)
const sql=[
 'create role anon; create role authenticated; create role service_role nologin bypassrls; create schema auth; create table auth.users(id uuid primary key);',
 'create function auth.uid() returns uuid language sql stable as $$select null::uuid$$;',
 "create function auth.jwt() returns jsonb language sql stable as $$select '{}'::jsonb$$;",
 ...['n1-auth','n2','n3','n4','n5','n6'].map(key=>read(key+'/schema.sql')),
 "begin; set local loyable.test_cap='24';",accounts.slice(start),readFileSync('retrait.sql','utf8')
].join('\n')
execFileSync('psql',['-XqAt','-v','ON_ERROR_STOP=1'],{input:sql,stdio:['pipe','inherit','inherit']})
console.log('PASS LOYABLE retrait unique, photo et détail inaccessibles. Republication explicite sans ouverture intermédiaire de la boîte.')
console.log('PASS LOYABLE ancienne proposition indisponible, intérêt et refus obsolètes bloqués. Même contact sur nouvelle révision accepté une fois, décision idempotente.')
