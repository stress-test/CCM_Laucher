#!/usr/bin/env python3
"""Import only redistributable backend components. No Minecraft game files."""
from pathlib import Path
from zipfile import ZipFile
import hashlib,sys,os,urllib.request,shutil
abi=sys.argv[1] if len(sys.argv)>1 else 'arm64-v8a'
assert abi in ('arm64-v8a','x86_64')
apk=Path(os.environ.get('AMETHYST_APK','build/deps/Amethyst-1.1.7.apk'))
if not apk.exists():
    apk.parent.mkdir(exist_ok=True,parents=True)
    urllib.request.urlretrieve('https://github.com/AngelAuraMC/Amethyst-Android/releases/download/1.1.7/Amethyst.apk',apk)
if hashlib.sha256(apk.read_bytes()).hexdigest()!='6b5579e93f50a62f4d96279683bb447325e5a4de9015deae787eee56c248211f':
    raise SystemExit('Different upstream APK. Verify your dependency before rebuilding.')
root=Path('app/build/generated/runtime')
lib=root/'jniLibs'/abi
assets=root/'assets'
if assets.exists():shutil.rmtree(assets)
if lib.exists():shutil.rmtree(lib)
def write(path,data):
    path.parent.mkdir(parents=True,exist_ok=True);path.write_bytes(data)
with ZipFile(apk) as z:
    for entry in z.namelist():
        if entry.endswith('/'):continue
        name=entry.split('/')[-1]
        if entry.startswith('lib/'+abi+'/'):
            if any(x in name for x in ['_angle','mesa','vulkan','zink','glxshim','glapi','imgui','spirv-cross','VkLayer','jnidispatch','bytehook']):continue
            write(lib/name,z.read(entry))
        if not entry.startswith('assets/'):continue
        if any(x in entry for x in ['/jre/', '3.4.1', 'libshaderc','lwjgl-vulkan','amethyst.png','forge_installer','/font/']):continue
        if '-natives/' in entry and ('/'+abi+'/') not in entry: continue
        write(root/entry,z.read(entry))
write(assets/'versions.json',Path('versions.json').read_bytes())
for f in ('LICENSE','NOTICE.md','COPYING'):
    if Path(f).exists():write(assets/'licenses'/f,Path(f).read_bytes())
