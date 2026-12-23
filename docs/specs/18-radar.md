# 18. Radar

Carte radar animée.

Dépend de : 07. Modèle conseillé : sonnet.

## Lire
- `docs/reference/api.md`
- maquette `maquettes/apercu/Cartes.png`

## Exigences
- MapLibre avec tuiles OpenFreeMap, couches RainViewer des 2 dernières heures, zoom 7 maximum.
- Attributions visibles.

## Tests
- Décodage de weather-maps.json, liste vide.

## Fini quand
- `python3 scripts/check.py` affiche OK et chaque cas ci-dessus est testé.
- `/verif-mobile Cartes` ne relève pas d'écart bloquant.
