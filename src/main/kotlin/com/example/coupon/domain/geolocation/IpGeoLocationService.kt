package com.example.coupon.domain.geolocation

import com.example.coupon.client.http.IpGeoLocationClient
import com.example.coupon.domain.model.CountryCode
import com.example.coupon.shared.CountryResolutionException
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty
import org.springframework.stereotype.Service

@Service
@ConditionalOnProperty(prefix = "app.geo", name = ["enabled"], havingValue = "true")
class IpGeoLocationService(
    private val ipGeoLocationClient: IpGeoLocationClient,
) : GeoLocationService {
    override fun resolveCountry(ip: String): CountryCode {
        val response =
            ipGeoLocationClient.fetchGeolocationByIp(ip)
                ?: throw CountryResolutionException(ip)

        val countryCode =
            response.countryCode?.uppercase()
                ?: throw CountryResolutionException(ip)

        return runCatching { CountryCode.valueOf(countryCode) }
            .getOrElse { throw CountryResolutionException(ip) }
    }
}
