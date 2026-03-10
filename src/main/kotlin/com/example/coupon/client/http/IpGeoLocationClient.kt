package com.example.coupon.client.http

import com.example.coupon.config.GeoLocationProperties
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty
import org.springframework.stereotype.Component
import org.springframework.web.client.RestClient

@Component
@ConditionalOnProperty(prefix = "app.geo", name = ["enabled"], havingValue = "true")
class IpGeoLocationClient(
    private val restClient: RestClient,
    private val properties: GeoLocationProperties,
) {
    fun fetchGeolocationByIp(ip: String): IpGeoLocationResponse? =
        restClient
            .get()
            .uri("${properties.providerUrl.removeSuffix("/")}/$ip")
            .retrieve()
            .body(IpGeoLocationResponse::class.java)
}

data class IpGeoLocationResponse(
    val success: Boolean? = null,
    val countryCode: String? = null,
)
