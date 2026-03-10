package com.example.coupon.service.geolocation

import com.example.coupon.config.GeoLocationProperties
import com.example.coupon.domain.geolocation.FallbackGeoLocationService
import com.example.coupon.domain.model.CountryCode
import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.Test

class FallbackGeoLocationServiceTest {
    @Test
    fun `should always return configured fallback country regardless of ip`() {
        val service =
            FallbackGeoLocationService(
                GeoLocationProperties(
                    enabled = false,
                    fallbackCountry = CountryCode.DE,
                ),
            )

        assertThat(service.resolveCountry("127.0.0.1")).isEqualTo(CountryCode.DE)
        assertThat(service.resolveCountry("8.8.8.8")).isEqualTo(CountryCode.DE)
    }
}
