import org.jetbrains.kotlin.gradle.dsl.JvmTarget

// Regras do treino: Kotlin puro, sem Android.
plugins {
    alias(libs.plugins.kotlin.jvm)
    alias(libs.plugins.kotlin.serialization)
}

java {
    sourceCompatibility = JavaVersion.VERSION_17
    targetCompatibility = JavaVersion.VERSION_17
}
kotlin { compilerOptions { jvmTarget = JvmTarget.JVM_17 } }

dependencies {
    api(libs.serialization.json)
    testImplementation(libs.junit)
}

// Os testes conferem o plano.json e as fotos que vão dentro do app.
val assets = rootProject.layout.projectDirectory.dir("app/src/main/assets")
tasks.test {
    inputs.files(assets.file("plano.json"), assets.file("banco.json"), assets.file("exercicios.json")).withPathSensitivity(PathSensitivity.RELATIVE)
    systemProperty("kfit.assets", assets.asFile.path)
}
