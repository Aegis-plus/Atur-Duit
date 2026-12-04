package com.aegisplus.aturduit.ui

import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.viewmodel.CreationExtras
import com.aegisplus.aturduit.AppContainer
import com.aegisplus.aturduit.AturDuitApp

val CreationExtras.appContainer: AppContainer
    get() = (checkNotNull(this[APPLICATION_KEY]) as AturDuitApp).container

/** Berapa lama aliran data tetap hidup setelah layar tidak lagi mengamatinya. */
const val STOP_TIMEOUT_MILLIS = 5_000L
