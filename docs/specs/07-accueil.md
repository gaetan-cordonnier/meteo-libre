# 07. Accueil

Écran principal avec un lieu fixe (Lille).

Dépend de : 03 04 05 06. Modèle conseillé : sonnet.

## Lire
- `docs/reference/design.md`
- maquette `maquettes/apercu/Main.png`

## Exigences
- Bandeau du jour, ressenti, vent, rafales, UV, min et max, bande horaire de 24 h.
- Barre : Aujourd'hui, 15 jours, Cartes, Vigilance, Villes. Menu en haut à gauche.
- Mention des sources et heure d'actualisation.

## Tests
- ViewModel : chargement, contenu, erreur, hors ligne.

## Fini quand
- `python3 scripts/check.py` affiche OK et chaque cas ci-dessus est testé.
- `/verif-mobile Main` ne relève pas d'écart bloquant.
