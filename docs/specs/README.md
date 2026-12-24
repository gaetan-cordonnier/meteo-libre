# Specs

Une spec par session : `/spec NN`, puis `/livrer`, puis `/clear`. Version utilisable au quotidien après la spec 17.

| N | Titre | Dépend de | Modèle | État |
|---|---|---|---|---|
| 01 | Socle du projet | - | sonnet | fait (essai téléphone en attente) |
| 02 | Modèles et contrats du domaine | 01 | sonnet | fait (essai téléphone en attente) |
| 03 | Prévisions Open-Meteo | 02 | opus | fait |
| 04 | Codes météo | 02 | sonnet | fait |
| 05 | Thème et icônes | 01 | sonnet | fait (essai téléphone en attente) |
| 06 | Cache hors ligne | 03 | sonnet | fait |
| 07 | Accueil | 03 04 05 06 | sonnet | fait (essai téléphone en attente) |
| 08 | Pluie dans l'heure | 07 | sonnet | fait (essai téléphone en attente) |
| 09 | Position au lancement | 07 | sonnet | fait (essai téléphone en attente) |
| 10 | Recherche et favoris | 09 | sonnet | fait (essai téléphone en attente) |
| 11 | Quinze jours | 07 | sonnet | fait (écran à vérifier) |
| 12 | Voyage | 09 10 11 | sonnet | fait (écran à vérifier) |
| 13 | Calculs astronomiques | 02 | opus | fait |
| 14 | Cartes soleil et éphéméride | 07 13 | sonnet | fait (écran à vérifier) |
| 15 | Paramètres et sources | 07 | sonnet | fait (écran à vérifier) |
| 16 | Vigilance : données | 02 15 | opus | fait |
| 17 | Vigilance : écran | 16 | sonnet | fait |
| 18 | Radar | 07 | sonnet | fait |
| 19 | Satellite et carte des prévisions | 18 | sonnet | fait |
| 20 | Notifications | 17 | sonnet | fait (essai téléphone en attente) |
| 21 | Forêts et eau | 17 | sonnet | fait (écran à vérifier) |
| 22 | Montagne et marine | 07 | sonnet | fait (écran à vérifier) |
| 23 | Finition et livraison | 01 à 22 | opus | fait (essai téléphone en attente) |
| 24 | Carte de la neige au sol | 19 | sonnet | à faire |
| 25 | Carte des points chauds (feux) | 19 | sonnet | à faire |
| 26 | Carte des plages | 19 | sonnet | à faire |
| 27 | Stations de ski | 24 | sonnet | à faire |

## Ajouts après la spec 23 (version 0.2.0)
- Version 1.2.4 : choix « 1 h / 24 h » dans la carte pluie (courbe affinée), interrupteur « Utiliser ma position » sans nouvelle demande après un refus, retour vers « Aujourd'hui », image satellite à jour avec son heure, plus de plantage sur un lien sans navigateur.
- Version 1.2.3 : première carte plus basse, avec l'indice UV face à la date, le min / max à côté de la température, le vent et les rafales dans deux encadrés côte à côte.
- Version 1.2.2 : première carte avec min / max en grand et indice UV à gauche, vent et rafales à droite ; accueil plus aéré avec un filigrane météo ; barre du bas plus contrastée.
- Version 1.2.1 : rafales en jaune dès 30 km/h, orange dès 50, rouge dès 80 (remplace les seuils de la 1.2.0).
- Version 1.2.0 : pictogrammes et flèche du vent sur la première carte, rafales en jaune (50 km/h), orange (80) et rouge (100), carte de vigilance dans son onglet, cartes non orientables, villes de la carte des prévisions qui se révèlent en zoomant, icônes météo détaillées et icône du jour calculée sur les heures de journée, filigranes sur les pages montagne, mer, forêts et restrictions d'eau, seize photos de fond (une par temps, de jour et de nuit). Radar lu en boucle dès l'ouverture (sauf animations coupées), départements listés sous la carte de vigilance en noir et blanc ou contraste renforcé, MapLibre en variante OpenGL (la variante Vulkan plantait sur les appareils sans Vulkan). Vérifié sur un émulateur Android 8.0.
- Marées dans Météo marine (coefmaree.fr ; ailleurs, horaires approximatifs d'Open-Meteo, avec lien SHOM pour Boulogne, Calais, Dunkerque) : écran à vérifier.
- Rappels d'expiration de la clé Météo-France (bandeau et notification) : testés dans core, pas encore vus à l'écran.
- Carte des restrictions d'eau (jauge à 4 niveaux) sur l'accueil, sous la pluie dans l'heure.
- Version 0.3.0 : l'onglet « 15 jours » est remplacé par une carte à faire glisser sur l'accueil, sans mention du modèle Météo-France (remplace ce point de la spec d'origine).
- Version 1.1.0 : cinq couleurs claires et cinq sombres, accessibilité (taille du texte, contraste, noir et blanc), photos de nuit couverte et pluvieuse, prochains passages de la station spatiale, roues de chargement, tuiles à faire glisser.
- Version 1.0.0 : photo selon la météo dans la première carte, illustrations à côté des titres, icônes du menu et sources en bas, tuiles de l'accueil réordonnables, fête du jour en option, silhouette de la station.
- Version 0.4.0 : photo selon la météo, au choix, dans la première carte d'« Aujourd'hui » (app/src/main/assets/fonds/, voir README) et station spatiale en bas d'« Aujourd'hui », désactivable.
