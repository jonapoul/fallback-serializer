pluginManagement {
  repositories {
    mavenLocal { content { includeVersionByRegex(".*", ".*", ".*-LOCAL") } }
    maven("https://maven-central.storage-download.googleapis.com/maven2/")
    mavenCentral { mavenContent { excludeModuleByRegex(".*", ".*\\.gradle\\.plugin") } }
    gradlePluginPortal()
    maven("https://central.sonatype.com/repository/maven-snapshots/") {
      mavenContent { snapshotsOnly() }
    }
  }
}

dependencyResolutionManagement {
  repositories {
    mavenLocal { content { includeVersionByRegex(".*", ".*", ".*-LOCAL") } }
    maven("https://maven-central.storage-download.googleapis.com/maven2/")
    mavenCentral { mavenContent { excludeModuleByRegex(".*", ".*\\.gradle\\.plugin") } }
    gradlePluginPortal()
    maven("https://central.sonatype.com/repository/maven-snapshots/") {
      mavenContent { snapshotsOnly() }
    }
  }
}

// Kotlin dev builds are only published to JetBrains' bootstrap repository
if (providers.gradleProperty("fallback.testKotlinVersion").orNull.orEmpty().contains("-dev-")) {
  listOf(
      settings.pluginManagement.repositories,
      settings.dependencyResolutionManagement.repositories,
    )
    .forEach { repositories ->
      repositories.exclusiveContent {
        forRepositories(repositories.maven("https://redirector.kotlinlang.org/maven/bootstrap"))
        filter { includeVersionByRegex("org\\.jetbrains\\.kotlin(\\..*)?", ".*", ".*-dev-.*") }
      }
    }
}
