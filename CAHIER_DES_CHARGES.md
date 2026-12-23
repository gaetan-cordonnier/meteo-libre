# Application météo Android sans publicité : cahier des charges et plan

Date : 23/12/2026. Nom de travail : "MétéoLibre" (à changer librement).

## 1. Point clé à lire avant tout

Parmi les 21 API Météo-France publiées sur data.gouv.fr, je n'en ai trouvé **aucune qui renvoie la prévision d'une ville en JSON**. Les prévisions officielles sont des grilles de modèles (GRIB2, GeoTIFF) à traiter soi-même.

L'application doit donc combiner :

- les **API officielles Météo-France** pour la vigilance, la météo des forêts et l'avalanche ;
- **Open-Meteo** (gratuit, sans clé, usage non commercial) pour les prévisions par ville, calculées en partie à partir des modèles Météo-France AROME et ARPEGE.

L'application officielle utilise une API privée. Des bibliothèques tierces (`meteofrance-api`) s'en servent, mais elle n'est ni documentée ni ouverte, et peut être coupée sans préavis. Elle est **exclue** de ce cahier des charges, de même que l'extraction de clés depuis l'APK.

### Utilisateur visé

Un Français, application en français uniquement, qui peut voyager. À l'ouverture, l'application affiche la météo de sa position actuelle. Il peut aussi chercher d'autres villes, en France ou à l'étranger, et les mettre en favoris.

## 2. Analyse de l'existant

Source : application `fr.meteo` 8.8.0 sur Xiaomi 14T (Android 17), observée par ADB, et inspection de l'APK (`aapt2`, chaînes des DEX). Le code n'a pas été décompilé (JADX absent).

