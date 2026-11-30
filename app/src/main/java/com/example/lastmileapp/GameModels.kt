package com.example.lastmileapp

import androidx.compose.ui.graphics.Color
import com.google.android.gms.maps.model.LatLng
import kotlin.math.roundToInt

const val DEBUG_MODE_ENABLED = true // 正式リリース時に false に変更
const val GACHA_COST = 100
const val MAX_INTIMACY = 100
const val MAX_WEAPON_UPGRADE_LEVEL = 20
const val WEAPON_UPGRADE_ATK_PER_LEVEL = 5

// --- 交通データモデル ---
data class BikeStation(
    val id: String,
    val name: String,
    val lat: Double,
    val lon: Double,
    val bikesAvailable: Int,
    val distanceMeters: Float
)

data class TransportOption(
    val title: String,
    val subtitle: String,
    val estimate: String,
    val actionUrl: String
)

// --- RPGゲームデータモデル ---
data class Weapon(
    val id: String,
    val name: String,
    val rarity: String, // N, R, SR, SSR
    val atkBonus: Int,
    val emoji: String,
    val desc: String
)

data class BrainrotMonster(
    val id: String,
    val no: Int,
    val name: String,
    val englishName: String,
    val habitat: String,       // "街" または "ジャングル"
    val motif: String,         // モチーフ
    val spawnPlace: String,    // 出現場所
    val description: String,   // 特徴・解説
    val emoji: String,         // マップ・図鑑用アイコン絵文字
    val rarity: String,        // N, R, SR, SSR
    val maxHp: Int,
    val atk: Int,
    val rewardCoins: Int,
    val rewardXp: Int,
    val skillType: String,     // "ATK", "HP", "COIN", "XP", "REGEN"
    val skillName: String,
    val image: String = ""     // 任意: assets/images/ 内のファイル名（空なら <id>.png 等を自動検索）
)

data class FieldSpawn(
    val spawnId: String,
    val monster: BrainrotMonster,
    val location: LatLng
)

data class CoinDrop(
    val dropId: String,
    val amount: Int,
    val location: LatLng
)

data class ShopItem(
    val id: String,
    val emoji: String,
    val name: String,
    val price: Int,
    val category: String, // "探索", "バトル", "育成"
    val desc: String
)

data class PlayerStats(
    val launchCount: Int,
    val totalDistanceMeters: Float,
    val totalSteps: Int,
    val xp: Int,
    val coins: Int,
    val equippedWeaponId: String,
    val ownedWeaponIds: Set<String>,
    val caughtMonsterIds: Set<String>,
    val nextUncaughtRadar: Boolean,
    val nextRareIncense: Boolean,
    val nextHabitatFilter: String?,
    val potionCount: Int,
    val tabascoCount: Int,
    val stunCount: Int,
    val weaponUpgrades: Map<String, Int>,
    val xpBoostBattlesLeft: Int,
    val skipCaughtBattle: Boolean,
    val companionMonsterId: String?,
    val companionIntimacy: Map<String, Int> = emptyMap()
) {
    private val levelInfo: Triple<Int, Int, Int>
        get() {
            var lv = 1
            var remaining = xp.coerceAtLeast(0)
            var required = 100
            while (remaining >= required) {
                remaining -= required
                lv++
                required = 100 + (lv - 1) * 50
            }
            return Triple(lv, remaining, required)
        }
    val level: Int get() = levelInfo.first
    val currentLevelXp: Int get() = levelInfo.second
    val nextLevelRequiredXp: Int get() = levelInfo.third
    val levelProgress: Float get() = (currentLevelXp.toFloat() / nextLevelRequiredXp.toFloat()).coerceIn(0f, 1f)

    fun intimacyOf(monsterId: String): Int = (companionIntimacy[monsterId] ?: 0).coerceIn(0, MAX_INTIMACY)
    val currentCompanionIntimacy: Int get() = companionMonsterId?.let { intimacyOf(it) } ?: 0

    val companionMonster: BrainrotMonster? get() = MasterData.brainrots.find { it.id == companionMonsterId }
    val companionHpBonus: Int get() = companionMonster?.let { if (it.skillType == "HP") companionSkillValue(it.rarity, "HP", currentCompanionIntimacy) else 0 } ?: 0
    val companionAtkBonus: Int get() = companionMonster?.let { if (it.skillType == "ATK") companionSkillValue(it.rarity, "ATK", currentCompanionIntimacy) else 0 } ?: 0
    val companionRegen: Int get() = companionMonster?.let { if (it.skillType == "REGEN") companionSkillValue(it.rarity, "REGEN", currentCompanionIntimacy) else 0 } ?: 0
    val companionCoinPercent: Int get() = companionMonster?.let { if (it.skillType == "COIN") companionSkillValue(it.rarity, "COIN", currentCompanionIntimacy) else 0 } ?: 0
    val companionXpPercent: Int get() = companionMonster?.let { if (it.skillType == "XP") companionSkillValue(it.rarity, "XP", currentCompanionIntimacy) else 0 } ?: 0

    val maxHp: Int get() = 80 + (level - 1) * 15 + companionHpBonus
    val baseAtk: Int get() = 12 + (level - 1) * 4
    fun weaponUpgradeLevelOf(weaponId: String): Int = (weaponUpgrades[weaponId] ?: 0).coerceIn(0, MAX_WEAPON_UPGRADE_LEVEL)
    fun weaponUpgradeAtkOf(weaponId: String): Int = weaponUpgradeLevelOf(weaponId) * WEAPON_UPGRADE_ATK_PER_LEVEL

    val equippedWeapon: Weapon get() = MasterData.weapons.find { it.id == equippedWeaponId } ?: MasterData.defaultWeapon
    val equippedWeaponUpgradeLevel: Int get() = weaponUpgradeLevelOf(equippedWeaponId)
    val equippedWeaponUpgrade: Int get() = equippedWeaponUpgradeLevel * WEAPON_UPGRADE_ATK_PER_LEVEL
    val totalAtk: Int get() = baseAtk + equippedWeapon.atkBonus + equippedWeaponUpgrade + companionAtkBonus
}

