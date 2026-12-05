# CLAUDE.md

Kotlin compiler plugin that generates kotlinx.serialization serializers for enums with a `@Fallback` entry. README.md
has the user-facing behaviour.

## Modules

- `runtime` - KMP. `@Fallback` and `FallbackEnumSerializer`, the base class of the generated serializers. A separate
  build on the oldest supported Kotlin version, since older compilers can't read klibs from newer ones. The root build
  includes it, and `runtime/settings.gradle.kts` sets its versions. `runtime/gradle.properties` is a symlink to the
  root one.
- `compiler` - K2 plugin. FIR generates the nested `$serializer` object and reports misuse, IR fills in its
  constructor. Built with the Kotlin Compiler Plugin DevKit, which compiles it for every version in
  `kotlin-versions.txt` and puts them all in one jar. For compiler APIs that differ between versions, use the DevKit's
  backports. If there isn't one, split the versions with `versionHierarchy` and use `expect`/`actual` in `pre*Main`
  and `post*Main`. Also has the tests, on JetBrains' compiler test framework.
- `gradle-plugin` - applies the compiler plugin and adds the `runtime` dependency.
- `build-logic` - `fallback.convention`: JDK toolchain from `.java-version`, Java 8 bytecode, warnings as errors, and
  detekt with `config/detekt.yml` (adds `detektCheck`).
- `sample` - separate build that applies the Gradle plugin from this build via `includeBuild("..")`, then runs tests on
  jvm, js, wasmJs and linuxX64. Checks the generated code on every backend.

`PLUGIN_ID`, `GROUP` and `VERSION_NAME` live in the root `gradle.properties` and reach the code through buildconfig.

## Commands

```bash
./gradlew :compiler:allTests                       # on every version
./gradlew :compiler:k250Test                       # on one version
./gradlew :compiler:k250Test -PupdateTestData      # rewrite expected diagnostics
./gradlew :runtime:jvmTest
./gradlew :gradle-plugin:test                      # TestKit scenarios, using blueprint's test framework
./gradlew -p build-logic check
./gradlew -p sample check                          # end-to-end tests on every backend
./gradlew :compiler:defaultTest -Pfallback.testKotlinVersion=2.4.0   # also works with -p sample check
./gradlew detektCheck
scripts/ktfmt.sh                                   # format files changed since main
```

## Tests

- Test function names use backticks with spaced words, e.g. `` fun `decodes by name`() ``.

## Compiler tests

- `compiler/src/commonTest/data/box` - each file is compiled with our plugin and kotlinx.serialization's, then its
  `box()` runs and must return `"OK"`. `kotlin.test` assertions are available.
- `compiler/src/commonTest/data/diagnostic` - frontend only. Diagnostics are checked against the inline
  `<!NAME!>...<!>` markup and the neighbouring `.diag.txt`. The `.diag.txt` is only checked on the pinned Kotlin
  version.
- The suites are generated into `compiler/build/test-gen`.
- The build uses `kotlin` in `gradle/libs.versions.toml`. `kotlin-versions.txt` lists the versions
  that CI tests and the Gradle plugin accepts. Stick to compiler APIs that exist in all of them, and avoid inline
  compiler helpers, since their bodies get copied into the plugin.
- Root tasks like `check` only reach `runtime` through the list in the root `build.gradle.kts`.
- Renovate bumps the Beta or RC line in `kotlin-versions.txt`.
- `.github/workflows/kotlin-dev.yml` tests the latest Kotlin dev build daily and opens an issue when it fails. Dev
  versions resolve from JetBrains' bootstrap repo, e.g. `-Pfallback.testKotlinVersion=2.5.0-dev-7359`.
