package com.example.data

import android.content.Context
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

data class AppSettings(
    val defaultPaperSize: PaperSize = PaperSize.A4,
    val defaultDpi: Int = 300,
    val defaultExportQuality: Int = 92,
    val confirmBeforeShare: Boolean = true,
    val showCutMarksByDefault: Boolean = true,
    val darkMode: Boolean = false,
)

class ZakPreferences(context: Context) {
    private val prefs = context.getSharedPreferences("zak_doc_pro_prefs", Context.MODE_PRIVATE)

    private val _settings = MutableStateFlow(load())
    val settings: StateFlow<AppSettings> = _settings.asStateFlow()

    private fun load(): AppSettings = AppSettings(
        defaultPaperSize = runCatching {
            PaperSize.valueOf(prefs.getString("paper_size", PaperSize.A4.name) ?: PaperSize.A4.name)
        }.getOrDefault(PaperSize.A4),
        defaultDpi = prefs.getInt("dpi", 300).coerceIn(150, 600),
        defaultExportQuality = prefs.getInt("quality", 92).coerceIn(50, 100),
        confirmBeforeShare = prefs.getBoolean("confirm_share", true),
        showCutMarksByDefault = prefs.getBoolean("cut_marks", true),
        darkMode = prefs.getBoolean("dark_mode", false),
    )

    fun update(transform: (AppSettings) -> AppSettings) {
        val next = transform(_settings.value)
        _settings.value = next
        prefs.edit()
            .putString("paper_size", next.defaultPaperSize.name)
            .putInt("dpi", next.defaultDpi)
            .putInt("quality", next.defaultExportQuality)
            .putBoolean("confirm_share", next.confirmBeforeShare)
            .putBoolean("cut_marks", next.showCutMarksByDefault)
            .putBoolean("dark_mode", next.darkMode)
            .apply()
    }
}
