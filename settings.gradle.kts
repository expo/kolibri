pluginManagement {
  repositories {
    google()
    mavenCentral()
    gradlePluginPortal()
  }
}

dependencyResolutionManagement {
  repositories {
    google()
    mavenCentral()
  }
  // `libs` comes from gradle/libs.versions.toml by convention. Kolibri owns that catalog so it
  // builds standalone; consumers that include this build (e.g. expo-modules-android-v2) keep their
  // own catalog, so the shared versions — kotlin, agp — must be bumped on both sides together.
  versionCatalogs {
    create("libs") {
      // The compiler plugin is compiled once per supported Kotlin release (see
      // gradle/kotlin-versions.txt): `-PkotlinVersion=<version>` swaps the Kotlin the whole build
      // uses. Without it the catalog's own `kotlin` — the oldest supported release — applies.
      providers.gradleProperty("kotlinVersion").orNull?.let { version("kotlin", it) }
    }
  }
}

rootProject.name = "kolibri"

// The compiler plugin is written with beverc (https://github.com/lukmccall/beverc), which is not
// published, so it is a git submodule built from source (`git submodule update --init`). It is
// compiled against the same Kotlin as this build: `-PkotlinVersion` reaches included builds too,
// and both builds support the same releases (gradle/kotlin-versions.txt).
includeBuild("third-party/beverc") {
  dependencySubstitution {
    substitute(module("beverc:beverc-runtime")).using(project(":beverc-runtime"))
    substitute(module("beverc:compiler-plugin")).using(project(":compiler-plugin"))
  }
}

include("runtime")
include("kolibri-android")
include("compiler-plugin")
include("gradle-plugin")
include("tests")
include("benchmarks")
