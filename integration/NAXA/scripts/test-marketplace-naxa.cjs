// Run with node scripts/test-marketplace-naxa.cjs from the repository root.
const ts = require("typescript");
const fs = require("node:fs");
const assert = require("node:assert/strict");
const { NextRequest } = require("next/server");

function load(path, imports) {
  const code = ts.transpileModule(fs.readFileSync(path,"utf8"), {
    compilerOptions: { module:ts.ModuleKind.CommonJS, target:ts.ScriptTarget.ES2022 }
  }).outputText;
  const api = {};
  new Function("exports","require",code)(api, id => imports[id] ?? require(id));
  return api;
}
const id = "00000000-0000-4000-8000-000000000001";
const product = {id,nom:"Produit A",dosage:"A",indications:"Notice",photo_path:"test.jpg",photo_source_url:"https://example.org/verified",photo_licence:"OK",photo_verifiee_le:"2026-01-01"};
const rows = {
  produits:[product,{...product,id:"second",dosage:"B",photo_licence:null}],
  medicaments_referentiel_sources:[{cis:"reference",nom:"Produit B"}],
  stocks:[{produit_id:id,pharmacie_id:"partner",pharmacies:{nom:"Officine"}}],
  pharmacies:[]
};
const calls=[];
let ranked=false;
const db = {
  from(table) {
    assert.ok(table in rows);
    const query = new Proxy({}, { get(_,method) {
      if(method==="then") return resolve=>resolve({data:rows[table]});
      return (...args)=>{ calls.push([table,method,...args]); return query; };
    }});
    return query;
  },
  async rpc(name,args) {
    calls.push([name,args]);
    if(name==="naxa_top_medicaments") return {data:ranked?[{produit_id:id}]:[]};
    if(name==="marketplace_offre_stock_disponible") return {data:{quantite:15,prix:250}};
    assert.equal(name,"naxa_selection_medicament");
    return {error:null};
  },
  storage:{from:bucket=>({getPublicUrl:path=>({data:{publicUrl:bucket+"/"+path}})})}
};
const imports={"@/lib/pharmacies-gardes/published":{publishedDuty:async()=>[]},"@/lib/supabase/server":{supabaseAdmin:()=>db,supabasePublic:()=>db,supabaseServer:()=>db},
  "@/lib/medicaments/catalogue-pilote":load("src/lib/medicaments/catalogue-pilote.ts",{})};
const api=load("src/app/api/medicaments/recherche/route.ts",imports);
const duty=load("src/app/api/pharmacies/gardes/route.ts",imports);
const request=query=>new NextRequest("https://example.org/api/medicaments/recherche?"+query);
async function test() {
  const read=async q=>(await api.GET(request(q))).json();
  assert.deepEqual((await read("mode=catalogue&q=p")).results,[]);
  const {results}=await read("mode=catalogue&q=pr&partnerOffers=1");
  assert.ok(calls.some(c=>c[1]==="ilike" && c[2]==="nom" && c[3]==="pr%"));
  assert.deepEqual(results.map(x=>x.availability),["disponible","indisponible","non_verifiee"]);
  assert.equal(results[0].indications,"Notice");
  assert.equal(results[0].imageUrl,"medicaments/test.jpg");
  assert.equal(results[1].imageUrl,null);
  assert.equal(results[0].partnerOffers[0].maxQuantity,10);
  assert.equal((await read("mode=top")).ranked,false);
  ranked=true;
  assert.equal((await read("mode=top")).ranked,true);
  assert.ok(!calls.some(c=>c[0]==="naxa_selection_medicament"));
  const select=key=>api.POST(new NextRequest(request("").url,{method:"POST",body:new URLSearchParams({id:key})}));
  assert.equal((await select("bdpm-reference")).status,400);
  assert.equal((await select(id)).status,204);
  assert.deepEqual(calls.at(-1),["naxa_selection_medicament",{p_id:id}]);
  assert.equal((await (await duty.GET()).json()).ok,true);
  for(const [op,key] of [["eq","de_garde"],["lte","garde_debut"],["gt","garde_fin"],["gt","garde_verifiee_le"],["lte","garde_verifiee_le"],["not","garde_source_url"]])
    assert.ok(calls.some(c=>c[0]==="pharmacies" && c[1]===op && c[2]===key));
  console.log("Marketplace API OK");
}
test().catch(e=>{ console.error(e);process.exitCode=1; });
