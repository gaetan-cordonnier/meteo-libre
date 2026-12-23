# 01. Socle du projet

Projet Gradle à deux modules, `core` (Kotlin JVM) et `app` (Compose), qui passe check.py.

Dépend de : -. Modèle conseillé : sonnet.

## Lire
- `scripts/check.py`
- `scripts/device.py`

## Exigences
- applicationId `fr.meteolibre.app`, activité `.MainActivity`, minSdk 26, compileSdk et targetSdk = dernière plateforme stable installée (`~/Android/Sdk/platforms`).
- Versions dans `gradle/libs.versions.toml`, vérifiées sur les dépôts officiels et la matrice de compatibilité AGP, Gradle, Kotlin, Compose. Relevé du 23/12/2026 à confirmer : Gradle 9.9.4, AGP 9.5, Kotlin 2.5.0, Compose BOM 2026.12.00.
- JDK 21 (`/usr/lib/jvm/java-21-openjdk-amd64`). Wrapper Gradle committé. Aucune dépendance de publicité ou d'analyse.

## Tests
- Un test trivial dans `core` et un dans `app`.

## Fini quand
- `python3 scripts/check.py` affiche OK et chaque cas ci-dessus est testé.

## Décisions
- AGP 9.5.3 (Kotlin intégré : ne pas appliquer `org.jetbrains.kotlin.android`), Kotlin 2.5.0, compileSdk 37.
- Compose BOM 2026.09.00 : les versions suivantes exigent la plateforme 37.1, non installée.
