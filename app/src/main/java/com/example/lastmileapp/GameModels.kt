package com.example.lastmileapp

import androidx.compose.ui.graphics.Color
import com.google.android.gms.maps.model.LatLng
import kotlin.math.roundToInt

const val DEBUG_MODE_ENABLED = true // 正式リリース時に false に変更
const val GACHA_COST = 100
const val GACHA_10_COST = GACHA_COST * 10
const val MAX_INTIMACY = 100
const val INTIMACY_POINTS_PER_LEVEL = 100
const val MAX_WEAPON_UPGRADE_LEVEL = 20
const val WEAPON_UPGRADE_ATK_PER_LEVEL = 5
const val SUGOROKU_STEPS_PER_DICE = 500
const val SUGOROKU_GOAL_POS = 20

// --- 交通データモデル ---
data class BikeStation(
    val id: String,
    val name: String,
    val lat: Double,
    val lon: Double,
    val bikesAvailable: Int,
    val distanceMeters: Float,
    val brand: String = "HELLO CYCLING"
)

data class BusStop(
    val id: String,
    val name: String,
    val operator: String,
    val lat: Double,
    val lon: Double,
    val distanceMeters: Float
)

data class TransportOption(
    val title: String,
    val subtitle: String,
    val estimate: String,
    val actionUrl: String
)

