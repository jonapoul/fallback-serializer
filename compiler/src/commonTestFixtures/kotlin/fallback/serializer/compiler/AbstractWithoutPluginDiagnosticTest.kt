package fallback.serializer.compiler

// Compiles each file under src/commonTest/data/withoutPlugin with our runtime on the classpath, but
// without our compiler plugin or its opt-in, as when the Gradle plugin isn't applied
open class AbstractWithoutPluginDiagnosticTest : AbstractDiagnosticTest(hasFallbackPlugin = false)
