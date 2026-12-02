import java.util.Properties

plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.ksp)
    alias(libs.plugins.google.services)
}

val petMinLocalProperties = Properties().apply {
    val propertiesFile = rootProject.file("local.properties")
    if (propertiesFile.isFile) propertiesFile.inputStream().use { load(it) }
}

check(file("google-services.json").isFile) {
    "Falta app/google-services.json. Restaura la configuracion Android de Firebase incluida en PetMin antes de compilar."
}

fun buildConfigString(value: String): String =
    "\"${value.replace("\\", "\\\\").replace("\"", "\\\"")}\""

android {
    namespace = "com.tecsup.petmin"
    compileSdk {
        version = release(37)
    }

    defaultConfig {
        applicationId = "com.tecsup.petmin"
        minSdk = 24
        targetSdk = 37
        versionCode = 2
        versionName = "1.1.0"

        buildConfigField("String", "OLLAMA_BASE_URL",
            buildConfigString(petMinLocalProperties.getProperty("petmin.ollama.baseUrl", "http://10.0.2.2:11434")))
        buildConfigField("String", "OLLAMA_MODEL",
            buildConfigString(petMinLocalProperties.getProperty("petmin.ollama.model", "petmin-educador:latest")))

        buildConfigField(
            "String",
            "GROQ_API_KEY",
            buildConfigString(petMinLocalProperties.getProperty("GROQ_API_KEY", "").trim())
        )
        buildConfigField(
            "String",
            "GROQ_MODEL",
            buildConfigString(petMinLocalProperties.getProperty("GROQ_MODEL", "llama-3.3-70b-versatile").trim())
        )
        buildConfigField(
            "String",
            "GEMINI_API_KEY",
            buildConfigString(petMinLocalProperties.getProperty("GEMINI_API_KEY", ""))
        )
        buildConfigField(
            "String",
            "GEMINI_MODEL",
            buildConfigString(petMinLocalProperties.getProperty("GEMINI_MODEL", "gemini-2.5-flash"))
        )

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
        buildConfig = true
    }
}

dependencies {
    implementation(platform(libs.firebase.bom))
    implementation(libs.firebase.auth)
    implementation(libs.androidx.glance.appwidget)
    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.compose.material3)
    implementation(libs.androidx.compose.material.icons.extended)
    implementation(libs.androidx.compose.ui)
    implementation(libs.androidx.compose.ui.graphics)
    implementation(libs.androidx.compose.ui.tooling.preview)
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.lifecycle.runtime.ktx)
    implementation(libs.androidx.lifecycle.viewmodel.compose)
    implementation(libs.androidx.lifecycle.runtime.compose)
    implementation(libs.androidx.room.runtime)
    implementation(libs.androidx.room.ktx)
    implementation(libs.okhttp)
    implementation(libs.paho.mqtt)
    ksp(libs.androidx.room.compiler)
    testImplementation(libs.junit)
    testImplementation(libs.kotlinx.coroutines.test)
    androidTestImplementation(platform(libs.androidx.compose.bom))
    androidTestImplementation(libs.androidx.compose.ui.test.junit4)
    androidTestImplementation(libs.androidx.espresso.core)
    androidTestImplementation(libs.androidx.junit)
    androidTestImplementation(libs.okhttp.mockwebserver)
    debugImplementation(libs.androidx.compose.ui.test.manifest)
    debugImplementation(libs.androidx.compose.ui.tooling)
    implementation("androidx.work:work-runtime-ktx:2.9.1")
}
