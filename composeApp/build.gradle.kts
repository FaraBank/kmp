@file:OptIn(ExperimentalWasmDsl::class)

import org.jetbrains.compose.desktop.application.dsl.TargetFormat
import org.jetbrains.kotlin.gradle.ExperimentalKotlinGradlePluginApi
import org.jetbrains.kotlin.gradle.ExperimentalWasmDsl
import org.jetbrains.kotlin.gradle.dsl.JvmTarget
import org.jetbrains.kotlin.gradle.tasks.KotlinCompilationTask
import java.net.URI
import java.nio.file.Files
import java.nio.file.StandardCopyOption

plugins {
    alias(libs.plugins.kotlinMultiplatform)
    alias(libs.plugins.androidKmpLibrary)
    alias(libs.plugins.composeMultiplatform)
    alias(libs.plugins.composeCompiler)
    alias(libs.plugins.kotlinxSerialization)
    alias(libs.plugins.sqldelight)
    alias(libs.plugins.openapi.generator)
    id("org.litote.openapi.ktor.client.generator.gradle") version "0.7.0"
    kotlin("native.cocoapods")
}

kotlin {
    android {
        namespace = "no1.farabank.commons"
        compileSdk = 37
        minSdk = 24

        androidResources {
            enable = true
        }

        compilerOptions {
            jvmTarget.set(JvmTarget.JVM_21)
			freeCompilerArgs.add("-Xexpect-actual-classes")
        }
    }

    wasmJs {
        browser{
            commonWebpackConfig {
                outputFileName = "composeApp.js"
            }
        }
        binaries.executable()
    }

    js {
        browser {
            commonWebpackConfig {
                outputFileName = "composeApp.js"
            }
        }
        binaries.executable()
        generateTypeScriptDefinitions()
    }


    cocoapods {
        homepage = "..."
        version = "1.0"
        summary = "Shared module"
        ios.deploymentTarget = "16.0"
        pod("AppAuth")

        framework {
            baseName = "ComposeApp"   // or "Shared"
            isStatic = true          // or true, depending on your needs
        }

        // Your existing pod(...) dependencies go here
        // pod("SomeLibrary") { ... }

        // Optional but recommended – points to the Podfile you just created
        podfile = project.file("../iosApp/Podfile")
    }

    targets.all {
        compilations.all {
            compileTaskProvider.configure {
                compilerOptions {
                    freeCompilerArgs.add("-opt-in=kotlin.time.ExperimentalTime")
                }
            }
        }
    }

    iosArm64()
    iosSimulatorArm64()

    jvm {
        compilerOptions {
            jvmTarget.set(JvmTarget.JVM_21)
        }
    }

    sourceSets {
        androidMain {
            kotlin.srcDir(layout.buildDirectory.dir("generated/platform/config"))
        }
        androidMain.dependencies {
            implementation(libs.androidx.compose.ui.tooling.preview)
            implementation(libs.androidx.activity.compose)
            implementation(libs.ktor.client.okhttp)
            implementation(libs.sqldelight.android.driver)
        }

        webMain {
            kotlin.srcDir(layout.buildDirectory.dir("generated/platform/config"))
        }
        webMain.dependencies {
            implementation(libs.web.worker.driver)
            implementation(devNpm("copy-webpack-plugin", "9.1.0"))
            implementation(npm("@cashapp/sqldelight-sqljs-worker", "2.3.2"))
            implementation(npm("sql.js", "1.8.0"))
        }

        iosMain {
            kotlin.srcDir(layout.buildDirectory.dir("generated/platform/config"))
        }
        iosMain.dependencies {
            implementation(libs.ktor.client.darwin)
            implementation(libs.sqldelight.native.driver)
        }
        jvmMain {
            kotlin.srcDir(layout.buildDirectory.dir("generated/platform/config"))
            dependencies {
                implementation(compose.desktop.currentOs)
                implementation(libs.sqldelight.sqlite.driver)
            }
        }
        jvmTest.dependencies {
            implementation(kotlin("test"))
            implementation(libs.kotlinx.coroutines.test)
            implementation(libs.ktor.client.mock)
            implementation(compose.desktop.currentOs)
            @OptIn(org.jetbrains.compose.ExperimentalComposeLibrary::class)
            implementation(compose.uiTest)
        }
        commonMain.dependencies {
            implementation(libs.bignum)

            implementation(compose.runtime)
            implementation(compose.foundation)
            implementation(compose.material3)
            implementation(compose.ui)
            implementation(compose.components.resources)
            implementation(compose.components.uiToolingPreview)

            implementation(libs.navigation.compose)
            implementation(libs.lifecycle.runtime.compose)
            implementation(libs.material.icons.core)

            implementation(libs.ktor.client.core)
            implementation(libs.ktor.client.logging)
            implementation(libs.ktor.client.cio)
            implementation(libs.ktor.client.content.negotiation)
            implementation(libs.ktor.serialization.kotlinx.json)

            implementation(libs.coil.compose)
            implementation(libs.coil.network.ktor)
            implementation(libs.koin.core)
            implementation(libs.koin.compose.viewmodel)
            implementation(libs.sqldelight.primitive.adapters)
			implementation(libs.sqldelight.coroutines.extensions)
            implementation(libs.kotlinx.datetime)

			implementation(libs.kotlinx.coroutines.core)
        }
        commonMain {
            kotlin.srcDir(layout.buildDirectory.dir("generated/openapi/src/commonMain/kotlin"))
        }
    }
}

