package com.example.coupon.repository.model

import com.example.coupon.domain.coupon.view.CouponView
import com.example.coupon.domain.model.CountryCode
import jakarta.persistence.Column
import jakarta.persistence.Entity
import jakarta.persistence.EnumType
import jakarta.persistence.Enumerated
import jakarta.persistence.GeneratedValue
import jakarta.persistence.GenerationType
import jakarta.persistence.Id
import jakarta.persistence.Index
import jakarta.persistence.Table
import jakarta.persistence.UniqueConstraint
import jakarta.persistence.Version
import java.time.Instant

@Entity
@Table(
    name = "coupons",
    uniqueConstraints = [
        UniqueConstraint(name = "uk_coupon_code_normalized", columnNames = ["code_normalized"]),
    ],
    indexes = [
        Index(name = "idx_coupon_code_normalized", columnList = "code_normalized"),
    ],
)
class Coupon(
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    val id: Long? = null,
    @Column(name = "code", nullable = false, length = 64)
    var code: String,
    @Column(name = "code_normalized", nullable = false, length = 64)
    var codeNormalized: String,
    @Column(name = "created_at", nullable = false)
    val createdAt: Instant,
    @Column(name = "max_usages", nullable = false)
    val maxUsages: Int,
    @Column(name = "current_usages", nullable = false)
    var currentUsages: Int = 0,
    @Enumerated(EnumType.STRING)
    @Column(name = "country", nullable = false, length = 2)
    val country: CountryCode,
    @Version
    var version: Long? = null,
)

fun Coupon.toView(): CouponView =
    CouponView(
        code = code,
        createdAt = createdAt,
        maxUsages = maxUsages,
        currentUsages = currentUsages,
        country = country,
    )
