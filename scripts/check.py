#!/usr/bin/env python3
"""Tests et compilation ; n'affiche que ce qui echoue, pour economiser le contexte.
  check.py [--si-modifie] [--test NomQualifie]"""
import hashlib, os, pathlib, re, subprocess, sys
root = pathlib.Path(__file__).resolve().parent.parent
os.chdir(root)
if not (root / 'gradlew').exists():
    print('Projet Gradle absent : commencer par la spec 01.'); sys.exit(0)

def empreinte():
    h = hashlib.sha256()
    for p in sorted(root.rglob('*')):
        if p.suffix in {'.kt', '.kts', '.toml', '.xml', '.json'} and not {'build', '.gradle', '.claude', 'maquettes'} & set(p.relative_to(root).parts):
            h.update(str(p).encode()); h.update(p.read_bytes())
    return h.hexdigest()

marque = root / 'build' / '.check-ok'
courante = empreinte()
if '--si-modifie' in sys.argv and marque.exists() and marque.read_text() == courante:
    sys.exit(0)

env = dict(os.environ)
jdk = pathlib.Path('/usr/lib/jvm/java-21-openjdk-amd64')
if jdk.exists(): env['JAVA_HOME'] = str(jdk)
if '--test' in sys.argv:
    taches = [':core:test', '--tests', sys.argv[sys.argv.index('--test') + 1]]
else:
    taches = [':core:test', ':app:testDebugUnitTest', ':app:lintDebug', ':app:assembleDebug']
r = subprocess.run(['./gradlew', *taches, '--quiet', '--console=plain'], capture_output=True, text=True, env=env)
if r.returncode == 0:
    if '--test' not in sys.argv:
        marque.parent.mkdir(exist_ok=True); marque.write_text(courante)
    print('OK'); sys.exit(0)
utile = re.compile(r'^e: |error:|FAILED|Exception|expected|AssertionError|What went wrong|^> |Error:')
lignes = [l for l in (r.stdout + r.stderr).splitlines() if utile.search(l.strip())]
print('\n'.join(lignes[:60]) or (r.stdout + r.stderr)[-3000:])
if len(lignes) > 60: print(f'... {len(lignes) - 60} lignes de plus')
sys.exit(1)
