package com.example.lastmileapp

import android.content.Context
import com.google.android.gms.maps.model.LatLng
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.roundToInt
import kotlin.random.Random

class GameStorage(context: Context) {
    private val prefs = context.getSharedPreferences("brainwalk_rpg_prefs", Context.MODE_PRIVATE)

    fun loadStats(): PlayerStats {
        val ownedWeapons = prefs.getStringSet("owned_weapons", setOf("w_hand")) ?: setOf("w_hand")
        val caughtMonsters = prefs.getStringSet("caught_monsters", emptySet()) ?: emptySet()
        val upgrades = mutableMapOf<String, Int>()
        MasterData.weapons.forEach { w ->
            val lv = if (prefs.contains("upgrade_lv_${w.id}")) {
                prefs.getInt("upgrade_lv_${w.id}", 0)
            } else {
                prefs.getInt("upgrade_${w.id}", 0) / WEAPON_UPGRADE_ATK_PER_LEVEL
            }.coerceIn(0, MAX_WEAPON_UPGRADE_LEVEL)
            if (lv > 0) upgrades[w.id] = lv
        }
        val intimacyMap = mutableMapOf<String, Int>()
        val intimacyPtsMap = mutableMapOf<String, Int>()
        (MasterData.brainrots + ALL_EX_MONSTERS).forEach { m ->
            val v = prefs.getInt("intimacy_${m.id}", 0)
            if (v > 0) intimacyMap[m.id] = v.coerceAtMost(MAX_INTIMACY)
            val p = prefs.getInt("intimacy_pts_${m.id}", 0)
            if (p > 0) intimacyPtsMap[m.id] = p.coerceIn(0, INTIMACY_POINTS_PER_LEVEL - 1)
        }
        val duplicateMap = mutableMapOf<String, Int>()
        MasterData.weapons.forEach { w ->
            val d = prefs.getInt("dup_${w.id}", 0)
            if (d > 0) duplicateMap[w.id] = d
        }
        return PlayerStats(
            launchCount = prefs.getInt("launch_count", 0),
            totalDistanceMeters = prefs.getFloat("total_distance", 0f),
            totalSteps = prefs.getInt("total_steps", 0),
            xp = prefs.getInt("xp", 0),
            coins = prefs.getInt("coins", 50),
            equippedWeaponId = prefs.getString("equipped_weapon", "w_hand") ?: "w_hand",
            ownedWeaponIds = ownedWeapons,
            caughtMonsterIds = caughtMonsters,
            nextUncaughtRadar = prefs.getBoolean("next_uncaught_radar", false),
            nextRareIncense = prefs.getBoolean("next_rare_incense", false),
            nextHabitatFilter = prefs.getString("next_habitat_filter", null),
            potionCount = prefs.getInt("potion_count", 0),
            tabascoCount = prefs.getInt("tabasco_count", 0),
            stunCount = prefs.getInt("stun_count", 0),
            weaponUpgrades = upgrades,
            xpBoostBattlesLeft = prefs.getInt("xp_boost_battles_left", 0),
            skipCaughtBattle = prefs.getBoolean("skip_caught_battle", false),
            companionMonsterId = prefs.getString("companion_monster_id", null),
            companionIntimacy = intimacyMap,
            companionIntimacyPoints = intimacyPtsMap,
            weaponDuplicates = duplicateMap,
            arenaWinStreak = prefs.getInt("arena_win_streak", 0),
            arenaBestWinStreak = prefs.getInt("arena_best_win_streak", 0),
            defeatedSecretBoss = prefs.getBoolean("defeated_secret_boss", false),
            hasAdSkipPass = prefs.getBoolean("has_ad_skip_pass", false),
            sugorokuDice = prefs.getInt("sugoroku_dice", 1),
            sugorokuPos = prefs.getInt("sugoroku_pos", 0),
            sugorokuLaps = prefs.getInt("sugoroku_laps", 0),
            selectedTitle = prefs.getString("selected_title", null)
        )
    }

    // お供に設定中のキャラのみ親密度ポイントを加算し、100ptごとに親密度+1
    private fun withAddedIntimacyPoints(
        intimacyMap: Map<String, Int>,
        pointsMap: Map<String, Int>,
        companionId: String?,
        deltaPoints: Int
    ): Pair<Map<String, Int>, Map<String, Int>> {
        if (companionId == null || deltaPoints <= 0) return Pair(intimacyMap, pointsMap)
        val curLv = (intimacyMap[companionId] ?: 0).coerceIn(0, MAX_INTIMACY)
        if (curLv >= MAX_INTIMACY) return Pair(intimacyMap, pointsMap)

        val totalPts = (pointsMap[companionId] ?: 0) + deltaPoints
        val lvGain = totalPts / INTIMACY_POINTS_PER_LEVEL
        val nextLv = (curLv + lvGain).coerceAtMost(MAX_INTIMACY)
        val nextPts = if (nextLv >= MAX_INTIMACY) 0 else totalPts % INTIMACY_POINTS_PER_LEVEL

        val nextIntimacy = intimacyMap.toMutableMap().apply { put(companionId, nextLv) }
        val nextPoints = pointsMap.toMutableMap().apply { put(companionId, nextPts) }
        return Pair(nextIntimacy, nextPoints)
    }

