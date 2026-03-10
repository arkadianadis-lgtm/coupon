package com.example.coupon.repository

import com.example.coupon.repository.model.Coupon
import com.example.coupon.repository.model.CouponRedemption
import org.springframework.data.jpa.repository.JpaRepository
import org.springframework.data.jpa.repository.Modifying
import org.springframework.data.jpa.repository.Query
import org.springframework.data.repository.query.Param
import java.util.Optional

interface CouponRepository : JpaRepository<Coupon, Long> {
    fun existsByCodeNormalized(codeNormalized: String): Boolean

    fun findByCodeNormalized(codeNormalized: String): Optional<Coupon>

    @Modifying(clearAutomatically = true, flushAutomatically = true)
    @Query(
        """
        update Coupon c
        set c.currentUsages = c.currentUsages + 1
        where c.id = :couponId and c.currentUsages < c.maxUsages
        """,
    )
    fun incrementUsageIfAvailable(
        @Param("couponId") couponId: Long,
    ): Int
}

interface CouponRedemptionRepository : JpaRepository<CouponRedemption, Long> {
    fun countByCouponId(couponId: Long): Long

    fun deleteByCouponIdAndUserId(
        couponId: Long,
        userId: String,
    ): Long
}
