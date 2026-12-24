#!/usr/bin/env python3
"""Fabrique les contours des departements de la carte de vigilance.
  contours.py departements-1000m.geojson
Source : https://etalab-datasets.geo.data.gouv.fr/contours-administratifs/latest/geojson/
(donnees IGN Admin Express, licence ODbL). Sortie : une ligne « code|nom|trace » par departement."""
import json, math, pathlib, sys
dest = pathlib.Path(__file__).resolve().parent.parent / 'app/src/main/assets/departements.txt'
features = [f for f in json.load(open(sys.argv[1]))['features'] if len(f['properties']['code']) == 2]
k = math.cos(math.radians(46.5))
def anneaux(g):
    polys = [g['coordinates']] if g['type'] == 'Polygon' else g['coordinates']
    return [[(lon * k, -lat) for lon, lat in p[0]] for p in polys]
points = [p for f in features for a in anneaux(f['geometry']) for p in a]
x0, y0 = min(p[0] for p in points), min(p[1] for p in points)
echelle = 1000 / (max(p[0] for p in points) - x0)
def trace(anneau):
    return 'M' + 'L'.join(f'{(x - x0) * echelle:.1f} {(y - y0) * echelle:.1f}' for x, y in anneau) + 'Z'
lignes = [f"{f['properties']['code']}|{f['properties']['nom']}|{''.join(map(trace, anneaux(f['geometry'])))}"
          for f in sorted(features, key=lambda f: f['properties']['code'])]
dest.write_text('\n'.join(lignes) + '\n', encoding='utf-8')
print(len(lignes), 'departements,', dest.stat().st_size, 'octets')
