/*
 * pebblehub — локальная страница внутри WebView.
 * Данные приходят из Android через ReleasesUI.applyState(json);
 * обратно уходят AndroidReleases.requestRefresh(), .download(url, name, folder) и .open(url).
 */
(function () {
    'use strict';

    /* ---------- Иконки (24×24, обводка currentColor) ---------- */

    const ICON_PATHS = {
        download: '<path d="M12 3v12"/><path d="m7 10 5 5 5-5"/><path d="M5 20h14"/>',
        open: '<path d="M14 4h6v6"/><path d="M20 4 11 13"/><path d="M19 14v5a1 1 0 0 1-1 1H5a1 1 0 0 1-1-1V6a1 1 0 0 1 1-1h5"/>',
        check: '<path d="m5 12.5 4.5 4.5L19 7.5"/>',
        refresh: '<path d="M20 12a8 8 0 0 1-13.7 5.6L4 15.5"/><path d="M4 20v-4.5h4.5"/><path d="M4 12a8 8 0 0 1 13.7-5.6L20 8.5"/><path d="M20 4v4.5h-4.5"/>',
        warning: '<path d="M12 3 2.5 20h19L12 3Z"/><path d="M12 9v5"/><path d="M12 17.5v.01"/>',
        chevron: '<path d="m6 9 6 6 6-6"/>',
        history: '<path d="M3 12a9 9 0 1 0 3-6.7L3 8"/><path d="M3 3v5h5"/><path d="M12 7v5l3 2"/>',
        android: '<path d="M6 10h12v7a2 2 0 0 1-2 2H8a2 2 0 0 1-2-2v-7Z"/><path d="M8 10a4 4 0 0 1 8 0"/><path d="m7 5-1.3-1.6"/><path d="m17 5 1.3-1.6"/><path d="M10 14v1"/><path d="M14 14v1"/><path d="M3.5 12v3"/><path d="M20.5 12v3"/>',
        archive: '<rect x="3" y="4" width="18" height="5" rx="1"/><path d="M5 9v9a2 2 0 0 0 2 2h10a2 2 0 0 0 2-2V9"/><path d="M10 13h4"/>',
        desktop: '<rect x="3" y="4" width="18" height="12" rx="2"/><path d="M8 20h8"/><path d="M12 16v4"/>',
        terminal: '<rect x="3" y="4" width="18" height="16" rx="2"/><path d="m7 9 3 3-3 3"/><path d="M13 15h4"/>',
        file: '<path d="M14 3H7a2 2 0 0 0-2 2v14a2 2 0 0 0 2 2h10a2 2 0 0 0 2-2V8l-5-5Z"/><path d="M14 3v5h5"/>'
    };

    function icon(name) {
        const body = ICON_PATHS[name] || ICON_PATHS.file;
        return '<svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" ' +
            'stroke-linecap="round" stroke-linejoin="round" aria-hidden="true">' + body + '</svg>';
    }

    /* ---------- Язык страницы: английский по умолчанию, русский по выбору ---------- */

    let lang = 'en';

    const I18N = {
        en: {
            pageTitle: 'Repositories',
            summaryLoading: 'Loading releases…',
            summaryError: 'GitHub data is unavailable right now',
            summaryEmpty: 'No published releases yet',
            errorTitle: "Couldn't load releases",
            errorDefault: 'Check your internet connection and try again.',
            retry: 'Retry',
            emptyTitle: 'No releases yet',
            emptyText: 'As soon as a release with files is published, it will show up here.',
            refreshErrorTitle: "Couldn't refresh",
            savedData: 'Showing saved data.',
            pullToRefresh: 'Pull down to refresh',
            previousReleases: 'Previous releases',
            otherFiles: 'Other files',
            showMore: 'Show more',
            showLess: 'Show less',
            download: 'Download ',
            open: 'Open ',
            installed: 'Installed ',
            errorNetwork: 'No connection to GitHub. Check your internet and try again.',
            errorRateLimited: 'GitHub limited the number of requests. Try again later.',
            errorNotFound: 'The repository or release is no longer available.',
            errorServer: 'GitHub is temporarily unavailable. Try again later.',
            errorOther: 'GitHub responded with error {status}. Try again later.',
            errorGeneric: "Couldn't load releases. Try again.",
            snackNoBridge: 'Downloading works in the Android app',
            snackPending: 'Allow file access - the download will start right after you confirm',
            snackStarted: 'Download started: ',
            snackFailed: "Couldn't start the download",
            snackOpenFailed: "Couldn't open the file",
            refreshFailed: "Couldn't refresh",
            kindDebugApk: 'Debug APK',
            kindApk: 'APK',
            kindSources: 'Sources',
            kindZip: 'ZIP archive',
            kindArchive: 'Archive',
            kindFile: 'File',
            kindLinux: 'Linux',
            kindWindows: 'Windows',
            kindMacos: 'macOS',
            kindLinuxAppimage: 'Linux · AppImage',
            kindLinuxDeb: 'Linux · DEB',
            kindLinuxRpm: 'Linux · RPM',
            releaseFallback: 'Release'
        },
        ru: {
            pageTitle: 'Репозитории',
            summaryLoading: 'Загружаем релизы…',
            summaryError: 'Данные с GitHub сейчас недоступны',
            summaryEmpty: 'Пока нет опубликованных релизов',
            errorTitle: 'Не удалось загрузить релизы',
            errorDefault: 'Проверьте подключение к интернету и попробуйте ещё раз.',
            retry: 'Повторить',
            emptyTitle: 'Релизов пока нет',
            emptyText: 'Как только появится опубликованный релиз с файлами, он сразу покажется здесь.',
            refreshErrorTitle: 'Не удалось обновить',
            savedData: 'Показаны сохранённые данные.',
            pullToRefresh: 'Потяните вниз, чтобы обновить',
            previousReleases: 'Прошлые релизы',
            otherFiles: 'Другие файлы',
            showMore: 'Показать полностью',
            showLess: 'Свернуть',
            download: 'Скачать ',
            open: 'Открыть ',
            installed: 'Установлено ',
            errorNetwork: 'Нет соединения с GitHub. Проверьте интернет и попробуйте ещё раз.',
            errorRateLimited: 'GitHub ограничил число запросов. Попробуйте позже.',
            errorNotFound: 'Репозиторий или релиз больше не доступен.',
            errorServer: 'GitHub временно недоступен. Попробуйте позже.',
            errorOther: 'GitHub ответил ошибкой {status}. Попробуйте позже.',
            errorGeneric: 'Не удалось загрузить релизы. Попробуйте ещё раз.',
            snackNoBridge: 'Скачивание работает в Android-приложении',
            snackPending: 'Подтвердите доступ к файлам - скачивание начнётся сразу после разрешения',
            snackStarted: 'Скачивание началось: ',
            snackFailed: 'Не удалось начать скачивание',
            snackOpenFailed: 'Не удалось открыть файл',
            refreshFailed: 'Не удалось обновить',
            kindDebugApk: 'Debug APK',
            kindApk: 'APK',
            kindSources: 'Исходники',
            kindZip: 'ZIP-архив',
            kindArchive: 'Архив',
            kindFile: 'Файл',
            kindLinux: 'Linux',
            kindWindows: 'Windows',
            kindMacos: 'macOS',
            kindLinuxAppimage: 'Linux · AppImage',
            kindLinuxDeb: 'Linux · DEB',
            kindLinuxRpm: 'Linux · RPM',
            releaseFallback: 'Релиз'
        }
    };

    function t(key) {
        const table = I18N[lang] || I18N.en;
        return table[key] != null ? table[key] : (I18N.en[key] != null ? I18N.en[key] : key);
    }

    /* ---------- Безопасность и форматирование ---------- */

    const HTML_ESCAPES = { '&': '&amp;', '<': '&lt;', '>': '&gt;', '"': '&quot;', "'": '&#39;' };

    function escapeHtml(value) {
        return String(value == null ? '' : value).replace(/[&<>"']/g, function (ch) {
            return HTML_ESCAPES[ch];
        });
    }

    // Русские склонения: 1 релиз, 2 релиза, 5 релизов.
    function plural(count, one, few, many) {
        const n = Math.abs(Number(count) || 0);
        const mod10 = n % 10;
        const mod100 = n % 100;
        if (mod10 === 1 && mod100 !== 11) return one;
        if (mod10 >= 2 && mod10 <= 4 && (mod100 < 12 || mod100 > 14)) return few;
        return many;
    }

    function reposCountLabel(count) {
        return lang === 'ru'
            ? plural(count, 'репозиторий', 'репозитория', 'репозиториев')
            : (Number(count) === 1 ? 'repository' : 'repositories');
    }

    function releasesCountLabel(count) {
        return lang === 'ru'
            ? plural(count, 'релиз', 'релиза', 'релизов')
            : (Number(count) === 1 ? 'release' : 'releases');
    }

    function formatSize(bytes) {
        const n = Math.max(0, Number(bytes) || 0);
        if (n < 1024) return n + (lang === 'ru' ? ' Б' : ' B');
        const units = lang === 'ru' ? ['КБ', 'МБ', 'ГБ', 'ТБ'] : ['KB', 'MB', 'GB', 'TB'];
        let value = n / 1024;
        let index = 0;
        while (value >= 1024 && index < units.length - 1) {
            value /= 1024;
            index++;
        }
        const separator = lang === 'ru' ? ',' : '.';
        return value.toFixed(1).replace('.', separator).replace(separator + '0', '') + ' ' + units[index];
    }

    /* ---------- Безопасный Markdown для описаний релизов ---------- */

    // Входные данные сначала экранируются, затем преобразуются в небольшой набор
    // разрешённых тегов. Сырой HTML из GitHub никогда не попадает в DOM.
    function renderInline(raw) {
        const codeSpans = [];
        let text = escapeHtml(String(raw == null ? '' : raw));

        text = text.replace(/`([^`\n]+)`/g, function (match, value) {
            codeSpans.push('<code>' + value + '</code>');
            return '\u0000' + (codeSpans.length - 1) + '\u0000';
        });

        // Картинки из release notes не загружаем (страница работает без сети), оставляем alt-текст.
        text = text.replace(/!\[([^\]]*)\]\((https?:\/\/[^\s)]+)\)/g, '$1');

        // Ссылки: только http(s), без target=_blank — WebView откроет их во внешнем браузере.
        text = text.replace(/\[([^\]]+)\]\((https?:\/\/[^\s)]+)\)/g, function (match, label, url) {
            return '<a href="' + url + '" rel="noopener noreferrer">' + label + '</a>';
        });

        text = text.replace(/\*\*\*([^*\n]+)\*\*\*/g, '<strong><em>$1</em></strong>');
        text = text.replace(/\*\*([^*\n]+)\*\*/g, '<strong>$1</strong>');
        text = text.replace(/__([^_\n]+)__/g, '<strong>$1</strong>');
        text = text.replace(/~~([^~\n]+)~~/g, '<del>$1</del>');
        text = text.replace(/(^|[^*])\*([^*\n]+)\*(?!\*)/g, '$1<em>$2</em>');

        return text.replace(/\u0000(\d+)\u0000/g, function (match, index) {
            return codeSpans[Number(index)] || '';
        });
    }

    function renderMarkdown(markdown) {
        const source = String(markdown == null ? '' : markdown).replace(/\r\n?/g, '\n');
        if (!source.trim()) return '';

        const lines = source.split('\n');
        const out = [];
        let paragraph = [];
        let listType = null;
        let i = 0;

        function flushParagraph() {
            if (paragraph.length) {
                out.push('<p>' + paragraph.map(renderInline).join('<br>') + '</p>');
                paragraph = [];
            }
        }

        function closeList() {
            if (listType) {
                out.push('</' + listType + '>');
                listType = null;
            }
        }

        while (i < lines.length) {
            const line = lines[i];

            // Блок кода в тройных обратных кавычках.
            if (/^\s*```/.test(line)) {
                flushParagraph();
                closeList();
                const code = [];
                i++;
                while (i < lines.length && !/^\s*```/.test(lines[i])) {
                    code.push(lines[i]);
                    i++;
                }
                if (i < lines.length) i++;
                out.push('<pre><code>' + escapeHtml(code.join('\n')) + '</code></pre>');
                continue;
            }

            if (/^\s*$/.test(line)) {
                flushParagraph();
                closeList();
                i++;
                continue;
            }

            // Горизонтальная линия.
            if (/^\s{0,3}([-*_])(\s*\1){2,}\s*$/.test(line)) {
                flushParagraph();
                closeList();
                out.push('<hr>');
                i++;
                continue;
            }

            // Строка-разделитель Markdown-таблицы — пропускаем.
            if (/^\s*\|?\s*:?-{3,}:?\s*(\|\s*:?-{3,}:?\s*)+\|?\s*$/.test(line)) {
                i++;
                continue;
            }

            // Заголовок.
            const heading = /^\s{0,3}(#{1,6})\s+(.*?)\s*#*\s*$/.exec(line);
            if (heading) {
                flushParagraph();
                closeList();
                const level = Math.min(heading[1].length, 4);
                out.push('<h' + level + '>' + renderInline(heading[2]) + '</h' + level + '>');
                i++;
                continue;
            }

            // Цитата (по строке).
            const quote = /^\s*>\s?(.*)$/.exec(line);
            if (quote) {
                flushParagraph();
                closeList();
                out.push('<blockquote>' + renderInline(quote[1]) + '</blockquote>');
                i++;
                continue;
            }

            // Строка таблицы: ячейки через « · », без сложной вёрстки таблиц.
            if (/^\s*\|.*\|\s*$/.test(line)) {
                flushParagraph();
                closeList();
                const cells = line.trim().replace(/^\|/, '').replace(/\|$/, '').split('|').map(function (cell) {
                    return cell.trim();
                }).filter(Boolean);
                if (cells.length) paragraph.push(cells.join(' · '));
                i++;
                continue;
            }

            const unordered = /^\s*[-*+]\s+(.*)$/.exec(line);
            if (unordered) {
                flushParagraph();
                if (listType !== 'ul') {
                    closeList();
                    out.push('<ul>');
                    listType = 'ul';
                }
                out.push('<li>' + renderInline(unordered[1]) + '</li>');
                i++;
                continue;
            }

            const ordered = /^\s*\d+[.)]\s+(.*)$/.exec(line);
            if (ordered) {
                flushParagraph();
                if (listType !== 'ol') {
                    closeList();
                    out.push('<ol>');
                    listType = 'ol';
                }
                out.push('<li>' + renderInline(ordered[1]) + '</li>');
                i++;
                continue;
            }

            // Продолжение пункта списка с отступом.
            if (listType && /^\s{2,}\S/.test(line) && out.length && out[out.length - 1].slice(-5) === '</li>') {
                out[out.length - 1] = out[out.length - 1].slice(0, -5) + '<br>' + renderInline(line.trim()) + '</li>';
                i++;
                continue;
            }

            closeList();
            paragraph.push(line.trim());
            i++;
        }

        flushParagraph();
        closeList();
        return out.join('');
    }

    /* ---------- Файлы релиза ---------- */

    function isSourceName(lowerName) {
        return /(^|[-_.])(sources?|src)([-_.]|$)/.test(lowerName);
    }

    function classifyAsset(asset) {
        const n = String((asset && asset.name) || '').toLowerCase();

        if (n.slice(-4) === '.apk') {
            return { icon: 'android', label: /debug/.test(n) ? t('kindDebugApk') : t('kindApk'), cls: 'kind-apk' };
        }
        if (n.slice(-4) === '.aab') {
            return { icon: 'android', label: 'AAB', cls: 'kind-apk' };
        }
        if (n.slice(-4) === '.zip') {
            return isSourceName(n)
                ? { icon: 'archive', label: t('kindSources'), cls: 'kind-source' }
                : { icon: 'archive', label: t('kindZip'), cls: 'kind-other' };
        }
        if (/\.(tar\.gz|tgz|tar\.xz|txz|tar\.bz2|tbz2|tar)$/.test(n)) {
            if (isSourceName(n)) return { icon: 'archive', label: t('kindSources'), cls: 'kind-source' };
            if (/linux/.test(n)) return { icon: 'terminal', label: t('kindLinux'), cls: 'kind-other' };
            if (/win/.test(n)) return { icon: 'desktop', label: t('kindWindows'), cls: 'kind-other' };
            if (/mac|osx|darwin/.test(n)) return { icon: 'desktop', label: t('kindMacos'), cls: 'kind-other' };
            return { icon: 'archive', label: t('kindArchive'), cls: 'kind-other' };
        }
        if (/\.appimage$/.test(n)) return { icon: 'terminal', label: t('kindLinuxAppimage'), cls: 'kind-other' };
        if (/\.deb$/.test(n)) return { icon: 'terminal', label: t('kindLinuxDeb'), cls: 'kind-other' };
        if (/\.rpm$/.test(n)) return { icon: 'terminal', label: t('kindLinuxRpm'), cls: 'kind-other' };
        if (/\.dmg$/.test(n)) return { icon: 'desktop', label: t('kindMacos'), cls: 'kind-other' };
        if (/\.(exe|msi)$/.test(n)) return { icon: 'desktop', label: t('kindWindows'), cls: 'kind-other' };
        return { icon: 'file', label: t('kindFile'), cls: 'kind-other' };
    }

    // Первым идёт главный файл релиза: обычный APK, затем debug APK, остальные сборки,
    // исходники — в конце. Именно первый файл показывается крупно, остальные — за кнопкой.
    function assetScore(asset) {
        const n = String((asset && asset.name) || '').toLowerCase();
        if (/\.apk$/.test(n)) return /debug/.test(n) ? 1 : 0;
        if (/\.aab$/.test(n)) return 2;
        if (isSourceName(n)) return 8;
        if (/\.(tar\.gz|tgz|tar\.xz|txz|tar\.bz2|tbz2|zip|appimage|deb|rpm|dmg|exe|msi)$/.test(n)) return 4;
        return 6;
    }

    function sortedAssets(assets) {
        return (Array.isArray(assets) ? assets.slice() : [])
            .map(function (asset, index) { return { asset: asset, index: index }; })
            .sort(function (a, b) {
                const diff = assetScore(a.asset) - assetScore(b.asset);
                return diff !== 0 ? diff : a.index - b.index;
            })
            .map(function (entry) { return entry.asset; });
    }

    function logoMarkup() {
        const logo = window.METEVKA_LOGO || { badge: '', tag: '' };
        return '<svg viewBox="173 173 438 438" aria-hidden="true">' +
            '<path d="' + logo.badge + '" fill="currentColor"/>' +
            '<path d="' + logo.tag + '" fill="var(--primary-container)" fill-rule="evenodd"/>' +
            '</svg>';
    }

    /* ---------- Состояние и элементы ---------- */

    const els = {
        app: document.getElementById('app'),
        pageTitle: document.getElementById('page-title'),
        summary: document.getElementById('summary'),
        banner: document.getElementById('banner'),
        content: document.getElementById('content'),
        footer: document.getElementById('footer'),
        snackbar: document.getElementById('snackbar'),
        refreshBar: document.getElementById('refresh-bar'),
        pull: document.getElementById('pull-indicator'),
        pullIcon: document.querySelector('#pull-indicator .pull-icon')
    };

    const PULL_THRESHOLD = 64;
    const PULL_MAX = 132;

    let state = null;
    let lastContentKey = null;
    let snackbarTimer = 0;
    let expandedNotes = new Set();
    let expandedPast = new Set();
    let expandedFiles = new Set();
    // URL файлов, уже скачанных через приложение: у них иконка «открыть» и повторное нажатие открывает файл.
    let downloaded = new Set();
    // URL скачанных APK, которые уже установлены: у них галочка, нажатие открывает приложение.
    let installed = new Set();
    // URL, которые сейчас скачиваются (состояние приходит из Android).
    let downloading = new Set();
    // URL, который сейчас пытаемся открыть: если нативный слой не найдёт файл, начнём скачивание заново.
    let pendingOpenUrl = null;
    let pendingOpenTimer = 0;

    const pull = {
        tracking: false,
        dragging: false,
        refreshing: false,
        startX: 0,
        startY: 0,
        dist: 0
    };

    function getBridge() {
        return window.AndroidReleases && typeof window.AndroidReleases.download === 'function'
            ? window.AndroidReleases
            : null;
    }

    /* ---------- Коды ошибок из нативного слоя ---------- */

    function errorText(data) {
        const code = data && data.error;
        const status = String((data && data.errorStatus) || '');
        switch (code) {
            case 'network': return t('errorNetwork');
            case 'rate_limited': return t('errorRateLimited');
            case 'not_found': return t('errorNotFound');
            case 'server': return t('errorServer');
            case 'other': return t('errorOther').replace('{status}', status);
            default: return t('errorGeneric');
        }
    }

    /* ---------- Палитра Material You из нативной оболочки ---------- */

    function applyPalette(palette, dark) {
        if (!palette) return;
        Object.keys(palette).forEach(function (key) {
            const value = palette[key];
            if (typeof value !== 'string' || !/^#[0-9a-fA-F]{6}$/.test(value)) return;
            const cssName = '--' + key.replace(/[A-Z]/g, function (ch) { return '-' + ch.toLowerCase(); });
            document.documentElement.style.setProperty(cssName, value);
        });
        document.documentElement.style.colorScheme = dark ? 'dark' : 'light';
        const meta = document.querySelector('meta[name="theme-color"]');
        if (meta && palette.surface) meta.setAttribute('content', palette.surface);
    }

    /* ---------- Разметка состояний ---------- */

    function skeletonCardMarkup() {
        return '<div class="sk-card">' +
            '<div class="sk sk-title"></div>' +
            '<div class="sk sk-toggle"></div>' +
            '<div class="sk sk-asset"></div>' +
            '</div>';
    }

    function skeletonMarkup() {
        return '<div class="skeleton" aria-hidden="true">' +
            '<div class="sk sk-repo"></div>' +
            skeletonCardMarkup() + skeletonCardMarkup() +
            '</div>';
    }

    function errorMarkup(message) {
        return '<div class="state" role="alert">' +
            '<div class="state-art error">' + icon('warning') + '</div>' +
            '<h2 class="state-title">' + escapeHtml(t('errorTitle')) + '</h2>' +
            '<p class="state-text">' + escapeHtml(message || t('errorDefault')) + '</p>' +
            '<button type="button" class="state-btn" data-retry>' + icon('refresh') + '<span>' + escapeHtml(t('retry')) + '</span></button>' +
            '</div>';
    }

    function emptyMarkup() {
        return '<div class="state">' +
            '<div class="state-art">' + logoMarkup() + '</div>' +
            '<h2 class="state-title">' + escapeHtml(t('emptyTitle')) + '</h2>' +
            '<p class="state-text">' + escapeHtml(t('emptyText')) + '</p>' +
            '</div>';
    }

    function bannerMarkup(message) {
        return '<div class="banner" role="status">' + icon('warning') +
            '<div><strong>' + escapeHtml(t('refreshErrorTitle')) + '</strong><span>' + escapeHtml(message) + ' ' +
            escapeHtml(t('savedData')) + '</span></div></div>';
    }

    function footerMarkup() {
        return '<span class="footer-refresh">' + icon('refresh') + escapeHtml(t('pullToRefresh')) + '</span>';
    }

    function assetMarkup(asset, folder, primary) {
        const kind = classifyAsset(asset);
        const name = String(asset.name || '');
        const url = String(asset.url || '');
        const isDownloaded = downloaded.has(url);
        const isInstalled = installed.has(url);
        const isDownloading = downloading.has(url);
        const actionIcon = isInstalled ? 'check' : (isDownloaded ? 'open' : 'download');
        const actionWord = isInstalled ? t('installed') : (isDownloaded ? t('open') : t('download'));
        const meta = kind.label + ' · ' + formatSize(asset.size);
        const aria = actionWord + name + ', ' + meta;
        return '<button type="button" class="asset' + (primary ? ' primary' : '') + (isDownloaded ? ' is-downloaded' : '') + (isInstalled ? ' is-installed' : '') + (isDownloading ? ' is-downloading' : '') + '"' +
            ' data-url="' + escapeHtml(url) + '"' +
            ' data-name="' + escapeHtml(name) + '"' +
            ' data-folder="' + escapeHtml(folder) + '"' +
            ' title="' + escapeHtml(aria) + '" aria-label="' + escapeHtml(aria) + '">' +
            '<span class="asset-icon ' + kind.cls + '" aria-hidden="true">' + icon(kind.icon) + '</span>' +
            '<span class="asset-body"><span class="asset-name">' + escapeHtml(name) + '</span>' +
            '<span class="asset-meta">' + escapeHtml(meta) + '</span></span>' +
            '<span class="asset-action" aria-hidden="true">' + icon(actionIcon) + '</span>' +
            '</button>';
    }

    // Обновляет иконки у уже отрисованных строк файлов, не перестраивая всю страницу:
    // скачанный файл получает значок «открыть», остальные — «скачать».
    function applyDownloads() {
        const assets = els.content.querySelectorAll('.asset');
        Array.prototype.forEach.call(assets, function (button) {
            const url = button.getAttribute('data-url') || '';
            const done = downloaded.has(url);
            const ready = installed.has(url);
            const busy = downloading.has(url);
            button.classList.toggle('is-downloaded', done);
            button.classList.toggle('is-installed', ready);
            button.classList.toggle('is-downloading', busy);
            const action = button.querySelector('.asset-action');
            if (action) action.innerHTML = icon(ready ? 'check' : (done ? 'open' : 'download'));
            const name = button.getAttribute('data-name') || '';
            const meta = button.querySelector('.asset-meta');
            const word = ready ? t('installed') : (done ? t('open') : t('download'));
            const label = word + name + (meta ? ', ' + meta.textContent : '');
            button.setAttribute('aria-label', label);
            button.setAttribute('title', label);
        });
    }

    function releaseMarkup(repo, release, order) {
        const notes = renderMarkdown(release.body);
        const title = String(release.name || release.tagName || t('releaseFallback'));
        const tag = String(release.tagName || '');
        const releaseId = String(release.id);
        const descriptionOpen = expandedNotes.has(releaseId);

        // Описание не показываем заранее: его открывает кнопка «Показать полностью»
        // (она есть у каждого релиза с непустым описанием).
        const notesHtml = notes
            ? '<div class="notes-wrap">' +
                '<button type="button" class="notes-toggle" data-notes-toggle="' + escapeHtml(releaseId) + '" ' +
                'aria-expanded="' + (descriptionOpen ? 'true' : 'false') + '">' +
                '<span>' + escapeHtml(descriptionOpen ? t('showLess') : t('showMore')) + '</span>' + icon('chevron') + '</button>' +
                '<div class="notes" data-release="' + escapeHtml(releaseId) + '"' + (descriptionOpen ? '' : ' hidden') + '>' + notes + '</div>' +
                '</div>'
            : '';

        const folder = String(repo.name || '') + '/' + tag;
        const allAssets = sortedAssets(release.assets);
        const primaryAsset = allAssets[0] || null;
        const otherAssets = allAssets.slice(1);

        let assetsHtml = '';
        if (primaryAsset) {
            assetsHtml += '<div class="assets primary-assets">' + assetMarkup(primaryAsset, folder, true) + '</div>';
        }
        if (otherAssets.length) {
            const open = expandedFiles.has(releaseId);
            const listId = 'other-files-' + releaseId;
            const otherRows = otherAssets.map(function (asset) {
                return assetMarkup(asset, folder, false);
            }).join('');
            const countText = otherAssets.length + ' ' + releasesCountLabel(otherAssets.length);
            assetsHtml += '<div class="more-files-wrap">' +
                '<button type="button" class="more-files-toggle" data-more-files-toggle="' + escapeHtml(releaseId) + '"' +
                ' aria-expanded="' + (open ? 'true' : 'false') + '" aria-controls="' + escapeHtml(listId) + '"' +
                ' title="' + escapeHtml(t('otherFiles') + ' · ' + countText) + '">' +
                '<span class="more-icon" aria-hidden="true">' + icon('file') + '</span>' +
                '<span>' + escapeHtml(t('otherFiles')) + '</span>' +
                '<span class="more-count">' + otherAssets.length + '</span>' +
                '<span class="more-chevron" aria-hidden="true">' + icon('chevron') + '</span>' +
                '</button>' +
                '<div class="other-files" id="' + escapeHtml(listId) + '" data-other-files="' + escapeHtml(releaseId) + '"' +
                (open ? '' : ' hidden') + '>' + otherRows + '</div>' +
                '</div>';
        }

        return '<article class="release" style="--i:' + Math.min(order, 8) + '">' +
            '<h3 class="release-title">' + escapeHtml(title) + '</h3>' +
            notesHtml +
            assetsHtml +
            '</article>';
    }

    function reposMarkup(repos) {
        let pastOrder = 0;
        // Репозиторий с самым свежим релизом — первым; нативный слой сортирует так же.
        const sorted = repos.slice().sort(function (a, b) {
            const aDate = (a.releases && a.releases[0] && a.releases[0].publishedAt) || '';
            const bDate = (b.releases && b.releases[0] && b.releases[0].publishedAt) || '';
            return String(bDate).localeCompare(String(aDate));
        });
        return sorted.map(function (repo, repoIndex) {
            const releases = Array.isArray(repo.releases) ? repo.releases : [];
            if (!releases.length) return '';

            const latest = releases[0];
            const past = releases.slice(1);
            const count = releases.length;
            const name = String(repo.name || 'repository');
            const headingId = 'repo-title-' + repoIndex;

            // Всегда показываем только последний релиз. Старые — за отдельной кнопкой.
            let pastHtml = '';
            if (past.length) {
                const listId = 'past-list-' + repoIndex;
                const open = expandedPast.has(name);
                const pastCards = past.map(function (release) {
                    const html = releaseMarkup(repo, release, Math.min(pastOrder, 8));
                    pastOrder++;
                    return html;
                }).join('');
                pastHtml = '<div class="past-wrap">' +
                    '<button type="button" class="past-toggle" data-past-toggle="' + escapeHtml(name) + '"' +
                    ' aria-expanded="' + (open ? 'true' : 'false') + '" aria-controls="' + listId + '">' +
                    '<span class="past-icon" aria-hidden="true">' + icon('history') + '</span>' +
                    '<span>' + escapeHtml(t('previousReleases')) + '</span>' +
                    '<span class="past-count">' + past.length + '</span>' +
                    '<span class="past-chevron" aria-hidden="true">' + icon('chevron') + '</span>' +
                    '</button>' +
                    '<div class="past-list" id="' + listId + '" data-past-list="' + escapeHtml(name) + '"' +
                    (open ? '' : ' hidden') + '>' + pastCards + '</div>' +
                    '</div>';
            }

            return '<section class="repo" aria-labelledby="' + headingId + '">' +
                '<div class="repo-head"><div class="repo-title-row">' +
                '<h2 class="repo-name" id="' + headingId + '">' + escapeHtml(name) + '</h2>' +
                '<span class="repo-count">' + count + ' ' + releasesCountLabel(count) + '</span>' +
                '</div></div>' +
                releaseMarkup(repo, latest, 0) +
                pastHtml +
                '</section>';
        }).join('');
    }

    function totalReleases(repos) {
        return (Array.isArray(repos) ? repos : []).reduce(function (sum, repo) {
            return sum + ((repo.releases && repo.releases.length) || 0);
        }, 0);
    }

    function summaryFor(data) {
        if (data.status === 'loading') return t('summaryLoading');
        if (data.status === 'error') return t('summaryError');
        const total = totalReleases(data.repos);
        const repoCount = Array.isArray(data.repos) ? data.repos.length : 0;
        if (!repoCount || !total) return t('summaryEmpty');
        return repoCount + ' ' + reposCountLabel(repoCount) + ' · ' + total + ' ' + releasesCountLabel(total);
    }

    function updateRefreshUi() {
        const refreshing = !!(state && state.data && state.data.refreshing);
        els.refreshBar.classList.toggle('active', refreshing && !pull.refreshing);
    }

    function setupPastLists() {
        const toggles = els.content.querySelectorAll('[data-past-toggle]');
        const lists = els.content.querySelectorAll('[data-past-list]');
        Array.prototype.forEach.call(toggles, function (toggle) {
            const name = toggle.getAttribute('data-past-toggle') || '';
            let list = null;
            Array.prototype.forEach.call(lists, function (node) {
                if (node.getAttribute('data-past-list') === name) list = node;
            });
            if (!list) return;
            const open = expandedPast.has(name);
            toggle.setAttribute('aria-expanded', open ? 'true' : 'false');
            list.hidden = !open;
        });
    }

    function setupFileLists() {
        const toggles = els.content.querySelectorAll('[data-more-files-toggle]');
        const lists = els.content.querySelectorAll('[data-other-files]');
        Array.prototype.forEach.call(toggles, function (toggle) {
            const id = toggle.getAttribute('data-more-files-toggle') || '';
            let list = null;
            Array.prototype.forEach.call(lists, function (node) {
                if (node.getAttribute('data-other-files') === id) list = node;
            });
            if (!list) return;
            const open = expandedFiles.has(id);
            toggle.setAttribute('aria-expanded', open ? 'true' : 'false');
            list.hidden = !open;
        });
    }

    function render() {
        els.pageTitle.textContent = t('pageTitle');
        const data = state && state.data;
        if (!data) {
            els.summary.textContent = t('summaryLoading');
            els.banner.innerHTML = '';
            els.content.innerHTML = skeletonMarkup();
            els.footer.innerHTML = '';
            updateRefreshUi();
            return;
        }

        els.summary.textContent = summaryFor(data);
        const errorMessage = data.error ? errorText(data) : '';
        els.banner.innerHTML = (data.error && data.status !== 'error') ? bannerMarkup(errorMessage) : '';

        const hasRepos = Array.isArray(data.repos) && data.repos.length > 0;
        if (data.status === 'loading') {
            els.content.innerHTML = skeletonMarkup();
            els.footer.innerHTML = '';
        } else if (data.status === 'error') {
            els.content.innerHTML = errorMarkup(errorMessage);
            els.footer.innerHTML = footerMarkup();
        } else if (!hasRepos) {
            els.content.innerHTML = emptyMarkup();
            els.footer.innerHTML = footerMarkup();
        } else {
            els.content.innerHTML = reposMarkup(data.repos);
            els.footer.innerHTML = footerMarkup();
            setupPastLists();
            setupFileLists();
        }
        updateRefreshUi();
    }

    /** Точка входа для нативной оболочки. Принимает JSON-строку или уже разобранный объект. */
    function applyState(input) {
        let payload = input;
        if (typeof payload === 'string') {
            try {
                payload = JSON.parse(payload);
            } catch (error) {
                return;
            }
        }
        if (!payload || !payload.data) return;

        lang = payload.lang === 'ru' ? 'ru' : 'en';
        document.documentElement.lang = lang;
        applyPalette(payload.palette, payload.dark);
        state = payload;
        const data = payload.data;
        const nextDownloads = Array.isArray(data.downloads) ? data.downloads : [];
        downloaded = new Set(nextDownloads.filter(function (value) { return typeof value === 'string'; }));
        const nextInstalled = Array.isArray(data.installed) ? data.installed : [];
        installed = new Set(nextInstalled.filter(function (value) { return typeof value === 'string'; }));
        const nextDownloading = Array.isArray(data.downloading) ? data.downloading : [];
        downloading = new Set(nextDownloading.filter(function (value) { return typeof value === 'string'; }));

        // Пытались открыть скачанный файл, но нативный слой убрал его из списка скачанных
        // (файла нет или открыть не удалось) — сразу запускаем скачивание заново.
        let retryUrl = null;
        if (pendingOpenUrl) {
            if (!downloaded.has(pendingOpenUrl)) retryUrl = pendingOpenUrl;
            pendingOpenUrl = null;
            clearTimeout(pendingOpenTimer);
        }

        // При тихом обновлении данных или смене только списка скачанных файлов не перестраиваем
        // DOM и не сбрасываем раскрытые описания. Смена языка или контента перерисовывает страницу.
        const key = JSON.stringify([lang, data.status, data.error, data.errorStatus || 0, data.repos]);
        if (key !== lastContentKey) {
            lastContentKey = key;
            render();
        } else {
            applyDownloads();
            updateRefreshUi();
        }

        if (retryUrl) retryAssetDownload(retryUrl);
        if (pull.refreshing && !data.refreshing) endPull();
    }

    /* ---------- Snackbar ---------- */

    function showSnackbar(message, duration) {
        clearTimeout(snackbarTimer);
        els.snackbar.textContent = message;
        els.snackbar.classList.add('show');
        snackbarTimer = setTimeout(function () {
            els.snackbar.classList.remove('show');
        }, typeof duration === 'number' ? duration : 3000);
    }

    /* ---------- Действия со страницей ---------- */

    function toggleNotes(id) {
        const notes = els.content.querySelectorAll('.notes');
        const toggles = els.content.querySelectorAll('[data-notes-toggle]');
        let note = null;
        let toggle = null;
        Array.prototype.forEach.call(notes, function (node) {
            if (node.getAttribute('data-release') === id) note = node;
        });
        Array.prototype.forEach.call(toggles, function (button) {
            if (button.getAttribute('data-notes-toggle') === id) toggle = button;
        });
        if (!note || !toggle) return;

        const open = note.hidden;
        note.hidden = !open;
        if (open) expandedNotes.add(id); else expandedNotes.delete(id);
        toggle.setAttribute('aria-expanded', open ? 'true' : 'false');
        const label = toggle.querySelector('span');
        if (label) label.textContent = open ? t('showLess') : t('showMore');
    }

    function togglePast(name) {
        const open = !expandedPast.has(name);
        if (open) expandedPast.add(name); else expandedPast.delete(name);

        const toggles = els.content.querySelectorAll('[data-past-toggle]');
        const lists = els.content.querySelectorAll('[data-past-list]');
        let toggle = null;
        let list = null;
        Array.prototype.forEach.call(toggles, function (button) {
            if (button.getAttribute('data-past-toggle') === name) toggle = button;
        });
        Array.prototype.forEach.call(lists, function (node) {
            if (node.getAttribute('data-past-list') === name) list = node;
        });
        if (!toggle || !list) return;

        toggle.setAttribute('aria-expanded', open ? 'true' : 'false');
        list.hidden = !open;
    }

    function toggleOtherFiles(id) {
        const open = !expandedFiles.has(id);
        if (open) expandedFiles.add(id); else expandedFiles.delete(id);

        const toggles = els.content.querySelectorAll('[data-more-files-toggle]');
        const lists = els.content.querySelectorAll('[data-other-files]');
        let toggle = null;
        let list = null;
        Array.prototype.forEach.call(toggles, function (button) {
            if (button.getAttribute('data-more-files-toggle') === id) toggle = button;
        });
        Array.prototype.forEach.call(lists, function (node) {
            if (node.getAttribute('data-other-files') === id) list = node;
        });
        if (!toggle || !list) return;

        toggle.setAttribute('aria-expanded', open ? 'true' : 'false');
        list.hidden = !open;
    }

    function findAssetButton(url) {
        const assets = els.content.querySelectorAll('.asset');
        let found = null;
        Array.prototype.forEach.call(assets, function (button) {
            if (button.getAttribute('data-url') === url) found = button;
        });
        return found;
    }

    function startAssetDownload(button) {
        if (!button || button.classList.contains('is-downloading')) return;
        const bridge = getBridge();
        if (!bridge) {
            showSnackbar(t('snackNoBridge'));
            return;
        }

        const url = button.getAttribute('data-url') || '';
        const name = button.getAttribute('data-name') || 'release-asset';
        const folder = button.getAttribute('data-folder') || '';

        let result;
        try {
            result = JSON.parse(bridge.download(url, name, folder));
        } catch (error) {
            result = { ok: false, error: t('snackFailed') };
        }

        if (result && result.ok) {
            button.classList.add('is-downloading');
            if (result.pending) {
                showSnackbar(t('snackPending'), 4000);
                // Разрешение ещё запрашивается: если его не дадут, состояние из Android не придёт.
                setTimeout(function () {
                    if (!downloading.has(url)) button.classList.remove('is-downloading');
                }, 2500);
            } else {
                showSnackbar(t('snackStarted') + name, 2600);
            }
        } else {
            showSnackbar((result && result.error) || t('snackFailed'));
        }
    }

    /** Повторное скачивание после того, как открыть файл не получилось (файла нет или ошибка). */
    function retryAssetDownload(url) {
        const button = findAssetButton(url);
        if (button) startAssetDownload(button);
    }

    function handleAssetClick(button) {
        if (button.classList.contains('is-downloading')) return;

        const bridge = getBridge();
        if (!bridge) {
            showSnackbar(t('snackNoBridge'));
            return;
        }

        const url = button.getAttribute('data-url') || '';

        // Файл уже скачан: повторное нажатие открывает его в установщике пакетов
        // или приложении по умолчанию. Если нативный слой не смог открыть файл,
        // он убирает URL из списка скачанных, и applyState() запускает скачивание заново.
        if (downloaded.has(url)) {
            pendingOpenUrl = url;
            clearTimeout(pendingOpenTimer);
            pendingOpenTimer = setTimeout(function () {
                if (pendingOpenUrl === url) pendingOpenUrl = null;
            }, 2500);
            if (typeof bridge.open === 'function') {
                try {
                    bridge.open(url);
                } catch (error) {
                    pendingOpenUrl = null;
                    clearTimeout(pendingOpenTimer);
                    showSnackbar(t('snackOpenFailed'));
                }
            } else {
                pendingOpenUrl = null;
                clearTimeout(pendingOpenTimer);
                showSnackbar(t('snackOpenFailed'));
            }
            return;
        }

        startAssetDownload(button);
    }

    function onContentClick(event) {
        const target = event.target;
        if (!target || !target.closest) return;

        const retry = target.closest('[data-retry]');
        if (retry) {
            retry.disabled = true;
            const bridge = getBridge();
            if (bridge && typeof bridge.requestRefresh === 'function') {
                try {
                    bridge.requestRefresh();
                } catch (error) {
                    retry.disabled = false;
                }
            } else {
                setTimeout(function () { retry.disabled = false; }, 600);
            }
            return;
        }

        const pastToggle = target.closest('[data-past-toggle]');
        if (pastToggle) {
            event.preventDefault();
            togglePast(pastToggle.getAttribute('data-past-toggle') || '');
            return;
        }

        const filesToggle = target.closest('[data-more-files-toggle]');
        if (filesToggle) {
            event.preventDefault();
            toggleOtherFiles(filesToggle.getAttribute('data-more-files-toggle') || '');
            return;
        }

        const toggle = target.closest('[data-notes-toggle]');
        if (toggle) {
            event.preventDefault();
            toggleNotes(toggle.getAttribute('data-notes-toggle') || '');
            return;
        }

        const asset = target.closest('.asset');
        if (asset) {
            event.preventDefault();
            handleAssetClick(asset);
        }
    }

    /* ---------- Жест «потянуть вниз, чтобы обновить» ---------- */

    function setPullVisual(distance) {
        const progress = Math.min(distance / PULL_THRESHOLD, 1);
        els.pull.classList.add('visible');
        els.pull.classList.toggle('ready', distance >= PULL_THRESHOLD);
        els.pull.style.opacity = String(Math.min(1, 0.35 + progress * 0.65));
        els.pull.style.transform = 'translate(-50%, ' + (distance - 48) + 'px) scale(' + (0.82 + progress * 0.18) + ')';
        els.pullIcon.style.transform = 'rotate(' + (progress * 180) + 'deg)';
        els.app.style.transform = 'translateY(' + distance + 'px)';
    }

    function resetPullVisual() {
        els.pull.classList.remove('visible', 'ready', 'refreshing', 'dragging');
        els.pull.style.opacity = '';
        els.pull.style.transform = '';
        els.pullIcon.style.transform = '';
        els.app.classList.remove('dragging');
        els.app.style.transform = '';
    }

    function cancelPullDrag() {
        pull.tracking = false;
        if (pull.dragging) {
            pull.dragging = false;
            pull.dist = 0;
            resetPullVisual();
        }
    }

    function beginPullRefresh() {
        pull.tracking = false;
        pull.dragging = false;
        pull.refreshing = true;
        pull.dist = PULL_THRESHOLD;

        els.pull.classList.remove('ready', 'dragging');
        els.pull.classList.add('visible', 'refreshing');
        els.pull.style.opacity = '1';
        els.pull.style.transform = 'translate(-50%, 12px) scale(1)';
        els.pullIcon.style.transform = '';
        els.app.classList.remove('dragging');
        els.app.style.transform = 'translateY(' + PULL_THRESHOLD + 'px)';
        updateRefreshUi();

        const bridge = getBridge();
        if (bridge && typeof bridge.requestRefresh === 'function') {
            try {
                bridge.requestRefresh();
            } catch (error) {
                endPull();
                showSnackbar(t('refreshFailed'));
            }
        } else {
            // Вне Android-приложения просто показываем жест и возвращаем страницу на место.
            setTimeout(endPull, 800);
        }
    }

    function endPull() {
        pull.refreshing = false;
        pull.tracking = false;
        pull.dragging = false;
        pull.dist = 0;
        resetPullVisual();
        updateRefreshUi();
    }

    function atTop() {
        return window.scrollY <= 0.5 && (document.documentElement.scrollTop || 0) <= 0.5;
    }

    function onTouchStart(event) {
        if (event.touches.length !== 1 || pull.refreshing) return;
        const data = state && state.data;
        if (!data || data.status !== 'ready') return;
        if (!atTop()) return;
        const target = event.target;
        if (target && target.closest && target.closest('input, textarea, select')) return;

        pull.tracking = true;
        pull.dragging = false;
        pull.dist = 0;
        pull.startX = event.touches[0].clientX;
        pull.startY = event.touches[0].clientY;
    }

    function onTouchMove(event) {
        if (!pull.tracking) return;
        if (event.touches.length !== 1) {
            cancelPullDrag();
            return;
        }
        if (!atTop()) {
            cancelPullDrag();
            return;
        }

        const touch = event.touches[0];
        const dy = touch.clientY - pull.startY;
        const dx = touch.clientX - pull.startX;

        if (dy <= 0) {
            // Палец не тянет вниз — это обычный скролл, жест отменяем.
            if (pull.dragging) {
                pull.dragging = false;
                pull.dist = 0;
                resetPullVisual();
            }
            pull.tracking = false;
            return;
        }
        if (!pull.dragging && Math.abs(dx) > Math.abs(dy) * 1.2) {
            cancelPullDrag();
            return;
        }

        if (event.cancelable) event.preventDefault();
        pull.dist = Math.min(PULL_MAX, Math.pow(dy, 0.82) * 1.5);
        if (!pull.dragging) {
            pull.dragging = true;
            els.pull.classList.add('dragging');
            els.app.classList.add('dragging');
        }
        setPullVisual(pull.dist);
    }

    function onTouchEnd() {
        if (!pull.tracking) return;
        pull.tracking = false;
        if (!pull.dragging) return;
        if (pull.dist >= PULL_THRESHOLD) {
            beginPullRefresh();
        } else {
            pull.dragging = false;
            pull.dist = 0;
            resetPullVisual();
        }
    }

    /* ---------- Старт ---------- */

    els.content.addEventListener('click', onContentClick);
    document.addEventListener('touchstart', onTouchStart, { passive: true });
    document.addEventListener('touchmove', onTouchMove, { passive: false });
    document.addEventListener('touchend', onTouchEnd, { passive: true });
    document.addEventListener('touchcancel', cancelPullDrag, { passive: true });

    window.ReleasesUI = { applyState: applyState };

    document.documentElement.lang = lang;
    render();
})();
