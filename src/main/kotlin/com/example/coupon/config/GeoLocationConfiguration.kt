package com.example.coupon.config

import com.example.coupon.domain.geolocation.FallbackGeoLocationService
import com.example.coupon.domain.geolocation.GeoLocationService
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty
import org.springframework.boot.context.properties.EnableConfigurationProperties
import org.springframework.context.annotation.Bean
import org.springframework.context.annotation.Configuration
import org.springframework.web.client.RestClient
import java.time.Clock

@Configuration
@EnableConfigurationProperties(GeoLocationProperties::class)
class GeoLocationConfiguration {
    @Bean
    fun restClient(): RestClient = RestClient.builder().build()

    @Bean
    fun clock(): Clock = Clock.systemUTC()

    @Bean
    @ConditionalOnProperty(prefix = "app.geo", name = ["enabled"], havingValue = "false", matchIfMissing = true)
    fun fallbackGeoLocationService(properties: GeoLocationProperties): GeoLocationService = FallbackGeoLocationService(properties)
}
