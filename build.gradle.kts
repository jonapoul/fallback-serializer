plugins {
  base
  alias(libs.plugins.buildconfig) apply false
  alias(libs.plugins.devkit.compiler) apply false
  alias(libs.plugins.devkit.settings) apply false
  alias(libs.plugins.detekt) apply false
  alias(libs.plugins.kotlin.jvm) apply false
  alias(libs.plugins.kotlin.multiplatform) apply false
  alias(libs.plugins.licensee) apply false
  alias(libs.plugins.publish) apply false
  alias(libs.plugins.straitjacket) apply false
}

// Running one of these from the root doesn't reach included builds otherwise
listOf(
    "check",
    "checkSigningConfiguration",
    "compileAll",
    "detektCheck",
    "publishToMavenCentral",
    "publishToMavenLocal",
    "testAll",
    "updateKotlinAbi",
  )
  .forEach { name ->
    val task = if (name in tasks.names) tasks.named(name) else tasks.register(name)
    task.configure {
      dependsOn(gradle.includedBuild("runtime").task(":$name"))
    }
  }