tasks.register("openApiGet") {
    group = "openapi"
    description = "Downloads the Swagger JSON file from the local server"
    val outputFile = file("swagger/PublicVersion1.json")
    inputs.property("url", "http://localhost:30000/swagger/Version1Public/swagger.json")
    outputs.file(outputFile)

    doLast {
        val uri = URI.create("http://localhost:30000/swagger/Version1Public/swagger.json")
        outputFile.parentFile.mkdirs()
        uri.toURL().openStream().use { input ->
            Files.copy(input, outputFile.toPath(), StandardCopyOption.REPLACE_EXISTING)
        }
    }
}

openApiGenerate {
    generatorName.set("kotlin")
    library.set("multiplatform")
    inputSpec.set(layout.projectDirectory.file("swagger/PublicVersion1.json").asFile.absolutePath)
    outputDir.set(layout.buildDirectory.dir("generated/openapi").get().asFile.absolutePath)
    packageName.set("no1.farabank.api")
    apiPackage.set("no1.farabank.api.endpoints")
    modelPackage.set("no1.farabank.api.models")
    configOptions.set(mapOf(
        "serializationLibrary" to "kotlinx_serialization",
        "enumPropertyNaming" to "UPPERCASE",
        "dateLibrary" to "kotlinx-datetime"
    ))
}

apiClientGenerator {
    generators {
        create("openapi") { // registers a task named generateOpenapi
            outputDirectory = file("build/generated/api")
            openApiFile = file("swagger/PublicVersion1.json")
            basePackage = "no1.farabank.api"
        }
        // you can declare multiple generators
    }
}

sqldelight {
    databases {
        create("Database") {
            packageName.set("no1.farabank.database")
        }
    }
}

compose.resources {
    packageOfResClass = "no1.farabank.generated.resources"
}

tasks.withType<KotlinCompilationTask<*>>().configureEach {
    dependsOn(tasks.named("generateOpenapi"))
}

tasks.matching { it.name.contains("prepareAndroid") && it.name.contains("ArtProfile") }.configureEach {
    dependsOn("generateOpenapi")
}

val buildConfigEnvironments: Map<String, Map<String, Map<String, String>>> = mapOf(
    "dev" to mapOf(
        "and" to mapOf(
            "authClientId" to "KMP\$AND",
            "apiClientId" to "KMP\$AND#1",
        ),
        "ios" to mapOf(
            "authClientId" to "KMP\$IOS",
            "apiClientId" to "KMP\$IOS#1",
        ),
        "web" to mapOf(
            "authClientId" to "KMP\$WEB",
            "apiClientId" to "KMP\$WEB#1",
        ),
        "win" to mapOf(
            "authClientId" to "KMP\$WIN",
            "apiClientId" to "KMP\$WIN#1",
        ),
        "mac" to mapOf(
            "authClientId" to "KMP\$MAC",
            "apiClientId" to "KMP\$MAC#1",
        ),
    ),
)

val fbEnv = providers.environmentVariable("FB_ENV").orElse("dev")
val authRealmUrl = providers.environmentVariable("FB_AUTH_REALM_URL")
val apiUrl = providers.environmentVariable("FB_API_URL")
val authCallbackUrl = providers.environmentVariable("FB_AUTH_CALLBACK").orElse("farabank://oauth/callback")

val buildConfigFields = listOf(
    "authClientId" to "AUTH_CLIENT_ID",
    "apiClientId" to "API_CLIENT_ID",
)

