import java.util.Properties

plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.android)
    alias(libs.plugins.kotlin.compose)
}

val localProps = Properties().apply {
    val file = rootProject.file("local.properties")
    if (file.exists()) {
        file.inputStream().use { load(it) }
    }
}

fun signingProp(name: String): String? =
    System.getenv(name)?.takeIf { it.isNotBlank() }
        ?: localProps.getProperty(name)?.takeIf { it.isNotBlank() }

android {
    namespace = "com.pocketlauncher"
    compileSdk = 36

    defaultConfig {
        applicationId = "com.pocketlauncher"
        minSdk = 31
        targetSdk = 36
        versionCode = 13
        versionName = "1.3"

        val ssDevId = signingProp("SCREENSCRAPER_DEV_ID").orEmpty()
        val ssDevPassword = signingProp("SCREENSCRAPER_DEV_PASSWORD").orEmpty()
        val tgdbPublicKey = signingProp("TGDB_PUBLIC_API_KEY").orEmpty()
        buildConfigField(
            "String",
            "SCREENSCRAPER_DEV_ID",
            "\"${ssDevId.replace("\\", "\\\\").replace("\"", "\\\"")}\""
        )
        buildConfigField(
            "String",
            "SCREENSCRAPER_DEV_PASSWORD",
            "\"${ssDevPassword.replace("\\", "\\\\").replace("\"", "\\\"")}\""
        )
        buildConfigField(
            "String",
            "TGDB_PUBLIC_API_KEY",
            "\"${tgdbPublicKey.replace("\\", "\\\\").replace("\"", "\\\"")}\""
        )
    }

    val releaseStoreFile = signingProp("RELEASE_STORE_FILE")
    val releaseStorePassword = signingProp("RELEASE_STORE_PASSWORD")
    val releaseKeyAlias = signingProp("RELEASE_KEY_ALIAS")
    val releaseKeyPassword = signingProp("RELEASE_KEY_PASSWORD")
    val hasReleaseSigning = releaseStoreFile != null &&
        releaseStorePassword != null &&
        releaseKeyAlias != null &&
        releaseKeyPassword != null

    signingConfigs {
        if (hasReleaseSigning) {
            create("release") {
                storeFile = file(releaseStoreFile!!)
                storePassword = releaseStorePassword
                keyAlias = releaseKeyAlias
                keyPassword = releaseKeyPassword
            }
        }
    }

    buildTypes {
        debug {
            applicationIdSuffix = ".debug"
            versionNameSuffix = "-debug"
        }
        release {
            isMinifyEnabled = true
            isShrinkResources = true
            if (hasReleaseSigning) {
                signingConfig = signingConfigs.getByName("release")
            }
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

    lint {
        disable += "NullSafeMutableLiveData"
    }
}

dependencies {
    testImplementation("junit:junit:4.13.2")
    testImplementation("org.json:json:20231013")
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.lifecycle.runtime.ktx)
    implementation(libs.androidx.lifecycle.viewmodel.compose)
    implementation(libs.androidx.activity.compose)
    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.ui)
    implementation(libs.androidx.ui.graphics)
    implementation(libs.androidx.ui.tooling.preview)
    implementation(libs.androidx.material3)
    implementation(libs.androidx.material.icons.extended)
    implementation(libs.androidx.recyclerview)
    implementation("com.caverock:androidsvg-aar:1.4")
    debugImplementation(libs.androidx.ui.tooling)
}
