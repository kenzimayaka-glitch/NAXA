import assert from 'node:assert/strict'
import {test, after} from 'node:test'
import {GET} from '../NAXA/src/app/api/health/route.ts'
import {isNaxaBackendReachable} from '../NAXA/src/lib/network-status.ts'

const api = process.env.NEXT_PUBLIC_SUPABASE_URL
assert.equal(api,'http://127.0.0.1:54321')
const send = globalThis.fetch
const url = 'http://127.0.0.1:4112/api/health'
const probe = () => GET(new Request(url + '?check=auth'))
globalThis.window = globalThis
Object.defineProperty(globalThis, 'navigator', {value: {onLine:true},configurable:true})
let count = 0
globalThis.fetch = async (input,init) => {
  if (input.startsWith('/')) {
    assert.equal(input, '/api/health?check=auth')
    assert.equal(init.cache,'no-store')
    return probe()
  }
  count++
  assert.equal(input,api + '/auth/v1/health')
  return send(input,init)
}
after(()=>{ globalThis.fetch=send })

test('worker liveness is independent from backend readiness',async()=>{
  const r=await GET(new Request(url))
  assert.deepEqual(await r.json(),{ok:true,service:'naxa'})
  assert.match(r.headers.get('cache-control'),/no-store/)
  assert.equal(count,0)
})
test('no network access when already offline', async()=>{
  navigator.onLine=false
  assert.equal(await isNaxaBackendReachable(),false)
  assert.equal(count,0)
  navigator.onLine=true
})
test('real local Auth is reachable through the handler',async()=>{
  assert.equal(await isNaxaBackendReachable(),true)
  assert.equal(count,1)
})
test('missing configuration and backend failure do not report online', async()=>{
  delete process.env.NEXT_PUBLIC_SUPABASE_URL
  const r=await probe()
  assert.equal(r.status,503)
  assert.match(r.headers.get('cache-control'),/no-store/)
  assert.equal(await isNaxaBackendReachable(),false)
  process.env.NEXT_PUBLIC_SUPABASE_URL=api
  const normal=globalThis.fetch
  for (const result of [()=>Response.json({version:'test'},{status:503}),()=>new Response('<html>login</html>'),()=>Response.json({}),()=>{throw Error('offline')}]) {
    globalThis.fetch=(path,init)=>path.startsWith('/')?normal(path,init):result()
    assert.equal(await isNaxaBackendReachable(),false)
  }
})
test('a captive portal or a simple liveness response is not readiness', async()=>{
  for (const response of [new Response('login'),Response.json({ok:true,service:'naxa'}),Response.json({ok:false,auth:true,service:'naxa'})]) {
    globalThis.fetch=async()=>response
    assert.equal(await isNaxaBackendReachable(),false)
  }
  globalThis.fetch=async(path,init)=>new Promise((_,reject)=>init.signal.addEventListener('abort',()=>reject(Error('aborted'))))
  assert.equal(await isNaxaBackendReachable(20),false)
})
