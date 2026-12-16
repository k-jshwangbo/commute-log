import java.util.Properties

plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.ksp)
    alias(libs.plugins.hilt)
}

val localProperties = Properties().apply {
    val file = rootProject.file("local.properties")
    if (file.exists()) file.inputStream().use(::load)
}

// 로컬에서는 local.properties, CI에서는 환경 변수로 값을 넘긴다.
fun config(name: String): String? =
    System.getenv(name)?.takeIf { it.isNotBlank() } ?: localProperties.getProperty(name)

val keystoreFile = config("KEYSTORE_FILE")

android {
    namespace = "com.jshwangbo.commutelog"
    compileSdk {
        version = release(37) { minorApiLevel = 2 }
    }

    defaultConfig {
        applicationId = "com.jshwangbo.commutelog"
        minSdk = 26
        targetSdk = 36
        versionCode = config("VERSION_CODE")?.toInt() ?: 1
        versionName = config("VERSION_NAME") ?: "0.1.0"

        // local.properties: NAVER_MAP_KEY_ID=<NCP Key ID>
        manifestPlaceholders["naverMapKeyId"] = config("NAVER_MAP_KEY_ID").orEmpty()
    }

    signingConfigs {
        // 키스토어 정보가 주어졌을 때만 릴리스 서명을 구성한다.
        if (keystoreFile != null) {
            create("release") {
                storeFile = file(keystoreFile)
                storePassword = config("KEYSTORE_PASSWORD")
                keyAlias = config("KEY_ALIAS")
                keyPassword = config("KEY_PASSWORD")
            }
        }
    }

    buildTypes {
        release {
            isMinifyEnabled = false
            signingConfig = signingConfigs.findByName("release")
            // 실제 기기용 ABI만 담아 APK 크기를 줄인다.
            ndk {
                abiFilters += listOf("arm64-v8a", "armeabi-v7a")
            }
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    buildFeatures {
        compose = true
    }
}

ksp {
    arg("room.schemaLocation", "$projectDir/schemas")
}

dependencies {
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.lifecycle.runtime.compose)
    implementation(libs.androidx.lifecycle.viewmodel.compose)
    implementation(libs.androidx.navigation.compose)
    implementation(libs.androidx.datastore.preferences)

    implementation(platform(libs.compose.bom))
    implementation(libs.compose.ui)
    implementation(libs.compose.ui.tooling.preview)
    implementation(libs.compose.material3)
    implementation(libs.compose.material.icons)
    debugImplementation(libs.compose.ui.tooling)

    implementation(libs.hilt.android)
    ksp(libs.hilt.compiler)
    implementation(libs.hilt.navigation.compose)

    implementation(libs.room.runtime)
    implementation(libs.room.ktx)
    ksp(libs.room.compiler)

    implementation(libs.kotlinx.coroutines.android)
    implementation(libs.kotlinx.coroutines.play.services)
    implementation(libs.play.services.location)

    implementation(libs.naver.map.sdk)
    implementation(libs.naver.map.compose)

    testImplementation(libs.junit)
}
