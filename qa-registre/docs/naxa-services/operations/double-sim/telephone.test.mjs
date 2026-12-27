import {test} from 'node:test';
import assert from 'node:assert/strict';
import {selectPhone, phoneTests} from './telephone.mjs';

const devices = 'List of devices attached\n';
for (const [state, rows] of [
  ['absent',''], ['non autorisé','fake unauthorized'], ['hors ligne','fake offline'],
  ['deux appareils','fake device\nother device'], ['émulateur','emulator-5554 device']
]) test('refus / '+state, () => assert.throws(() => selectPhone(devices + rows)));

for (const mode of ['ok','déjà installé','échec test','échec installation']) {
  test('ADB simulé / '+mode, () => {
    const removed = [];
    const target = 'cm.naxa.services.beneficiary.dualtest';
    const mock = (exe, args) => {
      assert.equal(exe,'adb');
      if (args[0] === 'devices') return devices + 'fake device';
      assert.deepEqual(args.slice(0,2),['-s','fake']);
      const command = args.slice(2).join(' ');
      if (command.includes('ro.kernel.qemu')) return '0';
      if (command.includes('version.sdk')) return '35';
      if (command.includes('list packages')) return mode === 'déjà installé' ? 'package:'+target : '';
      if (command === 'install -t app') return 'Success';
      if (command === 'install -t suite') return mode === 'échec installation' ? 'Failure' : 'Success';
      if (command.startsWith('shell am instrument')) return mode === 'échec test' ? 'FAILURES' : 'OK (2 tests)';
      if (command.startsWith('uninstall ')) { removed.push(args[3]); return 'Success'; }
      throw Error(command);
    };
    const execute = () => phoneTests(mock, () => ['app','suite']);
    if (mode === 'ok') assert.match(execute(),/réussis/);
    else assert.throws(execute);
    assert.deepEqual(removed, mode === 'déjà installé' ? [] :
      mode === 'échec installation' ? [target] : [target+'.test',target]);
  });
}
