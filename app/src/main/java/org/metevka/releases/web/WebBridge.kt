package org.metevka.releases.web

import android.webkit.JavascriptInterface

/** Мост локальной страницы с Android: обновление, скачивание и открытие файлов. */
class WebBridge(
    private val onRefresh: () -> Unit,
    private val onDownload: (url: String, fileName: String, folder: String?) -> String,
    private val onOpen: (url: String) -> Unit,
) {
    @JavascriptInterface
    fun requestRefresh() {
        onRefresh()
    }
    /** Возвращает JSON: {"ok":true,"id":123,"pending":false} или {"ok":false,"error":"…"}. */
    @JavascriptInterface
    fun download(url: String, fileName: String, folder: String?): String =
        onDownload(url, fileName, folder)

    /** Открыть уже скачанный файл в установщике пакетов или приложении по умолчанию. */
    @JavascriptInterface
    fun open(url: String) {
        onOpen(url)
    }
}
