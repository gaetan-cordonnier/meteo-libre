# 15. Paramètres et sources

Écran de paramètres.

Dépend de : 07. Modèle conseillé : sonnet.

## Lire
- `docs/reference/api.md`
- maquette `maquettes/apercu/Reglages.png`

## Exigences
- Unités, heure de notification, clé Météo-France (une seule, stockée chiffrée, jamais journalisée ; bouton "Coller", car elle fait environ 2 200 caractères), thème.
- "Sources et licences" : attributions et mentions MIT.

## Tests
- Clé vide ou invalide ; persistance des réglages.

## Fini quand
- `python3 scripts/check.py` affiche OK et chaque cas ci-dessus est testé.
- `/verif-mobile Reglages` ne relève pas d'écart bloquant.
