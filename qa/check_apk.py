"""Validate the offline APK layout, its ABI, version metadata, and Rust JNI surface."""
import json
import re
import sys
from zipfile import ZipFile
from pathlib import Path

path, abi, variant = sys.argv[1:]
with ZipFile(path) as archive:
    assert archive.testzip() is None
    names = set(archive.namelist())
    abis = {n.split('/')[1] for n in names if n.startswith('lib/')}
    assert abis == {abi}, abis
    for name in ['lamine','pojavexec','pojavexec_awt','exithook','ng_gl4es','mobileglues',
                 'openal','awt_xawt','SDL3','bytehook','jnidispatch']:
        assert f'lib/{abi}/lib{name}.so' in names, name
    rust = archive.read(f'lib/{abi}/liblamine.so')
    assert rust[:4] == b'\x7fELF' and rust[4] == 2
    assert int.from_bytes(rust[18:20], 'little') == {'arm64-v8a':183, 'x86_64':62}[abi]
    for name in [b'call', b'sky']:
        assert b'Java_vn_lamine_mobile_Core_' + name in rust
    for name in ['lwjgl.jar','lwjgl-3.3.3-merged-modules.jar','lwjgl-lwjglx.jar']:
        assert f'assets/components/lwjgl3/3.3.3/{name}' in names
    assert f'assets/components/lwjgl-3.3.3-natives/{abi}/liblwjgl.so' in names
    assert 'assets/components/methods_injector_agent/methods_injector_agent.jar' in names
    assert 'assets/default.json' in names
    assert not any(n.endswith(('.jks','.keystore','.tar.xz','client.jar')) for n in names)
    if variant == 'release':
        assert 'assets/probe.jar' not in names
        assert all(b'vn/lamine/mobile/ProbeActivity' not in archive.read(n)
                   for n in names if n.endswith('.dex'))
    manifest = json.loads(archive.read('assets/versions.json'))['versions']
    ids = re.findall(r'\("(1\.\d+\.\d+)",\s*\d+\)', Path('core/src/lib.rs').read_text().split('fn runtime')[0])
    assert ids and [v['id'] for v in manifest] == ids
    for v in manifest:
        assert v['url'] == f"https://piston-meta.mojang.com/v1/packages/{v['sha1']}/{v['id']}.json"
    print(f"OK: {len(ids)} versions, {abi}, {variant}, {Path(path).stat().st_size/1048576:.2f} MiB.")
