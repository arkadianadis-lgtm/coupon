package com.example.coupon.controller

import com.example.coupon.BaseIntegrationTest
import com.fasterxml.jackson.core.type.TypeReference
import org.assertj.core.api.Assertions
import org.junit.jupiter.api.Test
import org.springframework.http.HttpHeaders
import org.springframework.http.HttpStatus
import java.net.http.HttpRequest
import java.net.http.HttpResponse
import java.util.concurrent.Callable
import java.util.concurrent.ConcurrentLinkedQueue
import java.util.concurrent.Executors
import java.util.concurrent.Future
import java.util.concurrent.TimeUnit

class CouponControllerIT : BaseIntegrationTest() {
    @Test
    fun `should create fetch and apply coupon in full http flow`() {
        val createRequest =
            request("/api/coupons")
                .header(HttpHeaders.ACCEPT, "application/json")
                .header(HttpHeaders.CONTENT_TYPE, "application/json")
                .POST(
                    HttpRequest.BodyPublishers.ofString(
                        objectMapper.writeValueAsString(
                            mapOf(
                                "code" to "CODE2026",
                                "maxUsages" to 3,
                                "country" to "PL",
                            ),
                        ),
                    ),
                ).build()
        val createResponse = httpClient.send(createRequest, HttpResponse.BodyHandlers.ofString())
        val createBody = objectMapper.readValue(createResponse.body(), object : TypeReference<Map<String, Any>>() {})

        Assertions.assertThat(createResponse.statusCode()).isEqualTo(HttpStatus.CREATED.value())
        Assertions.assertThat(createBody["code"]).isEqualTo("CODE2026")
        Assertions.assertThat(createBody["maxUsages"]).isEqualTo(3)
        Assertions.assertThat(createBody["currentUsages"]).isEqualTo(0)
        Assertions.assertThat(createBody["country"]).isEqualTo("PL")

        val getBeforeApplyRequest =
            request("/api/coupons/CODE2026")
                .header(HttpHeaders.ACCEPT, "application/json")
                .GET()
                .build()
        val getBeforeApplyResponse = httpClient.send(getBeforeApplyRequest, HttpResponse.BodyHandlers.ofString())
        val getBeforeApplyBody = objectMapper.readValue(getBeforeApplyResponse.body(), object : TypeReference<Map<String, Any>>() {})

        Assertions.assertThat(getBeforeApplyResponse.statusCode()).isEqualTo(HttpStatus.OK.value())
        Assertions.assertThat(getBeforeApplyBody["currentUsages"]).isEqualTo(0)

        val applyRequest =
            request("/api/coupons/CODE2026/apply")
                .header(HttpHeaders.ACCEPT, "application/json")
                .header(HttpHeaders.CONTENT_TYPE, "application/json")
                .header("X-Forwarded-For", "83.24.12.1")
                .POST(HttpRequest.BodyPublishers.ofString(objectMapper.writeValueAsString(mapOf("userId" to "user-1"))))
                .build()
        val applyResponse = httpClient.send(applyRequest, HttpResponse.BodyHandlers.ofString())
        val applyBody = objectMapper.readValue(applyResponse.body(), object : TypeReference<Map<String, Any>>() {})

        Assertions.assertThat(applyResponse.statusCode()).isEqualTo(HttpStatus.OK.value())
        Assertions.assertThat(applyBody["code"]).isEqualTo("CODE2026")
        Assertions.assertThat(applyBody["userId"]).isEqualTo("user-1")
        Assertions.assertThat(applyBody["resolvedCountry"]).isEqualTo("PL")
        Assertions.assertThat(applyBody["remainingUsages"]).isEqualTo(2)

        val getAfterApplyRequest =
            request("/api/coupons/CODE2026")
                .header(HttpHeaders.ACCEPT, "application/json")
                .GET()
                .build()
        val getAfterApplyResponse = httpClient.send(getAfterApplyRequest, HttpResponse.BodyHandlers.ofString())
        val getAfterApplyBody = objectMapper.readValue(getAfterApplyResponse.body(), object : TypeReference<Map<String, Any>>() {})

        Assertions.assertThat(getAfterApplyResponse.statusCode()).isEqualTo(HttpStatus.OK.value())
        Assertions.assertThat(getAfterApplyBody["currentUsages"]).isEqualTo(1)
    }

