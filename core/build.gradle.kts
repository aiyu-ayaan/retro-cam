plugins {
    alias(libs.plugins.android.library)
}

android {
    namespace = "com.aiyu.retrocam.core"
    compileSdk = 37

    defaultConfig {
        minSdk = 29
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    testOptions {
        unitTests.isReturnDefaultValues = true
    }
}

dependencies {
    api(project(":filters:api")) // the pipeline reads FilmStock uniforms
    api(libs.kotlinx.coroutines.android)
    api(libs.camerax.core)
    implementation(libs.camerax.camera2)
    api(libs.camerax.lifecycle)
    api(libs.camerax.view)
    implementation(libs.androidx.exifinterface)

    testImplementation(libs.junit)
}
