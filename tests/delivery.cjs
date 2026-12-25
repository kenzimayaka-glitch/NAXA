const https=require('node:https')
const assert=require('node:assert/strict')
const fs=require('node:fs')
const {randomBytes}=require('node:crypto')
const push=require('../my-naxa/node_modules/web-push')
const read=name=>fs.readFileSync(process.env.RUNNER_TEMP+'/'+name+'.pem')
async function test(){
 const {deliver}=await import('../my-naxa/dispatch.mjs')
 const key=push.generateVAPIDKeys()
 push.setVapidDetails('mailto:ci@example.org',key.publicKey,key.privateKey)
 const receipts=[]
 const statuses=[503,201,410]
 const server=https.createServer({key:read('key'),cert:read('cert')},async(req,res)=>{
  const chunks=[]
  for await(const chunk of req)chunks.push(chunk)
  receipts.push({method:req.method,headers:req.headers,body:Buffer.concat(chunks)})
  res.writeHead(statuses.shift()||500);res.end()
 })
 await new Promise(resolve=>server.listen(0,'127.0.0.1',resolve))
 try{
  const subscription={endpoint:'https://127.0.0.1:'+server.address().port+'/push',keys:{auth:randomBytes(16).toString('base64url'),p256dh:push.generateVAPIDKeys().publicKey}}
  const task={device:'a',code:4,lease:'b',subscription,notice:{version:'4',size:1728,locale:'fr',notes:{new:'Programme inédit',fixed:'Son',improved:'Guide'}}}
  const writes=[]
  const db={async query(sql){
   if(sql.startsWith('select'))return {rows:[{task,active:true}]}
   writes.push(sql.split(' ')[0])
  }}
  for(const expected of [[],['update'],['update','delete']]){
   await deliver(db,push.sendNotification.bind(push))
   assert.deepEqual(writes,expected)
  }
  assert.equal(receipts.length,3)
  for(const {headers,method,body} of receipts){
   assert.equal(method,'POST')
   assert.equal(headers.ttl,'3600')
   assert.equal(headers['content-encoding'],'aes128gcm')
   assert.ok(headers.authorization)
   assert.ok(body.length>0&&!body.includes('Programme inédit'))
  }
 }finally{server.close()}
}
test().catch(error=>{console.error(error);process.exitCode=1})
