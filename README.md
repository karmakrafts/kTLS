# 📦 kTLS

[![](https://git.karmakrafts.dev/kk/ktls/badges/master/pipeline.svg)](https://git.karmakrafts.dev/kk/ktls/-/pipelines)
[![](https://img.shields.io/badge/documentation-black?logo=kotlin)](https://docs.karmakrafts.dev/ktls-core)

![](https://img.shields.io/badge/-JVM-blue?logo=kotlin&labelColor=black)
![](https://img.shields.io/badge/-Android-green?logo=kotlin&labelColor=black)
![](https://img.shields.io/badge/-Native-lightgray?logo=kotlin&labelColor=black)
![](https://img.shields.io/badge/-JS-gold?logo=kotlin&labelColor=black)
![](https://img.shields.io/badge/-WASM/JS-orange?logo=kotlin&labelColor=black)
![](https://img.shields.io/badge/-WASM/WASI-purple?logo=kotlin&labelColor=black)

| Release | Kotlin |
|---------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------|-------------------------------------------------------------------------------------------------------|
| [![](https://img.shields.io/maven-metadata/v?metadataUrl=https%3A%2F%2Frepo.maven.apache.org%2Fmaven2%2Fdev%2Fkarmakrafts%2Fktls%2Fktls-core%2Fmaven-metadata.xml)](https://git.karmakrafts.dev/kk/karbide/-/packages) | [![](https://img.shields.io/badge/2.5.0--RC2-blue?logo=kotlin&label=kotlin)](https://kotlinlang.org/) |
| [![](https://img.shields.io/maven-metadata/v?metadataUrl=https%3A%2F%2Fcentral.sonatype.com%2Frepository%2Fmaven-snapshots%2Fdev%2Fkarmakrafts%2Fktls%2Fktls-core%2Fmaven-metadata.xml)](https://git.karmakrafts.dev/kk/karbide/-/packages) | [![](https://img.shields.io/badge/2.5.0--RC2-blue?logo=kotlin&label=kotlin)](https://kotlinlang.org/) |

One `ThreadLocal` implementation for Kotlin Multiplatform to rule them all.  
For every platform.

### How to use it

First, add the official Maven Central repository to your settings.gradle.kts:

```kotlin
dependencyResolutionManagement {
    repositories {
        maven("https://central.sonatype.com/repository/maven-snapshots")
        mavenCentral()
    }
}
```

Then add a dependency on the library in your root buildscript:

```kotlin
kotlin {
    sourceSets {
        commonMain {
            dependencies {
                implementation("dev.karmakrafts.ktls:ktls-core:<version>")
            }
        }
    }
}
```

Or, if you are only using Kotlin/JVM, add it to your top-level dependencies block instead.