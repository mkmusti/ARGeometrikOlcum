package com.karaosman.argeometrikolcum.core.utils

import android.app.Activity
import com.google.ar.core.ArCoreApk
import com.google.ar.core.exceptions.UnavailableUserDeclinedInstallationException

object ArCoreAvailabilityHelper {

    fun checkAvailability(activity: Activity): String {
        val availability = ArCoreApk.getInstance().checkAvailability(activity)

        return when {
            availability.isSupported -> {
                "Bu cihaz ARCore destekli görünüyor."
            }
            availability == ArCoreApk.Availability.UNKNOWN_CHECKING -> {
                "ARCore uygunluğu kontrol ediliyor..."
            }
            else -> {
                "Bu cihaz ARCore desteklemiyor veya durum belirsiz."
            }
        }
    }

    fun requestArInstallIfNeeded(activity: Activity): String {
        return try {
            when (ArCoreApk.getInstance().requestInstall(activity, true)) {
                ArCoreApk.InstallStatus.INSTALLED -> {
                    "Google Play Services for AR hazır. Session oluşturulabilir."
                }
                ArCoreApk.InstallStatus.INSTALL_REQUESTED -> {
                    "AR servisi kurulumu/güncellemesi istendi. İşlem tamamlanınca ekrana geri dön."
                }
            }
        } catch (e: UnavailableUserDeclinedInstallationException) {
            "Kullanıcı AR servis kurulumunu reddetti."
        } catch (e: Exception) {
            "AR kurulum kontrolünde hata: ${e.message}"
        }
    }
}