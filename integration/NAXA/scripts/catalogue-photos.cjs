// One photo per exact presentation. No writes unless --publish is passed.
const fs=require("node:fs");
const path=require("node:path");
const {createHash}=require("node:crypto");
const sharp=require("sharp");
const fields="id,nom,dosage,forme,code_barre,photo_path,photo_verifiee_le";
const blocked=/cima\.aemps\.es|commons\.wikimedia\.org|openproductsfacts\.org|openfoodfacts\.org|dailymed\.nlm\.nih\.gov/i;
function target(item,row) {
  if(!row || !/^[0-9a-f]{8}(?:-[0-9a-f]{4}){3}-[0-9a-f]{12}$/i.test(item.id) ||
     !["id","nom","forme","dosage"].every(k=>typeof item[k]==="string" && item[k].trim() &&
        !/confirmer|inconnue?|préciser/i.test(item[k]) && row[k]===item[k])) throw Error("Présentation non identifiée");
  if(row.photo_path || row.photo_verifiee_le) throw Error("Photographie existante");
  if((row.code_barre||null)!==(item.code_barre||null)) throw Error("Code-barres différent");
  const url=new URL(item.source);
  if(url.protocol!=="https:"||url.username||url.password||blocked.test(url.href)||!item.licence?.trim()||
    !item.reviewer?.trim()||item.rightsConfirmed!==true||item.presentationConfirmed!==true)
    throw Error("Provenance, droits ou contrôle visuel manquants");
}
async function prepare(item,row,dir) {
  target(item,row);
  if(path.basename(item.file)!==item.file) throw Error("Nom de fichier attendu");
  const file=path.join(dir,item.file);
  const stat=fs.lstatSync(file);
  if(!stat.isFile()||stat.size>10000000) throw Error("Fichier non valide");
  const bytes=fs.readFileSync(file);
  const hash=createHash("sha256").update(bytes).digest("hex");
  if(hash!==item.sha256) throw Error("La photo diffère du fichier contrôlé");
  const photo=sharp(bytes,{limitInputPixels:25000000});
  const info=await photo.metadata();
  if(!["jpeg","png","webp"].includes(info.format)||Math.min(info.width,info.height)<240)
    throw Error("Photo insuffisante");
  const body=await photo.rotate().resize(1200,1200,{fit:"inside",withoutEnlargement:true}).webp({quality:88}).toBuffer();
  return {body,key:"verified/"+row.id+"/"+hash+".webp"};
}
async function run(file,publish) {
  const {createClient}=require("@supabase/supabase-js");
  const url=process.env.NEXT_PUBLIC_SUPABASE_URL;
  const manifest=JSON.parse(fs.readFileSync(file,"utf8"));
  if(!url||manifest.project!==new URL(url).hostname||!manifest.items?.length) throw Error("Vérifier le projet et le manifeste");
  const db=createClient(url,publish?process.env.SUPABASE_SECRET_KEY:process.env.NEXT_PUBLIC_SUPABASE_ANON_KEY,
    {auth:{persistSession:false,autoRefreshToken:false}});
  const seen=new Set();
  const entries=[];
  for(const item of manifest.items) {
    if(seen.has(item.sha256)||seen.has(item.id)) throw Error("Photo ou référence en double");
    seen.add(item.id);seen.add(item.sha256);
    const {data,error}=await db.from("produits").select(fields).eq("id",item.id).single();
    if(error) throw error;
    entries.push({...await prepare(item,data,path.dirname(file)),item});
  }
  if(!publish) return console.log(entries.length,"photo(s) contrôlée(s), aucune écriture");
  for(const {body,key,item} of entries) {
    const bucket=db.storage.from("medicaments");
    const uploaded=await bucket.upload(key,body,{contentType:"image/webp",upsert:false});
    if(uploaded.error) throw uploaded.error;
    const update=db.from("produits").update({photo_path:key,photo_source_url:item.source,photo_licence:item.licence,
      photo_verifiee_le:new Date().toISOString(),photo_url:bucket.getPublicUrl(key).data.publicUrl})
      .eq("id",item.id).eq("nom",item.nom).eq("forme",item.forme).eq("dosage",item.dosage)
      .is("photo_path",null).is("photo_verifiee_le",null);
    const result=await (item.code_barre?update.eq("code_barre",item.code_barre):update.is("code_barre",null)).select("id");
    if(result.error) throw result.error;
    if(result.data.length!==1) { await bucket.remove([key]); throw Error("Référence modifiée depuis le contrôle"); }
    console.log(item.id,"photo publiée");
  }
}
module.exports={target,prepare};
if(require.main===module) run(process.argv[2],process.argv[3]==="--publish").catch(e=>{console.error(e.message);process.exitCode=1;});
