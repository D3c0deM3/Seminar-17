plugins {
    alias(libs.plugins.android.library)
    alias(libs.plugins.ksp)
    alias(libs.plugins.hilt)
}

android {
    namespace = "uz.ttpu.hiltlab.data"
    compileSdk {
        version = release(37)
    }
    defaultConfig {
        minSdk = 24
        // Q23: run the app against FakeNoteRepository with:  ./gradlew :app:installDebug -PfakeNotes=true
        buildConfigField("boolean", "USE_FAKE_NOTES", (findProperty("fakeNotes") ?: "false").toString())
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_11
        targetCompatibility = JavaVersion.VERSION_11
    }
    buildFeatures {
        buildConfig = true
    }
}

dependencies {
    // Q6: hilt-android (runtime) + hilt-compiler (code generator, through KSP).
    api(libs.hilt.android)
    ksp(libs.hilt.compiler)

    implementation(libs.room.runtime)
    implementation(libs.room.ktx)
    ksp(libs.room.compiler)

    implementation(libs.retrofit)
    implementation(libs.retrofit.converter.gson)
    implementation(libs.okhttp)            // 4.10 (same as MockWebServer in the tests)
    api(libs.kotlinx.coroutines.core)

    testImplementation(libs.junit)
    testImplementation(libs.kotlinx.coroutines.test)
}
