import {test} from 'node:test';
import assert from 'node:assert/strict';
import {onRequest} from '../functions/api/session.js';

const origin = 'https://shop.example';
const server = {
  KIOSKO_WEB_ORIGIN: origin,
  KIOSKO_SUPABASE_URL: 'https://idupfjbkwjcavyisxteo.supabase.co',
  KIOSKO_PUBLISHABLE_KEY: 'sb_publishable_fixture'
};
const client = {
  KIOSKO_WEB_ORIGIN: origin,
  VITE_KIOSKO_RPC_ORIGIN: server.KIOSKO_SUPABASE_URL,
  VITE_KIOSKO_PUBLISHABLE_KEY: server.KIOSKO_PUBLISHABLE_KEY
};
const status = async (env, host=origin) =>
  (await onRequest({env,request:new Request(host+'/api/session')})).status;

test('a session without a cookie stays anonymous on both supported configurations',async()=>{
  assert.equal(await status(server),401);
  assert.equal(await status(client),401);
});
test('the request host cannot set the trusted application origin',async()=>{
  assert.equal(await status({...client,KIOSKO_WEB_ORIGIN:undefined}),503);
  assert.equal(await status(server,'https://other.example'),403);
});
test('conflicting projects and privileged keys fail closed',async()=>{
  assert.equal(await status({...server,VITE_KIOSKO_RPC_ORIGIN:'https://other.example'}),503);
  assert.equal(await status({...server,KIOSKO_SUPABASE_URL:'https://other.example'}),503);
  assert.equal(await status({...client,VITE_KIOSKO_PUBLISHABLE_KEY:'invalid'}),503);
});
