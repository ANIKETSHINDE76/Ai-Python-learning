plugins {
    alias(libs.plugins.android.application)
    id("com.chaquo.python")
}

val supabaseUrl = (project.findProperty("SUPABASE_URL") as String?) ?: ""
val supabaseAnonKey = (project.findProperty("SUPABASE_ANON_KEY") as String?) ?: ""
val supabaseBucket = (project.findProperty("SUPABASE_BUCKET") as String?) ?: "question-bank"
val supabaseLevelsRoot = (project.findProperty("SUPABASE_LEVELS_ROOT") as String?) ?: "language/python/levels"
val geminiApiKey = (project.findProperty("GEMINI_API_KEY") as String?) ?: ""

android {
    namespace = "com.example.ldul"
    compileSdk = 35

    defaultConfig {
        applicationId = "com.example.ldul"
        minSdk = 24
        targetSdk = 35
        versionCode = 1
        versionName = "1.0"

        buildConfigField("String", "SUPABASE_URL", "\"$supabaseUrl\"")
        buildConfigField("String", "SUPABASE_ANON_KEY", "\"$supabaseAnonKey\"")
        buildConfigField("String", "SUPABASE_BUCKET", "\"$supabaseBucket\"")
        buildConfigField("String", "SUPABASE_LEVELS_ROOT", "\"$supabaseLevelsRoot\"")
        buildConfigField("String", "GEMINI_API_KEY", "\"$geminiApiKey\"")

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"

        ndk {
            abiFilters += listOf("armeabi-v7a", "arm64-v8a", "x86", "x86_64")
        }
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
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_11
        targetCompatibility = JavaVersion.VERSION_11
    }
    buildFeatures {
        viewBinding = true
        buildConfig = true
    }
}

chaquopy {
    defaultConfig {
        version = "3.11"
        // Avoid host-Python bytecode mismatch warnings when local Python version differs.
        pyc {
            src = false
            pip = false
            stdlib = false
        }
    }
}

dependencies {
    implementation(libs.appcompat)
    implementation(libs.material)
    
    // Room
    implementation(libs.room.runtime)
    implementation(libs.room.ktx)
    implementation(libs.navigation.fragment.ktx)
    implementation(libs.navigation.ui.ktx)
    annotationProcessor(libs.room.compiler)

    // Navigation
    implementation(libs.navigation.fragment)
    implementation(libs.navigation.ui)

    // Lifecycle
    implementation(libs.lifecycle.viewmodel)
    implementation(libs.lifecycle.livedata)

    // WorkManager for Daily Reminders
    implementation("androidx.work:work-runtime:2.9.0")

    // Syntax Highlighting
    implementation("com.github.amrdeveloper:codeview:1.3.9")

    // Supabase CSV sync
    implementation("com.squareup.okhttp3:okhttp:4.12.0")

    testImplementation(libs.junit)
    androidTestImplementation(libs.ext.junit)
    androidTestImplementation(libs.espresso.core)
}
