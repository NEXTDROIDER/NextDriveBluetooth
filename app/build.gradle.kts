import java.net.URL
import java.net.HttpURLConnection

plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
}

val materialIconNames = listOf(
    "bluetooth", "gamepad", "bluetooth_audio", "headset", "speaker",
    "tv", "computer", "phone_android", "watch", "toys",
    "local_printshop", "devices_other", "tablet_android", "memory"
)

val downloadMaterialIcons by tasks.registering {
    val outputDir = layout.projectDirectory.dir("src/main/res/drawable-nodpi")
    outputs.dir(outputDir)
    doLast {
        val dir = outputDir.asFile
        dir.mkdirs()
        materialIconNames.forEach { icon ->
            val target = dir.resolve("mi_${icon}.png")
            if (!target.exists() || target.length() == 0L) {
                val connection = URL(
                    "https://raw.githubusercontent.com/material-icons/material-icons-png/master/png/white/${icon}/baseline.png"
                ).openConnection() as HttpURLConnection
                connection.connectTimeout = 15000
                connection.readTimeout = 15000
                connection.requestMethod = "GET"
                try {
                    connection.inputStream.use { input ->
                        target.outputStream().use { output -> input.copyTo(output) }
                    }
                    if (target.length() == 0L) {
                        throw GradleException("Downloaded Material icon is empty: ${icon}")
                    }
                } finally {
                    connection.disconnect()
                }
            }
        }
    }
}

tasks.named("preBuild").configure {
    dependsOn(downloadMaterialIcons)
}

android {
    namespace = "com.nextdroider.nextdrive"
    compileSdk = 35

    defaultConfig {
        applicationId = "com.nextdroider.nextdrive"
        minSdk = 26
        targetSdk = 35
        versionCode = 1
        versionName = "0.1.0"
    }

    buildTypes {
        debug {
            applicationIdSuffix = ".debug"
            versionNameSuffix = "-debug"
        }
        release {
            isMinifyEnabled = false
        }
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
    implementation("androidx.activity:activity-ktx:1.10.1")
}
