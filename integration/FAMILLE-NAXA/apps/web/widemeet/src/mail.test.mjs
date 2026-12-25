import test from 'node:test';
import assert from 'node:assert/strict';
import {pack,unpack,readPage,verifyLetter} from './mail.mjs';
const letter={subject:'Invitation',file:'',body:'Ligne 1\nLigne 2\n\n—\nMarie'};
const raw=pack(letter);
const row={id:'m1',body:raw,sender_id:'a',recipient_id:'b'};
test('Android wire format and untrusted text',()=>{
  assert.equal(raw,'[WideMeet Mail/1]\nInvitation\n\nLigne 1\nLigne 2\n\n—\nMarie');
  assert.deepEqual(unpack(raw),letter);
  for(const invalid of ['normal',raw+'\n',raw.replace('Invitation','\u202eFaux'),raw.replace('Invitation\n','Invitation\n../id'),raw+'a'.repeat(2000)])assert.equal(unpack(invalid),null);
});
test('same membership pair only, no forged sender in body or duplicates',()=>{
  assert.equal(readPage([row],'b','a')[0].outgoing,false);
  assert.throws(()=>readPage([row],'c','a'));
  assert.throws(()=>readPage([row,row],'a','b'));
  assert.deepEqual(readPage([{...row,body:'chat'}],'a','b'),[]);
});
test('read-after-write matches id, direction, reply and body',async()=>{
  const cmd={message_id:'m1',body:raw};
  const read=async()=>readPage([row],'a','b');
  assert.equal((await verifyLetter(read,cmd)).id,'m1');
  await assert.rejects(verifyLetter(read,{...cmd,body:raw+'x'}));
  await assert.rejects(verifyLetter(read,{...cmd,reply_to:'r'}));
  await assert.rejects(verifyLetter(async()=>readPage([row],'b','a'),cmd));
});
