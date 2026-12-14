plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.plugin.compose")
}

val gymFlowApi = "https://api.bayyareddydanduri.workers.dev/api/v1"
val exerciseApi = providers.gradleProperty("exerciseDbApi").orNull?.trimEnd('/')

android {
    namespace = "com.fitness.tv"
    compileSdk = 35

    defaultConfig {
        applicationId = "com.fitness.tv"
        minSdk = 26
        targetSdk = 35
        versionCode = 1
        versionName = "1.0.0"

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
    }

    buildTypes {
        debug {
            val exercises = exerciseApi ?: "https://oss.exercisedb.dev/api/v1"
            buildConfigField("String", "EXERCISE_API", "\"$exercises\"")
            val api = if (providers.gradleProperty("localGymFlow").isPresent) {
                "http://10.0.2.2:5081/api/v1"
            } else gymFlowApi
            buildConfigField("String", "GYM_FLOW_API", "\"$api\"")
        }
        release {
            buildConfigField("String", "EXERCISE_API", "\"${exerciseApi.orEmpty()}\"")
            buildConfigField("String", "GYM_FLOW_API", "\"$gymFlowApi\"")
            isMinifyEnabled = false
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro"
            )
        }
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    buildFeatures {
        compose = true
        buildConfig = true
    }
}

kotlin {
    compilerOptions {
        jvmTarget.set(org.jetbrains.kotlin.gradle.dsl.JvmTarget.JVM_17)
    }
}

dependencies {
    implementation("com.google.zxing:core:3.5.3")
    implementation("androidx.room:room-runtime:2.6.1")
    annotationProcessor("androidx.room:room-compiler:2.6.1")
    // Android TV & Compose BOM
    val composeBom = platform("androidx.compose:compose-bom:2024.12.01")
    implementation(composeBom)
    androidTestImplementation(composeBom)

    implementation("androidx.core:core-ktx:1.15.0")
    implementation("androidx.lifecycle:lifecycle-runtime-ktx:2.8.7")
    implementation("androidx.activity:activity-compose:1.9.3")

    // Compose UI
    implementation("androidx.compose.ui:ui")
    implementation("androidx.compose.ui:ui-graphics")
    implementation("androidx.compose.ui:ui-tooling-preview")
    implementation("androidx.compose.material3:material3")

    // Android TV Jetpack Compose (Leanback & TV Material)
    implementation("androidx.tv:tv-foundation:1.0.0-alpha11")
    implementation("androidx.tv:tv-material:1.0.0")

    // Video Player (Media3 / ExoPlayer for motivational videos from Source X)
    implementation("androidx.media3:media3-exoplayer:1.5.1")
    implementation("androidx.media3:media3-ui:1.5.1")
    implementation("androidx.media3:media3-exoplayer-hls:1.5.1")

    // Workout Animations & Networking (Lottie, Coil, Retrofit for API Y)
    implementation("com.airbnb.android:lottie-compose:6.6.2")
    implementation("io.coil-kt:coil-compose:2.7.0")
    implementation("com.squareup.retrofit2:retrofit:2.11.0")
    implementation("com.squareup.retrofit2:converter-gson:2.11.0")
    implementation("com.squareup.okhttp3:logging-interceptor:4.12.0")

    // Icons & Navigation
    implementation("androidx.navigation:navigation-compose:2.8.5")
    implementation("androidx.compose.material:material-icons-extended")

    // Testing & Debugging
    debugImplementation("androidx.compose.ui:ui-tooling")
    debugImplementation("androidx.compose.ui:ui-test-manifest")
    testImplementation("junit:junit:4.13.2")
    androidTestImplementation("androidx.test.ext:junit:1.2.1")
    androidTestImplementation("androidx.test.espresso:espresso-core:3.6.1")
}


