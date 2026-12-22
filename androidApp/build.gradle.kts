import com.android.build.api.dsl.ApplicationBuildType
import org.jetbrains.kotlin.gradle.dsl.JvmTarget
import java.util.Properties

// Android application shell. AGP 9 compiles Kotlin itself (built-in Kotlin),
// so the kotlin-android plugin is intentionally not applied.
plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.compose)
}

// AdMob IDs. Debug builds use Google's published test IDs (checked against
// developers.google.com/admob/android/test-ads on 2026-12-22). Release builds take the real
// IDs from local.properties (not in the repository) or from -P / ORG_GRADLE_PROJECT_ properties;
// without them the release build stops (see checkReleaseAdMobIds).
val adMobKeys = AdMobKeys("admob.android.appId", "admob.android.bannerId", "admob.android.interstitialId", "admob.android.rewardedId")
val debugAdMobIds = adMobKeys.values(
    appId = "ca-app-pub-3940256099942544~3347511713",
    banner = "ca-app-pub-3940256099942544/9214589741",
    interstitial = "ca-app-pub-3940256099942544/1033173712",
    rewarded = "ca-app-pub-3940256099942544/5224354917",
)
val localProperties = Properties().apply {
    val file = rootProject.file("local.properties")
    if (file.exists()) file.inputStream().use(::load)
}
/** A release-only value: from -P, ~/.gradle/gradle.properties or ORG_GRADLE_PROJECT_, else local.properties. */
fun releaseProperty(key: String): String = providers.gradleProperty(key).orNull ?: localProperties.getProperty(key).orEmpty()

val releaseAdMobIds: Map<String, String> = adMobKeys.all.associateWith(::releaseProperty)

// Release signing with the Play upload key. The keystore and its passwords never go into the
// repository: keep the keystore outside the project and put these four values in
// ~/.gradle/gradle.properties (outside the project too), in local.properties, or pass them
// with -P. Without them the release build stops (see checkReleaseSigning). store/README.md has
// the commands.
val uploadKeyStoreFile = "plumora.upload.storeFile"
val uploadSigning: Map<String, String> = listOf(
    uploadKeyStoreFile,
    "plumora.upload.storePassword",
    "plumora.upload.keyAlias",
    "plumora.upload.keyPassword",
).associateWith(::releaseProperty)
val uploadKeyStore: File? = uploadSigning.getValue(uploadKeyStoreFile).takeIf { it.isNotBlank() }?.let(rootProject::file)
val uploadSigningComplete = uploadSigning.values.all { it.isNotBlank() } && uploadKeyStore?.isFile == true

