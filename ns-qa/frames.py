import glob,base64,io,os
from PIL import Image
frames=sorted(glob.glob('/tmp/evidence/**/*.png',recursive=True))
print('IMAGES',len(frames))
print('SAMPLE', [os.path.basename(x) for x in frames[:10]])
for path in frames:
    name=os.path.basename(path)
    if '1.5.png' in name and not any(k in name for k in ['DASHBOARD','AGENDA','CASH','MENU','PRESSING']):continue
    if not (name.startswith(('workspace-','header-', 'back-')) or '-fr-light-' in name or '-fr-light.' in name or 'login-fr' in name or 'DASHBOARD-fr-dark' in name):continue
    im=Image.open(path).convert('RGB')
    im.thumbnail((220,470))
    o=io.BytesIO();im.save(o,'JPEG',quality=75)
    print('SCREEN',name,base64.b64encode(o.getvalue()).decode())

assert frames, 'Missing Android captures'
