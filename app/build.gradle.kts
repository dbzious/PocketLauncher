import java.awt.BasicStroke
import java.awt.Color
import java.awt.Font
import java.awt.RenderingHints
import java.awt.geom.RoundRectangle2D
import java.awt.image.BufferedImage
import java.util.Properties
import javax.imageio.ImageIO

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

    sourceSets {
        getByName("debug") {
            res.srcDir(layout.buildDirectory.dir("generated/debugIconRes"))
        }
    }
}

val generateDebugVersionIconBadge by tasks.registering {
    val verName = android.defaultConfig.versionName ?: "dev"
    val outDir = layout.buildDirectory.dir("generated/debugIconRes/drawable-xxxhdpi")
    inputs.property("versionName", verName)
    outputs.dir(outDir)
    doLast {
        System.setProperty("java.awt.headless", "true")
        val size = 432 // 108dp adaptive foreground @ xxxhdpi (4x)
        val img = BufferedImage(size, size, BufferedImage.TYPE_INT_ARGB)
        val g = img.createGraphics()
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON)
        g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON)
        g.setRenderingHint(RenderingHints.KEY_RENDERING, RenderingHints.VALUE_RENDER_QUALITY)

        val label = verName.trim()
        val fontSize = when {
            label.length <= 3 -> 52f
            label.length <= 5 -> 44f
            else -> 36f
        }
        val font = Font(Font.SANS_SERIF, Font.BOLD, fontSize.toInt())
        g.font = font
        val fm = g.fontMetrics
        val textW = fm.stringWidth(label)
        val padX = 28
        val pillW = (textW + padX * 2).coerceIn(136, 212).toFloat()
        val pillH = 72f
        val pillX = (size - pillW) / 2f
        val pillY = 252f // 63dp..81dp in 108dp adaptive safe zone

        // Subtle drop shadow
        g.color = Color(0, 0, 0, 110)
        g.fill(RoundRectangle2D.Float(pillX, pillY + 4f, pillW, pillH, pillH, pillH))

        // Pill background
        g.color = Color(22, 24, 30, 238)
        g.fill(RoundRectangle2D.Float(pillX, pillY, pillW, pillH, pillH, pillH))

        // Brand coral-red border
        g.color = Color(224, 83, 74, 255)
        g.stroke = BasicStroke(5f)
        g.draw(RoundRectangle2D.Float(pillX + 2.5f, pillY + 2.5f, pillW - 5f, pillH - 5f, pillH - 5f, pillH - 5f))

        // Crisp white version number centered inside the pill
        g.color = Color.WHITE
        val textX = pillX + (pillW - textW) / 2f
        val textY = pillY + (pillH - fm.height) / 2f + fm.ascent
        g.drawString(label, textX, textY)
        g.dispose()

        val targetDir = outDir.get().asFile
        targetDir.mkdirs()
        ImageIO.write(img, "PNG", targetDir.resolve("ic_launcher_debug_version_badge.png"))

        // Monochrome adaptive layer badge (opaque white border + version text, transparent interior)
        val monoImg = BufferedImage(size, size, BufferedImage.TYPE_INT_ARGB)
        val mg = monoImg.createGraphics()
        mg.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON)
        mg.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON)
        mg.setRenderingHint(RenderingHints.KEY_RENDERING, RenderingHints.VALUE_RENDER_QUALITY)
        val monoPillY = 264f // 66dp..84dp, clear of shifted monochrome icon above
        mg.color = Color.WHITE
        mg.stroke = BasicStroke(5.5f)
        mg.draw(RoundRectangle2D.Float(pillX + 2.75f, monoPillY + 2.75f, pillW - 5.5f, pillH - 5.5f, pillH - 5.5f, pillH - 5.5f))
        mg.font = font
        val monoFm = mg.fontMetrics
        val monoTextY = monoPillY + (pillH - monoFm.height) / 2f + monoFm.ascent
        mg.drawString(label, textX, monoTextY)
        mg.dispose()
        ImageIO.write(monoImg, "PNG", targetDir.resolve("ic_launcher_debug_version_badge_mono.png"))
    }
}

tasks.matching { it.name == "generateDebugResources" || it.name == "mergeDebugResources" || it.name == "mapDebugSourceSetPaths" }
    .configureEach { dependsOn(generateDebugVersionIconBadge) }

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
