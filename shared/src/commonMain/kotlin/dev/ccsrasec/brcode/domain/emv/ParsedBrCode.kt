package dev.ccsrasec.brcode.domain.emv

import dev.ccsrasec.brcode.domain.money.Money
import dev.ccsrasec.brcode.domain.pix.PixKeyType

enum class PointOfInitiation { REUSABLE, SINGLE_USE, NOT_INFORMED }

data class ParsedBrCode(
    val key: String,
    val keyType: PixKeyType?,
    val merchantName: String,
    val merchantCity: String,
    val amount: Money?,
    val txid: String?,
    val description: String?,
    val pointOfInitiation: PointOfInitiation,
    val crc: String,
    val fields: List<TlvField>,
)

enum class FieldProblem { EMPTY, TOO_LONG, UNEXPECTED_VALUE, BAD_FORMAT }

sealed interface BrCodeError {
    data object Empty : BrCodeError

    data class Malformed(
        val position: Int,
    ) : BrCodeError

    data object MissingCrc : BrCodeError

    data class CrcMismatch(
        val expected: String,
        val found: String,
    ) : BrCodeError

    data class DuplicateField(
        val id: String,
    ) : BrCodeError

    data class MissingField(
        val id: String,
    ) : BrCodeError

    data class InvalidField(
        val id: String,
        val problem: FieldProblem,
    ) : BrCodeError

    data object NotPix : BrCodeError

    data object DynamicCodeNotSupported : BrCodeError
}
