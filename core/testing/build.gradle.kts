plugins {
    id("goesplayer.android.core")
}

android {
    namespace = "com.goesplayer.core.testing"
}

dependencies {
    api(platform(libs.androidx.compose.bom))
    api(libs.junit)
    api(libs.kotlinx.coroutines.test)
    api(libs.ui.test.junit4)
}