    @Test
    fun `should reject duplicate apply by the same user`() {
        val createRequest =
            request("/api/coupons")
                .header(HttpHeaders.ACCEPT, "application/json")
                .header(HttpHeaders.CONTENT_TYPE, "application/json")
                .POST(
                    HttpRequest.BodyPublishers.ofString(
                        objectMapper.writeValueAsString(
                            mapOf(
                                "code" to "UNIQUE-USER",
                                "maxUsages" to 3,
                                "country" to "PL",
                            ),
                        ),
                    ),
                ).build()
        val createResponse = httpClient.send(createRequest, HttpResponse.BodyHandlers.ofString())
        Assertions.assertThat(createResponse.statusCode()).isEqualTo(HttpStatus.CREATED.value())

        val firstApplyRequest =
            request("/api/coupons/UNIQUE-USER/apply")
                .header(HttpHeaders.ACCEPT, "application/json")
                .header(HttpHeaders.CONTENT_TYPE, "application/json")
                .header("X-Forwarded-For", "83.24.12.1")
                .POST(HttpRequest.BodyPublishers.ofString(objectMapper.writeValueAsString(mapOf("userId" to "same-user"))))
                .build()
        val firstApplyResponse = httpClient.send(firstApplyRequest, HttpResponse.BodyHandlers.ofString())

        Assertions.assertThat(firstApplyResponse.statusCode()).isEqualTo(HttpStatus.OK.value())

        val secondApplyRequest =
            request("/api/coupons/UNIQUE-USER/apply")
                .header(HttpHeaders.ACCEPT, "application/json")
                .header(HttpHeaders.CONTENT_TYPE, "application/json")
                .header("X-Forwarded-For", "83.24.12.1")
                .POST(HttpRequest.BodyPublishers.ofString(objectMapper.writeValueAsString(mapOf("userId" to "same-user"))))
                .build()
        val secondApplyResponse = httpClient.send(secondApplyRequest, HttpResponse.BodyHandlers.ofString())
        val secondApplyBody = objectMapper.readValue(secondApplyResponse.body(), object : TypeReference<Map<String, Any>>() {})

        Assertions.assertThat(secondApplyResponse.statusCode()).isEqualTo(HttpStatus.CONFLICT.value())
        Assertions.assertThat(secondApplyBody["code"]).isEqualTo("COUPON_ALREADY_REDEEMED_BY_USER")
    }

    @Test
    fun `should reject apply from disallowed country`() {
        val createRequest =
            request("/api/coupons")
                .header(HttpHeaders.ACCEPT, "application/json")
                .header(HttpHeaders.CONTENT_TYPE, "application/json")
                .POST(
                    HttpRequest.BodyPublishers.ofString(
                        objectMapper.writeValueAsString(
                            mapOf(
                                "code" to "GERMANY-ONLY",
                                "maxUsages" to 2,
                                "country" to "DE",
                            ),
                        ),
                    ),
                ).build()
        val createResponse = httpClient.send(createRequest, HttpResponse.BodyHandlers.ofString())
        Assertions.assertThat(createResponse.statusCode()).isEqualTo(HttpStatus.CREATED.value())

        val applyRequest =
            request("/api/coupons/GERMANY-ONLY/apply")
                .header(HttpHeaders.ACCEPT, "application/json")
                .header(HttpHeaders.CONTENT_TYPE, "application/json")
                .header("X-Forwarded-For", "83.24.12.1")
                .POST(HttpRequest.BodyPublishers.ofString(objectMapper.writeValueAsString(mapOf("userId" to "polish-user"))))
                .build()
        val applyResponse = httpClient.send(applyRequest, HttpResponse.BodyHandlers.ofString())
        val applyBody = objectMapper.readValue(applyResponse.body(), object : TypeReference<Map<String, Any>>() {})

        Assertions.assertThat(applyResponse.statusCode()).isEqualTo(HttpStatus.FORBIDDEN.value())
        Assertions.assertThat(applyBody["code"]).isEqualTo("COUPON_COUNTRY_MISMATCH")
    }

