package com.drgnmusc.dragonmusic

import android.media.MediaDrm
import java.util.UUID

object WidevineChecker {
    private val WIDEVINE_UUID = UUID(-0x121074568629b532L, -0x5c37d8232ae2de13L)

    fun checkAppleMusicDrmSupport(): String {
        return try {
            if (!MediaDrm.isCryptoSchemeSupported(WIDEVINE_UUID)) {
                return "Apple Music DRM Warning: Widevine DRM scheme not supported on this device."
            }
            val mediaDrm = MediaDrm(WIDEVINE_UUID)
            val securityLevel = mediaDrm.getPropertyString("securityLevel")
            val vendor = mediaDrm.getPropertyString("vendor")
            val version = mediaDrm.getPropertyString("version")
            mediaDrm.close()
            "Apple Music DRM Ready: Widevine $securityLevel ($vendor v$version)"
        } catch (e: Exception) {
            "Apple Music DRM Notice: Using direct preview/stream mode (${e.localizedMessage})"
        }
    }
}
