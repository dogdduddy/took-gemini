import java.util.Properties

plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.android)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.ksp)
    alias(libs.plugins.kotlin.serialization)
    alias(libs.plugins.hilt)
    id("kotlin-parcelize")
    alias(libs.plugins.google.services)
}

val localProperties = Properties().apply {
    val file = rootProject.file("local.properties")
    if (file.exists()) {
        file.inputStream().use { load(it) }
    }
}

fun buildConfigString(value: String?): String = "\"${value.orEmpty().replace("\\", "\\\\").replace("\"", "\\\"")}\""

// 릴리스 서명 값: local.properties 우선, 없으면 환경변수(CI용)
fun signingValue(propertyKey: String, envKey: String): String? =
    localProperties.getProperty(propertyKey)?.takeIf { it.isNotBlank() }
        ?: System.getenv(envKey)?.takeIf { it.isNotBlank() }

// 테스트 배포용 App Check 디버그 토큰(UUID). 지정하면 그 빌드를 설치한 모든 기기가 같은 토큰을 쓴다.
// 저장소에 커밋하지 않는다: local.properties의 appCheckDebugToken 또는 환경변수에서만 읽는다.
val appCheckDebugToken = signingValue("appCheckDebugToken", "TOOK_APP_CHECK_DEBUG_TOKEN").orEmpty()

val releaseStoreFile = rootProject.file(
    signingValue("releaseStoreFile", "TOOK_RELEASE_STORE_FILE") ?: "key/took-release-key.jks"
)
val releaseStorePassword = signingValue("releaseStorePassword", "TOOK_RELEASE_STORE_PASSWORD")
val releaseKeyAlias = signingValue("releaseKeyAlias", "TOOK_RELEASE_KEY_ALIAS") ?: "took_release_key"
val releaseKeyPassword = signingValue("releaseKeyPassword", "TOOK_RELEASE_KEY_PASSWORD")
val hasReleaseSigning = releaseStoreFile.exists() &&
    releaseStorePassword != null &&
    releaseKeyPassword != null

android {
    namespace = "com.dd.took"
    compileSdk = 36

    defaultConfig {
        applicationId = "com.dd.took"
        minSdk = 26
        targetSdk = 36
        versionCode = 12
        versionName = "1.0.10"
        buildConfigField("String", "PARSER_VERSION", "\"${libs.versions.tookParser.get()}\"")

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"

        vectorDrawables {
            useSupportLibrary = true
        }
    }

    signingConfigs {
        // 서명 값은 local.properties 또는 환경변수에서만 읽는다. 없으면 릴리스는 서명 없이 빌드된다.
        if (hasReleaseSigning) {
            create("release") {
                storeFile = releaseStoreFile
                storePassword = releaseStorePassword
                keyAlias = releaseKeyAlias
                keyPassword = releaseKeyPassword
            }
        }
    }

    buildTypes {
        debug {
            buildConfigField("String", "API_BASE_URL", "\"http://10.0.2.2:8000/\"")
            buildConfigField("Boolean", "ENABLE_SERVER_SYNC", "false")
            buildConfigField("Boolean", "PREMIUM_DEBUG_UNLOCK", "false")
            buildConfigField("String", "PREMIUM_SUBSCRIPTION_PRODUCT_ID", "\"took_premium_monthly\"")
            buildConfigField("String", "DEVELOPER_GOOGLE_SUB", buildConfigString(localProperties.getProperty("developerGoogleSub")))
            buildConfigField("String", "GOOGLE_WEB_CLIENT_ID", buildConfigString(localProperties.getProperty("googleWebClientId")))

            buildConfigField("String", "APP_CHECK_DEBUG_TOKEN", buildConfigString(appCheckDebugToken))

            applicationIdSuffix = ".dev"
            versionNameSuffix = "-dev"
            resValue("string", "app_name", "Took.dev")
        }
        release {
            isMinifyEnabled = true
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro"
            )
            buildConfigField("String", "API_BASE_URL", "\"https://api.took.app/\"")
            buildConfigField("Boolean", "ENABLE_SERVER_SYNC", "false")
            buildConfigField("Boolean", "PREMIUM_DEBUG_UNLOCK", "false")
            buildConfigField("String", "PREMIUM_SUBSCRIPTION_PRODUCT_ID", "\"took_premium_monthly\"")
            buildConfigField("String", "DEVELOPER_GOOGLE_SUB", buildConfigString(localProperties.getProperty("developerGoogleSub")))
            buildConfigField("String", "GOOGLE_WEB_CLIENT_ID", buildConfigString(localProperties.getProperty("googleWebClientId")))
            signingConfig = signingConfigs.findByName("release")

//            applicationIdSuffix = ".express"
//            versionNameSuffix = "-express"
//            resValue("string", "app_name", "Took.express")
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }


    testOptions {
        // 문구 테스트는 한국어 기준으로 쓰여 있다. 영어 문구 테스트는 테스트 안에서 언어를 바꾼다.
        unitTests.all {
            it.systemProperty("user.language", "ko")
            it.systemProperty("user.country", "KR")
        }
    }

    buildFeatures {
        compose = true
        buildConfig = true
    }

    packaging {
        resources {
            excludes += setOf(
                "META-INF/INDEX.LIST",
                "META-INF/DEPENDENCIES",
                "META-INF/LICENSE",
                "META-INF/LICENSE.txt",
                "META-INF/NOTICE",
                "META-INF/NOTICE.txt",
                "META-INF/*.kotlin_module",
            )
        }
    }
}

