package fallback.serializer.compiler

import org.jetbrains.kotlin.compiler.plugin.devkit.runners.BackportedFirPhasedDiagnosticTest
import org.jetbrains.kotlin.test.directives.ConfigurationDirectives.WITH_STDLIB
import org.jetbrains.kotlin.test.directives.DiagnosticsDirectives.RENDER_DIAGNOSTICS_FULL_TEXT
import org.jetbrains.kotlin.test.directives.FirDiagnosticsDirectives.DISABLE_GENERATED_FIR_TAGS
import org.jetbrains.kotlin.test.directives.JvmCodegenDirectives.IGNORE_DEXING
import org.jetbrains.kotlin.test.directives.JvmEnvironmentConfigurationDirectives.FULL_JDK
import org.jetbrains.kotlin.test.directives.TestPhaseDirectives.RUN_PIPELINE_TILL
import org.jetbrains.kotlin.test.services.TestPhase

// Compiles each file under src/commonTest/data/diagnostic and checks the reported diagnostics
// against the inline markup and the neighbouring .diag.txt file. Other Kotlin versions format the
// .diag.txt differently, so only the pinned one checks it.
private val isFullTextChecked = System.getProperty("fallback.checkFullDiagnostics").toBoolean()

open class AbstractDiagnosticTest(
  order: PluginOrder = PluginOrder.SerializationFirst,
  hasFallbackPlugin: Boolean = true,
) :
  BackportedFirPhasedDiagnosticTest({
    configurePlugin(order, hasFallbackPlugin)

    defaultDirectives {
      +FULL_JDK
      +WITH_STDLIB
      +IGNORE_DEXING
      +DISABLE_GENERATED_FIR_TAGS
      if (isFullTextChecked) +RENDER_DIAGNOSTICS_FULL_TEXT

      // Unless overridden, assume the test fails in the frontend
      RUN_PIPELINE_TILL.with(TestPhase.FRONTEND)
    }
  })
