"""Assemble four unchanged Android source sets under their original namespaces."""
from pathlib import Path
import sys

root=Path(sys.argv[1])
template=(Path(__file__).parent/'SharedContractTest.kt.in').read_text()
fields={
    'btp':['Est','Ciment','Sacs','20','BR1','8'],
    'finance':['DEV1','Alpha','10000','1925','V1','2099-12-31'],
    'collect':['C1','2026-12-20','À rappeler','Téléphone','2026-12-28'],
    'logistics':['Douala','Yaoundé','2099-05-01','08:30','BUS1','24','5000']
}
settings=(root/'finance/settings.gradle.kts').read_text().split('rootProject.name')[0]
settings+='rootProject.name="JoblySharedClientTests"\n'
(root/'gradle.properties').write_text('android.useAndroidX=true\norg.gradle.jvmargs=-Xmx3g\nkotlin.compiler.execution.strategy=in-process\n')
for app,values in fields.items():
    settings+=f'include(":{app}")\nproject(":{app}").projectDir=file("{app}/app")\n'
    project=root/app/'app'
    with (project/'build.gradle.kts').open('a') as out:
        out.write('\ndependencies { testImplementation("org.json:json:20240303") }\n')
    folder=project/'src/test/java'
    folder.mkdir(parents=True,exist_ok=True)
    row=','.join('"'+v+'"' for v in values)
    (folder/'SharedContractTest.kt').write_text(template.replace('__APP__',app).replace('__FIELDS__',row))
(root/'settings.gradle.kts').write_text(settings)
