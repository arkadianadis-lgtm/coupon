package com.example.coupon.shared

import java.util.Locale

fun String.normalizeCouponCode(): String = trim().uppercase(Locale.ROOT)

fun String.normalizeUserId(): String = trim()
