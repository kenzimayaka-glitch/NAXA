import {test} from 'node:test'
import assert from 'node:assert/strict'
import {openRoomQrLab} from '../../integration/FAMILLE-NAXA/apps/web/naxa-hotel/server/room-qr-lab.mjs'
import {mkdtempSync,rmSync} from 'node:fs'
import {join} from 'node:path'
import {tmpdir} from 'node:os'
import {DatabaseSync} from 'node:sqlite'
test('same hotel, two rooms, competing QR changes, stale catalogue discarded on revocation',t=>{
 const dir=mkdtempSync(join(tmpdir(),'hotel-qr-')),filename=join(dir,'rooms.db')
 const id=n=>'00000000-0000-4000-8000-'+String(n).padStart(12,'0')
 const hotel={organizationId:id(1),siteId:id(2),portalEnabled:true,internalCategories:['meal'],publicName:'North'}
 const actor={...hotel,id:id(3),verified:true,role:'manager'}
 const command=(room,ev,expectedVersion=0,action='rotate')=>({actor,room:{...hotel,id:id(room),status:'active'},event:{action,id:id(ev),expectedVersion,expiresAt:90}})
 let time=10,edit=()=>({})
 const resolveCatalogue=({roomId})=>({hotel,roomId,internal:[{organizationId:id(1),siteId:id(2),offerId:'food',category:'meal',title:'Breakfast',published:true,availability:'unconfirmed',updatedAt:1,guestName:'private'}],external:[],...edit()})
 const open=()=>openRoomQrLab({filename,clock:()=>time,resolveCatalogue})
 let desk=open(),other=open()
 t.after(()=>{desk.close();other.close();rmSync(dir,{recursive:true,force:true})})
 const a=desk.change(command(4,6)),b=other.change(command(5,7))
 assert.equal(a.status,'committed');assert.equal(b.status,'committed')
 assert.equal(other.change(command(4,8)).reason,'VERSION')
 assert.equal(other.change({...command(4,10,1),actor:{...actor,siteId:id(22)}}).reason,'SCOPE_OR_POLICY')
 edit=()=>{throw Error('offline')}
 assert.equal(desk.resolvePublic(a.token).reason,'CATALOGUE_UNAVAILABLE')
 for(const value of [{token:b.token},{roomId:id(5)},{hotel:{...hotel,siteId:id(25)}}]){
  edit=()=>value
  assert.equal(desk.resolvePublic(a.token).reason,'UNKNOWN_PORTAL')
 }
 edit=()=>{assert.equal(other.change(command(4,9,1,'revoke')).status,'committed');return {}}
 assert.equal(desk.resolvePublic(a.token).reason,'UNKNOWN_PORTAL')
 edit=()=>({});desk.close();desk=open()
 assert.equal(desk.resolvePublic(a.token).status,'denied')
 const portal=desk.resolvePublic(b.token)
 assert.equal(portal.status,'public_catalogue')
 assert.equal(portal.entries.length,4);assert(!JSON.stringify(portal).includes('private'))
 time=90;assert.equal(desk.resolvePublic(b.token).status,'denied')
 assert.equal(desk.change(command(4,9,1,'revoke')).reason,'REPLAY')
 const sql=new DatabaseSync(filename,{readOnly:true})
 try{assert.deepEqual(sql.prepare('SELECT version,status FROM qr ORDER BY room').all().map(Object.values),[[2,'revoked'],[1,'active']])
 assert.equal(sql.prepare('SELECT count(*) n FROM qr_audit').get().n,3)}finally{sql.close()}
})
