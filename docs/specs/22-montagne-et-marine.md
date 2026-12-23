# 22. Montagne et marine

Avalanche (API Météo-France) et vagues (Open-Meteo Marine).

Dépend de : 07. Modèle conseillé : sonnet.

## Lire
- maquette `maquettes/apercu/Menu.png`

## Exigences
- Formats : `massifs.geojson` et `bra_massif_1.xml` dans `core/src/test/resources/meteofrance/` ; relever celui d'Open-Meteo Marine. Lien vers meteofrance.com pour les bulletins rédigés.

## Tests
- Hors saison, massif sans bulletin, point terrestre.

## Fini quand
- `python3 scripts/check.py` affiche OK et chaque cas ci-dessus est testé.
- `/verif-mobile Menu` ne relève pas d'écart bloquant.
