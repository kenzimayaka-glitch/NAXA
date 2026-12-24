// Offline packaging only. No deploy, no inspection of runtime secrets.
import {readFileSync,writeFileSync} from "node:fs";
import {pathToFileURL} from "node:url";
export const PAGES="https://naxa-zipple.pages.dev";
export const WORKER="https://naxa-zipple-workers.naxa-home.workers.dev";
export const FLAG="ZIPPLE_WORKER_ORIGIN_ENABLED";
export const baselines={
 "zipple-n1":{version:46,bundle:"13d4444b1fc4b7edef68b0baab18451f85e0aa1b68e060f79407885221756683"},
 "zipple-business":{version:6,bundle:"7727c2d0d21bebf1ea8f7b614af2760281ecdaf41d496284b0ffebc243caace3"}
};
const n1="const origins=env(\"ZIPPLE_ALLOWED_ORIGINS\").split(\",\").map(s=>s.trim()).filter(Boolean);";
const business='Deno.serve(createBusinessGateway({rpc,origins:["https://naxa-zipple.pages.dev"],allowGuestOpen:true}));';
function add(source,anchor,build){
 if(source.split(anchor).length!==2||source.includes(FLAG))throw Error("ZIPPLE unexpected entrypoint; review live version before repackaging");
 return source.replace(anchor,build);
}
export function packageOriginPatch({slug,version,bundle,source}){
 if(baselines[slug]?.version!==version||baselines[slug]?.bundle!==bundle)throw Error("ZIPPLE live metadata mismatch");
 const expression='env("'+FLAG+'")==="true"';
 const append='if('+expression+'&&!origins.includes("'+WORKER+'"))origins.push("'+WORKER+'");';
 if(slug==="zipple-n1"){
  if(!source.includes('const ownerOnboarding=origins.includes("'+PAGES+'")&&env("ZIPPLE_OWNER_ONBOARDING_EMERGENCY_STOP")!=="true";')) throw Error("ZIPPLE N1 onboarding guard changed");
  return add(source,n1,anchor=>anchor+"\n"+append);
 }
 return add(source,business,()=>['const origins=["'+PAGES+'"];',append,'Deno.serve(createBusinessGateway({rpc,origins,allowGuestOpen:true}));'].join("\n"));
}
if(process.argv[1]&&import.meta.url===pathToFileURL(process.argv[1]).href){
 const [slug,version,bundle,input,output]=process.argv.slice(2);
 if(!input||!output||input===output)throw Error("Usage: slug version bundle-sha original-index candidate-index");
 writeFileSync(output,packageOriginPatch({slug,version:Number(version),bundle,source:readFileSync(input,"utf8")}),{flag:"wx"});
}
