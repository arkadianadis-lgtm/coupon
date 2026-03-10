package com.example.coupon

import com.example.coupon.repository.CouponRedemptionRepository
import com.example.coupon.repository.CouponRepository
import com.fasterxml.jackson.databind.ObjectMapper
import org.junit.jupiter.api.BeforeEach
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.boot.test.context.SpringBootTest
import org.springframework.boot.test.context.SpringBootTest.WebEnvironment
import org.springframework.boot.test.web.server.LocalServerPort
import org.springframework.test.context.ActiveProfiles
import java.net.URI
import java.net.http.HttpClient
import java.net.http.HttpRequest
import java.time.Duration

@SpringBootTest(webEnvironment = WebEnvironment.RANDOM_PORT)
@ActiveProfiles("test")
abstract class BaseIntegrationTest {
    @LocalServerPort
    protected var port: Int = 0

    @Autowired
    protected lateinit var couponRepository: CouponRepository

    @Autowired
    protected lateinit var couponRedemptionRepository: CouponRedemptionRepository

    protected val objectMapper = ObjectMapper()

    protected val httpClient: HttpClient =
        HttpClient
            .newBuilder()
            .connectTimeout(Duration.ofSeconds(5))
            .build()

    protected val baseUrl: String
        get() = "http://localhost:$port"

    protected fun request(path: String): HttpRequest.Builder =
        HttpRequest
            .newBuilder()
            .uri(URI.create("$baseUrl$path"))
            .timeout(Duration.ofSeconds(10))

    @BeforeEach
    fun cleanDatabase() {
        couponRedemptionRepository.deleteAll()
        couponRepository.deleteAll()
    }
}
