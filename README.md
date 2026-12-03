# fallback-serializer

[![Latest release on Maven Central](https://img.shields.io/maven-central/v/dev.jonpoulton.fallbackserializer/dev.jonpoulton.fallbackserializer.gradle.plugin)](https://central.sonatype.com/artifact/dev.jonpoulton.fallbackserializer/dev.jonpoulton.fallbackserializer.gradle.plugin)
[![CI](https://github.com/jonapoul/fallback-serializer/actions/workflows/ci.yml/badge.svg)](https://github.com/jonapoul/fallback-serializer/actions/workflows/ci.yml)
[![License](https://img.shields.io/github/license/jonapoul/fallback-serializer)](LICENSE.txt)

With [kotlinx.serialization](https://github.com/Kotlin/kotlinx.serialization), one enum value your app doesn't know about throws away the whole response:

```kotlin
@Serializable
enum class OrderStatus { Pending, Shipped, Cancelled }

@Serializable
data class Order(val id: Long, val status: OrderStatus)

Json.decodeFromString<Order>("""{"id":123,"status":"Refunded"}""")
// SerializationException: com.example.OrderStatus does not contain element with name 'Refunded' at path $.status
```

That happens whenever a server adds an enum value before every client has updated, or an older app version reads a file a newer one wrote.

This compiler plugin fixes it with one annotation:

```diff
 @Serializable
 enum class OrderStatus {
   Pending,
   Shipped,
   Cancelled,
+  @Fallback Unknown,
 }
```

```kotlin
Json.decodeFromString<Order>("""{"id":123,"status":"Refunded"}""")
// Order(id = 123, status = OrderStatus.Unknown)
```

It works on every platform kotlinx.serialization supports.

## Setup

In `settings.gradle.kts`:

```kotlin
pluginManagement {
  repositories {
    mavenCentral()
  }
}
```

In `build.gradle.kts`:

```kotlin
plugins {
  kotlin("multiplatform") // or kotlin("jvm"), etc.
  kotlin("plugin.serialization")
  id("dev.jonpoulton.fallbackserializer") version "<version>"
}
```

The Gradle plugin adds the small `dev.jonpoulton.fallbackserializer:runtime` dependency, which holds the `@Fallback` annotation and `FallbackEnumSerializer`, the base class of the generated serializers.

See [Compatibility](#compatibility) for the supported Kotlin versions.

## Why not just...?

### ...write a `KSerializer`?

You can, and for one enum that might be fine. Once you have several, the boilerplate builds up, and the usual versions get things wrong that this plugin gets right:

|                                                            | Hand-written string serializer | Generic `EnumWithFallbackSerializer` | This plugin |
|------------------------------------------------------------|:------------------------------:|:------------------------------------:|:-----------:|
| Code per enum                                              |        Whole serializer        | Subclass + `@Serializable(with = …)` | `@Fallback` |
| `@SerialName` on entries                                   |           By hand              |              Usually               |     Yes     |
| `@JsonNames` and other `@SerialInfo` annotations           |              No                |                  No                  |     Yes     |
| Descriptor kind is `ENUM` (needed for ProtoBuf, schemas)   |   No, usually `STRING`         |                Varies                |     Yes     |
| Misuse caught at compile time                              |              No                |                  No                  |     Yes     |

The plugin generates the same serializer you'd write by hand, from the enum's own declaration, so it can't drift out of sync when entries are added or renamed.

### ...use `coerceInputValues`?

`Json { coerceInputValues = true }` only covers class properties that have a default value, and only in JSON. This plugin changes the enum's own serializer, so it works anywhere the enum is decoded: top-level values, lists, maps, and properties without defaults. One unknown value in a list doesn't stop the rest of it from decoding. It also works in formats other than JSON.

The two work together. `Json` swaps an unknown value for the property's default before this plugin sees it, so a property with a default gets that default, and one without a default gets the fallback entry:

```kotlin
@Serializable
data class Order(val withDefault: OrderStatus = OrderStatus.Pending, val withoutDefault: OrderStatus)

val json = Json { coerceInputValues = true }
json.decodeFromString<Order>("""{"withDefault":"Refunded","withoutDefault":"Refunded"}""")
// -> Order(withDefault = OrderStatus.Pending, withoutDefault = OrderStatus.Unknown)
```

### ...avoid a compiler plugin altogether?

Compiler plugins depend on internal compiler APIs, so the risk is being stuck on an old Kotlin version. Three things keep that risk low:

- Every supported Kotlin version is tested in CI, and a [daily job](.github/workflows/kotlin-dev.yml) tests the latest Kotlin dev build, so breakage shows up before a Kotlin release, not after.
- One plugin release supports a range of Kotlin versions (currently 2.3.0 - 2.5.0), so you don't need to upgrade the two together.
- Leaving is cheap. See [Removing the plugin](#removing-the-plugin).

## Usage

```kotlin
import fallback.serializer.Fallback

@Serializable
enum class OrderStatus {
  Pending,
  @SerialName("in_transit") Shipped,
  @Fallback Unknown,
}

Json.decodeFromString<OrderStatus>("\"Pending\"")    // -> OrderStatus.Pending
Json.decodeFromString<OrderStatus>("\"in_transit\"") // -> OrderStatus.Shipped
Json.decodeFromString<OrderStatus>("\"Refunded\"")   // -> OrderStatus.Unknown
```

The generated serializer is applied automatically, so a plain `@Serializable` is all you need. `OrderStatus.serializer()` returns it if you want to pass it explicitly. Enums without a `@Fallback` entry are left alone.

### Behaviour

- **Formats:** tested with JSON, CBOR, ProtoBuf and [XML](https://github.com/pdvrieze/xmlutil). With ProtoBuf, which encodes enums as numbers, an unknown number decodes to the fallback.
- **Wrong types still fail:** only unknown strings decode to the fallback. A value of the wrong type, like `123` or `null`, still fails to decode.
- **Annotations:** `@JsonNames` and other `@SerialInfo` annotations on the enum and its entries still work.
- **Multiplatform:** with `expect`/`actual` enums, only the actual enum needs the `@Fallback` entry. Decoding from common code still uses the fallback.
- **Encoding is lossy:** encoding the fallback entry writes its own name, not the value that was decoded:

  ```kotlin
  Json.encodeToString(OrderStatus.Unknown) // -> "Unknown", not "Refunded"
  ```

  So don't send a decoded object back to a server that expects the original value. If you need to round-trip unknown values, model the field as a `String` instead.

### What gets generated

<details>
<summary>Roughly what the plugin adds to the enum above</summary>

```kotlin
@Serializable(with = OrderStatus.`$serializer`::class)
enum class OrderStatus {
  Pending,
  @SerialName("in_transit") Shipped,
  @Fallback Unknown;

  object `$serializer` : FallbackEnumSerializer<OrderStatus>(
    serialName = "com.example.OrderStatus",
    values = OrderStatus.values(),
    valueSerialNames = mapOf(Shipped to "in_transit"),
    fallbackValue = Unknown,
    valueAnnotations = emptyMap(), // @SerialInfo annotations on entries, e.g. @JsonNames
    annotations = emptyList(),     // @SerialInfo annotations on the enum
  )
}
```

`FallbackEnumSerializer` is [a small class in `runtime`](runtime/src/commonMain/kotlin/fallback/serializer/FallbackEnumSerializer.kt). It delegates to `Decoder.decodeEnum` and returns the fallback when the name isn't found.

</details>

## Guardrails

Misuse fails the build instead of silently ignoring the fallback:

- An enum has more than one `@Fallback` entry.
- An enum has a `@Fallback` entry but isn't annotated with `@Serializable` (or an annotation marked with `@MetaSerializable`).
- An enum with a `@Fallback` entry passes a `with` argument to `@Serializable`, since that serializer would be used instead of the generated one.
- An actual enum has no `@Fallback` entry, but its expect enum does.
- An expect enum and its actual enum mark different entries with `@Fallback`.
- `@Fallback` is used anywhere besides an enum entry.
- `@Fallback` is used without the Gradle plugin applied. The runtime marks `@Fallback` with `@FallbackPluginApplied`, an opt-in that the Gradle plugin enables. If you add the compiler plugin some other way, pass `-opt-in=fallback.serializer.FallbackPluginApplied` to the compiler too.

If you find any other cases that should be caught, please [open an issue](https://github.com/jonapoul/fallback-serializer/issues).

## Compatibility

The plugin needs the K2 compiler. Each release supports the Kotlin versions it's tested against:

| Fallback | Kotlin        |
|----------|---------------|
| 0.5.0    | 2.3.0 - 2.5.0 |

<details>
<summary>Older releases</summary>

| Fallback | Kotlin         |
|----------|----------------|
| 0.4.0    | 2.4.0 - 2.4.21 |
| 0.3.1    | 2.4.0 - 2.4.20 |
| 0.3.0    | 2.4.0 - 2.4.20 |
| 0.2.0    | 2.4.20         |
| 0.1.0    | 2.4.20         |

</details>

The Gradle plugin warns on any other Kotlin version, since the compiler plugin might not work with it. To hide the warning, set `fallback.skipKotlinVersionCheck=true` in `gradle.properties`.

With Kotlin 2.3 on JS, Wasm or Native, use kotlinx.serialization 1.11.0 or older. Later versions are built with Kotlin 2.4, which 2.3 can't read.

## Known limitations

- With `Json.decodeFromJsonElement`, values of the wrong type, like `123` or `null` in a non-nullable property, also decode to the fallback instead of failing. The JSON tree decoder reads any primitive as a string, so the serializer can't tell them apart from unknown names.

## Removing the plugin

If you need to drop the plugin, for example to upgrade Kotlin before a compatible release is out, `FallbackEnumSerializer` works without it. Remove the Gradle plugin and `@Fallback`, add the `runtime` dependency yourself, since the Gradle plugin was adding it, and write what the plugin would have generated:

```kotlin
dependencies {
  implementation("dev.jonpoulton.fallbackserializer:runtime:<version>")
}
```

```kotlin
@Serializable(with = OrderStatusSerializer::class)
enum class OrderStatus {
  Pending,
  @SerialName("in_transit") Shipped,
  Unknown,
}

object OrderStatusSerializer : KSerializer<OrderStatus> by FallbackEnumSerializer(
  serialName = "com.example.OrderStatus",
  fallbackValue = OrderStatus.Unknown,
  valueSerialNames = mapOf(OrderStatus.Shipped to "in_transit"),
)
```

Pass `valueAnnotations` and `annotations` too if the enum uses `@JsonNames` or other `@SerialInfo` annotations.

## License

```
Copyright 2026 Jon Poulton

Licensed under the Apache License, Version 2.0 (the "License");
you may not use this file except in compliance with the License.
You may obtain a copy of the License at

   https://www.apache.org/licenses/LICENSE-2.0

Unless required by applicable law or agreed to in writing, software
distributed under the License is distributed on an "AS IS" BASIS,
WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
See the License for the specific language governing permissions and
limitations under the License.
```
