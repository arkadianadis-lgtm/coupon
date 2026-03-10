package com.example.coupon.repository.model

import com.example.coupon.domain.model.CountryCode
import jakarta.persistence.Column
import jakarta.persistence.Entity
import jakarta.persistence.EnumType
import jakarta.persistence.Enumerated
import jakarta.persistence.FetchType
import jakarta.persistence.GeneratedValue
import jakarta.persistence.GenerationType
import jakarta.persistence.Id
import jakarta.persistence.Index
import jakarta.persistence.JoinColumn
import jakarta.persistence.ManyToOne
import jakarta.persistence.Table
import jakarta.persistence.UniqueConstraint
import java.time.Instant

@Entity
@Table(
    name = "coupon_redemptions",
    uniqueConstraints = [
        UniqueConstraint(name = "uk_coupon_redemption_coupon_user", columnNames = ["coupon_id", "user_id"]),
    ],
    indexes = [
        Index(name = "idx_coupon_redemption_coupon", columnList = "coupon_id"),
        Index(name = "idx_coupon_redemption_user", columnList = "user_id"),
    ],
)
class CouponRedemption(
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    val id: Long? = null,
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "coupon_id", nullable = false)
    val coupon: Coupon,
    @Column(name = "user_id", nullable = false, length = 128)
    val userId: String,
    @Column(name = "client_ip", nullable = false, length = 64)
    val clientIp: String,
    @Enumerated(EnumType.STRING)
    @Column(name = "resolved_country", nullable = false, length = 2)
    val resolvedCountry: CountryCode,
    @Column(name = "redeemed_at", nullable = false)
    val redeemedAt: Instant,
)
