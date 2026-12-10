plugins {
    alias(libs.plugins.android.application)
}

android {
    namespace = "com.tgv.tgv_delivery"
    compileSdk {
        version = release(37)
    }

    defaultConfig {
        applicationId = "com.tgv.tgv_delivery"
        minSdk = 29
        targetSdk = 37
        versionCode = 1
        versionName = "1.0"

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
    }

    buildTypes {
        release {
            optimization {
                enable = true
                packageScope = setOf("androidx.**", "kotlin.**", "kotlinx.**")
            }
        }
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
}

dependencies {
    implementation(libs.activity.ktx)
    implementation(libs.appcompat)
    implementation(libs.constraintlayout)
    implementation(libs.material)
    implementation(libs.osmdroid.android)
    implementation(libs.volley)
    testImplementation(libs.junit)
    testImplementation(libs.org.json)   // org.json d'Android n'est qu'un bouchon dans les tests JUnit locaux
    androidTestImplementation(libs.espresso.core)
    androidTestImplementation(libs.ext.junit)
}