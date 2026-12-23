# 04. Codes météo

Traduire les codes WMO d'Open-Meteo en libellé français et icône, jour et nuit.

Dépend de : 02. Modèle conseillé : sonnet.

## Exigences
- Liste des codes à relever dans la documentation Open-Meteo, pas de mémoire.
- Dix icônes : soleil, nuit, eclaircies, nuit-nuageuse, couvert, brouillard, pluie, averses, orage, neige.

## Tests
- Chaque code documenté a un libellé et une icône.
- Code inconnu : repli neutre, sans exception.

## Fini quand
- `python3 scripts/check.py` affiche OK et chaque cas ci-dessus est testé.
