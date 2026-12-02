package com.goesplayer.core.common

import javax.inject.Qualifier

@Qualifier
@Retention(AnnotationRetention.RUNTIME)
annotation class Dispatcher(val dispatcher: GoesDispatchers)

enum class GoesDispatchers {
    Default,
    IO,
    Main,
}
