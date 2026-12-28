package com.example.browser

import android.webkit.CookieManager
import android.webkit.WebView
import androidx.webkit.Profile
import androidx.webkit.ProfileStore
import androidx.webkit.WebViewCompat
import androidx.webkit.WebViewFeature

/**
 * Real multi-profile isolation using androidx.webkit ProfileStore.
 * Never fakes separation: always checks WebViewFeature.MULTI_PROFILE at runtime.
 */
object ProfileManager {

    const val PRIVATE_PROFILE_NAME = "noir_private"
    const val DEFAULT_PROFILE_NAME = "Default"

    fun isMultiProfileSupported(): Boolean {
        return runCatching {
            WebViewFeature.isFeatureSupported(WebViewFeature.MULTI_PROFILE)
        }.getOrDefault(false)
    }

    fun profileNameForSpace(spaceId: String): String {
        return if (spaceId == "default" || spaceId.isBlank()) {
            DEFAULT_PROFILE_NAME
        } else {
            val sanitized = spaceId.replace(Regex("[^a-zA-Z0-9_-]"), "_").take(36)
            "noir_space_$sanitized"
        }
    }

    fun applyProfile(webView: WebView, spaceId: String, isPrivate: Boolean): Boolean {
        if (!isMultiProfileSupported()) return false
        return runCatching {
            val targetName = if (isPrivate) PRIVATE_PROFILE_NAME else profileNameForSpace(spaceId)
            val store = ProfileStore.getInstance()
            val profile = store.getOrCreateProfile(targetName)
            WebViewCompat.setProfile(webView, profile.name)
            true
        }.getOrDefault(false)
    }

    fun cookieManagerFor(spaceId: String, isPrivate: Boolean): CookieManager {
        if (isMultiProfileSupported()) {
            runCatching {
                val targetName = if (isPrivate) PRIVATE_PROFILE_NAME else profileNameForSpace(spaceId)
                val profile: Profile = ProfileStore.getInstance().getOrCreateProfile(targetName)
                return profile.cookieManager
            }
        }
        return CookieManager.getInstance()
    }

    fun flushAllProfiles() {
        runCatching { CookieManager.getInstance().flush() }
        if (!isMultiProfileSupported()) return
        runCatching {
            val store = ProfileStore.getInstance()
            store.allProfileNames.forEach { name ->
                runCatching { store.getProfile(name)?.cookieManager?.flush() }
            }
        }
    }

    fun clearPrivateProfileData() {
        if (!isMultiProfileSupported()) {
            // Do NOT wipe normal cookies when multi-profile is unavailable!
            return
        }
        runCatching {
            val store = ProfileStore.getInstance()
            val profile = store.getProfile(PRIVATE_PROFILE_NAME) ?: return
            profile.cookieManager.removeAllCookies(null)
            profile.cookieManager.removeSessionCookies(null)
            profile.cookieManager.flush()
            profile.webStorage.deleteAllData()
        }
    }

    fun deleteSpaceProfile(spaceId: String) {
        if (!isMultiProfileSupported()) return
        val name = profileNameForSpace(spaceId)
        if (name == DEFAULT_PROFILE_NAME) return
        runCatching {
            val store = ProfileStore.getInstance()
            store.getProfile(name)?.let { profile ->
                profile.cookieManager.removeAllCookies(null)
                profile.cookieManager.flush()
                profile.webStorage.deleteAllData()
            }
            store.deleteProfile(name)
        }
    }

    fun clearAllProfilesData() {
        if (!isMultiProfileSupported()) return
        runCatching {
            val store = ProfileStore.getInstance()
            store.allProfileNames.forEach { name ->
                runCatching {
                    store.getProfile(name)?.let { profile ->
                        profile.cookieManager.removeAllCookies(null)
                        profile.cookieManager.removeSessionCookies(null)
                        profile.cookieManager.flush()
                        profile.webStorage.deleteAllData()
                    }
                }
            }
        }
    }
}
