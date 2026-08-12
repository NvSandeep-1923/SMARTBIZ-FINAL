package com.smartbiz.app.util

import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.asSharedFlow

object DeepLinkBus {
    private val _deepLinkEvents = MutableSharedFlow<String>(extraBufferCapacity = 1)
    val deepLinkEvents = _deepLinkEvents.asSharedFlow()

    fun postDeepLink(route: String) {
        _deepLinkEvents.tryEmit(route)
    }
}
