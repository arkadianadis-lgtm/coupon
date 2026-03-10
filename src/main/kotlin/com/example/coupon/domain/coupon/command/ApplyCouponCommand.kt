package com.example.coupon.domain.coupon.command

data class ApplyCouponCommand(
    val code: String,
    val userId: String,
    val clientIp: String,
)
