plugins {
    id("goesplayer.android.impl")
}

android {
    namespace = "com.goesplayer.playback.impl"
}

dependencies {
    api(project(":player:api"))
    implementation(project(":core:database"))
    implementation(project(":library:api"))
    implementation(libs.androidx.media3.common)
    implementation(libs.androidx.media3.exoplayer)
    implementation(libs.androidx.media3.session)
    implementation(libs.kotlinx.coroutines.guava)

    testImplementation(testFixtures(project(":library:api")))
    testImplementation(testFixtures(project(":player:api")))
    testImplementation(project(":home:api"))
    testImplementation(project(":playlists:api"))
    testImplementation(libs.androidx.media3.test.utils)
    testImplementation(libs.androidx.media3.test.utils.robolectric)
    kspTest(libs.androidx.room.compiler)
}
