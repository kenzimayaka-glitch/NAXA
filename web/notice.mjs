import {endpoint,key} from './config.mjs'
export async function notice(root,session,lang){
 const response=await fetch(endpoint+'/rest/v1/tv_releases?order=version_code.desc&limit=1',{cache:'no-store',headers:{apikey:key,Authorization:'Bearer '+session.access_token}})
 if(!response.ok)return
 const [release]=await response.json()
 if(!release||!root.isConnected||!release.apk_url.startsWith('https://'))return
 const t=(...values)=>values[lang]
 const notes=release.notes[['fr','en','ar'][lang]]
 const details=document.createElement('details')
 const add=(tag,text)=>{const el=document.createElement(tag);el.textContent=text;details.append(el);return el}
 add('summary','NAXA TV Android · '+release.version_name+' · '+release.apk_bytes+t(' octets',' bytes',' بايت'))
 for(const [name,description] of [[t('Nouveautés','New','جديد'),notes.new],[t('Améliorations','Improvements','تحسينات'),notes.improved],[t('Corrections','Fixes','إصلاحات'),notes.fixed]])add('p',name+' — '+description)
 const later=add('button',t('Plus tard','Later','لاحقاً'))
 later.onclick=()=>details.remove()
 const get=add('button',t('Télécharger','Download','تنزيل'))
 get.onclick=async()=>{
  get.disabled=true
  try{
   const result=await fetch(release.apk_url,{cache:'no-store',redirect:'error',credentials:'omit'})
   if(!result.ok)throw Error()
   const blob=await result.blob()
   if(blob.size!==release.apk_bytes)throw Error()
   const hash=await crypto.subtle.digest('SHA-256',await blob.arrayBuffer())
   if(Array.from(new Uint8Array(hash),n=>n.toString(16).padStart(2,'0')).join('')!==release.sha256)throw Error()
   if(!details.isConnected)return
   const link=document.createElement('a')
   link.download='NAXA-TV-'+Number(release.version_code)+'.apk'
   link.href=URL.createObjectURL(blob)
   link.click()
   setTimeout(()=>URL.revokeObjectURL(link.href),30000)
  }catch{add('p',t('Téléchargement refusé','Download refused','تعذر التنزيل'))}
  finally{get.disabled=false}
 }
 root.replaceChildren(details)
}