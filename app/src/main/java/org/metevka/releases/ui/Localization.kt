package org.metevka.releases.ui

/** Строки нативной оболочки. По умолчанию английский, русский включается в настройках. */
data class AppStrings(
    val code: String,
    val betaBadge: String,
    val settingsTitle: String,
    val back: String,
    val languageTitle: String,
    val appSectionTitle: String,
    val installedVersion: String,
    val latestVersion: String,
    val updateChecking: String,
    val updateCheckFailed: String,
    val updateAvailable: String,
    val upToDate: String,
    val updateAction: String,
    val updateDownloading: String,
    val updateDownloadStarted: String,
    val openAction: String,
    val installedAction: String,
    val downloadPermissionDenied: String,
    val downloadPermissionGranted: String,
    val downloadFailed: String,
    val downloadFailedRetry: String,
    val downloadUnsupported: String,
    val fileNotFound: String,
    val openFailed: String,
)

val EnglishStrings = AppStrings(
    code = "en",
    betaBadge = "beta",
    settingsTitle = "Settings",
    back = "Back",
    languageTitle = "Language",
    appSectionTitle = "App",
    installedVersion = "Installed version",
    latestVersion = "Latest version",
    updateChecking = "Checking for updates…",
    updateCheckFailed = "Couldn't check for updates",
    updateAvailable = "Version %s is available",
    upToDate = "You're on the latest version",
    updateAction = "Update",
    updateDownloading = "Downloading…",
    updateDownloadStarted = "Download started",
    openAction = "Open",
    installedAction = "Installed",
    downloadPermissionDenied = "File access is required to download",
    downloadPermissionGranted = "Download started",
    downloadFailed = "Couldn't start the download",
    downloadFailedRetry = "Download failed - tap the file to try again",
    downloadUnsupported = "This download link isn't supported",
    fileNotFound = "File not found - downloading again",
    openFailed = "Couldn't open the file - downloading again",
)

val RussianStrings = AppStrings(
    code = "ru",
    betaBadge = "бета",
    settingsTitle = "Настройки",
    back = "Назад",
    languageTitle = "Язык",
    appSectionTitle = "Приложение",
    installedVersion = "Установленная версия",
    latestVersion = "Последняя версия",
    updateChecking = "Проверяем обновления…",
    updateCheckFailed = "Не удалось проверить обновления",
    updateAvailable = "Доступна версия %s",
    upToDate = "Установлена последняя версия",
    updateAction = "Обновиться",
    updateDownloading = "Загрузка…",
    updateDownloadStarted = "Скачивание началось",
    openAction = "Открыть",
    installedAction = "Установлено",
    downloadPermissionDenied = "Без доступа к файлам скачивание невозможно",
    downloadPermissionGranted = "Скачивание началось",
    downloadFailed = "Не удалось начать скачивание",
    downloadFailedRetry = "Не удалось скачать файл - нажмите на файл, чтобы попробовать снова",
    downloadUnsupported = "Ссылка для скачивания не поддерживается",
    fileNotFound = "Файл не найден - скачиваем заново",
    openFailed = "Не удалось открыть файл - скачиваем заново",
)

fun stringsFor(languageCode: String): AppStrings =
    if (languageCode == "ru") RussianStrings else EnglishStrings

// Меню первого запуска показывает оба языка сразу.
const val LANGUAGE_PICKER_TITLE = "Choose language / Выберите язык"
const val LANGUAGE_PICKER_HINT = "You can change it later in Settings · Язык можно поменять позже в настройках"
