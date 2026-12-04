@file:OptIn(ExperimentalWasmDsl::class)

import org.gradle.api.file.DuplicatesStrategy
import org.gradle.api.tasks.Sync
import org.jetbrains.compose.desktop.application.dsl.TargetFormat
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
	compilerOptions {
		freeCompilerArgs.add("-Xexpect-actual-classes")
	}

	android {
		namespace = "no1.farabank.commons"
		compileSdk = 37
		minSdk = 24

		androidResources {
			enable = true
		}
		compilerOptions {
			jvmTarget.set(JvmTarget.JVM_21)
		}
	}

	wasmJs {
		browser {
			commonWebpackConfig {
				outputFileName = "composeApp.js"
			}
			testTask {
				useKarma {
					useChromeHeadless()
				}
			}
		}
		binaries.executable()
	}

	js {
		browser {
			commonWebpackConfig {
				outputFileName = "composeApp.js"
			}
			testTask {
				useKarma {
					useChromeHeadless()
				}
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
		iosTest {
			kotlin.srcDir("src/iosTest/kotlin")
		}
		iosTest.dependencies {
			implementation(kotlin("test"))
			implementation(libs.kotlinx.coroutines.test)
			@OptIn(org.jetbrains.compose.ExperimentalComposeLibrary::class)
			implementation(compose.uiTest)
		}
		webTest.dependencies {
			implementation(kotlin("test"))
			implementation(libs.kotlinx.coroutines.test)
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
			implementation(libs.material.icons.extended)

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
			implementation(libs.sqldelight.async.extensions)
			implementation(libs.kotlinx.datetime)

			implementation(libs.kotlinx.coroutines.core)
		}
		commonMain {
			kotlin.srcDir(layout.buildDirectory.dir("generated/openapi/src/commonMain/kotlin"))
		}
	}
}

// Webpack output and Compose's unpacked Skiko runtime both contain skiko.wasm.
// Gradle 9 fails the distribution copy unless a duplicate strategy is set.
tasks.withType<Sync>().configureEach {
	if (name.endsWith("Distribution")) {
		duplicatesStrategy = DuplicatesStrategy.INCLUDE
	}
}

tasks.register("openApiGet") {
	group = "openapi"
	description = "Downloads the Swagger JSON file from FAB_API_URL"
	val outputFile = file("../assets/Version1Public.json")
	val swaggerUrl = providers.environmentVariable("FAB_API_URL").map { api ->
		val base = api.takeIf { it.isNotEmpty() } ?: error("FAB_API_URL environment variable is not defined.")
		base.trimEnd('/') + "/swagger/Version1Public/swagger.json"
	}
	inputs.property("url", swaggerUrl)
	outputs.file(outputFile)

	doLast {
		val uri = URI.create(
			swaggerUrl.orNull ?: error("FAB_API_URL environment variable is not defined."),
		)
		outputFile.parentFile.mkdirs()
		uri.toURL().openStream().use { input ->
			Files.copy(input, outputFile.toPath(), StandardCopyOption.REPLACE_EXISTING)
		}
	}
}

openApiGenerate {
	generatorName.set("kotlin")
	library.set("multiplatform")
	inputSpec.set(layout.projectDirectory.file("../assets/Version1Public.json").asFile.absolutePath)
	outputDir.set(layout.buildDirectory.dir("generated/openapi").get().asFile.absolutePath)
	packageName.set("no1.farabank.api")
	apiPackage.set("no1.farabank.api.endpoints")
	modelPackage.set("no1.farabank.api.models")
	configOptions.set(
		mapOf(
			"enumPropertyNaming" to "UPPERCASE",
			"dateLibrary" to "kotlinx-datetime"
		)
	)
}

apiClientGenerator {
	generators {
		create("openapi") { // registers a task named generateOpenapi
			outputDirectory = file("build/generated/api")
			openApiFile = file("../assets/Version1Public.json")
			basePackage = "no1.farabank.api"
		}
		// you can declare multiple generators
	}
}

sqldelight {
	databases {
		create("Database") {
			packageName.set("no1.farabank.database")
			generateAsync = true
		}
	}
}

tasks.named("wasmJsBrowserTest", org.jetbrains.kotlin.gradle.targets.js.testing.KotlinJsTest::class).configure {
	val alias = layout.projectDirectory.file("karma/webpack-alias.js").asFile.absolutePath
	doFirst {
		val current = environment["NODE_OPTIONS"].orEmpty()
		if (!current.contains(alias)) {
			environment("NODE_OPTIONS", listOf("--require", alias, current).filter { it.isNotBlank() }.joinToString(" "))
		}
	}
}

compose.resources {
	packageOfResClass = "no1.farabank.generated.resources"
}

tasks.withType<KotlinCompilationTask<*>>().configureEach {
	dependsOn("generateOpenapi")
}

tasks.matching { it.name.contains("prepareAndroid") && it.name.contains("ArtProfile") }.configureEach {
	dependsOn("generateOpenapi")
}

val buildConfigEnvironments: Map<String, Map<String, Map<String, String>>> = mapOf(
	"dev" to mapOf(
		"and" to mapOf(
			"authClientId" to "KMP\$AND",
			"apiClientId" to "KMP\$AND#1",
			"authPostLoginUrl" to "farabank://oauth/callback",
			"authPostLogoutUrl" to "farabank://oauth/logout",
		),
		"ios" to mapOf(
			"authClientId" to "KMP\$IOS",
			"apiClientId" to "KMP\$IOS#1",
			"authPostLoginUrl" to "farabank://oauth/callback",
			"authPostLogoutUrl" to "farabank://oauth/logout",
		),
		"web" to mapOf(
			"authClientId" to "KMP\$WEB",
			"apiClientId" to "KMP\$WEB#1",
			"authPostLoginUrl" to (providers.environmentVariable("FAB_AUTH_POST_LOGIN_URL").orNull?.takeIf { it.isNotEmpty() } ?: error("FAB_AUTH_POST_LOGIN_URL environment variable is not defined.")),
			"authPostLogoutUrl" to (providers.environmentVariable("FAB_AUTH_POST_LOGOUT_URL").orNull?.takeIf { it.isNotEmpty() } ?: error("FAB_AUTH_POST_LOGOUT_URL environment variable is not defined.")),
		),
		"win" to mapOf(
			"authClientId" to "KMP\$WIN",
			"apiClientId" to "KMP\$WIN#1",
			"authPostLoginUrl" to "farabank://oauth/callback",
			"authPostLogoutUrl" to "farabank://oauth/logout",
		),
		"mac" to mapOf(
			"authClientId" to "KMP\$MAC",
			"apiClientId" to "KMP\$MAC#1",
			"authPostLoginUrl" to "farabank://oauth/callback",
			"authPostLogoutUrl" to "farabank://oauth/logout",
		),
	),
)

val fbEnv = providers.environmentVariable("FAB_ENV").orElse("dev")
val authRealmUrl = providers.environmentVariable("FAB_AUTH_REALM_URL")
val apiUrl = providers.environmentVariable("FAB_API_URL")

val buildConfigFields = listOf(
	"authClientId" to "AUTH_CLIENT_ID",
	"apiClientId" to "API_CLIENT_ID",
)

fun writeBuildConfig(platformKey: String) {
	val env = fbEnv.get()
	val authRealmUrl = authRealmUrl.orNull?.takeIf { it.isNotEmpty() } ?: error("FAB_AUTH_REALM_URL environment variable is not defined.")
	val resolvedApiUrl = apiUrl.orNull?.takeIf { it.isNotEmpty() } ?: error("FAB_API_URL environment variable is not defined.")
	val settings = buildConfigEnvironments[env]?.get(platformKey) ?: error("FAB_ENV '$env' has no $platformKey settings. Known environments: ${buildConfigEnvironments.keys.sorted().joinToString()}.")
	val missing = buildConfigFields.map { it.first }.filter { settings[it].isNullOrEmpty() }
	if (missing.isNotEmpty()) {
		error("BuildConfig settings are missing for $platformKey: ${missing.joinToString()}.")
	}
	val constants = listOf(
		"AUTH_REALM_URL" to authRealmUrl,
		"AUTH_POST_LOGIN_URL" to settings.getValue("authPostLoginUrl"),
		"AUTH_POST_LOGOUT_URL" to settings.getValue("authPostLogoutUrl"),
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
			//inputs.property("authPostLoginUrl", authPostLoginUrl.orElse(""))
			//inputs.property("authPostLogoutUrl", authPostLogoutUrl.orElse(""))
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