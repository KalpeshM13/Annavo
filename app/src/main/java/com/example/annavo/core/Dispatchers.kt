package com.example.annavo.core

import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.test.StandardTestDispatcher
import javax.inject.Inject
import javax.inject.Singleton

val uiDispatcher: CoroutineDispatcher = Dispatchers.Main

@Singleton
class AppDispatchers @Inject constructor() {
    val io: CoroutineDispatcher = Dispatchers.IO
    val main: CoroutineDispatcher = Dispatchers.Main
    val default: CoroutineDispatcher = Dispatchers.Default
    val test: CoroutineDispatcher = StandardTestDispatcher()
}
