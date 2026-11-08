import org.jetbrains.kotlin.gradle.dsl.JvmTarget
import java.util.Properties
import org.gradle.api.provider.Property
import org.gradle.api.file.DirectoryProperty
import org.gradle.api.DefaultTask
import org.gradle.api.tasks.Input
import org.gradle.api.tasks.OutputDirectory
import org.gradle.api.tasks.TaskAction

val localProperties = Properties().apply {
    val file = rootProject.file("local.properties")
    if (file.exists()) {
        file.inputStream().use { load(it) }
    }
}

val supabaseUrl = localProperties.getProperty("supabase.url") ?: System.getenv("SUPABASE_URL") ?: ""
val supabaseKey = localProperties.getProperty("supabase.key") ?: System.getenv("SUPABASE_KEY") ?: ""

plugins {
    alias(libs.plugins.kotlinMultiplatform)
    alias(libs.plugins.androidMultiplatformLibrary)
    alias(libs.plugins.kotlinSerialization)
    alias(libs.plugins.sqldelight)
}

kotlin {
    listOf(
        iosArm64(),
        iosSimulatorArm64()
    ).forEach { iosTarget ->
        iosTarget.binaries.framework {
            baseName = "SharedLogic"
            isStatic = true
        }
    }
    android {
        namespace = "dev.thomascheng.petio.petio.sharedLogic"
        compileSdk = libs.versions.android.compileSdk.get().toInt()
        minSdk = libs.versions.android.minSdk.get().toInt()
        compilerOptions {
            jvmTarget = JvmTarget.JVM_11
        }
        androidResources {
            enable = true
        }
        withHostTest {
            isIncludeAndroidResources = true
        }
    }
    sourceSets {
        commonMain.dependencies {
            implementation(libs.sqldelight.coroutines)
            implementation(project.dependencies.platform(libs.supabase.bom))
            implementation(libs.supabase.auth)
            implementation(libs.supabase.postgrest)
            implementation(libs.supabase.storage)
            implementation(libs.supabase.realtime)
            implementation(libs.ktor.client.core)
            implementation(libs.uuid)
            implementation(libs.kotlinx.datetime)
            implementation(libs.kotlinx.serialization.json)
            implementation(libs.kotlinx.coroutines.core)
        }
        androidMain.dependencies {
            implementation(libs.sqldelight.android.driver)
            implementation(libs.ktor.client.okhttp)
        }
        iosMain.dependencies {
            implementation(libs.sqldelight.native.driver)
            implementation(libs.ktor.client.darwin)
        }
        commonTest.dependencies {
            implementation(libs.kotlin.test)
            implementation(libs.kotlinx.coroutines.test)
        }
        getByName("androidHostTest").dependencies {
            implementation(libs.sqldelight.sqlite.driver)
        }
    }
}

abstract class GenerateSupabaseSecretsTask : DefaultTask() {
    @get:Input
    abstract val supabaseUrl: Property<String>

    @get:Input
    abstract val supabaseKey: Property<String>

    @get:OutputDirectory
    abstract val outputDir: DirectoryProperty

    @TaskAction
    fun generate() {
        val dir = outputDir.get().asFile
        val file = dir.resolve("dev/thomascheng/petio/petio/data/supabase/SupabaseSecrets.kt")
        file.parentFile.mkdirs()
        file.writeText("""
            package dev.thomascheng.petio.petio.data.supabase

            internal object SupabaseSecrets {
                const val URL = "${supabaseUrl.get()}"
                const val KEY = "${supabaseKey.get()}"
            }
        """.trimIndent())
    }
}

val generateSupabaseSecrets by tasks.registering(GenerateSupabaseSecretsTask::class) {
    supabaseUrl.set(localProperties.getProperty("supabase.url") ?: System.getenv("SUPABASE_URL") ?: "")
    supabaseKey.set(localProperties.getProperty("supabase.key") ?: System.getenv("SUPABASE_KEY") ?: "")
    outputDir.set(layout.buildDirectory.dir("generated/source/supabase/commonMain"))
}

kotlin.sourceSets.commonMain {
    kotlin.srcDir(generateSupabaseSecrets.map { it.outputDir })
}

sqldelight {
    databases {
        create("PetioDatabase") {
            packageName.set("dev.thomascheng.petio.petio.db")
        }
    }
}