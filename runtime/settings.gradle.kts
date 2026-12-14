rootProject.name = "runtime"

apply(from = "../gradle/repositories.gradle.kts")

pluginManagement {
  includeBuild("../build-logic")

  repositories {
    mavenLocal { content { includeVersionByRegex(".*", ".*", ".*-LOCAL") } }
    maven("https://maven-central.storage-download.googleapis.com/maven2/")
    gradlePluginPortal()
    maven("https://central.sonatype.com/repository/maven-snapshots/") {
      mavenContent { snapshotsOnly() }
    }
  }
}

plugins { id("org.gradle.toolchains.foojay-resolver-convention") version "1.0.0" }

dependencyResolutionManagement {
  versionCatalogs {
    register("libs") {
      from(files("../gradle/libs.versions.toml"))
      // Older compilers can't read klibs from newer ones, so these stay on the oldest supported
      // Kotlin version and libraries it can read
      version("kotlin", "2.3.0")
      version("kotlinx-serialization", "1.9.0")
      version("xmlutil", "0.91.3")
    }
  }
}

enableFeaturePreview("STABLE_CONFIGURATION_CACHE")