data class SavedRoute(
    val slot: Int,      // 0, 1, 2 (最大3件)
    val name: String,   // 例: 通勤、通学、自宅
    val lat: Double,
    val lon: Double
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
    val image: String = "",    // 任意: assets/images/ 内のファイル名（空なら <id>.png 等を自動検索）
    val isEx: Boolean = false,
    val creatorName: String = "",
    val implementedMonth: String = ""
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
    val companionIntimacy: Map<String, Int> = emptyMap(),
    val companionIntimacyPoints: Map<String, Int> = emptyMap(),
    val weaponDuplicates: Map<String, Int> = emptyMap(),
    val arenaWinStreak: Int = 0,
    val arenaBestWinStreak: Int = 0,
    val defeatedSecretBoss: Boolean = false,
    val hasAdSkipPass: Boolean = false,
    val sugorokuDice: Int = 1,
    val sugorokuPos: Int = 0,
    val sugorokuLaps: Int = 0,
    val selectedTitle: String? = null
) {
    private val levelInfo: Triple<Int, Int, Int>
        get() {
            var lv = 1
            var remaining = xp.coerceAtLeast(0)
            var required = 150
            while (remaining >= required) {
                remaining -= required
                lv++
                required = 150 + (lv - 1) * 100
            }
            return Triple(lv, remaining, required)
        }
    val level: Int get() = levelInfo.first
    val currentLevelXp: Int get() = levelInfo.second
    val nextLevelRequiredXp: Int get() = levelInfo.third
    val levelProgress: Float get() = (currentLevelXp.toFloat() / nextLevelRequiredXp.toFloat()).coerceIn(0f, 1f)

    fun intimacyOf(monsterId: String): Int = (companionIntimacy[monsterId] ?: 0).coerceIn(0, MAX_INTIMACY)
    fun intimacyPointsOf(monsterId: String): Int = (companionIntimacyPoints[monsterId] ?: 0).coerceIn(0, INTIMACY_POINTS_PER_LEVEL - 1)
    val currentCompanionIntimacy: Int get() = companionMonsterId?.let { intimacyOf(it) } ?: 0
    val currentCompanionIntimacyPoints: Int get() = companionMonsterId?.let { intimacyPointsOf(it) } ?: 0

    val companionMonster: BrainrotMonster? get() = (MasterData.brainrots + ALL_EX_MONSTERS).find { it.id == companionMonsterId }
    val companionHpBonus: Int get() = companionMonster?.let { if (it.skillType == "HP") companionSkillValue(it.rarity, "HP", currentCompanionIntimacy) else 0 } ?: 0
    val companionAtkBonus: Int get() = companionMonster?.let { if (it.skillType == "ATK") companionSkillValue(it.rarity, "ATK", currentCompanionIntimacy) else 0 } ?: 0
    val companionRegen: Int get() = companionMonster?.let { if (it.skillType == "REGEN") companionSkillValue(it.rarity, "REGEN", currentCompanionIntimacy) else 0 } ?: 0
    val companionCoinPercent: Int get() = companionMonster?.let { if (it.skillType == "COIN") companionSkillValue(it.rarity, "COIN", currentCompanionIntimacy) else 0 } ?: 0
    val companionXpPercent: Int get() = companionMonster?.let { if (it.skillType == "XP") companionSkillValue(it.rarity, "XP", currentCompanionIntimacy) else 0 } ?: 0

    val maxHp: Int get() = 80 + (level - 1) * 15 + companionHpBonus
    val baseAtk: Int get() = 12 + (level - 1) * 4
    fun weaponUpgradeLevelOf(weaponId: String): Int = (weaponUpgrades[weaponId] ?: 0).coerceIn(0, MAX_WEAPON_UPGRADE_LEVEL)
    fun weaponUpgradeAtkOf(weaponId: String): Int = weaponUpgradeLevelOf(weaponId) * WEAPON_UPGRADE_ATK_PER_LEVEL
    fun weaponDuplicateCountOf(weaponId: String): Int = (weaponDuplicates[weaponId] ?: 0).coerceAtLeast(0)

    val equippedWeapon: Weapon get() = MasterData.weapons.find { it.id == equippedWeaponId } ?: MasterData.defaultWeapon
    val equippedWeaponUpgradeLevel: Int get() = weaponUpgradeLevelOf(equippedWeaponId)
    val equippedWeaponUpgrade: Int get() = equippedWeaponUpgradeLevel * WEAPON_UPGRADE_ATK_PER_LEVEL
    val totalAtk: Int get() = baseAtk + equippedWeapon.atkBonus + equippedWeaponUpgrade + companionAtkBonus
    val arenaBasePower: Int get() {
        val comp = companionMonster ?: return 0
        return calcArenaBasePower(
            companionRarity = comp.rarity,
            trainerLevel = level,
            intimacy = currentCompanionIntimacy,
            weaponRarity = equippedWeapon.rarity,
            weaponUpgradeLevel = equippedWeaponUpgradeLevel
        )
    }
    val normalCaughtCount: Int get() = MasterData.brainrots.count { caughtMonsterIds.contains(it.id) }
    val exCaughtCount: Int get() = ALL_EX_MONSTERS.count { caughtMonsterIds.contains(it.id) }
    val dexCompletionPercent: Int get() {
        val total = MasterData.brainrots.size
        if (total <= 0) return 0
        return ((normalCaughtCount * 100.0) / total).toInt().coerceIn(0, 100)
    }
    val isDexComplete: Boolean get() = MasterData.brainrots.isNotEmpty() && normalCaughtCount >= MasterData.brainrots.size
    val unlockedTitles: List<String> get() = unlockedDexTitlesFor(normalCaughtCount, MasterData.brainrots.size, defeatedSecretBoss)
    val dexTitle: String get() = selectedTitle?.takeIf { it in unlockedTitles }
        ?: dexTitleFor(normalCaughtCount, MasterData.brainrots.size, defeatedSecretBoss)
}

