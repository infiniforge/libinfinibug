#!/usr/bin/env python3
"""Check that the sample release APK excludes the reporter and storage fallback."""
from pathlib import Path
import subprocess,zipfile
root=Path(__file__).resolve().parents[1]
for variant,filename in [('debug','sample-debug.apk'),('release','sample-release-unsigned.apk')]:
    apk=root/'sample/build/outputs/apk'/variant/filename
    with zipfile.ZipFile(apk) as archive:
        dex=b''.join(archive.read(name) for name in archive.namelist() if name.endswith('.dex'))
    manifest=subprocess.check_output(['aapt2','dump','xmltree',str(apk),'--file','AndroidManifest.xml'],text=True)
    for name in ['ReportActivity','DirectoryActivity','BugInitializer','ReportFileProvider']:
        present=f'org.infiniforge.bug.{name}' in manifest
        assert present==(variant=='debug'),(variant,name,present)
    for name in ['Capture','Draft','Destinations']:
        present=f'Lorg/infiniforge/bug/{name};'.encode() in dex
        assert present==(variant=='debug'),(variant,name,present)
    if variant=='debug':
        assert 'androidx.core.content.FileProvider' in manifest
        assert '.existing.files' in manifest and '.infinibug.files' in manifest
    if variant=='release':
        assert b'Lio/github/gretchycat/infiniselect/StorageAccess;' not in dex
        assert 'android.permission.INTERNET' not in manifest
        assert 'androidx.core.content.FileProvider' not in manifest
    print(f'{variant}: report components and collectors '+('present' if variant=='debug' else 'absent'))
