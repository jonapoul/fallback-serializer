package fallback.serializer.compiler

import org.jetbrains.kotlin.backend.common.extensions.IrPluginContext
import org.jetbrains.kotlin.fir.FirSession
import org.jetbrains.kotlin.fir.expressions.FirAnnotation
import org.jetbrains.kotlin.fir.types.ConeKotlinType
import org.jetbrains.kotlin.ir.symbols.IrClassSymbol
import org.jetbrains.kotlin.ir.symbols.IrSimpleFunctionSymbol
import org.jetbrains.kotlin.name.CallableId
import org.jetbrains.kotlin.name.ClassId
import org.jetbrains.kotlin.name.Name

internal expect fun IrPluginContext.findClassCompat(classId: ClassId): IrClassSymbol?

internal expect fun IrPluginContext.findFunctionsCompat(
  callableId: CallableId,
): Collection<IrSimpleFunctionSymbol>

// Kotlin 2.4.0 dropped the session parameter
internal expect fun FirAnnotation.getKClassArgumentCompat(
  name: Name,
  session: FirSession,
): ConeKotlinType?
