package org.metevka.releases.data

/**
 * Сравнение версий в духе SemVer: `0.2.0-beta.2` новее `0.2.0-beta.1`, а `0.2.0` новее любого
 * пре-релиза `0.2.0-…`. Нужно, чтобы плашка «Обновить» появлялась только для реально более
 * новой версии из релизов `pebblehub`, а не для любого несовпадающего тега.
 */
internal object VersionName {

    private val PATTERN = Regex("^[vV]?(\\d+(?:\\.\\d+)*)(?:-([0-9A-Za-z.-]+))?(?:\\+[0-9A-Za-z.-]+)?$")

    private data class Parsed(val core: List<Long>, val pre: List<String>?)

    private fun parse(raw: String): Parsed? {
        val match = PATTERN.matchEntire(raw.trim()) ?: return null
        val core = match.groupValues[1].split('.').map { it.toLongOrNull() ?: return null }
        val preRaw = match.groupValues[2].takeIf { it.isNotEmpty() }
        val pre = preRaw?.split('.')?.filter { it.isNotEmpty() }?.takeIf { it.isNotEmpty() }
        return Parsed(core, pre)
    }

    /** -1, если [a] старее [b]; 0 — равны; 1 — [a] новее; null — не удалось разобрать хотя бы одну версию. */
    fun compare(a: String, b: String): Int? {
        val left = parse(a) ?: return null
        val right = parse(b) ?: return null

        val coreLength = maxOf(left.core.size, right.core.size)
        for (i in 0 until coreLength) {
            val x = left.core.getOrElse(i) { 0L }
            val y = right.core.getOrElse(i) { 0L }
            if (x != y) return x.compareTo(y)
        }

        // Отсутствие пре-релиза означает стабильный (более новый) релиз.
        if (left.pre == null && right.pre == null) return 0
        if (left.pre == null) return 1
        if (right.pre == null) return -1

        val preLength = minOf(left.pre.size, right.pre.size)
        for (i in 0 until preLength) {
            val x = left.pre[i]
            val y = right.pre[i]
            val xNum = x.toLongOrNull()
            val yNum = y.toLongOrNull()
            when {
                xNum != null && yNum != null -> if (xNum != yNum) return xNum.compareTo(yNum)
                xNum != null -> return -1 // числовой идентификатор старее буквенного
                yNum != null -> return 1
                else -> {
                    val cmp = x.compareTo(y, ignoreCase = false)
                    if (cmp != 0) return cmp
                }
            }
        }
        return left.pre.size.compareTo(right.pre.size)
    }

    fun isNewer(candidate: String, current: String): Boolean = (compare(candidate, current) ?: 0) > 0

    /**
     * Версии не совпадают? Настройки показывают кнопку «Обновиться», если версия последнего
     * релиза отличается от установленной (новее или, например, откат на другую версию).
     * Нераспознанные теги сравниваются как строки без ведущей v.
     */
    fun differs(latest: String, current: String): Boolean {
        val cmp = compare(latest, current)
        return if (cmp != null) cmp != 0 else displayName(latest) != displayName(current)
    }

    /** `v0.2.0-beta.2` → `0.2.0-beta.2` (префикс `v`/`V` убирается только для показа). */
    fun displayName(tag: String): String {
        val trimmed = tag.trim()
        return if (trimmed.startsWith("v", ignoreCase = true)) trimmed.substring(1) else trimmed
    }
}
