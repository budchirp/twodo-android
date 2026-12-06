plugins {
    alias(libs.plugins.android.library)
    alias(libs.plugins.ksp)
    alias(libs.plugins.hilt)
}

android {
    namespace = "dev.cankolay.twodo.android.domain"
    
    compileSdk {
        version = release(
            version = libs.versions.compileSdk
                .get()
                .toInt()
        ) {
            minorApiLevel = 1
        }
    }

    defaultConfig {
        minSdk =
            libs.versions.minSdk
                .get()
                .toInt()
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_21
        targetCompatibility = JavaVersion.VERSION_21
    }

    buildFeatures {
        buildConfig = true
    }
}
dependencies {
    implementation(libs.bundles.hilt)
    ksp(libs.hilt.compiler)
}