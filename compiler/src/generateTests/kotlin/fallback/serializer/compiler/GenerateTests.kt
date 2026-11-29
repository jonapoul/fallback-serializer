package fallback.serializer.compiler

import org.jetbrains.kotlin.compiler.plugin.devkit.generateDevKitTestsWithJUnit5

fun main() {
  generateDevKitTestsWithJUnit5 {
    testClass<AbstractBoxTest> { model("box") }
    testClass<AbstractFallbackFirstBoxTest> { model("box") }
    testClass<AbstractDiagnosticTest> { model("diagnostic") }
    testClass<AbstractFallbackFirstDiagnosticTest> { model("diagnostic") }
    testClass<AbstractWithoutPluginDiagnosticTest> { model("withoutPlugin") }
  }
}
