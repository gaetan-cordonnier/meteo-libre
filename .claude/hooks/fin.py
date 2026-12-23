#!/usr/bin/env python3
"""Stop : si du code a change depuis la derniere verification reussie, lance check.py."""
import json, os, pathlib, subprocess, sys
data = json.load(sys.stdin)
if data.get('stop_hook_active'):
    sys.exit(0)  # une seule relance, pas de boucle
root = pathlib.Path(os.environ.get('CLAUDE_PROJECT_DIR', '.'))
if not (root / 'gradlew').exists():
    sys.exit(0)
r = subprocess.run([sys.executable, 'scripts/check.py', '--si-modifie'], cwd=root, capture_output=True, text=True)
if r.returncode:
    print('Vérification en échec, à corriger avant de terminer :\n' + r.stdout[-4000:], file=sys.stderr)
    sys.exit(2)
