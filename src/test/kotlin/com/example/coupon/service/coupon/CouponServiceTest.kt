package com.example.coupon.service.coupon

import com.example.coupon.domain.coupon.CouponService
import com.example.coupon.domain.coupon.command.ApplyCouponCommand
import com.example.coupon.domain.coupon.command.CreateCouponCommand
import com.example.coupon.domain.geolocation.GeoLocationService
import com.example.coupon.domain.model.CountryCode
import com.example.coupon.repository.CouponRedemptionRepository
import com.example.coupon.repository.CouponRepository
import com.example.coupon.repository.model.Coupon
import com.example.coupon.repository.model.CouponRedemption
import com.example.coupon.shared.CountryResolutionException
import com.example.coupon.shared.CouponAlreadyExistsException
import com.example.coupon.shared.CouponAlreadyRedeemedByUserException
import com.example.coupon.shared.CouponCountryMismatchException
import com.example.coupon.shared.CouponNotFoundException
import com.example.coupon.shared.CouponUsageLimitReachedException
import org.assertj.core.api.Assertions.assertThat
import org.assertj.core.api.Assertions.assertThatThrownBy
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.extension.ExtendWith
import org.mockito.ArgumentCaptor
import org.mockito.Captor
import org.mockito.Mock
import org.mockito.junit.jupiter.MockitoExtension
import org.mockito.kotlin.any
import org.mockito.kotlin.never
import org.mockito.kotlin.times
import org.mockito.kotlin.verify
import org.mockito.kotlin.whenever
import org.springframework.dao.DataIntegrityViolationException
import java.time.Clock
import java.time.Instant
import java.time.ZoneOffset
import java.util.Optional

@ExtendWith(MockitoExtension::class)
class CouponServiceTest {
    @Mock
    private lateinit var couponRepository: CouponRepository

    @Mock
    private lateinit var couponRedemptionRepository: CouponRedemptionRepository

    @Mock
    private lateinit var geoLocationService: GeoLocationService

    @Captor
    private lateinit var couponCaptor: ArgumentCaptor<Coupon>

    @Captor
    private lateinit var couponRedemptionCaptor: ArgumentCaptor<CouponRedemption>

    private val fixedInstant = Instant.parse("2026-03-09T10:15:30Z")
    private val clock: Clock = Clock.fixed(fixedInstant, ZoneOffset.UTC)

    private lateinit var service: CouponService

    @BeforeEach
    fun setUp() {
        service = CouponService(couponRepository, couponRedemptionRepository, geoLocationService, clock)
    }

    @Test
    fun `should create coupon with normalized code and initial usages`() {
        val command =
            CreateCouponCommand(
                code = "  CODE25  ",
                maxUsages = 5,
                country = CountryCode.PL,
            )
        val savedCoupon =
            coupon(
                id = 1L,
                code = "CODE25",
                codeNormalized = "CODE25",
                createdAt = fixedInstant,
                maxUsages = 5,
                currentUsages = 0,
                country = CountryCode.PL,
            )

        whenever(couponRepository.existsByCodeNormalized("CODE25")).thenReturn(false)
        whenever(couponRepository.save(any())).thenReturn(savedCoupon)

        val result = service.createCoupon(command)

        verify(couponRepository).save(couponCaptor.capture())
        val capturedCoupon = couponCaptor.value
        assertThat(capturedCoupon.code).isEqualTo("CODE25")
        assertThat(capturedCoupon.codeNormalized).isEqualTo("CODE25")
        assertThat(capturedCoupon.createdAt).isEqualTo(fixedInstant)
        assertThat(capturedCoupon.maxUsages).isEqualTo(5)
        assertThat(capturedCoupon.currentUsages).isZero()
        assertThat(capturedCoupon.country).isEqualTo(CountryCode.PL)

        assertThat(result.code).isEqualTo("CODE25")
        assertThat(result.createdAt).isEqualTo(fixedInstant)
        assertThat(result.maxUsages).isEqualTo(5)
        assertThat(result.currentUsages).isZero()
        assertThat(result.country).isEqualTo(CountryCode.PL)
    }

