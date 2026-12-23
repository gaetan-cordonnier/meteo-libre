# 06. Cache hors ligne

Garder la dernière prévision de chaque lieu.

Dépend de : 03. Modèle conseillé : sonnet.

## Exigences
- Stockage local simple (DataStore ou Room, à justifier en une ligne).
- Actualiser si plus de 30 min ; sinon servir le cache. Toujours exposer l'heure du relevé.

## Tests
- Sans réseau : cache rendu avec son heure.
- Sans réseau et sans cache : erreur réseau.

## Fini quand
- `python3 scripts/check.py` affiche OK et chaque cas ci-dessus est testé.
