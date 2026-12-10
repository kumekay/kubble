// Holds the prebuilt libgigaam.so (transcribe.cpp + JNI). Rebuild it with build-so.sh.
plugins {
    alias(libs.plugins.android.library)
}

android {
    namespace = "coredevices.gigaam.nativelib"
    compileSdk = libs.versions.android.compileSdk.get().toInt()

    defaultConfig {
        minSdk = libs.versions.android.minSdk.get().toInt()
        ndk {
            abiFilters += "arm64-v8a"
        }
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
}
