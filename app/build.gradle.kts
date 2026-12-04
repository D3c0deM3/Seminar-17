plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.compose)
    // Q6: the order that works: KSP and the Hilt plugin, both declared in the root with `apply false`.
    alias(libs.plugins.ksp)
    alias(libs.plugins.hilt)
}

android {
    namespace = "uz.ttpu.hiltlab"
    compileSdk {
        version = release(37)
    }

    defaultConfig {
        applicationId = "uz.ttpu.hiltlab"
        minSdk = 24
        targetSdk = 37
        versionCode = 1
        versionName = "1.0"

        // Q28: our runner swaps the Application for HiltTestApplication.
        testInstrumentationRunner = "uz.ttpu.hiltlab.HiltTestRunner"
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

dependencies {
    // Q19: @HiltAndroidApp lives here, so :app must see every module that has Hilt modules.
    implementation(project(":data"))
    implementation(project(":feature-notes"))

    implementation(libs.hilt.android)
    ksp(libs.hilt.compiler)
    implementation(libs.hilt.navigation.compose)
    implementation(libs.androidx.navigation.compose)

    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.lifecycle.runtime.ktx)
    implementation(libs.androidx.lifecycle.runtime.compose)
    implementation(libs.androidx.activity.compose)
    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.compose.ui)
    implementation(libs.androidx.compose.material3)
    implementation(libs.androidx.compose.ui.tooling.preview)
    debugImplementation(libs.androidx.compose.ui.tooling)
    debugImplementation(libs.androidx.compose.ui.test.manifest)

    // Q28: the three pieces of Hilt instrumented testing
    androidTestImplementation(libs.hilt.android.testing)
    kspAndroidTest(libs.hilt.compiler)
    androidTestImplementation(libs.androidx.test.runner)          // HiltTestRunner extends AndroidJUnitRunner

    androidTestImplementation(libs.androidx.junit)
    androidTestImplementation(libs.kotlinx.coroutines.test)
    androidTestImplementation(platform(libs.androidx.compose.bom))
    androidTestImplementation(libs.androidx.compose.ui.test.junit4)
    // Q29/Q30: replacement modules build these themselves
    androidTestImplementation(libs.room.runtime)
    androidTestImplementation(libs.retrofit)
    androidTestImplementation(libs.retrofit.converter.gson)
    androidTestImplementation(libs.okhttp.mockwebserver)
}
