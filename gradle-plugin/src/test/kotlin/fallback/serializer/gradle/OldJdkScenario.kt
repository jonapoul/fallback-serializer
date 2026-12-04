package fallback.serializer.gradle

import blueprint.test.assertThatTask
import blueprint.test.buildGradleKts
import blueprint.test.buildsSuccessfully
import blueprint.test.outputContains
import java.io.File
import kotlin.test.Test

private fun jdkPath(version: Int): String =
  File(checkNotNull(System.getProperty("fallback.jdk$version"))).invariantSeparatorsPath

// Gradle on JDK 17, the oldest it runs on, loads our Gradle plugin and the compiler plugin. The app
// runs on JDK 8, so it loads the runtime there.
class OldJdkScenario : FallbackScenarioTest() {
  override val fileTree = fileTree {
    settings()

    "gradle.properties"(
      """
      org.gradle.java.home=${jdkPath(17)}
      org.gradle.java.installations.paths=${jdkPath(8)}
      org.gradle.java.installations.auto-detect=false
      org.gradle.java.installations.auto-download=false
      """
        .trimIndent(),
    )

    buildGradleKts(
      """
      plugins {
        kotlin("jvm")
        kotlin("plugin.serialization")
        id("$PLUGIN_ID")
        application
      }

      kotlin {
        jvmToolchain(8)
      }

      dependencies {
        implementation("org.jetbrains.kotlinx:kotlinx-serialization-json:$KOTLINX_SERIALIZATION_VERSION")
      }

      application {
        mainClass = "MainKt"
      }
      """
        .trimIndent(),
    )

    "src/main/kotlin/Main.kt"(
      """
      import fallback.serializer.Fallback
      import kotlinx.serialization.Serializable
      import kotlinx.serialization.json.Json

      @Serializable
      enum class LogLevel {
        Info,
        @Fallback Unrecognised,
      }

      fun main() {
        println("Java " + System.getProperty("java.specification.version"))
        println("Decoded: " + Json.decodeFromString<LogLevel>("\"Trace\""))
      }
      """
        .trimIndent(),
    )
  }

  @Test
  fun `runs on old JDKs`() = runScenario {
    assertThatTask(":run")
      .buildsSuccessfully()
      .outputContains("Java 1.8")
      .outputContains("Decoded: Unrecognised")
  }
}
