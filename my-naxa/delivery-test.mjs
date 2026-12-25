import pg from 'pg'
import webpush from 'web-push'
import assert from 'node:assert/strict'
import {randomBytes} from 'node:crypto'
import {deliver} from './dispatch.mjs'
const client=new pg.Client()
await client.connect()
try{
 const keys=webpush.generateVAPIDKeys()
 webpush.setVapidDetails('mailto:ci@example.org',keys.publicKey,keys.privateKey)
 const sub={endpoint:'https://updates.push.services.mozilla.com/wpush/v2/fixture',keys:{
  p256dh:webpush.generateVAPIDKeys().publicKey,auth:randomBytes(16).toString('base64url')
 }}
 await client.query("set app.viewer='00000000-0000-4000-8000-000000000001'")
 await client.query("select tv_subscribe($1,'ar',true)",[sub])
 const publish=code=>client.query("insert into tv_releases select $1::integer,$1::integer::text,apk_bytes,repeat('c',64),'https://example.org',notes,now(),null from tv_releases where version_code=1",[code])
 await publish(4)
 let calls=0
 const transport=async(subscription,data,options)=>{
  const req=webpush.generateRequestDetails(subscription,data,options)
  assert.equal(req.endpoint,sub.endpoint)
  assert.ok(req.body.length>0)
  assert.equal(JSON.parse(data).locale,'ar')
  calls++
 }
 assert.equal(await deliver(client,transport),true)
 assert.equal(calls,1)
 assert.equal(await deliver(client,transport),false)
 await publish(5)
 const proxy={async query(sql,params){
  const result=await client.query(sql,params)
  if(sql.includes('next_release()'))await client.query("update tv_releases set withdrawn_at=now() where version_code=5")
  return result
 }}
 assert.equal(await deliver(proxy,transport),true)
 assert.equal(calls,1)
 await publish(6)
 await deliver(client,async()=>{throw {statusCode:410}})
 assert.equal((await client.query("select count(*)::int n from tv_internal.web_devices")).rows[0].n,0)
}finally{await client.end()}