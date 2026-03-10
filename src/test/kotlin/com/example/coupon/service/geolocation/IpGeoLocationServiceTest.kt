package com.example.coupon.service.geolocation

import com.example.coupon.client.http.IpGeoLocationClient
import com.example.coupon.client.http.IpGeoLocationResponse
import com.example.coupon.domain.geolocation.IpGeoLocationService
import com.example.coupon.domain.model.CountryCode
import com.example.coupon.shared.CountryResolutionException
import org.assertj.core.api.Assertions.assertThat
import org.assertj.core.api.Assertions.assertThatThrownBy
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.extension.ExtendWith
import org.mockito.Mock
import org.mockito.junit.jupiter.MockitoExtension
import org.mockito.kotlin.whenever

@ExtendWith(MockitoExtension::class)
class IpGeoLocationServiceTest {
    @Mock
    private lateinit var ipGeoLocationClient: IpGeoLocationClient

    private lateinit var service: IpGeoLocationService

    @BeforeEach
    fun setUp() {
        service = IpGeoLocationService(ipGeoLocationClient)
    }

    @Test
    fun `should map uppercase country code from client response`() {
        whenever(ipGeoLocationClient.fetchGeolocationByIp("83.24.12.1"))
            .thenReturn(IpGeoLocationResponse(success = true, countryCode = "PL"))

        val result = service.resolveCountry("83.24.12.1")

        assertThat(result).isEqualTo(CountryCode.PL)
    }

    @Test
    fun `should normalize lowercase country code from client response`() {
        whenever(ipGeoLocationClient.fetchGeolocationByIp("83.24.12.1"))
            .thenReturn(IpGeoLocationResponse(success = true, countryCode = "de"))

        val result = service.resolveCountry("83.24.12.1")

        assertThat(result).isEqualTo(CountryCode.DE)
    }

    @Test
    fun `should throw when client returns null response`() {
        whenever(ipGeoLocationClient.fetchGeolocationByIp("83.24.12.1")).thenReturn(null)

        assertThatThrownBy { service.resolveCountry("83.24.12.1") }
            .isInstanceOf(CountryResolutionException::class.java)
            .hasMessage("Could not resolve country for IP '83.24.12.1'")
    }

    @Test
    fun `should throw when client returns null country code`() {
        whenever(ipGeoLocationClient.fetchGeolocationByIp("83.24.12.1"))
            .thenReturn(IpGeoLocationResponse(success = true, countryCode = null))

        assertThatThrownBy { service.resolveCountry("83.24.12.1") }
            .isInstanceOf(CountryResolutionException::class.java)
            .hasMessage("Could not resolve country for IP '83.24.12.1'")
    }

    @Test
    fun `should throw when client returns unsupported country code`() {
        whenever(ipGeoLocationClient.fetchGeolocationByIp("83.24.12.1"))
            .thenReturn(IpGeoLocationResponse(success = true, countryCode = "XX"))

        assertThatThrownBy { service.resolveCountry("83.24.12.1") }
            .isInstanceOf(CountryResolutionException::class.java)
            .hasMessage("Could not resolve country for IP '83.24.12.1'")
    }
}
