plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.compose)
}

// The sources live in momani-app/, but build tools (and CI) look for the APK in app/build/outputs/.
layout.buildDirectory.set(rootProject.layout.projectDirectory.dir("app/build"))

android {
    namespace = "com.momani.smarttransfer"
    compileSdk = 37

    defaultConfig {
        applicationId = "com.momani.smarttransfer"
        minSdk = 26
        targetSdk = 37
        versionCode = 102
        versionName = "2.0.0-alpha3"
    }

    val keystore = providers.environmentVariable("RELEASE_KEYSTORE").orNull
    signingConfigs {
        if (keystore != null) {
            create("release") {
                storeFile = file(keystore)
                storePassword = providers.environmentVariable("RELEASE_STORE_PASSWORD").get()
                keyAlias = providers.environmentVariable("RELEASE_KEY_ALIAS").get()
                keyPassword = providers.environmentVariable("RELEASE_KEY_PASSWORD").get()
            }
        }
    }

    buildTypes {
        release {
            signingConfig = signingConfigs.findByName("release")
            // Minification returns once the ADB layer is verified on a real TV (see docs/ROADMAP.md).
            isMinifyEnabled = false
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    buildFeatures { compose = true }
    packaging { resources { excludes += setOf("META-INF/LICENSE.md", "META-INF/LICENSE-notice.md") } }
    lint { checkTestSources = false; ignoreTestSources = true }
}

dependencies {
    implementation(platform(libs.compose.bom))
    implementation(libs.compose.ui)
    implementation(libs.compose.material3)
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.lifecycle.runtime.ktx)
    implementation(libs.androidx.lifecycle.viewmodel.compose)
    implementation(libs.kotlinx.coroutines.android)
    implementation(libs.okio)

    // Kadb (Apache-2.0) speaks the ADB protocol. Its wireless-pairing code pulls in spake2-java, which is
    // GPL-3.0 and would force this whole app under the GPL, so that dependency is excluded on purpose.
    // Pairing is implemented separately (see adb/Pairing.kt and docs/ROADMAP.md).
    implementation(libs.kadb) { exclude(group = "com.github.Flyfish233") }

    testImplementation(libs.junit)
}
