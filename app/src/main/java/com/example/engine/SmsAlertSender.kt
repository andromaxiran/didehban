package com.example.engine

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import android.telephony.SmsManager
import androidx.core.content.ContextCompat
import com.example.data.model.SmsStatus

data class SmsSendResult(
    val status: SmsStatus,
    val detailMessage: String
)

class SmsAlertSender(private val context: Context) {

    fun hasSmsPermission(): Boolean =
        ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.SEND_SMS
        ) == PackageManager.PERMISSION_GRANTED

    fun sendSms(recipientRaw: String, messageBody: String): SmsSendResult {
        val recipient = PersianUtils.normalizePhone(recipientRaw)
        if (recipient.isEmpty()) {
            return SmsSendResult(
                status = SmsStatus.NO_NUMBER,
                detailMessage = "شماره سرپرست در تنظیمات ثبت نشده است"
            )
        }
        if (!PersianUtils.isValidSupervisorPhone(recipient)) {
            return SmsSendResult(
                status = SmsStatus.FAILED,
                detailMessage = "فرمت شماره تلفن سرپرست معتبر نیست"
            )
        }
        if (!hasSmsPermission()) {
            return SmsSendResult(
                status = SmsStatus.NO_PERMISSION,
                detailMessage = "مجوز ارسال پیامک (SEND_SMS) داده نشده است"
            )
        }

        return try {
            val smsManager: SmsManager? = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                context.getSystemService(SmsManager::class.java)
            } else {
                @Suppress("DEPRECATION")
                SmsManager.getDefault()
            }
            if (smsManager == null) {
                return SmsSendResult(
                    status = SmsStatus.FAILED,
                    detailMessage = "سرویس سیم‌کارت در این دستگاه در دسترس نیست"
                )
            }
            val parts = smsManager.divideMessage(messageBody)
            if (parts.size > 1) {
                smsManager.sendMultipartTextMessage(recipient, null, parts, null, null)
            } else {
                smsManager.sendTextMessage(recipient, null, messageBody, null, null)
            }
            SmsSendResult(
                status = SmsStatus.SENT,
                detailMessage = "پیامک هشدار به سرپرست ارسال شد"
            )
        } catch (e: SecurityException) {
            SmsSendResult(
                status = SmsStatus.NO_PERMISSION,
                detailMessage = "دسترسی ارسال پیامک مسدود است"
            )
        } catch (e: Exception) {
            SmsSendResult(
                status = SmsStatus.FAILED,
                detailMessage = e.localizedMessage ?: "خطا در ارسال پیامک آفلاین"
            )
        }
    }
}
