plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.android)
    id("kotlin-kapt") // 必须保留，用于数据库
}

android {
    namespace = "com.example.calendar"
    compileSdk = 36 // 【修改】改回 36 以配合你的新版依赖库

    defaultConfig {
        applicationId = "com.example.calendar"
        minSdk = 24
        targetSdk = 36 // 【修改】改回 36
        versionCode = 1
        versionName = "1.0"

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
    }

    buildFeatures {
        viewBinding = true
    }

    buildTypes {
        release {
            isMinifyEnabled = false
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro"
            )
        }
    }

    // 【修改】升级到 Java 11，防止新版 SDK 报错
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_11
        targetCompatibility = JavaVersion.VERSION_11
        isCoreLibraryDesugaringEnabled = true
    }
    kotlinOptions {
        jvmTarget = "11"
    }
}

dependencies {
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.appcompat)
    implementation(libs.material)
    implementation(libs.androidx.activity)
    implementation(libs.androidx.constraintlayout)
    testImplementation(libs.junit)
    androidTestImplementation(libs.androidx.junit)
    androidTestImplementation(libs.androidx.espresso.core)

    // Room 数据库依赖
    val room_version = "2.6.1"
    implementation("androidx.room:room-runtime:$room_version")
    implementation("androidx.room:room-ktx:$room_version")
    kapt("androidx.room:room-compiler:$room_version")

    // 【新增 2/2】用于绘制周视图和日视图的强大库
    implementation(files("libs/android-week-view.aar"))
    implementation(files("libs/base-5.3.2.aar"))
    implementation(files("libs/emoji-5.3.2.aar"))

    // Java 8 API 脱糖库 (配合 compileOptions 使用)
    coreLibraryDesugaring("com.android.tools:desugar_jdk_libs:2.0.4")

    // 确保你已经有了 Fragment KTX 和 ViewModel KTX，后面会用到
    implementation("androidx.fragment:fragment-ktx:1.6.2")
    implementation("androidx.lifecycle:lifecycle-viewmodel-ktx:2.6.2")

    // 添加这行，这是库真正需要的版本
    implementation("androidx.emoji:emoji:1.1.0")
    // 如果你之前没有加这个，建议也加上（通常项目自带，以防万一）
    implementation("androidx.core:core-ktx:1.12.0")
}