package com.jiny.litephoto.data.ads

import android.app.Activity
import android.util.Log
import com.google.android.ump.ConsentDebugSettings
import com.google.android.ump.ConsentInformation
import com.google.android.ump.ConsentRequestParameters
import com.google.android.ump.UserMessagingPlatform
import com.jiny.litephoto.BuildConfig
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.util.concurrent.atomic.AtomicBoolean

/**
 * Gathers GDPR/IAB TCF consent through the UMP SDK before any ad is requested.
 * AdMob requires a certified CMP for users in the EEA and the UK; without it,
 * serving ads there is a policy violation.
 */
object ConsentManager {

    private const val TAG = "ConsentManager"

    private val adsInitialized = AtomicBoolean(false)
    private var consentInformation: ConsentInformation? = null

    /**
     * Whether a privacy options entry point has to be offered. Exposed as a flow
     * because consent resolves asynchronously — a one-shot read taken while the
     * Settings screen is being built would miss it.
     */
    private val _privacyOptionsRequired = MutableStateFlow(false)
    val privacyOptionsRequired: StateFlow<Boolean> = _privacyOptionsRequired.asStateFlow()

    /**
     * @param onAdsAllowed invoked once ads may be requested. Called at most once
     *   per process, on the main thread.
     */
    fun gatherConsent(activity: Activity, onAdsAllowed: () -> Unit) {
        val parameters = ConsentRequestParameters.Builder()
            .apply {
                if (BuildConfig.DEBUG) {
                    setConsentDebugSettings(
                        ConsentDebugSettings.Builder(activity)
                            .setDebugGeography(ConsentDebugSettings.DebugGeography.DEBUG_GEOGRAPHY_EEA)
                            .build()
                    )
                }
            }
            .setTagForUnderAgeOfConsent(false)
            .build()

        val information = UserMessagingPlatform.getConsentInformation(activity)
        consentInformation = information

        information.requestConsentInfoUpdate(
            activity,
            parameters,
            {
                UserMessagingPlatform.loadAndShowConsentFormIfRequired(activity) { formError ->
                    if (formError != null) {
                        Log.w(TAG, "Consent form error: ${formError.errorCode} ${formError.message}")
                    }
                    publishPrivacyOptionsRequirement(information)
                    if (information.canRequestAds()) initializeAdsOnce(activity, onAdsAllowed)
                }
            },
            { requestError ->
                Log.w(TAG, "Consent info update failed: ${requestError.errorCode} ${requestError.message}")
                // A network failure must not permanently disable ads for users who
                // already consented in a previous session.
                publishPrivacyOptionsRequirement(information)
                if (information.canRequestAds()) initializeAdsOnce(activity, onAdsAllowed)
            }
        )

        // Consent obtained in an earlier session is already on disk, so ads can
        // start loading without waiting for the round trip above.
        publishPrivacyOptionsRequirement(information)
        if (information.canRequestAds()) initializeAdsOnce(activity, onAdsAllowed)
    }

    private fun publishPrivacyOptionsRequirement(information: ConsentInformation) {
        _privacyOptionsRequired.value = information.privacyOptionsRequirementStatus ==
            ConsentInformation.PrivacyOptionsRequirementStatus.REQUIRED
    }

    /** Re-opens the consent form so the user can change their choice. */
    fun showPrivacyOptionsForm(activity: Activity) {
        UserMessagingPlatform.showPrivacyOptionsForm(activity) { formError ->
            if (formError != null) {
                Log.w(TAG, "Privacy options error: ${formError.errorCode} ${formError.message}")
            }
        }
    }

    private fun initializeAdsOnce(activity: Activity, onAdsAllowed: () -> Unit) {
        if (!adsInitialized.compareAndSet(false, true)) return
        AdmobManager.initialize(activity)
        onAdsAllowed()
    }
}
