# 11. Quinze jours

Liste des 15 jours avec détail du jour choisi.

Dépend de : 07. Modèle conseillé : sonnet.

## Lire
- `docs/reference/modeles.md`
- maquette `maquettes/apercu/Jours.png`

## Exigences
- Matin, après-midi, soir, nuit ; risque de pluie ; ressenti, rafales, UV.
- Indiquer à partir de quand les modèles changent et que la fiabilité baisse.

## Tests
- Jours incomplets (dernier jour avec valeurs nulles).

## Fini quand
- `python3 scripts/check.py` affiche OK et chaque cas ci-dessus est testé.
- `/verif-mobile Jours` ne relève pas d'écart bloquant.
