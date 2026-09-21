@file:OptIn(ExperimentalWasmDsl::class)

import org.jetbrains.kotlin.gradle.ExperimentalKotlinGradlePluginApi
import org.jetbrains.kotlin.gradle.ExperimentalWasmDsl
import org.jetbrains.kotlin.gradle.dsl.JvmTarget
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
        namespace = "farayan.farabank.shared"
        compileSdk = 37
        minSdk = 24

        androidResources {
            enable = true
        }

        @OptIn(ExperimentalKotlinGradlePluginApi::class)
        compilerOptions {
            jvmTarget.set(JvmTarget.JVM_21)
        }
    }

    wasmJs {
        browser(){
            commonWebpackConfig {
                outputFileName = "composeApp.js"
            }
        }
        binaries.executable()
    }

    js {
        browser()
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

    sourceSets {
        androidMain.dependencies {
            implementation(libs.androidx.compose.ui.tooling.preview)
            implementation(libs.androidx.activity.compose)
            implementation(libs.ktor.client.okhttp)
            implementation(libs.sqldelight.android.driver)
        }

        wasmJsMain.dependencies {
            implementation(libs.web.worker.driver)
            implementation(devNpm("copy-webpack-plugin", "9.1.0"))
            implementation(npm("@cashapp/sqldelight-sqljs-worker", "2.3.2"))
            implementation(npm("sql.js", "1.8.0"))
        }

        jsMain.dependencies {
            implementation(libs.web.worker.driver)
            implementation(devNpm("copy-webpack-plugin", "9.1.0"))
            implementation(npm("@cashapp/sqldelight-sqljs-worker", "2.3.2"))
            implementation(npm("sql.js", "1.8.0"))
        }

        iosMain.dependencies {
            implementation(libs.ktor.client.darwin)
            implementation(libs.sqldelight.native.driver)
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
            implementation(libs.kotlinx.datetime)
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
    packageName.set("farayan.farabank.api")
    apiPackage.set("farayan.farabank.api.endpoints")
    modelPackage.set("farayan.farabank.api.models")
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
            basePackage = "farayan.farabank.api"
        }
        // you can declare multiple generators
    }
}

sqldelight {
    databases {
        create("Database") {
            packageName.set("farayan.farabank.database")
        }
    }
}

tasks.withType<org.jetbrains.kotlin.gradle.tasks.KotlinCompile>().configureEach {
    dependsOn(tasks.named("generateOpenapi"))
}

tasks.matching { it.name.contains("prepareAndroid") && it.name.contains("ArtProfile") }.configureEach {
    dependsOn("generateOpenapi")
}