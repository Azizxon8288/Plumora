import org.jetbrains.kotlin.gradle.dsl.JvmTarget

// Shared app code for Android and iOS: data, ads, audio and ui layers.
plugins {
    alias(libs.plugins.kotlin.multiplatform)
    alias(libs.plugins.android.kotlin.multiplatform.library)
    alias(libs.plugins.compose.multiplatform)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.kotlin.serialization)
}

kotlin {
    android {
        namespace = "uz.tayanch.candy.shared"
        compileSdk {
            version = release(libs.versions.android.compileSdk.get().toInt()) {
                minorApiLevel = libs.versions.android.compileSdkMinor.get().toInt()
            }
        }
        minSdk = libs.versions.android.minSdk.get().toInt()
        androidResources {
            enable = true
        }
        // JVM tests for the shared code (commonTest), run with testAndroidHostTest.
        withHostTest {}
        compilerOptions {
            jvmTarget.set(JvmTarget.fromTarget(libs.versions.jvm.target.get()))
        }
    }

    listOf(iosArm64(), iosSimulatorArm64()).forEach { target ->
        target.binaries.framework {
            baseName = "ComposeApp"
            isStatic = true
        }
    }

    sourceSets {
        commonMain.dependencies {
            implementation(project(":engine"))

            implementation(libs.compose.runtime)
            implementation(libs.compose.foundation)
            implementation(libs.compose.ui)
            implementation(libs.compose.material3)
            implementation(libs.compose.components.resources)

            implementation(libs.jetbrains.lifecycle.viewmodel.compose)
            implementation(libs.jetbrains.lifecycle.runtime.compose)
            implementation(libs.jetbrains.navigation.compose)
            implementation(libs.jetbrains.navigationevent.compose)

            implementation(libs.kotlinx.coroutines.core)
            implementation(libs.kotlinx.serialization.json)

            implementation(project.dependencies.platform(libs.koin.bom))
            implementation(libs.koin.core)
            implementation(libs.koin.compose)
            implementation(libs.koin.compose.viewmodel)

            implementation(libs.androidx.datastore.preferences.core)
        }
        androidMain.dependencies {
            // The official Google Mobile Ads SDK and User Messaging Platform (consent).
            implementation(libs.google.mobile.ads)
            implementation(libs.google.ump)
        }
        commonTest.dependencies {
            implementation(libs.kotlin.test)
            implementation(libs.kotlinx.coroutines.test)
        }
    }
}

compose.resources {
    packageOfResClass = "uz.tayanch.candy.resources"
    publicResClass = false
}

// The JVM host tests read the shipped level file straight from the sources. The balance bot
// plays every level hundreds of times, so it runs only on request:
//   ./gradlew :composeApp:testAndroidHostTest -Pbalance
val levelsFile = layout.projectDirectory.file("src/commonMain/composeResources/files/levels.json")
val balanceReport = layout.buildDirectory.file("reports/balance/levels.md")
val balanceTest = "uz.tayanch.candy.data.level.balance.LevelBalanceReport"
val runBalance = providers.gradleProperty("balance").isPresent
tasks.withType<Test>().configureEach {
    inputs.file(levelsFile)
    systemProperty("plumora.levelsFile", levelsFile.asFile.absolutePath)
    filter {
        if (runBalance) includeTestsMatching(balanceTest) else excludeTestsMatching(balanceTest)
    }
    if (runBalance) {
        systemProperty("plumora.balanceReport", balanceReport.get().asFile.absolutePath)
        outputs.file(balanceReport)
        testLogging.showStandardStreams = true
    }
}
