plugins {
    id("goesplayer.android.core")
}

android {
    namespace = "com.goesplayer.core.database"
}

dependencies {
    api(libs.androidx.room.runtime)
    api(libs.androidx.room.ktx)
}
