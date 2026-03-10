package com.example.coupon.api.request

import jakarta.validation.constraints.NotBlank

data class ApplyCouponRequest(
    @field:NotBlank
    val userId: String,
)
