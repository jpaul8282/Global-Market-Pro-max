package com.example.util

import java.util.Locale

data class IbanValidationResult(
    val isValid: Boolean,
    val normalizedIban: String,
    val countryCode: String?,
    val expectedLength: Int?,
    val errorMessage: String? = null
)

data class BicValidationResult(
    val isValid: Boolean,
    val normalizedBic: String,
    val bankCode: String?,
    val countryCode: String?,
    val errorMessage: String? = null,
    val suggestedFix: String? = null
)

data class BankWireValidationResult(
    val isValid: Boolean,
    val holderError: String? = null,
    val bankNameError: String? = null,
    val ibanResult: IbanValidationResult,
    val bicResult: BicValidationResult
) {
    val firstErrorMessage: String?
        get() = bankNameError
            ?: holderError
            ?: ibanResult.errorMessage
            ?: bicResult.errorMessage

    val allErrors: List<String>
        get() = listOfNotNull(
            bankNameError,
            holderError,
            ibanResult.errorMessage,
            bicResult.errorMessage
        )
}

/**
 * Client-side ISO 13616 (IBAN + MOD-97-10) and ISO 9362 (SWIFT/BIC) validator
 * used before saving payout destinations or initiating Bank Wire / SEPA payouts.
 */
object IbanBicValidator {

    /**
     * Standard country-specific IBAN lengths (ISO 13616 registry).
     */
    val COUNTRY_IBAN_LENGTHS: Map<String, Int> = mapOf(
        "AD" to 24, "AE" to 23, "AL" to 28, "AT" to 20, "AZ" to 28,
        "BA" to 20, "BE" to 16, "BG" to 22, "BH" to 22, "BR" to 29,
        "BY" to 28, "CH" to 21, "CR" to 22, "CY" to 28, "CZ" to 24,
        "DE" to 22, "DK" to 18, "DO" to 28, "EE" to 20, "EG" to 29,
        "ES" to 24, "FI" to 18, "FO" to 18, "FR" to 27, "GB" to 22,
        "GE" to 22, "GI" to 23, "GL" to 18, "GR" to 27, "GT" to 28,
        "HR" to 21, "HU" to 28, "IE" to 22, "IL" to 23, "IQ" to 23,
        "IS" to 26, "IT" to 27, "JO" to 30, "KW" to 30, "KZ" to 20,
        "LB" to 28, "LC" to 32, "LI" to 21, "LT" to 20, "LU" to 20,
        "LV" to 21, "MC" to 27, "MD" to 24, "ME" to 22, "MK" to 19,
        "MR" to 27, "MT" to 31, "MU" to 30, "NL" to 18, "NO" to 15,
        "PK" to 24, "PL" to 28, "PS" to 29, "PT" to 25, "QA" to 29,
        "RO" to 24, "RS" to 22, "SA" to 24, "SE" to 24, "SI" to 19,
        "SK" to 24, "SM" to 27, "ST" to 25, "SV" to 28, "TL" to 23,
        "TN" to 24, "TR" to 26, "UA" to 29, "VA" to 22, "VG" to 24,
        "XK" to 20
    )

    private val BIC_REGEX = Regex("^[A-Z]{4}[A-Z]{2}[A-Z0-9]{2}([A-Z0-9]{3})?$")
    private val NL_IBAN_BBAN_REGEX = Regex("^[A-Z]{4}[0-9]{10}$")

    fun normalizeIban(raw: String): String =
        raw.replace(Regex("[\\s-]"), "").uppercase(Locale.US)

    fun normalizeBic(raw: String): String =
        raw.replace(Regex("\\s+"), "").uppercase(Locale.US)

