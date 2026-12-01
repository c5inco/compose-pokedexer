package des.c5inco.pokedexer.ui.common

private const val EMPTY_STAT_LABEL = "—"

internal fun formatMoveName(rawName: String): String {
    if (rawName.isEmpty()) return rawName
    val builder = StringBuilder(rawName.length)
    var capitalizeNext = true
    for (i in rawName.indices) {
        val ch = rawName[i]
        if (ch == '-') {
            builder.append(' ')
            capitalizeNext = true
        } else if (capitalizeNext) {
            builder.append(ch.uppercaseChar())
            capitalizeNext = false
        } else {
            builder.append(ch)
        }
    }
    return builder.toString()
}

internal fun formatMoveStat(value: Int?): String = value?.toString() ?: EMPTY_STAT_LABEL
