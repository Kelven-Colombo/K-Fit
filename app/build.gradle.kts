plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.kotlin.serialization)
    alias(libs.plugins.ksp)
}

android {
    namespace = "com.kelven.kfit"
    compileSdk { version = release(37) }

    defaultConfig {
        // Não mudar nunca: o celular trataria como outro app e o histórico ficaria para trás.
        applicationId = "com.kelven.kfit"
        minSdk = 26
        targetSdk = 37
        versionCode = 3
        versionName = "1.2"
    }

    buildTypes {
        release {
            // Mesma chave do APK de teste, como no Arpeggi: o celular atualiza por cima.
            signingConfig = signingConfigs.getByName("debug")
            optimization { enable = true }
        }
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    buildFeatures {
        compose = true
        buildConfig = true
    }
}

ksp { arg("room.schemaLocation", "$projectDir/schemas") }

dependencies {
    implementation(project(":dominio"))
    implementation(platform(libs.compose.bom))
    implementation(libs.compose.ui)
    implementation(libs.compose.material3)
    implementation(libs.activity.compose)
    implementation(libs.core.ktx)
    implementation(libs.navigation.compose)
    implementation(libs.room.runtime)
    implementation(libs.room.ktx)
    ksp(libs.room.compiler)
    implementation(libs.datastore)
    implementation(libs.coroutines.android)
    // Só para encolher os vídeos dos exercícios: sem isso, 15 s de câmera pesam 40 MB ou mais.
    implementation(libs.media3.transformer)
    implementation(libs.media3.effect)
    testImplementation(libs.junit)
    testImplementation(libs.coroutines.test)
}
