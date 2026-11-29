package fallback.serializer.compiler

// Runs the same diagnostic tests as AbstractDiagnosticTest, but with our plugin before
// kotlinx.serialization's
open class AbstractFallbackFirstDiagnosticTest : AbstractDiagnosticTest(PluginOrder.FallbackFirst)