    @Test
    fun `should reject creating coupon when normalized code already exists`() {
        val command =
            CreateCouponCommand(
                code = "  CODE25  ",
                maxUsages = 5,
                country = CountryCode.PL,
            )

        whenever(couponRepository.existsByCodeNormalized("CODE25")).thenReturn(true)

        assertThatThrownBy { service.createCoupon(command) }
            .isInstanceOf(CouponAlreadyExistsException::class.java)
            .hasMessage("Coupon with code '  CODE25  ' already exists")

        verify(couponRepository, never()).save(any())
    }

    @Test
    fun `should return coupon when fetching by normalized code`() {
        val storedCoupon =
            coupon(
                id = 10L,
                code = "CODE25",
                codeNormalized = "CODE25",
                createdAt = fixedInstant,
                maxUsages = 7,
                currentUsages = 2,
                country = CountryCode.DE,
            )

        whenever(couponRepository.findByCodeNormalized("CODE25")).thenReturn(Optional.of(storedCoupon))

        val result = service.getCoupon("  CODE25  ")

        assertThat(result.code).isEqualTo("CODE25")
        assertThat(result.createdAt).isEqualTo(fixedInstant)
        assertThat(result.maxUsages).isEqualTo(7)
        assertThat(result.currentUsages).isEqualTo(2)
        assertThat(result.country).isEqualTo(CountryCode.DE)
    }

    @Test
    fun `should throw when fetching missing coupon`() {
        whenever(couponRepository.findByCodeNormalized("MISSING")).thenReturn(Optional.empty())

        assertThatThrownBy { service.getCoupon(" missing ") }
            .isInstanceOf(CouponNotFoundException::class.java)
            .hasMessage("Coupon with code ' missing ' was not found")
    }

    @Test
    fun `should apply coupon and return redemption details`() {
        val storedCoupon =
            coupon(
                id = 15L,
                code = "CODE25",
                codeNormalized = "CODE25",
                createdAt = fixedInstant.minusSeconds(3600),
                maxUsages = 5,
                currentUsages = 2,
                country = CountryCode.PL,
            )
        val refreshedCoupon =
            coupon(
                id = 15L,
                code = "CODE25",
                codeNormalized = "CODE25",
                createdAt = fixedInstant.minusSeconds(3600),
                maxUsages = 5,
                currentUsages = 3,
                country = CountryCode.PL,
            )
        val savedRedemption =
            CouponRedemption(
                id = 99L,
                coupon = storedCoupon,
                userId = "user-1",
                clientIp = "127.0.0.1",
                resolvedCountry = CountryCode.PL,
                redeemedAt = fixedInstant,
            )

        whenever(couponRepository.findByCodeNormalized("CODE25"))
            .thenReturn(Optional.of(storedCoupon), Optional.of(refreshedCoupon))
        whenever(geoLocationService.resolveCountry("127.0.0.1")).thenReturn(CountryCode.PL)
        whenever(couponRedemptionRepository.saveAndFlush(any())).thenReturn(savedRedemption)
        whenever(couponRepository.incrementUsageIfAvailable(15L)).thenReturn(1)

        val result =
            service.applyCoupon(
                ApplyCouponCommand(
                    code = " CODE25 ",
                    userId = "  user-1  ",
                    clientIp = "127.0.0.1",
                ),
            )

        verify(couponRedemptionRepository).saveAndFlush(couponRedemptionCaptor.capture())
        val capturedRedemption = couponRedemptionCaptor.value
        assertThat(capturedRedemption.coupon).isSameAs(storedCoupon)
        assertThat(capturedRedemption.userId).isEqualTo("user-1")
        assertThat(capturedRedemption.clientIp).isEqualTo("127.0.0.1")
        assertThat(capturedRedemption.resolvedCountry).isEqualTo(CountryCode.PL)
        assertThat(capturedRedemption.redeemedAt).isEqualTo(fixedInstant)

        assertThat(result.code).isEqualTo("CODE25")
        assertThat(result.userId).isEqualTo("user-1")
        assertThat(result.clientIp).isEqualTo("127.0.0.1")
        assertThat(result.resolvedCountry).isEqualTo(CountryCode.PL)
        assertThat(result.usedAt).isEqualTo(fixedInstant)
        assertThat(result.remainingUsages).isEqualTo(2)

        verify(couponRepository, times(2)).findByCodeNormalized("CODE25")
        verify(couponRepository).incrementUsageIfAvailable(15L)
        verify(couponRedemptionRepository, never()).deleteByCouponIdAndUserId(any(), any())
    }

