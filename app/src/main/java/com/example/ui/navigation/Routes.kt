package com.example.ui.navigation

object Routes {
    const val HOME = "home"
    const val IMAGES = "images"
    const val CONSOLE = "console"
    const val ARCH = "arch"
    const val WIZARD = "wizard"
    const val DETAIL = "detail/{envId}"

    fun detailRoute(envId: Long): String = "detail/$envId"
}
