package com.example.coupon.shared

open class ApiException(
    message: String,
    val errorCode: String,
) : RuntimeException(message)

class CouponAlreadyExistsException(
    code: String,
) : ApiException(
        message = "Coupon with code '$code' already exists",
        errorCode = "COUPON_ALREADY_EXISTS",
    )

class CouponNotFoundException(
    code: String,
) : ApiException(
        message = "Coupon with code '$code' was not found",
        errorCode = "COUPON_NOT_FOUND",
    )

class CouponUsageLimitReachedException(
    code: String,
) : ApiException(
        message = "Coupon '$code' reached its maximum usage limit",
        errorCode = "COUPON_USAGE_LIMIT_REACHED",
    )

class CouponCountryMismatchException(
    expectedCountry: String,
    actualCountry: String,
) : ApiException(
        message = "Coupon is restricted to $expectedCountry but request was resolved to $actualCountry",
        errorCode = "COUPON_COUNTRY_MISMATCH",
    )

class CouponAlreadyRedeemedByUserException(
    code: String,
    userId: String,
) : ApiException(
        message = "User '$userId' has already redeemed coupon '$code'",
        errorCode = "COUPON_ALREADY_REDEEMED_BY_USER",
    )

class CountryResolutionException(
    ip: String,
) : ApiException(
        message = "Could not resolve country for IP '$ip'",
        errorCode = "COUNTRY_RESOLUTION_FAILED",
    )
