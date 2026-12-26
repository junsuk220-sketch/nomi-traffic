import java.util.Properties

plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
    id("org.jetbrains.kotlin.plugin.serialization")
}

android {
    namespace = "nomi.traffic"
    compileSdk = 36

    defaultConfig {
        applicationId = "nomi.traffic"
        minSdk = 26
        targetSdk = 36
        versionCode = 219
        versionName = "1.0.1-subway-en-pa"
        buildConfigField("String", "SEOUL_SUBWAY_API_KEY", quote(seoulSubwayApiKey()))
    }

    buildFeatures {
        buildConfig = true
    }

    signingConfigs {
        create("release") {
            val store = localProp("TRAFFIC_STORE_FILE")
            if (store.isNotBlank() && file(store).exists()) {
                storeFile = file(store)
                storePassword = localProp("TRAFFIC_STORE_PASSWORD")
                keyAlias = localProp("TRAFFIC_KEY_ALIAS")
                keyPassword = localProp("TRAFFIC_KEY_PASSWORD")
            }
        }
    }

    buildTypes {
        release {
            isMinifyEnabled = false
            // Without the upload key in local.properties the bundle is left unsigned.
            signingConfig = signingConfigs.getByName("release").takeIf { it.storeFile != null }
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_21
        targetCompatibility = JavaVersion.VERSION_21
    }
}

kotlin {
    jvmToolchain(21)
}

dependencies {
    implementation("org.jetbrains.kotlinx:kotlinx-serialization-json:1.7.3")
    implementation("androidx.appcompat:appcompat:1.7.0")
    implementation("androidx.core:core-ktx:1.13.1")
    implementation("com.google.android.material:material:1.12.0")
    implementation("androidx.recyclerview:recyclerview:1.3.2")
    implementation("com.google.mlkit:translate:17.0.3")
    testImplementation("junit:junit:4.13.2")
}

fun seoulSubwayApiKey(): String = localProp("SEOUL_SUBWAY_API_KEY")

fun localProp(name: String): String {
    val props = Properties()
    val file = rootProject.file("local.properties")
    if (file.exists()) {
        file.inputStream().use { props.load(it) }
    }
    return props.getProperty(name, "").trim()
}

fun quote(value: String): String =
    "\"${value.replace("\\", "\\\\").replace("\"", "\\\"")}\""
