package com.example.ui

import com.example.data.WebsiteEntity

sealed interface Screen {
    data object Home : Screen
    data class WebsiteViewer(val website: WebsiteEntity) : Screen
    data object AdminPanel : Screen
}
