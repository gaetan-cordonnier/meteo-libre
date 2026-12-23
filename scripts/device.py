#!/usr/bin/env python3
"""Installe l'APK debug sur le telephone, lance l'application et fait une capture.
  device.py [nom_capture] [--sans-installation]"""
import os, pathlib, shutil, subprocess, sys, time
root = pathlib.Path(__file__).resolve().parent.parent
adb = shutil.which('adb') or os.path.expanduser('~/Android/Sdk/platform-tools/adb')
def run(*a):
    r = subprocess.run([adb, *a], capture_output=True)
    if r.returncode:
        erreur = (r.stderr or r.stdout).decode(errors='replace').strip()[-400:]
        if 'USER_RESTRICTED' in erreur:
            erreur += '\nXiaomi : activer "Installer via USB" dans les options pour les développeurs, puis accepter sur le téléphone.'
        sys.exit(erreur)
    return r
if '--sans-installation' not in sys.argv:
    apk = root / 'app/build/outputs/apk/debug/app-debug.apk'
    if not apk.exists(): sys.exit('APK absent : lancer python3 scripts/check.py')
    run('install', '-r', str(apk))
    run('shell', 'am', 'start', '-n', 'fr.meteolibre.app/.MainActivity'); time.sleep(5)
noms = [a for a in sys.argv[1:] if not a.startswith('--')]
dest = root / 'build/captures' / f"{noms[0] if noms else 'ecran'}.png"
dest.parent.mkdir(parents=True, exist_ok=True)
dest.write_bytes(run('exec-out', 'screencap', '-p').stdout)
print(dest)
