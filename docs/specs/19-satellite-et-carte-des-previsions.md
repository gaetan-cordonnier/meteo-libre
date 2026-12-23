# 19. Satellite et carte des prévisions

Les deux autres vues de Cartes.

Dépend de : 18. Modèle conseillé : sonnet.

## Lire
- `docs/reference/api.md`
- maquette `maquettes/apercu/Cartes.png`

## Exigences
- WMS EUMETSAT. Carte des prévisions : villes principales, une requête groupée.

## Tests
- Construction de l'URL WMS selon l'emprise.

## Fini quand
- `python3 scripts/check.py` affiche OK et chaque cas ci-dessus est testé.
- `/verif-mobile Cartes` ne relève pas d'écart bloquant.
