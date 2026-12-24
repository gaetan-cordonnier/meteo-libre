# 24. Carte de la neige au sol

Une vue « Neige » dans Cartes : hauteur de neige estimée, en cm, en plaine et en montagne.

Dépend de : 19. Modèle conseillé : sonnet.

## Lire
- `docs/reference/api.md`
- `core/.../data/Cartes.kt`, `app/.../ui/cartes/CartesEcran.kt`
- maquette `maquettes/apercu/NeigeFeux.png` (écran de gauche, valeurs fictives)

## Exigences
### Répartition de la neige (image satellite)
- NASA GIBS, WMS `https://gibs.earthdata.nasa.gov/wms/epsg3857/best/wms.cgi`, couche `VIIRS_NOAA20_NDSI_Snow_Cover`, paramètre `TIME=AAAA-MM-JJ`, sans clé. Essai du 24/12/2026 fait en EPSG:4326 : vérifier l'EPSG:3857.
- `VIIRS_SNPP` et `MODIS_Terra` n'ont plus d'image récente à cette date : ne pas les utiliser. Lire la dernière date dans les capacités de la couche.
- Les nuages cachent le sol : superposer les 7 derniers jours, le plus récent au-dessus. Écrire « vue satellite des 7 derniers jours, les zones restées sous les nuages manquent ».
- Couleurs d'origine (jaune à rouge) avec une légende. Aperçu en blanc et sans les pixels faibles : `maquettes/apercu/NeigeSatellite.png`. N'appliquer ce rendu que si MapLibre permet de retraiter les tuiles simplement ; sinon le dire.
- Quelques pixels isolés en plaine sont probablement faux : ne pas présenter l'image comme exacte.
- Vérifier la mention demandée par NASA GIBS ; ajouter le domaine à `docs/reference/api.md`, `ReseauTest` et « Sources et licences ».

### Hauteurs (texte par-dessus l'image)
- Source : `https://api.open-meteo.com/v1/forecast?...&current=snow_depth`, requête groupée. Valeur en mètres, à afficher en cm arrondis. `/v1/meteofrance` renvoie `null` (essai du 24/12/2026) : ne pas l'utiliser.
- Points : les grandes villes de la carte des prévisions et des stations des Alpes, Pyrénées, Massif central, Jura, Vosges et Corse. Vérifier leurs coordonnées à la source.
- Chaque station affiche son nom, la hauteur et l'altitude du point (`elevation` de la réponse).
- Valeur absente : « - », jamais 0.
- Mention visible : « Estimation d'un modèle, pas une mesure · Open-Meteo ».
- Comme les prévisions : métropole seulement, pas de nouvelle requête avant 15 minutes, description TalkBack.

## Tests
- URL WMS selon l'emprise et la date, choix des 7 dates.
- Décodage de la réponse groupée : mètres vers cm, valeur `null`, altitude.
- Cache de 15 minutes.

## Fini quand
- `python3 scripts/check.py` affiche OK et chaque cas ci-dessus est testé.
- Écran vérifié sur le téléphone (pas d'émulateur).
