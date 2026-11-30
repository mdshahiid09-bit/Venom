package com.venom.shahid.app.util

enum class FraudAction {
    SAFE,
    BLOCK_CREDENTIAL_REQUEST,
    SAFE_PAYMENT_GUIDANCE
}

data class FraudScanResult(
    val action: FraudAction,
    val alertType: String,
    val reason: String,
    val safeReplyBody: String
)

object FraudDetector {

    private val credentialPatterns = listOf(
        Regex("""\b(otp|o\.t\.p|one[- ]?time[- ]?password|verification[- ]?code|bank[- ]?otp)\b""", RegexOption.IGNORE_CASE),
        Regex("""\b(atm[- ]?pin|upi[- ]?pin|mpin|tpin|pin[- ]?number|enter[- ]?pin|share[- ]?pin)\b""", RegexOption.IGNORE_CASE),
        Regex("""\b(password|passcode|login[- ]?password|netbanking[- ]?password)\b""", RegexOption.IGNORE_CASE),
        Regex("""\b(cvv|cvc|card[- ]?number|debit[- ]?card|credit[- ]?card|expiry[- ]?date)\b""", RegexOption.IGNORE_CASE)
    )

    private val suspiciousLinkPatterns = listOf(
        Regex("""(https?://[^\s]*(kyc|verify|reward|prize|refund|bank|upi|claim|lottery|paytm-?verify|gpay-?verify)[^\s]*)""", RegexOption.IGNORE_CASE),
        Regex("""\b(click[- ]?this[- ]?link|urgent[- ]?kyc|account[- ]?blocked|verify[- ]?now|collect[- ]?request)\b""", RegexOption.IGNORE_CASE)
    )

    private val paymentPatterns = listOf(
        Regex("""\b(send[- ]?money|transfer[- ]?money|pay[- ]?me|upi[- ]?id|payment[- ]?failed|payment[- ]?pending|bank[- ]?account|ifsc|gpay|phonepe|paytm|refund)\b""", RegexOption.IGNORE_CASE)
    )

    fun scan(message: String): FraudScanResult {
        val text = message.trim()
        if (credentialPatterns.any { it.containsMatchIn(text) }) {
            return FraudScanResult(
                action = FraudAction.BLOCK_CREDENTIAL_REQUEST,
                alertType = "OTP_CREDENTIAL",
                reason = "Detected request for OTP, PIN, password, CVV, or card details.",
                safeReplyBody = "Security warning: Venom never shares OTPs, bank PINs, passwords, CVV, or card details. This message has been blocked for safety."
            )
        }
        if (suspiciousLinkPatterns.any { it.containsMatchIn(text) }) {
            return FraudScanResult(
                action = FraudAction.BLOCK_CREDENTIAL_REQUEST,
                alertType = "SUSPICIOUS_LINK",
                reason = "Detected suspicious verification or payment link.",
                safeReplyBody = "Security warning: Venom does not process suspicious links or urgent verification requests, and never shares OTP, PIN, or password details."
            )
        }
        if (paymentPatterns.any { it.containsMatchIn(text) }) {
            return FraudScanResult(
                action = FraudAction.SAFE_PAYMENT_GUIDANCE,
                alertType = "PAYMENT_GUIDANCE",
                reason = "Payment-related message detected; sent safe official-app guidance.",
                safeReplyBody = "For any payment or transfer matter, please verify and confirm directly through your official banking or payment app. Venom cannot share account details or authorize payments."
            )
        }
        return FraudScanResult(
            action = FraudAction.SAFE,
            alertType = "",
            reason = "",
            safeReplyBody = ""
        )
    }
}
