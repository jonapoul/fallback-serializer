package fallback.serializer.compiler

import org.jetbrains.kotlin.fir.FirSession
import org.jetbrains.kotlin.fir.declarations.getKClassArgument
import org.jetbrains.kotlin.fir.expressions.FirAnnotation
import org.jetbrains.kotlin.fir.types.ConeKotlinType
import org.jetbrains.kotlin.name.Name

internal actual fun FirAnnotation.getKClassArgumentCompat(
  name: Name,
  session: FirSession,
): ConeKotlinType? = getKClassArgument(name, session)
