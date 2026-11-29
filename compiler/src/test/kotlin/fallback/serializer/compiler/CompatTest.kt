package fallback.serializer.compiler

import fallback.serializer.compiler.compat.k230.K230Compat
import fallback.serializer.compiler.compat.k240.K240Compat
import kotlin.test.Test
import kotlin.test.assertFailsWith
import kotlin.test.assertSame

class CompatTest {
  @Test
  fun `uses 2_3 compat before 2_4_0`() =
    listOf("2.3.0", "2.3.21", "2.3.20-RC", "2.3.20-dev-1234").forEach { version ->
      assertSame(expected = K230Compat, actual = compatFor(version), message = version)
    }

  @Test
  fun `uses 2_4 compat from 2_4_0`() =
    listOf("2.4.0", "2.4.21", "2.5.0-RC2", "2.10.0", "3.0.0").forEach { version ->
      assertSame(expected = K240Compat, actual = compatFor(version), message = version)
    }

  // Pre-releases go by their base version
  @Test
  fun `uses 2_4 compat for 2_4_0 pre-releases`() =
    listOf("2.4.0-Beta1", "2.4.0-RC", "2.4.0-dev-1234").forEach { version ->
      assertSame(expected = K240Compat, actual = compatFor(version), message = version)
    }

  @Test
  fun `fails on a malformed version`() =
    listOf("", "2.4", "unknown", "v2.4.0").forEach { version ->
      assertFailsWith<IllegalStateException>(message = version) { compatFor(version) }
    }
}
