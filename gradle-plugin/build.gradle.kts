import org.gradle.api.attributes.Category.CATEGORY_ATTRIBUTE
import org.gradle.api.attributes.Category.LIBRARY
import org.gradle.api.attributes.Usage.JAVA_RUNTIME
import org.gradle.api.attributes.Usage.USAGE_ATTRIBUTE
import org.gradle.api.attributes.java.TargetJvmVersion.TARGET_JVM_VERSION_ATTRIBUTE
import org.gradle.api.tasks.PathSensitivity.RELATIVE
import org.jetbrains.kotlin.gradle.plugin.KotlinPlatformType.Companion.attribute
import org.jetbrains.kotlin.gradle.plugin.KotlinPlatformType.jvm

// Matches JVM_TARGET in build-logic
val OLDEST_JDK = 8

plugins {
  `java-gradle-plugin`
  alias(libs.plugins.blueprint.test)
  alias(libs.plugins.kotlin.jvm)
  alias(libs.plugins.buildconfig)
  alias(libs.plugins.publish)
  id("fallback.convention")
}

val kotlinVersions =
  providers.fileContents(layout.settingsDirectory.file("kotlin-versions.txt")).asText.map { text ->
    text.lines().map { it.trim() }.filter { it.isNotEmpty() && !it.startsWith("#") }
  }

afterEvaluate {
  check(libs.versions.kotlin.get() in kotlinVersions.get()) {
    "kotlin-versions.txt is missing Kotlin ${libs.versions.kotlin.get()}"
  }
}

buildConfig {
  packageName("fallback.serializer.gradle")
  useKotlinOutput {
    internalVisibility = true
    topLevelConstants = true
  }
  buildConfigField("GROUP", providers.gradleProperty("GROUP"))
  buildConfigField("KOTLIN_VERSIONS", kotlinVersions)
  buildConfigField("PLUGIN_ID", providers.gradleProperty("PLUGIN_ID"))
  buildConfigField("VERSION", providers.gradleProperty("VERSION_NAME"))

  sourceSets.named("test") {
    packageName("fallback.serializer.gradle")
    useKotlinOutput { topLevelConstants = true }
    buildConfigField("GRADLE_VERSION", GradleVersion.current().version)
    buildConfigField("KOTLINX_SERIALIZATION_VERSION", libs.versions.kotlinx.serialization)
  }
}

// The compiler plugin and runtime jars, which test projects read from a flatDir repository since
// they aren't published
val testRepoJars = configurations.dependencyScope("testRepoJars")

val testRepoClasspath =
  configurations.resolvable("testRepoClasspath") {
    extendsFrom(testRepoJars)
    isTransitive = false
    attributes {
      attribute(CATEGORY_ATTRIBUTE, objects.named(LIBRARY))
      attribute(USAGE_ATTRIBUTE, objects.named(JAVA_RUNTIME))
      attribute(attribute, jvm)
      // Fails to resolve if a jar says it needs a newer JDK
      attribute(TARGET_JVM_VERSION_ATTRIBUTE, OLDEST_JDK)
    }
  }

// Our own jar, resolved the same way
val ownJarDependency =
  configurations.dependencyScope("ownJarDependency") {
    dependencies.add(project.dependencies.create(project(path)))
  }

val ownJar =
  configurations.resolvable("ownJar") {
    extendsFrom(ownJarDependency.get())
    isTransitive = false
    attributes {
      attribute(CATEGORY_ATTRIBUTE, objects.named(LIBRARY))
      attribute(USAGE_ATTRIBUTE, objects.named(JAVA_RUNTIME))
      attribute(TARGET_JVM_VERSION_ATTRIBUTE, OLDEST_JDK)
    }
  }

// Gradle runs on 17 and newer, and the test app on the oldest JDK
fun jdkPath(version: Int) =
  javaToolchains
    .launcherFor { languageVersion = JavaLanguageVersion.of(version) }
    .map { it.metadata.installationPath.asFile.absolutePath }

val gradleJdk = jdkPath(17)
val appJdk = jdkPath(OLDEST_JDK)

// A Kotlin Gradle plugin older than the ones this plugin supports
val oldKotlinPluginClasspath =
  configurations.register("oldKotlinPluginClasspath") {
    isCanBeResolved = true
    isCanBeConsumed = false
  }

dependencies {
  compileOnly(kotlin("gradle-plugin-api"))
  compileOnly(kotlin("stdlib"))

  testCompileOnly(libs.junit.api)
  testImplementation(kotlin("stdlib"))
  testImplementation(kotlin("test"))
  testImplementation(libs.assertk)
  testImplementation(libs.blueprint.assertk)
  testPluginClasspath(kotlin("gradle-plugin"))
  testPluginClasspath(kotlin("serialization"))
  testRuntimeOnly(libs.junit.launcher)

  testRepoJars(project(":compiler"))
  testRepoJars(libs.fallback.runtime)

  oldKotlinPluginClasspath(kotlin("gradle-plugin", "2.2.21"))
}

val testRepo =
  tasks.register<Sync>("testRepo") {
    from(testRepoClasspath)
    into(layout.buildDirectory.dir("test-repo"))
    // flatDir finds jars by name and version, and the runtime's JVM jar has a -jvm suffix
    rename("runtime-jvm-", "runtime-")
    rename("compiler-k\\w+?-", "compiler-")
  }

tasks.test {
  val testRepoDir = layout.buildDirectory.dir("test-repo")
  inputs.files(testRepo).withPropertyName("testRepo").withPathSensitivity(RELATIVE)
  inputs.files(ownJar).withPropertyName("ownJar").withNormalizer(ClasspathNormalizer::class)

  // Our plugin with the old Kotlin Gradle plugin, in place of the usual plugin classpath
  val oldKotlinClasspath = files(sourceSets.main.map { it.output }, oldKotlinPluginClasspath)
  inputs
    .files(oldKotlinClasspath)
    .withPropertyName("oldKotlinClasspath")
    .withNormalizer(ClasspathNormalizer::class)

  val gradleJdk = gradleJdk
  val appJdk = appJdk
  val oldestJdk = OLDEST_JDK
  jvmArgumentProviders.add {
    listOf(
      "-Dfallback.testRepo=${testRepoDir.get().asFile.absolutePath}",
      "-Dfallback.oldKotlinClasspath=${oldKotlinClasspath.asPath}",
      "-Dfallback.jdk17=${gradleJdk.get()}",
      "-Dfallback.jdk$oldestJdk=${appJdk.get()}",
    )
  }
}

tasks.validatePlugins {
  enableStricterValidation = true
  failOnWarning = true
}

gradlePlugin {
  plugins {
    register("fallbackSerializer") {
      id = providers.gradleProperty("PLUGIN_ID").get()
      implementationClass = "fallback.serializer.gradle.FallbackSerializerGradlePlugin"
    }
  }
}
