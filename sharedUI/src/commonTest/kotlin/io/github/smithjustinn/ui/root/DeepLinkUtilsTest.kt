package io.github.smithjustinn.ui.root

import io.github.smithjustinn.domain.models.GameMode
import io.github.smithjustinn.ui.game.GameArgs
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull

class DeepLinkUtilsTest {
    @Test
    fun `valid deep link parses correctly`() {
        val url = "memorymatch://game?mode=TIME_ATTACK&pairs=8&seed=12345"
        val params = DeepLinkUtils.parseDeepLink(url)

        assertNotNull(params)
        assertEquals(GameMode.TIME_ATTACK, params.mode)
        assertEquals(8, params.pairs)
        assertEquals(12345L, params.seed)
    }

    @Test
    fun `malformed deep link returns defaults or null`() {
        // Missing query params -> defaults
        val url = "memorymatch://game"
        val params = DeepLinkUtils.parseDeepLink(url)
        assertNotNull(params)
        assertEquals(GameMode.TIME_ATTACK, params.mode)
        assertEquals(8, params.pairs) // Default
        assertNull(params.seed)

        // Invalid pairs
        val url2 = "memorymatch://game?pairs=notanumber"
        val params2 = DeepLinkUtils.parseDeepLink(url2)
        assertNotNull(params2)
        assertEquals(8, params2.pairs)

        // Invalid prefix -> null
        val url3 = "https://google.com"
        assertNull(DeepLinkUtils.parseDeepLink(url3))
    }

    @Test
    fun `deep link with DAILY_CHALLENGE ignores seed`() {
        val url = "memorymatch://game?mode=DAILY_CHALLENGE&pairs=8&seed=12345"
        val params = DeepLinkUtils.parseDeepLink(url)

        assertNotNull(params)
        assertEquals(GameMode.DAILY_CHALLENGE, params.mode)
        assertNull(params.seed)
    }

    @Test
    fun `deep link pairs are coerced`() {
        // Too small
        val url = "memorymatch://game?pairs=1"
        val params = DeepLinkUtils.parseDeepLink(url)
        assertNotNull(params)
        assertEquals(GameArgs.MIN_PAIRS, params.pairs) // 2

        // Too large
        val url2 = "memorymatch://game?pairs=100"
        val params2 = DeepLinkUtils.parseDeepLink(url2)
        assertNotNull(params2)
        assertEquals(GameArgs.MAX_PAIRS, params2.pairs) // 26
    }

    @Test
    fun `deep link with extra params works`() {
        val url = "memorymatch://game?mode=DAILY_CHALLENGE&pairs=12&extra=foo"
        val params = DeepLinkUtils.parseDeepLink(url)
        assertNotNull(params)
        assertEquals(GameMode.DAILY_CHALLENGE, params.mode)
        assertEquals(12, params.pairs)
    }

    @Test
    fun `deep link with encoded chars works`() {
        // Encoded & should not split params
        val url = "memorymatch://game?mode=TIME_ATTACK&pairs=8&comment=hello%26world"
        val params = DeepLinkUtils.parseDeepLink(url)
        assertNotNull(params)
        assertEquals(GameMode.TIME_ATTACK, params.mode)
        assertEquals(8, params.pairs)
    }

    @Test
    fun `deep link with similar keys works`() {
        // 'xmode' vs 'mode'
        val url = "memorymatch://game?xmode=TIME_ATTACK&mode=DAILY_CHALLENGE"
        val params = DeepLinkUtils.parseDeepLink(url)
        assertNotNull(params)
        assertEquals(GameMode.DAILY_CHALLENGE, params.mode)
    }

    @Test
    fun `sanitize deep link redacts query params`() {
        val url = "memorymatch://game?mode=TIME_ATTACK&pairs=8&seed=12345"
        val sanitized = DeepLinkUtils.sanitizeForLogging(url)
        assertEquals("memorymatch://game?mode=REDACTED&pairs=REDACTED&seed=REDACTED", sanitized)
    }

    @Test
    fun `sanitize invalid url returns fallback`() {
        val url = ":"
        val sanitized = DeepLinkUtils.sanitizeForLogging(url)
        assertEquals("Malformatted Deep Link", sanitized)
    }

    @Test
    fun `parse invalid url returns null`() {
        assertNull(DeepLinkUtils.parseDeepLink(":"))
        assertNull(DeepLinkUtils.parseDeepLink(""))
        assertNull(DeepLinkUtils.parseDeepLink("memorymatch:game"))
        assertNull(DeepLinkUtils.parseDeepLink("://game"))
    }

    @Test
    fun `percent-encoded values are decoded`() {
        val params = DeepLinkUtils.parseDeepLink("memorymatch://game?mode=DAILY%5FCHALLENGE&pairs=%31%32")
        assertNotNull(params)
        assertEquals(GameMode.DAILY_CHALLENGE, params.mode)
        assertEquals(12, params.pairs)
    }

    @Test
    fun `malformed escapes are kept as written`() {
        val params = DeepLinkUtils.parseDeepLink("memorymatch://game?pairs=%-1&seed=%zz")
        assertNotNull(params)
        assertEquals(8, params.pairs)
        assertNull(params.seed)
    }

    @Test
    fun `scheme and host match case-insensitively but port and userinfo are rejected`() {
        assertNotNull(DeepLinkUtils.parseDeepLink("MemoryMatch://GAME?pairs=4"))
        assertNull(DeepLinkUtils.parseDeepLink("memorymatch://game:8080?pairs=4"))
        assertNull(DeepLinkUtils.parseDeepLink("memorymatch://user@game?pairs=4"))
    }

    @Test
    fun `first value wins for repeated keys`() {
        val params = DeepLinkUtils.parseDeepLink("memorymatch://game?pairs=4&pairs=10")
        assertNotNull(params)
        assertEquals(4, params.pairs)
    }

    @Test
    fun `sanitize drops fragment and lists repeated keys once`() {
        val sanitized = DeepLinkUtils.sanitizeForLogging("memorymatch://game?seed=1&seed=2#secret")
        assertEquals("memorymatch://game?seed=REDACTED", sanitized)
    }

    @Test
    fun `sanitize deep link with no query params returns original`() {
        val url = "memorymatch://game"
        val sanitized = DeepLinkUtils.sanitizeForLogging(url)
        assertEquals("memorymatch://game", sanitized)
    }

    @Test
    fun `sanitizeForLogging should redact sensitive data in path`() {
        val sensitiveUrl = "memorymatch://game/userToken12345?mode=TIME_ATTACK"
        val sanitized = DeepLinkUtils.sanitizeForLogging(sensitiveUrl)
        // Path should be stripped, params redacted
        assertEquals("memorymatch://game?mode=REDACTED", sanitized)
    }

    @Test
    fun `invalid host in deep link returns null`() {
        val url = "memorymatch://game.attacker.com?mode=TIME_ATTACK"
        assertNull(DeepLinkUtils.parseDeepLink(url))
    }

    @Test
    fun `invalid scheme in deep link returns null`() {
        val url = "https://game?mode=TIME_ATTACK"
        assertNull(DeepLinkUtils.parseDeepLink(url))
    }

    @Test
    fun `invalid path in deep link returns null`() {
        // We only expect memorymatch://game (empty path or /)
        val url = "memorymatch://game/malicious/path?mode=TIME_ATTACK"
        assertNull(DeepLinkUtils.parseDeepLink(url))
    }
}
