plugins {
    id("goesplayer.android.impl")
}

android {
    namespace = "com.goesplayer.playlists.impl"
}

dependencies {
    api(project(":playlists:api"))
    implementation(project(":core:database"))
    implementation(project(":library:api"))
    implementation(project(":player:api"))

    testImplementation(testFixtures(project(":library:api")))
    testImplementation(testFixtures(project(":player:api")))
    testImplementation(testFixtures(project(":playlists:api")))
    testImplementation(libs.androidx.navigation.testing)
    kspTest(libs.androidx.room.compiler)
}
