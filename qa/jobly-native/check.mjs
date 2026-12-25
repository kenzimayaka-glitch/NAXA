import {randomUUID} from 'node:crypto'
import {createClient} from '@supabase/supabase-js'
let step='loopback'
const check=(ok,label)=>{step=label;if(!ok)throw Error('assertion');console.log('PASS',label)}
async function run(){
 const root='http://127.0.0.1:3100/api/v1/auth/'
 const api=process.env.NEXT_PUBLIC_SUPABASE_URL
 check(api==='http://127.0.0.1:54321','isolated auth')
 const opts={auth:{persistSession:false,autoRefreshToken:false,detectSessionInUrl:false}}
 const db=createClient(api,process.env.SUPABASE_SECRET_KEY,opts)
 const mobile=createClient(api,process.env.NEXT_PUBLIC_SUPABASE_ANON_KEY,opts)
 const login=(identity,password)=>fetch(root+'native-login',{method:'POST',headers:{'content-type':'application/json'},body:JSON.stringify({identity,password}),redirect:'error'})
 const restore=access=>fetch(root+'session',{headers:access?{authorization:'Bearer '+access}:{},redirect:'error'})
 const users=[]
 for(const username of ['patientalpha','patientbeta','pendinguser']){
   step='create '+username
   const email=username+'@example.com',password='Az!'+randomUUID()
   const {data:{user},error}=await db.auth.admin.createUser({email,password,email_confirm:true,app_metadata:{naxa_welcome_email_sent_at:new Date().toISOString()}})
   if(error||!user)throw Error('creation')
   const id=user.id
   const record={id,username,actif:true,role:'client',first_name:'Demo',last_name:'Runner',phone:'000000000',date_of_birth:'1990-01-01',age_verified:true,consent_accepted_at:username==='pendinguser'?null:new Date().toISOString()}
   const result=await db.from('profiles').insert(record)
   if(result.error)throw Error('profile')
   users.push({username,email,password,id})
 }
 const [a,b,c]=users
 const refused=await login(c.email,c.password)
 check(refused.status===401 && !(await refused.json()).access_token,'incomplete enrollment denied')
 const sessions=[]
 for(const [i,u] of [a,b].entries()){
   const r=await login(i?u.email:u.username,u.password)
   const data=await r.json()
   check(r.ok&&data.ok&&data.access_token&&data.refresh_token&&r.headers.get('cache-control')?.includes('no-store'),'native login '+i+' HTTP '+r.status)
   const current=await restore(data.access_token)
   const me=await current.json()
   check(current.ok&&me.user.id===u.id&&me.profile.activeWorkspace==='client'&&!me.profile.activePharmacyId,'own mobile profile '+i+' HTTP '+current.status)
   sessions.push(data)
 }
 const renewed=await mobile.auth.refreshSession({refresh_token:sessions[0].refresh_token})
 check(renewed.data.session&&renewed.data.user.id===a.id,'native token renewed')
 const token=renewed.data.session.access_token
 const id=randomUUID()
 const center=await db.from('exam_centers').insert({id,status:'active',reader:b.id})
 const assignment=await db.from('exam_staff_assignments').insert({center_id:id,user_id:a.id,role_key:'directeur',active_role:true,is_active:true})
 check(!center.error&&!assignment.error,'scoped assignments created')
 const hidden=await (await restore(token)).json()
 check(hidden.profile?.activeWorkspace==='client'&&hidden.profile.activeCenterId===null,'foreign examination centre invisible')
 const allow=await db.from('exam_centers').update({reader:a.id}).eq('id',id)
 const own=await (await restore(token)).json()
 check(!allow.error&&own.profile?.activeWorkspace==='medical_exams'&&own.profile.activeCenterId===id,'assignment and permission both required')
 const second=await (await restore(sessions[1].access_token)).json()
 check(second.user.id===b.id&&second.profile.activeWorkspace==='client','second user unaffected')
 const suspend=await db.from('profiles').update({actif:false}).eq('id',a.id)
 const closed=await restore(token)
 check(!suspend.error&&closed.status===403&&(await closed.json()).code==='PROFILE_INACTIVE','suspension effective during active session')
 check((await restore(sessions[1].access_token)).ok,'other session still valid')
}
run().catch(()=>{console.error('Failed step',step);process.exitCode=1})
