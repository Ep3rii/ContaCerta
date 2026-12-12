// Aplicativo Android (UI Compose + ViewModels).
plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.ksp)
    alias(libs.plugins.hilt)
    alias(libs.plugins.roborazzi)
    alias(libs.plugins.kover)
    alias(libs.plugins.baselineprofile)
}

// Versão do app: o release-please atualiza a linha marcada a cada release (docs/processo/releases-e-deploy.md).
val versaoApp = "1.12.0" // x-release-please-version

// versionCode derivado da versão semântica: 1.2.3 → 10203 (sempre cresce entre releases).
val codigoVersao =
    versaoApp.split(".").map(String::toInt).let { (major, minor, patch) -> major * 10_000 + minor * 100 + patch }

// Assinatura de produção: só existe no workflow de Release (secrets do ambiente "producao").
// Sem essas variáveis, o build release é assinado com a chave de debug (validação e benchmark).
val keystoreProducao: String? = System.getenv("CONTACERTA_KEYSTORE_FILE")

android {
    namespace = "br.app.contacerta"
    compileSdk {
        version =
            release(libs.versions.compileSdk.get().toInt()) {
                minorApiLevel = libs.versions.compileSdkMinor.get().toInt()
            }
    }

    defaultConfig {
        applicationId = "br.app.contacerta"
        minSdk = libs.versions.minSdk.get().toInt()
        targetSdk = libs.versions.targetSdk.get().toInt()
        versionCode = codigoVersao
        versionName = versaoApp
        testInstrumentationRunner = "br.app.contacerta.HiltTestRunner"
    }

    signingConfigs {
        if (keystoreProducao != null) {
            create("producao") {
                storeFile = file(keystoreProducao)
                storePassword = System.getenv("CONTACERTA_KEYSTORE_PASSWORD")
                keyAlias = System.getenv("CONTACERTA_KEY_ALIAS")
                keyPassword = System.getenv("CONTACERTA_KEY_PASSWORD")
            }
        }
    }

    buildTypes {
        release {
            isMinifyEnabled = true
            proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"), "proguard-rules.pro")
            // Sem a chave de produção (máquina local e CI), assina com a chave de debug para que o build
            // release (e o benchmarkRelease do Macrobenchmark) possa ser instalado. Releases publicados
            // sempre usam a chave "producao" do workflow de Release.
            signingConfig = signingConfigs.getByName(if (keystoreProducao != null) "producao" else "debug")
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    buildFeatures {
        compose = true
        buildConfig = true
    }

    testOptions {
        unitTests {
            isIncludeAndroidResources = true
            isReturnDefaultValues = true
        }
    }
}

dependencies {
    implementation(project(":domain"))
    implementation(project(":data"))

    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.navigationevent.compose)
    implementation(libs.androidx.lifecycle.runtime.compose)
    implementation(libs.androidx.lifecycle.viewmodel.compose)
    implementation(libs.androidx.lifecycle.process)
    implementation(libs.androidx.navigation.compose)
    implementation(platform(libs.compose.bom))
    implementation(libs.compose.ui)
    implementation(libs.compose.ui.tooling.preview)
    implementation(libs.compose.material3)
    implementation(libs.compose.material.icons)
    debugImplementation(libs.compose.ui.tooling)
    debugImplementation(libs.compose.ui.test.manifest)

    implementation(libs.hilt.android)
    ksp(libs.hilt.compiler)
    ksp(libs.kotlin.metadata.jvm)
    implementation(libs.hilt.lifecycle.viewmodel.compose)
    implementation(libs.paging.compose)
    implementation(libs.biometric)
    implementation(libs.hilt.work)
    ksp(libs.androidx.hilt.compiler)
    implementation(libs.work.runtime)
    implementation(libs.profileinstaller)
    baselineProfile(project(":benchmark"))
    implementation(libs.timber)

    testImplementation(libs.junit4)
    testImplementation(libs.kotlin.test)
    testImplementation(libs.kotlinx.coroutines.test)
    testImplementation(libs.paging.testing)
    testImplementation(libs.robolectric)
    testImplementation(libs.androidx.test.core)
    testImplementation(platform(libs.compose.bom))
    testImplementation(libs.compose.ui.test.junit4)
    testImplementation(libs.roborazzi)
    testImplementation(libs.roborazzi.compose)
    testImplementation(libs.roborazzi.junit)

    androidTestImplementation(platform(libs.compose.bom))
    androidTestImplementation(libs.compose.ui.test.junit4)
    androidTestImplementation(libs.compose.ui.test.junit4.accessibility)
    androidTestImplementation(libs.androidx.test.junit)
    androidTestImplementation(libs.androidx.test.runner)
    androidTestImplementation(libs.espresso.intents)
    androidTestImplementation(libs.hilt.android.testing)
    androidTestImplementation(libs.work.testing)
    kspAndroidTest(libs.hilt.compiler)
    kspAndroidTest(libs.kotlin.metadata.jvm)
    androidTestImplementation(libs.datastore.preferences)
    androidTestImplementation(libs.room.runtime)
}
