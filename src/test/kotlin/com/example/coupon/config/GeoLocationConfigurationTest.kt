package com.example.coupon.config

import com.example.coupon.client.http.IpGeoLocationClient
import com.example.coupon.domain.geolocation.FallbackGeoLocationService
import com.example.coupon.domain.geolocation.GeoLocationService
import com.example.coupon.domain.geolocation.IpGeoLocationService
import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.Test
import org.springframework.boot.test.context.runner.ApplicationContextRunner

class GeoLocationConfigurationTest {
    private val contextRunner =
        ApplicationContextRunner()
            .withUserConfiguration(GeoLocationConfiguration::class.java, IpGeoLocationService::class.java, IpGeoLocationClient::class.java)

    @Test
    fun `should register fallback service when geo is disabled`() {
        contextRunner
            .withPropertyValues(
                "app.geo.enabled=false",
                "app.geo.fallback-country=DE",
            ).run { context ->
                assertThat(context).hasSingleBean(GeoLocationService::class.java)
                assertThat(context).hasSingleBean(FallbackGeoLocationService::class.java)
                assertThat(context).doesNotHaveBean(IpGeoLocationService::class.java)
                assertThat(context).doesNotHaveBean(IpGeoLocationClient::class.java)
                assertThat(context.getBean(GeoLocationService::class.java)).isInstanceOf(FallbackGeoLocationService::class.java)
            }
    }

    @Test
    fun `should register fallback service when geo property is missing`() {
        contextRunner.run { context ->
            assertThat(context).hasSingleBean(GeoLocationService::class.java)
            assertThat(context).hasSingleBean(FallbackGeoLocationService::class.java)
            assertThat(context).doesNotHaveBean(IpGeoLocationService::class.java)
            assertThat(context.getBean(GeoLocationService::class.java)).isInstanceOf(FallbackGeoLocationService::class.java)
        }
    }

    @Test
    fun `should register ip based service and client when geo is enabled`() {
        contextRunner
            .withPropertyValues(
                "app.geo.enabled=true",
                "app.geo.provider-url=https://ipwho.is",
            ).run { context ->
                assertThat(context).hasSingleBean(GeoLocationService::class.java)
                assertThat(context).hasSingleBean(IpGeoLocationService::class.java)
                assertThat(context).hasSingleBean(IpGeoLocationClient::class.java)
                assertThat(context).doesNotHaveBean(FallbackGeoLocationService::class.java)
                assertThat(context.getBean(GeoLocationService::class.java)).isInstanceOf(IpGeoLocationService::class.java)
            }
    }
}
