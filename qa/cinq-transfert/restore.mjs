// GitHub-hosted, socket-only disposable PostgreSQL. No production credentials or SQL migrations.
import { strict as assert } from 'node:assert'
import { spawnSync } from 'node:child_process'
import { readFileSync } from 'node:fs'
import { randomUUID, randomBytes, webcrypto } from 'node:crypto'
import { encryptArchive, validateArchiveScope } from '../../integration/FAMILLE-NAXA/supabase/functions/grillad-drive/worker.mjs'

assert.equal(process.env.RUNNER_ENVIRONMENT, 'github-hosted')
assert.equal(process.env.PGHOST, process.env.RUNNER_TEMP + '/cinq-transfert')
assert.equal(process.env.PGDATABASE,'postgres')
const sql = (input, expectedError) => {
  const r = spawnSync('psql',['-XqAt','-v','ON_ERROR_STOP=1','-v','VERBOSITY=verbose'], {
    input, encoding:'utf8', env:{PATH:process.env.PATH,PGHOST:process.env.PGHOST,PGDATABASE:'postgres',LANG:'C'}
  })
  if (expectedError) {
    assert.notEqual(r.status,0)
    assert.ok(r.stderr.includes(expectedError),'Expected SQLSTATE '+expectedError)
    return
  }
  if(r.status!==0) throw Error(r.stderr.split('\n')[0])
  return r.stdout.trim()
}
assert.equal(sql("select inet_server_addr() is null and current_setting('listen_addresses')=''"), 't')
const names = ['items','cash','cash_recounts','preparations','stock_adjustments','sales','cash_receipts','expenses','purchases','targets','dimension_targets']
const extra = ['service_policy','service_revisions','daily_summary','attendance_policy','attendance','attendance_corrections','missing_departures','missing_arrivals','notice_preference','notice_read','backup_preferences']
const spec = readFileSync('integration/FAMILLE-NAXA/supabase/drafts/grillad_business_v1.sql','utf8')
const definitions = names.map(n=>{
  const start=spec.indexOf('create table grillad_private.'+n+'(')
  assert.ok(start>=0)
  return spec.slice(start,spec.indexOf(';',start)+1)
})
const [org,site,actor,item,till,sale]=Array.from({length:6},()=>randomUUID())
const loc="insert into famille_core.locations values('"+site+"','"+org+"');"
function fresh(schema) {
  sql('create schema '+schema+';'+definitions.join('\n').replaceAll('grillad_private.',schema+'.'))
}
sql('create schema famille_core;create table famille_core.locations(id uuid,organization_id uuid,primary key(id,organization_id));'+loc)
fresh('source_site')
fresh('new_site')
const ids="'"+org+"','"+site+"'"
sql(`set search_path=source_site;
insert into items(id,org,site,name,family,price,prepared,sold) values('${item}',${ids},'Braisé','Poisson',1500,7,2);
insert into cash(id,org,site,opening,opened_by,closed_at,counted,expected) values('${till}',${ids},5000,'${actor}',now(),7900,7900);
insert into preparations(id,org,site,item,qty,actor) values(gen_random_uuid(),${ids},'${item}',8,'${actor}');
insert into stock_adjustments(id,org,site,item,delta,reason,actor) values(gen_random_uuid(),${ids},'${item}',-1,'Perte','${actor}');
insert into sales(id,org,site,item,cash,actor,qty,price) values('${sale}',${ids},'${item}','${till}','${actor}',2,1500);
insert into cash_receipts(id,org,site,cash,actor,source,amount) values('${sale}',${ids},'${till}','${actor}','direct',3000);
insert into expenses(id,org,site,cash,actor,label,value) values(gen_random_uuid(),${ids},'${till}','${actor}','Transport',100);
insert into purchases(id,org,site,actor,supplier,input_name,unit,quantity,amount) values(gen_random_uuid(),${ids},'${actor}','A','Poisson','kg',2.5,3750);
insert into targets values(${ids},current_date,7500);
insert into dimension_targets(org,site,day,kind,subject,amount,changed_by) values(${ids},current_date,'item','${item}',4500,'${actor}');`)
const snapshot=schema=>JSON.parse(sql('select jsonb_build_object('+names.map(n=>"'"+n+"',coalesce((select jsonb_agg(to_jsonb(t) order by to_jsonb(t)::text) from "+schema+"."+n+" t),'[]'::jsonb)").join(',')+');'))
const source=snapshot('source_site')
const doc={org,site,format:'grillad-business-export-v3',tables:{...source,...Object.fromEntries(extra.map(n=>[n,[]]))}}
const password=randomBytes(32).toString('hex')
const pack=async d=>JSON.stringify(await encryptArchive(d,password))
async function open(raw,pass,scope) {
  assert.ok(Buffer.byteLength(raw)<=6500000)
  const a=JSON.parse(raw)
  assert.equal(a.format,'grillad-backup-v1')
  assert.equal(a.kdf,'PBKDF2-SHA256')
  assert.equal(a.iterations,600000)
  const salt=Buffer.from(a.salt,'base64'),iv=Buffer.from(a.iv,'base64')
  assert.equal(salt.length,16)
  assert.equal(iv.length,12)
  const api=webcrypto.subtle
  const material=await api.importKey('raw',Buffer.from(pass),'PBKDF2',false,['deriveKey'])
  const k=await api.deriveKey({name:'PBKDF2',salt,iterations:a.iterations,hash:'SHA-256'},material,{name:'AES-GCM',length:256},false,['decrypt'])
  const plain=await api.decrypt({name:'AES-GCM',iv,additionalData:Buffer.from(a.format)},k,Buffer.from(a.ciphertext,'base64'))
  const d=JSON.parse(Buffer.from(plain).toString('utf8'))
  validateArchiveScope(d,scope)
  if(d.format!=='grillad-business-export-v3'||extra.some(n=>d.tables[n].length)) throw Error('UNSUPPORTED_NONEMPTY_DOMAIN')
  return d.tables
}
const raw=await pack(doc)
assert.ok(!raw.includes(item))
const scope={org,site}
await assert.rejects(open(raw,password,{org,site:randomUUID()}),/DRIVE_SCOPE/)
await assert.rejects(open(raw,password+'x',scope),{name:'OperationError'})
const other=structuredClone(doc)
other.tables.items[0].org=randomUUID()
await assert.rejects(open(await pack(other),password,scope),/DRIVE_SCOPE/)
const full=structuredClone(doc)
full.tables.attendance=[{org,site,photo:null}]
await assert.rejects(open(await pack(full),password,scope),/UNSUPPORTED_NONEMPTY_DOMAIN/)
const tables=await open(raw,password,scope)
const fields=Object.fromEntries(names.map(n=>[n,sql("select string_agg(quote_ident(column_name),',' order by ordinal_position) from information_schema.columns where table_schema='new_site' and table_name='"+n+"' and is_generated='NEVER'")]))
function restore(rows,errorCode) {
  const inserts=names.map(n=>{
    const blob=Buffer.from(JSON.stringify(rows[n])).toString('base64')
    const cols=fields[n]
    return "insert into new_site."+n+"("+cols+") select "+cols+" from jsonb_populate_recordset(null::new_site."+n+",convert_from(decode('"+blob+"','base64'),'UTF8')::jsonb);"
  })
  sql(['begin;',...inserts,'commit;'].join('\n'),errorCode)
}
const empty=snapshot('new_site')
const invalid=structuredClone(tables)
invalid.sales[0].cash=randomUUID()
restore(invalid,'23503')
assert.deepEqual(snapshot('new_site'),empty)
restore(tables)
assert.deepEqual(snapshot('new_site'),source)
restore(tables,'23505')
assert.deepEqual(snapshot('new_site'),source)
assert.equal(sql(`set search_path=new_site;
select prepared-sold, total, opening+amount-value, counted from items i join sales s on s.item=i.id
join cash c on c.id=s.cash join cash_receipts r on r.id=s.id join expenses e on e.cash=c.id;`),'5|3000|7900|7900')
console.log('GRILLAD_PORTABLE_OK v3, 11 typed tables, 10 records, 5 available, 3000 XAF sale, 7900 XAF till; wrong site, ownership, password, unsupported data, broken reference and replay rejected. No Google session.')
