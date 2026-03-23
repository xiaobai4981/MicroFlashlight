package com.leyou.microflashlight.ads

import android.app.Activity
import android.content.Context
import android.util.Log
import android.app.AlertDialog
import com.google.android.gms.ads.AdError
import com.google.android.gms.ads.AdRequest
import com.google.android.gms.ads.FullScreenContentCallback
import com.google.android.gms.ads.LoadAdError
import com.google.android.gms.ads.MobileAds
import com.google.android.gms.ads.OnUserEarnedRewardListener
import com.google.android.gms.ads.initialization.AdapterStatus
import com.google.android.gms.ads.interstitial.InterstitialAd
import com.google.android.gms.ads.interstitial.InterstitialAdLoadCallback
import com.google.android.gms.ads.rewarded.RewardedAd
import com.google.android.gms.ads.rewarded.RewardedAdLoadCallback

object AdManager {
    private const val TAG = "AdMobManager"

    private var appContext: Context? = null
    private var initialized = false

    private var interstitialAd: InterstitialAd? = null
    private var rewardedAd: RewardedAd? = null

    /** 在 Application.onCreate() 或首个 Activity.onCreate() 调用一次 */
    fun init(context: Context) {
        if (initialized) return
        appContext = context.applicationContext

        Thread {
            MobileAds.initialize(appContext!!) { status ->
                for ((_, adapterStatus) in status.adapterStatusMap) {
                    if (adapterStatus.initializationState == AdapterStatus.State.READY) {
                        loadInterstitialAd()
                        loadRewardedAd()
                    }
                }
                initialized = true
            }
        }.start()
    }

    // ================== 插屏 ==================

    fun loadInterstitialAd() {
        val context = appContext ?: return

        InterstitialAd.load(
            context,
            AdUnitId.INTERSTITIAL_ADUNITID,
            AdRequest.Builder().build(),
            object : InterstitialAdLoadCallback() {
                override fun onAdLoaded(ad: InterstitialAd) {
                    interstitialAd = ad
                }

                override fun onAdFailedToLoad(error: LoadAdError) {
                    Log.d(TAG, "Interstitial load fail: ${error.message}")
                    interstitialAd = null
                }
            }
        )
    }

    /** 仅在可用时展示；不可用则仅执行 afterAdClosed（不触发加载） */
    fun showInterstitialAd(
        activity: Activity,
        afterAdClosed: (() -> Unit)? = null
    ) {
        val ad = interstitialAd
        if (ad == null) {
            activity.runOnUiThread {
                afterAdClosed?.invoke()
            }
            return
        }

        ad.fullScreenContentCallback = object : FullScreenContentCallback() {
            override fun onAdDismissedFullScreenContent() {
                interstitialAd = null
                loadInterstitialAd()
                activity.runOnUiThread {
                    afterAdClosed?.invoke()
                }
            }

            override fun onAdFailedToShowFullScreenContent(adError: AdError) {
                interstitialAd = null
                loadInterstitialAd()
                activity.runOnUiThread {
                    afterAdClosed?.invoke()
                }
            }
        }

        activity.runOnUiThread {
            ad.show(activity)
        }
    }

    fun isInterstitialReady(): Boolean = interstitialAd != null

    // ================== 激励 ==================

    fun loadRewardedAd() {
        val context = appContext ?: return

        RewardedAd.load(
            context,
            AdUnitId.REWARDVIDEO_ADUNITID,
            AdRequest.Builder().build(),
            object : RewardedAdLoadCallback() {
                override fun onAdLoaded(ad: RewardedAd) {
                    rewardedAd = ad
                }

                override fun onAdFailedToLoad(error: LoadAdError) {
                    Log.d(TAG, "Rewarded load fail: ${error.message}")
                    rewardedAd = null
                }
            }
        )
    }

    /** 仅在可用时展示；不可用则仅执行 afterAdClosed（不触发加载） */
    fun showRewardedAd(
        activity: Activity,
        rewardListener: OnUserEarnedRewardListener? = null,
        afterAdClosed: (() -> Unit)? = null
    ) {
        val ad = rewardedAd
        if (ad == null) {
            activity.runOnUiThread {
                afterAdClosed?.invoke()
            }
            return
        }

        ad.fullScreenContentCallback = object : FullScreenContentCallback() {
            override fun onAdDismissedFullScreenContent() {
                rewardedAd = null
                loadRewardedAd()
                activity.runOnUiThread {
                    afterAdClosed?.invoke()
                }
            }

            override fun onAdFailedToShowFullScreenContent(adError: AdError) {
                rewardedAd = null
                loadRewardedAd()
                activity.runOnUiThread {
                    afterAdClosed?.invoke()
                }
            }
        }

        activity.runOnUiThread {
            ad.show(activity) { reward ->
                rewardListener?.onUserEarnedReward(reward)
            }
        }
    }

    fun isRewardedReady(): Boolean = rewardedAd != null

    // ================== 概率触发 ==================

    /** 简洁版：50% 触发；激励40% / 插屏60% */
    fun maybeShowAd(activity: Activity) {
        if (Math.random() < 0.5) {
            if (Math.random() < 0.4) {
                showRewardedAdConfirmDialog(activity)
            } else {
                showInterstitialAd(activity)
            }
        }
    }

    /** 带回调：若未触发广告或广告不可用，则直接执行 afterAdClosed */
    fun maybeShowAd(
        activity: Activity,
        afterAdClosed: (() -> Unit)? = null
    ) {
        if (Math.random() < 0.3) {
            val pickRewarded = Math.random() < 0.4
            if (pickRewarded) {
                showRewardedAdConfirmDialog(activity, afterAdClosed = afterAdClosed)
            } else {
                showInterstitialAd(activity, afterAdClosed)
            }
        } else {
            activity.runOnUiThread {
                afterAdClosed?.invoke()
            }
        }
    }

    private fun showRewardedAdConfirmDialog(
        activity: Activity,
        afterAdClosed: (() -> Unit)? = null
    ) {
        if (rewardedAd == null) {
            Log.d(TAG, "RewardedAd not ready, skip dialog")
            activity.runOnUiThread {
                afterAdClosed?.invoke()
            }
            return
        }

        activity.runOnUiThread {
            AlertDialog.Builder(activity)
                .setTitle("WATCH AD TO SUPPORT US?")
                .setMessage("Would you?")
                .setCancelable(true)
                .setPositiveButton("YES") { dialog, _ ->
                    dialog.dismiss()
                    showRewardedAd(activity, afterAdClosed = afterAdClosed)
                }
                .setNegativeButton("NO") { dialog, _ ->
                    dialog.dismiss()
                    afterAdClosed?.invoke()
                }
                .show()
        }
    }
}