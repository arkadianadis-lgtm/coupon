package com.example.coupon.api

import com.example.coupon.api.request.ApplyCouponRequest
import com.example.coupon.api.request.CreateCouponRequest
import com.example.coupon.domain.coupon.CouponService
import com.example.coupon.domain.coupon.command.ApplyCouponCommand
import com.example.coupon.domain.coupon.command.CreateCouponCommand
import com.example.coupon.domain.coupon.view.CouponRedemptionView
import com.example.coupon.domain.coupon.view.CouponView
import com.example.coupon.domain.model.CountryCode
import jakarta.servlet.http.HttpServletRequest
import jakarta.validation.Valid
import org.springframework.http.HttpStatus
import org.springframework.validation.annotation.Validated
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.PathVariable
import org.springframework.web.bind.annotation.PostMapping
import org.springframework.web.bind.annotation.RequestBody
import org.springframework.web.bind.annotation.RequestHeader
import org.springframework.web.bind.annotation.RequestMapping
import org.springframework.web.bind.annotation.ResponseStatus
import org.springframework.web.bind.annotation.RestController

@RestController
@RequestMapping("/api/coupons")
@Validated
class CouponController(
    private val couponService: CouponService,
) {
    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    fun createCoupon(
        @Valid @RequestBody request: CreateCouponRequest,
    ): CouponView =
        couponService.createCoupon(
            CreateCouponCommand(
                code = request.code,
                maxUsages = request.maxUsages,
                country = CountryCode.valueOf(request.country.uppercase()),
            ),
        )

    @GetMapping("/{code}")
    fun getCoupon(
        @PathVariable code: String,
    ): CouponView = couponService.getCoupon(code)

    @PostMapping("/{code}/apply")
    fun applyCoupon(
        @PathVariable code: String,
        @Valid @RequestBody request: ApplyCouponRequest,
        httpServletRequest: HttpServletRequest,
        @RequestHeader(name = "X-Forwarded-For", required = false) forwardedFor: String?,
    ): CouponRedemptionView {
        val clientIp =
            forwardedFor?.substringBefore(",")?.trim()?.takeIf { it.isNotBlank() }
                ?: httpServletRequest.remoteAddr

        return couponService.applyCoupon(
            ApplyCouponCommand(
                code = code,
                userId = request.userId,
                clientIp = clientIp,
            ),
        )
    }
}
