// Macrobenchmark e geração do Baseline Profile (T165, SC-005). Roda num aparelho ou emulador conectado:
//   ./gradlew :benchmark:connectedBenchmarkReleaseAndroidTest      (medições)
//   ./gradlew :app:generateBaselineProfile                          (gera app/src/main/generated/baselineProfiles)
plugins {
    alias(libs.plugins.android.test)
    alias(libs.plugins.baselineprofile)
}

android {
    namespace = "br.app.contacerta.benchmark"
    compileSdk {
        version =
            release(libs.versions.compileSdk.get().toInt()) {
                minorApiLevel = libs.versions.compileSdkMinor.get().toInt()
            }
    }

    defaultConfig {
        // Baseline Profile exige API 28+; o Macrobenchmark mede a partir da 23.
        minSdk = 28
        targetSdk = libs.versions.targetSdk.get().toInt()
        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
    }

    targetProjectPath = ":app"

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
}

baselineProfile {
    useConnectedDevices = true
}

dependencies {
    implementation(libs.androidx.test.junit)
    implementation(libs.uiautomator)
    implementation(libs.benchmark.macro.junit4)
}
