import org.jetbrains.compose.desktop.application.dsl.TargetFormat

plugins {
    alias(libs.plugins.kotlinMultiplatform)
    alias(libs.plugins.composeMultiplatform)
    alias(libs.plugins.composeCompiler)
    alias(libs.plugins.composeHotReload)
}

kotlin {
    jvm()
    
    sourceSets {
        commonMain.dependencies {
            implementation(libs.compose.runtime)
            implementation(libs.compose.foundation)
            implementation(libs.compose.material3)
            implementation(libs.compose.ui)
            implementation(libs.compose.components.resources)
            implementation(libs.compose.uiToolingPreview)
            implementation(libs.androidx.lifecycle.viewmodelCompose)
            implementation(libs.androidx.lifecycle.runtimeCompose)
        }
        commonTest.dependencies {
            implementation(libs.kotlin.test)
        }
        jvmMain.dependencies {
            implementation(compose.desktop.currentOs)
            implementation(libs.kotlinx.coroutinesSwing)

            // Database dependencies (Fixed Versions!)
            implementation("org.jetbrains.exposed:exposed-core:0.50.1")
            implementation("org.jetbrains.exposed:exposed-dao:0.50.1")
            implementation("org.jetbrains.exposed:exposed-jdbc:0.50.1")
            implementation("org.xerial:sqlite-jdbc:3.45.3.0")
            implementation(compose.materialIconsExtended)
        }
    }
}


compose.desktop {
    application {
        mainClass = "com.pulse.app.MainKt"

        nativeDistributions {
            targetFormats(TargetFormat.Dmg, TargetFormat.Msi, TargetFormat.Deb)
            packageName = "com.pulse.app"
            packageVersion = "1.0.0"
        }
    }
}
