plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
    id("org.jetbrains.kotlin.plugin.compose")
}

android {
    namespace = "app.wanas"
    compileSdk = 35

    defaultConfig {
        applicationId = "app.wanas"
        minSdk = 24
        targetSdk = 35
        versionCode = 2
        versionName = "2.0.0"
        // اختبار الكتابة (عربي/إنجليزي) على الجهاز — محتاج runner
        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
        // عنوان الـAPI: افتراضيًا المشروع الحقيقي، وفي اختبار «النت واقف» بنبنيه بعنوان ميت
        // (-PapiBaseUrl=https://127.0.0.1:1/) عشان الفشل يبقى من جوه التطبيق مش من إعداد نظام.
        val apiBaseUrl = (project.findProperty("apiBaseUrl") as String?) ?: "https://jsahypfghttityckdkpu.supabase.co"
        buildConfigField("String", "API_BASE_URL", "\"$apiBaseUrl\"")
        // بند ٤١: مفتاح Giphy — زي RN (EXPO_PUBLIC_GIPHY_API_KEY) بيتقرأ من نسخة البناء، مش من الكود.
        // لو مش مضبوط المنتقي بيقول للمستخدم كده بدل ما يعرض صور وهمية.
        val giphyKey = (project.findProperty("giphyApiKey") as? String)
            ?: System.getenv("GIPHY_API_KEY")
            ?: ""
        buildConfigField("String", "GIPHY_API_KEY", "\"$giphyKey\"")
    }
    signingConfigs {
        create("release") {
            val ks = System.getenv("KEYSTORE_FILE")
            if (!ks.isNullOrBlank()) {
                storeFile = file(ks)
                storePassword = System.getenv("KEYSTORE_PASSWORD")
                keyAlias = System.getenv("KEY_ALIAS")
                keyPassword = System.getenv("KEY_PASSWORD")
            }
        }
    }
    buildTypes {
        release {
            isMinifyEnabled = false
            if (!System.getenv("KEYSTORE_FILE").isNullOrBlank()) {
                signingConfig = signingConfigs.getByName("release")
            }
        }
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    kotlinOptions { jvmTarget = "17" }
    buildFeatures {
        compose = true
        buildConfig = true
    }
}

dependencies {
    implementation("io.livekit:livekit-android:2.32.0")
    implementation("io.coil-kt:coil-svg:2.6.0")
    val composeBom = platform("androidx.compose:compose-bom:2024.10.01")
    implementation(composeBom)
    implementation("androidx.core:core-ktx:1.13.1")
    implementation("androidx.activity:activity-compose:1.9.3")
    implementation("androidx.compose.ui:ui")
    implementation("androidx.compose.ui:ui-graphics")
    implementation("androidx.compose.ui:ui-tooling-preview")
    implementation("androidx.compose.material3:material3")
    implementation("androidx.compose.material:material-icons-extended")
    implementation("androidx.navigation:navigation-compose:2.8.4")
    implementation("androidx.lifecycle:lifecycle-runtime-compose:2.8.7")
    // رفع في الخلفية (بند ٢٨٢): الطابور بيصرف والتطبيق مش مفتوح
    implementation("androidx.work:work-runtime-ktx:2.9.1")
    implementation("com.squareup.okhttp3:okhttp:4.12.0")
    // بند ٢٥٦: FCM (مجاني) — نفس مشروع Firebase اللي في التطبيق الحالي (google-services.json)
    implementation("com.google.firebase:firebase-messaging:24.1.0")
    implementation("org.tensorflow:tensorflow-lite:2.16.1")
    implementation("io.coil-kt:coil-compose:2.7.0")
    implementation("androidx.media3:media3-exoplayer:1.6.1")
    implementation("androidx.media3:media3-ui:1.6.1")
    implementation("androidx.media3:media3-transformer:1.6.1")
    implementation("androidx.media3:media3-effect:1.6.1")
    implementation("androidx.security:security-crypto:1.1.0-alpha06")
    debugImplementation("androidx.compose.ui:ui-tooling")
    androidTestImplementation(composeBom)
    androidTestImplementation("androidx.compose.ui:ui-test-junit4")
    androidTestImplementation("androidx.test.ext:junit:1.2.1")
    androidTestImplementation("androidx.test:runner:1.6.2")
    androidTestImplementation("androidx.test.uiautomator:uiautomator:2.3.0")
    debugImplementation("androidx.compose.ui:ui-test-manifest")
}
