package com.example.coupon.domain.coupon.view

import com.example.coupon.domain.model.CountryCode
import java.time.Instant

data class CouponView(
    val code: String,
    val createdAt: Instant,
    val maxUsages: Int,
    val currentUsages: Int,
    val country: CountryCode,
)
