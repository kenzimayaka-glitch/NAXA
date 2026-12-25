const test=require("node:test"),assert=require("node:assert/strict"),fs=require("node:fs"),ts=require("typescript"),path=require("node:path"),XLSX=require("xlsx");
const cache=new Map();
function load(file){file=path.resolve(file);if(cache.has(file))return cache.get(file);const api={};cache.set(file,api);const src=ts.transpileModule(fs.readFileSync(file,"utf8"),{compilerOptions:{module:ts.ModuleKind.CommonJS,target:ts.ScriptTarget.ES2022}}).outputText;new Function("exports","require",src)(api,x=>x.startsWith(".")?load(path.resolve(path.dirname(file),x+".ts")):require(x));return api}
const {workbookTemplates,annexSheets,workbookDigest,reconcileLinks}=load("src/lib/dsf/workbook.ts");
const {annexReport}=load("src/lib/dsf/annex-report.ts");
function route({t,id,pharmacy,bytes,original,revision,sha256,revoked=false}){
 let reads=0;
 const imports={id,exercise:2026,template_id:t.id,object_path:pharmacy+"/"+id+"/"+t.filename,sha256};
 const db={from(table){
  const scope={};
  return {select(){return this},eq(key,value){scope[key]=value;return this},order(){return this},limit(){return this},async maybeSingle(){
   assert.equal(scope.pharmacie_id,pharmacy);
   if(table==="naxa_dsf_workbook_imports"){assert.equal(scope.id,id);return {data:imports}}
   assert.equal(table,"naxa_dsf_annex_revisions");assert.equal(scope.import_id,id);assert.equal(scope.sha256,sha256);
   return {data:revision};
  }};
 },storage:{from(){return {async download(key){
   reads++;
   if(key===imports.object_path)return {data:new Blob([bytes])};
   assert.equal(key,"templates/"+t.sha256+"/"+t.filename);return {data:new Blob([original])};
 }}}}};
 const sb={from(){return {select(){return this},eq(){return this},async maybeSingle(){return {data:{actif:!(revoked&&reads>0),age_verified:true}}}}},
 async rpc(fn){return {data:{naxa_business_function:"comptable",naxa_active_role_pharmacy:pharmacy,compta_scope_autorise:true}[fn]}}};
 const deps={"next/server":{NextResponse:Response},"@/lib/dsf/request-auth":{authenticateDsf:async()=>({ok:true,browser:true,user:{id:"fixture",email_confirmed_at:"yes"},supabase:sb})},"@/lib/supabase/server":{supabaseAdmin:()=>db},"@/lib/dsf/portal":{}};
 const mod={};
 const src=ts.transpileModule(fs.readFileSync("src/app/api/v1/fiscal/dsf/workbooks/route.ts","utf8"),{compilerOptions:{module:ts.ModuleKind.CommonJS,target:ts.ScriptTarget.ES2022}}).outputText;
 new Function("exports","require",src)(mod,x=>deps[x]??load("src/"+x.slice(2)+".ts"));
 return mod.GET(new Request("https://fixture.invalid/?action=download&view=annexes&pharmacy="+pharmacy+"&id="+id));
}
for(const t of Object.values(workbookTemplates)){
 const original=new Uint8Array(fs.readFileSync("android/app/src/main/assets/dsf/"+t.filename));
 const model=XLSX.read(original,{type:"array",cellFormula:true,cellText:false});
 const names=annexSheets(t);
 const decisions=names.map((name,i)=>({name,evidence:i?"Source "+i:"=1+2",decision:i===1?"excluded":"applicable",...(i===0?{amounts:{annex:"-999999999999999",ledger:"-999999999999999"}}:{})}));
 const book=XLSX.utils.book_new();
 t.sheets.forEach((name,i)=>XLSX.utils.book_append_sheet(book,XLSX.utils.aoa_to_sheet([["Démonstration "+i]]),name));
 const balance=t.id==="normal"?"BILAN PAYSAGE":"MOD BILAN";
 const result=t.id==="normal"?"COMPTE DE RESULTAT":balance;
 const pairs=t.id==="normal"?[["F40","K40"],["G40","L40"],["K19","E52"],["L19","F52"]]:[["E16","J16"],["F16","K16"],["J12","E42"],["K12","F42"]];
 const amounts=[15000,0,-180,9000];
 pairs.forEach(([left,right],i)=>{
  XLSX.utils.sheet_add_aoa(book.Sheets[balance],[[amounts[i]]],{origin:left});
  XLSX.utils.sheet_add_aoa(book.Sheets[i<2?balance:result],[[amounts[i]]],{origin:right});
 });
 const bytes=new Uint8Array(XLSX.write(book,{type:"array",bookType:"xlsx",compression:true}));
 const fixture=async()=>({t,id:crypto.randomUUID(),pharmacy:crypto.randomUUID(),revision:{sealed:true,decisions,revision:7},bytes,original,sha256:await workbookDigest(bytes)});
 test(t.id+" | serve sealed report, reopen all decisions and every comparative total",async()=>{
  const f=await fixture(),r=await route(f);
  assert.equal(r.status,200);
  assert.match(r.headers.get("cache-control"),/no-store/);
  assert.match(r.headers.get("content-disposition"),/_annexes_r7.xlsx/);
  const output=XLSX.read(await r.arrayBuffer(),{type:"array"});
  const rows=key=>XLSX.utils.sheet_to_json(output.Sheets[key],{header:1,defval:""});
  const summary=Object.fromEntries(rows("Relecture"));
  assert.equal(summary["Empreinte SHA-256"],f.sha256);
  const exported=rows("Annexes").slice(1);
  assert.deepEqual(exported.map(r=>r[0]),names);
  assert.deepEqual(exported[0].slice(2),["=1+2","-999999999999999","-999999999999999","0","Concordant"]);
  assert.equal(output.Sheets.Annexes.C2.f,undefined);
  assert.equal(exported[1].at(-1),"Sans objet");
  assert.equal(exported[2].at(-1),"Non chiffré");
  const totals=rows("Totaux").slice(1);
  assert.equal(totals.length,4);
  for(const [i,row] of totals.entries())assert.deepEqual(row.slice(4),[String(amounts[i]),String(amounts[i]),"0","Concordant"]);
  const links=rows("Liens directs").slice(1),expected=reconcileLinks(model,book,t);
  assert.equal(links.length,expected.missing+expected.matched+expected.mismatch);
  assert.ok(links.every(row=>row.at(-1)==="Non vérifié"&&row[4]===""));
  console.log(t.id,names.length,"annexes",totals.length,"totaux",links.length,"liens directs non vérifiés sur le jeu synthétique");
 });
 test(t.id+" | incomplete, stale or mismatched review cannot be exported",async()=>{
  const f=await fixture();
  assert.equal((await route({...f,revision:{...f.revision,sealed:false}})).status,409);
  assert.equal((await route({...f,revision:{...f.revision,decisions:decisions.slice(1)}})).status,422);
  assert.equal((await route({...f,sha256:"0".repeat(64)})).status,409);
  const changed=structuredClone(decisions);changed[0].amounts.ledger="0";
  assert.equal((await route({...f,revision:{...f.revision,decisions:changed}})).status,422);
 });
 test(t.id+" | revoke after reading the underlying object",async()=>{
  assert.equal((await route({...await fixture(),revoked:true})).status,403);
 });
}
