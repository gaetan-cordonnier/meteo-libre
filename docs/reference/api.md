# API (testées le 23/12/2026 sauf mention)

| Usage | Requête |
|---|---|
| Prévision, modèles Météo-France (4 j) | `https://api.open-meteo.com/v1/meteofrance?latitude=..&longitude=..&hourly=..&minutely_15=precipitation&timezone=auto` |
| Prévision 16 j, probabilité, UV | `https://api.open-meteo.com/v1/forecast?...&daily=sunrise,sunset,uv_index_max,precipitation_probability_max&forecast_days=16` |
| Ville en France | `https://geo.api.gouv.fr/communes?nom=..&fields=centre,codeDepartement&boost=population` |
| Ville dans le monde | géocodage Open-Meteo (à vérifier) |
| Vigilance (clé) | `https://public-api.meteofrance.fr/public/DPVigilance/v1/cartevigilance/encours` (JSON) |
| Forêts (clé) | `.../DPMeteoForets/v1/carte/encours` : 404 `no matching blob` le 23/12/2026 (sans doute hors saison, à confirmer) |
| Avalanche, massifs (clé) | `.../DPBRA/v1/liste-massifs` (GeoJSON) |
| Avalanche, bulletin (clé) | `.../DPBRA/v1/massif/BRA?id-massif=N&format=xml` |
| Eau | `https://api.vigieau.gouv.fr/api/zones?lat=..&lon=..` (`niveauGravite`, `type` AEP/SUP/SOU, `[]` sans restriction) |
| Radar | `https://api.rainviewer.com/public/weather-maps.json` (`nowcast` vide ; zoom 7 max) |
| Satellite | WMS `https://view.eumetsat.int/geoserver/wms`, couche `mtg_fd:rgb_geocolour`, toujours avec `time=` (heure lue dans les capacités de la couche) |
| Marées | `https://coefmaree.fr/api/v1/{lieux.json,tides.php?lieu=..&jours=..&tz=..}` sans clé ; CC-BY ; rien au nord de la baie de Somme ; repli à plus de 30 km : `marine-api.open-meteo.com` `minutely_15=sea_level_height_msl`, approximatif |

Quotas : Open-Meteo non commercial, 600/min, 10 000/jour. Vigilance 60/min.
Attribution obligatoire : Open-Meteo (CC BY 4.0), Météo-France, RainViewer, EUMETSAT, OpenStreetMap.

Clé : en-tête `apikey`, jeton d'environ 2 200 caractères. Au 23/12/2026, la clé d'une API ouvre aussi Vigilance et Avalanche.
Réponses réelles enregistrées : `core/src/test/resources/meteofrance/`.
Cartes : style `https://tiles.openfreemap.org/styles/liberty`, tuiles radar sur `tilecache.rainviewer.com`.

## Domaines contactés

Liste vérifiée par `ReseauTest`. Toute nouvelle adresse doit y être ajoutée.

- `api.open-meteo.com`
- `marine-api.open-meteo.com`
- `geocoding-api.open-meteo.com`
- `geo.api.gouv.fr`
- `api.vigieau.gouv.fr`
- `public-api.meteofrance.fr`
- `api.rainviewer.com`
- `tilecache.rainviewer.com`
- `view.eumetsat.int`
- `tiles.openfreemap.org`
- `coefmaree.fr`
- `api.wheretheiss.at`

Ouverts dans le navigateur, seulement sur demande : `meteofrance.com`, `vigilance.meteofrance.fr`, `vigieau.gouv.fr`, `www.meteoalarm.org`, `maree.shom.fr`.

Hors de cette liste : le géocodeur Android (service du système), utilisé en secours pour nommer la position quand `geo.api.gouv.fr` ne répond pas. Il peut transmettre les coordonnées à son fournisseur.
