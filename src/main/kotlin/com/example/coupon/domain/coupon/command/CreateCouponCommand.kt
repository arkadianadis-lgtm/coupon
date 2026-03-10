package com.example.coupon.domain.coupon.command

import com.example.coupon.domain.model.CountryCode

data class CreateCouponCommand(
    val code: String,
    val maxUsages: Int,
    val country: CountryCode,
)
