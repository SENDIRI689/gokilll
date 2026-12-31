plugins { id("com.android.application"); id("org.jetbrains.kotlin.android"); id("com.google.devtools.ksp") }
val releaseSigningValues = listOf(
    System.getenv("RZZ_KEYSTORE_PATH"),
    System.getenv("RZZ_KEYSTORE_PASSWORD"),
    System.getenv("RZZ_KEY_ALIAS"),
    System.getenv("RZZ_KEY_PASSWORD")
)
val releaseSigningConfigured = releaseSigningValues.all { !it.isNullOrBlank() }
require(releaseSigningValues.none { !it.isNullOrBlank() } || releaseSigningConfigured) {
    "Set all RZZ release signing environment variables or leave all of them unset."
}

android {
    namespace = "com.rzz.launcher"
    compileSdk = 34
    defaultConfig {
        applicationId = "com.rzz.launcher"
        minSdk = 31
        targetSdk = 34
        versionCode = 1
        versionName = "1.0.0-core"
        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
    }
    if (releaseSigningConfigured) {
        signingConfigs {
            create("release") {
                storeFile = file(requireNotNull(releaseSigningValues[0]))
                storePassword = requireNotNull(releaseSigningValues[1])
                keyAlias = requireNotNull(releaseSigningValues[2])
                keyPassword = requireNotNull(releaseSigningValues[3])
            }
        }
    }
    buildTypes {
        release {
            isMinifyEnabled = true
            proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"), "proguard-rules.pro")
            if (releaseSigningConfigured) signingConfig = signingConfigs.getByName("release")
        }
    }
    compileOptions { sourceCompatibility = JavaVersion.VERSION_17; targetCompatibility = JavaVersion.VERSION_17 }
    kotlinOptions { jvmTarget = "17" }
    sourceSets { getByName("test").java.srcDir("src/test/kotlin"); getByName("androidTest").java.srcDir("src/androidTest/kotlin") }
}
dependencies {
    implementation("dev.rikka.shizuku:api:13.1.5")
    implementation("dev.rikka.shizuku:provider:13.1.5")
    implementation("androidx.room:room-runtime:2.6.1")
    implementation("androidx.room:room-ktx:2.6.1")
    ksp("androidx.room:room-compiler:2.6.1")
    implementation("androidx.datastore:datastore-preferences:1.1.1")
    implementation("org.jetbrains.kotlinx:kotlinx-coroutines-android:1.8.1")
    testImplementation("junit:junit:4.13.2")
    testImplementation("org.json:json:20240303")
    androidTestImplementation("androidx.test:core:1.5.0")
    androidTestImplementation("androidx.test:runner:1.5.0")
    androidTestImplementation("androidx.test.ext:junit:1.1.5")
}
