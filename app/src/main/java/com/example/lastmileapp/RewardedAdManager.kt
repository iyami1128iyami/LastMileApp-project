package com.example.lastmileapp

import android.app.Activity
import android.content.Context
import com.google.android.gms.ads.AdError
import com.google.android.gms.ads.AdRequest
import com.google.android.gms.ads.FullScreenContentCallback
import com.google.android.gms.ads.LoadAdError
import com.google.android.gms.ads.rewarded.RewardedAd
import com.google.android.gms.ads.rewarded.RewardedAdLoadCallback

object RewardedAdManager {
    // Google公式テスト用リワード広告ユニットID（正式リリース時にご自身のIDへ差し替え）
    private const val REWARDED_AD_UNIT_ID = "ca-app-pub-3940256099942544/5224354917"

    private var rewardedAd: RewardedAd? = null
    private var isLoading = false

    fun loadAd(context: Context) {
        if (rewardedAd != null || isLoading) return
        isLoading = true
        val adRequest = AdRequest.Builder().build()
        RewardedAd.load(
            context.applicationContext,
            REWARDED_AD_UNIT_ID,
            adRequest,
            object : RewardedAdLoadCallback() {
                override fun onAdLoaded(ad: RewardedAd) {
                    rewardedAd = ad
                    isLoading = false
                }

                override fun onAdFailedToLoad(loadAdError: LoadAdError) {
                    rewardedAd = null
                    isLoading = false
                }
            }
        )
    }

    fun showAd(
        activity: Activity?,
        onRewardEarned: () -> Unit,
        onUnavailable: (String) -> Unit
    ) {
        if (activity == null) {
            onUnavailable("広告の表示準備ができませんでした")
            return
        }
        val ad = rewardedAd
        if (ad == null) {
            loadAd(activity)
            onUnavailable("🎬 動画広告を読み込み中です。数秒後にもう一度お試しください")
            return
        }

        var earned = false
        ad.fullScreenContentCallback = object : FullScreenContentCallback() {
            override fun onAdDismissedFullScreenContent() {
                rewardedAd = null
                loadAd(activity)
                if (!earned) {
                    onUnavailable("動画の視聴が完了しなかったため再抽選は行われませんでした")
                }
            }

            override fun onAdFailedToShowFullScreenContent(adError: AdError) {
                rewardedAd = null
                loadAd(activity)
                onUnavailable("広告の再生に失敗しました。少し時間をおいてお試しください")
            }
        }

        ad.show(activity) {
            earned = true
            onRewardEarned()
        }
    }
}