| Zone | Contenu observé |
|---|---|
| Aujourd'hui | Bandeau vigilance du département, temps, température, vent, bande horaire, pluie dans l'heure (4 niveaux), cartes vigilance J et J+1 |
| 15 Jours | Vent, rafales, risque de pluie, UV, ressenti, moments de la journée, min/max |
| Cartes | Radar pluie animé (Google Maps), satellite, carte des prévisions |
| Actualités | Actus météo et climat, liens vigilance et Climadiag, vidéos |
| Recherche | Recherche de ville, historique, position, favoris triables |
| Menu | Vigilance (métropole, outre-mer, Europe, monde), forêts, Vigieau, notifications, observations participatives, montagne (5 massifs), marine (côte, côte 7 j, large, grand large, bulletins spéciaux), paramètres |
| Notifications | Vigilance orange/rouge (5 départements max), quotidienne, géolocalisée |
| Astronomie | Phase de la lune (relevée dans l'APK : libellés de phase) |
| Widgets | 3 tailles (petit, moyen, grand), déclarés dans le manifeste |

Non observés : contenu de la carte des prévisions, météo des forêts, Vigieau, observations et paramètres.

Publicité et traceurs relevés : SDK Google Mobile Ads, permission `AD_ID`, consentement Didomi, Firebase. L'application clone n'en embarque aucun.

## 3. Faisabilité fonction par fonction

| Fonction | Verdict | Source gratuite | Écart avec l'original |
|---|---|---|---|
| Prévision horaire | Oui | Open-Meteo `/v1/meteofrance` (4 j) | Sortie de modèle, sans expertise des prévisionnistes : valeurs différentes possibles |
| 15 jours | Oui, avec réserve | Open-Meteo `/v1/forecast` (16 j) | Au-delà de 4 jours, ce ne sont plus les modèles Météo-France |
| Risque de pluie, UV, ressenti | Oui | Open-Meteo `/v1/forecast` | Probabilité et UV absents de l'endpoint Météo-France en horaire |
| Pluie dans l'heure | Partiel | Open-Meteo `minutely_15` (testé sur Lille) | Pas de 15 min au lieu de 5 à 10 min ; modèle et non radar |
| Vigilance J et J+1 | Oui | API Bulletin Vigilance (JSON + PNG, clé) | Outre-mer à vérifier |
| Vigilance Europe / monde | Lien seulement | meteoalarm.org, severeweather.wmo.int | Pas d'intégration native |
| Radar animé | Partiel | RainViewer (voir section 4) | 2 h passées, zoom 7 maximum, pas de prévision |
| Satellite | Oui | EUMETSAT EUMETView (WMS, testé) | Habillage différent ; absent des API Météo-France listées |
| Carte des prévisions | Oui | Open-Meteo sur une liste de villes, fond MapLibre | À dessiner soi-même |
| Phase de la lune | Oui | Calcul sur le téléphone, sans réseau | Aucun attendu |
| Lever et coucher du soleil | Oui | Open-Meteo `daily=sunrise,sunset` | Aucun attendu |
| Recherche de ville | Oui | geo.api.gouv.fr (France), géocodage Open-Meteo (monde) | Aucun |
| Favoris, historique, GPS | Oui | Local | Aucun |
| Notification quotidienne | Oui | WorkManager, local | Heure approximative |
| Alertes vigilance | Partiel | WorkManager, interrogation périodique | Pas de push : retard d'au moins 15 min possible, davantage si le système met l'application en veille |
| Alerte géolocalisée | Partiel | Idem, avec localisation en arrière-plan | Idem, plus une permission sensible |
| Météo des forêts | Oui | API Météo des Forêts (J+1, J+2, clé) | Aucun attendu |
| Restrictions d'eau | Oui | api.vigieau.gouv.fr (testé, sans clé) | Stabilité non garantie par une documentation lue |
| Montagne | Partiel | API Bulletin Avalanche (PDF, XML) + Open-Meteo | Pas le bulletin météo montagne rédigé |
| Marine | Partiel | Open-Meteo Marine ; API vagues et surcote (grilles) | **Bulletins rédigés (côte, large, spéciaux) non reproductibles** : lien vers meteofrance.com |
| Actualités, vidéos, Climadiag | Lien seulement | Navigateur / YouTube | Contenu éditorial non réutilisable |
| Observations participatives | **Non** | Aucune équivalente identifiée | Dépend du serveur privé `apicrowd.meteo.fr` |
| Pictogrammes et identité | **Non** (droits) | Jeu d'icônes dessiné pour l'application | Ne pas reprendre logo, nom, Marianne ni dessins |

## 4. Radar et pluie

Décision : **pas de serveur**. Tout se passe sur le téléphone.

- Radar : RainViewer. Sans clé, usage personnel ou éducatif, attribution obligatoire. Le 23/12/2026, le champ `nowcast` de leur JSON est vide : il n'y a donc pas d'images prévues.
- Pluie dans l'heure : Open-Meteo `minutely_15`.
- Les API officielles Données Radar et PIAF ne sont pas retenues : leur traitement était prévu sur un serveur.

## 5. Exigences

### Fonctionnelles

- **F1** Accueil : à chaque ouverture et à chaque retour au premier plan, position actuelle par défaut (mention "Ma position"), vigilance, temps actuel, 24 h, pluie prochaine heure.
- Pluie dans l'heure : une seule carte avec un graphique (courbe remplie, repères Faible, Modérée, Forte, pas de 15 min).
- **F2** 15 jours avec détail par moment de journée ; indiquer la source au-delà de J+4.
- **F3** Recherche de villes du monde entier, historique, favoris (ajout, retrait, tri). Une ville consultée ne remplace pas la position par défaut à l'ouverture suivante.
- **F9** Position : localisation approximative demandée au premier lancement. Si elle est refusée ou indisponible, afficher la dernière position connue avec son heure, sinon la recherche.
- **F10** Voyage : hors de France, prévisions par `/v1/forecast` (choix automatique du modèle), heure locale de la ville (`timezone=auto`), modules français masqués, lien meteoalarm.org en Europe. La pluie dans l'heure n'est affichée qu'en Europe centrale et en Amérique du Nord.
- **F4** Vigilance : carte J et J+1, détail par département et par phénomène.
- **F5** Cartes : radar, satellite, prévisions.
- **F6** Notifications vigilance (orange et rouge, 5 départements) et quotidienne.
- **F7** Modules secondaires : forêts, eau, montagne, marine.
- **F8** Paramètres : unités, heure de notification, clé API Météo-France, mentions des sources.

- **F11** Accueil, pour le lieu consulté, sur le modèle de la page météo du Home Assistant de l'utilisateur :
  - carte soleil et lune : **portage de Horizon Card** (MIT, commit faed495, portage de référence dans `outils/horizon_card.py`) : lever, coucher, courbe, soleil, lune placée selon azimut et élévation, aube, midi solaire, crépuscule ;
  - carte Éphéméride : date, fête du jour (calendrier français embarqué), nom de la phase et lune dessinée comme dans Horizon Card ;
  - calculs astronomiques sur le téléphone (Horizon Card utilise `suncalc3` en JavaScript : choisir un équivalent Kotlin ou le porter, licence à vérifier) ;
  - afficher la mention de droits MIT (`maquettes/tiers/horizon-card-LICENSE.txt`) dans "Sources et licences".

- **F12** Icônes météo pleines et en couleur, dessinées pour l'application (`maquettes/icones/`) : soleil, nuit, éclaircies, nuit nuageuse, couvert, brouillard, pluie, averses, orage, neige. Correspondance avec les codes météo WMO d'Open-Meteo à écrire au lot 1.

### Non fonctionnelles

- Aucune publicité, aucun traceur, aucun SDK d'analyse, aucun compte.
- Hors ligne : dernière prévision en cache, avec son heure affichée.
- Permissions : Internet, notifications, localisation approximative. Localisation en arrière-plan uniquement si l'alerte géolocalisée est activée.
- `minSdk` 26 (l'original exige 32), `targetSdk` 36 ou plus.
- Texte en français, mode sombre, lecteur d'écran, couleurs de vigilance toujours doublées d'un libellé.

## 6. Architecture technique

**Choix recommandé : Kotlin + Jetpack Compose**, pour les tâches de fond et les notifications sur une application uniquement Android. Flutter (déjà installé sur ce poste) reste une option valable.

| Besoin | Brique |
|---|---|
| Interface | Compose, Material 3 |
| Réseau | Ktor ou Retrofit + kotlinx.serialization |
| Cache | Room, DataStore |
| Tâches de fond | WorkManager |
| Cartes | MapLibre + tuiles OpenFreeMap (sans clé, attribution requise) |
| Localisation | `LocationManager` Android |
| Nom du lieu | geo.api.gouv.fr par coordonnées (France), `Geocoder` Android ailleurs (à valider sur le téléphone) |

Couches : `ui` -> `domain` (modèles indépendants des fournisseurs) -> `data` (un client par fournisseur derrière une interface). Changer de source ne doit pas toucher l'interface.

### Clé API Météo-France

Créer un compte sur portail-api.meteofrance.fr et souscrire aux API voulues. **Ne jamais compiler la clé dans l'APK.** La saisir dans les paramètres. Sans serveur, en cas de diffusion à d'autres personnes, chacune doit créer et saisir sa propre clé.

## 7. Conditions d'utilisation

| Service | Condition connue |
|---|---|
| Open-Meteo | Non commercial, sans pub ni abonnement ; 10 000 appels/jour, 5 000/h, 600/min ; attribution CC BY 4.0 |
| Vigilance | 60 requêtes/min |
| Radar | 850 requêtes / 5 min |
| Météo des forêts | 100 requêtes/min |
| RainViewer | Usage personnel, mention "Weather data by RainViewer" avec lien |
| EUMETSAT, OpenFreeMap / OSM | Attribution |

À vérifier à l'inscription : licence et formule d'attribution Météo-France, durée de validité de la clé, quotas affichés dans "Mes API".

## 8. Plan de réalisation

| Lot | Contenu | Critère d'acceptation |
|---|---|---|
| 0. Validation | Compte portail, un appel réussi par API retenue, formats notés | Réponses réelles enregistrées comme jeux de test |
| 1. Socle | Projet, modèles, client Open-Meteo, cache | Tests unitaires du décodage verts |
| 2. Accueil et recherche | F1, F3, F9, F10, F11 | Position affichée à l'ouverture ; prévision correcte pour 3 villes dont 1 à l'étranger (position simulée) ; refus de localisation géré ; mode avion lisible |
| 3. 15 jours et vigilance | F2, F4 | Couleurs identiques à vigilance.meteofrance.fr le même jour |
| 4. Cartes | F5 avec RainViewer et EUMETSAT | Animation fluide sur le Xiaomi 14T |
| 5. Notifications | F6 | Notification reçue après une nuit, application fermée |
| 6. Modules secondaires | F7, F8 | Chaque écran cite sa source |
| 7. Finition | Accessibilité, icônes, APK signé | Aucune requête vers un domaine hors section 3 (contrôle réseau) |

Version utilisable au quotidien : lots 0 à 3.

## 9. Risques

- Open-Meteo sans garantie de disponibilité : garder l'interface fournisseur remplaçable.
- Publication sur un store sous un compte d'entreprise ou avec revenus : revoir les licences Open-Meteo et RainViewer.
- Économie de batterie HyperOS : prévoir un écran expliquant l'autorisation de démarrage automatique.
- Ne pas présenter l'application comme officielle ; les alertes renvoient toujours vers vigilance.meteofrance.fr.

## 10. Sources

- https://www.data.gouv.fr/organizations/meteo-france/dataservices
- https://www.data.gouv.fr/dataservices/api-bulletin-vigilance
- https://www.data.gouv.fr/dataservices/api-donnees-radar
- https://www.data.gouv.fr/dataservices/api-meteo-des-forets
- https://confluence-meteofrance.atlassian.net/wiki/spaces/OpenDataMeteoFrance/pages/1426423810
- https://open-meteo.com/en/terms et https://open-meteo.com/en/docs/meteofrance-api
- https://www.rainviewer.com/api.html
- https://openfreemap.org/
- https://pypi.org/project/meteofrance-api

## 11. Fiabilité mesurée (2025 et 2026, 10 stations)

En combinant plusieurs modèles gratuits, l'erreur baisse par rapport au choix automatique d'Open-Meteo : température 0,95 °C contre 1,12 °C à J+1, 1,61 contre 1,87 à J+5.
Détail dans `docs/fiabilite.md`, réglages dans `docs/reference/modeles.md`.
