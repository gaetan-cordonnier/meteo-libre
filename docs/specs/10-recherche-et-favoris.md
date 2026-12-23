# 10. Recherche et favoris

Chercher une ville, historique, favoris.

Dépend de : 09. Modèle conseillé : sonnet.

## Lire
- `docs/reference/api.md`
- maquette `maquettes/apercu/Villes.png`

## Exigences
- France et monde. Ajouter, retirer, trier les favoris. Puce "Ma position".
- Anti-rebond de saisie, au moins 2 caractères.

## Tests
- Décodage des deux géocodages, liste vide, doublons, persistance des favoris.

## Fini quand
- `python3 scripts/check.py` affiche OK et chaque cas ci-dessus est testé.
- `/verif-mobile Villes` ne relève pas d'écart bloquant.
