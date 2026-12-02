package fallback.serializer.compiler

import org.jetbrains.kotlin.compiler.plugin.devkit.runners.BackportedFirBlackBoxCodegenTestSpecBase

// Compiles each file under src/commonTest/data/box, then runs its box() function and expects "OK"
open class AbstractBoxTest(order: PluginOrder = PluginOrder.SerializationFirst) :
  BackportedFirBlackBoxCodegenTestSpecBase({
    configurePlugin(order)
    defaultDirectives { ignoreDexing() }
  })
