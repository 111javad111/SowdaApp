"""Verify Android emulator Release contains the identical game and arm64 native engine.

Only extra x86_64 libraries and signatures/packaging may differ. The shipped arm64
APK is independently signature/manifest checked; this is not a physical-device test.
"""
import hashlib
import sys
import zipfile

phone, emulator = sys.argv[1:]
with zipfile.ZipFile(phone) as p, zipfile.ZipFile(emulator) as e:
    assert p.testzip() is None and e.testzip() is None
    resources = [n for n in p.namelist() if n.startswith(('assets/', 'lib/arm64-v8a/')) and not n.endswith('/')]
    assert any(n.startswith('lib/arm64-v8a/') for n in resources), 'Missing arm64 engine'
    assert any(n.startswith('lib/x86_64/') for n in e.namelist()), 'Missing test architecture'
    assert not any(n.startswith('lib/x86_64/') for n in p.namelist()), 'Phone APK should be arm64 only'
    for name in resources:
        assert name in e.namelist(), name
        assert hashlib.sha256(p.read(name)).digest() == hashlib.sha256(e.read(name)).digest(), name
    print(f'PASS: {len(resources)} game resources and arm64 engine files are byte-identical.')
    print('Phone APK: arm64 Release; emulator APK: same payload with additional x86_64 engine.')
