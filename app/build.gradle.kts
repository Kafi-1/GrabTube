plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
}

android {
    namespace = "com.grabtube.app"
    compileSdk = 34

    defaultConfig {
        applicationId = "com.grabtube.app"
        // Android 6.0+ for broader low-end coverage (youtubedl-android supports 21+)
        minSdk = 23
        targetSdk = 34
        versionCode = 3
        versionName = "1.2.0-snaplite"

        // Only phone ABIs â€“ smaller install size
        ndk {
            abiFilters += listOf("arm64-v8a", "armeabi-v7a")
        }
    }

    buildTypes {
        release {
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro"
            )
        }
        debug {
            isMinifyEnabled = false
        }
    }

    packaging {
        jniLibs {
            useLegacyPackaging = true
        }
        resources {
            excludes += listOf(
                "META-INF/DEPENDENCIES",
                "META-INF/LICENSE*",
                "META-INF/NOTICE*",
                "META-INF/*.kotlin_module"
            )
        }
    }

    buildFeatures {
        viewBinding = true
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    kotlinOptions {
        jvmTarget = "17"
    }
}

dependencies {
    implementation("androidx.core:core-ktx:1.12.0")
    implementation("androidx.appcompat:appcompat:1.6.1")
    implementation("androidx.constraintlayout:constraintlayout:2.1.4")
    implementation("androidx.recyclerview:recyclerview:1.3.2")
    implementation("com.google.android.material:material:1.11.0")

    implementation("androidx.lifecycle:lifecycle-viewmodel-ktx:2.7.0")
    implementation("androidx.lifecycle:lifecycle-runtime-ktx:2.7.0")
    implementation("androidx.activity:activity-ktx:1.8.2")

    implementation&÷&ræ¦WF'&–ç2æ¶÷FÆ–çƒ¦¶÷FÆ–ç‚Ö6÷&÷WF–æW2ÖæG&ö–C£ãrã2" ¢òòÆ–v‡GvV–v‡B–ÖvRÆöF–ær(	2Æ–Ö—FVBÖVÖ÷'’66†Rf÷"t"FWf–6W0¢–×ÆVÖVçFF–öâ‚&6öÒæv—F‡V"æ'V×FV6‚ævÆ–FS¦vÆ–FS£Bãbã" ¢òòÖVF–2(	2öæÇ’v†BvRæVVBf÷"&Wf–Wp¢–×ÆVÖVçFF–öâ‚&æG&ö–G‚æÖVF–3¦ÖVF–2ÖW†÷Æ–W#£ã"ã"¢–×ÆVÖVçFF–öâ‚&æG&ö–G‚æÖVF–3¦ÖVF–2×V“£ã"ã" ¢òò—BÖFÇVæv–æP¢–×ÆVÖVçFF–öâ‚&6öÒæv—F‡V"ç–W6W&æÖRç–÷WGV&VFÂÖæG&ö–C¦Æ–'&'“£ãRã"¢–×ÆVÖVçFF–öâ‚&6öÒæv—F‡V"ç–W6W&æÖRç–÷WGV&VFÂÖæG&ö–C¦ff×Vs£ãRã"§Ğ