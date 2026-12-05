package fallback.serializer.compiler

import org.jetbrains.kotlin.compiler.plugin.devkit.runners.BackportedFirBlackBoxCodegenTestSpecBase
import org.jetbrains.kotlin.test.directives.JvmCodegenDirectives.IGNORE_DEXING

// Compiles each file under src/commonTest/data/box, then runs its box() function and expects "OK"
open class AbstractBoxTest(order: PluginOrder = PluginOrder.SerializationFirst) :
  BackportedFirBlackBoxCodegenTestSpecBase({
    configurePlugin(order)
    defaultDirectives { +IGNORE_DEXING }
  })
