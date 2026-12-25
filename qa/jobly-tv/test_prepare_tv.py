import base64
import json
from pathlib import Path
import tempfile
import unittest
from prepare_tv import prepare, HISTORICAL

REF='x'*20
URL='https://'+REF+'.supabase.co'
KEY='sb_publishable_'+'x'*24

def fake(role='anon',ref=REF,exp=4102444800):
    body=base64.urlsafe_b64encode(json.dumps(dict(ref=ref,role=role,exp=exp)).encode()).decode().rstrip('=')
    return 'sample.'+body+'.unverified'

class Staging(unittest.TestCase):
    def setUp(self):
        tmp=tempfile.TemporaryDirectory()
        self.addCleanup(tmp.cleanup)
        self.config=Path(tmp.name)/'config.mjs'
        self.env=Path(tmp.name)/'env'
        self.env.touch()
        self.config.write_text('export const endpoint="",key="",vapidPublicKey="preserved"')
    def test_two_clients(self):
        for key in (KEY,fake()):
            self.config.write_text('export const endpoint="",key="",vapidPublicKey="preserved"')
            self.env.write_text('')
            prepare(REF,URL,key,self.config,self.env)
            self.assertIn('endpoint="'+URL+'",key="'+key+'",vapidPublicKey="preserved"',self.config.read_text())
            self.assertEqual(self.env.read_text(),f'TV_URL={URL}\nTV_PUBLIC_KEY={key}\n')
    def refuse(self,ref=REF,url=URL,key=KEY):
        before=self.config.read_text()
        with self.assertRaises(ValueError):
            prepare(ref,url,key,self.config,self.env)
        self.assertEqual(self.config.read_text(),before)
        self.assertEqual(self.env.read_text(),'')
    def test_urls(self):
        for ref in HISTORICAL:
            self.refuse(ref,'https://'+ref+'.supabase.co')
        for url in ('',URL+'/path',URL+'@other.invalid',URL+'#fragment',URL.replace('https','http')):
            self.refuse(url=url)
    def test_keys(self):
        for key in ('','invalid',KEY+'\nSIDE_EFFECT=1',fake(role='service_role'),fake(ref='other'),fake(exp=0)):
            self.refuse(key=key)
    def test_never_replace_config(self):
        self.config.write_text('export const endpoint="https://original.invalid",key="original",vapidPublicKey=""')
        self.refuse()
