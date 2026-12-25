import {pathToFileURL} from 'node:url'
export async function deliver(db,push){
 const {rows}=await db.query('select tv_internal.next_release() as task')
 const job=rows[0]?.task
 if(!job)return false
 const params=[job.device,job.code,job.lease]
 try{
  const {version,size,locale,notes}=job.notice
  const compact=Object.fromEntries(['new','improved','fixed'].map(k=>[k,Array.from(notes[k]).slice(0,180).join('')]))
  await push(job.subscription,JSON.stringify({version:version.slice(0,60),size,locale,notes:compact}),{TTL:3600,timeout:10000})
  await db.query('update tv_internal.release_delivery set sent_at=now() where device=$1 and version_code=$2 and lease=$3',params)
 }catch(error){
  if([404,410].includes(error.statusCode)){
   await db.query('delete from tv_internal.web_devices d using tv_internal.release_delivery q where d.id=q.device and q.device=$1 and q.version_code=$2 and q.lease=$3',params)
  }else console.warn('Delivery deferred',error.statusCode||'transport')
 }
 return true
}
if(process.argv[1]&&import.meta.url===pathToFileURL(process.argv[1]).href){
 const {default:pg}=await import('pg')
 const {default:webpush}=await import('web-push')
 const env=process.env
 if(!env.TV_DATABASE_URL)throw Error('TV_DATABASE_URL required')
 webpush.setVapidDetails(env.TV_CONTACT,env.TV_VAPID_PUBLIC,env.TV_VAPID_PRIVATE)
 const db=new pg.Client({connectionString:env.TV_DATABASE_URL})
 await db.connect()
 try{for(let n=0;n<100;n++)if(!await deliver(db,webpush.sendNotification.bind(webpush)))break}
 finally{await db.end()}
}