// --- ユーティリティ ---
// 親密度MAX(100)のときに最終パラメータ(100%)、親密度0のときは40%からスタート
fun companionSkillValue(rarity: String, skillType: String, intimacy: Int = MAX_INTIMACY): Int {
    val maxVal = when (skillType) {
        "ATK" -> when (rarity) {
            "SSR" -> 45
            "EX"  -> 40
            "SR"  -> 25
            "R"   -> 12
            else  -> 5
        }
        "HP" -> when (rarity) {
            "SSR" -> 120
            "EX"  -> 105
            "SR"  -> 70
            "R"   -> 35
            else  -> 15
        }
        "COIN", "XP" -> when (rarity) {
            "SSR" -> 80
            "EX"  -> 70
            "SR"  -> 50
            "R"   -> 30
            else  -> 15
        }
        "REGEN" -> when (rarity) {
            "SSR" -> 42
            "EX"  -> 36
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
    "EX"  -> android.graphics.Color.parseColor("#EC4899")
    "SSR" -> android.graphics.Color.parseColor("#F59E0B")
    "SR"  -> android.graphics.Color.parseColor("#A855F7")
    "R"   -> android.graphics.Color.parseColor("#3B82F6")
    else  -> android.graphics.Color.parseColor("#10B981")
}

fun rarityColorCompose(rarity: String): Color = when (rarity) {
    "EX"  -> Color(0xFFDB2777)
    "SSR" -> Color(0xFFD97706)
    "SR"  -> Color(0xFF9333EA)
    "R"   -> Color(0xFF2563EB)
    else  -> Color(0xFF059669)
}

// 武器強化成功率（Lv.0->1は100%、レベルが上がるほど低下、レアリティが高いほど低確率、最低3%）
// SSRは Lv.9->10 以降ずっと 3%
fun weaponUpgradeSuccessRate(rarity: String, currentLevel: Int): Int {
    if (currentLevel <= 0) return 100
    if (currentLevel >= MAX_WEAPON_UPGRADE_LEVEL) return 0
    val dropPerLevel = when (rarity) {
        "SSR" -> 12.0
        "SR"  -> 9.0
        "R"   -> 7.0
        else  -> 5.5
    }
    return (100.0 - currentLevel * dropPerLevel).roundToInt().coerceAtLeast(3)
}

// 指定レベルに到達するために必要な累計XPを計算（デバッグモード用）
fun xpForLevel(targetLevel: Int): Int {
    val clamped = targetLevel.coerceIn(1, 99)
    var total = 0
    for (lv in 1 until clamped) {
        total += 150 + (lv - 1) * 100
    }
    return total
}

// --- お供対戦アリーナ（ステップ1: オフラインNPC対戦） ---
data class ArenaRival(
    val name: String,
    val trainerLevel: Int,
    val companion: BrainrotMonster,
    val intimacy: Int,
    val weapon: Weapon,
    val weaponUpgradeLevel: Int
) {
    val basePower: Int
        get() = calcArenaBasePower(
            companionRarity = companion.rarity,
            trainerLevel = trainerLevel,
            intimacy = intimacy,
            weaponRarity = weapon.rarity,
            weaponUpgradeLevel = weaponUpgradeLevel
        )
}

fun calcArenaBasePower(
    companionRarity: String,
    trainerLevel: Int,
    intimacy: Int,
    weaponRarity: String,
    weaponUpgradeLevel: Int
): Int {
    val compRankScore = when (companionRarity) {
        "SSR" -> 400
        "EX"  -> 360
        "SR"  -> 280
        "R"   -> 180
        else  -> 100
    }
    val weaponRankScore = when (weaponRarity) {
        "SSR" -> 320
        "SR"  -> 200
        "R"   -> 110
        else  -> 50
    }
    return compRankScore + (trainerLevel * 10) + (intimacy * 3) + weaponRankScore + (weaponUpgradeLevel * 15)
}

fun generateArenaRival(winStreak: Int): ArenaRival {
    val titles = listOf(
        "散歩マスター", "深夜のランナー", "カフェ常連", "チャリ暴走族",
        "都市伝説ハンター", "ガチャ廃人", "シックスセブン信者", "ジャングル探検家"
    )
    val allowedRarities = when {
        winStreak < 2 -> listOf("N", "R")
        winStreak < 5 -> listOf("R", "SR")
        winStreak < 9 -> listOf("SR", "SSR")
        else -> listOf("SSR")
    }
    val compPool = MasterData.brainrots.filter { it.rarity in allowedRarities }.ifEmpty { MasterData.brainrots }
    val weaponPool = MasterData.weapons.filter { it.rarity in allowedRarities }.ifEmpty { MasterData.weapons }

    val trainerLv = (1 + winStreak * 2 + (-1..2).random()).coerceIn(1, 50)
    val intimacy = (15 + winStreak * 10 + (-10..10).random()).coerceIn(0, MAX_INTIMACY)
    val weaponLv = (winStreak + (-1..2).random()).coerceIn(0, MAX_WEAPON_UPGRADE_LEVEL)

    return ArenaRival(
        name = "${titles.random()} Lv.$trainerLv",
        trainerLevel = trainerLv,
        companion = compPool.random(),
        intimacy = intimacy,
        weapon = weaponPool.random(),
        weaponUpgradeLevel = weaponLv
    )
}

// 解放済みの称号一覧を返す（称号変更メニュー用）
fun unlockedDexTitlesFor(caughtCount: Int, totalCount: Int, defeatedSecretBoss: Boolean = false): List<String> {
    val list = mutableListOf("🚶 散歩ビギナー")
    if (totalCount > 0) {
        val pct = (caughtCount * 100.0) / totalCount
        if (pct >= 10.0) list.add("👀 街角ウォッチャー")
        if (pct >= 25.0) list.add("🧭 ブレイン探検家")
        if (pct >= 50.0) list.add("🔥 ミームハンター")
        if (pct >= 75.0) list.add("⚡ 脳溶けマスター")
        if (pct >= 90.0) list.add("👑 ブレインロット賢者")
        if (caughtCount >= 67) list.add("✨ シックスセブン伝説")
        if (caughtCount >= 100) list.add("💯 センチュリー・ウォーカー")
        if (caughtCount >= 150) list.add("🌀 混沌の収集家")
        if (caughtCount >= 200) list.add("👁️ ブレインロットの深淵")
        if (caughtCount >= 300) list.add("🪐 ミーム銀河の支配者")
        if (caughtCount >= totalCount && totalCount > 67) list.add("👑 万象コンプリート")
    }
    if (defeatedSecretBoss) list.add("🌌 ブレインウォークの覇者")
    return list.distinct()
}

// 図鑑達成率・累計発見数・隠しボス撃破に応じた称号（将来の図鑑拡張にも対応）
fun dexTitleFor(caughtCount: Int, totalCount: Int, defeatedSecretBoss: Boolean = false): String {
    if (defeatedSecretBoss) return "🌌 ブレインウォークの覇者"
    if (totalCount <= 0) return "🚶 散歩ビギナー"
    if (caughtCount >= totalCount) {
        return if (totalCount > 67) "👑 万象コンプリート" else "✨ シックスセブン伝説"
    }
    if (caughtCount >= 300) return "🪐 ミーム銀河の支配者"
    if (caughtCount >= 200) return "👁️ ブレインロットの深淵"
    if (caughtCount >= 150) return "🌀 混沌の収集家"
    if (caughtCount >= 100) return "💯 センチュリー・ウォーカー"
    if (caughtCount >= 67)  return "✨ シックスセブン伝説"

    val pct = (caughtCount * 100.0) / totalCount
    return when {
        pct >= 90.0 -> "👑 ブレインロット賢者"
        pct >= 75.0 -> "⚡ 脳溶けマスター"
        pct >= 50.0 -> "🔥 ミームハンター"
        pct >= 25.0 -> "🧭 ブレイン探検家"
        pct >= 10.0 -> "👀 街角ウォッチャー"
        else        -> "🚶 散歩ビギナー"
    }
}

// 図鑑コンプリートで出現するオリジナル隠しボス
val SECRET_BOSS_MONSTER = BrainrotMonster(
    id = "boss_omega_brainwalker",
    no = 999,
    name = "オメガ・ブレインウォーカー",
    englishName = "Omega Brainwalker",
    habitat = "異次元",
    motif = "ラストワンマイルの終着点",
    spawnPlace = "図鑑コンプリート時のみ出現",
    description = "すべてのブレインロットを極めた者の前にだけ現れる、都市と電脳の狭間から生まれた究極のオリジナル・ブレインロット。圧倒的な体力と攻撃力を誇る。",
    emoji = "🌌",
    rarity = "EX",
    maxHp = 3500,
    atk = 110,
    rewardCoins = 1000,
    rewardXp = 0,
    skillType = "ATK",
    skillName = "次元の終着点"
)


// --- ユーザー参加イベント EXキャラ＆お散歩すごろく ---
val EX_EVENT_MONSTER = BrainrotMonster(
    id = "ex_ramen_express",
    no = 1,
    name = "ラーメン・エクスプレス",
    englishName = "Ramen Express",
    habitat = "イベント",
    motif = "終電 × 深夜ラーメン",
    spawnPlace = "お散歩すごろく ゴール報酬",
    description = "ユーザー参加型イベント第1弾のEXブレインロット。湯気を噴き上げながら終電後の線路を爆走する伝説の麺列車。",
    emoji = "🍜",
    rarity = "EX",
    maxHp = 480,
    atk = 38,
    rewardCoins = 120,
    rewardXp = 0,
    skillType = "XP",
    skillName = "深夜の特急チャージ",
    isEx = true,
    creatorName = "ユーザー考案イベント 第1弾",
    implementedMonth = "2026年12月"
)

val ALL_EX_MONSTERS: List<BrainrotMonster> = listOf(
    EX_EVENT_MONSTER
)

data class SugorokuTile(
    val index: Int,
    val emoji: String,
    val label: String,
    val type: String, // "START", "COIN", "XP", "POTION", "TABASCO", "STUN", "DICE", "FORWARD", "BACK", "GOAL"
    val value: Int = 0
)

val SUGOROKU_BOARD: List<SugorokuTile> = listOf(
    SugorokuTile(0,  "🏁", "START",   "START", 0),
    SugorokuTile(1,  "🪙", "+10",     "COIN", 10),
    SugorokuTile(2,  "✨", "+20XP",   "XP", 20),
    SugorokuTile(3,  "☕", "回復薬",   "POTION", 1),
    SugorokuTile(4,  "🚀", "+2マス",  "FORWARD", 2),
    SugorokuTile(5,  "🪙", "+20",     "COIN", 20),
    SugorokuTile(6,  "🌶️", "タバスコ", "TABASCO", 1),
    SugorokuTile(7,  "✨", "+30XP",   "XP", 30),
    SugorokuTile(8,  "🎲", "サイコロ", "DICE", 1),
    SugorokuTile(9,  "🪙", "+30",     "COIN", 30),
    SugorokuTile(10, "⚡", "スタン",   "STUN", 1),
    SugorokuTile(11, "✨", "+40XP",   "XP", 40),
    SugorokuTile(12, "🌀", "-1マス",  "BACK", 1),
    SugorokuTile(13, "🪙", "+40",     "COIN", 40),
    SugorokuTile(14, "🚀", "+2マス",  "FORWARD", 2),
    SugorokuTile(15, "☕", "回復薬",   "POTION", 1),
    SugorokuTile(16, "✨", "+50XP",   "XP", 50),
    SugorokuTile(17, "🎲", "サイコロ", "DICE", 1),
    SugorokuTile(18, "🪙", "+50",     "COIN", 50),
    SugorokuTile(19, "🌟", "GOAL!",   "GOAL", 0)
)


// --- 3ヶ月サイクル ユーザー参加型イベント（募集・投票・実装） ---
data class UserBrainrotIdea(
    val id: String,
    val seasonId: String,
    val name: String,
    val englishName: String,
    val habitat: String,       // "街" or "ジャングル"
    val motif: String,
    val description: String,
    val emoji: String,
    val suggestedRarity: String, // "SR", "SSR", "EX"
    val skillType: String,       // "ATK", "HP", "COIN", "XP", "REGEN"
    val skillName: String,
    val authorName: String,
    val votes: Int,
    val isUserSubmitted: Boolean = false
)

data class EventSeasonSchedule(
    val seasonId: String,
    val title: String,
    val phaseLabel: String,      // "募集＆投票受付中" / "最終投票期間" / "実装準備中"
    val periodText: String,
    val daysRemaining: Int,
    val implementTarget: String
)

fun currentUserEventSchedule(): EventSeasonSchedule {
    // 3ヶ月（1〜3月 / 4〜6月 / 7〜9月 / 10〜12月）サイクルを端末日付から自動判定
    val cal = java.util.Calendar.getInstance()
    val year = cal.get(java.util.Calendar.YEAR)
    val month = cal.get(java.util.Calendar.MONTH) + 1 // 1..12
    val quarter = (month - 1) / 3 + 1
    val startMonth = (quarter - 1) * 3 + 1
    val endMonth = quarter * 3
    val posInQuarter = (month - 1) % 3 // 0: 1ヶ月目(募集メイン), 1: 2ヶ月目(募集＆投票), 2: 3ヶ月目(最終決選投票)

    val endCal = java.util.Calendar.getInstance().apply {
        set(year, endMonth - 1, 1)
        set(java.util.Calendar.DAY_OF_MONTH, getActualMaximum(java.util.Calendar.DAY_OF_MONTH))
    }
    val diffMs = (endCal.timeInMillis - cal.timeInMillis).coerceAtLeast(0L)
    val remainDays = (diffMs / (1000L * 60L * 60L * 24L)).toInt() + 1

    val phase = when (posInQuarter) {
        0 -> "📝 アイデア募集＆先行投票"
        1 -> "🔥 アイデア募集＆中間投票"
        else -> "👑 最終決選投票フェーズ"
    }
    val nextQuarterMonth = if (endMonth == 12) 1 else endMonth + 1
    val nextYear = if (endMonth == 12) year + 1 else year

    return EventSeasonSchedule(
        seasonId = "${year}_Q${quarter}",
        title = "第${quarter + 1}弾 オリジナルブレインロット総選挙",
        phaseLabel = phase,
        periodText = "${year}年${startMonth}月〜${endMonth}月期",
        daysRemaining = remainDays,
        implementTarget = "${nextYear}年${nextQuarterMonth}月 すごろくEX報酬として実装予定"
    )
}

val DEFAULT_EVENT_CANDIDATE_IDEAS: List<UserBrainrotIdea> = listOf(
    UserBrainrotIdea(
        id = "idea_preset_1",
        seasonId = "GLOBAL",
        name = "タピオカ・サムライ",
        englishName = "Tapioca Samurai",
        habitat = "街",
        motif = "黒糖タピオカミルクティー × 武士",
        description = "極太ストローを刀のように腰に差したタピオカカップの侍。ブラックパールを弾丸のように飛ばして戦う。",
        emoji = "🧋",
        suggestedRarity = "EX",
        skillType = "COIN",
        skillName = "ブラックパール斬り",
        authorName = "シブヤ散歩勢",
        votes = 42
    ),
    UserBrainrotIdea(
        id = "idea_preset_2",
        seasonId = "GLOBAL",
        name = "メロンパン・カメレオン",
        englishName = "Melonpan Chameleon",
        habitat = "ジャングル",
        motif = "焼きたてメロンパン × カメレオン",
        description = "背中の甲羅がサクサクのクッキー生地になったカメレオン。甘い香りで周囲のブレインロットを引き寄せる。",
        emoji = "🍈",
        suggestedRarity = "EX",
        skillType = "XP",
        skillName = "サクふわカモフラージュ",
        authorName = "ベーカリー探検隊",
        votes = 37
    ),
    UserBrainrotIdea(
        id = "idea_preset_3",
        seasonId = "GLOBAL",
        name = "デンシャ・クロコダイル",
        englishName = "Densha Crocodile",
        habitat = "街",
        motif = "通勤電車 × 緑のワニ",
        description = "パンタグラフを背負って線路を疾走するワニ型特急。満員電車のラッシュパワーで敵を圧倒する。",
        emoji = "🚃",
        suggestedRarity = "EX",
        skillType = "ATK",
        skillName = "終電ラッシュ突進",
        authorName = "ラストワンマイル部",
        votes = 31
    ),
    UserBrainrotIdea(
        id = "idea_preset_4",
        seasonId = "GLOBAL",
        name = "オニギリ・ペンギン",
        englishName = "Onigiri Penguin",
        habitat = "ジャングル",
        motif = "海苔巻きおにぎり × ペンギン",
        description = "パリパリの海苔をタキシードのように着こなすおにぎりペンギン。梅干しパワーで毎ターン体力を回復する。",
        emoji = "🍙",
        suggestedRarity = "EX",
        skillType = "REGEN",
        skillName = "ウメボシ・ヒーリング",
        authorName = "おむすびウォーカー",
        votes = 28
    )
)
