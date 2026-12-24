# 08. Pluie dans l'heure

Une seule carte avec un graphique.

Dépend de : 07. Modèle conseillé : sonnet.

## Lire
- maquette `maquettes/apercu/Main.png`

## Exigences
- `minutely_15`, 4 pas plus maintenant ; courbe remplie avec points, repères Faible, Modérée, Forte.
- Seuils en mm par 15 min définis dans `core` et documentés.
- Phrase de résumé. Masquée si la donnée est interpolée (hors Europe centrale et Amérique du Nord).
- Courbe entre les points : jamais au-dessus du maximum ni sous zéro.
- Choix « 1 h / 24 h » dans la carte. Vue 24 h : la même courbe, aux mêmes heures que la bande horaire, cumul et début annoncés. Elle reste affichée là où la vue 1 h est masquée.
- Vue 24 h : « pluie attendue » à partir de 0,4 mm dans l'heure, « quelques gouttes » en dessous.

## Tests
- Sec sur l'heure, averse à venir, pluie en cours, données absentes.

## Fini quand
- `python3 scripts/check.py` affiche OK et chaque cas ci-dessus est testé.
- `/verif-mobile Main` ne relève pas d'écart bloquant.
