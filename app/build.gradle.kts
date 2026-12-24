import java.util.Properties

plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.compose)
}

// Créé et gardé par l'utilisateur, hors du dépôt (voir docs/LIVRAISON.md).
val signature = File(System.getProperty("user.home"), ".config/meteolibre/signature.properties")

android {
    namespace = "fr.meteolibre.app"
    compileSdk = 37
    defaultConfig {
        applicationId = "fr.meteolibre.app"
        minSdk = 26
        targetSdk = 37
        versionCode = 15
        versionName = "1.2.4"
    }
    buildFeatures { compose = true }
    if (signature.exists()) {
        val p = Properties().apply { signature.inputStream().use(::load) }
        signingConfigs.create("livraison") {
            storeFile = File(p.getProperty("storeFile"))
            storePassword = p.getProperty("storePassword")
            keyAlias = p.getProperty("keyAlias")
            keyPassword = p.getProperty("keyPassword")
        }
        buildTypes.getByName("release").signingConfig = signingConfigs.getByName("livraison")
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    lint { abortOnError = true }
}

dependencies {
    implementation(project(":core"))
    implementation(platform(libs.compose.bom))
    implementation(libs.compose.ui)
    implementation(libs.compose.material3)
    implementation(libs.activity.compose)
    implementation(libs.compose.preview)
    implementation(libs.lifecycle.viewmodel)
    implementation(libs.lifecycle.runtime)
    implementation(libs.core.ktx)
    implementation(libs.maplibre)
    implementation(libs.work)
    testImplementation(libs.coroutines.test)
    debugImplementation(libs.compose.tooling)
    testImplementation(libs.junit)
}
