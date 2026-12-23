# 12. Voyage

Adapter l'application hors de France.

Dépend de : 09 10 11. Modèle conseillé : sonnet.

## Lire
- maquette `maquettes/apercu/Etranger.png`

## Exigences
- Heure locale du lieu. Modules français masqués. Lien meteoalarm.org en Europe.
- Pays déterminé par le lieu, pas par la langue du téléphone.

## Tests
- Madrid, Tokyo, un DOM : éléments visibles et heures affichées.

## Fini quand
- `python3 scripts/check.py` affiche OK et chaque cas ci-dessus est testé.
- `/verif-mobile Etranger` ne relève pas d'écart bloquant.
