"""Compare the packaged spreadsheets to the two frozen original Git blobs."""
import hashlib
import io
import pathlib
import subprocess
import zipfile
import xml.etree.ElementTree as ET

source = pathlib.Path("../NAXA/android/app/src/main/assets/dsf")
app = pathlib.Path("apps/android/zipple")
frozen = {
    "DSF_Normal_VEROUILLE-09-03-2021.xlsx": "ec16a02adb456137ebee4ea94c8e581afb2a9207",
    "DSF_SMT_VEROUILLE-09-03-2021.xlsx": "f2dd14e20d773228675eee07a9ea51f87c60e7ca"
}
apk, = (app / "build/outputs/apk/release").glob("*-release-unsigned.apk")

with zipfile.ZipFile(apk) as package:
    assert package.testzip() is None
    assert "classes.dex" in package.namelist()
    entries = [p for p in package.namelist() if p.startswith("assets/dsf/")]
    assert sorted(entries) == sorted("assets/dsf/" + name for name in frozen)
    for name, expected in frozen.items():
        candidate = app / "src/main/assets/dsf" / name
        original = source / name
        for path in [candidate, original]:
            oid = subprocess.check_output(["git", "hash-object", "--", str(path)], text=True).strip()
            assert oid == expected, (name, oid)
        content = package.read("assets/dsf/" + name)
        assert content == original.read_bytes() == candidate.read_bytes()
        with zipfile.ZipFile(io.BytesIO(content)) as excel:
            assert excel.testzip() is None
            book = ET.fromstring(excel.read("xl/workbook.xml"))
            sheets = book.findall(".//{*}sheet")
            assert sheets
            for item in excel.namelist():
                if item.startswith("xl/worksheets/") and item.endswith(".xml"):
                    ET.fromstring(excel.read(item))
            print("DSF_OK", name, expected, len(content), len(sheets), hashlib.sha256(content).hexdigest())
print("ZIPPLE_UNSIGNED_RELEASE", hashlib.sha256(apk.read_bytes()).hexdigest(), "2/2 templates")
