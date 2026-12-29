import hashlib,json
from pathlib import Path
p=Path('apps/android/naxa-services/src/main/java/cm/naxa/naxaservices/MainActivity.kt')
def git(b):return hashlib.sha1(b'blob %d\0'%len(b)+b).hexdigest()
assert git(p.read_bytes())=='516964e151d7d39b6ba3ff553ee9d8247f7045e0'
data=p.read_text()
old="matchesModule(query, context.getString(spec.title), context.getString(spec.description))"
assert data.count(old)==1
data=data.replace(old,"// Search only permitted modules, including the destination's own title.\n        val description = context.getString(spec.description)\n        val index = if (spec.route == AppRoute.STOCK) {\n            when (context.resources.configuration.locales[0].language) {\n                \"ar\" -> \"$description المخزون\"\n                \"en\" -> \"$description Inventory stock\"\n                else -> \"$description Stocks et consommables\"\n            }\n        } else description\n        matchesModule(query, context.getString(spec.title), index)")
b=data.encode()
assert git(b)=='7d389a98268f729625e551a6360a06195561c2c8'
p.write_bytes(b)
print('PROOF',p,len(b),hashlib.sha256(b).hexdigest())
print('SEARCH SOURCE','ebc956e909f7f9594f55cab98c9df0ed8f4bcfa9')