    @Test
    fun `should throw when applying missing coupon`() {
        whenever(couponRepository.findByCodeNormalized("CODE25")).thenReturn(Optional.empty())

        assertThatThrownBy {
            service.applyCoupon(
                ApplyCouponCommand(
                    code = " CODE25 ",
                    userId = "user-1",
                    clientIp = "127.0.0.1",
                ),
            )
        }.isInstanceOf(CouponNotFoundException::class.java)
            .hasMessage("Coupon with code ' CODE25 ' was not found")

        verify(geoLocationService, never()).resolveCountry(any())
        verify(couponRedemptionRepository, never()).saveAndFlush(any())
    }

    @Test
    fun `should throw when applying coupon without persisted identifier`() {
        val storedCoupon =
            coupon(
                id = null,
                code = "CODE25",
                codeNormalized = "CODE25",
                createdAt = fixedInstant,
                maxUsages = 5,
                currentUsages = 2,
                country = CountryCode.PL,
            )

        whenever(couponRepository.findByCodeNormalized("CODE25")).thenReturn(Optional.of(storedCoupon))

        assertThatThrownBy {
            service.applyCoupon(
                ApplyCouponCommand(
                    code = "CODE25",
                    userId = "user-1",
                    clientIp = "127.0.0.1",
                ),
            )
        }.isInstanceOf(IllegalStateException::class.java)
            .hasMessage("Coupon identifier must be present for persisted entity")

        verify(geoLocationService, never()).resolveCountry(any())
        verify(couponRedemptionRepository, never()).saveAndFlush(any())
    }

    @Test
    fun `should reject apply when resolved country does not match coupon country`() {
        val storedCoupon =
            coupon(
                id = 15L,
                code = "CODE25",
                codeNormalized = "CODE25",
                createdAt = fixedInstant,
                maxUsages = 5,
                currentUsages = 2,
                country = CountryCode.PL,
            )

        whenever(couponRepository.findByCodeNormalized("CODE25")).thenReturn(Optional.of(storedCoupon))
        whenever(geoLocationService.resolveCountry("127.0.0.1")).thenReturn(CountryCode.DE)

        assertThatThrownBy {
            service.applyCoupon(
                ApplyCouponCommand(
                    code = "CODE25",
                    userId = "user-1",
                    clientIp = "127.0.0.1",
                ),
            )
        }.isInstanceOf(CouponCountryMismatchException::class.java)
            .hasMessage("Coupon is restricted to PL but request was resolved to DE")

        verify(couponRedemptionRepository, never()).saveAndFlush(any())
        verify(couponRepository, never()).incrementUsageIfAvailable(any())
    }

