import java.util.Properties

plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.android)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.ksp)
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

android {
    namespace = "com.dd.took"
    compileSdk = 36

    defaultConfig {
        applicationId = "com.dd.took"
        minSdk = 26
        targetSdk = 35
        versionCode = 10
        versionName = "1.0.8"
        targetSdk = 36
        buildConfigField("String", "PARSER_VERSION", "\"${libs.versions.tookParser.get()}\"")

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"

        vectorDrawables {
            useSupportLibrary = true
        }
    }

    signingConfigs {
        create("release"){
            storeFile = file("..\\key\\took-release-key.jks")
            storePassword = "REMOVED"
            keyAlias = "took_release_key"
            keyPassword = "REMOVED"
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
            signingConfig = signingConfigs.getByName("release")

//            applicationIdSuffix = ".express"
//            versionNameSuffix = "-express"
//            resValue("string", "app_name", "Took.express")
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

configurations.all {
    resolutionStrategy {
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

    // parser
    implementation(libs.took.parser)
}
