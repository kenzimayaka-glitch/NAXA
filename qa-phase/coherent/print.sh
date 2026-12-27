#!/usr/bin/env bash
set -euo pipefail
cd "$RUNNER_TEMP"
pdftotext -layout sample.pdf sample.txt
for t in TEST-A TEST-B 3000 6000;do grep -Fq "$t" sample.txt;done
python - <<'PY'
import zipfile,xml.etree.ElementTree as E
with zipfile.ZipFile('sample.xlsx') as z:
 assert z.testzip() is None
 tree=E.fromstring(z.read('xl/worksheets/sheet1.xml'))
 assert not tree.findall('.//{*}f')
 assert [v.text for v in tree.findall('.//{*}v')]==['3000','6000']
 assert '=1+2' in [v.text for v in tree.findall('.//{*}t')]
 assert 'A & B' in [v.text for v in tree.findall('.//{*}t')]
print('PASS XLSX_NUMERIC_AND_LITERAL_TEXT PDF_TWO_SITES')
PY
python - <<'PY'
import zipfile,xml.etree.ElementTree as E, subprocess
for loc,sheet,period,missing in [('fr','Rapport','Mois','Non déterminable'),('en','Report','Month','Unavailable'),('ff-CM','Limooje','Lewru','Heɓotaako')]:
 text=subprocess.check_output(['pdftotext','-layout',loc+'.pdf','-']).decode()
 for key in (period,missing,'TEST-A','3000'):
  assert key in text,(loc,key,text)
 with zipfile.ZipFile(loc+'.xlsx') as z:
  assert z.testzip() is None
  assert E.fromstring(z.read('xl/workbook.xml')).find('.//{*}sheet').attrib['name']==sheet
  tree=E.fromstring(z.read('xl/worksheets/sheet1.xml'))
  assert not tree.findall('.//{*}f')
  assert [v.text for v in tree.findall('.//{*}v')]==['3000','100','200','98','1','3','4']
  assert period in [v.text for v in tree.findall('.//{*}t')]
  assert not tree.findall(".//{*}c[@r='E3']") and not tree.findall(".//{*}c[@r='F3']")
 print('PASS PDF_XLSX_LOCALIZED',loc,'MISSING_MARGIN_NO_INVENTED_AMOUNT')
PY
if ! command -v ippeveprinter >/dev/null; then echo "MISSING_IPP";exit 1;fi
sudo service dbus start >/dev/null 2>&1 || true
sudo service avahi-daemon start >/dev/null 2>&1 || true
mkdir -p ns-spool
ippeveprinter -p 18631 -d "$PWD/ns-spool" -k -f application/pdf -n localhost "NS Test Printer" > ipp.log 2>&1 &
pid=$!
trap 'kill "$pid" 2>/dev/null || true' EXIT
sleep 3
cat > ticket.test <<'IPP'
{
 NAME "Naxa Services receipt"
 OPERATION Print-Job
 GROUP operation-attributes-tag
 ATTR charset attributes-charset utf-8
 ATTR language attributes-natural-language en
 ATTR uri printer-uri $uri
 ATTR name requesting-user-name ns-qa
 ATTR name job-name ns-local-test
 ATTR mimeMediaType document-format application/pdf
 FILE $filename
 STATUS successful-ok
 EXPECT job-id OF-TYPE integer
}
IPP
ipptool -tv -f sample.pdf ipp://localhost:18631/ipp/print ticket.test || { tail -20 ipp.log; exit 1; }
sleep 1
find ns-spool -type f -name '*.pdf' | grep .
cmp sample.pdf "$(find ns-spool -type f -name '*.pdf' | head -1)"
echo 'PASS TEST_IPP_RECEIVED_IDENTICAL_PDF'
