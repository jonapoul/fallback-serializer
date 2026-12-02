# compiler

## Generating tests

Add or remove a file under `src/commonTest/data/{box,diagnostic,withoutPlugin}`, then run the tests. The suites are
regenerated first, into `build/test-gen/<target>`, which isn't checked in.

```bash
./gradlew :compiler:k250Test                       # on one version
./gradlew :compiler:allTests                       # on every version
./gradlew :compiler:generateTests                  # only generate
./gradlew :compiler:k250Test -PupdateTestData      # write expected diagnostics
```

- Only use `-PupdateTestData` with the pinned Kotlin version. The others run on a copy of the test data in `build`, so
  their updates are lost.
- `GenerateTests.kt` only needs editing to add a test class or data folder. Don't run its `main()` directly, since the
  Gradle task passes it the paths it needs.
