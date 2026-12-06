// Módulo de dados: Room + SQLCipher, preferências, arquivos, backup e sincronização.
import java.util.Properties
plugins {
    alias(libs.plugins.android.library)
    alias(libs.plugins.kotlin.serialization)
    alias(libs.plugins.ksp)
    alias(libs.plugins.hilt)
    alias(libs.plugins.room)
    alias(libs.plugins.kover)
}

val localProps =
    Properties().apply {
        val f = rootProject.file("local.properties")
        if (f.exists()) f.inputStream().use { load(it) }
    }

fun localProp(name: String): String = (localProps.getProperty(name) ?: System.getenv(name) ?: "").replace("\"", "")

android {
    namespace = "br.app.contacerta.data"
    compileSdk {
        version =
            release(libs.versions.compileSdk.get().toInt()) {
                minorApiLevel = libs.versions.compileSdkMinor.get().toInt()
            }
    }

    defaultConfig {
        minSdk = libs.versions.minSdk.get().toInt()
        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
        consumerProguardFiles("consumer-rules.pro")
        buildConfigField("String", "SUPABASE_URL", "\"${localProp("SUPABASE_URL")}\"")
        buildConfigField("String", "SUPABASE_ANON_KEY", "\"${localProp("SUPABASE_ANON_KEY")}\"")
        buildConfigField("String", "GOOGLE_WEB_CLIENT_ID", "\"${localProp("GOOGLE_WEB_CLIENT_ID")}\"")
    }

    buildFeatures { buildConfig = true }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    testOptions {
        unitTests {
            isIncludeAndroidResources = true
            isReturnDefaultValues = true
        }
    }
}

room {
    schemaDirectory("$projectDir/schemas")
}

dependencies {
    api(project(":domain"))

    implementation(libs.androidx.core.ktx)
    implementation(libs.hilt.android)
    ksp(libs.hilt.compiler)

    implementation(libs.room.runtime)
    implementation(libs.room.ktx)
    implementation(libs.room.paging)
    ksp(libs.room.compiler)
    implementation(libs.sqlcipher.android)
    implementation(libs.androidx.sqlite)
    implementation(libs.datastore.preferences)
    implementation(libs.work.runtime)
    implementation(libs.paging.runtime)
    implementation(libs.kotlinx.coroutines.android)
    // `api`: RemotoSync expõe JsonObject na API pública do módulo.
    api(libs.kotlinx.serialization.json)
    implementation(libs.timber)
    implementation(libs.poi)
    implementation(platform(libs.supabase.bom))
    implementation(libs.supabase.auth)
    implementation(libs.supabase.postgrest)
    implementation(libs.supabase.functions)
    implementation(libs.ktor.client.okhttp)
    implementation(libs.hilt.work)
    ksp(libs.androidx.hilt.compiler)

    testImplementation(libs.junit4)
    testImplementation(libs.kotlin.test)
    testImplementation(libs.kotlinx.coroutines.test)
    testImplementation(libs.robolectric)
    testImplementation(libs.androidx.test.core)
    testImplementation(libs.room.testing)
    testImplementation(libs.work.testing)

    androidTestImplementation(libs.androidx.test.junit)
    androidTestImplementation(libs.androidx.test.runner)
    androidTestImplementation(libs.kotlin.test)
    androidTestImplementation(libs.room.testing)
    androidTestImplementation(libs.kotlinx.coroutines.test)
}

// T134 — teste de convergência contra o Supabase local (`npx supabase start`). Fica fora do build normal e
// só entra quando a tarefa `syncIntegrationTest` é pedida: o source set é somado aos testes de JVM, os outros
// testes são filtrados e as chaves locais vêm de `npx supabase status -o env` (nunca do repositório).
val integracaoSync = gradle.startParameter.taskNames.any { it.endsWith("syncIntegrationTest") }
if (integracaoSync) {
    android.sourceSets.getByName("test").kotlin.srcDir("src/syncIntegrationTest/kotlin")
    val windows = System.getProperty("os.name").lowercase().contains("windows")
    val statusSupabase =
        providers
            .exec {
                commandLine(
                    if (windows) {
                        listOf(
                            "cmd",
                            "/c",
                            "npx",
                            "supabase",
                            "status",
                            "-o",
                            "env",
                        )
                    } else {
                        listOf("npx", "supabase", "status", "-o", "env")
                    },
                )
                workingDir = rootDir
            }.standardOutput.asText
    tasks.withType<Test>().configureEach {
        if (name == "testDebugUnitTest") {
            filter.setIncludePatterns("*SyncConvergenciaTest*")
            outputs.upToDateWhen { false }
            doFirst {
                val env =
                    statusSupabase.get().lines().mapNotNull { linha ->
                        linha.split("=", limit = 2).takeIf { it.size == 2 }?.let { it[0].trim() to it[1].trim().trim('"') }
                    }.toMap()
                systemProperty("supabase.url", env["API_URL"] ?: "http://127.0.0.1:54321")
                systemProperty("supabase.anon", env["ANON_KEY"].orEmpty())
                systemProperty("supabase.service", env["SERVICE_ROLE_KEY"].orEmpty())
                systemProperty("supabase.mailpit", env["MAILPIT_URL"] ?: "http://127.0.0.1:54324")
            }
        }
    }
}
tasks.register("syncIntegrationTest") {
    group = "verification"
    description = "Convergência da sincronização contra o Supabase local (T134)."
    dependsOn("testDebugUnitTest")
}
