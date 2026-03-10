package com.example.coupon.domain.coupon

import com.example.coupon.domain.coupon.command.ApplyCouponCommand
import com.example.coupon.domain.coupon.command.CreateCouponCommand
import com.example.coupon.domain.coupon.view.CouponRedemptionView
import com.example.coupon.domain.coupon.view.CouponView
import com.example.coupon.domain.geolocation.GeoLocationService
import com.example.coupon.domain.model.CountryCode
import com.example.coupon.repository.CouponRedemptionRepository
import com.example.coupon.repository.CouponRepository
import com.example.coupon.repository.model.Coupon
import com.example.coupon.repository.model.CouponRedemption
import com.example.coupon.repository.model.toView
import com.example.coupon.shared.CouponAlreadyExistsException
import com.example.coupon.shared.CouponAlreadyRedeemedByUserException
import com.example.coupon.shared.CouponCountryMismatchException
import com.example.coupon.shared.CouponNotFoundException
import com.example.coupon.shared.CouponUsageLimitReachedException
import com.example.coupon.shared.normalizeCouponCode
import com.example.coupon.shared.normalizeUserId
import org.springframework.dao.DataIntegrityViolationException
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional
import java.time.Clock
import java.time.Instant

@Service
class CouponService(
    private val couponRepository: CouponRepository,
    private val couponRedemptionRepository: CouponRedemptionRepository,
    private val geoLocationService: GeoLocationService,
    private val clock: Clock,
) {
    @Transactional
    fun createCoupon(command: CreateCouponCommand): CouponView {
        val normalizedCode = command.code.normalizeCouponCode()
        if (couponRepository.existsByCodeNormalized(normalizedCode)) {
            throw CouponAlreadyExistsException(command.code)
        }

        val coupon =
            couponRepository.save(
                Coupon(
                    code = command.code.trim(),
                    codeNormalized = normalizedCode,
                    createdAt = Instant.now(clock),
                    maxUsages = command.maxUsages,
                    currentUsages = 0,
                    country = command.country,
                ),
            )

        return coupon.toView()
    }

    @Transactional(readOnly = true)
    fun getCoupon(code: String): CouponView = findCouponOrThrow(code).toView()

    @Transactional
    fun applyCoupon(command: ApplyCouponCommand): CouponRedemptionView {
        val normalizedUserId = command.userId.normalizeUserId()
        val coupon = findCouponOrThrow(command.code)
        val couponId = requireCouponId(coupon)
        val resolvedCountry = validateCouponCountry(coupon, command.clientIp)
        val redemption = saveRedemption(coupon, normalizedUserId, command.clientIp, resolvedCountry)

        incrementUsageOrRollback(couponId, coupon.code, normalizedUserId)

        val couponAfterUpdate = findCouponOrThrow(command.code)

        return CouponRedemptionView(
            code = couponAfterUpdate.code,
            userId = redemption.userId,
            clientIp = redemption.clientIp,
            resolvedCountry = redemption.resolvedCountry,
            usedAt = redemption.redeemedAt,
            remainingUsages = couponAfterUpdate.maxUsages - couponAfterUpdate.currentUsages,
        )
    }

    private fun findCouponOrThrow(code: String): Coupon {
        val normalizedCode = code.normalizeCouponCode()
        return couponRepository
            .findByCodeNormalized(normalizedCode)
            .orElseThrow { CouponNotFoundException(code) }
    }

    private fun requireCouponId(coupon: Coupon): Long =
        coupon.id
            ?: throw IllegalStateException("Coupon identifier must be present for persisted entity")

    private fun validateCouponCountry(
        coupon: Coupon,
        clientIp: String,
    ): CountryCode {
        val resolvedCountry = geoLocationService.resolveCountry(clientIp)
        if (resolvedCountry != coupon.country) {
            throw CouponCountryMismatchException(coupon.country.name, resolvedCountry.name)
        }
        return resolvedCountry
    }

    private fun saveRedemption(
        coupon: Coupon,
        normalizedUserId: String,
        clientIp: String,
        resolvedCountry: CountryCode,
    ): CouponRedemption =
        try {
            couponRedemptionRepository.saveAndFlush(
                CouponRedemption(
                    coupon = coupon,
                    userId = normalizedUserId,
                    clientIp = clientIp,
                    resolvedCountry = resolvedCountry,
                    redeemedAt = Instant.now(clock),
                ),
            )
        } catch (_: DataIntegrityViolationException) {
            throw CouponAlreadyRedeemedByUserException(coupon.code, normalizedUserId)
        }

    private fun incrementUsageOrRollback(
        couponId: Long,
        couponCode: String,
        normalizedUserId: String,
    ) {
        val usageIncremented = couponRepository.incrementUsageIfAvailable(couponId) > 0
        if (usageIncremented) {
            return
        }

        couponRedemptionRepository.deleteByCouponIdAndUserId(couponId, normalizedUserId)
        throw CouponUsageLimitReachedException(couponCode)
    }
}
