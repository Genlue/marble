package com.shouji.notes

import com.shouji.notes.core.HomeCopyPresets
import com.shouji.notes.core.isCoordinateLabel
import com.shouji.notes.data.CityReverseGeocoder
import com.shouji.notes.data.composeCityName
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

class LocationNameTest {
    @Test
    fun `city and district make the short label`() {
        assertEquals("大连市 · 长海县", composeCityName("辽宁省", "大连市", "长海县", "中国"))
        assertEquals("北京市 · 朝阳区", composeCityName("北京市", "北京市", "朝阳区", "中国"))
    }

    @Test
    fun `province is only a fallback when the city is missing`() {
        assertEquals("辽宁省 · 长海县", composeCityName("辽宁省", null, "长海县", "中国"))
        assertEquals("辽宁省", composeCityName("辽宁省", null, null, "中国"))
        assertEquals("中国", composeCityName(null, null, null, "中国"))
        assertEquals("大连市", composeCityName("辽宁省", "大连市", "大连市", null))
        assertNull(composeCityName(" ", "", null, null))
        assertNull(composeCityName("123", "456", null, null))
    }

    @Test
    fun `bigdatacloud payload yields a city label`() {
        val body = """{"city":"大连市","locality":"长海县","county":"长海县","principalSubdivision":"辽宁省","countryName":"中国"}"""
        assertEquals("大连市 · 长海县", CityReverseGeocoder.parseBigDataCloud(body))
        val municipality = """{"city":"北京市","locality":"朝阳区","principalSubdivision":"北京市","countryName":"中国"}"""
        assertEquals("北京市 · 朝阳区", CityReverseGeocoder.parseBigDataCloud(municipality))
        val noCity = """{"county":"长海县","principalSubdivision":"辽宁省","countryName":"中国"}"""
        assertEquals("辽宁省 · 长海县", CityReverseGeocoder.parseBigDataCloud(noCity))
    }

    @Test
    fun `nominatim payload yields a city label`() {
        val body = """{"address":{"city":"大连市","county":"长海县","state":"辽宁省","country":"中国"}}"""
        assertEquals("大连市 · 长海县", CityReverseGeocoder.parseNominatim(body))
        val town = """{"address":{"town":"乌镇","state":"浙江省","country":"中国"}}"""
        assertEquals("乌镇", CityReverseGeocoder.parseNominatim(town))
        assertNull(CityReverseGeocoder.parseNominatim("""{"error":"Unable to geocode"}"""))
    }

    @Test
    fun `broken reverse geocoder payloads stay null instead of inventing text`() {
        assertNull(CityReverseGeocoder.parseBigDataCloud("oops"))
        assertNull(CityReverseGeocoder.parseNominatim("not json"))
        assertNull(CityReverseGeocoder.parseBigDataCloud("{}"))
    }

    @Test
    fun `old coordinate labels are recognised and no longer valid place names`() {
        assertTrue(isCoordinateLabel("北纬 39.2373° · 东经 123.1500°"))
        assertTrue(isCoordinateLabel("南纬 1.0000° · 西经 2.5000°"))
        assertFalse(isCoordinateLabel("大连市 · 长海县"))
        assertFalse(isCoordinateLabel("辽宁省"))
        assertFalse(isCoordinateLabel(null))
        assertFalse(isCoordinateLabel(""))
    }

    @Test
    fun `home copy presets are trimmed and capped`() {
        assertEquals("随手记一下。", HomeCopyPresets.Default.title)
        assertEquals("  a  ".trim(), HomeCopyPresets.cleanTitle("  a  "))
        assertEquals(HomeCopyPresets.MAX_TITLE_LENGTH, HomeCopyPresets.cleanTitle("字".repeat(100)).length)
        assertEquals(HomeCopyPresets.MAX_SUBTITLE_LENGTH, HomeCopyPresets.cleanSubtitle("字".repeat(100)).length)
        assertTrue(HomeCopyPresets.all.size >= 5)
        assertTrue(HomeCopyPresets.all.all { it.title.isNotBlank() })
    }
}
