package com.example.coupon.domain.geolocation

import com.example.coupon.config.GeoLocationProperties
import com.example.coupon.domain.model.CountryCode

class FallbackGeoLocationService(
    private val properties: GeoLocationProperties,
) : GeoLocationService {
    override fun resolveCountry(ip: String): CountryCode = properties.fallbackCountry
}
