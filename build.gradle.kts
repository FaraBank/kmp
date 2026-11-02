plugins {
    alias(libs.plugins.androidApplication) apply false
    alias(libs.plugins.androidKmpLibrary) apply false
    alias(libs.plugins.composeCompiler) apply false
    alias(libs.plugins.composeMultiplatform) apply false
    alias(libs.plugins.kotlinMultiplatform) apply false
    alias(libs.plugins.kotlinxSerialization) apply false
    alias(libs.plugins.sqldelight) apply false
}

val connectedAndroidTests = ":androidApp:connectedDebugAndroidTest"

tasks.register("allTests") {
    group = "verification"
    description = "Runs every test in the project. Android device tests run when a device is connected."
    dependsOn(
        ":composeApp:jvmTest",
        ":composeApp:jsBrowserTest",
        ":composeApp:wasmJsBrowserTest",
        ":composeApp:iosSimulatorArm64Test",
        ":androidApp:testDebugUnitTest",
    )
    if (androidDeviceConnected()) {
        dependsOn(connectedAndroidTests)
    } else {
        logger.lifecycle("No Android device is connected, so $connectedAndroidTests is not part of allTests.")
    }
}

fun androidDeviceConnected(): Boolean {
    val adbName = if (System.getProperty("os.name").startsWith("Windows")) "adb.exe" else "adb"
    val sdkDir = sequenceOf(
        System.getenv("ANDROID_HOME"),
        System.getenv("ANDROID_SDK_ROOT"),
        localAndroidSdkDir(),
    ).firstOrNull { !it.isNullOrBlank() }
    val adb = sdkDir?.let { file("$it/platform-tools/$adbName") }?.takeIf { it.canExecute() }
        ?: adbOnPath(adbName)
        ?: return false
    val process = ProcessBuilder(adb.absolutePath, "devices").redirectErrorStream(true).start()
    val output = process.inputStream.bufferedReader().readText()
    process.waitFor()
    return output.lineSequence()
        .drop(1)
        .map { it.trim() }
        .any { line -> line.endsWith("\tdevice") || line.endsWith(" device") }
}

fun adbOnPath(adbName: String): java.io.File? = try {
    val process = ProcessBuilder("which", adbName).redirectErrorStream(true).start()
    val path = process.inputStream.bufferedReader().readText().trim()
    if (process.waitFor() == 0 && path.isNotEmpty()) file(path).takeIf { it.canExecute() } else null
} catch (_: java.io.IOException) {
    null
}

fun localAndroidSdkDir(): String? {
    val properties = file("local.properties")
    if (!properties.isFile) return null
    return properties.readLines()
        .firstOrNull { it.trimStart().startsWith("sdk.dir=") }
        ?.substringAfter("=")
        ?.trim()
        ?.replace("\\:", ":")
        ?.replace("\\\\", "\\")
}