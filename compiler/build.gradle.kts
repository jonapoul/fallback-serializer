import dev.detekt.gradle.Detekt
import org.gradle.api.tasks.PathSensitivity.RELATIVE
import org.jetbrains.kotlin.gradle.dsl.KotlinVersion.KOTLIN_2_3
import org.jetbrains.kotlin.gradle.dsl.abi.ExperimentalAbiValidation

plugins {
  alias(libs.plugins.kotlin.multiplatform)
  alias(libs.plugins.devkit.compiler)
  alias(libs.plugins.publish)
  id("fallback.convention")
}

val pinnedKotlin = libs.versions.kotlin.get()
val versionsFile = layout.settingsDirectory.file("kotlin-versions.txt")
val kotlinVersions =
  providers.fileContents(versionsFile).asText.map { text ->
    text.lines().map(String::trim).filter { it.isNotEmpty() && !it.startsWith("#") }
  }

// Pass -Pfallback.testKotlinVersion to pick the version defaultTest runs on, including ones that
// aren't listed, such as dev builds
val extraKotlin = providers.gradleProperty("fallback.testKotlinVersion")

pluginDevKit {
  pluginPackage = providers.gradleProperty("PLUGIN_ID")
  componentRegistrar = "fallback.serializer.compiler.FallbackCompilerPluginRegistrar"
  commandLineProcessor = "fallback.serializer.compiler.FallbackCommandLineProcessor"
  generateTestsClass = "fallback.serializer.compiler.GenerateTestsKt"

  (kotlinVersions.get() + listOfNotNull(extraKotlin.orNull)).distinct().forEach {
    testAgainst(it, forIde = false)
  }
  defaultTestVersion(extraKotlin.getOrElse(pinnedKotlin))

  versionHierarchy {
    splitDev(2, 3, 20)
    splitDev(2, 4)
  }

  testDataLibraries {
    common(libs.fallback.runtime)
    common(libs.kotlinx.serialization.json)
  }
}

kotlin {
  @OptIn(ExperimentalAbiValidation::class) abiValidation()

  compilerOptions {
    // The plugin runs on the compiler's own stdlib, which can be as old as the oldest supported
    // Kotlin version
    apiVersion.set(KOTLIN_2_3)
  }

  sourceSets.named("commonTestFixtures") {
    dependencies { implementation(kotlin("serialization-compiler-plugin")) }
  }
}

// Other Kotlin versions format the .diag.txt files differently, and newer ones fail if the files
// exist but aren't checked. So those versions run on a copy of the test data without them.
val testData = layout.projectDirectory.dir("src/commonTest/data")
val unpinnedRoot = layout.buildDirectory.dir("unpinned-test-root")
val unpinnedTestData =
  tasks.register<Sync>("unpinnedTestData") {
    from(testData)
    exclude("**/*.diag.txt")
    into(unpinnedRoot.map { it.dir("compiler/src/commonTest/data") })
  }

pluginDevKit.testAgainst.configureEach {
  val isPinned = version.toString() == pinnedKotlin
  testTask {
    inputs.dir(testData).withPropertyName("testData").withPathSensitivity(RELATIVE)
    maxHeapSize = "2g"
    systemProperty("fallback.checkFullDiagnostics", isPinned)
    if (!isPinned) {
      dependsOn(unpinnedTestData)
      setWorkingDir(unpinnedRoot)
    }
  }
}

tasks.withType<Detekt>().configureEach {
  mustRunAfter(pluginDevKit.generateTests, "generateTestsJs")
  exclude { "test-gen" in it.file.path }
}
