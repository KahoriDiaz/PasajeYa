plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.android)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.kotlin.serialization)
    alias(libs.plugins.ksp)
    id("com.google.dagger.hilt.android")
    alias(libs.plugins.google.services)
}

val routesAssetsDir = layout.buildDirectory.dir("generated/routesAssets")

android {
    namespace = "com.pasajeya.app"
    compileSdk = 35

    defaultConfig {
        applicationId = "com.pasajeya.app"
        minSdk = 26
        targetSdk = 35
        versionCode = 1
        versionName = "1.0"

        buildConfigField("String", "FUNCTIONS_REGION", "\"southamerica-east1\"")

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"

        // APK liviano para subir al aula virtual: solo celulares de 64 bits (arm64-v8a).
        // Se genera con ./gradlew assembleDebug -PsoloArm64
        if (project.hasProperty("soloArm64")) {
            ndk { abiFilters += "arm64-v8a" }
        }
    }

    // Una sola llave para firmar el APK de prueba, en Android Studio y en GitHub Actions.
    // Antes cada compilacion de GitHub usaba una llave nueva y Android rechazaba el APK
    // ("conflicto con un paquete existente"). Es solo para demostraciones: no sirve para Play Store.
    signingConfigs {
        getByName("debug") {
            storeFile = file("pasajeya-demo.keystore")
            storePassword = "android"
            keyAlias = "pasajeyademo"
            keyPassword = "android"
        }
    }

    buildTypes {
        debug {
            signingConfig = signingConfigs.getByName("debug")
        }
        release {
            isMinifyEnabled = false
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro"
            )
        }
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    kotlinOptions {
        jvmTarget = "17"
    }
    buildFeatures {
        compose = true
        buildConfig = true
    }

    // Vectores compartidos con las Cloud Functions: assets en la app y recursos en pruebas.
    sourceSets {
        getByName("main").assets.srcDir("../shared")
        getByName("main").assets.srcDir(routesAssetsDir)
        getByName("test").resources.srcDir("../shared")
    }

    packaging {
        resources {
            excludes += "/META-INF/{AL2.0,LGPL2.1}"
        }
        // Las librerias nativas (ML Kit) van comprimidas dentro del APK: pesa casi la mitad.
        jniLibs {
            useLegacyPackaging = true
        }
    }
}

val syncRoutesAsset by tasks.registering(Copy::class) {
    from(rootProject.file("data/routes.json"))
    into(layout.buildDirectory.dir("generated/routesAssets"))
}

tasks.matching { task ->
    task.name.startsWith("merge") && task.name.endsWith("Assets")
}.configureEach {
    dependsOn(syncRoutesAsset)
}

dependencies {
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.lifecycle.runtime.ktx)
    implementation(libs.androidx.activity.compose)
    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.compose.ui)
    implementation(libs.androidx.compose.ui.graphics)
    implementation(libs.androidx.compose.ui.tooling.preview)
    implementation(libs.androidx.compose.material3)
    implementation(libs.androidx.compose.material.icons.extended)

    implementation(libs.hilt.android)
    ksp(libs.hilt.compiler)

    implementation(platform(libs.firebase.bom))
    implementation(libs.firebase.auth)
    implementation(libs.firebase.firestore)
    implementation(libs.firebase.functions)
    implementation(libs.firebase.messaging)
    implementation(libs.firebase.storage)

    implementation(libs.androidx.camera.core)
    implementation(libs.androidx.camera.camera2)
    implementation(libs.androidx.camera.lifecycle)
    implementation(libs.androidx.camera.view)
    implementation(libs.mlkit.barcode.scanning)
    implementation(libs.mlkit.text.recognition)
    implementation(libs.osmdroid.android)
    implementation(libs.zxing.core)
    implementation(libs.play.services.location)
    implementation(libs.datastore.preferences)

    implementation(libs.kotlinx.coroutines.android)
    implementation(libs.kotlinx.coroutines.play.services)
    implementation(libs.kotlinx.serialization.json)

    implementation(libs.google.accompanist.permissions)

    implementation(libs.androidx.navigation.compose)
    implementation(libs.androidx.hilt.navigation.compose)
    implementation(libs.androidx.lifecycle.runtime.compose)
    implementation(libs.androidx.lifecycle.viewmodel.compose)

    implementation("com.google.guava:guava:33.3.1-android")
    implementation("androidx.concurrent:concurrent-futures-ktx:1.2.0")
    implementation("com.google.firebase:firebase-appcheck-debug:18.0.0")

    testImplementation(libs.junit)
    testImplementation(libs.mockk)
    testImplementation(libs.turbine)
    testImplementation(libs.kotlinx.coroutines.test)

    androidTestImplementation(libs.androidx.junit)
    androidTestImplementation(libs.androidx.espresso.core)
    androidTestImplementation(platform(libs.androidx.compose.bom))
    androidTestImplementation(libs.androidx.compose.ui.test.junit4)

    debugImplementation(libs.androidx.compose.ui.tooling)
    debugImplementation(libs.androidx.compose.ui.test.manifest)

}
