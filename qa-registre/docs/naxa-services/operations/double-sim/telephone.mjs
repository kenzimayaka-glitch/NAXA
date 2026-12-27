// Run with Node 24 from the root of FAMILLE-NAXA. No access to phone messages.
import {execFileSync} from 'node:child_process';
import {existsSync, readdirSync} from 'node:fs';
import {join} from 'node:path';
import {pathToFileURL} from 'node:url';

const pkg = 'cm.naxa.services.beneficiary.dualtest';
const moduleDir = 'apps/android/naxa-services-beneficiary';
const runner = pkg + '.test/androidx.test.runner.AndroidJUnitRunner';

function run(cmd, args) {
  return execFileSync(cmd, args, {encoding: 'utf8', stdio: ['ignore', 'pipe', 'pipe']}).trim();
}

export function selectPhone(output) {
  const rows = output.split(/\r?\n/).filter(line => line.trim() && !line.startsWith('List of devices') && !line.startsWith('*'));
  if (rows.length !== 1) throw Error('Connecter un seul téléphone Android avec ADB.');
  const [serial, status] = rows[0].trim().split(/\s+/);
  if (status !== 'device' || serial.startsWith('emulator-')) throw Error('Téléphone physique non autorisé ou indisponible.');
  return serial;
}

function apk(directory) {
  const folder = join(moduleDir, 'build/outputs/apk', directory);
  const files = readdirSync(folder).filter(f => f.endsWith('.apk'));
  if (files.length !== 1) throw Error('Un seul APK de test est attendu.');
  return join(folder, files[0]);
}

export function phoneTests(exec = run, build = buildTests) {
  const serial = selectPhone(exec('adb', ['devices']));
  const adb = (...args) => exec('adb', ['-s', serial, ...args]);
  if (adb('shell','getprop','ro.kernel.qemu') === '1') throw Error('Un téléphone physique est requis.');
  const api = Number(adb('shell','getprop','ro.build.version.sdk'));
  if (!Number.isInteger(api) || api < 26) throw Error('Android 8 ou supérieur est requis.');
  const packages = adb('shell','pm','list','packages',pkg).split(/\r?\n/);
  if (packages.some(p => p === 'package:' + pkg || p === 'package:' + pkg + '.test'))
    throw Error('Une installation de test existe déjà. Aucun remplacement effectué.');
  const files = build();
  if (selectPhone(exec('adb', ['devices'])) !== serial) throw Error('Le téléphone a changé pendant la compilation.');
  const installed = [];
  try {
    for (const [id, file] of [[pkg, files[0]], [pkg+'.test', files[1]]]) {
      if (!adb('install','-t',file).endsWith('Success')) throw Error('Installation de test impossible.');
      installed.push(id);
    }
    const report = adb('shell','am','instrument','-w',runner);
    if (!/OK \(2 tests\)/.test(report) || /FAILURES|INSTRUMENTATION_FAILED/.test(report))
      throw Error('Tests instrumentés non validés.');
    return 'Tests isolés réussis sur Android API ' + api + '. Aucun SMS réel lu.';
  } finally {
    for (const id of installed.reverse()) {
      try { if (!adb('uninstall',id).endsWith('Success')) throw Error(); } catch { console.warn('Vérifier la désinstallation de ' + id); }
    }
  }
}

function buildTests() {
  if (!existsSync(moduleDir+'/src/dualTest/AndroidManifest.xml')) throw Error('Lancer depuis la racine du projet.');
  const windows = process.platform === 'win32';
  execFileSync(windows ? 'cmd.exe' : 'gradle',
    [...(windows ? ['/d','/c','gradle'] : []), '--no-daemon','-PnsDualSimTest=true',
      ':naxa-services-beneficiary:assembleDebug', ':naxa-services-beneficiary:assembleDebugAndroidTest'],
    {stdio:'inherit'});
  const files = [apk('debug'), apk('androidTest/debug')];
  const sdk = process.env.ANDROID_HOME || process.env.ANDROID_SDK_ROOT;
  if (!sdk) throw Error('Définir ANDROID_HOME pour contrôler les APK.');
  const tools = join(sdk, 'build-tools');
  const aapt = readdirSync(tools).sort().reverse().map(version =>
    join(tools, version, windows ? 'aapt.exe' : 'aapt')).find(file => existsSync(file));
  if (!aapt) throw Error('Android Build Tools absent.');
  for (const [index, file] of files.entries()) {
    const metadata = run(aapt, ['dump','badging',file]);
    const name = metadata.match(/package: name='([^']+)'/)?.[1];
    if (name !== (index ? pkg+'.test' : pkg) ||
        /android\.permission\.(?:INTERNET|RECEIVE_SMS|READ_SMS|SEND_SMS)/.test(metadata))
      throw Error('Identité ou permissions inattendues. Installation annulée.');
  }
  return files;
}

if (process.argv[1] && import.meta.url === pathToFileURL(process.argv[1]).href) {
  try { console.log(phoneTests()); }
  catch (e) {
    console.error(e.code === 'ENOENT' ? 'ADB ou Gradle absent du PATH.' :
      e.status != null ? 'Commande interrompue. Vérifier le téléphone et la compilation.' : e.message);
    process.exitCode = 1;
  }
}
