#!/usr/bin/env python3
"""SessionStart : une ligne d'etat, pour ne pas faire relire l'index."""
import os, pathlib, re
root = pathlib.Path(os.environ.get('CLAUDE_PROJECT_DIR', '.'))
lignes = (root / 'docs/specs/README.md').read_text().splitlines()
a_faire = [l for l in lignes if re.match(r'\| \d\d \|', l) and '| à faire |' in l]
if a_faire:
    num, titre = [c.strip() for c in a_faire[0].split('|')[1:3]]
    print(f'Prochaine spec : {num} ({titre}). {len(a_faire)} à faire. Lancer /spec {num}.')
