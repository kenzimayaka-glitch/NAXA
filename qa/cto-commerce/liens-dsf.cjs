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
const t=workbookTemplates.normal;
const original=new Uint8Array(fs.readFileSync("android/app/src/main/assets/dsf/"+t.filename));
const model=XLSX.read(original,{type:"array",cellFormula:true,cellText:false});
const names=annexSheets(t);
const decisions=names.map((name,i)=>({name,evidence:"Relecture interne "+i,decision:"applicable"}));
const trace={links:[],statements:[]};
reconcileLinks(model,model,t,trace);
assert.equal(trace.links.length,95);

// Distinct signed values per connected pair expose swapped columns and avoid counting zero as blank.
const groups=new Map();
for(const {from,to} of trace.links){
 const a=groups.get(from)??new Set([from]), b=groups.get(to)??new Set([to]);
 const union=new Set([...a,...b]);
 for(const key of union)groups.set(key,union);
}
const amounts=new Map();
for(const [i,keys] of [...new Set(groups.values())].entries()){
 const value=i===0?0:i%2===0?87543+i:-87543-i;
 for(const key of keys)amounts.set(key,value);
}
assert.ok(new Set(amounts.values()).size>10);
function linkedBook(change){
 const book=XLSX.utils.book_new();
 t.sheets.forEach((name,i)=>XLSX.utils.book_append_sheet(book,XLSX.utils.aoa_to_sheet([["Exercice fictif "+i]]),name));
 // Populate every linked address before attaching the exact formulas of the packaged template.
 function put(key,value){
  const [sheet,address]=key.split("!");
  XLSX.utils.sheet_add_aoa(book.Sheets[sheet],[[value]],{origin:address});
 }
 for(const {from,to} of trace.links){put(from,amounts.get(from));put(to,amounts.get(to))}
 for(const {from} of trace.links){
  const [sheet,address]=from.split("!");
  book.Sheets[sheet][address].f=model.Sheets[sheet][address].f;
 }
 if(change)change(book);
 return new Uint8Array(XLSX.write(book,{type:"array",bookType:"xlsx",compression:true}));
}

async function exported(change){
 const bytes=linkedBook(change);
 const response=await route({t,id:crypto.randomUUID(),pharmacy:crypto.randomUUID(),revision:{sealed:true,decisions,revision:8},
  bytes,original,sha256:await workbookDigest(bytes)});
 assert.equal(response.status,200);
 const result=XLSX.read(await response.arrayBuffer(),{type:"array"});
 return XLSX.utils.sheet_to_json(result.Sheets["Liens directs"],{header:1,defval:""}).slice(1);
}
test("Normal | reopen and reconcile all 95 direct links with exact amounts and sheet names",async()=>{
 const rows=await exported();
 assert.equal(rows.length,95);
 for(const [i,r] of rows.entries()){
  const link=trace.links[i],value=String(amounts.get(link.from));
  assert.deepEqual(r,[link.from,link.to,value,value,"0","Concordant"]);
 }
});
test("Normal | foreign cached total and changed expression are distinguishable on re-reading",async()=>{
 const [one,two]=trace.links;
 function source(book,key){const [s,k]=key.split("!");return book.Sheets[s][k]}
 const rows=await exported(book=>{source(book,one.from).v=-111;source(book,two.from).f="1+1"});
 assert.deepEqual(rows[0].slice(2),["-111","0","-111","Écart"]);
 assert.deepEqual(rows[1].slice(2),[String(amounts.get(two.from)),String(amounts.get(two.to)),"","Non vérifié"]);
});
