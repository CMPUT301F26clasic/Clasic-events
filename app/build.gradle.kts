plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.google.services)
    // Dokka turns our KDoc comments into an HTML website (Lab 6)
    id("org.jetbrains.dokka") version "2.3.0"
}

android {
    namespace = "com.example.clasicampsite"
    compileSdk {
        version = release(37)
    }

    defaultConfig {
        applicationId = "com.example.clasicampsite"
        minSdk = 26
        targetSdk = 37
        versionCode = 1
        versionName = "1.0"

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
    }

    buildTypes {
        release {
            optimization {
                enable = false
            }
        }
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_11
        targetCompatibility = JavaVersion.VERSION_11
    }
    buildFeatures {
        compose = true
    }
}

// Run: gradlew :app:dokkaGeneratePublicationHtml
// The HTML docs go straight into docs/dokka so they can be committed for the TA.
dokka {
    moduleName.set("clasiCampsite")
    dokkaPublications.html {
        outputDirectory.set(rootProject.layout.projectDirectory.dir("docs/dokka"))
    }
}

dependencies {
    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.compose.material3)
    implementation(libs.androidx.compose.ui)
    implementation(libs.androidx.compose.ui.graphics)
    implementation(libs.androidx.compose.ui.tooling.preview)
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.lifecycle.runtime.ktx)
    implementation(libs.androidx.lifecycle.viewmodel.compose)

    // Firebase: the BoM picks matching versions, so firestore has no version number here.
    implementation(platform(libs.firebase.bom))
    implementation(libs.firebase.firestore)
    // Lets Firestore calls use .await() inside coroutines.
    implementation(libs.kotlinx.coroutines.play.services)

    testImplementation(libs.junit)
    androidTestImplementation(platform(libs.androidx.compose.bom))
    androidTestImplementation(libs.androidx.compose.ui.test.junit4)
    androidTestImplementation(libs.androidx.espresso.core)
    androidTestImplementation(libs.androidx.junit)
    debugImplementation(libs.androidx.compose.ui.test.manifest)
    debugImplementation(libs.androidx.compose.ui.tooling)
    implementation("androidx.navigation:navigation-compose:2.9.8")
    implementation("com.google.zxing:core:3.5.3")
    implementation("com.google.android.gms:play-services-code-scanner:16.1.0")
}
