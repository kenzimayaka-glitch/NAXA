// The application talks only to this disposable HTTPS fixture. Only the FCM
// transport uses an external service. Never persist or print a registration token.
import {createServer} from 'node:https'
import {readFileSync} from 'node:fs'
import {randomUUID, randomBytes} from 'node:crypto'
import {FIREBASE_PROJECT_ID as project, validPushToken, sendPush} from '../../packages/widemeet-domain/push-delivery.mjs'

const access=process.env.WM_SHORT_ACCESS
delete process.env.WM_SHORT_ACCESS
if(project!=='naxameet'||!access) throw Error('FCM_OAUTH_MISSING')
const member=randomUUID(), workspace=randomUUID(), device=randomUUID()
const auth=randomBytes(32).toString('hex')
const notice=randomUUID(), other=randomUUID()
const room={id:randomUUID(),title:'Salle autorisée WideMeet',status:'scheduled',revision:5,hostId:member,response:'accepted'}
const decoy={...room,id:randomUUID(),title:'Autre salle WideMeet'}
let registration=null, sent=false, accepted=false, revoked=false, reads=0, opened=false
const root=process.env.RUNNER_TEMP
const server=createServer({
  cert:readFileSync(root+'/wm-fcm.crt'),key:readFileSync(root+'/wm-fcm.key')
},async (req,res)=>{
  const reply=(code,payload={})=>{
    res.writeHead(code,{'Content-Type':'application/json','Cache-Control':'no-store'})
    res.end(JSON.stringify(payload))
  }
  try {
    if(req.method!=='POST')return reply(405)
    let raw=''
    for await (const chunk of req) {
      raw+=chunk.toString()
      if(raw.length>8192)return reply(413)
    }
    const p=JSON.parse(raw)
    if(p.app_id!=='WIDEMEET')return reply(400)
    if(req.url==='/widemeet-auth/login'){
      if(p.platform!=='android'||p.identifier!=='WM-QAONLY01'||p.password!=='DisposableTestOnly')return reply(401)
      const now=Date.now()
      return reply(200,{app_id:'WIDEMEET',member_id:member,device_id:device,access_token:auth,
        refresh_token:randomBytes(32).toString('hex'),expires_at:now+900000,server_now:now,
        require_password_change:false,active_workspace_id:workspace,
        workspaces:[{id:workspace,kind:'enterprise',name:'Espace de recette',role:'promoteur',enabled:true}]})
    }
    if(req.url==='/dispatch'){
      // A single message to the token previously registered in the UI.
      if(sent||!registration||revoked||registration!==p.token)return reply(409)
      sent=true
      const result=await sendPush({project,access,token:registration,id:notice})
      if(result.status!=='accepted'){
        console.log(result.status==='rejected'?'FCM_MESSAGE_REJECTED':'FCM_MESSAGE_UNCONFIRMED')
        return reply(502)
      }
      accepted=true
      console.log('FCM_MESSAGE_ACCEPTED')
      return reply(200,{id:notice})
    }
    if(req.headers.authorization!=='Bearer '+auth)return reply(401)
    if(req.url==='/widemeet-auth/identity')return reply(200,{
      display_name:'Recette',locale:'fr',role:'promoteur',workspace_kind:'enterprise',onboarding_step:5
    })
    if(req.url==='/widemeet-auth/push'){
      if(p.action==='register'&&p.platform==='android'&&validPushToken(p.token)&&!revoked){
        if(registration&&registration!==p.token)return reply(409)
        registration=p.token
        return reply(200,{enabled:true})
      }
      if(p.action==='status')return reply(200,{enabled:!!registration})
      if(p.action==='revoke'){
        registration=null
        revoked=true
        if(opened)console.log('WM_FIXTURE_REVOKED')
        return reply(200,{revoked:true})
      }
      return reply(400)
    }
    if(!accepted||revoked)return reply(403)
    if(req.url==='/widemeet-room/notices'){
      reads++
      const item=(k,ref)=>({k,ref,kind:'meeting_reminder',title:'Rappel',read_at:null})
      return reply(200,{items:[item(other,decoy.id),item(notice,room.id)]})
    }
    if(req.url==='/widemeet-room/list')return reply(200,[decoy,room])
    if(req.url==='/widemeet-room/contacts')return reply(200,[])
    if(req.url==='/widemeet-room/read'){
      if(p.room_id!==room.id||reads<2)return reply(403)
      if(!opened)console.log('WM_FIXTURE_MATCHED_ROOM')
      opened=true
      return reply(200,room)
    }
    return reply(404)
  }catch{return reply(500)}
})
server.listen(18283,'127.0.0.1',()=>console.log('WM_FIXTURE_READY'))
setTimeout(()=>server.close(()=>process.exit(1)),890000).unref()
