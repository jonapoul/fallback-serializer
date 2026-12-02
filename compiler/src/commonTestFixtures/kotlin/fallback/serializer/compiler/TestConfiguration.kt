package fallback.serializer.compiler

import org.jetbrains.kotlin.backend.common.extensions.IrGenerationExtension
import org.jetbrains.kotlin.compiler.plugin.CompilerPluginRegistrar.ExtensionStorage
import org.jetbrains.kotlin.config.CompilerConfiguration
import org.jetbrains.kotlin.fir.extensions.FirExtensionRegistrarAdapter
import org.jetbrains.kotlin.test.builders.RegisteredDirectivesBuilder
import org.jetbrains.kotlin.test.builders.TestConfigurationBuilder
import org.jetbrains.kotlin.test.directives.LanguageSettingsDirectives.OPT_IN
import org.jetbrains.kotlin.test.directives.model.DirectivesContainer
import org.jetbrains.kotlin.test.directives.model.SimpleDirective
import org.jetbrains.kotlin.test.model.TestModule
import org.jetbrains.kotlin.test.services.EnvironmentConfigurator
import org.jetbrains.kotlin.test.services.TestServices
import org.jetbrains.kotlinx.serialization.compiler.extensions.SerializationLoweringExtension
import org.jetbrains.kotlinx.serialization.compiler.fir.FirSerializationExtensionRegistrar

// The order the compiler runs the two plugins in, for both FIR and IR. A real build can set it with
// -Xcompiler-plugin-order.
enum class PluginOrder {
  SerializationFirst,
  FallbackFirst,
}

// Without our plugin, only kotlinx.serialization's runs, as when our runtime is added without the
// Gradle plugin
fun TestConfigurationBuilder.configurePlugin(
  order: PluginOrder = PluginOrder.SerializationFirst,
  hasFallbackPlugin: Boolean = true,
) {
  useConfigurators({ PluginRegistrarConfigurator(it, order, hasFallbackPlugin) })

  // The Gradle plugin opts in to this alongside adding our compiler plugin
  if (hasFallbackPlugin) defaultDirectives { OPT_IN.with(FALLBACK_OPT_IN_MARKER) }
}

private const val FALLBACK_OPT_IN_MARKER = "fallback.serializer.FallbackPluginApplied"

// Avoids loading R8 from the classpath. Kotlin 2.5.20 moves the directive from
// CodegenTestDirectives to JvmCodegenDirectives, so it's looked up by name.
fun RegisteredDirectivesBuilder.ignoreDexing() {
  val directive =
    listOf("JvmCodegenDirectives", "CodegenTestDirectives").firstNotNullOfOrNull { name ->
      val container =
        runCatching { Class.forName("org.jetbrains.kotlin.test.directives.$name") }
          .getOrNull()
          ?.getField("INSTANCE")
          ?.get(null) as? DirectivesContainer
      container?.get("IGNORE_DEXING") as? SimpleDirective
    } ?: error("No IGNORE_DEXING directive")
  +directive
}

// Registers our plugin alongside kotlinx.serialization's, as a consumer's build would
class PluginRegistrarConfigurator(
  testServices: TestServices,
  private val order: PluginOrder,
  private val hasFallbackPlugin: Boolean,
) : EnvironmentConfigurator(testServices) {
  override fun ExtensionStorage.registerCompilerExtensions(
    module: TestModule,
    configuration: CompilerConfiguration,
  ) {
    if (order == PluginOrder.FallbackFirst) registerFallback(configuration)
    FirExtensionRegistrarAdapter.registerExtension(FirSerializationExtensionRegistrar())
    IrGenerationExtension.registerExtension(SerializationLoweringExtension())
    if (order == PluginOrder.SerializationFirst) registerFallback(configuration)
  }

  private fun ExtensionStorage.registerFallback(configuration: CompilerConfiguration) {
    if (hasFallbackPlugin) {
      with(FallbackCompilerPluginRegistrar()) { registerExtensions(configuration) }
    }
  }
}
