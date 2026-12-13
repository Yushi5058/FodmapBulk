plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
    id("org.jetbrains.kotlin.plugin.compose")
    id("com.google.devtools.ksp")
}

fun quote(value: String): String =
    "\"" + value.replace("\\", "\\\\").replace("\"", "\\\"") + "\""

android {
    namespace = "com.fodmapbulk.app"
    compileSdk = 35

    defaultConfig {
        applicationId = "com.fodmapbulk.app"
        minSdk = 24
        targetSdk = 35
        versionCode = 2
        versionName = "1.1.0"
        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"

        // Optional cloud-provider defaults. Never hardcode secrets in source; put values in
        // gitignored local.properties. Ollama is the free default (local/LAN server).
        buildConfigField(
            "String",
            "AI_PROVIDER",
            quote(
                project.findProperty("ai.provider")?.toString()
                    ?: project.findProperty("grok.provider")?.toString()
                    ?: "ollama"
            )
        )
        buildConfigField(
            "String",
            "AI_MODEL",
            quote(
                project.findProperty("ai.model")?.toString()
                    ?: project.findProperty("grok.model")?.toString()
                    ?: "gpt-oss:20b"
            )
        )
        buildConfigField(
            "String",
            "AI_BASE_URL",
            quote(
                project.findProperty("ai.base.url")?.toString()
                    ?: project.findProperty("grok.base.url")?.toString()
                    ?: "http://localhost:11434/v1/"
            )
        )
        buildConfigField(
            "String",
            "AI_API_KEY",
            quote(
                project.findProperty("ai.api.key")?.toString()
                    ?: project.findProperty("grok.api.key")?.toString()
                    ?: ""
            )
        )
        // Off by default: no timeout while no local server is running. In-app toggle enables it.
        buildConfigField(
            "Boolean",
            "AI_ENABLED",
            (project.findProperty("ai.enabled")?.toString()?.toBoolean() ?: false).toString()
        )

        // Vision label/ingredient scanning. Configure through environment variables
        // (preferred) or gitignored local.properties properties. Never commit keys.
        fun visionValue(env: String, property: String, fallback: String = ""): String =
            System.getenv(env)?.takeIf { it.isNotBlank() }
                ?: project.findProperty(property)?.toString()?.takeIf { it.isNotBlank() }
                ?: fallback

        buildConfigField(
            "String",
            "VISION_BASE_URL",
            quote(visionValue("VISION_BASE_URL", "vision.base.url"))
        )
        buildConfigField(
            "String",
            "VISION_MODEL",
            quote(visionValue("VISION_MODEL", "vision.model"))
        )
        buildConfigField(
            "String",
            "VISION_API_KEY",
            quote(visionValue("VISION_API_KEY", "vision.api.key"))
        )
        buildConfigField(
            "Boolean",
            "VISION_ENABLED",
            visionValue("VISION_ENABLED", "vision.enabled")
                .ifBlank { if (visionValue("VISION_BASE_URL", "vision.base.url").isNotBlank()) "true" else "false" }
                .toBoolean()
                .toString()
        )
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
            excludes += "/META-INF/{AL2.0,LGPL2.1}"
        }
    }
}

dependencies {
    implementation(platform("androidx.compose:compose-bom:2024.12.01"))
    implementation("androidx.compose.ui:ui")
    implementation("androidx.compose.ui:ui-graphics")
    implementation("androidx.compose.ui:ui-tooling-preview")
    implementation("androidx.compose.material3:material3")
    implementation("androidx.compose.material:material-icons-extended")
    implementation("androidx.activity:activity-compose:1.9.3")
    implementation("androidx.core:core-ktx:1.15.0")
    implementation("androidx.lifecycle:lifecycle-runtime-ktx:2.8.7")
    implementation("androidx.lifecycle:lifecycle-viewmodel-compose:2.8.7")
    implementation("androidx.navigation:navigation-compose:2.8.5")

    implementation("androidx.room:room-runtime:2.6.1")
    implementation("androidx.room:room-ktx:2.6.1")
    ksp("androidx.room:room-compiler:2.6.1")

    implementation("com.squareup.retrofit2:retrofit:2.11.0")
    implementation("com.squareup.retrofit2:converter-moshi:2.11.0")
    implementation("com.squareup.moshi:moshi:1.15.1")
    implementation("com.squareup.moshi:moshi-kotlin:1.15.1")
    implementation("com.squareup.okhttp3:okhttp:4.12.0")

    implementation("org.jetbrains.kotlinx:kotlinx-coroutines-android:1.9.0")

    implementation("com.journeyapps:zxing-android-embedded:4.3.0")

    val cameraxVersion = "1.4.1"
    implementation("androidx.camera:camera-core:$cameraxVersion")
    implementation("androidx.camera:camera-camera2:$cameraxVersion")
    implementation("androidx.camera:camera-lifecycle:$cameraxVersion")
    implementation("androidx.camera:camera-view:$cameraxVersion")

    debugImplementation("androidx.compose.ui:ui-tooling")
    debugImplementation("androidx.compose.ui:ui-test-manifest")

    testImplementation("junit:junit:4.13.2")
    // Real org.json for local JVM tests (android.jar ships stubs that throw).
    testImplementation("org.json:json:20180813")
    androidTestImplementation("androidx.test.ext:junit:1.2.1")
    androidTestImplementation("androidx.test.espresso:espresso-core:3.6.1")
    androidTestImplementation(platform("androidx.compose:compose-bom:2024.12.01"))
    androidTestImplementation("androidx.compose.ui:ui-test-junit4")
}
