const assert=require("node:assert/strict");
const {prepare,target}=require("./catalogue-photos.cjs");
const file="photo_1.jpg", dir="public/catalogues";
const row={id:"00000000-0000-4000-8000-000000000001",nom:"Test",dosage:"Test",forme:"Test"};
const item={...row,file,licence:"Fixture",reviewer:"Test",source:"https://example.org/fixture",rightsConfirmed:true,presentationConfirmed:true,
 sha256:require("node:crypto").createHash("sha256").update(require("node:fs").readFileSync(dir+"/"+file)).digest("hex")};
(async()=>{
 for(const patch of [{licence:""},{dosage:"Autre"},{code_barre:"1"},{presentationConfirmed:false},{source:"http://example.org"}])
    assert.throws(()=>target({...item,...patch},row));
 assert.throws(()=>target(item,{...row,photo_path:"old"}));
 await assert.rejects(prepare({...item,sha256:"0"},row,dir));
 const image=await prepare(item,row,dir);
 assert.ok(image.body.length>0&&image.key.endsWith(".webp"));
 console.log("Photos OK, no writes");
})().catch(e=>{console.error(e.message);process.exitCode=1});