kotlin {
    compilerOptions {
        jvmTarget.set(org.jetbrains.kotlin.gradle.dsl.JvmTarget.JVM_17)
    }
}

configurations.all {
    resolutionStrategy {
        // Firebase AI Logic 등 최신 라이브러리가 Kotlin 2.4 메타데이터를 쓴다.
        // Hilt 프로세서가 이를 읽을 수 있도록 메타데이터 리더 버전을 올린다.
        force("org.jetbrains.kotlin:kotlin-metadata-jvm:2.4.21")
        force("io.grpc:grpc-core:1.66.0")
        force("io.grpc:grpc-android:1.66.0")
        force("io.grpc:grpc-okhttp:1.66.0")
        force("io.grpc:grpc-protobuf-lite:1.66.0")
        force("io.grpc:grpc-stub:1.66.0")
        force("io.grpc:grpc-util:1.66.0")
    }
}

dependencies {
    // AndroidX Core
    implementation(libs.androidx.core.ktx)

    // Compose
    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.ui)
    implementation(libs.androidx.ui.graphics)
    implementation(libs.androidx.ui.tooling.preview)
    implementation(libs.androidx.material3)
    implementation(libs.androidx.material.icons.extended)
    debugImplementation(libs.androidx.ui.tooling)
    debugImplementation(libs.androidx.ui.test.manifest)

    // Navigation
    implementation(libs.androidx.navigation.compose)

    // Activity
    implementation(libs.androidx.activity.compose)

    // Lifecycle
    implementation(libs.androidx.lifecycle.runtime.ktx)
    implementation(libs.androidx.lifecycle.runtime.compose)
    implementation(libs.androidx.lifecycle.viewmodel.compose)

    // Hilt
    implementation(libs.hilt.android)
    ksp(libs.hilt.compiler)
    implementation(libs.hilt.navigation.compose)
    implementation(libs.hilt.work)
    ksp(libs.hilt.androidx.compiler)

    // Room
    implementation(libs.room.runtime)
    implementation(libs.room.ktx)
    ksp(libs.room.compiler)

    // DataStore
    implementation(libs.datastore.preferences)

    // WorkManager
    implementation(libs.work.runtime.ktx)

    // Retrofit + OkHttp (서버 준비용, 사용은 비활성)
    implementation(libs.retrofit)
    implementation(libs.retrofit.converter.moshi)
    implementation(libs.okhttp)
    implementation(libs.okhttp.logging.interceptor)

    // Moshi
    implementation(libs.moshi.kotlin)
    implementation(libs.moshi.adapters)
    ksp(libs.moshi.kotlin.codegen)

    // Google
    implementation(libs.play.services.auth)
    implementation(libs.billing)
    implementation("com.google.api-client:google-api-client-android:2.6.0") {
        exclude(group = "org.apache.httpcomponents")
    }
    implementation("com.google.apis:google-api-services-calendar:v3-rev20240927-2.0.0") {
        exclude(group = "org.apache.httpcomponents")
    }

    // Glance (Widget)
    implementation(libs.glance.appwidget)

    // Coroutines
    implementation(libs.kotlinx.coroutines.android)
    implementation(libs.kotlinx.datetime)

    // Tests
    testImplementation(libs.junit)
    testImplementation(libs.truth)
    testImplementation(libs.kotlinx.coroutines.test)
    androidTestImplementation(libs.androidx.junit)
    androidTestImplementation(libs.androidx.espresso.core)
    androidTestImplementation(platform(libs.androidx.compose.bom))
    androidTestImplementation(libs.androidx.ui.test.junit4)

    // Firebase
    implementation(platform(libs.firebase.bom))
    implementation(libs.firebase.firestore)
    implementation(libs.firebase.analytics)
    implementation(libs.kotlinx.coroutines.play.services)

    // Firebase AI Logic: 온디바이스(Gemini Nano) 우선, 클라우드 폴백 하이브리드 추론
    implementation(libs.firebase.ai)
    implementation(libs.firebase.ai.ondevice)
    ksp(libs.firebase.ai.ksp.processor)
    implementation(libs.kotlinx.serialization.json)
    // AI Logic은 App Check가 강제된다. 해커톤 빌드는 디버그 제공업체만 쓴다.
    debugImplementation(libs.firebase.appcheck.debug)

    // parser
    implementation(libs.took.parser)
}
