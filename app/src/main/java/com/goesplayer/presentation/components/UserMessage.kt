package com.goesplayer.presentation.components

import java.io.Serializable
import kotlin.random.Random

data class UserMessage<T : Serializable>(
    val type: T,
    val id: Long = Random.nextLong(),
) : Serializable
