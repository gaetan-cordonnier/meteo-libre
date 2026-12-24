# 27. Stations de ski

Sur la carte « Neige » : ouverture des stations et nombre de pistes ouvertes.

Dépend de : 24. Modèle conseillé : sonnet.

## Lire
- `docs/reference/api.md`
- `core/.../data/Cartes.kt`, `app/.../ui/cartes/CartesEcran.kt`
- maquette `maquettes/apercu/Stations.png` (valeurs fictives)
- page data.gouv « skiradar-feed-json-des-stations-de-ski-francaises » : licence et limites

## Source (relevé du 24/12/2026)
- `GET https://api.skiradar.fr/api/v1/geo-feed?page=N`, sans clé, 30 requêtes par minute et par IP, `ETag` disponible. 315 stations reçues en 2 pages, environ 500 Ko la première.
- Champs : `stations[].name`, `url`, `geo.lat/lng`, `neige.statut` (`ouvert`, `partiel`, `ferme`, `inconnu`), `neige.pistesOuvertes`, `pistesTotal`, `pistesParNiveau`, `remonteesOuvertes`, `remonteesTotal`, `basCm`, `hautCm`, `releveLe`. `neige` peut être `null`, et chaque nombre aussi.
- Service privé et récent : il peut changer ou disparaître.

## Exigences
- Télécharger seulement quand la vue « Neige » est ouverte, au plus une fois par heure, avec cache hors ligne.
- Pastille par station, statut écrit en toutes lettres (la couleur n'est jamais le seul indice), et « 114 / 139 pistes ».
- Sans bulletin ou nombre absent : « inconnue » ou « - », jamais « fermée » ni 0.
- Relevé de plus de 48 h : l'afficher comme ancien.
- Toucher une station : pistes par couleur, remontées, neige en bas et en haut, date et heure du relevé, lien vers la fiche.
- Les hauteurs du bulletin remplacent l'estimation du modèle de la spec 24 pour la même station.
- Les stations se révèlent en zoomant. Description TalkBack.
- Attribution visible « skiradar.fr » avec lien vers la fiche. Ajouter le domaine à `docs/reference/api.md`, `ReseauTest` et « Sources et licences ».
- Source en panne : le reste de la carte reste utilisable.
- Aucune position envoyée à ce service.

## Tests
- Décodage (réponse réelle réduite) : champs `null`, statut inconnu, deux pages.
- Cache d'une heure et relevé ancien.

## Fini quand
- `python3 scripts/check.py` affiche OK et chaque cas ci-dessus est testé.
- Écran vérifié sur le téléphone (pas d'émulateur).
