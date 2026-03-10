package com.example.coupon.shared

import org.springframework.http.HttpStatus
import org.springframework.http.ResponseEntity
import org.springframework.web.bind.MethodArgumentNotValidException
import org.springframework.web.bind.annotation.ExceptionHandler
import org.springframework.web.bind.annotation.RestControllerAdvice
import java.time.Instant

@RestControllerAdvice
class ApiExceptionHandler {
    @ExceptionHandler(CouponAlreadyExistsException::class)
    fun handleAlreadyExists(exception: CouponAlreadyExistsException): ResponseEntity<ApiErrorResponse> =
        exception.toResponse(HttpStatus.CONFLICT)

    @ExceptionHandler(CouponNotFoundException::class)
    fun handleNotFound(exception: CouponNotFoundException): ResponseEntity<ApiErrorResponse> = exception.toResponse(HttpStatus.NOT_FOUND)

    @ExceptionHandler(CouponUsageLimitReachedException::class)
    fun handleUsageLimit(exception: CouponUsageLimitReachedException): ResponseEntity<ApiErrorResponse> =
        exception.toResponse(HttpStatus.CONFLICT)

    @ExceptionHandler(CouponCountryMismatchException::class)
    fun handleCountryMismatch(exception: CouponCountryMismatchException): ResponseEntity<ApiErrorResponse> =
        exception.toResponse(HttpStatus.FORBIDDEN)

    @ExceptionHandler(CouponAlreadyRedeemedByUserException::class)
    fun handleAlreadyRedeemed(exception: CouponAlreadyRedeemedByUserException): ResponseEntity<ApiErrorResponse> =
        exception.toResponse(HttpStatus.CONFLICT)

    @ExceptionHandler(CountryResolutionException::class)
    fun handleCountryResolution(exception: CountryResolutionException): ResponseEntity<ApiErrorResponse> =
        exception.toResponse(HttpStatus.BAD_GATEWAY)

    @ExceptionHandler(IllegalArgumentException::class)
    fun handleIllegalArgument(exception: IllegalArgumentException): ResponseEntity<ApiErrorResponse> =
        ResponseEntity.badRequest().body(
            ApiErrorResponse(
                timestamp = Instant.now(),
                status = HttpStatus.BAD_REQUEST.value(),
                error = HttpStatus.BAD_REQUEST.reasonPhrase,
                code = "BAD_REQUEST",
                message = exception.message ?: "Invalid request",
            ),
        )

    @ExceptionHandler(MethodArgumentNotValidException::class)
    fun handleValidation(exception: MethodArgumentNotValidException): ResponseEntity<ApiErrorResponse> {
        val message =
            exception.bindingResult.fieldErrors.joinToString("; ") {
                "${it.field}: ${it.defaultMessage ?: "invalid value"}"
            }
        return ResponseEntity.badRequest().body(
            ApiErrorResponse(
                timestamp = Instant.now(),
                status = HttpStatus.BAD_REQUEST.value(),
                error = HttpStatus.BAD_REQUEST.reasonPhrase,
                code = "VALIDATION_ERROR",
                message = message,
            ),
        )
    }

    private fun ApiException.toResponse(status: HttpStatus): ResponseEntity<ApiErrorResponse> =
        ResponseEntity.status(status).body(
            ApiErrorResponse(
                timestamp = Instant.now(),
                status = status.value(),
                error = status.reasonPhrase,
                code = errorCode,
                message = message ?: status.reasonPhrase,
            ),
        )
}

data class ApiErrorResponse(
    val timestamp: Instant,
    val status: Int,
    val error: String,
    val code: String,
    val message: String,
)
