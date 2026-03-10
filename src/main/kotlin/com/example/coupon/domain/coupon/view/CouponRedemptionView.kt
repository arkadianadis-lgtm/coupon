package com.example.coupon.domain.coupon.view

import com.example.coupon.domain.model.CountryCode
import java.time.Instant

data class CouponRedemptionView(
    val code: String,
    val userId: String,
    val clientIp: String,
    val resolvedCountry: CountryCode,
    val usedAt: Instant,
    val remainingUsages: Int,
)
