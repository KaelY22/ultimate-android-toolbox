package com.kaely22.toolbox.core

import android.content.pm.PackageManager
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import rikka.shizuku.Shizuku

object ShizukuState {
    private const val REQUEST_CODE = 1001

    private val _ready = MutableStateFlow(false)
    val ready: StateFlow<Boolean> = _ready

    private var initialized = false

    fun init() {
        if (initialized) return
        initialized = true
        try {
            Shizuku.addBinderReceivedListener { refresh() }
            Shizuku.addBinderDeadListener { _ready.value = false }
            Shizuku.addRequestPermissionResultListener { requestCode, grantResult ->
                if (requestCode == REQUEST_CODE) {
                    _ready.value = grantResult == PackageManager.PERMISSION_GRANTED
                }
            }
        } catch (e: Throwable) {
        }
        refresh()
    }

    fun refresh() {
        _ready.value = try {
            Shizuku.pingBinder() && Shizuku.checkSelfPermission() == PackageManager.PERMISSION_GRANTED
        } catch (e: Throwable) {
            false
        }
    }

    fun requestPermission() {
        try {
            if (Shizuku.pingBinder() && Shizuku.checkSelfPermission() != PackageManager.PERMISSION_GRANTED) {
                Shizuku.requestPermission(REQUEST_CODE)
            }
        } catch (e: Throwable) {
        }
    }
}
