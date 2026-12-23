package dev.zohaib.adkit

import android.app.Application
import android.content.Context
import com.google.android.gms.ads.AdRequest

// Android constructors kept from 1.x. They take a Context and an optional AdRequest builder.

private val defaultRequest: () -> AdRequest = { AdRequest.Builder().build() }

private fun loaderFor(context: Context, request: () -> AdRequest): AdLoader {
    AndroidContext.set(context)
    return AndroidAdLoader(context, request)
}

fun InterstitialKit(
    context: Context,
    unitId: String,
    cooldownMs: Long = 90_000L,
    request: () -> AdRequest = defaultRequest
): InterstitialKit = InterstitialKit(unitId, cooldownMs, loaderFor(context, request))

fun RewardedKit(
    context: Context,
    unitId: String,
    cooldownMs: Long = 0L,
    request: () -> AdRequest = defaultRequest
): RewardedKit = RewardedKit(unitId, cooldownMs, loaderFor(context, request))

fun RewardedInterstitialKit(
    context: Context,
    unitId: String,
    cooldownMs: Long = 90_000L,
    request: () -> AdRequest = defaultRequest
): RewardedInterstitialKit = RewardedInterstitialKit(unitId, cooldownMs, loaderFor(context, request))

fun AppOpenKit(
    application: Application,
    unitId: String,
    cooldownMs: Long = 60_000L,
    request: () -> AdRequest = defaultRequest,
    onOutcome: (Outcome) -> Unit = {}
): AppOpenKit = AppOpenKit(unitId, cooldownMs, loaderFor(application, request), onOutcome)
