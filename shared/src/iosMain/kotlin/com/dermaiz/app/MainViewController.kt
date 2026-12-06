package com.dermaiz.app

import androidx.compose.ui.window.ComposeUIViewController
import com.dermaiz.app.network.Supabase
import io.github.jan.supabase.auth.handleDeeplinks
import platform.Foundation.NSURL

fun MainViewController() = ComposeUIViewController { App() }

fun handleSupabaseDeepLink(url: NSURL) {
    Supabase.client.handleDeeplinks(url)
}
