@file:OptIn(ExperimentalAbiValidation::class, ExperimentalWasmDsl::class)

import org.jetbrains.kotlin.gradle.ExperimentalWasmDsl
import org.jetbrains.kotlin.gradle.dsl.abi.ExperimentalAbiValidation

plugins {
  alias(libs.plugins.detekt) apply false
  alias(libs.plugins.kotlin.multiplatform)
  alias(libs.plugins.licensee) apply false
  alias(libs.plugins.publish)
  alias(libs.plugins.straitjacket) apply false
  id("fallback.convention")
}

// detekt brings its own newer kotlinx.serialization
straitjacket { ignoredConfigurations.add("detekt") }

mavenPublishing { pom { name = "Fallback Serializer Runtime" } }

kotlin {
  abiValidation { enabled = true }

  // Every target kotlinx.serialization supports, apart from ones deprecated in Kotlin
  androidNativeArm32()
  androidNativeArm64()
  androidNativeX64()
  androidNativeX86()
  iosArm64()
  iosSimulatorArm64()
  iosX64()
  js { nodejs() }
  jvm()
  linuxArm64()
  linuxX64()
  macosArm64()
  mingwX64()
  tvosArm64()
  tvosSimulatorArm64()
  wasmJs { nodejs() }
  wasmWasi { nodejs() }
  watchosArm32()
  watchosArm64()
  watchosDeviceArm64()
  watchosSimulatorArm64()

  sourceSets {
    commonMain.dependencies {
      implementation(kotlin("stdlib"))
      api(libs.kotlinx.serialization.core)
    }

    commonTest.dependencies {
      implementation(kotlin("test"))
      implementation(libs.kotlinx.serialization.cbor)
      implementation(libs.kotlinx.serialization.json)
      implementation(libs.kotlinx.serialization.protobuf)
      implementation(libs.xmlutil)
    }
  }
}

tasks.check { dependsOn("checkLegacyAbi") }

// Same name as in newer Kotlin Gradle plugins
tasks.register("updateKotlinAbi") { dependsOn("updateLegacyAbi") }