fun writeBuildConfig(platformKey: String) {
    val env = fbEnv.get()
    val authRealmUrl = authRealmUrl.orNull?.takeIf { it.isNotEmpty() }
        ?: error("FB_AUTH_REALM_URL environment variable is not defined.")
    val resolvedApiUrl = apiUrl.orNull?.takeIf { it.isNotEmpty() }
        ?: error("FB_API_URL environment variable is not defined.")
    val callbackUrl = authCallbackUrl.get()
    val settings = buildConfigEnvironments[env]?.get(platformKey)
        ?: error("FB_ENV '$env' has no $platformKey settings. Known environments: ${buildConfigEnvironments.keys.sorted().joinToString()}.")
    val missing = buildConfigFields.map { it.first }.filter { settings[it].isNullOrEmpty() }
    if (missing.isNotEmpty()) {
        error("BuildConfig settings are missing for $platformKey: ${missing.joinToString()}.")
    }
    val constants = listOf(
        "AUTH_REALM_URL" to authRealmUrl,
        "AUTH_CALLBACK_URL" to callbackUrl,
        "AUTH_CLIENT_ID" to settings.getValue("authClientId"),
        "API_URL" to resolvedApiUrl,
        "API_CLIENT_ID" to settings.getValue("apiClientId"),
    ).joinToString("\n") { (constName, value) ->
        "    actual val $constName: String = ${kotlinLiteral(value)}"
    }
    val directory = layout.buildDirectory.dir("generated/platform/config").get().asFile
    listOf("android", "ios", "web").forEach { folder ->
        directory.resolve(folder).deleteRecursively()
    }
    directory.mkdirs()
    directory.resolve("BuildConfig.kt").writeText(
        """
        |package no1.farabank
        |
        |actual object BuildConfig {
        |    actual val ENVIRONMENT: String = ${kotlinLiteral(env)}
        |    actual val PLATFORM: String = ${kotlinLiteral(platformKey)}
        |$constants
        |}
        |
        """.trimMargin()
    )
}

val desktopPlatformKey = when {
    System.getProperty("os.name").contains("Mac", ignoreCase = true) -> "mac"
    else -> "win"
}

val buildConfigCompiles = linkedMapOf(
    "and" to mutableListOf<TaskProvider<out Task>>(),
    "ios" to mutableListOf(),
    "web" to mutableListOf(),
    desktopPlatformKey to mutableListOf(),
)
kotlin.targets.all {
    val platformKey = when {
        name.contains("android", ignoreCase = true) -> "and"
        name.contains("ios", ignoreCase = true) -> "ios"
        name == "js" || name == "wasmJs" -> "web"
        name == "jvm" -> desktopPlatformKey
        else -> null
    } ?: return@all
    compilations.all {
        val compileTask = compileTaskProvider
        buildConfigCompiles.getValue(platformKey).add(compileTask)
        compileTask.configure {
            inputs.property("fbEnv", fbEnv)
            inputs.property("authRealmUrl", authRealmUrl.orElse(""))
            inputs.property("apiUrl", apiUrl.orElse(""))
            inputs.property("authCallbackUrl", authCallbackUrl)
            doFirst {
                writeBuildConfig(platformKey)
            }
        }
    }
}
val androidCompiles = buildConfigCompiles.getValue("and")
val iosCompiles = buildConfigCompiles.getValue("ios")
val webCompiles = buildConfigCompiles.getValue("web")
iosCompiles.forEach { compileTask ->
    compileTask.configure { mustRunAfter(*androidCompiles.toTypedArray()) }
}
webCompiles.forEach { compileTask ->
    compileTask.configure { mustRunAfter(*(androidCompiles + iosCompiles).toTypedArray()) }
}
val desktopCompiles = buildConfigCompiles.getValue(desktopPlatformKey)
desktopCompiles.forEach { compileTask ->
    compileTask.configure { mustRunAfter(*(androidCompiles + iosCompiles + webCompiles).toTypedArray()) }
}

compose.desktop {
    application {
        mainClass = "no1.farabank.MainKt"
        nativeDistributions {
            targetFormats(TargetFormat.Exe, TargetFormat.Msi, TargetFormat.Dmg, TargetFormat.Pkg)
            packageName = "FaraBank"
            packageVersion = "1.0.0"
            description = "FaraBank"
            vendor = "FaraBank"
            windows {
                menuGroup = "FaraBank"
                upgradeUuid = "a3c1e8f4-6b2d-4e7a-9c15-0d8f2b6a4e71"
            }
            macOS {
                bundleID = "no1.farabank.desktop"
            }
        }
    }
}

private fun kotlinLiteral(value: String): String {
    val escaped = value
        .replace("\\", "\\\\")
        .replace("\"", "\\\"")
        .replace("\$", "\\$")
        .replace("\n", "\\n")
        .replace("\r", "\\r")
    return "\"$escaped\""
}