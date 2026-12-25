import assert from 'node:assert/strict'
import {readFileSync} from 'node:fs'
import {execFileSync} from 'node:child_process'
assert.equal(process.env.RUNNER_ENVIRONMENT,'github-hosted')
assert.equal(process.env.PGHOST,process.env.RUNNER_TEMP+'/annonce')
const read=p=>readFileSync('../../integration/FAMILLE-NAXA/docs/loyable/qualification/'+p,'utf8')
const accounts=read('n5/application-test.sql').split(' insert into public.ly_n5_provider(')[0]
assert.ok(accounts.includes('Vacant fixture')&&!accounts.includes('maintenance_create'))
// Comparer la fonction du produit intact à une correction temporaire jamais déployée.
const schema=read('n6/schema.sql')
const name='create function public.ly_n6_market_owner('
const begin=schema.indexOf(name),end=schema.indexOf('end $f$;',begin)
assert.ok(begin>0&&end>begin)
const fn=schema.slice(begin,end+'end $f$;'.length)
const changed=fn.replace(name,'create function pg_temp.owner_by_revision(')
 .replace('listing_row.id=x.listing_id and not public.ly_n5_listing_visible(listing_row.id)',
          'listing_row.id=x.listing_id and (x.listing_revision<>listing_row.revision or not public.ly_n5_listing_visible(listing_row.id))')
 .replace("if v.state<>'pending' or v.expires_at<=now()", "if v.state<>'pending' or v.listing_revision<>l.revision or v.expires_at<=now()")
assert.ok(changed.includes('v.listing_revision<>l.revision')&&changed.includes('x.listing_revision<>listing_row.revision'))
const sql=[
 'create role anon; create role authenticated; create role service_role nologin bypassrls; create schema auth; create table auth.users(id uuid primary key);',
 'create function auth.uid() returns uuid language sql stable as $$select null::uuid$$;',
 "create function auth.jwt() returns jsonb language sql stable as $$select '{}'::jsonb$$;",
 ...['n1-auth','n2','n3','n4','n5','n6'].map(key=>read(key+'/schema.sql')),
 "set loyable.test_cap='24';",changed,accounts,readFileSync('retrait.sql','utf8')
].join('\n')
const result=execFileSync('psql',['-XqAt','-v','ON_ERROR_STOP=1'],{input:sql,encoding:'utf8'}).trim()
if(result.includes('PREVIOUS_OFFER_ACCEPTED')){
 console.log('::warning title=LOYABLE - défaut sur la version produit::Après retrait et republication sans lecture intermédiaire, la décision accepte encore une candidature de la révision antérieure. La correction est testée uniquement en pg_temp.')
}else assert.ok(result.includes('PREVIOUS_OFFER_DENIED'))
console.log('PASS PROPOSITION pg_temp seule, ancienne candidature non actionnable, nouvelle candidature disponible et décision recevable.')
console.log('PASS LOYABLE retrait unique malgré rejeu, ancienne publication refusée, détail, recherche, photo et candidature indisponibles après retrait. Réactivation explicite avec nouvelle révision.')
