# 17. Vigilance : écran

Bandeau sur l'accueil et écran détaillé.

Dépend de : 16. Modèle conseillé : sonnet.

## Lire
- maquette `maquettes/apercu/Vigilance.png`

## Exigences
- Couleur toujours doublée d'un libellé. Lien vers vigilance.meteofrance.fr. Sans clé : invite à la saisir.

## Tests
- États sans clé, hors ligne, vert, orange.

## Fini quand
- `python3 scripts/check.py` affiche OK et chaque cas ci-dessus est testé.
- `/verif-mobile Vigilance` ne relève pas d'écart bloquant.