android {
    namespace = "uz.tayanch.candy"
    compileSdk {
        version = release(libs.versions.android.compileSdk.get().toInt()) {
            minorApiLevel = libs.versions.android.compileSdkMinor.get().toInt()
        }
    }

    defaultConfig {
        applicationId = "uz.tayanch.candy"
        minSdk = libs.versions.android.minSdk.get().toInt()
        targetSdk = libs.versions.android.targetSdk.get().toInt()
        versionCode = 1
        versionName = "0.1.0"
    }

    buildFeatures {
        buildConfig = true
    }

    signingConfigs {
        if (uploadSigningComplete) {
            create("upload") {
                storeFile = uploadKeyStore
                storePassword = uploadSigning.getValue("plumora.upload.storePassword")
                keyAlias = uploadSigning.getValue("plumora.upload.keyAlias")
                keyPassword = uploadSigning.getValue("plumora.upload.keyPassword")
            }
        }
    }

    buildTypes {
        debug { adMob(debugAdMobIds) }
        release {
            // R8 shrinks and obfuscates the code and drops unused resources. The libraries in use
            // (kotlinx.serialization, Google Mobile Ads, UMP, DataStore) ship their own keep rules.
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"))
            signingConfig = signingConfigs.findByName("upload")
            adMob(releaseAdMobIds)
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.toVersion(libs.versions.jvm.target.get())
        targetCompatibility = JavaVersion.toVersion(libs.versions.jvm.target.get())
    }
}

kotlin {
    compilerOptions {
        jvmTarget.set(JvmTarget.fromTarget(libs.versions.jvm.target.get()))
    }
}

/** Puts the app ID into the manifest and the ad unit IDs into BuildConfig. */
fun ApplicationBuildType.adMob(ids: Map<String, String>) {
    manifestPlaceholders["admobAppId"] = ids.getValue(adMobKeys.appId)
    buildConfigField("String", "ADMOB_BANNER_ID", "\"${ids.getValue(adMobKeys.banner)}\"")
    buildConfigField("String", "ADMOB_INTERSTITIAL_ID", "\"${ids.getValue(adMobKeys.interstitial)}\"")
    buildConfigField("String", "ADMOB_REWARDED_ID", "\"${ids.getValue(adMobKeys.rewarded)}\"")
}

class AdMobKeys(val appId: String, val banner: String, val interstitial: String, val rewarded: String) {
    val all = listOf(appId, banner, interstitial, rewarded)

    fun values(appId: String, banner: String, interstitial: String, rewarded: String) =
        mapOf(this.appId to appId, this.banner to banner, this.interstitial to interstitial, this.rewarded to rewarded)
}

/** Stops a release build whose AdMob IDs are missing or still Google's test IDs. */
abstract class CheckAdMobIds : DefaultTask() {
    @get:Input
    abstract val ids: MapProperty<String, String>

    @TaskAction
    fun check() {
        val problems = ids.get().mapNotNull { (key, value) ->
            when {
                value.isBlank() -> "$key is missing"
                value.startsWith(TEST_PUBLISHER) -> "$key is one of Google's test IDs"
                else -> null
            }
        }
        if (problems.isNotEmpty()) {
            throw GradleException(
                "A release build needs the real AdMob IDs, kept out of the repository:\n" +
                    problems.joinToString("\n") { "  - $it" } +
                    "\nAdd them to local.properties (for example admob.android.appId=ca-app-pub-...~...) " +
                    "or pass them with -Padmob.android.appId=... and so on.",
            )
        }
    }

    private companion object {
        const val TEST_PUBLISHER = "ca-app-pub-3940256099942544"
    }
}

/**
 * Stops a release build that cannot be signed with the upload key. Only the names of missing
 * values and the keystore path are task inputs: the passwords are never stored by Gradle here.
 */
abstract class CheckReleaseSigning : DefaultTask() {
    @get:Input
    abstract val missing: ListProperty<String>

    @get:Input
    abstract val storePath: Property<String>

    @get:Input
    abstract val storeExists: Property<Boolean>

    @TaskAction
    fun check() {
        val problems = missing.get().map { "$it is missing" } +
            listOfNotNull("the keystore ${storePath.get()} does not exist".takeIf { storePath.get().isNotBlank() && !storeExists.get() })
        if (problems.isNotEmpty()) {
            throw GradleException(
                "A release build is signed with the Play upload key, kept out of the repository:\n" +
                    problems.joinToString("\n") { "  - $it" } +
                    "\nPut plumora.upload.storeFile, plumora.upload.storePassword, plumora.upload.keyAlias and " +
                    "plumora.upload.keyPassword in ~/.gradle/gradle.properties (see store/README.md).",
            )
        }
    }
}

val checkReleaseAdMobIds = tasks.register<CheckAdMobIds>("checkReleaseAdMobIds") {
    ids.set(releaseAdMobIds)
}
val checkReleaseSigning = tasks.register<CheckReleaseSigning>("checkReleaseSigning") {
    missing.set(uploadSigning.filterValues { it.isBlank() }.keys.toList())
    storePath.set(uploadKeyStore?.path.orEmpty())
    storeExists.set(uploadKeyStore?.isFile == true)
}
tasks.matching { it.name == "preReleaseBuild" }.configureEach { dependsOn(checkReleaseAdMobIds, checkReleaseSigning) }

dependencies {
    implementation(project(":composeApp"))
    implementation(libs.androidx.activity.compose)
}
