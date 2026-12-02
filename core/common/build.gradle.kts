plugins {
    id("goesplayer.android.core")
    id("com.google.dagger.hilt.android")
    id("com.google.devtools.ksp")
}

android {
    namespace = "com.goesplayer.core.common"
}

dependencies {
    implementation(libs.hilt.android)
    implementation(libs.kotlinx.coroutines.core)

    ksp(libs.hilt.android.compiler)
}

tasks.withType<Test>().configureEach {
    failOnNoDiscoveredTests = false
}
