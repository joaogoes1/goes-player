plugins {
    id("goesplayer.android.impl")
}

android {
    namespace = "com.goesplayer.library.impl"
}

dependencies {
    api(project(":library:api"))
    implementation(project(":core:database"))
    implementation(project(":player:api"))

    testImplementation(testFixtures(project(":library:api")))
    testImplementation(testFixtures(project(":player:api")))
    testImplementation(libs.androidx.navigation.testing)
    kspTest(libs.androidx.room.compiler)
}
