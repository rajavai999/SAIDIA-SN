package com.example.core

enum class PasswordStrength(val labelBn: String, val score: Float) {
    EMPTY("", 0f),
    WEAK("দুর্বল পাসওয়ার্ড", 0.33f),
    MEDIUM("মাঝারি পাসওয়ার্ড", 0.66f),
    STRONG("শক্তিশালী পাসওয়ার্ড", 1.0f)
}

data class SignUpValidationResult(
    val isValid: Boolean,
    val firstNameError: String? = null,
    val lastNameError: String? = null,
    val emailError: String? = null,
    val phoneError: String? = null,
    val passwordError: String? = null,
    val confirmPasswordError: String? = null
)

data class CheckoutValidationResult(
    val isValid: Boolean,
    val customerNameError: String? = null,
    val phoneError: String? = null,
    val districtError: String? = null,
    val thanaError: String? = null,
    val fullAddressError: String? = null,
    val transactionIdError: String? = null
)

data class SellerAdminSignUpValidationResult(
    val isValid: Boolean,
    val adminNameError: String? = null,
    val emailError: String? = null,
    val phoneError: String? = null,
    val passwordError: String? = null,
    val confirmPasswordError: String? = null
)

object ValidationUtils {
    private val EMAIL_REGEX = Regex("^[A-Za-z0-9+_.-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,}$")
    private val BD_PHONE_REGEX = Regex("^01[3-9]\\d{8}$")
    private val TX_ID_REGEX = Regex("^[A-Za-z0-9_-]{4,40}$")

    fun normalizeBangladeshPhone(raw: String): String {
        val cleaned = raw.trim().replace(" ", "").replace("-", "")
        return when {
            cleaned.startsWith("+880") && cleaned.length == 14 -> "0" + cleaned.substring(4)
            cleaned.startsWith("880") && cleaned.length == 13 -> "0" + cleaned.substring(3)
            else -> cleaned
        }
    }

    fun isValidEmail(email: String): Boolean = EMAIL_REGEX.matches(email.trim())

    fun isValidBangladeshPhone(rawPhone: String): Boolean {
        val normalized = normalizeBangladeshPhone(rawPhone)
        return BD_PHONE_REGEX.matches(normalized)
    }

    fun evaluatePasswordStrength(password: String): PasswordStrength {
        if (password.isEmpty()) return PasswordStrength.EMPTY
        var points = 0
        if (password.length >= 8) points++
        if (password.any { it.isUpperCase() } && password.any { it.isLowerCase() }) points++
        if (password.any { it.isDigit() }) points++
        if (password.any { !it.isLetterOrDigit() }) points++
        return when {
            password.length < 6 || points <= 1 -> PasswordStrength.WEAK
            points <= 2 -> PasswordStrength.MEDIUM
            else -> PasswordStrength.STRONG
        }
    }

    fun validateSignUp(
        firstName: String,
        lastName: String,
        email: String,
        phone: String,
        password: String,
        confirmPassword: String
    ): SignUpValidationResult {
        val fnErr = if (firstName.trim().isEmpty()) "ফাস্ট নেম লিখুন।" else null
        val lnErr = if (lastName.trim().isEmpty()) "লাস্ট নেম লিখুন।" else null
        val emErr = when {
            email.trim().isEmpty() -> "ইমেইল / জিমেইল লিখুন।"
            !isValidEmail(email) -> "সঠিক ইমেইল ঠিকানা দিন।"
            else -> null
        }
        val phErr = when {
            phone.trim().isEmpty() -> "মোবাইল নাম্বার লিখুন।"
            !isValidBangladeshPhone(phone) -> "সঠিক বাংলাদেশি মোবাইল নাম্বার দিন (যেমন: 017XXXXXXXX)।"
            else -> null
        }
        val strength = evaluatePasswordStrength(password)
        val pwErr = when {
            password.isEmpty() -> "পাসওয়ার্ড লিখুন।"
            password.length < 8 -> "পাসওয়ার্ড কমপক্ষে ৮ অক্ষরের হতে হবে।"
            strength == PasswordStrength.WEAK -> "বড় হাতের অক্ষর, ছোট হাতের অক্ষর ও সংখ্যা ব্যবহার করুন।"
            else -> null
        }
        val cpwErr = when {
            confirmPassword.isEmpty() -> "কনফার্ম পাসওয়ার্ড লিখুন।"
            confirmPassword != password -> "পাসওয়ার্ড দুটি মিলছে না।"
            else -> null
        }
        val ok = listOf(fnErr, lnErr, emErr, phErr, pwErr, cpwErr).all { it == null }
        return SignUpValidationResult(ok, fnErr, lnErr, emErr, phErr, pwErr, cpwErr)
    }

