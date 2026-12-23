# Fiabilité des prévisions : analyse sur 2 ans

10 stations de métropole, observations horaires Météo-France, prévisions archivées Open-Meteo (Previous Runs API).
Combinaisons choisies sur 2025, mesurées sur 2026 (jusqu'au 22/12). Refaire : `outils/collecte.py` puis `outils/analyse.py`.

Non testé : J+4, J+6, J+8 à J+15, pluie dans l'heure, outre-mer, étranger.
Stations : NICE, MARIGNANE, BREST-GUIPAVAS, TOULOUSE-BLAGNAC, BORDEAUX-MERIGNAC, LILLE-LESQUIN, STRASBOURG-ENTZHEIM, LYON-BRON, BOURG ST MAURICE, PARIS-MONTSOURIS

## Temperature (erreur absolue moyenne, degres C, test 2026)

| J+ | MF | Auto | Combinaison choisie sur 2025 | son erreur | avec correction de biais | gain sur Auto (IC 95 %) | n |
|---|---|---|---|---|---|---|---|
| 1 | 1.16 | 1.12 | MF + Auto + ECMWF + ICON | 0.95 | 0.94 | 0.17 (0.15 a 0.18) | 79582 |
| 2 | 1.57 | 1.31 | MF + Auto + ECMWF + ICON + GFS | 1.17 | 1.15 | 0.15 (0.13 a 0.16) | 85429 |
| 3 | 1.73 | 1.45 | MF + ECMWF + ICON + GFS | 1.28 | 1.26 | 0.17 (0.15 a 0.19) | 85429 |
| 5 | - | 1.87 | ECMWF + ICON + GFS | 1.61 | 1.59 | 0.26 (0.23 a 0.28) | 84659 |
| 7 | - | 2.43 | ECMWF + GFS | 2.24 | 2.20 | 0.19 (0.15 a 0.23) | 85429 |

Par station, J+2 (Auto -> combinaison) :
- NICE : 1.02 -> 1.03
- MARIGNANE : 1.45 -> 1.25
- BREST-GUIPAVAS : 1.21 -> 0.93
- TOULOUSE-BLAGNAC : 1.05 -> 1.00
- BORDEAUX-MERIGNAC : 1.43 -> 1.04
- LILLE-LESQUIN : 1.07 -> 0.94
- STRASBOURG-ENTZHEIM : 1.21 -> 1.22
- LYON-BRON : 1.26 -> 1.25
- BOURG ST MAURICE : 2.31 -> 2.05
- PARIS-MONTSOURIS : 1.14 -> 0.99

## Vent moyen (erreur absolue moyenne, km/h, test 2026)

| J+ | MF | Auto | Combinaison choisie sur 2025 | son erreur | avec correction de biais | gain sur Auto (IC 95 %) | n |
|---|---|---|---|---|---|---|---|
| 1 | - | 4.20 | ICON + GFS | 3.78 | 3.63 | 0.43 (0.38 a 0.47) | 85422 |
| 2 | - | 4.65 | ECMWF + GFS | 4.09 | 3.90 | 0.56 (0.51 a 0.60) | 85422 |
| 3 | - | 4.89 | ECMWF + ICON + GFS | 4.25 | 3.98 | 0.65 (0.60 a 0.69) | 85422 |
| 5 | - | 5.53 | ECMWF + UKMO + GFS | 4.77 | 4.65 | 0.75 (0.69 a 0.82) | 77113 |
| 7 | - | 6.23 | ECMWF + GFS | 5.65 | 5.56 | 0.58 (0.51 a 0.66) | 85422 |

Par station, J+2 (Auto -> combinaison) :
- NICE : 8.23 -> 7.64
- MARIGNANE : 5.86 -> 5.15
- BREST-GUIPAVAS : 4.24 -> 3.58
- TOULOUSE-BLAGNAC : 5.61 -> 4.19
- BORDEAUX-MERIGNAC : 4.34 -> 3.94
- LILLE-LESQUIN : 4.20 -> 3.52
- STRASBOURG-ENTZHEIM : 4.13 -> 3.76
- LYON-BRON : 4.23 -> 3.80
- BOURG ST MAURICE : 2.55 -> 2.75
- PARIS-MONTSOURIS : 3.08 -> 2.61

## Jours de pluie (>= 1 mm), test 2026

| J+ | Methode | pluie vue | fausses annonces | score de reussite (CSI) |
|---|---|---|---|---|
| 1 | MF | 82 % | 20 % | 0.68 |
| 1 | Auto | 80 % | 22 % | 0.65 |
| 1 | Auto + ECMWF + UKMO + GFS, seuil 1.5 mm | 88 % | 22 % | 0.70 |
| 1 | accord des 6 modeles : 0->1%, 1->11%, 2->26%, 3->46%, 4->55%, 5->70%, 6->95% | | | |
| 2 | MF | 80 % | 28 % | 0.61 |
| 2 | Auto | 80 % | 29 % | 0.60 |
| 2 | MF + Auto + ECMWF + GFS, seuil 1.5 mm | 83 % | 25 % | 0.65 |
| 2 | accord des 5 modeles : 0->2%, 1->19%, 2->27%, 3->44%, 4->52%, 5->89% | | | |
| 3 | MF | 76 % | 33 % | 0.55 |
| 3 | Auto | 76 % | 32 % | 0.56 |
| 3 | Auto + ECMWF + ICON + GFS, seuil 1.5 mm | 80 % | 28 % | 0.61 |
| 3 | accord des 5 modeles : 0->2%, 1->19%, 2->34%, 3->41%, 4->54%, 5->87% | | | |
| 5 | Auto | 74 % | 42 % | 0.48 |
| 5 | ECMWF + ICON + GFS, seuil 1 mm | 83 % | 42 % | 0.52 |
| 5 | accord des 4 modeles : 0->5%, 1->24%, 2->31%, 3->55%, 4->78% | | | |
| 7 | Auto | 67 % | 51 % | 0.39 |
| 7 | Auto + ECMWF + GFS, seuil 0.5 mm | 81 % | 56 % | 0.40 |
| 7 | accord des 3 modeles : 0->10%, 1->26%, 2->39%, 3->63% | | | |
