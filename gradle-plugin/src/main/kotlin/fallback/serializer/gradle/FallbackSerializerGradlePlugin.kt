package fallback.serializer.gradle

import org.gradle.api.Project
import org.gradle.api.provider.Provider
import org.jetbrains.kotlin.gradle.plugin.KotlinBasePlugin
import org.jetbrains.kotlin.gradle.plugin.KotlinCompilation
import org.jetbrains.kotlin.gradle.plugin.KotlinCompilerPluginSupportPlugin
import org.jetbrains.kotlin.gradle.plugin.SubpluginArtifact
import org.jetbrains.kotlin.gradle.plugin.SubpluginOption

public class FallbackSerializerGradlePlugin : KotlinCompilerPluginSupportPlugin {
  override fun apply(target: Project) {
    // The compiler plugin uses internal compiler APIs, so it might not work with Kotlin versions
    // it isn't tested against.
    val skipVersionCheck =
      target.providers.gradleProperty(SKIP_VERSION_CHECK_PROPERTY).map { it.toBoolean() }
    target.plugins.withType(KotlinBasePlugin::class.java).configureEach { kotlin ->
      if (kotlin.pluginVersion !in KOTLIN_VERSIONS && !skipVersionCheck.getOrElse(false)) {
        target.logger.warn(
          "Fallback Serializer $VERSION is tested against Kotlin ${KOTLIN_VERSIONS.joinToString()}, " +
            "but ${target.displayName} uses Kotlin ${kotlin.pluginVersion}. Set " +
            "$SKIP_VERSION_CHECK_PROPERTY=true to hide this warning",
        )
      }
    }

    // Without it, @Serializable(with = ...) isn't processed and the generated serializers aren't
    // used. A warning, in case the plugin is applied in a way this doesn't see.
    target.afterEvaluate {
      if (!target.pluginManager.hasPlugin(SERIALIZATION_PLUGIN_ID)) {
        target.logger.warn(
          "Fallback Serializer: ${target.displayName} doesn't apply $SERIALIZATION_PLUGIN_ID, so the " +
            "generated serializers won't be used",
        )
      }
    }
  }

  override fun isApplicable(kotlinCompilation: KotlinCompilation<*>): Boolean = true

  override fun applyToCompilation(
    kotlinCompilation: KotlinCompilation<*>,
  ): Provider<List<SubpluginOption>> {
    kotlinCompilation.defaultSourceSet.dependencies { implementation("$GROUP:runtime:$VERSION") }

    // @Fallback needs this opt-in, so using it without this plugin fails to compile. Set on the
    // source sets too, so the IDE sees it.
    kotlinCompilation.allKotlinSourceSets.forEach { it.languageSettings.optIn(OPT_IN_MARKER) }
    kotlinCompilation.compileTaskProvider.configure { it.compilerOptions.optIn.add(OPT_IN_MARKER) }
    return kotlinCompilation.target.project.provider { emptyList() }
  }

  override fun getCompilerPluginId(): String = PLUGIN_ID

  override fun getPluginArtifact(): SubpluginArtifact =
    SubpluginArtifact(groupId = GROUP, artifactId = "compiler", version = VERSION)

  private companion object {
    const val OPT_IN_MARKER = "fallback.serializer.FallbackPluginApplied"
    const val SERIALIZATION_PLUGIN_ID = "org.jetbrains.kotlin.plugin.serialization"
    const val SKIP_VERSION_CHECK_PROPERTY = "fallback.skipKotlinVersionCheck"
  }
}
