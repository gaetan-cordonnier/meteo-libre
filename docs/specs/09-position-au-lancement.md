# 09. Position au lancement

La position actuelle est le lieu par défaut à chaque ouverture et retour au premier plan.

Dépend de : 07. Modèle conseillé : sonnet.

## Lire
- maquette `maquettes/apercu/Main.png`

## Exigences
- Localisation approximative demandée au premier lancement, `LocationManager`.
- Nom : geo.api.gouv.fr en France, `Geocoder` ailleurs.
- Échec : dernière position connue avec son heure, sinon la recherche.
- Réglage « Utiliser ma position » : coupé après un refus, et plus aucune demande sans un geste de la personne.
- Localisation coupée : dernière ville consultée, sinon premier favori, sinon dernière position connue, sinon la recherche.
- Une ville consultée ne remplace pas la position au lancement suivant.

## Tests
- Les quatre cas : accordée, refusée, indisponible, ancienne.

## Fini quand
- `python3 scripts/check.py` affiche OK et chaque cas ci-dessus est testé.
- `/verif-mobile Main` ne relève pas d'écart bloquant.
