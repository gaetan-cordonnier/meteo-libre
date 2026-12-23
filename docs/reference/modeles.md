# Choix des modèles de prévision (métropole)

Issu de `docs/fiabilite.md`. Une seule requête `/v1/forecast` avec `models=` liste les modèles ; la valeur affichée est la moyenne des modèles disponibles.

Identifiants : MF=`meteofrance_seamless`, Auto=`best_match`, ECMWF=`ecmwf_ifs025`, ICON=`icon_seamless`, GFS=`gfs_seamless`, UKMO=`ukmo_seamless`.

| Échéance | Température | Vent moyen | Pluie du jour : moyenne des cumuls, seuil |
|---|---|---|---|
| J0, J+1 | MF, Auto, ECMWF, ICON | ICON, GFS | Auto, ECMWF, UKMO, GFS ; 1,5 mm |
| J+2 | MF, Auto, ECMWF, ICON, GFS | ECMWF, GFS | MF, Auto, ECMWF, GFS ; 1,5 mm |
| J+3, J+4 | MF, ECMWF, ICON, GFS | ECMWF, ICON, GFS | Auto, ECMWF, ICON, GFS ; 1,5 mm |
| J+5, J+6 | ECMWF, ICON, GFS | ECMWF, UKMO, GFS | ECMWF, ICON, GFS ; 1 mm |
| J+7 à J+15 | ECMWF, GFS | ECMWF, GFS | Auto, ECMWF, GFS ; 0,5 mm |

- J0, J+4, J+6 et J+8 à J+15 ne sont pas mesurés : la ligne est une extrapolation.
- Risque de pluie affiché : part des modèles annonçant au moins 1 mm, convertie par la fréquence observée (J+1, 6 modèles : 0->1 %, 1->11 %, 2->26 %, 3->46 %, 4->55 %, 5->70 %, 6->95 %).
- Pas de correction de biais : gain de 0,05 °C au plus.
- Hors de France : `best_match` seul (non mesuré).
- Rafales, UV, ressenti, codes météo : `best_match` (non mesurés).
- Implémenté dans `core/.../data/ChoixModeles.kt` ; la table de risque change avec l'échéance. Ressenti : choix automatique, donc pas exactement cohérent avec la température moyennée.
