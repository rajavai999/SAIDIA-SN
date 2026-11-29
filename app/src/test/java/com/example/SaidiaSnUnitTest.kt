package com.example

import com.example.core.PasswordStrength
import com.example.core.SecurityCrypto
import com.example.core.ValidationUtils
import com.example.data.model.OrderStatus
import com.example.data.model.PaymentMethod
import com.example.data.model.PaymentStatus
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class SaidiaSnUnitTest {

    @Test
    fun `bangladesh phone validation normalizes and rejects invalid numbers`() {
        assertEquals("01712345678", ValidationUtils.normalizeBangladeshPhone("+8801712345678"))
        assertEquals("01812345678", ValidationUtils.normalizeBangladeshPhone("8801812345678"))
        assertTrue(ValidationUtils.isValidBangladeshPhone("01912345678"))
        assertFalse(ValidationUtils.isValidBangladeshPhone("01112345678"))
        assertFalse(ValidationUtils.isValidBangladeshPhone("12345"))
    }

    @Test
    fun `signup validation enforces all 6 fields and password matching`() {
        val invalid = ValidationUtils.validateSignUp(
            firstName = "Rahim",
            lastName = "Uddin",
            email = "bad-email",
            phone = "01234",
            password = "weak",
            confirmPassword = "other"
        )
        assertFalse(invalid.isValid)
        assertTrue(invalid.emailError != null)
        assertTrue(invalid.phoneError != null)
        assertTrue(invalid.passwordError != null)
        assertTrue(invalid.confirmPasswordError != null)

        val valid = ValidationUtils.validateSignUp(
            firstName = "Rahim",
            lastName = "Uddin",
            email = "rahim@gmail.com",
            phone = "01712345678",
            password = "StrongPass@123",
            confirmPassword = "StrongPass@123"
        )
        assertTrue(valid.isValid)
        assertEquals(PasswordStrength.STRONG, ValidationUtils.evaluatePasswordStrength("StrongPass@123"))
    }

    @Test
    fun `pbkdf2 password hashing and constant time verification succeed only for matching password`() {
        val salt = SecurityCrypto.generateSaltBase64()
        val hash = SecurityCrypto.hashPasswordPbkdf2("Secret@2026", salt)
        assertTrue(SecurityCrypto.verifyPasswordPbkdf2("Secret@2026", salt, hash))
        assertFalse(SecurityCrypto.verifyPasswordPbkdf2("WrongPass", salt, hash))
    }

    @Test
    fun `checkout validation requires all 5 compulsory BD fields and TxID for bKash or Nagad`() {
        val missingAll = ValidationUtils.validateCheckout(
            customerName = "",
            phone = "0123",
            district = "",
            thana = "",
            fullAddress = "ab",
            paymentMethod = PaymentMethod.BKASH.code,
            transactionId = ""
        )
        assertFalse(missingAll.isValid)
        assertTrue(missingAll.customerNameError != null)
        assertTrue(missingAll.phoneError != null)
        assertTrue(missingAll.districtError != null)
        assertTrue(missingAll.thanaError != null)
        assertTrue(missingAll.fullAddressError != null)
        assertTrue(missingAll.transactionIdError != null)

        val validCod = ValidationUtils.validateCheckout(
            customerName = "রহিম উদ্দিন",
            phone = "+8801712345678",
            district = "ঢাকা",
            thana = "ধানমন্ডি",
            fullAddress = "বাড়ি ১২, রোড ২৭, ধানমন্ডি",
            paymentMethod = PaymentMethod.COD.code,
            transactionId = ""
        )
        assertTrue(validCod.isValid)

        val validBkash = ValidationUtils.validateCheckout(
            customerName = "করিম ইসলাম",
            phone = "01812345678",
            district = "চট্টগ্রাম",
            thana = "পাঁচলাইশ",
            fullAddress = "হোল্ডিং ৪৫, নাসিরাবাদ",
            paymentMethod = PaymentMethod.NAGAD.code,
            transactionId = "TRX998877"
        )
        assertTrue(validBkash.isValid)
    }

    @Test
    fun `delivery charge and discount percentage math handle Dhaka, Outside Dhaka, and Custom override`() {
        assertEquals(60.0, ValidationUtils.computeDeliveryCharge("ঢাকা", 60.0, 120.0, 0.0), 0.01)
        assertEquals(60.0, ValidationUtils.computeDeliveryCharge("Dhaka", 60.0, 120.0, 0.0), 0.01)
        assertEquals(120.0, ValidationUtils.computeDeliveryCharge("রাজশাহী", 60.0, 120.0, 0.0), 0.01)
        assertEquals(45.0, ValidationUtils.computeDeliveryCharge("রাজশাহী", 60.0, 120.0, 45.0), 0.01)

        assertEquals(25L, ValidationUtils.computeDiscountPercent(2000.0, 1500.0))
        assertEquals(0L, ValidationUtils.computeDiscountPercent(1000.0, 1200.0))
        assertEquals(OrderStatus.PENDING, OrderStatus.fromCode("UNKNOWN"))
        assertEquals(PaymentStatus.PENDING_VERIFICATION, PaymentStatus.fromCode("PENDING_VERIFICATION"))
    }

    @Test
    fun `admin portal security code accepts exact 812921 and rejects wrong or blank codes`() {
        assertTrue(ValidationUtils.verifyAdminPortalCode("812921"))
        assertTrue(ValidationUtils.verifyAdminPortalCode(" 812921 "))
        assertFalse(ValidationUtils.verifyAdminPortalCode(""))
        assertFalse(ValidationUtils.verifyAdminPortalCode("123456"))
        assertFalse(ValidationUtils.verifyAdminPortalCode("812920"))
    }

    @Test
    fun `seller admin signup validation enforces all 5 fields and email or phone login check`() {
        val invalid = ValidationUtils.validateSellerAdminSignUp(
            adminName = "A",
            email = "bad-email",
            phone = "0123",
            password = "weak",
            confirmPassword = "diff"
        )
        assertFalse(invalid.isValid)
        assertTrue(invalid.adminNameError != null)
        assertTrue(invalid.emailError != null)
        assertTrue(invalid.phoneError != null)
        assertTrue(invalid.passwordError != null)
        assertTrue(invalid.confirmPasswordError != null)

        val valid = ValidationUtils.validateSellerAdminSignUp(
            adminName = "Sadia Store Admin",
            email = "seller@saidiasn.com",
            phone = "+8801712345678",
            password = "SellerPass@2026",
            confirmPassword = "SellerPass@2026"
        )
        assertTrue(valid.isValid)

        assertTrue(ValidationUtils.isValidEmailOrBangladeshPhone("seller@saidiasn.com"))
        assertTrue(ValidationUtils.isValidEmailOrBangladeshPhone("01712345678"))
        assertTrue(ValidationUtils.isValidEmailOrBangladeshPhone("+8801812345678"))
        assertFalse(ValidationUtils.isValidEmailOrBangladeshPhone("invalid"))
        assertFalse(ValidationUtils.isValidEmailOrBangladeshPhone("01112345678"))
    }
}
