plugins {
    id("goesplayer.android.impl")
}

android {
    namespace = "com.goesplayer.home.impl"
}

dependencies {
    api(project(":home:api"))
    implementation(project(":library:api"))
    implementation(project(":player:api"))
    implementation(project(":playlists:api"))

    testImplementation(testFixtures(project(":library:api")))
    testImplementation(testFixtures(project(":player:api")))
    testImplementation(testFixtures(project(":playlists:api")))
}
