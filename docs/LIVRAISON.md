# Livraison : APK signé

La clé de signature est à vous. Ne la mettez pas dans le dépôt et ne la montrez à personne. Sauvegardez-la : sans elle, aucune mise à jour ne pourra remplacer l'application installée.

## Une seule fois

Dans un terminal à vous (les mots de passe sont demandés à la saisie) :

```sh
mkdir -p ~/.config/meteolibre
keytool -genkeypair -keystore ~/.config/meteolibre/meteolibre.jks -alias meteolibre -keyalg RSA -keysize 4096 -validity 10000
```

Créez ensuite `~/.config/meteolibre/signature.properties` avec un éditeur :

```properties
storeFile=/home/VOTRE_NOM/.config/meteolibre/meteolibre.jks
storePassword=...
keyAlias=meteolibre
keyPassword=...
```

Puis `chmod 600 ~/.config/meteolibre/signature.properties`.

## À chaque version

```sh
./gradlew :app:assembleRelease
```

APK : `app/build/outputs/apk/release/app-release.apk`. Augmentez `versionCode` dans `app/build.gradle.kts` avant chaque mise à jour.

Pour publier, le fichier joint à la version GitHub doit s'appeler exactement `MeteoLibre.apk` : le lien de téléchargement du README en dépend.

```sh
cp app/build/outputs/apk/release/app-release.apk build/MeteoLibre.apk
gh release create vX.Y.Z build/MeteoLibre.apk --title "MétéoLibre X.Y.Z"
```

## Première installation de la version signée

La version de développement porte une autre signature : désinstallez-la d'abord. La clé Météo-France, les favoris et les réglages sont alors effacés et à saisir de nouveau.
