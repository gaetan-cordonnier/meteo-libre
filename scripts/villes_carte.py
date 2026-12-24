#!/usr/bin/env python3
"""Fabrique les villes moyennes de la carte des previsions, visibles en zoomant.
Pour chaque departement de metropole : les communes les plus peuplees (deux au plus),
a plus de 25 km de toute ville deja retenue, pour ecarter les banlieues. Source : geo.api.gouv.fr."""
import json, math, pathlib, re, urllib.request
racine = pathlib.Path(__file__).resolve().parent.parent / 'core/src/main/kotlin/fr/meteolibre/core/data'
def lire(url): return json.load(urllib.request.urlopen(url, timeout=30))
def km(a, b):
    x = math.radians(b[1] - a[1]) * math.cos(math.radians((a[0] + b[0]) / 2))
    return 6371 * math.hypot(x, math.radians(b[0] - a[0]))
retenues = [(float(a), float(o)) for a, o in re.findall(r'VilleCarte\("[^"]+", ([-\d.]+), ([-\d.]+)', (racine / 'Cartes.kt').read_text())]
lignes = []
for d in lire('https://geo.api.gouv.fr/departements'):
    if len(d['code']) != 2: continue
    communes = lire(f"https://geo.api.gouv.fr/departements/{d['code']}/communes?fields=nom,centre,population")
    prises = 0
    for c in sorted(communes, key=lambda c: -c.get('population', 0)):
        lon, lat = c['centre']['coordinates']
        if all(km((lat, lon), r) > 25 for r in retenues):
            retenues.append((lat, lon)); prises += 1
            lignes.append(f'    VilleCarte("{c["nom"]}", {lat:.2f}, {lon:.2f}, rang = 2),')
        if prises == 2: break
(racine / 'VillesMoyennes.kt').write_text('package fr.meteolibre.core.data\n\n/** Fabriqué par scripts/villes_carte.py (geo.api.gouv.fr). */\n'
    'internal val VILLES_MOYENNES = listOf(\n' + '\n'.join(lignes) + '\n)\n', encoding='utf-8')
print(len(lignes), 'villes moyennes')
