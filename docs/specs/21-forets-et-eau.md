# 21. Forêts et eau

Météo des forêts et restrictions Vigieau.

Dépend de : 17. Modèle conseillé : sonnet.

## Lire
- `docs/reference/api.md`
- maquette `maquettes/apercu/Menu.png`

## Exigences
- Relever le format réel de Vigieau avant de coder. Météo des forêts n'a pas répondu en décembre : afficher "hors saison" sur 404 et ne pas inventer le format ; coder sa lecture quand une réponse réelle existe.
- Masqués hors de France.

## Tests
- Fixtures réelles, zone sans restriction.

## Fini quand
- `python3 scripts/check.py` affiche OK et chaque cas ci-dessus est testé.
- `/verif-mobile Menu` ne relève pas d'écart bloquant.
