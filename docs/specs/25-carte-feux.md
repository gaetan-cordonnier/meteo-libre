# 25. Carte des points chauds (feux de forêt)

Une vue « Feux » dans Cartes : points chauds détectés par satellite.

Dépend de : 19. Modèle conseillé : sonnet.

## Lire
- `docs/reference/api.md`
- `core/.../data/Cartes.kt`, `app/.../ui/cartes/CartesEcran.kt`
- maquette `maquettes/apercu/NeigeFeux.png` (écran de droite, points fictifs)

## Avant de coder
- Lire les conditions d'utilisation et la mention obligatoire du service GWIS / EFFIS (non trouvées le 24/12/2026). Si l'usage n'est pas permis, arrêter et le dire.
- Vérifier comment `time=` choisit la période, et la projection EPSG:3857.

## Exigences
- WMS `https://maps.effis.emergency.copernicus.eu/gwis`, couche `viirs.hs`, sans clé. Essai du 24/12/2026 en EPSG:4326 : image de points. La même couche sur `/effis` répond `LayerNotDefined`.
- Couche raster par-dessus la carte, sous les noms. Points assez visibles, y compris en noir et blanc.
- Texte : « Points chauds détectés par satellite » et la période. Préciser que ce ne sont pas des feux confirmés et que certains peuvent manquer. « En cas de feu : 18 ou 112 ».
- Ajouter le domaine à `docs/reference/api.md` et à `ReseauTest`, et la source dans « Sources et licences ».

## Tests
- Construction de l'URL WMS selon l'emprise et la date.

## Fini quand
- `python3 scripts/check.py` affiche OK et le cas ci-dessus est testé.
- Écran vérifié sur le téléphone (pas d'émulateur).