    fun recordLaunch(): PlayerStats {
        val current = loadStats()
        val today = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())
        val lastBonusDate = prefs.getString("last_launch_bonus_date", null)
        val bonusCoins = if (lastBonusDate != today) {
            prefs.edit().putString("last_launch_bonus_date", today).apply()
            10
        } else {
            0
        }
        val updated = current.copy(
            launchCount = current.launchCount + 1,
            coins = current.coins + bonusCoins
        )
        saveStats(updated)
        return updated
    }

    fun addDistance(meters: Float): PlayerStats {
        val current = loadStats()
        val passXpBonus = if (current.hasAdSkipPass) 0.20 else 0.0
        val xpMult = 1.0 + (current.companionXpPercent / 100.0) + passXpBonus
        val gainedXp = ((meters / 50f) * xpMult).roundToInt().coerceAtLeast(1)
        val intimacyPtsGain = (meters / 50f).toInt() * 2
        val (nextIntimacy, nextIntimacyPts) = withAddedIntimacyPoints(
            current.companionIntimacy, current.companionIntimacyPoints, current.companionMonsterId, intimacyPtsGain
        )
        val updated = current.copy(
            totalDistanceMeters = current.totalDistanceMeters + meters,
            xp = current.xp + gainedXp,
            companionIntimacy = nextIntimacy,
            companionIntimacyPoints = nextIntimacyPts
        )
        saveStats(updated)
        return updated
    }

    fun updateStepsFromSensor(sensorTotalSteps: Int): PlayerStats {
        val lastSensorVal = prefs.getInt("last_sensor_steps", -1)
        prefs.edit().putInt("last_sensor_steps", sensorTotalSteps).apply()

        val current = loadStats()
        if (lastSensorVal == -1 || sensorTotalSteps < lastSensorVal) {
            return current
        }

        val deltaSteps = sensorTotalSteps - lastSensorVal
        if (deltaSteps <= 0) return current

        val newTotalSteps = current.totalSteps + deltaSteps
        val oldUnits = current.totalSteps / 100
        val newUnits = newTotalSteps / 100
        val gained = (newUnits - oldUnits).coerceAtLeast(0)
        val passXpBonus = if (current.hasAdSkipPass) 0.20 else 0.0
        val xpMult = 1.0 + (current.companionXpPercent / 100.0) + passXpBonus
        val gainedXp = (gained * 2 * xpMult).roundToInt()
        val (nextIntimacy, nextIntimacyPts) = withAddedIntimacyPoints(
            current.companionIntimacy, current.companionIntimacyPoints, current.companionMonsterId, gained * 2
        )

        val oldDiceUnits = current.totalSteps / SUGOROKU_STEPS_PER_DICE
        val newDiceUnits = newTotalSteps / SUGOROKU_STEPS_PER_DICE
        val gainedDice = (newDiceUnits - oldDiceUnits).coerceAtLeast(0)

        val updated = current.copy(
            totalSteps = newTotalSteps,
            xp = current.xp + gainedXp,
            companionIntimacy = nextIntimacy,
            companionIntimacyPoints = nextIntimacyPts,
            sugorokuDice = current.sugorokuDice + gainedDice
        )
        saveStats(updated)
        return updated
    }

    fun addCoins(amount: Int): PlayerStats {
        val current = loadStats()
        val updated = current.copy(coins = current.coins + amount)
        saveStats(updated)
        return updated
    }

    fun addActionBonus(): PlayerStats = addCoins(10)

    private fun rollGuaranteedSrOrHigherWeapon(): Weapon {
        val srList = MasterData.weapons.filter { it.rarity == "SR" }
        val ssrList = MasterData.weapons.filter { it.rarity == "SSR" }
        val roll = Random.nextInt(100)
        return when {
            roll < 15 && ssrList.isNotEmpty() -> ssrList.random()
            srList.isNotEmpty() -> srList.random()
            ssrList.isNotEmpty() -> ssrList.random()
            else -> rollWeaponGacha()
        }
    }

    fun pullGacha(): Pair<PlayerStats, Weapon>? {
        val current = loadStats()
        if (current.coins < GACHA_COST) return null
        val weapon = rollWeaponGacha()
        val newDupMap = current.weaponDuplicates.toMutableMap()
        if (current.ownedWeaponIds.contains(weapon.id)) {
            newDupMap[weapon.id] = (newDupMap[weapon.id] ?: 0) + 1
        }
        val newOwned = current.ownedWeaponIds + weapon.id
        val currentWeaponTotal = current.equippedWeapon.atkBonus + current.equippedWeaponUpgrade
        val newWeaponTotal = weapon.atkBonus + current.weaponUpgradeAtkOf(weapon.id)
        val newEquipped = if (newWeaponTotal > currentWeaponTotal) {
            weapon.id
        } else {
            current.equippedWeaponId
        }
        val updated = current.copy(
            coins = current.coins - GACHA_COST,
            ownedWeaponIds = newOwned,
            equippedWeaponId = newEquipped,
            weaponDuplicates = newDupMap
        )
        saveStats(updated)
        return Pair(updated, weapon)
    }

    fun pullGachaTen(): Pair<PlayerStats, List<Weapon>>? {
        val current = loadStats()
        if (current.coins < GACHA_10_COST) return null

        val results = mutableListOf<Weapon>()
        repeat(9) { results.add(rollWeaponGacha()) }
        results.add(rollGuaranteedSrOrHigherWeapon())

        val newOwned = current.ownedWeaponIds.toMutableSet()
        val newDupMap = current.weaponDuplicates.toMutableMap()
        var bestWeaponId = current.equippedWeaponId
        var bestTotalAtk = current.equippedWeapon.atkBonus + current.equippedWeaponUpgrade

        results.forEach { w ->
            if (newOwned.contains(w.id)) {
                newDupMap[w.id] = (newDupMap[w.id] ?: 0) + 1
            } else {
                newOwned.add(w.id)
            }
            val wTotal = w.atkBonus + current.weaponUpgradeAtkOf(w.id)
            if (wTotal > bestTotalAtk) {
                bestTotalAtk = wTotal
                bestWeaponId = w.id
            }
        }

        val updated = current.copy(
            coins = current.coins - GACHA_10_COST,
            ownedWeaponIds = newOwned,
            equippedWeaponId = bestWeaponId,
            weaponDuplicates = newDupMap
        )
        saveStats(updated)
        return Pair(updated, results)
    }

    fun upgradeWeaponWithDuplicate(weaponId: String): Pair<PlayerStats, String>? {
        val current = loadStats()
        val weapon = MasterData.weapons.find { it.id == weaponId } ?: return null
        val dupCount = current.weaponDuplicateCountOf(weaponId)
        val currentLv = current.weaponUpgradeLevelOf(weaponId)
        if (dupCount <= 0 || currentLv >= MAX_WEAPON_UPGRADE_LEVEL) return null

        val newDupMap = current.weaponDuplicates.toMutableMap()
        newDupMap[weaponId] = (dupCount - 1).coerceAtLeast(0)

        val rate = weaponUpgradeSuccessRate(weapon.rarity, currentLv)
        val success = Random.nextInt(100) < rate
        val result = if (success) {
            val newLv = currentLv + 1
            val newUpgrades = current.weaponUpgrades.toMutableMap()
            newUpgrades[weaponId] = newLv
            current.copy(weaponUpgrades = newUpgrades, weaponDuplicates = newDupMap) to
                "🔨 同じ武器で ${weapon.name} の強化に成功！ +$newLv/$MAX_WEAPON_UPGRADE_LEVEL（ATK +${newLv * WEAPON_UPGRADE_ATK_PER_LEVEL} / 成功率${rate}%）"
        } else {
            current.copy(weaponDuplicates = newDupMap) to
                "💥 同じ武器での ${weapon.name} の強化に失敗…（+$currentLv のまま / 成功率${rate}%）"
        }

        saveStats(result.first)
        return result
    }

    // 動画広告視聴による1回限りの無料再抽選（コイン・余剰武器を消費しない）
    fun retryWeaponUpgradeFree(weaponId: String): Pair<PlayerStats, String>? {
        val current = loadStats()
        val weapon = MasterData.weapons.find { it.id == weaponId } ?: return null
        val currentLv = current.weaponUpgradeLevelOf(weaponId)
        if (currentLv >= MAX_WEAPON_UPGRADE_LEVEL) return null

        val rate = weaponUpgradeSuccessRate(weapon.rarity, currentLv)
        val success = Random.nextInt(100) < rate
        val result = if (success) {
            val newLv = currentLv + 1
            val newUpgrades = current.weaponUpgrades.toMutableMap()
            newUpgrades[weaponId] = newLv
            current.copy(weaponUpgrades = newUpgrades) to
                "🎬 広告リトライ成功！ ${weapon.name} が +$newLv/$MAX_WEAPON_UPGRADE_LEVEL に強化！（ATK +${newLv * WEAPON_UPGRADE_ATK_PER_LEVEL} / 成功率${rate}%）"
        } else {
            current to
                "🎬 広告リトライ失敗… ${weapon.name} は +$currentLv のまま（成功率${rate}%）"
        }

        saveStats(result.first)
        return result
    }

    fun equipWeapon(weaponId: String): PlayerStats {
        val current = loadStats()
        if (!current.ownedWeaponIds.contains(weaponId)) return current
        val updated = current.copy(equippedWeaponId = weaponId)
        saveStats(updated)
        return updated
    }

    fun toggleSkipCaughtBattle(): PlayerStats {
        val current = loadStats()
        val updated = current.copy(skipCaughtBattle = !current.skipCaughtBattle)
        saveStats(updated)
        return updated
    }

    fun setCompanion(monsterId: String?): PlayerStats {
        val current = loadStats()
        if (monsterId != null && !current.caughtMonsterIds.contains(monsterId)) return current
        val updated = current.copy(companionMonsterId = monsterId)
        saveStats(updated)
        return updated
    }

    fun setSelectedTitle(title: String?): PlayerStats {
        val current = loadStats()
        val validTitle = title?.takeIf { it in current.unlockedTitles }
        val updated = current.copy(selectedTitle = validTitle)
        saveStats(updated)
        return updated
    }

    fun buyShopItem(item: ShopItem): Pair<PlayerStats, String>? {
        val current = loadStats()
        if (current.coins < item.price) return null

        val updatedAndMsg: Pair<PlayerStats, String> = when (item.id) {
            "item_radar" -> {
                if (current.nextUncaughtRadar) return null
                current.copy(coins = current.coins - item.price, nextUncaughtRadar = true) to
                    "🧭 未取得レーダーをセット！次の「🔄 探索」で未登録キャラが確定出現します"
            }
            "item_incense" -> {
                if (current.nextRareIncense) return null
                current.copy(coins = current.coins - item.price, nextRareIncense = true) to
                    "✨ レア呼び寄せおこうをセット！次の「🔄 探索」でSR/SSRが確定出現します"
            }
            "item_city" -> {
                current.copy(coins = current.coins - item.price, nextHabitatFilter = "街") to
                    "🏙️ 街の招待状をセット！次の「🔄 探索」は街タイプのみ出現します"
            }
            "item_jungle" -> {
                current.copy(coins = current.coins - item.price, nextHabitatFilter = "ジャングル") to
                    "🌴 ジャングル笛をセット！次の「🔄 探索」はジャングルタイプのみ出現します"
            }
            "item_potion" -> {
                current.copy(coins = current.coins - item.price, potionCount = current.potionCount + 1) to
                    "☕ カプチーノ回復薬を購入！（所持: ${current.potionCount + 1}個）"
            }
            "item_tabasco" -> {
                current.copy(coins = current.coins - item.price, tabascoCount = current.tabascoCount + 1) to
                    "🌶️ 激辛タバスコを購入！（所持: ${current.tabascoCount + 1}個）"
            }
            "item_stun" -> {
                current.copy(coins = current.coins - item.price, stunCount = current.stunCount + 1) to
                    "⚡ スタン・ホットスポットを購入！（所持: ${current.stunCount + 1}個）"
            }
            "item_stone" -> {
                val w = current.equippedWeapon
                val currentLv = current.equippedWeaponUpgradeLevel
                if (currentLv >= MAX_WEAPON_UPGRADE_LEVEL) return null
                val rate = weaponUpgradeSuccessRate(w.rarity, currentLv)
                val success = Random.nextInt(100) < rate
                if (success) {
                    val newLv = currentLv + 1
                    val newMap = current.weaponUpgrades.toMutableMap()
                    newMap[w.id] = newLv
                    current.copy(coins = current.coins - item.price, weaponUpgrades = newMap) to
                        "🔨 ${w.name} の強化に成功！ +$newLv/$MAX_WEAPON_UPGRADE_LEVEL（ATK +${newLv * WEAPON_UPGRADE_ATK_PER_LEVEL} / 成功率${rate}%）"
                } else {
                    current.copy(coins = current.coins - item.price) to
                        "💥 ${w.name} の強化に失敗…（+$currentLv のまま / 成功率${rate}%）"
                }
            }
            "item_oil" -> {
                val nextCount = current.xpBoostBattlesLeft + 3
                current.copy(coins = current.coins - item.price, xpBoostBattlesLeft = nextCount) to
                    "👟 爆速スニーカーオイルを使用！あと${nextCount}回のバトルで獲得コインが2倍！"
            }
            else -> return null
        }

        saveStats(updatedAndMsg.first)
        return updatedAndMsg
    }

    fun consumeExplorationBuffs(): PlayerStats {
        val current = loadStats()
        if (!current.nextUncaughtRadar && !current.nextRareIncense && current.nextHabitatFilter == null) {
            return current
        }
        val updated = current.copy(
            nextUncaughtRadar = false,
            nextRareIncense = false,
            nextHabitatFilter = null
        )
        saveStats(updated)
        return updated
    }

    fun consumeBattleItem(itemType: String): PlayerStats {
        val current = loadStats()
        val updated = when (itemType) {
            "potion" -> if (current.potionCount > 0) current.copy(potionCount = current.potionCount - 1) else current
            "tabasco" -> if (current.tabascoCount > 0) current.copy(tabascoCount = current.tabascoCount - 1) else current
            "stun" -> if (current.stunCount > 0) current.copy(stunCount = current.stunCount - 1) else current
            else -> current
        }
        saveStats(updated)
        return updated
    }

    fun recordMonsterCatch(monster: BrainrotMonster): Triple<PlayerStats, Int, Int> {
        val current = loadStats()
        val isBoosted = current.xpBoostBattlesLeft > 0
        val coinMult = (1.0 + (current.companionCoinPercent / 100.0)) * (if (isBoosted) 2.0 else 1.0)
        val gainedCoins = (monster.rewardCoins * 0.6 * coinMult).roundToInt().coerceAtLeast(1)
        val gainedXp = 0
        val nextBoostLeft = if (isBoosted) current.xpBoostBattlesLeft - 1 else 0

        // お供に設定中のキャラのみ親密度ポイント +10pt（100ptで親密度+1）
        val (nextIntimacy, nextIntimacyPts) = withAddedIntimacyPoints(
            current.companionIntimacy, current.companionIntimacyPoints, current.companionMonsterId, 10
        )

        val updated = current.copy(
            coins = current.coins + gainedCoins,
            caughtMonsterIds = current.caughtMonsterIds + monster.id,
            xpBoostBattlesLeft = nextBoostLeft,
            companionIntimacy = nextIntimacy,
            companionIntimacyPoints = nextIntimacyPts
        )
        saveStats(updated)
        return Triple(updated, gainedCoins, gainedXp)
    }

    fun recordSecretBossDefeat(): Pair<PlayerStats, Int> {
        val current = loadStats()
        val isBoosted = current.xpBoostBattlesLeft > 0
        val coinMult = (1.0 + (current.companionCoinPercent / 100.0)) * (if (isBoosted) 2.0 else 1.0)
        val gainedCoins = (SECRET_BOSS_MONSTER.rewardCoins * coinMult).roundToInt()
        val nextBoostLeft = if (isBoosted) current.xpBoostBattlesLeft - 1 else 0
        val (nextIntimacy, nextIntimacyPts) = withAddedIntimacyPoints(
            current.companionIntimacy, current.companionIntimacyPoints, current.companionMonsterId, 50
        )
        val updated = current.copy(
            coins = current.coins + gainedCoins,
            xpBoostBattlesLeft = nextBoostLeft,
            companionIntimacy = nextIntimacy,
            companionIntimacyPoints = nextIntimacyPts,
            defeatedSecretBoss = true
        )
        saveStats(updated)
        return Pair(updated, gainedCoins)
    }

        fun getLastSavedLocation(): LatLng? {
        if (!prefs.contains("last_lat")) return null
        val lat = prefs.getFloat("last_lat", 0f).toDouble()
        val lon = prefs.getFloat("last_lon", 0f).toDouble()
        return LatLng(lat, lon)
    }

    fun saveLastLocation(point: LatLng) {
        prefs.edit()
            .putFloat("last_lat", point.latitude.toFloat())
            .putFloat("last_lon", point.longitude.toFloat())
            .apply()
    }

    fun getLastExploreRecord(): Pair<LatLng, Long>? {
        if (!prefs.contains("last_explore_time")) return null
        val lat = prefs.getString("last_explore_lat_d", null)?.toDoubleOrNull()
            ?: if (prefs.contains("last_explore_lat")) prefs.getFloat("last_explore_lat", 0f).toDouble() else return null
        val lon = prefs.getString("last_explore_lon_d", null)?.toDoubleOrNull()
            ?: if (prefs.contains("last_explore_lon")) prefs.getFloat("last_explore_lon", 0f).toDouble() else return null
        val time = prefs.getLong("last_explore_time", 0L)
        if (time <= 0L) return null
        return Pair(LatLng(lat, lon), time)
    }

    fun saveExploreRecord(point: LatLng, timeMillis: Long = System.currentTimeMillis()) {
        prefs.edit()
            .putString("last_explore_lat_d", point.latitude.toString())
            .putString("last_explore_lon_d", point.longitude.toString())
            .putLong("last_explore_time", timeMillis)
            .apply()
    }

    // --- いつもの経路（最大3件） ---
    fun loadSavedRoutes(): List<SavedRoute> {
        val list = mutableListOf<SavedRoute>()
        for (slot in 0 until 3) {
            val name = prefs.getString("saved_route_name_$slot", null) ?: continue
            val lat = prefs.getString("saved_route_lat_$slot", null)?.toDoubleOrNull() ?: continue
            val lon = prefs.getString("saved_route_lon_$slot", null)?.toDoubleOrNull() ?: continue
            list.add(SavedRoute(slot = slot, name = name, lat = lat, lon = lon))
        }
        return list
    }

    fun saveRoute(slot: Int, name: String, point: LatLng): List<SavedRoute> {
        val s = slot.coerceIn(0, 2)
        val cleanName = name.trim().ifEmpty { "経路${s + 1}" }.take(10)
        prefs.edit()
            .putString("saved_route_name_$s", cleanName)
            .putString("saved_route_lat_$s", point.latitude.toString())
            .putString("saved_route_lon_$s", point.longitude.toString())
            .apply()
        return loadSavedRoutes()
    }

    fun deleteRoute(slot: Int): List<SavedRoute> {
        val s = slot.coerceIn(0, 2)
        prefs.edit()
            .remove("saved_route_name_$s")
            .remove("saved_route_lat_$s")
            .remove("saved_route_lon_$s")
            .apply()
        return loadSavedRoutes()
    }



    // --- お供対戦アリーナ ---
    fun recordArenaWin(): Pair<PlayerStats, Int> {
        val current = loadStats()
        val nextStreak = current.arenaWinStreak + 1
        val nextBest = maxOf(current.arenaBestWinStreak, nextStreak)
        val rewardCoins = 10
        val updated = current.copy(
            coins = current.coins + rewardCoins,
            arenaWinStreak = nextStreak,
            arenaBestWinStreak = nextBest
        )
        saveStats(updated)
        return Pair(updated, rewardCoins)
    }

    fun recordArenaLose(): Pair<PlayerStats, Int> {
        val current = loadStats()
        val lostStreak = current.arenaWinStreak
        val updated = current.copy(arenaWinStreak = 0)
        saveStats(updated)
        return Pair(updated, lostStreak)
    }

    fun restoreArenaWinStreak(previousStreak: Int): PlayerStats {
        val current = loadStats()
        val restored = previousStreak.coerceAtLeast(0)
        val updated = current.copy(
            arenaWinStreak = restored,
            arenaBestWinStreak = maxOf(current.arenaBestWinStreak, restored)
        )
        saveStats(updated)
        return updated
    }

    // --- 課金パス（広告スキップ＆お散歩快適パス） ---
    // ※ 正式リリース時は Google Play Billing の購入完了コールバックから true をセット
    fun setAdSkipPass(enabled: Boolean): PlayerStats {
        val current = loadStats()
        val updated = current.copy(hasAdSkipPass = enabled)
        saveStats(updated)
        return updated
    }

    // --- お散歩すごろくイベント ---
    fun canClaimDailyAdDice(): Boolean {
        val today = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())
        return prefs.getString("last_sugoroku_ad_dice_date", null) != today
    }

    fun claimDailyAdDice(): PlayerStats {
        val today = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())
        prefs.edit().putString("last_sugoroku_ad_dice_date", today).apply()
        val current = loadStats()
        val updated = current.copy(sugorokuDice = current.sugorokuDice + 1)
        saveStats(updated)
        return updated
    }

    fun rollSugoroku(roll: Int): Triple<PlayerStats, String, Boolean>? {
        val current = loadStats()
        if (current.sugorokuDice <= 0) return null

        val boardLen = SUGOROKU_BOARD.size // 20マス一周ループ（index 0〜19、19がGOAL）
        val rawSum = current.sugorokuPos + roll
        var lapsPassed = rawSum / boardLen
        var nextPos = rawSum % boardLen
        // ちょうど19番(GOAL)に止まった場合も1周達成として余り歩数0で次の周へ
        if (rawSum == boardLen - 1) {
            lapsPassed += 1
            nextPos = 0
        }

        var nextDice = current.sugorokuDice - 1
        var nextCoins = current.coins
        var nextXp = current.xp
        var nextPotion = current.potionCount
        var nextTabasco = current.tabascoCount
        var nextStun = current.stunCount
        var nextCaught = current.caughtMonsterIds
        var nextIntimacy = current.companionIntimacy
        var nextIntimacyPts = current.companionIntimacyPoints
        var nextLaps = current.sugorokuLaps

        var tile = SUGOROKU_BOARD.getOrElse(nextPos) { SUGOROKU_BOARD.first() }
        val notes = mutableListOf<String>()
        if (lapsPassed > 0) {
            notes.add("🎲 出目は「$roll」！ゴール通過で余った歩数を次の周へ繰り越し（${nextPos}マス目へ）！")
        } else {
            notes.add("🎲 出目は「$roll」！ ${nextPos}マス目（${tile.emoji}${tile.label}）に止まった！")
        }

        // 移動系マス（進む／戻る）を1回だけ適用（進んだ先で周回した場合も繰り越し）
        if (tile.type == "FORWARD") {
            val fwdSum = nextPos + tile.value
            val extraLaps = fwdSum / boardLen
            nextPos = fwdSum % boardLen
            if (fwdSum == boardLen - 1) {
                lapsPassed += 1
                nextPos = 0
            } else {
                lapsPassed += extraLaps
            }
            tile = SUGOROKU_BOARD.getOrElse(nextPos) { SUGOROKU_BOARD.first() }
            notes.add("🚀 さらに +${tile.value.takeIf { it > 0 } ?: 2}マス進んで ${nextPos}マス目（${tile.emoji}${tile.label}）へ！")
        } else if (tile.type == "BACK") {
            nextPos = (nextPos - tile.value).coerceAtLeast(0)
            tile = SUGOROKU_BOARD.getOrElse(nextPos) { SUGOROKU_BOARD.first() }
            notes.add("🌀 1マス戻って ${nextPos}マス目（${tile.emoji}${tile.label}）へ…")
        }

        var reachedGoal = false
        if (lapsPassed > 0) {
            reachedGoal = true
            repeat(lapsPassed) {
                nextLaps += 1
                val isFirstGet = !nextCaught.contains(EX_EVENT_MONSTER.id)
                if (isFirstGet) {
                    nextCaught = nextCaught + EX_EVENT_MONSTER.id
                    nextCoins += 50
                    notes.add("🎉 ${nextLaps}周達成！EX「${EX_EVENT_MONSTER.emoji}${EX_EVENT_MONSTER.name}」＋🪙50 ゲット！")
                } else {
                    nextCoins += 100
                    if (current.companionMonsterId != null) {
                        val res = withAddedIntimacyPoints(nextIntimacy, nextIntimacyPts, current.companionMonsterId, 30)
                        nextIntimacy = res.first
                        nextIntimacyPts = res.second
                        notes.add("🎉 ${nextLaps}周達成！周回報酬 🪙100 ＆ お供の親密度+30pt！")
                    } else {
                        notes.add("🎉 ${nextLaps}周達成！周回報酬 🪙100 を獲得！")
                    }
                }
            }
        }

        // 止まったマスの報酬（スタート地点以外）
        when (tile.type) {
            "COIN" -> {
                nextCoins += tile.value
                notes.add("🪙 マス報酬：コイン +${tile.value} をゲット！")
            }
            "XP" -> {
                nextXp += tile.value
                notes.add("✨ マス報酬：経験値 +${tile.value}XP をゲット！")
            }
            "POTION" -> {
                nextPotion += tile.value
                notes.add("☕ マス報酬：カプチーノ回復薬をゲット！")
            }
            "TABASCO" -> {
                nextTabasco += tile.value
                notes.add("🌶️ マス報酬：激辛タバスコをゲット！")
            }
            "STUN" -> {
                nextStun += tile.value
                notes.add("⚡ マス報酬：スタン・ホットスポットをゲット！")
            }
            "DICE" -> {
                nextDice += tile.value
                notes.add("🎲 マス報酬：サイコロ +${tile.value}個 獲得！")
            }
        }

        val updated = current.copy(
            coins = nextCoins,
            xp = nextXp,
            potionCount = nextPotion,
            tabascoCount = nextTabasco,
            stunCount = nextStun,
            caughtMonsterIds = nextCaught,
            companionIntimacy = nextIntimacy,
            companionIntimacyPoints = nextIntimacyPts,
            sugorokuDice = nextDice,
            sugorokuPos = nextPos,
            sugorokuLaps = nextLaps
        )
        saveStats(updated)
        return Triple(updated, notes.joinToString("\n"), reachedGoal)
    }

    fun debugAddSugorokuDice(delta: Int): PlayerStats {
        val current = loadStats()
        val updated = current.copy(sugorokuDice = (current.sugorokuDice + delta).coerceAtLeast(0))
        saveStats(updated)
        return updated
    }

    // --- デバッグモード専用メソッド ---
    fun debugSetLevel(targetLevel: Int): PlayerStats {
        val current = loadStats()
        val updated = current.copy(xp = xpForLevel(targetLevel))
        saveStats(updated)
        return updated
    }

    fun debugAddCoins(delta: Int): PlayerStats {
        val current = loadStats()
        val updated = current.copy(coins = (current.coins + delta).coerceAtLeast(0))
        saveStats(updated)
        return updated
    }

    fun debugSetCoins(amount: Int): PlayerStats {
        val current = loadStats()
        val updated = current.copy(coins = amount.coerceAtLeast(0))
        saveStats(updated)
        return updated
    }

    fun debugSetEquippedWeaponLevel(targetLv: Int): PlayerStats {
        val current = loadStats()
        val clamped = targetLv.coerceIn(0, MAX_WEAPON_UPGRADE_LEVEL)
        val newMap = current.weaponUpgrades.toMutableMap()
        newMap[current.equippedWeaponId] = clamped
        val updated = current.copy(weaponUpgrades = newMap)
        saveStats(updated)
        return updated
    }

    fun debugSetCompanionIntimacy(targetIntimacy: Int): PlayerStats {
        val current = loadStats()
        val compId = current.companionMonsterId ?: return current
        val clamped = targetIntimacy.coerceIn(0, MAX_INTIMACY)
        val newMap = current.companionIntimacy.toMutableMap()
        newMap[compId] = clamped
        val updated = current.copy(companionIntimacy = newMap)
        saveStats(updated)
        return updated
    }

    fun debugUnlockAllDex(): PlayerStats {
        val current = loadStats()
        val allIds = MasterData.brainrots.map { it.id }.toSet()
        val updated = current.copy(caughtMonsterIds = allIds)
        saveStats(updated)
        return updated
    }

    fun debugUnlockAllWeapons(): PlayerStats {
        val current = loadStats()
        val allIds = MasterData.weapons.map { it.id }.toSet()
        val updated = current.copy(ownedWeaponIds = allIds)
        saveStats(updated)
        return updated
    }

    fun debugResetExploreCooldown() {
        prefs.edit()
            .remove("last_explore_time")
            .remove("last_explore_lat")
            .remove("last_explore_lon")
            .remove("last_explore_lat_d")
            .remove("last_explore_lon_d")
            .apply()
    }

    fun debugResetAllData(): PlayerStats {
        prefs.edit().clear().apply()
        return loadStats()
    }

    private fun saveStats(stats: PlayerStats) {
        val editor = prefs.edit()
            .putInt("launch_count", stats.launchCount)
            .putFloat("total_distance", stats.totalDistanceMeters)
            .putInt("total_steps", stats.totalSteps)
            .putInt("xp", stats.xp)
            .putInt("coins", stats.coins)
            .putString("equipped_weapon", stats.equippedWeaponId)
            .putStringSet("owned_weapons", stats.ownedWeaponIds)
            .putStringSet("caught_monsters", stats.caughtMonsterIds)
            .putBoolean("next_uncaught_radar", stats.nextUncaughtRadar)
            .putBoolean("next_rare_incense", stats.nextRareIncense)
            .putString("next_habitat_filter", stats.nextHabitatFilter)
            .putInt("potion_count", stats.potionCount)
            .putInt("tabasco_count", stats.tabascoCount)
            .putInt("stun_count", stats.stunCount)
            .putInt("xp_boost_battles_left", stats.xpBoostBattlesLeft)
            .putBoolean("skip_caught_battle", stats.skipCaughtBattle)
            .putString("companion_monster_id", stats.companionMonsterId)
            .putInt("arena_win_streak", stats.arenaWinStreak)
            .putInt("arena_best_win_streak", stats.arenaBestWinStreak)
            .putBoolean("defeated_secret_boss", stats.defeatedSecretBoss)
            .putBoolean("has_ad_skip_pass", stats.hasAdSkipPass)
            .putInt("sugoroku_dice", stats.sugorokuDice)
            .putInt("sugoroku_pos", stats.sugorokuPos)
            .putInt("sugoroku_laps", stats.sugorokuLaps)
            .putString("selected_title", stats.selectedTitle)

        stats.weaponUpgrades.forEach { (wId, lv) ->
            editor.putInt("upgrade_lv_$wId", lv.coerceIn(0, MAX_WEAPON_UPGRADE_LEVEL))
        }
        stats.companionIntimacy.forEach { (mId, value) ->
            editor.putInt("intimacy_$mId", value.coerceIn(0, MAX_INTIMACY))
        }
        stats.companionIntimacyPoints.forEach { (mId, pts) ->
            editor.putInt("intimacy_pts_$mId", pts.coerceIn(0, INTIMACY_POINTS_PER_LEVEL - 1))
        }
        stats.weaponDuplicates.forEach { (wId, count) ->
            editor.putInt("dup_$wId", count.coerceAtLeast(0))
        }
        editor.apply()
    }


    // --- 3ヶ月サイクル ユーザー参加型オリジナルブレインロット企画 ---
    // ※ Firebase Firestore 接続時はここを Firestore の `event_ideas` コレクションと同期させるだけで全ユーザーリアルタイム共有可能
    fun loadUserEventIdeas(): List<UserBrainrotIdea> {
        val schedule = currentUserEventSchedule()
        val voteOverrides = mutableMapOf<String, Int>()
        DEFAULT_EVENT_CANDIDATE_IDEAS.forEach { preset ->
            val savedVotes = prefs.getInt("event_votes_${schedule.seasonId}_${preset.id}", -1)
            if (savedVotes >= 0) voteOverrides[preset.id] = savedVotes
        }
        val presets = DEFAULT_EVENT_CANDIDATE_IDEAS.map { p ->
            p.copy(
                seasonId = schedule.seasonId,
                votes = voteOverrides[p.id] ?: p.votes
            )
        }

        val customJson = prefs.getString("user_event_ideas_${schedule.seasonId}", null)
        val customs = mutableListOf<UserBrainrotIdea>()
        if (!customJson.isNullOrEmpty()) {
            runCatching {
                val arr = org.json.JSONArray(customJson)
                for (i in 0 until arr.length()) {
                    val o = arr.getJSONObject(i)
                    val id = o.getString("id")
                    val baseVotes = o.optInt("votes", 1)
                    val finalVotes = prefs.getInt("event_votes_${schedule.seasonId}_$id", baseVotes)
                    customs.add(
                        UserBrainrotIdea(
                            id = id,
                            seasonId = schedule.seasonId,
                            name = o.getString("name"),
                            englishName = o.optString("englishName", ""),
                            habitat = o.optString("habitat", "街"),
                            motif = o.optString("motif", ""),
                            description = o.optString("description", ""),
                            emoji = o.optString("emoji", "✨"),
                            suggestedRarity = "EX",
                            skillType = o.optString("skillType", "COIN"),
                            skillName = o.optString("skillName", "オリジナルパワー"),
                            authorName = o.optString("authorName", "名無しのウォーカー"),
                            votes = finalVotes,
                            isUserSubmitted = true
                        )
                    )
                }
            }
        }
        return (customs + presets).sortedByDescending { it.votes }
    }

    fun getVotedIdeaIds(): Set<String> {
        val schedule = currentUserEventSchedule()
        return prefs.getStringSet("voted_ideas_${schedule.seasonId}", emptySet()) ?: emptySet()
    }

    fun hasClaimedEventSubmitBonus(): Boolean {
        val schedule = currentUserEventSchedule()
        return prefs.getBoolean("event_submit_bonus_${schedule.seasonId}", false)
    }

    fun submitUserBrainrotIdea(
        name: String,
        englishName: String,
        habitat: String,
        motif: String,
        description: String,
        emoji: String,
        skillType: String,
        skillName: String,
        authorName: String
    ): Pair<PlayerStats, String> {
        val schedule = currentUserEventSchedule()
        val cleanName = name.trim().take(20)
        val cleanMotif = motif.trim().take(30)
        val cleanDesc = description.trim().take(120)
        val cleanAuthor = authorName.trim().ifEmpty { "名無しのウォーカー" }.take(16)
        val cleanSkillName = skillName.trim().ifEmpty { "みんなのアイデア砲" }.take(18)
        val cleanEmoji = emoji.trim().ifEmpty { "🌟" }

        val newId = "user_idea_${System.currentTimeMillis()}"
        val existingJson = prefs.getString("user_event_ideas_${schedule.seasonId}", "[]") ?: "[]"
        val arr = runCatching { org.json.JSONArray(existingJson) }.getOrElse { org.json.JSONArray() }
        val obj = org.json.JSONObject().apply {
            put("id", newId)
            put("seasonId", schedule.seasonId)
            put("name", cleanName)
            put("englishName", englishName.trim().take(30))
            put("habitat", habitat)
            put("motif", cleanMotif)
            put("description", cleanDesc)
            put("emoji", cleanEmoji)
            put("skillType", skillType)
            put("skillName", cleanSkillName)
            put("authorName", cleanAuthor)
            put("votes", 1)
        }
        arr.put(obj)

        val votedSet = getVotedIdeaIds().toMutableSet().apply { add(newId) }
        val firstSubmit = !hasClaimedEventSubmitBonus()
        val coinBonus = if (firstSubmit) 50 else 0
        val diceBonus = if (firstSubmit) 1 else 0

        prefs.edit()
            .putString("user_event_ideas_${schedule.seasonId}", arr.toString())
            .putInt("event_votes_${schedule.seasonId}_$newId", 1)
            .putStringSet("voted_ideas_${schedule.seasonId}", votedSet)
            .putBoolean("event_submit_bonus_${schedule.seasonId}", true)
            .apply()

        val current = loadStats()
        val updated = current.copy(
            coins = current.coins + coinBonus,
            sugorokuDice = current.sugorokuDice + diceBonus
        )
        saveStats(updated)

        val msg = if (firstSubmit) {
            "🎉 「$cleanName」を応募しました！初回応募ボーナス +50🪙 ＆ 🎲サイコロ+1 獲得！"
        } else {
            "🎉 「$cleanName」を追加応募しました！（投票リストに掲載されました）"
        }
        return Pair(updated, msg)
    }

    fun voteUserBrainrotIdea(idea: UserBrainrotIdea): Pair<PlayerStats, String>? {
        val schedule = currentUserEventSchedule()
        val voted = getVotedIdeaIds()
        if (voted.contains(idea.id)) return null

        val nextVotes = idea.votes + 1
        val nextVotedSet = voted + idea.id
        prefs.edit()
            .putInt("event_votes_${schedule.seasonId}_${idea.id}", nextVotes)
            .putStringSet("voted_ideas_${schedule.seasonId}", nextVotedSet)
            .apply()

        val current = loadStats()
        val updated = current.copy(coins = current.coins + 10)
        saveStats(updated)
        return Pair(updated, "🗳️ 「${idea.name}」に投票しました！（参加報酬 +10🪙）")
    }
}
