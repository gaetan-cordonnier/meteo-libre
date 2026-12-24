# 26. Carte des plages

Une vue « Plages » dans Cartes : température de l'eau, vagues et vent sur les plages de métropole.

Dépend de : 19. Modèle conseillé : sonnet.

## Lire
- `docs/reference/api.md`
- `core/.../data/Cartes.kt`, `app/.../ui/cartes/CartesEcran.kt`
- maquette `maquettes/apercu/Plages.png` (valeurs fictives)

## Exigences
- Eau et vagues : `https://marine-api.open-meteo.com/v1/marine?...&current=sea_surface_temperature,wave_height`.
- Vent : `https://api.open-meteo.com/v1/forecast?...&current=wind_speed_10m,wind_direction_10m,wind_gusts_10m`.
- Requêtes groupées, pas de nouvelle demande avant 15 minutes.
- Plages : une liste sur la Manche, l'Atlantique, la Méditerranée et la Corse. Vérifier leurs coordonnées à la source et que chacune reçoit une température.
- Par plage : nom, eau en degrés, vagues en mètres, vent en km/h avec une flèche, rafales dessous. Même sens de flèche que la première carte, et mêmes couleurs, appliquées aux rafales seulement (30, 50, 80) ; réutiliser ce code.
- La couleur n'est jamais le seul indice : la valeur des rafales reste écrite.
- Toucher une plage ouvre le détail : rafales et provenance du vent en toutes lettres (« vient de l'ouest »). Sur la carte, l'essentiel seulement ; les plages se révèlent en zoomant.
- Valeur absente : « - ».
- Mention visible : « Estimation d'un modèle. Sur place, suivez le drapeau des sauveteurs. » Ne jamais afficher ni déduire de couleur de drapeau.
- Description TalkBack par plage, direction comprise.

## Tests
- Décodage et assemblage des deux réponses, valeur `null`.
- Cache de 15 minutes.

## Fini quand
- `python3 scripts/check.py` affiche OK et chaque cas ci-dessus est testé.
- Écran vérifié sur le téléphone (pas d'émulateur).
