// Build raiz do ContaCerta: plugins declarados via catálogo e quality gates comuns
// (ktlint, detekt, Kover) aplicados aos três módulos — ver plan.md e constituição.
plugins {
    alias(libs.plugins.android.application) apply false
    alias(libs.plugins.android.library) apply false
    alias(libs.plugins.android.test) apply false
    alias(libs.plugins.baselineprofile) apply false
    alias(libs.plugins.kotlin.jvm) apply false
    alias(libs.plugins.kotlin.compose) apply false
    alias(libs.plugins.kotlin.serialization) apply false
    alias(libs.plugins.ksp) apply false
    alias(libs.plugins.hilt) apply false
    alias(libs.plugins.room) apply false
    alias(libs.plugins.roborazzi) apply false
    alias(libs.plugins.kover)
    alias(libs.plugins.detekt)
    alias(libs.plugins.ktlint) apply false
}

apply(from = "gradle/codigo-limpo.gradle.kts")
apply(from = "gradle/pecas-visuais.gradle.kts")

subprojects {
    apply(plugin = "org.jlleitschuh.gradle.ktlint")
    apply(plugin = "io.gitlab.arturbosch.detekt")

    extensions.configure<io.gitlab.arturbosch.detekt.extensions.DetektExtension> {
        buildUponDefaultConfig = true
        config.setFrom(rootProject.files("config/detekt/detekt.yml"))
        parallel = true
    }
}

dependencies {
    kover(project(":domain"))
    kover(project(":data"))
    kover(project(":app"))
}

// Princípio III: cobertura mínima de 90% no domínio e 70% no projeto.
kover {
    reports {
        filters {
            excludes {
                classes(
                    "*_Factory*",
                    "*_HiltModules*",
                    "*Hilt_*",
                    "*_Impl*",
                    "*ComposableSingletons*",
                    "*.BuildConfig",
                    "*.R",
                    "*.R$*",
                )
                annotatedBy("androidx.compose.runtime.Composable", "dagger.Module")
            }
        }
        verify {
            rule("Cobertura total") {
                minBound(70)
            }
        }
    }
}

project(":domain") {
    plugins.withId("org.jetbrains.kotlinx.kover") {
        extensions.configure<kotlinx.kover.gradle.plugin.dsl.KoverProjectExtension> {
            reports {
                verify {
                    rule("Cobertura do domínio") {
                        minBound(90)
                    }
                }
            }
        }
    }
}
