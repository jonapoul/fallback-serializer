plugins {
  alias(libs.plugins.buildconfig) apply false
  alias(libs.plugins.detekt) apply false
  alias(libs.plugins.kotlin.jvm) apply false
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
    tasks.register(name) {
      dependsOn(gradle.includedBuild("runtime").task(":$name"))
    }
  }
