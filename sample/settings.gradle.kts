rootProject.name = "sample"

apply(from = "../gradle/repositories.gradle.kts")

dependencyResolutionManagement {
  versionCatalogs {
    register("libs") {
      from(files("../gradle/libs.versions.toml"))
      // Pass -Pfallback.testKotlinVersion to build the sample with another Kotlin version
      providers.gradleProperty("fallback.testKotlinVersion").orNull?.let { kotlin ->
        version("kotlin", kotlin)
        // Kotlin 2.3 can't read later versions on non-JVM targets
        if (kotlin.startsWith("2.3.")) {
          version("kotlinx-serialization", "1.10.0")
          version("xmlutil", "0.91.3")
        }
      }
    }
  }
}

// Also included by the main build, but KGP only finds JS dependencies in directly included builds
includeBuild("../runtime")

// Provides the Gradle plugin, and swaps in the main build's compiler project for the
// coordinates the plugin adds
includeBuild("..")

enableFeaturePreview("STABLE_CONFIGURATION_CACHE")
