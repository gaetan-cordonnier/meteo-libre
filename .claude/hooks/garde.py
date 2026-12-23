#!/usr/bin/env python3
"""PostToolUse (Edit|Write) : regles sans exception, verifiees sans Gradle. Sortie 2 = signale a Claude."""
import json, os, pathlib, re, sys
data = json.load(sys.stdin)
path = pathlib.Path((data.get('tool_input') or {}).get('file_path', ''))
if path.suffix not in {'.kt', '.kts', '.toml', '.xml', '.json', '.properties'} or not path.is_file():
    sys.exit(0)
root = pathlib.Path(os.environ.get('CLAUDE_PROJECT_DIR', '.')).resolve()
try:
    rel = path.resolve().relative_to(root).as_posix()
except ValueError:
    sys.exit(0)
if rel.startswith(('maquettes/', '.claude/')):
    sys.exit(0)
text = path.read_text(errors='replace')
erreurs = []
if rel.startswith('core/') and re.search(r'^import (android|androidx)\.', text, re.M):
    erreurs.append('core/ doit rester du Kotlin pur (import Android trouvé).')
if re.search(r'play-services-ads|firebase-analytics|firebase-crashlytics|com\.facebook\.android|com\.appsflyer|adjust-android', text):
    erreurs.append('Publicité ou analyse interdite.')
if re.search(r'eyJ[A-Za-z0-9_-]{40,}\.|(?i:apikey|api_key|client_secret)\s*[=:]\s*["\'][A-Za-z0-9+/_=-]{20,}', text):
    erreurs.append('Secret en dur : la clé est saisie dans les paramètres de l\'application.')
if 'webservice.meteofrance.com' in text:
    erreurs.append('API privée Météo-France interdite.')
if erreurs:
    print(rel + ' : ' + ' '.join(erreurs), file=sys.stderr)
    sys.exit(2)
