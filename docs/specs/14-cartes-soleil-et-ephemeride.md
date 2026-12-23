# 14. Cartes soleil et éphéméride

Reproduire Horizon Card et la carte Éphéméride.

Dépend de : 07 13. Modèle conseillé : sonnet.

## Lire
- `outils/horizon_card.py`
- `maquettes/tiers/horizon-card-LICENSE.txt`
- maquette `maquettes/apercu/Main.png`

## Exigences
- Canvas Compose portant la géométrie et les couleurs de `horizon_card.py`.
- Éphéméride : date, fête du jour (liste embarquée dont la licence est vérifiée), phase et lune.
- Conserver la mention MIT.

## Tests
- Géométrie : position du soleil sur la courbe au lever, à midi, au coucher.
- 29 février : une fête est rendue.

## Fini quand
- `python3 scripts/check.py` affiche OK et chaque cas ci-dessus est testé.
- `/verif-mobile Main` ne relève pas d'écart bloquant.
