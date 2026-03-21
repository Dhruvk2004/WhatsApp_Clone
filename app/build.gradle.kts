plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.android)
    id("com.google.gms.google-services")
}

android {
    namespace = "com.example.whatsapp_sdk_clone"
    compileSdk = 35

    defaultConfig {
        applicationId = "com.example.whatsapp_sdk_clone"
        minSdk = 24
        targetSdk = 35
        versionCode = 1
        versionName = "1.0"

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
    }

    viewBinding{
        enable = true
    }

    packaging {
        jniLibs {
            excludes += arrayOf(
                "lib/armeabi-v7a/libvudroid.so",
                "lib/x86/libvudroid.so",
                "lib/arm64-v8a/libvudroid.so"
            )
        }
    }

    buildTypes {
        release {
            isMinifyEnabled = true
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro"
            )
        }
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_11
        targetCompatibility = JavaVersion.VERSION_11
    }
    kotlinOptions {
        jvmTarget = "11"
    }
    sourceSets {
        getByName("main") {
            assets {
                srcDirs("src/main/assets")
            }
        }
    }
}

dependencies {
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.appcompat)
    implementation(libs.material)
    implementation(libs.glide)
    annotationProcessor(libs.compiler)
    implementation(libs.androidx.activity)
    implementation(libs.androidx.constraintlayout)
    implementation(libs.androidx.navigation.fragment.ktx)
    implementation(libs.androidx.navigation.ui.ktx)
    implementation(libs.smart.reply.common)
    implementation(libs.androidx.ui.android)
    testImplementation(libs.junit)
    androidTestImplementation(libs.androidx.junit)
    androidTestImplementation(libs.androidx.espresso.core)
    implementation(libs.picasso)
    implementation(libs.material.v1120)
    implementation(platform(libs.firebase.bom))
    implementation(libs.firebase.messaging)
    implementation(libs.firebase.storage.ktx)

    //Cometchat chat sdk
    implementation(libs.chat.sdk.android)

    //This is the new version of calls sdk with no landscape support
    //implementation("com.cometchat:calls-sdk-android:4.1.0")

    //New calls sdk with landscape support
    implementation(libs.calls.sdk.android)

    //This is the old version of calls sdk
    //implementation("com.cometchat:calls-sdk-android:4.0.7-beta2")

    //To upload image to cloud 
    implementation(libs.okhttp)
    implementation(libs.json)
}