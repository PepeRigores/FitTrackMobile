import java.net.URI

plugins {
    alias(libs.plugins.android.application)
}

fun setting(key: String, fallback: String = "") =
    providers.gradleProperty(key).orElse(providers.environmentVariable(key)).getOrElse(fallback)

val productionApi = "https://rigores.pythonanywhere.com/api/"
val debugUrl = setting("FITTRACK_DEBUG_URL")
val releaseUrl = setting("FITTRACK_RELEASE_URL", productionApi)
val productionGoogleId = "874867764344-0kfq7boujmgbqv2erm7nrpvvej91g72a.apps.googleusercontent.com"
val debugGoogleId = setting("FITTRACK_DEBUG_GOOGLE_ID", if (debugUrl == productionApi) productionGoogleId else "")
fun validateApi(raw: String, local: Boolean) {
    val uri = URI(raw)
    require(uri.userInfo == null && uri.query == null && uri.fragment == null &&
        uri.host != null && uri.path.endsWith("/api/")) { "Invalid FitTrack API URL" }
    if (local) {
        require(raw == productionApi || (uri.host in setOf("10.0.2.2", "127.0.0.1", "localhost") &&
            uri.scheme in setOf("http", "https"))) { "Debug requires a local API or the exact production HTTPS API" }
    } else {
        require(uri.scheme == "https") { "Release requires HTTPS" }
    }
}
if (debugUrl.isNotBlank()) validateApi(debugUrl, local = true)
if (debugUrl.isBlank()) tasks.matching { it.name == "preDebugBuild" }.configureEach {
    doFirst { error("Set FITTRACK_DEBUG_URL to the production HTTPS API or an explicit local API ending in /api/") }
}
validateApi(releaseUrl, local = false)

android {
    namespace = "com.example.fittrackmobile"
    compileSdk = 36

    defaultConfig {
        applicationId = "com.example.fittrackmobile"
        minSdk = 24
        targetSdk = 36
        versionCode = 1
        versionName = "1.0"

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
    }

    testOptions.unitTests.isIncludeAndroidResources = true
    buildFeatures {
        viewBinding = true
        buildConfig = true
    }

    buildTypes {
        debug {
            applicationIdSuffix = ".debug"
            buildConfigField("String", "API_URL", "\"$debugUrl\"")
            buildConfigField("String", "GOOGLE_ID", "\"$debugGoogleId\"")
        }
        release {
            buildConfigField("String", "API_URL", "\"$releaseUrl\"")
            buildConfigField("String", "GOOGLE_ID", "\"${setting("FITTRACK_RELEASE_GOOGLE_ID", if (releaseUrl == productionApi) productionGoogleId else "")}\"")
            optimization {
                enable = true
                packageScope = setOf("androidx.**", "kotlin.**", "kotlinx.**")
            }
        }
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_11
        targetCompatibility = JavaVersion.VERSION_11
    }
}

dependencies {
    implementation("com.squareup.okhttp3:okhttp:4.12.0")
    implementation("androidx.credentials:credentials:1.5.0")
    implementation("androidx.credentials:credentials-play-services-auth:1.5.0")
    implementation("com.google.android.libraries.identity.googleid:googleid:1.1.1")
    testImplementation("org.robolectric:robolectric:4.16.1")
    testImplementation("org.json:json:20240303")
    testImplementation("com.squareup.okhttp3:mockwebserver:4.12.0")
    implementation(libs.androidx.activity.ktx)
    implementation(libs.androidx.appcompat)
    implementation(libs.androidx.constraintlayout)
    implementation(libs.androidx.core.ktx)
    implementation(libs.material)
    implementation(libs.androidx.navigation.fragment.ktx)
    implementation(libs.androidx.navigation.ui.ktx)
    testImplementation(libs.junit)
    androidTestImplementation(libs.androidx.espresso.core)
    androidTestImplementation(libs.androidx.junit)
}