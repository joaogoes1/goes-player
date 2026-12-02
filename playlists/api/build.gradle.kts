plugins {
    id("goesplayer.jvm.api")
}

dependencies {
    api(project(":library:api"))

    testFixturesImplementation(testFixtures(project(":library:api")))
}
