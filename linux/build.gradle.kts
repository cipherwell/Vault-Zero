plugins {
    kotlin("jvm") version "2.4.21"
    id("org.jetbrains.kotlin.plugin.compose") version "2.4.21"
    id("org.jetbrains.compose") version "1.13.0"
}

kotlin {
    jvmToolchain(17)
}

dependencies {
    implementation(compose.desktop.currentOs)
    implementation(compose.material3)
    implementation(compose.materialIconsExtended)
    implementation("org.bouncycastle:bcprov-jdk18on:1.87")
    implementation("org.json:json:20240303")
    implementation("org.jetbrains.kotlinx:kotlinx-coroutines-swing:1.10.2")

    testImplementation("junit:junit:4.13.2")
    testImplementation("org.jetbrains.compose.ui:ui-test-junit4:1.13.0")
    testImplementation(kotlin("test"))
}

compose.desktop {
    application {
        mainClass = "com.cipherwell.vaultzero.desktop.MainKt"

        nativeDistributions {
            packageName = "VaultZero"
            packageVersion = "1.9.1"
            description = "VaultZero — offline zero-knowledge vault for Linux"
            vendor = "Cipherwell"
            linux {
                iconFile.set(project.file("src/main/resources/icon.png"))
            }
        }
    }
}

tasks.test {
    maxHeapSize = "1g"
}
