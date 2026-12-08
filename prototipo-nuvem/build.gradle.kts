// Protótipo descartável da spec 002 (fatia 2): verifica se os serviços de arquivos deixam atualizar um arquivo
// pelo seletor do Android. Fica só na branch prototipo/nuvem; não vai para a main nem para o ContaCerta.
plugins { alias(libs.plugins.android.application) }

android {
    namespace = "br.app.contacerta.testenuvem"
    compileSdk { version = release(libs.versions.compileSdk.get().toInt()) { minorApiLevel = libs.versions.compileSdkMinor.get().toInt() } }
    defaultConfig {
        applicationId = "br.app.contacerta.testenuvem"
        minSdk = 26
        targetSdk = libs.versions.targetSdk.get().toInt()
        versionCode = 1
        versionName = "1"
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
}

dependencies { implementation(libs.work.runtime) }