    @Test
    fun `should stop at max usages under concurrent http load`() {
        val createRequest =
            request("/api/coupons")
                .header(HttpHeaders.ACCEPT, "application/json")
                .header(HttpHeaders.CONTENT_TYPE, "application/json")
                .POST(
                    HttpRequest.BodyPublishers.ofString(
                        objectMapper.writeValueAsString(
                            mapOf(
                                "code" to "LOAD-TEST",
                                "maxUsages" to 12,
                                "country" to "PL",
                            ),
                        ),
                    ),
                ).build()
        val createResponse = httpClient.send(createRequest, HttpResponse.BodyHandlers.ofString())
        Assertions.assertThat(createResponse.statusCode()).isEqualTo(HttpStatus.CREATED.value())

        val executor = Executors.newFixedThreadPool(12)
        val statuses = ConcurrentLinkedQueue<Int>()

        try {
            val tasks =
                (1..32).map { index ->
                    Callable {
                        val applyRequest =
                            request("/api/coupons/LOAD-TEST/apply")
                                .header(HttpHeaders.ACCEPT, "application/json")
                                .header(HttpHeaders.CONTENT_TYPE, "application/json")
                                .header("X-Forwarded-For", "83.24.12.1")
                                .POST(
                                    HttpRequest.BodyPublishers.ofString(
                                        objectMapper.writeValueAsString(mapOf("userId" to "user-$index")),
                                    ),
                                ).build()
                        val applyResponse = httpClient.send(applyRequest, HttpResponse.BodyHandlers.ofString())
                        statuses.add(applyResponse.statusCode())
                        applyResponse.statusCode()
                    }
                }

            val futures: List<Future<Int>> = tasks.map(executor::submit)
            futures.forEach { it.get(60, TimeUnit.SECONDS) }
        } finally {
            executor.shutdown()
            executor.awaitTermination(30, TimeUnit.SECONDS)
        }

        val successCount = statuses.count { it == HttpStatus.OK.value() }
        val conflictCount = statuses.count { it == HttpStatus.CONFLICT.value() }

        Assertions.assertThat(statuses).hasSize(32)
        Assertions.assertThat(successCount).isEqualTo(12)
        Assertions.assertThat(conflictCount).isEqualTo(20)

        val coupon = couponRepository.findByCodeNormalized("LOAD-TEST").orElseThrow()
        Assertions.assertThat(coupon.currentUsages).isEqualTo(12)
        Assertions.assertThat(couponRedemptionRepository.countByCouponId(coupon.id!!)).isEqualTo(12L)
    }

    @Test
    fun `should return validation error when creating coupon with invalid country`() {
        val request =
            request("/api/coupons")
                .header(HttpHeaders.ACCEPT, "application/json")
                .header(HttpHeaders.CONTENT_TYPE, "application/json")
                .POST(
                    HttpRequest.BodyPublishers.ofString(
                        objectMapper.writeValueAsString(
                            mapOf(
                                "code" to "INVALID-COUNTRY",
                                "maxUsages" to 3,
                                "country" to "POL",
                            ),
                        ),
                    ),
                ).build()

        val response = httpClient.send(request, HttpResponse.BodyHandlers.ofString())
        val body = objectMapper.readValue(response.body(), object : TypeReference<Map<String, Any>>() {})

        Assertions.assertThat(response.statusCode()).isEqualTo(HttpStatus.BAD_REQUEST.value())
        Assertions.assertThat(body["code"]).isEqualTo("VALIDATION_ERROR")
        Assertions.assertThat(body["message"].toString()).contains("country: country must be a 2-letter ISO code")
    }

    @Test
    fun `should return validation error when applying coupon with blank user id`() {
        val createRequest =
            request("/api/coupons")
                .header(HttpHeaders.ACCEPT, "application/json")
                .header(HttpHeaders.CONTENT_TYPE, "application/json")
                .POST(
                    HttpRequest.BodyPublishers.ofString(
                        objectMapper.writeValueAsString(
                            mapOf(
                                "code" to "BLANK-USER",
                                "maxUsages" to 2,
                                "country" to "PL",
                            ),
                        ),
                    ),
                ).build()
        val createResponse = httpClient.send(createRequest, HttpResponse.BodyHandlers.ofString())
        Assertions.assertThat(createResponse.statusCode()).isEqualTo(HttpStatus.CREATED.value())

        val applyRequest =
            request("/api/coupons/BLANK-USER/apply")
                .header(HttpHeaders.ACCEPT, "application/json")
                .header(HttpHeaders.CONTENT_TYPE, "application/json")
                .header("X-Forwarded-For", "83.24.12.1")
                .POST(HttpRequest.BodyPublishers.ofString(objectMapper.writeValueAsString(mapOf("userId" to "   "))))
                .build()

        val applyResponse = httpClient.send(applyRequest, HttpResponse.BodyHandlers.ofString())
        val applyBody = objectMapper.readValue(applyResponse.body(), object : TypeReference<Map<String, Any>>() {})

        Assertions.assertThat(applyResponse.statusCode()).isEqualTo(HttpStatus.BAD_REQUEST.value())
        Assertions.assertThat(applyBody["code"]).isEqualTo("VALIDATION_ERROR")
        Assertions.assertThat(applyBody["message"].toString()).contains("userId")
    }
}
