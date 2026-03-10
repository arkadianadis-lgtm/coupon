package com.example.coupon.api.request

import jakarta.validation.constraints.Min
import jakarta.validation.constraints.NotBlank
import jakarta.validation.constraints.Pattern

data class CreateCouponRequest(
    @field:NotBlank
    val code: String,
    @field:Min(1)
    val maxUsages: Int,
    @field:Pattern(regexp = "^[A-Za-z]{2}$", message = "country must be a 2-letter ISO code")
    val country: String,
)
