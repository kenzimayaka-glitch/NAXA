import {test} from 'node:test'
import assert from 'node:assert/strict'
import {select} from '../web/catalog.mjs'
const item={kind:'tv',url:'https://example.org',name:'Douala',valid_until:'2030-01-01T00:00:00Z'}
test('Recherche',()=>assert.deepEqual(select([item],'tv',' DOU ',0),[item]))
test('Expiration',()=>assert.equal(select([item],'','',Date.parse(item.valid_until)).length,0))
test('Radio',()=>assert.equal(select([item],'radio','',0).length,0))
test('HTTPS',()=>assert.equal(select([{...item,url:'http://example.org'}],'','',0).length,0))