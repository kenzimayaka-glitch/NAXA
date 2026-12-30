const calls=[]
window.fetch=async (url,opt)=>{
 if(url!='/api/services/card')throw Error()
 const b=JSON.parse(opt.body);calls.push(b)
 return Response.json({brand:"Test",program:"Demo",site:"Test",benefit:"Test",metric:"points",target:10,unit:1,revision:1,history:[],card:"abc",qr:"data:,",cumulative:0,available:0,used:0,review:0,pending:b.action==="preview"?"Q":null})
}
await import('./card.js')
const get=id=>document.getElementById(id)
const assert=x=>{if(!x)throw Error("check")}
for(let i=0;i<20&&get("approval").hidden;i++)await new Promise(r=>setTimeout(r,50))
for(const l of ["fr","en","ff","ar"]){
 get("lang").value=l;get("lang").onchange()
 assert(!get("approval").hidden&&document.documentElement.dir===(l==="ar"?"rtl":"ltr"))
 assert(get("receipt").offsetHeight>=48 && get("receipt").labels[0].textContent.length)
 assert(get("approval").scrollWidth<=get("approval").clientWidth+1)
}
assert(calls.length===1)
get("receipt").value="R1";get("amount").value="100"
await get("approve").onclick()
assert(calls[1].confirm && calls[1].request==="Q"&& calls[1].receipt==="R1"&&calls[1].amount==="100")
assert(!get("receipt").value&&!get("amount").value&&get("approval").hidden)
document.body.setAttribute("data-verdict","passed")
