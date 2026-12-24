# MétéoLibre

Application météo pour Android, en français, sans publicité, sans traceur, sans compte et sans serveur.

## Télécharger

**[Télécharger l'application (APK, environ 60 Mo)](https://github.com/gaetan-cordonnier/meteo-libre/releases/latest/download/MeteoLibre.apk)**

**Version minimale : Android 8.0** (Oreo, API 26).

Ni git ni compte GitHub : ouvrez ce lien sur le téléphone, puis suivez [les étapes d'installation](#installer-sur-son-téléphone).

## Aperçu

<p>
  <img src="docs/captures/accueil.png" width="260" alt="Accueil : temps actuel à Paris, heures à venir et 15 jours">
  <img src="docs/captures/soleil-eau.png" width="260" alt="Pluie dans l'heure, restrictions d'eau et course du soleil">
  <img src="docs/captures/cartes.png" width="260" alt="Carte des prévisions en France">
</p>

## Ce qu'elle affiche

- Le temps qu'il fait, les heures à venir et 15 jours de prévisions.
- La pluie dans l'heure.
- La vigilance Météo-France, avec notifications.
- Les restrictions d'eau, le soleil, la lune et les prénoms fêtés du jour.
- Des cartes : radar, satellite et prévisions.
- La mer et les marées, la montagne et le risque d'avalanche, la météo des forêts.
- La position de la station spatiale internationale, son prochain passage à moins de 500 km et le prochain visible à l'œil nu.

La position actuelle est utilisée à l'ouverture. Vous pouvez aussi chercher une ville et l'ajouter aux favoris.

## Installer sur son téléphone

Aucune connaissance technique n'est nécessaire. Il faut un téléphone ou une tablette sous **Android 8.0 ou plus récent**. L'application n'est pas sur le Play Store.

1. Sur le téléphone, [téléchargez l'application](https://github.com/gaetan-cordonnier/meteo-libre/releases/latest/download/MeteoLibre.apk). Les notes et les versions précédentes sont sur la [page des versions](https://github.com/gaetan-cordonnier/meteo-libre/releases).
2. Ouvrez le fichier depuis la notification de téléchargement ou le dossier **Téléchargements**.
3. Android bloque d'abord l'installation : touchez **Paramètres** dans le message, autorisez l'application utilisée (navigateur ou gestionnaire de fichiers), revenez en arrière, puis touchez **Installer**. Vous pouvez retirer cette autorisation ensuite.
4. Au premier lancement, autorisez la position. Si vous refusez, choisissez une ville dans l'onglet **Villes**.
5. Pour la vigilance, ajoutez votre clé Météo-France (voir ci-dessous).

Les intitulés varient un peu selon la marque du téléphone.

**Mettre à jour :** installez la nouvelle version par-dessus. Favoris, réglages et clé sont conservés.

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

La clé reste sur votre téléphone et n'est envoyée qu'à Météo-France. Ne la partagez pas. Les intitulés du portail peuvent changer.

## Régler l'application

Tout se trouve dans le menu ☰, puis **Paramètres** :

- **Notifications** : vigilance orange et rouge, résumé quotidien. La vérification est périodique, une alerte peut arriver avec du retard. Sur certains téléphones (Xiaomi par exemple), autorisez aussi le démarrage automatique de l'application.
- **Affichage** : unités, thème clair, sombre ou du système, couleur claire et couleur sombre au choix, photo selon la météo dans la première carte, station spatiale, fête du jour.
- **Accessibilité** (désactivée par défaut) : taille du texte (grande, très grande), contraste renforcé, noir et blanc. La taille s'ajoute à celle réglée dans Android.
- **Ordre des tuiles de l'accueil** : gardez le doigt sur la poignée d'une tuile, puis faites-la glisser. La première carte reste en tête.

## Vie privée

- Ni compte, ni publicité, ni outil d'analyse, ni serveur propre à l'application.
- La position demandée est approximative. Elle est envoyée aux services qui en ont besoin pour répondre (prévisions, commune, restrictions d'eau). Si la commune ne peut pas être nommée, le service de géolocalisation d'Android est utilisé.
- La position en arrière-plan n'est demandée que si vous activez l'alerte géolocalisée.
- La liste vérifiée des domaines contactés est dans [docs/reference/api.md](docs/reference/api.md#domaines-contactés).

## Limites

- Les prévisions viennent d'Open-Meteo. Ce n'est pas l'application officielle de Météo-France.
- Les marées sont indicatives, et approximatives hors des ports couverts. Ne les utilisez pas pour naviguer.
- Pour toute situation dangereuse, référez-vous à [vigilance.meteofrance.fr](https://vigilance.meteofrance.fr).

## Technologies

| Domaine | Choix |
|---|---|
| Langage | Kotlin 2.5.0 |
| Interface | Jetpack Compose (BOM 2026.09.00), Material 3 |
| Asynchrone et données | coroutines 1.11.0, kotlinx.serialization 1.13.0 |
| Cartes | MapLibre Android 13.8.1, fond OpenFreeMap |
| Tâches en arrière-plan | WorkManager 2.12.0 |
| Construction | Gradle 9.9.4, Android Gradle Plugin 9.5.3, Java 17 comme cible |
| Versions d'Android | minimale 8.0 (API 26), visée API 37 |
| Tests | JUnit 4.13.2 |

Le code est en deux modules :

- `core/` : Kotlin pur, sans dépendance Android. Accès aux sources de données, calculs (soleil, lune, fêtes) et tests.
- `app/` : interface, position, notifications.

Les autres dossiers : `docs/` (spécifications et référence), `maquettes/` (maquettes d'écran), `scripts/` (vérification et essai sur téléphone).

## Compiler soi-même

Pour construire l'application à partir du code, avec votre propre signature.

1. Installez un **JDK 21** et le **SDK Android** (plateforme 37), par exemple avec [Android Studio](https://developer.android.com/studio).
2. Récupérez le code :

   ```sh
   git clone https://github.com/gaetan-cordonnier/meteo-libre.git
   cd meteo-libre
   ```

3. Si Android Studio ne l'a pas déjà fait, créez `local.properties` avec la ligne `sdk.dir=/chemin/vers/Android/Sdk`.
4. Sur le téléphone, activez les **options pour les développeurs** puis le **débogage USB**, et branchez-le.
5. Compilez et installez :

   ```sh
   ./gradlew :app:installDebug
   ```

   Pour un APK signé par vous, suivez [docs/LIVRAISON.md](docs/LIVRAISON.md).
6. Dans l'application, collez votre clé Météo-France.

**Aucune clé ne va dans le code ni dans l'APK** : chacun colle la sienne dans les paramètres. Les autres services n'en demandent pas.

Une application signée avec votre clé ne peut pas remplacer celle téléchargée ici : désinstallez d'abord celle-ci, ce qui efface la clé, les favoris et les réglages.

Pour vérifier une modification :

```sh
python3 scripts/check.py    # tests, lint et compilation
python3 scripts/device.py   # installe et lance sur un téléphone branché
```

## Sources des données et crédits

Open-Meteo (CC BY 4.0), Météo-France (Licence Ouverte), geo.api.gouv.fr, Vigieau, coefmaree.fr (IFREMER/PREVIMER, SHOM/REFMAR), RainViewer, EUMETSAT, OpenFreeMap, OpenStreetMap et wheretheiss.at. Contours des départements : IGN Admin Express, data.gouv.fr (ODbL), préparés par `scripts/contours.py`.

Les auteurs et licences des photos et de la silhouette de la station sont dans [CREDITS.txt](app/src/main/assets/fonds/CREDITS.txt). Tout est aussi indiqué dans l'application, sous **Sources et licences**.
