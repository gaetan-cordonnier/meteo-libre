# 16. Vigilance : données

Implémenter `SourceVigilance`.

Dépend de : 02 15. Modèle conseillé : opus.

## Lire
- `docs/reference/api.md`

## Exigences
- Format : voir `core/src/test/resources/meteofrance/vigilance_carte.json` (`product.periods`, `domain_ids`, `color_id`).
- J et J+1, département et phénomènes.

## Tests
- Fixtures réelles : vert, jaune ou plus, 401, 429.

## Fini quand
- `python3 scripts/check.py` affiche OK et chaque cas ci-dessus est testé.
