import org.jetbrains.kotlin.gradle.ExperimentalKotlinGradlePluginApi
import org.jetbrains.kotlin.gradle.dsl.JvmTarget
import org.jetbrains.compose.desktop.application.tasks.AbstractJPackageTask
import java.io.File

plugins {
    alias(libs.plugins.kotlinMultiplatform)
    alias(libs.plugins.androidApplication)
    alias(libs.plugins.composeMultiplatform)
    alias(libs.plugins.composeCompiler)
    alias(libs.plugins.kotlinxSerialization)
    alias(libs.plugins.ksp)
    alias(libs.plugins.room)
}

kotlin {
    jvm("desktop")
    androidTarget {
        @OptIn(ExperimentalKotlinGradlePluginApi::class)
        compilerOptions {
            jvmTarget.set(JvmTarget.JVM_11)
        }
    }

    listOf(
        iosX64(),
        iosArm64(),
        iosSimulatorArm64()
    ).forEach { iosTarget ->
        iosTarget.binaries.framework {
            baseName = "ComposeApp"
            isStatic = true
        }
    }

    sourceSets {
        val desktopMain by getting {
            dependencies {
                implementation(compose.desktop.currentOs)
                implementation(libs.ktor.client.okhttp)
                implementation("org.jetbrains.kotlinx:kotlinx-coroutines-swing:1.10.2")
                implementation("net.java.dev.jna:jna:5.6.0")
            }
        }
        val desktopTest by getting {
            dependencies {
                implementation(compose.desktop.uiTestJUnit4)
            }
        }
        androidMain.dependencies {
            implementation(libs.androidx.compose.ui.tooling.preview)
            implementation(libs.androidx.activity.compose)
            implementation(libs.ktor.client.okhttp)
            implementation("com.google.accompanist:accompanist-systemuicontroller:0.36.0")
        }
        iosMain.dependencies {
            implementation(libs.ktor.client.darwin)
        }
        commonTest.dependencies {
            implementation(kotlin("test"))
            implementation("org.jetbrains.kotlinx:kotlinx-coroutines-test:1.10.2")
        }
        androidInstrumentedTest.dependencies {
            implementation("androidx.compose.ui:ui-test-junit4:1.10.5")
            implementation("androidx.test:runner:1.7.0")
            implementation("androidx.test.espresso:espresso-core:3.7.0")
            implementation("androidx.test.ext:junit:1.3.0")
        }
        commonMain.dependencies {
            implementation(compose.runtime)
            implementation(compose.foundation)
            implementation(compose.animation)
            implementation(libs.compose.material3)
            implementation(compose.ui)
            implementation(compose.components.resources)
            implementation(compose.components.uiToolingPreview)
            implementation(libs.jetbrains.kotlinx.datetime)
            implementation(libs.navigation.compose)
            implementation(libs.lifecycle.runtime.compose)
            implementation(libs.material.icons.extended)

            implementation(libs.ktor.client.core)
            implementation(libs.ktor.client.content.negotiation)
            implementation(libs.ktor.serialization.kotlinx.json)

            implementation(libs.coil.compose)
            implementation(libs.coil.network.ktor)
            implementation(libs.koin.core)
            implementation(libs.koin.compose.viewmodel)

            implementation(libs.androidx.room.runtime)
            implementation(libs.sqlite.bundled)

            implementation(libs.vico.multiplatform)
            implementation(libs.vico.multiplatform.m3)
        }
    }
}

room {
    schemaDirectory("$projectDir/schemas")
}

android {
    namespace = "com.lasso.lassoapp"
    compileSdk = 36

    defaultConfig {
        applicationId = "com.lasso.lassoapp"
        minSdk = 24
        targetSdk = 36
        versionCode = 23
        versionName = "1.6.1"
        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
    }
    packaging {
        resources {
            excludes += "/META-INF/{AL2.0,LGPL2.1}"
        }
    }
    buildTypes {
        getByName("release") {
            isMinifyEnabled = true
            isShrinkResources = true
        }
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_11
        targetCompatibility = JavaVersion.VERSION_11
    }
}

dependencies {
    debugImplementation(libs.androidx.compose.ui.tooling)
    debugImplementation("androidx.compose.ui:ui-test-manifest:1.10.5")
    ksp(libs.androidx.room.compiler)
    add("kspDesktop", libs.androidx.room.compiler)
}

compose.desktop {
    application {
        mainClass = "com.lasso.lassoapp.desktop.MainKt"
        if (System.getProperty("os.name").startsWith("Mac", ignoreCase = true)) {
            // The macOS application menu name must be set before the JVM initializes AWT.
            jvmArgs += "-Xdock:name=Lasso"
        }
        nativeDistributions {
            targetFormats(org.jetbrains.compose.desktop.application.dsl.TargetFormat.Msi,
                org.jetbrains.compose.desktop.application.dsl.TargetFormat.Dmg,
                org.jetbrains.compose.desktop.application.dsl.TargetFormat.Deb)
            packageName = "Lasso"
            packageVersion = "1.6.1"
            // Compose also uses this icon for the Dock when launching the Gradle run task.
            macOS {
                iconFile.set(project.file("desktopIcons/lasso.icns"))
                bundleID = "com.lasso.lassoapp"
                signing {
                    // Opt in with -Pcompose.desktop.mac.sign=true for distribution.
                    // Compose signs nested native code with hardened runtime, a secure
                    // timestamp, and its default JVM entitlements.
                    identity.set(providers.gradleProperty("compose.desktop.mac.signing.identity")
                        .orElse(providers.environmentVariable("LASSO_MAC_SIGNING_IDENTITY")))
                }
            }
            windows { iconFile.set(project.file("desktopIcons/lasso.ico")) }
            modules("java.sql", "jdk.unsupported", "jdk.crypto.ec")
        }
    }
}

