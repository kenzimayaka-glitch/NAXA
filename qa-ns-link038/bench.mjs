import {forSession} from './policy.mjs'
import {verify} from './activation.mts'
import pg from 'pg'
import http from 'node:http'
import {randomUUID as id} from 'node:crypto'
import fs from 'node:fs'
import {cards} from './gateway.mjs'
if(process.env.GITHUB_REPOSITORY!=='kenzimayaka-glitch/NAXA'||!process.env.RUNNER_TEMP||process.env.PGHOST!==process.env.RUNNER_TEMP)throw Error('isolated CI only')
const pool=new pg.Pool({host:process.env.PGHOST,database:'services_card_lab'})
const org=id(),site=id(),program=id(),actor=id(),a=id(),b=id(),other=id(),denied=id()
const {principal,connected_card_programs}=forSession(
 {app_code:'naxa-services',valid:true,require_password_change:false,
 account:{member_id:actor,organization_id:org,active_site_ids:[site],role_code:'promoter'}},
 {organization_id:org,state:'active',paid_access:true,card_entitlement:true},
 [{org,site,program,code:'points',enabled:true}])
const grants=new Map([[a,principal],[b,principal],[other,{...principal,role:'viewer'}],[denied,{...principal,planAllowed:false}]])
const sql=(s,p)=>pool.query(s,p)
await sql('insert into public.ns_loyalty_programs values($1,$2,true)',[program,org])
await sql("insert into card_qa.invite(org,site,program,brand,location,label,metric,unit_xaf,target,days,revision,benefit) values($1,$2,$3,'Atelier test','Centre','Points','points',1000,1,0,2,'Retouche')",[org,site,program])
const sources=[]
for(let i=0;i<8;i++){
 const src=id()
 sources.push(src)
 await sql("insert into public.ns_sales values($1,$2,$3,null,1000,'posted')",[src,org,site])
 if(i!==7)await sql("insert into public.ns_payments values(gen_random_uuid(),$1,$2,$3,null,1000,'confirmed',now())",[org,site,src])
}
const orders=[id(),id()]
for(const key of orders){
 await sql("insert into public.ns_pressing_orders values($1,$2,$3,null,1000,'picked_up')",[key,org,site])
 await sql("insert into public.ns_payments values(gen_random_uuid(),$1,$2,null,$3,1000,'confirmed',now())",[org,site,key])
}
const routes={'/card/':['index.html','text/html'],'/card/card.css':['card.css','text/css'],'/card/card.js':['card.js','text/javascript']}
let gateway
const server=http.createServer((req,res)=>{
 if(req.url==='/fixture/issue'||req.url==='/fixture/activation')return verify(req,res)
 if(req.url==='/api/services/card')return gateway(req,res)
 if(!Object.hasOwn(routes,req.url)){res.writeHead(404);return res.end()}
 const [file,mime]=routes[req.url]
 res.writeHead(200,{'content-type':mime+'; charset=utf-8','x-frame-options':'DENY','cache-control':'no-store'})
 res.end(fs.readFileSync(file))
})
server.listen(0,'127.0.0.1',()=>{
 const origin='http://127.0.0.1:'+server.address().port
 gateway=cards({pool,origin,authorize:async h=>h?.startsWith('Bearer ')?grants.get(h.slice(7)):null})
 fs.writeFileSync(process.env.RUNNER_TEMP+'/bridge.json',JSON.stringify({origin,org,site,program,actor,a,b,denied,other,sources,orders,connected_card_programs}),{mode:0o600})
})