    @Test
    fun `should translate duplicate redemption into domain exception`() {
        val storedCoupon =
            coupon(
                id = 15L,
                code = "CODE25",
                codeNormalized = "CODE25",
                createdAt = fixedInstant,
                maxUsages = 5,
                currentUsages = 2,
                country = CountryCode.PL,
            )

        whenever(couponRepository.findByCodeNormalized("CODE25")).thenReturn(Optional.of(storedCoupon))
        whenever(geoLocationService.resolveCountry("127.0.0.1")).thenReturn(CountryCode.PL)
        whenever(couponRedemptionRepository.saveAndFlush(any()))
            .thenThrow(DataIntegrityViolationException("duplicate"))

        assertThatThrownBy {
            service.applyCoupon(
                ApplyCouponCommand(
                    code = "CODE25",
                    userId = "  user-1  ",
                    clientIp = "127.0.0.1",
                ),
            )
        }.isInstanceOf(CouponAlreadyRedeemedByUserException::class.java)
            .hasMessage("User 'user-1' has already redeemed coupon 'CODE25'")

        verify(couponRepository, never()).incrementUsageIfAvailable(any())
        verify(couponRedemptionRepository, never()).deleteByCouponIdAndUserId(any(), any())
    }

    @Test
    fun `should rollback redemption when usage limit has been reached`() {
        val storedCoupon =
            coupon(
                id = 15L,
                code = "CODE25",
                codeNormalized = "CODE25",
                createdAt = fixedInstant,
                maxUsages = 5,
                currentUsages = 5,
                country = CountryCode.PL,
            )
        val savedRedemption =
            CouponRedemption(
                id = 99L,
                coupon = storedCoupon,
                userId = "user-1",
                clientIp = "127.0.0.1",
                resolvedCountry = CountryCode.PL,
                redeemedAt = fixedInstant,
            )

        whenever(couponRepository.findByCodeNormalized("CODE25")).thenReturn(Optional.of(storedCoupon))
        whenever(geoLocationService.resolveCountry("127.0.0.1")).thenReturn(CountryCode.PL)
        whenever(couponRedemptionRepository.saveAndFlush(any())).thenReturn(savedRedemption)
        whenever(couponRepository.incrementUsageIfAvailable(15L)).thenReturn(0)
        whenever(couponRedemptionRepository.deleteByCouponIdAndUserId(15L, "user-1")).thenReturn(1)

        assertThatThrownBy {
            service.applyCoupon(
                ApplyCouponCommand(
                    code = "CODE25",
                    userId = "user-1",
                    clientIp = "127.0.0.1",
                ),
            )
        }.isInstanceOf(CouponUsageLimitReachedException::class.java)
            .hasMessage("Coupon 'CODE25' reached its maximum usage limit")

        verify(couponRepository).incrementUsageIfAvailable(15L)
        verify(couponRedemptionRepository).deleteByCouponIdAndUserId(15L, "user-1")
    }

    @Test
    fun `should propagate geolocation resolution failure and stop apply flow`() {
        val storedCoupon =
            coupon(
                id = 15L,
                code = "CODE25",
                codeNormalized = "CODE25",
                createdAt = fixedInstant,
                maxUsages = 5,
                currentUsages = 2,
                country = CountryCode.PL,
            )

        whenever(couponRepository.findByCodeNormalized("CODE25")).thenReturn(Optional.of(storedCoupon))
        whenever(geoLocationService.resolveCountry("127.0.0.1"))
            .thenThrow(CountryResolutionException("127.0.0.1"))

        assertThatThrownBy {
            service.applyCoupon(
                ApplyCouponCommand(
                    code = "CODE25",
                    userId = "user-1",
                    clientIp = "127.0.0.1",
                ),
            )
        }.isInstanceOf(CountryResolutionException::class.java)
            .hasMessage("Could not resolve country for IP '127.0.0.1'")

        verify(couponRedemptionRepository, never()).saveAndFlush(any())
        verify(couponRepository, never()).incrementUsageIfAvailable(any())
    }

    private fun coupon(
        id: Long?,
        code: String,
        codeNormalized: String,
        createdAt: Instant,
        maxUsages: Int,
        currentUsages: Int,
        country: CountryCode,
    ) = Coupon(
        id = id,
        code = code,
        codeNormalized = codeNormalized,
        createdAt = createdAt,
        maxUsages = maxUsages,
        currentUsages = currentUsages,
        country = country,
    )
}