// --- ユーティリティ ---
// 親密度MAX(100)のときに最終パラメータ(100%)、親密度0のときは40%からスタート
fun companionSkillValue(rarity: String, skillType: String, intimacy: Int = MAX_INTIMACY): Int {
    val maxVal = when (skillType) {
        "ATK" -> when (rarity) {
            "SSR" -> 45
            "SR"  -> 25
            "R"   -> 12
            else  -> 5
        }
        "HP" -> when (rarity) {
            "SSR" -> 120
            "SR"  -> 70
            "R"   -> 35
            else  -> 15
        }
        "COIN", "XP" -> when (rarity) {
            "SSR" -> 80
            "SR"  -> 50
            "R"   -> 30
            else  -> 15
        }
        "REGEN" -> when (rarity) {
            "SSR" -> 42
            "SR"  -> 24
            "R"   -> 12
            else  -> 5
        }
        else -> 0
    }
    if (maxVal <= 0) return 0
    val ratio = 0.4 + 0.6 * (intimacy.coerceIn(0, MAX_INTIMACY) / MAX_INTIMACY.toDouble())
    return (maxVal * ratio).roundToInt().coerceAtLeast(1)
}

fun companionSkillDesc(m: BrainrotMonster, intimacy: Int = MAX_INTIMACY): String {
    val v = companionSkillValue(m.rarity, m.skillType, intimacy)
    return when (m.skillType) {
        "ATK"   -> "攻撃力 +$v"
        "HP"    -> "最大HP +$v"
        "COIN"  -> "バトル報酬コイン +${v}%"
        "XP"    -> "移動・歩数XP +${v}%"
        "REGEN" -> "毎ターンHP +$v 回復"
        else    -> ""
    }
}

fun rarityColorInt(rarity: String): Int = when (rarity) {
    "SSR" -> android.graphics.Color.parseColor("#F59E0B")
    "SR"  -> android.graphics.Color.parseColor("#A855F7")
    "R"   -> android.graphics.Color.parseColor("#3B82F6")
    else  -> android.graphics.Color.parseColor("#10B981")
}

fun rarityColorCompose(rarity: String): Color = when (rarity) {
    "SSR" -> Color(0xFFD97706)
    "SR"  -> Color(0xFF9333EA)
    "R"   -> Color(0xFF2563EB)
    else  -> Color(0xFF059669)
}

// 武器強化成功率（Lv.0->1は100%、レベルが上がるほど低下、レアリティが高いほど低確率、最低5%）
// SSRは Lv.10->11 で 5%、以降ずっと 5%
fun weaponUpgradeSuccessRate(rarity: String, currentLevel: Int): Int {
    if (currentLevel <= 0) return 100
    if (currentLevel >= MAX_WEAPON_UPGRADE_LEVEL) return 0
    val dropPerLevel = when (rarity) {
        "SSR" -> 9.5
        "SR"  -> 7.0
        "R"   -> 5.5
        else  -> 4.5
    }
    return (100.0 - currentLevel * dropPerLevel).roundToInt().coerceAtLeast(5)
}

// 指定レベルに到達するために必要な累計XPを計算（デバッグモード用）
fun xpForLevel(targetLevel: Int): Int {
    val clamped = targetLevel.coerceIn(1, 99)
    var total = 0
    for (lv in 1 until clamped) {
        total += 100 + (lv - 1) * 50
    }
    return total
}
