package com.example.coupon.domain.geolocation

import com.example.coupon.domain.model.CountryCode

interface GeoLocationService {
    fun resolveCountry(ip: String): CountryCode
}
