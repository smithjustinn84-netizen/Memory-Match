package io.github.smithjustinn.ui.root

import io.github.smithjustinn.domain.models.GameMode
import io.github.smithjustinn.ui.game.GameArgs
import io.github.smithjustinn.utils.Constants

data class DeepLinkParams(
    val mode: GameMode,
    val pairs: Int,
    val seed: Long?,
)

object DeepLinkUtils {
    private const val DEFAULT_PAIR_COUNT = 8
    private const val MALFORMED = "Malformatted Deep Link"

    @Suppress("ReturnCount")
    fun parseDeepLink(url: String): DeepLinkParams? {
        val uri = DeepLinkUri.parse(url) ?: return null

        // Validate scheme, host, and path to prevent unauthorized deep link execution
        if (uri.scheme != Constants.DEEP_LINK_SCHEME) return null
        if (uri.host != Constants.DEEP_LINK_HOST_GAME) return null

        // Only allow empty path or root "/" for the game deep link
        if (uri.path.isNotEmpty() && uri.path != "/") return null

        val mode =
            uri.parameter(Constants.QUERY_PARAM_MODE)?.let { name ->
                GameMode.entries.find { it.name == name }
            } ?: GameMode.TIME_ATTACK

        val pairs =
            (uri.parameter(Constants.QUERY_PARAM_PAIRS)?.toIntOrNull() ?: DEFAULT_PAIR_COUNT)
                .coerceIn(GameArgs.MIN_PAIRS, GameArgs.MAX_PAIRS)

        val seed =
            if (mode == GameMode.DAILY_CHALLENGE) null else uri.parameter(Constants.QUERY_PARAM_SEED)?.toLongOrNull()

        return DeepLinkParams(mode, pairs, seed)
    }

    /** Keeps scheme, host and parameter names; drops the path and fragment and redacts every value. */
    fun sanitizeForLogging(url: String): String {
        val uri = DeepLinkUri.parse(url) ?: return MALFORMED
        val base = "${uri.scheme}://${uri.host}"
        val keys = uri.rawParameterNames
        return if (keys.isEmpty()) base else keys.joinToString("&", prefix = "$base?") { "$it=REDACTED" }
    }
}

/**
 * The parts of a `scheme://host/path?query#fragment` link the app reads.
 * Deliberately strict: anything without `scheme://` is rejected rather than guessed at.
 */
private class DeepLinkUri(
    val scheme: String,
    val host: String,
    val path: String,
    private val query: List<Pair<String, String>>,
) {
    /** Parameter names as they appeared in the link (still percent-encoded), without duplicates. */
    val rawParameterNames: List<String> = query.map { it.first }.distinct()

    /** The first value given for [name], percent-decoded. */
    fun parameter(name: String): String? = query.firstOrNull { decode(it.first) == name }?.second?.let(::decode)

    companion object {
        /** scheme://host, then optional /path, ?query and #fragment (dropped). */
        private val LINK = Regex("""([A-Za-z][A-Za-z0-9+.-]*)://([^/?#]+)([^?#]*)(?:\?([^#]*))?(?:#.*)?""")
        private const val HEX_RADIX = 16
        private const val ESCAPE_LENGTH = 3
        private const val QUERY_GROUP = 4

        fun parse(url: String): DeepLinkUri? {
            val match = LINK.matchEntire(url) ?: return null
            val (scheme, host, path) = match.destructured
            val query =
                match.groupValues[QUERY_GROUP]
                    .split('&')
                    .filter { it.isNotEmpty() }
                    .map { it.substringBefore('=') to it.substringAfter('=', "") }
            return DeepLinkUri(scheme.lowercase(), host.lowercase(), path, query)
        }

        /** Decodes `%XX` escapes and `+`; a malformed escape is kept as written. */
        private fun decode(value: String): String {
            if ('%' !in value && '+' !in value) return value
            val bytes = ArrayList<Byte>(value.length)
            var i = 0
            while (i < value.length) {
                val c = value[i]
                val escaped = if (c == '%') hexByteAt(value, i + 1) else null
                when {
                    escaped != null -> {
                        bytes.add(escaped)
                        i += ESCAPE_LENGTH
                    }
                    c == '+' -> {
                        bytes.add(' '.code.toByte())
                        i++
                    }
                    else -> {
                        c.toString().encodeToByteArray().forEach(bytes::add)
                        i++
                    }
                }
            }
            return bytes.toByteArray().decodeToString()
        }

        /** The byte written as two hex digits at [start], or null if they aren't there. */
        private fun hexByteAt(
            value: String,
            start: Int,
        ): Byte? {
            if (start + 2 > value.length) return null
            val high = value[start].digitToIntOrNull(HEX_RADIX) ?: return null
            val low = value[start + 1].digitToIntOrNull(HEX_RADIX) ?: return null
            return (high * HEX_RADIX + low).toByte()
        }
    }
}
