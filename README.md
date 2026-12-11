# madhu-contract

Pure IPC contract (`v0.1.0-dev.1`) and zero-dependency Kotlin/AIDL integration SDK for Madhu.
Licensed under **Apache-2.0**.

## Gradle Submodule Integration (`includeBuild`)

Add `madhu-contract` as a Git submodule and include it in your root `settings.gradle.kts`:

```kotlin
includeBuild("madhu-contract")
```

Then depend on the pure-JVM contract module in your app or plugin `build.gradle.kts`:

```kotlin
dependencies {
    implementation("dev.madhu.contract:contract-api")
}
```

## Documentation & Examples

- Full IPC protocol specification & 10-line QR integration guide: [PROTOCOL.md](PROTOCOL.md)
- Ready-to-copy 3rd-party plugin template: [examples/third-party-plugin-template/](examples/third-party-plugin-template/)