if (System.getProperty("os.name").startsWith("Windows", ignoreCase = true)) {
    tasks.register<Exec>("packageMsix") {
        group = "distribution"
        description = "Build an unsigned x64 MSIX for the Lasso Microsoft Store product."
        dependsOn("createDistributable")
        val appImage = layout.buildDirectory.dir("compose/binaries/main/app/Lasso")
        val output = layout.buildDirectory.dir("compose/binaries/main/msix")
        val version = compose.desktop.application.nativeDistributions.packageVersion!!
        inputs.dir(appImage)
        inputs.dir("installer/msix")
        inputs.file("src/desktopMain/composeResources/drawable/lasso_app_icon.png")
        inputs.property("packageVersion", version)
        inputs.property("makeAppxPath", System.getenv("MAKEAPPX_PATH") ?: "auto")
        outputs.file(output.map { it.file("Lasso-$version.0-x64.msix") })
        commandLine("powershell.exe", "-NoProfile", "-ExecutionPolicy", "Bypass", "-File",
            file("installer/msix/PackageMsix.ps1"), "-AppImage", appImage.get().asFile,
            "-Version", version, "-OutputDir", output.get().asFile)
    }
    afterEvaluate {
        val installerResources = layout.buildDirectory.dir("installer/windows")
        val prepareWindowsInstaller = tasks.register<Exec>("prepareWindowsInstaller") {
            dependsOn(rootProject.tasks.matching { it.name == "unzipWix" })
            inputs.dir("installer/windows")
            inputs.property("jdkHome", System.getProperty("java.home"))
            inputs.file("src/commonMain/composeResources/drawable/lasso_icon_minimal.png")
            inputs.file("src/desktopMain/composeResources/drawable/lasso_desktop_wordmark.png")
            outputs.dir(installerResources)
            commandLine("powershell.exe", "-NoProfile", "-ExecutionPolicy", "Bypass", "-File",
                file("installer/windows/PrepareInstaller.ps1"), "-JdkHome", System.getProperty("java.home"),
                "-WixDir", tasks.named<AbstractJPackageTask>("packageMsi").get().wixToolsetDir.get().asFile,
                "-OutputDir", installerResources.get().asFile)
        }
        // Compose clears its own resource directory; package the standard app image with our WiX resources.
        val packageLassoMsi = tasks.register<Exec>("packageLassoMsi") {
            dependsOn("createDistributable", prepareWindowsInstaller)
            val msiTask = tasks.named<AbstractJPackageTask>("packageMsi")
            val output = layout.buildDirectory.dir("compose/binaries/main/msi")
            inputs.dir(layout.buildDirectory.dir("compose/binaries/main/app/Lasso"))
            inputs.dir(installerResources)
            inputs.property("packageVersion", compose.desktop.application.nativeDistributions.packageVersion!!)
            outputs.dir(output)
            doFirst {
                output.get().asFile.mkdirs()
                environment("PATH", msiTask.get().wixToolsetDir.get().asFile.absolutePath + File.pathSeparator + System.getenv("PATH"))
                commandLine(File(msiTask.get().javaHome.get(), "bin/jpackage.exe"),
                    "--verbose", "--type", "msi", "--app-image", layout.buildDirectory.dir("compose/binaries/main/app/Lasso").get().asFile,
                    "--dest", output.get().asFile, "--name", "Lasso",
                    "--app-version", compose.desktop.application.nativeDistributions.packageVersion!!,
                    "--vendor", "Lasso", "--description", "Gestiona las citas y las ventas de tu negocio con Lasso.",
                    "--win-per-user-install", "--win-menu", "--win-dir-chooser",
                    "--install-dir", "LassoDesktop",
                    "--win-upgrade-uuid", "2566b717-910f-3184-b387-ffb676314384",
                    "--resource-dir", installerResources.get().asFile)
            }
        }
        tasks.named("packageMsi") {
            enabled = false
            dependsOn(packageLassoMsi)
        }
    }
}

if (System.getProperty("os.name").startsWith("Mac", ignoreCase = true)) {
    val openMacApp = tasks.register<Exec>("openMacApp") {
        dependsOn("createDistributable")
        // Use Launch Services rather than executing Contents/MacOS/Lasso directly.
        commandLine(
            "/usr/bin/open", "-n", "-W",
            layout.buildDirectory.dir("compose/binaries/main/app/Lasso.app").get().asFile.absolutePath,
        )
    }
    tasks.matching { it.name == "run" }.configureEach {
        // Dock tooltips can retain "java" for a bare JVM despite -Xdock:name.
        // Launch the native Lasso.app bundle so macOS uses its application identity.
        dependsOn(openMacApp)
        enabled = false
    }
}