    fun validateCheckout(
        customerName: String,
        phone: String,
        district: String,
        thana: String,
        fullAddress: String,
        paymentMethod: String,
        transactionId: String
    ): CheckoutValidationResult {
        val nameErr = when {
            customerName.trim().isEmpty() -> "আপনার নাম লিখুন।"
            customerName.trim().length > 80 -> "নাম সর্বোচ্চ ৮০ অক্ষরের হতে হবে।"
            else -> null
        }
        val phoneErr = when {
            phone.trim().isEmpty() -> "মোবাইল নাম্বার লিখুন।"
            !isValidBangladeshPhone(phone) -> "সঠিক বাংলাদেশি মোবাইল নাম্বার দিন (যেমন: 017XXXXXXXX)।"
            else -> null
        }
        val districtErr = when {
            district.trim().isEmpty() -> "জেলা লিখুন।"
            district.trim().length > 80 -> "জেলার নাম সঠিক নয়।"
            else -> null
        }
        val thanaErr = when {
            thana.trim().isEmpty() -> "থানা / উপজেলা লিখুন।"
            thana.trim().length > 80 -> "থানার নাম সঠিক নয়।"
            else -> null
        }
        val addrErr = when {
            fullAddress.trim().isEmpty() -> "সম্পূর্ণ ঠিকানা লিখুন।"
            fullAddress.trim().length < 3 -> "অনুগ্রহ করে বিস্তারিত ঠিকানা লিখুন।"
            fullAddress.trim().length > 300 -> "ঠিকানা সর্বোচ্চ ৩০০ অক্ষরের হতে হবে।"
            else -> null
        }
        val txErr = if (paymentMethod == "BKASH" || paymentMethod == "NAGAD") {
            val cleanTx = transactionId.trim()
            when {
                cleanTx.isEmpty() -> "Transaction ID (TxID) লিখুন।"
                !TX_ID_REGEX.matches(cleanTx) -> "সঠিক Transaction ID লিখুন (৪-৪০ অক্ষর)।"
                else -> null
            }
        } else null

        val ok = listOf(nameErr, phoneErr, districtErr, thanaErr, addrErr, txErr).all { it == null }
        return CheckoutValidationResult(ok, nameErr, phoneErr, districtErr, thanaErr, addrErr, txErr)
    }

    fun isInsideDhaka(district: String): Boolean {
        val normalized = district.trim().lowercase()
        return normalized.contains("dhaka") || normalized.contains("ঢাকা")
    }

    fun computeDeliveryCharge(
        district: String,
        insideDhakaCharge: Double,
        outsideDhakaCharge: Double,
        customDeliveryCharge: Double
    ): Double {
        if (customDeliveryCharge > 0.0) return customDeliveryCharge
        return if (isInsideDhaka(district)) insideDhakaCharge else outsideDhakaCharge
    }

    fun computeDiscountPercent(originalPrice: Double, discountPrice: Double): Long {
        if (originalPrice <= 0.0 || discountPrice >= originalPrice) return 0L
        return (((originalPrice - discountPrice) / originalPrice) * 100.0).toLong().coerceIn(0L, 99L)
    }

    fun verifyAdminPortalCode(inputCode: String): Boolean {
        val clean = inputCode.trim()
        if (clean.isEmpty()) return false
        return SecurityCrypto.constantTimeEquals(clean, "812921")
    }

    fun validateSellerAdminSignUp(
        adminName: String,
        email: String,
        phone: String,
        password: String,
        confirmPassword: String
    ): SellerAdminSignUpValidationResult {
        val cleanName = adminName.trim()
        val nameErr = when {
            cleanName.isEmpty() -> "অ্যাডমিন নাম লিখুন।"
            cleanName.length < 2 -> "অ্যাডমিন নাম কমপক্ষে ২ অক্ষরের হতে হবে।"
            cleanName.length > 80 -> "অ্যাডমিন নাম সর্বোচ্চ ৮০ অক্ষরের হতে হবে।"
            else -> null
        }
        val emailErr = when {
            email.trim().isEmpty() -> "ইমেইল ঠিকানা লিখুন।"
            !isValidEmail(email) -> "সঠিক ইমেইল ঠিকানা দিন।"
            else -> null
        }
        val phoneErr = when {
            phone.trim().isEmpty() -> "ফোন নাম্বার লিখুন।"
            !isValidBangladeshPhone(phone) -> "সঠিক বাংলাদেশি মোবাইল নাম্বার দিন (যেমন: 017XXXXXXXX)।"
            else -> null
        }
        val strength = evaluatePasswordStrength(password)
        val pwErr = when {
            password.isEmpty() -> "পাসওয়ার্ড লিখুন।"
            password.length < 8 -> "পাসওয়ার্ড কমপক্ষে ৮ অক্ষরের হতে হবে।"
            strength == PasswordStrength.WEAK -> "অক্ষর ও সংখ্যা বা বিশেষ চিহ্ন মিশিয়ে শক্তিশালী পাসওয়ার্ড দিন।"
            else -> null
        }
        val cpwErr = when {
            confirmPassword.isEmpty() -> "কনফার্ম পাসওয়ার্ড লিখুন।"
            confirmPassword != password -> "পাসওয়ার্ড দুটি মিলছে না।"
            else -> null
        }
        val ok = listOf(nameErr, emailErr, phoneErr, pwErr, cpwErr).all { it == null }
        return SellerAdminSignUpValidationResult(ok, nameErr, emailErr, phoneErr, pwErr, cpwErr)
    }

    fun isValidEmailOrBangladeshPhone(input: String): Boolean {
        val clean = input.trim()
        if (clean.isEmpty()) return false
        return if (clean.contains("@")) isValidEmail(clean) else isValidBangladeshPhone(clean)
    }
}
