import {createServer as tcp} from 'node:net'
import {execFile} from 'node:child_process'
import {promisify} from 'node:util'
const execute=promisify(execFile)
// Two distinct app sandboxes. Only the active phase is bridged. Credentials never enter the emulator.
async function native(who,method,invoke){
 const owner=who==='owner'
 const pkg=owner?'cm.naxa.loyable':'cm.naxa.naxaservices'
 const test=owner?'RelayOwnerTest':'RelayProviderTest'
 const relay=tcp(s=>{
   s.setTimeout(12500,()=>s.destroy())
   let buf=''
   s.on('error',()=>s.destroy())
   s.on('data',async b=>{
     buf+=b.toString('utf8')
     if(buf.length>32768)return s.destroy()
     if(!buf.includes('\n'))return
     s.pause()
     try{
       const {op,input}=JSON.parse(buf)
       assert((owner?['request','n6_maintenance_quote_list','n6_maintenance_quote_decide']:['missions','decide']).includes(op))
       const reply=await invoke(op,input)
       console.log('RELAY',method,op,reply===undefined?'lost':reply.denied?'denied':'returned')
       if(reply===undefined)return s.end()
       s.end(JSON.stringify(reply)+'\n')
     }catch(e){console.log('RELAY_ERROR',e.name);s.destroy()}
   })
 })
 await new Promise(resolve=>relay.listen(4198,'127.0.0.1',resolve))
 try{
   const {stdout}=await execute('adb',['shell','am','instrument','-w','-e','class',pkg+'.'+test+'#'+method,pkg+'.test/androidx.test.runner.AndroidJUnitRunner'],{timeout:90000})
   if(!/OK \(1 test\)/.test(stdout)){
     console.log(stdout.split('\n').filter(l=>/FAIL|Error|Exception|RelayOwnerTest|RelayProviderTest|Expected|assert|matching|node|Click/.test(l)).slice(0,18).map(l=>l.slice(0,180)).join('\n'))
     throw Error('INSTRUMENTATION_FAILED '+method)
   }
   console.log('PASS NATIVE',method)
 }finally{await new Promise(resolve=>relay.close(resolve))}
}
