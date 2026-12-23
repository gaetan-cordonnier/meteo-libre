# MétéoLibre

Application météo pour Android, en français, sans publicité, sans traceur, sans compte et sans serveur.

## Ce qu'elle affiche

- Le temps qu'il fait, les heures à venir et 15 jours de prévisions.
- La pluie dans l'heure.
- La vigilance Météo-France, avec notifications.
- Les restrictions d'eau, le soleil et la lune.
- Les prénoms fêtés du jour, en bas de l'accueil, désactivables dans les paramètres.
- Des cartes : radar, satellite et prévisions.
- La mer et les marées, la montagne et le risque d'avalanche, la météo des forêts.
- La position de la station spatiale internationale, désactivable dans les paramètres.

Une photo selon la météo peut être activée dans les paramètres, derrière la carte du jour. L'ordre des autres tuiles de l'accueil s'y change aussi.

La position actuelle est utilisée à l'ouverture. Vous pouvez aussi chercher une ville et l'ajouter aux favoris.

## Installer

Il faut un téléphone sous **Android 8 ou plus récent**. L'application n'est pas sur le Play Store.

1. Sur le téléphone, ouvrez la [page de la dernière version](https://github.com/gaetan-cordonnier/meteo-libre/releases/latest).
2. Téléchargez le fichier qui se termine par `.apk` (environ 60 Mo).
3. Ouvrez le fichier téléchargé. Android demande d'autoriser l'installation d'applications depuis votre navigateur ou votre gestionnaire de fichiers : acceptez, puis touchez **Installer**.
4. Au premier lancement, autorisez la position. Si vous refusez, choisissez une ville dans l'onglet **Villes**.

Pour mettre à jour, installez la nouvelle version par-dessus : vos favoris, réglages et clé sont conservés.

## Compiler soi-même

Pour construire l'application à partir du code, avec votre propre signature et vos propres clés.

1. Installez un **JDK 21** et le **SDK Android** (plateforme 37), par exemple avec [Android Studio](https://developer.android.com/studio).
2. Récupérez le code :

   ```sh
   git clone https://github.com/gaetan-cordonnier/meteo-libre.git
   cd meteo-libre
   ```

3. Indiquez où se trouve le SDK, si Android Studio ne l'a pas déjà fait : créez `local.properties` avec la ligne `sdk.dir=/chemin/vers/Android/Sdk`.
4. Sur le téléphone, activez les **options pour les développeurs** puis le **débogage USB**, et branchez-le.
5. Compilez et installez :

   ```sh
   ./gradlew :app:installDebug
   ```

   Pour un APK optimisé et signé par vous, suivez [docs/LIVRAISON.md](docs/LIVRAISON.md).
6. Dans l'application, collez votre clé Météo-France (voir ci-dessous).

**Aucune clé ne va dans le code ni dans l'APK** : chacun colle la sienne dans les paramètres. Les autres services utilisés n'en demandent pas.

Une application signée avec votre clé ne peut pas remplacer celle téléchargée ici : désinstallez d'abord celle-ci, ce qui efface la clé, les favoris et les réglages.

## La clé Météo-France (gratuite)

La météo fonctionne sans clé. Il en faut une pour la **vigilance**, les **avalanches** et les **forêts**. Chaque personne crée la sienne.

### 1. Créer un compte

Sur [portail-api.meteofrance.fr](https://portail-api.meteofrance.fr), utilisez l'icône de connexion en haut à droite pour créer un compte, puis confirmez-le avec le courriel reçu.

### 2. S'abonner aux API

Ouvrez chaque page et choisissez **Souscrire à l'API gratuitement** :

- [Vigilance](https://portail-api.meteofrance.fr/web/fr/api/DonneesPubliquesVigilance)
- [Risque d'avalanche](https://portail-api.meteofrance.fr/web/fr/api/DonneesPubliquesBRA)
- [Météo des forêts](https://portail-api.meteofrance.fr/web/fr/api/DonneesPubliquesMeteoForets)

### 3. Générer la clé

Sur la page de l'API Vigilance, ouvrez la génération de token, choisissez le type **API Key** et indiquez la durée en secondes. Le maximum annoncé par Météo-France est de 3 ans, soit `94608000`. Copiez la clé en entier : elle est très longue.

L'application ne demande **qu'une seule clé**. Une fois abonné aux trois API, la même clé les ouvre.

### 4. La coller dans l'application

Ouvrez le menu ☰, puis **Paramètres**, et sous **Clé API Météo-France** touchez **Coller**. La date d'expiration s'affiche. L'application vous prévient 30 jours avant.

La clé reste sur votre téléphone et n'est envoyée qu'à Météo-France. Ne la partagez pas.

Les intitulés du portail peuvent changer.

## Notifications

Activez-les dans **Paramètres**. La vérification est périodique : une alerte peut arriver avec du retard. Sur certains téléphones (Xiaomi par exemple), autorisez aussi le démarrage automatique de l'application, sinon les alertes peuvent ne pas arriver.

## Limites

- Les prévisions viennent d'Open-Meteo. Ce n'est pas l'application officielle de Météo-France.
- Les marées sont indicatives, et approximatives hors des ports couverts. Ne les utilisez pas pour naviguer.
- Pour toute situation dangereuse, référez-vous à [vigilance.meteofrance.fr](https://vigilance.meteofrance.fr).

## Sources des données

Open-Meteo (CC BY 4.0), Météo-France (Licence Ouverte), geo.api.gouv.fr, Vigieau, coefmaree.fr (IFREMER/PREVIMER, SHOM/REFMAR), RainViewer, EUMETSAT, OpenFreeMap, OpenStreetMap et wheretheiss.at. Le détail est dans l'application, sous **Sources et licences**.

## Changer les photos de fond

La photo apparaît dans la première carte d'« Aujourd'hui ». Les fichiers sont dans `app/src/main/assets/fonds/`, au format JPEG. Le nom dit quand chacun s'affiche :

| Fichier | Affiché |
|---|---|
| `pluie.jpg`, `orage.jpg`, `neige.jpg`, `brouillard.jpg`, `couvert.jpg`, `soleil.jpg`, `nuit.jpg` | selon le temps du moment |

Sans fichier, la couleur unie habituelle reste. Une image horizontale d'environ 1 200 × 900 pixels convient, sujet au centre. Mettez à jour `CREDITS.txt`, augmentez `versionCode`, puis recompilez.

## Développer

```sh
python3 scripts/check.py    # tests, lint et compilation
python3 scripts/device.py   # installe et lance sur un téléphone branché
```

Signature et publication d'un APK : voir [docs/LIVRAISON.md](docs/LIVRAISON.md).