    fun validateIban(rawIban: String): IbanValidationResult {
        val normalized = normalizeIban(rawIban)
        if (normalized.isEmpty()) {
            return IbanValidationResult(
                isValid = false,
                normalizedIban = normalized,
                countryCode = null,
                expectedLength = null,
                errorMessage = "IBAN is required"
            )
        }

        if (!normalized.all { it in 'A'..'Z' || it in '0'..'9' }) {
            return IbanValidationResult(
                isValid = false,
                normalizedIban = normalized,
                countryCode = null,
                expectedLength = null,
                errorMessage = "IBAN must contain only letters (A-Z) and digits (0-9)"
            )
        }

        if (normalized.length < 4 || !normalized.take(2).all { it in 'A'..'Z' } || !normalized.drop(2).take(2).all { it in '0'..'9' }) {
            return IbanValidationResult(
                isValid = false,
                normalizedIban = normalized,
                countryCode = normalized.take(2).takeIf { it.length == 2 && it.all { c -> c in 'A'..'Z' } },
                expectedLength = null,
                errorMessage = "IBAN must start with a 2-letter country code and 2 check digits (e.g., NL43...)"
            )
        }

        val countryCode = normalized.take(2)
        val expectedLength = COUNTRY_IBAN_LENGTHS[countryCode]
        if (expectedLength != null) {
            if (normalized.length != expectedLength) {
                return IbanValidationResult(
                    isValid = false,
                    normalizedIban = normalized,
                    countryCode = countryCode,
                    expectedLength = expectedLength,
                    errorMessage = "$countryCode IBAN must be exactly $expectedLength characters (found ${normalized.length})"
                )
            }
        } else if (normalized.length !in 15..34) {
            return IbanValidationResult(
                isValid = false,
                normalizedIban = normalized,
                countryCode = countryCode,
                expectedLength = null,
                errorMessage = "IBAN length must be 15-34 characters (found ${normalized.length})"
            )
        }

        // Country-specific structural validation for Netherlands (NL): 4-letter bank code + 10-digit account
        if (countryCode == "NL" && !NL_IBAN_BBAN_REGEX.matches(normalized.drop(4))) {
            return IbanValidationResult(
                isValid = false,
                normalizedIban = normalized,
                countryCode = countryCode,
                expectedLength = expectedLength,
                errorMessage = "NL IBAN must have 4 bank letters followed by 10 account digits after NLxx"
            )
        }

        val checkDigits = normalized.substring(2, 4)
        if (checkDigits == "00" || checkDigits == "01" || checkDigits == "99") {
            return IbanValidationResult(
                isValid = false,
                normalizedIban = normalized,
                countryCode = countryCode,
                expectedLength = expectedLength,
                errorMessage = "IBAN check digits '$checkDigits' are invalid"
            )
        }

        if (computeIbanMod97(normalized) != 1) {
            return IbanValidationResult(
                isValid = false,
                normalizedIban = normalized,
                countryCode = countryCode,
                expectedLength = expectedLength,
                errorMessage = "Invalid IBAN checksum (ISO 13616 MOD-97 check failed)"
            )
        }

        return IbanValidationResult(
            isValid = true,
            normalizedIban = normalized,
            countryCode = countryCode,
            expectedLength = expectedLength,
            errorMessage = null
        )
    }

