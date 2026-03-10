package com.example.coupon.config

import com.example.coupon.domain.model.CountryCode
import org.springframework.boot.context.properties.ConfigurationProperties

@ConfigurationProperties(prefix = "app.geo")
data class GeoLocationProperties(
    val providerUrl: String = "https://ipwho.is",
    val enabled: Boolean = false,
    val fallbackCountry: CountryCode = CountryCode.PL,
)
