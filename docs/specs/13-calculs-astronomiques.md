# 13. Calculs astronomiques

Soleil et lune calculés sur le téléphone, dans `core`.

Dépend de : 02. Modèle conseillé : opus.

## Lire
- `outils/horizon_card.py`

## Exigences
- Lever, coucher, aube et crépuscule civils, midi solaire, azimut et élévation de la lune, fraction éclairée, nom de phase.
- Choisir une bibliothèque sous licence compatible (vérifier la licence) ou porter suncalc.

## Tests
- Lille 23/12/2026 : lever 08:47, coucher 16:47 à 2 min près.
- Jour polaire et nuit polaire sans exception.
- Pleine lune de décembre 2026 à un jour près, date vérifiée sur une source astronomique.

## Fini quand
- `python3 scripts/check.py` affiche OK et chaque cas ci-dessus est testé.
