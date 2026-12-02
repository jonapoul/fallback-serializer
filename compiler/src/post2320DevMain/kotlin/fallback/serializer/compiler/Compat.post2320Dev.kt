package fallback.serializer.compiler

import org.jetbrains.kotlin.backend.common.extensions.IrPluginContext
import org.jetbrains.kotlin.ir.symbols.IrClassSymbol
import org.jetbrains.kotlin.ir.symbols.IrSimpleFunctionSymbol
import org.jetbrains.kotlin.name.CallableId
import org.jetbrains.kotlin.name.ClassId

internal actual fun IrPluginContext.findClassCompat(classId: ClassId): IrClassSymbol? =
  finderForBuiltins().findClass(classId)

internal actual fun IrPluginContext.findFunctionsCompat(
  callableId: CallableId,
): Collection<IrSimpleFunctionSymbol> = finderForBuiltins().findFunctions(callableId)
