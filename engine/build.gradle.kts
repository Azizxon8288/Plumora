import org.jetbrains.kotlin.gradle.dsl.JvmTarget

// Pure Kotlin game engine: no Compose, no coroutines, no platform APIs.
// It has no Android target on purpose; Android consumes the JVM variant.
plugins {
    alias(libs.plugins.kotlin.multiplatform)
}

kotlin {
    jvm {
        compilerOptions {
            jvmTarget.set(JvmTarget.fromTarget(libs.versions.jvm.target.get()))
        }
    }
    iosArm64()
    iosSimulatorArm64()

    sourceSets {
        commonTest.dependencies {
            implementation(libs.kotlin.test)
        }
    }
}
