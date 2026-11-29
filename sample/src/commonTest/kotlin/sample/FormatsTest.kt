@file:OptIn(ExperimentalSerializationApi::class)

package sample

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlinx.serialization.BinaryFormat
import kotlinx.serialization.ExperimentalSerializationApi
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.StringFormat
import kotlinx.serialization.builtins.ListSerializer
import kotlinx.serialization.cbor.Cbor
import kotlinx.serialization.protobuf.ProtoBuf
import nl.adaptivity.xmlutil.serialization.XML

// The runtime's tests use older versions of these formats, so this covers the current ones.
// Values are encoded with a newer version of the enum, then decoded with the older one.
class FormatsTest {
  @SerialName("order_status")
  @Serializable
  private enum class ServerOrderStatus {
    Pending,
    @SerialName("in_transit") Shipped,
    Delivered,
    Unknown,
    Refunded,
  }

  private val client = ListSerializer(OrderStatus.serializer())
  private val server = ListSerializer(ServerOrderStatus.serializer())
  private val encoded = listOf(ServerOrderStatus.Refunded, ServerOrderStatus.Shipped)
  private val decoded = listOf(OrderStatus.Unknown, OrderStatus.Shipped)

  @Test fun `decodes unknown cbor value as fallback`() = checkBinary(Cbor)

  @Test fun `decodes unknown protobuf value as fallback`() = checkBinary(ProtoBuf)

  @Test fun `decodes unknown xml value as fallback`() = checkString(XML)

  private fun checkBinary(format: BinaryFormat) =
    assertEquals(
      expected = decoded,
      actual = format.decodeFromByteArray(client, format.encodeToByteArray(server, encoded)),
    )

  private fun checkString(format: StringFormat) =
    assertEquals(
      expected = decoded,
      actual = format.decodeFromString(client, format.encodeToString(server, encoded)),
    )
}
