import com.android.build.api.dsl.LibraryExtension

plugins {
    id("goesplayer.android.core")
    id("org.jetbrains.kotlin.plugin.compose")
    id("com.google.dagger.hilt.android")
    id("com.google.devtools.ksp")
}

val libs = extensions.getByType<VersionCatalogsExtension>().named("libs")

extensions.configure<LibraryExtension> {
    buildFeatures {
        compose = true
    }
}

dependencies {
    "implementation"(project(":core:common"))
    "implementation"(project(":core:designsystem"))
    "implementation"(platform(libs.findLibrary("androidx-compose-bom").get()))
    "implementation"(libs.findLibrary("androidx-hilt-lifecycle-viewmodel-compose").get())
    "implementation"(libs.findLibrary("androidx-lifecycle-runtime-compose").get())
    "implementation"(libs.findLibrary("androidx-navigation-compose").get())
    "implementation"(libs.findLibrary("hilt-android").get())
    "implementation"(libs.findLibrary("kotlinx-coroutines-core").get())
    "implementation"(libs.findLibrary("material3").get())
    "implementation"(libs.findLibrary("ui-tooling-preview").get())

    "ksp"(libs.findLibrary("hilt-android-compiler").get())

    "debugImplementation"(libs.findLibrary("ui-tooling").get())
    "debugImplementation"(libs.findLibrary("ui-test-manifest").get())

    "testImplementation"(project(":core:testing"))
    "testImplementation"(platform(libs.findLibrary("androidx-compose-bom").get()))
    "testImplementation"(libs.findLibrary("junit").get())
    "testImplementation"(libs.findLibrary("kotlinx-coroutines-test").get())
    "testImplementation"(libs.findLibrary("robolectric").get())
    "testImplementation"(libs.findLibrary("ui-test-junit4").get())
}