    fun validateBic(rawBic: String, expectedCountryCode: String? = null): BicValidationResult {
        val normalized = normalizeBic(rawBic)
        if (normalized.isEmpty()) {
            return BicValidationResult(
                isValid = false,
                normalizedBic = normalized,
                bankCode = null,
                countryCode = null,
                errorMessage = "SWIFT/BIC code is required (8 or 11 characters)"
            )
        }

        if (!normalized.all { it in 'A'..'Z' || it in '0'..'9' }) {
            return BicValidationResult(
                isValid = false,
                normalizedBic = normalized,
                bankCode = null,
                countryCode = null,
                errorMessage = "SWIFT/BIC must contain only letters (A-Z) and digits (0-9)"
            )
        }

        val suggestedFix = suggestBicFix(normalized, expectedCountryCode)

        if (normalized.length != 8 && normalized.length != 11) {
            val hint = if (suggestedFix != null) " (suggested: $suggestedFix)" else ""
            return BicValidationResult(
                isValid = false,
                normalizedBic = normalized,
                bankCode = normalized.take(4).takeIf { it.length == 4 },
                countryCode = normalized.drop(4).take(2).takeIf { it.length == 2 },
                errorMessage = "SWIFT/BIC '$normalized' must be 8 or 11 characters per ISO 9362, found ${normalized.length}$hint",
                suggestedFix = suggestedFix
            )
        }

        if (!BIC_REGEX.matches(normalized)) {
            val bankPart = normalized.take(4)
            val countryPart = normalized.substring(4, 6)
            val detail = when {
                !bankPart.all { it in 'A'..'Z' } ->
                    "First 4 characters of SWIFT/BIC ('$bankPart') must be letters (bank code)"
                !countryPart.all { it in 'A'..'Z' } ->
                    "Characters 5-6 of SWIFT/BIC ('$countryPart') must be a 2-letter country code"
                else ->
                    "Invalid SWIFT/BIC format; expected 4 bank letters + 2 country letters + 2 location chars (+ optional 3 branch chars)"
            }
            return BicValidationResult(
                isValid = false,
                normalizedBic = normalized,
                bankCode = bankPart,
                countryCode = countryPart,
                errorMessage = detail,
                suggestedFix = suggestedFix
            )
        }

        val bankCode = normalized.substring(0, 4)
        val bicCountry = normalized.substring(4, 6)
        val cleanExpectedCountry = expectedCountryCode?.trim()?.uppercase(Locale.US)?.takeIf { it.length == 2 }
        if (cleanExpectedCountry != null && bicCountry != cleanExpectedCountry) {
            val countryHint = if (suggestedFix != null) " (suggested: $suggestedFix)" else ""
            return BicValidationResult(
                isValid = false,
                normalizedBic = normalized,
                bankCode = bankCode,
                countryCode = bicCountry,
                errorMessage = "BIC country '$bicCountry' does not match IBAN country '$cleanExpectedCountry'$countryHint",
                suggestedFix = suggestedFix
            )
        }

        return BicValidationResult(
            isValid = true,
            normalizedBic = normalized,
            bankCode = bankCode,
            countryCode = bicCountry,
            errorMessage = null,
            suggestedFix = null
        )
    }

    fun validateBankWireDetails(
        bankName: String,
        accountHolderName: String,
        ibanOrAccount: String,
        swiftBic: String
    ): BankWireValidationResult {
        val cleanBank = bankName.trim()
        val cleanHolder = accountHolderName.trim()
        val bankErr = if (cleanBank.isBlank()) "Bank name is required" else null
        val holderErr = when {
            cleanHolder.isBlank() -> "Beneficiary / account holder name is required"
            cleanHolder.length < 2 || cleanHolder.none { it.isLetter() } ->
                "Enter a valid beneficiary full name (at least 2 characters)"
            else -> null
        }
        val ibanResult = validateIban(ibanOrAccount)
        val bicResult = validateBic(swiftBic, expectedCountryCode = ibanResult.countryCode)

        return BankWireValidationResult(
            isValid = bankErr == null && holderErr == null && ibanResult.isValid && bicResult.isValid,
            holderError = holderErr,
            bankNameError = bankErr,
            ibanResult = ibanResult,
            bicResult = bicResult
        )
    }

    private fun computeIbanMod97(normalizedIban: String): Int {
        val rearranged = normalizedIban.drop(4) + normalizedIban.take(4)
        var remainder = 0
        for (ch in rearranged) {
            if (ch in '0'..'9') {
                remainder = (remainder * 10 + (ch - '0')) % 97
            } else if (ch in 'A'..'Z') {
                val numeric = ch - 'A' + 10
                remainder = (remainder * 10 + (numeric / 10)) % 97
                remainder = (remainder * 10 + (numeric % 10)) % 97
            }
        }
        return remainder
    }

    private fun suggestBicFix(normalizedBic: String, expectedCountryCode: String?): String? {
        if (normalizedBic == "INGBLA2XXX" || normalizedBic == "INGBL2A" || normalizedBic == "INGBLA2AXXX") {
            return if (normalizedBic.endsWith("XXX")) "INGBNL2AXXX" else "INGBNL2A"
        }
        if (expectedCountryCode == "NL" && normalizedBic.startsWith("INGB") && normalizedBic != "INGBNL2A" && normalizedBic != "INGBNL2AXXX") {
            return "INGBNL2AXXX"
        }
        return null
    }
}
