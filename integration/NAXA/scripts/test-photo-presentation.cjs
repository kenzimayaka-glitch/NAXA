const assert=require("node:assert/strict");
const ts=require("typescript");
const fs=require("fs");
const source=ts.transpileModule(fs.readFileSync("src/app/api/medicaments/photo/route.ts","utf8"),
 {compilerOptions:{module:ts.ModuleKind.CommonJS,target:ts.ScriptTarget.ES2022}}).outputText;
const api={};
const initial={nom:"Exemple",dosage:"500 mg",forme:"comprimé",dci:"Exemple",code_barre:"0123456789012",
 photo_path:null,photo_url:"https://example.org/photo.jpg",photo_source_url:"https://example.org/source",
 photo_licence:"Fixture",photo_verifiee_le:"2024-01-01T00:00:00Z"};
let rows=[initial];
const db={from(table){
 let data=table==="produits"?rows:[];
 return {select(){return this},ilike(){return this},eq(k,v){data=data.filter(r=>r[k]===v);return this},limit(){return {data}}};
}};
new Function("exports","require",source)(api,id=>({
 "next/server":{NextResponse:Response},
 "@/lib/supabase/server":{supabaseServer:()=>db}
})[id]);
async function get(q){
 const response=await api.GET({nextUrl:new URL("https://example.org/?q="+encodeURIComponent(q))});
 assert.equal(response.headers.get("cache-control"),"no-store");
 return (await response.json()).photo;
}
(async()=>{
 const exact="Exemple 500 mg comprimé";
 assert.equal((await get(exact)).url,initial.photo_url);
 assert.equal((await get(initial.code_barre)).url,initial.photo_url);
 for(const mismatch of ["Exemple","Exemple 250 mg comprimé","Exemple 500 mg gélule","ref"+initial.code_barre])
   assert.equal(await get(mismatch),null);
 rows=[initial,initial];
 assert.equal(await get(initial.code_barre),null);
 for(const patch of [{photo_source_url:"http://example.org"},{photo_licence:" "},{photo_verifiee_le:"2099-01-01"}]){
   rows=[{...initial,...patch}];
   assert.equal(await get(exact),null);
   assert.equal(await get(initial.code_barre),null);
 }
 console.log("13 photo presentation checks passed");
})().catch(e=>{console.error(e);process.exitCode=1});
