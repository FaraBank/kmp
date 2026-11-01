plugins {
    alias(libs.plugins.androidApplication)
    alias(libs.plugins.composeMultiplatform)
    alias(libs.plugins.composeCompiler)
}

android {
    namespace = "no1.farabank"
    compileSdk = 37

    defaultConfig {
        applicationId = "no1.farabank.kmp"
        minSdk = 24
        targetSdk = 35
        versionCode = 1
        versionName = "1.0"

        testInstrumentationRunner = "no1.farabank.FaraBankUiTestRunner"
        manifestPlaceholders["appAuthRedirectScheme"] = "farabank"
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
    packaging {
        resources {
            excludes += "/META-INF/{AL2.0,LGPL2.1}"
        }
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_21
        targetCompatibility = JavaVersion.VERSION_21
    }
    testOptions {
        unitTests.isIncludeAndroidResources = true
        unitTests.isReturnDefaultValues = true
    }
}

// R8 allows spaces in method names when the dex min API is 30 or higher.
// The test variant shares the app minSdk (24), so only the test dex and manifest tasks are raised.
val instrumentedTestDexApi = 30
afterEvaluate {
    tasks.configureEach {
        val isInstrumentedTest = name.contains("AndroidTest")
        val adjustsDexOrManifest = name.contains("dex", ignoreCase = true) || name.contains("Manifest")
        if (isInstrumentedTest && adjustsDexOrManifest) {
            forceInstrumentedTestMinSdk(this, instrumentedTestDexApi)
        }
    }
}

dependencies {
    implementation(projects.composeApp)
    implementation(libs.androidx.activity.compose)
    implementation(libs.koin.android)
    implementation(compose.foundation)
    implementation(compose.runtime)
    debugImplementation(libs.androidx.compose.ui.tooling)
    implementation(libs.appauth)
    implementation(libs.kotlinx.serialization.json)
    implementation(libs.androidx.compose.material3)

    implementation(libs.ktor.client.core)
    implementation(libs.ktor.client.logging)
    implementation(libs.ktor.client.cio)
    implementation(libs.ktor.client.content.negotiation)
    implementation(libs.ktor.serialization.kotlinx.json)

    androidTestImplementation(libs.androidx.test.ext.junit)
    androidTestImplementation(libs.espresso.core)
    androidTestImplementation(libs.androidx.compose.ui.test.junit4)
    androidTestImplementation(libs.koin.core)

    testImplementation(libs.junit)
    testImplementation(libs.robolectric)
    testImplementation(libs.androidx.test.core)
    testImplementation(libs.kotlinx.coroutines.test)
    testImplementation(libs.koin.core)
}

fun forceInstrumentedTestMinSdk(task: Task, api: Int) {
    val intProperties = mutableListOf<org.gradle.api.provider.Property<Int>>()
    val stringProperties = mutableListOf<org.gradle.api.provider.Property<String>>()
    fun collect(target: Any) {
        val getter = target.javaClass.methods.firstOrNull { method ->
            method.name == "getMinSdkVersion" &&
                method.parameterCount == 0 &&
                org.gradle.api.provider.Property::class.java.isAssignableFrom(method.returnType)
        } ?: return
        val property = getter.invoke(target)
        val type = property.javaClass.methods
            .firstOrNull { it.name == "getType" && it.parameterCount == 0 }
            ?.invoke(property)
        @Suppress("UNCHECKED_CAST")
        when (type) {
            String::class.java -> stringProperties += property as org.gradle.api.provider.Property<String>
            else -> intProperties += property as org.gradle.api.provider.Property<Int>
        }
    }
    collect(task)
    task.javaClass.methods
        .firstOrNull { it.name == "getDexParams" && it.parameterCount == 0 }
        ?.invoke(task)
        ?.let(::collect)
    task.javaClass.methods
        .firstOrNull { it.name == "getSharedParams" && it.parameterCount == 0 }
        ?.invoke(task)
        ?.let(::collect)
    intProperties.distinct().forEach { property ->
        property.allowChanges()
        property.set(api)
    }
    stringProperties.distinct().forEach { property ->
        property.allowChanges()
        property.set(api.toString())
    }
}

private fun org.gradle.api.provider.Property<*>.allowChanges() {
    var type: Class<*>? = javaClass
    var stateField: java.lang.reflect.Field? = null
    while (type != null && stateField == null) {
        stateField = type.declaredFields.firstOrNull { it.name == "state" }
        type = type.superclass
    }
    val field = stateField ?: return
    field.isAccessible = true
    val state = field.get(this) ?: return
    val flagsField = state.javaClass.declaredFields.firstOrNull { it.name == "flags" } ?: return
    val bitField = state.javaClass.declaredFields.firstOrNull { it.name == "DISALLOW_CHANGES" } ?: return
    flagsField.isAccessible = true
    bitField.isAccessible = true
    val bit = bitField.getByte(null).toInt()
    val flags = flagsField.getByte(state).toInt()
    flagsField.setByte(state, (flags and bit.inv()).toByte())
}

tasks.matching { it.name == "compileDebugAndroidTestKotlin" || it.name == "compileDebugAndroidTestJavaWithJavac" }.configureEach {
    doLast {
        outputs.files.files.forEach { dir ->
            if (dir.exists()) {
                dir.walkTopDown().filter { it.extension == "class" }.forEach { file ->
                    try {
                        val bytes = file.readBytes()
                        val reader = org.objectweb.asm.ClassReader(bytes)
                        val writer = org.objectweb.asm.ClassWriter(0)
                        val visitor = object : org.objectweb.asm.ClassVisitor(org.objectweb.asm.Opcodes.ASM9, writer) {
                            override fun visitMethod(
                                access: Int,
                                name: String,
                                descriptor: String,
                                signature: String?,
                                exceptions: Array<out String>?
                            ): org.objectweb.asm.MethodVisitor {
                                val sanitizedName = if (name.contains(" ") || name.contains(",")) {
                                    name.replace(" ", "_").replace(",", "_")
                                } else {
                                    name
                                }
                                return super.visitMethod(access, sanitizedName, descriptor, signature, exceptions)
                            }
                        }
                        reader.accept(visitor, 0)
                        file.writeBytes(writer.toByteArray())
                    } catch (_: Exception) {
                        // ignore or log if not a valid class file
                    }
                }
            }
        }
    }
}



