package com.example.lastmileapp

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay
import kotlin.math.roundToInt
import kotlin.random.Random

@Composable
fun ItemShopDialog(
    stats: PlayerStats,
    onBuyItem: (ShopItem) -> String?,
    onAdRetryUpgrade: (weaponId: String, onResult: (String) -> Unit) -> Unit,
    onPurchaseAdSkipPass: () -> Unit,
    onDismiss: () -> Unit
) {
    var selectedCategory by remember { mutableStateOf("すべて") }
    var feedbackMessage by remember { mutableStateOf<String?>(null) }
    var failedRetryWeaponId by remember { mutableStateOf<String?>(null) }

    val filteredItems = remember(selectedCategory) {
        if (selectedCategory == "すべて") MasterData.shopItems else MasterData.shopItems.filter { it.category == selectedCategory }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Column {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("🛒 アイテムショップ", fontSize = 17.sp, fontWeight = FontWeight.Bold)
                    Text("🪙 ${stats.coins}", fontSize = 15.sp, fontWeight = FontWeight.Bold, color = Color(0xFFD97706))
                }
                Spacer(modifier = Modifier.height(6.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf("すべて", "探索", "バトル", "育成").forEach { cat ->
                        FilterChip(
                            selected = selectedCategory == cat,
                            onClick = { selectedCategory = cat },
                            label = { Text(cat, fontSize = 11.sp) }
                        )
                    }
                }
            }
        },
        text = {
            Column(modifier = Modifier.fillMaxWidth()) {
                feedbackMessage?.let { msg ->
                    Card(
                        colors = CardDefaults.cardColors(containerColor = Color(0xFFFFF7ED)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(8.dp)) {
                            Text(msg, fontSize = 11.sp, color = Color(0xFFB45309))
                            failedRetryWeaponId?.let { wId ->
                                Spacer(modifier = Modifier.height(6.dp))
                                Button(
                                    onClick = {
                                        onAdRetryUpgrade(wId) { resultMsg ->
                                            feedbackMessage = resultMsg
                                            if (resultMsg.startsWith("🎬 広告リトライ")) {
                                                failedRetryWeaponId = null
                                            }
                                        }
                                    },
                                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF2563EB)),
                                    modifier = Modifier.fillMaxWidth(),
                                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp)
                                ) {
                                    Text(
                                        if (stats.hasAdSkipPass) "👑 パス特典で1回だけ即・再抽選（広告スキップ）"
                                        else "🎬 動画広告を見て1回だけ無料で再抽選",
                                        fontSize = 11.sp
                                    )
                                }
                            }
                        }
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                }

                // 課金パスバナー（広告スキップ＆お散歩快適パス）
                Card(
                    colors = CardDefaults.cardColors(
                        containerColor = if (stats.hasAdSkipPass) Color(0xFFECFDF5) else Color(0xFFFEF3C7)
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(
                            1.5.dp,
                            if (stats.hasAdSkipPass) Color(0xFF10B981) else Color(0xFFD97706),
                            RoundedCornerShape(10.dp)
                        )
                ) {
                    Row(
                        modifier = Modifier.padding(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = if (stats.hasAdSkipPass) "👑 快適パス 有効中" else "👑 広告スキップ＆快適パス",
                                fontWeight = FontWeight.Bold,
                                fontSize = 12.sp,
                                color = if (stats.hasAdSkipPass) Color(0xFF047857) else Color(0xFFB45309)
                            )
                            Text(
                                text = "広告なしで即再抽選＆連勝復活 / XP+20% / 探索CD30分",
                                fontSize = 10.sp,
                                color = Color(0xFF4B5563)
                            )
                        }
                        if (!stats.hasAdSkipPass) {
                            Spacer(modifier = Modifier.width(6.dp))
                            Button(
                                onClick = {
                                    onPurchaseAdSkipPass()
                                    feedbackMessage = "👑 広告スキップ＆快適パスを有効化しました！（テスト購入）"
                                },
                                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFD97706)),
                                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp)
                            ) {
                                Text("¥480", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
                Spacer(modifier = Modifier.height(8.dp))

                LazyColumn(
                    modifier = Modifier.heightIn(max = 300.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(filteredItems) { item ->
                        val isAlreadyActive = when (item.id) {
                            "item_radar" -> stats.nextUncaughtRadar
                            "item_incense" -> stats.nextRareIncense
                            "item_city" -> stats.nextHabitatFilter == "街"
                            "item_jungle" -> stats.nextHabitatFilter == "ジャングル"
                            "item_stone" -> stats.equippedWeaponUpgradeLevel >= MAX_WEAPON_UPGRADE_LEVEL
                            else -> false
                        }
                        val statusBadge = when (item.id) {
                            "item_radar" -> if (stats.nextUncaughtRadar) "セット済" else null
                            "item_incense" -> if (stats.nextRareIncense) "セット済" else null
                            "item_city" -> if (stats.nextHabitatFilter == "街") "セット済" else null
                            "item_jungle" -> if (stats.nextHabitatFilter == "ジャングル") "セット済" else null
                            "item_potion" -> "所持: ${stats.potionCount}"
                            "item_tabasco" -> "所持: ${stats.tabascoCount}"
                            "item_stun" -> "所持: ${stats.stunCount}"
                            "item_stone" -> {
                                val lv = stats.equippedWeaponUpgradeLevel
                                if (lv >= MAX_WEAPON_UPGRADE_LEVEL) {
                                    "Lv.MAX"
                                } else {
                                    val rate = weaponUpgradeSuccessRate(stats.equippedWeapon.rarity, lv)
                                    "+$lv/$MAX_WEAPON_UPGRADE_LEVEL (成功率${rate}%)"
                                }
                            }
                            "item_oil" -> if (stats.xpBoostBattlesLeft > 0) "残${stats.xpBoostBattlesLeft}戦" else null
                            else -> null
                        }
                        val canBuy = stats.coins >= item.price && !isAlreadyActive

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .border(1.dp, Color.LightGray, RoundedCornerShape(10.dp))
                                .padding(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(item.emoji, fontSize = 26.sp, modifier = Modifier.padding(end = 8.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Text(item.name, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                                    if (statusBadge != null) {
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text(
                                            statusBadge,
                                            fontSize = 10.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = MaterialTheme.colorScheme.primary
                                        )
                                    }
                                }
                                Text(item.desc, fontSize = 10.sp, color = Color.Gray)
                            }
                            Spacer(modifier = Modifier.width(6.dp))
                            Button(
                                onClick = {
                                    val msg = onBuyItem(item)
                                    feedbackMessage = msg
                                    failedRetryWeaponId = if (item.id == "item_stone" && msg != null && msg.startsWith("💥")) {
                                        stats.equippedWeaponId
                                    } else {
                                        null
                                    }
                                },
                                enabled = canBuy,
                                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp)
                            ) {
                                Text("🪙${item.price}", fontSize = 11.sp)
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text("閉じる") }
        }
    )
}

@Composable
fun WeaponGachaDialog(
    stats: PlayerStats,
    onPullGacha: () -> Weapon?,
    onPullGacha10: () -> List<Weapon>?,
    onEquipWeapon: (String) -> Unit,
    onUpgradeWithDuplicate: (String) -> String?,
    onAdRetryUpgrade: (weaponId: String, onResult: (String) -> Unit) -> Unit,
    onDismiss: () -> Unit
) {
    var lastPulledList by remember { mutableStateOf<List<Weapon>>(emptyList()) }
    var upgradeFeedback by remember { mutableStateOf<String?>(null) }
    var failedRetryWeaponId by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("⚔️ ブレインロット武器ガチャ", fontSize = 16.sp, fontWeight = FontWeight.Bold)
                Text("🪙 ${stats.coins}", fontSize = 15.sp, fontWeight = FontWeight.Bold, color = Color(0xFFD97706))
            }
        },
        text = {
            Column(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Button(
                        onClick = {
                            val res = onPullGacha()
                            if (res != null) lastPulledList = listOf(res)
                        },
                        enabled = stats.coins >= GACHA_COST,
                        modifier = Modifier.weight(1f),
                        contentPadding = PaddingValues(horizontal = 4.dp, vertical = 6.dp)
                    ) {
                        Text("1回 (🪙$GACHA_COST)", fontSize = 12.sp)
                    }
                    Button(
                        onClick = {
                            val res = onPullGacha10()
                            if (res != null) lastPulledList = res
                        },
                        enabled = stats.coins >= GACHA_10_COST,
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFD97706)),
                        modifier = Modifier.weight(1.3f),
                        contentPadding = PaddingValues(horizontal = 4.dp, vertical = 6.dp)
                    ) {
                        Text("10連 (🪙$GACHA_10_COST / SR確定)", fontSize = 11.sp)
                    }
                }

                if (lastPulledList.isNotEmpty()) {
                    Spacer(modifier = Modifier.height(8.dp))
                    if (lastPulledList.size == 1) {
                        val w = lastPulledList.first()
                        Card(
                            colors = CardDefaults.cardColors(containerColor = Color(0xFFFFF7ED)),
                            modifier = Modifier
                                .fillMaxWidth()
                                .border(1.5.dp, rarityColorCompose(w.rarity), RoundedCornerShape(12.dp))
                        ) {
                            Column(modifier = Modifier.padding(10.dp)) {
                                Text(
                                    "🎉 ガチャ結果！ [${w.rarity}]",
                                    fontSize = 12.sp,
                                    color = rarityColorCompose(w.rarity),
                                    fontWeight = FontWeight.Bold
                                )
                                Text("${w.emoji} ${w.name} (ATK +${w.atkBonus})", fontWeight = FontWeight.Bold, fontSize = 14.sp)
                                Text(w.desc, fontSize = 11.sp, color = Color(0xFF4B5563))
                            }
                        }
                    } else {
                        Card(
                            colors = CardDefaults.cardColors(containerColor = Color(0xFFFFF7ED)),
                            modifier = Modifier
                                .fillMaxWidth()
                                .border(1.5.dp, Color(0xFFD97706), RoundedCornerShape(12.dp))
                        ) {
                            Column(modifier = Modifier.padding(8.dp)) {
                                Text(
                                    "🎉 10連ガチャ結果！（10枠目: SR以上確定）",
                                    fontSize = 11.sp,
                                    color = Color(0xFFB45309),
                                    fontWeight = FontWeight.Bold
                                )
                                Spacer(modifier = Modifier.height(4.dp))
                                LazyColumn(
                                    modifier = Modifier.heightIn(max = 120.dp),
                                    verticalArrangement = Arrangement.spacedBy(2.dp)
                                ) {
                                    items(lastPulledList.withIndex().toList()) { (idx, w) ->
                                        val tag = if (idx == 9) "★確定 " else ""
                                        Text(
                                            text = "${idx + 1}. $tag[${w.rarity}] ${w.emoji} ${w.name}",
                                            fontSize = 11.sp,
                                            fontWeight = if (w.rarity == "SR" || w.rarity == "SSR") FontWeight.Bold else FontWeight.Normal,
                                            color = rarityColorCompose(w.rarity)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                upgradeFeedback?.let { msg ->
                    Spacer(modifier = Modifier.height(6.dp))
                    Card(
                        colors = CardDefaults.cardColors(containerColor = Color(0xFFECFDF5)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(8.dp)) {
                            Text(msg, fontSize = 11.sp, color = Color(0xFF047857))
                            failedRetryWeaponId?.let { wId ->
                                Spacer(modifier = Modifier.height(6.dp))
                                Button(
                                    onClick = {
                                        onAdRetryUpgrade(wId) { resultMsg ->
                                            upgradeFeedback = resultMsg
                                            if (resultMsg.startsWith("🎬 広告リトライ")) {
                                                failedRetryWeaponId = null
                                            }
                                        }
                                    },
                                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF2563EB)),
                                    modifier = Modifier.fillMaxWidth(),
                                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp)
                                ) {
                                    Text(
                                        if (stats.hasAdSkipPass) "👑 パス特典で1回だけ即・再抽選（広告スキップ）"
                                        else "🎬 動画広告を見て1回だけ無料で再抽選",
                                        fontSize = 11.sp
                                    )
                                }
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(8.dp))
                Text("所持している武器（タップで装備 / 余剰武器で無料強化）", fontSize = 11.sp, color = Color.Gray)
                Spacer(modifier = Modifier.height(6.dp))

                val ownedList = MasterData.weapons.filter { stats.ownedWeaponIds.contains(it.id) }
                    .sortedByDescending { it.atkBonus + stats.weaponUpgradeAtkOf(it.id) }

                LazyColumn(
                    modifier = Modifier.heightIn(max = 220.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    items(ownedList) { w ->
                        val isEquipped = stats.equippedWeaponId == w.id
                        val upgLv = stats.weaponUpgradeLevelOf(w.id)
                        val totalWAtk = w.atkBonus + stats.weaponUpgradeAtkOf(w.id)
                        val dupCount = stats.weaponDuplicateCountOf(w.id)
                        val rate = weaponUpgradeSuccessRate(w.rarity, upgLv)

                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .border(
                                    width = if (isEquipped) 2.dp else 1.dp,
                                    color = if (isEquipped) MaterialTheme.colorScheme.primary else Color.LightGray,
                                    shape = RoundedCornerShape(8.dp)
                                )
                                .clickable { onEquipWeapon(w.id) }
                                .padding(8.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Text(w.emoji, fontSize = 22.sp, modifier = Modifier.padding(end = 8.dp))
                                    Column {
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            Text(
                                                "[${w.rarity}] ",
                                                fontWeight = FontWeight.Bold,
                                                fontSize = 12.sp,
                                                color = rarityColorCompose(w.rarity)
                                            )
                                            Text(
                                                if (upgLv > 0) "${w.name} (+$upgLv)" else w.name,
                                                fontWeight = FontWeight.Bold,
                                                fontSize = 13.sp
                                            )
                                        }
                                        val dupLabel = if (dupCount > 0) " / 余剰:${dupCount}本" else ""
                                        Text("ATK +$totalWAtk$dupLabel｜${w.desc}", fontSize = 10.sp, color = Color.Gray)
                                    }
                                }
                                if (isEquipped) {
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("装備中", fontSize = 11.sp, color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold)
                                }
                            }
                            if (dupCount > 0 && upgLv < MAX_WEAPON_UPGRADE_LEVEL) {
                                Spacer(modifier = Modifier.height(4.dp))
                                OutlinedButton(
                                    onClick = {
                                        val msg = onUpgradeWithDuplicate(w.id)
                                        upgradeFeedback = msg
                                        failedRetryWeaponId = if (msg != null && msg.startsWith("💥")) w.id else null
                                    },
                                    modifier = Modifier.fillMaxWidth(),
                                    contentPadding = PaddingValues(horizontal = 6.dp, vertical = 2.dp)
                                ) {
                                    Text(
                                        "🔨 同じ武器で強化 (残${dupCount}本 / 成功率${rate}%)",
                                        fontSize = 11.sp
                                    )
                                }
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text("閉じる") }
        }
    )
}

@Composable
fun BrainrotDexDialog(
    caughtIds: Set<String>,
    companionId: String?,
    intimacyMap: Map<String, Int>,
    defeatedSecretBoss: Boolean,
    onSetCompanion: (String?) -> Unit,
    onChallengeSecretBoss: () -> Unit,
    onDismiss: () -> Unit
) {
    var selectedFilter by remember { mutableStateOf("すべて") }
    var selectedMonster by remember { mutableStateOf<BrainrotMonster?>(null) }

    val filteredList = remember(selectedFilter) {
        when (selectedFilter) {
            "街" -> MasterData.brainrots.filter { it.habitat == "街" }
            "ジャングル" -> MasterData.brainrots.filter { it.habitat == "ジャングル" }
            else -> MasterData.brainrots
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Column {
                val totalDex = MasterData.brainrots.size
                val pct = if (totalDex > 0) ((caughtIds.size * 100.0) / totalDex).toInt() else 0
                Text(
                    "📖 ブレインロット図鑑 (${caughtIds.size}/$totalDex・${pct}%)",
                    fontSize = 17.sp,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    "称号: ${dexTitleFor(caughtIds.size, totalDex, defeatedSecretBoss)}",
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    color = if (defeatedSecretBoss) Color(0xFFDB2777) else Color(0xFFD97706)
                )
                if (totalDex > 0 && caughtIds.size >= totalDex) {
                    Spacer(modifier = Modifier.height(6.dp))
                    Button(
                        onClick = {
                            onDismiss()
                            onChallengeSecretBoss()
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFBE185D)),
                        modifier = Modifier.fillMaxWidth(),
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp)
                    ) {
                        Text(
                            text = if (defeatedSecretBoss) {
                                "🌌 隠しボス「${SECRET_BOSS_MONSTER.name}」と再戦する"
                            } else {
                                "🌌 図鑑コンプ！隠しボス「${SECRET_BOSS_MONSTER.name}」に挑戦！"
                            },
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
                Spacer(modifier = Modifier.height(6.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf("すべて", "街", "ジャングル").forEach { tab ->
                        FilterChip(
                            selected = selectedFilter == tab,
                            onClick = { selectedFilter = tab },
                            label = { Text(tab, fontSize = 11.sp) }
                        )
                    }
                }
            }
        },
        text = {
            LazyColumn(
                modifier = Modifier.heightIn(max = 360.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(filteredList) { m ->
                    val isCaught = caughtIds.contains(m.id)
                    val intimacy = (intimacyMap[m.id] ?: 0).coerceIn(0, MAX_INTIMACY)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .border(
                                width = 1.dp,
                                color = if (isCaught) rarityColorCompose(m.rarity) else Color.LightGray,
                                shape = RoundedCornerShape(10.dp)
                            )
                            .clickable(enabled = isCaught) { selectedMonster = m }
                            .padding(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        if (isCaught) {
                            MonsterAvatar(monster = m, size = 48.dp, borderWidth = 2.dp, emojiFontSize = 24.sp)
                        } else {
                            Box(
                                modifier = Modifier
                                    .size(48.dp)
                                    .clip(CircleShape)
                                    .background(Color(0xFFE5E7EB))
                                    .border(2.dp, Color.LightGray, CircleShape),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = "?",
                                    fontSize = 24.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = Color.Gray
                                )
                            }
                        }
                        Spacer(modifier = Modifier.width(10.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                val isComp = companionId == m.id
                                Text(
                                    text = if (isCaught) "${if (isComp) "⭐" else ""}No.${m.no} ${m.name}" else "No.${m.no} ？？？",
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 13.sp,
                                    modifier = Modifier.weight(1f)
                                )
                                Text(
                                    text = "[${m.rarity}]",
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = rarityColorCompose(m.rarity)
                                )
                            }
                            if (isCaught) {
                                Text(
                                    text = "生息: ${m.habitat} / ❤️親密度 $intimacy/$MAX_INTIMACY",
                                    fontSize = 11.sp,
                                    color = Color(0xFF4B5563)
                                )
                                Text(
                                    text = "スキル: ${m.skillName}（${companionSkillDesc(m, intimacy)}）",
                                    fontSize = 10.sp,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            } else {
                                Text(
                                    text = "生息: ${m.habitat}（${m.spawnPlace}）",
                                    fontSize = 11.sp,
                                    color = Color.Gray
                                )
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text("閉じる") }
        }
    )

    selectedMonster?.let { m ->
        val intimacy = (intimacyMap[m.id] ?: 0).coerceIn(0, MAX_INTIMACY)
        val isMax = intimacy >= MAX_INTIMACY
        AlertDialog(
            onDismissRequest = { selectedMonster = null },
            title = {
                Text("No.${m.no} ${m.name}", fontSize = 16.sp, fontWeight = FontWeight.Bold)
            },
            text = {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    MonsterAvatar(monster = m, size = 88.dp, borderWidth = 3.dp, emojiFontSize = 44.sp)
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(m.englishName, fontSize = 12.sp, color = Color.Gray, textAlign = TextAlign.Center)
                    Spacer(modifier = Modifier.height(8.dp))

                    // 親密度ゲージ
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = if (isMax) "❤️ 親密度 MAX!" else "❤️ 親密度",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color(0xFFDB2777)
                        )
                        Text(
                            text = "$intimacy / $MAX_INTIMACY",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color(0xFFDB2777)
                        )
                    }
                    Spacer(modifier = Modifier.height(3.dp))
                    LinearProgressIndicator(
                        progress = { intimacy.toFloat() / MAX_INTIMACY.toFloat() },
                        color = Color(0xFFEC4899),
                        modifier = Modifier.fillMaxWidth().height(7.dp)
                    )
                    Spacer(modifier = Modifier.height(10.dp))

                    Surface(
                        color = MaterialTheme.colorScheme.surfaceVariant,
                        shape = RoundedCornerShape(8.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text("レア度: ${m.rarity}（HP:${m.maxHp} / ATK:${m.atk}）", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                            Text("生息エリア: ${m.habitat}タイプ", fontSize = 12.sp)
                            Text("モチーフ: ${m.motif}", fontSize = 12.sp)
                            Text("出現場所: ${m.spawnPlace}", fontSize = 12.sp)
                            val skillText = if (isMax) {
                                "${m.skillName}（${companionSkillDesc(m, MAX_INTIMACY)} / MAX）"
                            } else {
                                "${m.skillName}（現在: ${companionSkillDesc(m, intimacy)} / MAX時: ${companionSkillDesc(m, MAX_INTIMACY)}）"
                            }
                            Text("お供スキル: $skillText", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = Color(0xFFB45309))
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(m.description, fontSize = 12.sp)
                        }
                    }
                }
            },
            confirmButton = {
                val isCurrentComp = companionId == m.id
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(
                        onClick = {
                            onSetCompanion(if (isCurrentComp) null else m.id)
                            selectedMonster = null
                        },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = if (isCurrentComp) Color.Gray else Color(0xFFD97706)
                        )
                    ) {
                        Text(if (isCurrentComp) "お供を外す" else "⭐ お供にする")
                    }
                    TextButton(onClick = { selectedMonster = null }) { Text("戻る") }
                }
            }
        )
    }
}

@Composable
fun BattleDialog(
    spawn: FieldSpawn,
    playerStats: PlayerStats,
    onConsumeItem: (String) -> Unit,
    onWin: (openDex: Boolean) -> Unit,
    onEscapeOrLose: () -> Unit
) {
    val monster = spawn.monster
    var playerHp by remember { mutableStateOf(playerStats.maxHp) }
    var monsterHp by remember { mutableStateOf(monster.maxHp) }
    var isAtkBoosted by remember { mutableStateOf(false) }
    var isEnemyStunned by remember { mutableStateOf(false) }
    var battleLog by remember { mutableStateOf("野生の ${monster.name} があらわれた！") }
    var battleState by remember { mutableStateOf("FIGHTING") }
    var isAutoBattle by remember { mutableStateOf(false) }
    val isAlreadyCaught = playerStats.caughtMonsterIds.contains(monster.id)

    fun performTurn(isSpecial: Boolean) {
        if (battleState != "FIGHTING") return

        val hit = if (isSpecial) Random.nextInt(100) < 70 else true
        val dmg = if (!hit) {
            0
        } else {
            val base = playerStats.totalAtk * (if (isAtkBoosted) 1.5 else 1.0)
            val mult = if (isSpecial) 1.7 else 1.0
            ((base * mult) * Random.nextDouble(0.85, 1.15)).roundToInt().coerceAtLeast(1)
        }

        val nextMonsterHp = (monsterHp - dmg).coerceAtLeast(0)
        monsterHp = nextMonsterHp

        if (nextMonsterHp <= 0) {
            val coinBase = (monster.rewardCoins * (1.0 + playerStats.companionCoinPercent / 100.0)).roundToInt()
            val coinPreview = if (playerStats.xpBoostBattlesLeft > 0) "${coinBase * 2}🪙 (2倍!)" else "${coinBase}🪙"
            battleLog = "${playerStats.equippedWeapon.name} で ${dmg} ダメージ！\n勝利！ ${monster.name} をゲットした！\n(+$coinPreview)"
            battleState = "WIN"
            return
        }

        val attackText = if (hit) "${playerStats.equippedWeapon.name} で ${dmg} ダメージ！" else "ひっさつわざが外れた！"

        if (isEnemyStunned) {
            isEnemyStunned = false
            battleLog = "$attackText\n⚡ ${monster.name} はしびれて動けない！"
            return
        }

        val enemyDmg = (monster.atk * Random.nextDouble(0.8, 1.2)).roundToInt().coerceAtLeast(1)
        val nextPlayerHp = (playerHp - enemyDmg).coerceAtLeast(0)
        playerHp = nextPlayerHp

        if (nextPlayerHp <= 0) {
            battleLog = "$attackText\n${monster.name} の反撃で ${enemyDmg} ダメージ…\n負けてしまった！武器を強くして再挑戦しよう。"
            battleState = "LOSE"
        } else if (playerStats.companionRegen > 0 && nextPlayerHp < playerStats.maxHp) {
            val healedHp = (nextPlayerHp + playerStats.companionRegen).coerceAtMost(playerStats.maxHp)
            playerHp = healedHp
            val compEmoji = playerStats.companionMonster?.emoji ?: "⭐"
            battleLog = "$attackText\n${monster.name} の反撃！ ${enemyDmg} ダメージ！\n$compEmoji お供のスキルで HP +${playerStats.companionRegen} 回復！"
        } else {
            battleLog = "$attackText\n${monster.name} の反撃！ ${enemyDmg} ダメージを受けた！"
        }
    }

    LaunchedEffect(isAutoBattle, battleState) {
        while (isAutoBattle && battleState == "FIGHTING") {
            delay(450L)
            if (battleState == "FIGHTING") {
                performTurn(isSpecial = false)
            }
        }
    }

    AlertDialog(
        onDismissRequest = { if (battleState != "WIN") onEscapeOrLose() else onWin(false) },
        title = {
            Text("⚔️ [${monster.rarity}] ${monster.name}", fontSize = 16.sp, fontWeight = FontWeight.Bold)
        },
        text = {
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                MonsterAvatar(monster = monster, size = 84.dp, borderWidth = 3.dp, emojiFontSize = 42.sp)
                Spacer(modifier = Modifier.height(4.dp))
                Text("${monster.habitat}タイプ / ${monster.motif}", fontSize = 11.sp, color = Color.Gray)
                Spacer(modifier = Modifier.height(8.dp))

                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text(
                        if (isEnemyStunned) "${monster.name} ⚡" else monster.name,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Text("HP: $monsterHp / ${monster.maxHp}", fontSize = 12.sp)
                }
                LinearProgressIndicator(
                    progress = { monsterHp.toFloat() / monster.maxHp.toFloat() },
                    color = Color(0xFFEF4444),
                    modifier = Modifier.fillMaxWidth().height(8.dp)
                )

                Spacer(modifier = Modifier.height(8.dp))

                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    val buffTag = if (isAtkBoosted) " 🌶️1.5x" else ""
                    Text("自分 (Lv.${playerStats.level} ${playerStats.equippedWeapon.emoji}$buffTag)", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    Text("HP: $playerHp / ${playerStats.maxHp}", fontSize = 12.sp)
                }
                LinearProgressIndicator(
                    progress = { playerHp.toFloat() / playerStats.maxHp.toFloat() },
                    color = Color(0xFF22C55E),
                    modifier = Modifier.fillMaxWidth().height(8.dp)
                )

                Spacer(modifier = Modifier.height(10.dp))

                Surface(
                    color = MaterialTheme.colorScheme.surfaceVariant,
                    shape = RoundedCornerShape(8.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = battleLog,
                        fontSize = 12.sp,
                        modifier = Modifier.padding(10.dp)
                    )
                }

                Spacer(modifier = Modifier.height(10.dp))

                if (battleState == "FIGHTING") {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Button(
                            onClick = { performTurn(isSpecial = false) },
                            enabled = !isAutoBattle,
                            modifier = Modifier.weight(1f),
                            contentPadding = PaddingValues(horizontal = 4.dp, vertical = 6.dp)
                        ) {
                            Text("こうげき", fontSize = 12.sp)
                        }
                        Button(
                            onClick = { performTurn(isSpecial = true) },
                            enabled = !isAutoBattle,
                            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFD97706)),
                            modifier = Modifier.weight(1f),
                            contentPadding = PaddingValues(horizontal = 4.dp, vertical = 6.dp)
                        ) {
                            Text("ひっさつ", fontSize = 12.sp)
                        }
                        Button(
                            onClick = { isAutoBattle = !isAutoBattle },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = if (isAutoBattle) Color(0xFF16A34A) else Color(0xFF4B5563)
                            ),
                            modifier = Modifier.weight(0.9f),
                            contentPadding = PaddingValues(horizontal = 4.dp, vertical = 6.dp)
                        ) {
                            Text(if (isAutoBattle) "🤖ON" else "🤖オート", fontSize = 11.sp)
                        }
                    }

                    if (isAlreadyCaught) {
                        Spacer(modifier = Modifier.height(6.dp))
                        OutlinedButton(
                            onClick = {
                                isAutoBattle = false
                                while (battleState == "FIGHTING") {
                                    performTurn(isSpecial = false)
                                }
                            },
                            modifier = Modifier.fillMaxWidth(),
                            contentPadding = PaddingValues(vertical = 4.dp)
                        ) {
                            Text("⚡ 取得済みのため戦闘をスキップ", fontSize = 11.sp)
                        }
                    }

                    Spacer(modifier = Modifier.height(6.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        OutlinedButton(
                            onClick = {
                                onConsumeItem("potion")
                                playerHp = playerStats.maxHp
                                battleLog = "☕ カプチーノ回復薬を飲んだ！HPが全回復！"
                            },
                            enabled = playerStats.potionCount > 0 && playerHp < playerStats.maxHp,
                            modifier = Modifier.weight(1f),
                            contentPadding = PaddingValues(horizontal = 2.dp, vertical = 2.dp)
                        ) {
                            Text("☕回復(${playerStats.potionCount})", fontSize = 10.sp)
                        }
                        OutlinedButton(
                            onClick = {
                                onConsumeItem("tabasco")
                                isAtkBoosted = true
                                battleLog = "🌶️ 激辛タバスコを使用！この戦闘中ずっと攻撃力1.5倍！"
                            },
                            enabled = playerStats.tabascoCount > 0 && !isAtkBoosted,
                            modifier = Modifier.weight(1f),
                            contentPadding = PaddingValues(horizontal = 2.dp, vertical = 2.dp)
                        ) {
                            Text("🌶️強化(${playerStats.tabascoCount})", fontSize = 10.sp)
                        }
                        OutlinedButton(
                            onClick = {
                                onConsumeItem("stun")
                                isEnemyStunned = true
                                battleLog = "⚡ スタン・ホットスポット発動！次の敵の反撃を封じる！"
                            },
                            enabled = playerStats.stunCount > 0 && !isEnemyStunned,
                            modifier = Modifier.weight(1f),
                            contentPadding = PaddingValues(horizontal = 2.dp, vertical = 2.dp)
                        ) {
                            Text("⚡スタン(${playerStats.stunCount})", fontSize = 10.sp)
                        }
                    }
                }
            }
        },
        confirmButton = {
            when (battleState) {
                "WIN" -> Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    TextButton(onClick = { onWin(false) }) { Text("閉じる") }
                    Button(onClick = { onWin(true) }) { Text("図鑑へ") }
                }
                "LOSE" -> Button(onClick = onEscapeOrLose) { Text("撤退する") }
                else -> TextButton(onClick = onEscapeOrLose) { Text("にげる") }
            }
        }
    )
}

@Composable
fun DebugModeDialog(
    stats: PlayerStats,
    onSetLevel: (Int) -> Unit,
    onAddCoins: (Int) -> Unit,
    onSetCoins: (Int) -> Unit,
    onSetWeaponLevel: (Int) -> Unit,
    onSetCompanionIntimacy: (Int) -> Unit,
    onResetCooldown: () -> Unit,
    onUnlockAllDex: () -> Unit,
    onUnlockAllWeapons: () -> Unit,
    onToggleAdSkipPass: () -> Unit,
    onResetAllData: () -> Unit,
    onDismiss: () -> Unit
) {
    var feedback by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text("🛠️ デバッグモード", fontSize = 17.sp, fontWeight = FontWeight.Bold)
        },
        text = {
            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 420.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                if (feedback != null) {
                    item {
                        Card(
                            colors = CardDefaults.cardColors(containerColor = Color(0xFFECFDF5)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = feedback!!,
                                fontSize = 11.sp,
                                color = Color(0xFF047857),
                                modifier = Modifier.padding(8.dp)
                            )
                        }
                    }
                }

                // レベル変更
                item {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .border(1.dp, Color.LightGray, RoundedCornerShape(8.dp))
                            .padding(8.dp)
                    ) {
                        Text("プレイヤーレベル: Lv.${stats.level} (XP: ${stats.xp})", fontWeight = FontWeight.Bold, fontSize = 13.sp)
                        Spacer(modifier = Modifier.height(6.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            listOf(-10, -1, 1, 10).forEach { diff ->
                                OutlinedButton(
                                    onClick = {
                                        val nextLv = (stats.level + diff).coerceIn(1, 99)
                                        onSetLevel(nextLv)
                                        feedback = "レベルを Lv.$nextLv に変更しました"
                                    },
                                    modifier = Modifier.weight(1f),
                                    contentPadding = PaddingValues(horizontal = 2.dp, vertical = 4.dp)
                                ) {
                                    Text(if (diff > 0) "+$diff" else "$diff", fontSize = 11.sp)
                                }
                            }
                        }
                    }
                }

                // コイン変更
                item {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .border(1.dp, Color.LightGray, RoundedCornerShape(8.dp))
                            .padding(8.dp)
                    ) {
                        Text("所持コイン: 🪙 ${stats.coins}", fontWeight = FontWeight.Bold, fontSize = 13.sp)
                        Spacer(modifier = Modifier.height(6.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            OutlinedButton(
                                onClick = {
                                    onAddCoins(100)
                                    feedback = "コインを +100 しました"
                                },
                                modifier = Modifier.weight(1f),
                                contentPadding = PaddingValues(horizontal = 2.dp, vertical = 4.dp)
                            ) { Text("+100", fontSize = 11.sp) }
                            OutlinedButton(
                                onClick = {
                                    onAddCoins(1000)
                                    feedback = "コインを +1000 しました"
                                },
                                modifier = Modifier.weight(1f),
                                contentPadding = PaddingValues(horizontal = 2.dp, vertical = 4.dp)
                            ) { Text("+1000", fontSize = 11.sp) }
                            OutlinedButton(
                                onClick = {
                                    onSetCoins(0)
                                    feedback = "コインを 0 にしました"
                                },
                                modifier = Modifier.weight(1f),
                                contentPadding = PaddingValues(horizontal = 2.dp, vertical = 4.dp)
                            ) { Text("0にする", fontSize = 11.sp) }
                        }
                    }
                }

                // 装備中武器の強化レベル変更
                item {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .border(1.dp, Color.LightGray, RoundedCornerShape(8.dp))
                            .padding(8.dp)
                    ) {
                        Text(
                            "装備武器強化: ${stats.equippedWeapon.emoji}${stats.equippedWeapon.name} (+${stats.equippedWeaponUpgradeLevel}/$MAX_WEAPON_UPGRADE_LEVEL)",
                            fontWeight = FontWeight.Bold,
                            fontSize = 12.sp
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            OutlinedButton(
                                onClick = {
                                    val next = (stats.equippedWeaponUpgradeLevel - 1).coerceAtLeast(0)
                                    onSetWeaponLevel(next)
                                    feedback = "武器強化を +$next に変更しました"
                                },
                                modifier = Modifier.weight(1f),
                                contentPadding = PaddingValues(horizontal = 2.dp, vertical = 4.dp)
                            ) { Text("-1", fontSize = 11.sp) }
                            OutlinedButton(
                                onClick = {
                                    val next = (stats.equippedWeaponUpgradeLevel + 1).coerceAtMost(MAX_WEAPON_UPGRADE_LEVEL)
                                    onSetWeaponLevel(next)
                                    feedback = "武器強化を +$next に変更しました"
                                },
                                modifier = Modifier.weight(1f),
                                contentPadding = PaddingValues(horizontal = 2.dp, vertical = 4.dp)
                            ) { Text("+1", fontSize = 11.sp) }
                            OutlinedButton(
                                onClick = {
                                    onSetWeaponLevel(MAX_WEAPON_UPGRADE_LEVEL)
                                    feedback = "武器強化を MAX(+$MAX_WEAPON_UPGRADE_LEVEL) にしました"
                                },
                                modifier = Modifier.weight(1f),
                                contentPadding = PaddingValues(horizontal = 2.dp, vertical = 4.dp)
                            ) { Text("MAX", fontSize = 11.sp) }
                        }
                    }
                }

                // お供の親密度変更
                item {
                    val comp = stats.companionMonster
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .border(1.dp, Color.LightGray, RoundedCornerShape(8.dp))
                            .padding(8.dp)
                    ) {
                        Text(
                            if (comp != null) "お供親密度: ${comp.emoji}${comp.name} (❤️${stats.currentCompanionIntimacy}/$MAX_INTIMACY)"
                            else "お供親密度: お供未設定",
                            fontWeight = FontWeight.Bold,
                            fontSize = 12.sp
                        )
                        if (comp != null) {
                            Spacer(modifier = Modifier.height(6.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                OutlinedButton(
                                    onClick = {
                                        val next = (stats.currentCompanionIntimacy + 10).coerceAtMost(MAX_INTIMACY)
                                        onSetCompanionIntimacy(next)
                                        feedback = "親密度を $next/$MAX_INTIMACY に変更しました"
                                    },
                                    modifier = Modifier.weight(1f),
                                    contentPadding = PaddingValues(horizontal = 2.dp, vertical = 4.dp)
                                ) { Text("+10", fontSize = 11.sp) }
                                OutlinedButton(
                                    onClick = {
                                        onSetCompanionIntimacy(MAX_INTIMACY)
                                        feedback = "親密度を MAX($MAX_INTIMACY) にしました"
                                    },
                                    modifier = Modifier.weight(1f),
                                    contentPadding = PaddingValues(horizontal = 2.dp, vertical = 4.dp)
                                ) { Text("MAX", fontSize = 11.sp) }
                            }
                        }
                    }
                }

                // クイック操作
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Button(
                            onClick = {
                                onResetCooldown()
                                feedback = "探索クールダウンを解除しました"
                            },
                            modifier = Modifier.fillMaxWidth()
                        ) { Text("🔄 探索クールダウン解除", fontSize = 12.sp) }

                        Button(
                            onClick = {
                                onUnlockAllDex()
                                feedback = "図鑑全${MasterData.brainrots.size}体を解放しました"
                            },
                            modifier = Modifier.fillMaxWidth()
                        ) { Text("📖 図鑑を全解放 (${MasterData.brainrots.size}体)", fontSize = 12.sp) }

                        Button(
                            onClick = {
                                onUnlockAllWeapons()
                                feedback = "全武器を解放しました"
                            },
                            modifier = Modifier.fillMaxWidth()
                        ) { Text("⚔️ 武器を全解放", fontSize = 12.sp) }

                        Button(
                            onClick = {
                                onToggleAdSkipPass()
                                feedback = if (!stats.hasAdSkipPass) "👑 快適パスをONにしました" else "快適パスをOFFにしました"
                            },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = if (stats.hasAdSkipPass) Color(0xFF059669) else Color(0xFFD97706)
                            ),
                            modifier = Modifier.fillMaxWidth()
                        ) { Text(if (stats.hasAdSkipPass) "👑 快適パス: ON (タップでOFF)" else "👑 快適パス: OFF (タップでON)", fontSize = 12.sp) }

                        OutlinedButton(
                            onClick = {
                                onResetAllData()
                                feedback = "セーブデータを初期化しました"
                            },
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = Color(0xFFDC2626)),
                            modifier = Modifier.fillMaxWidth()
                        ) { Text("⚠️ セーブデータ初期化", fontSize = 12.sp) }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text("閉じる") }
        }
    )
}

@Composable
fun ArenaBattleDialog(
    stats: PlayerStats,
    onWin: () -> Int,
    onLose: () -> Int,
    onAdRestoreStreak: (lostStreak: Int, onResult: (Boolean, String) -> Unit) -> Unit,
    onOpenDex: () -> Unit,
    onDismiss: () -> Unit
) {
    val companion = stats.companionMonster
    var rival by remember { mutableStateOf(generateArenaRival(stats.arenaWinStreak)) }
    var battleResultText by remember { mutableStateOf<String?>(null) }
    var battleOutcome by remember { mutableStateOf<String?>(null) } // "WIN" or "LOSE"
    var lostStreakForAd by remember { mutableStateOf<Int?>(null) }
    var adStatusMsg by remember { mutableStateOf<String?>(null) }

    // 0: グー, 1: チョキ, 2: パー
    val handNames = listOf("✊ グー", "✌️ チョキ", "🖐️ パー")

    fun playRound(playerHand: Int) {
        val rivalHand = Random.nextInt(3)
        // 0: あいこ, 1: 勝ち, 2: 負け
        val jankenResult = when {
            playerHand == rivalHand -> 0
            (playerHand == 0 && rivalHand == 1) ||
                (playerHand == 1 && rivalHand == 2) ||
                (playerHand == 2 && rivalHand == 0) -> 1
            else -> 2
        }

        val mult = when (jankenResult) {
            1 -> 1.30
            2 -> 0.70
            else -> 1.00
        }
        val jankenLabel = when (jankenResult) {
            1 -> "じゃんけん勝利！（戦闘力 +30% バフ）"
            2 -> "じゃんけん敗北…（戦闘力 -30% デバフ）"
            else -> "あいこ（補正なし ±0%）"
        }

        val myBase = stats.arenaBasePower
        val myFinal = (myBase * mult).roundToInt()
        val rivalFinal = rival.basePower

        adStatusMsg = null
        if (myFinal >= rivalFinal) {
            val rewardCoins = onWin()
            battleOutcome = "WIN"
            lostStreakForAd = null
            battleResultText = "あなた: ${handNames[playerHand]} vs 相手: ${handNames[rivalHand]}\n" +
                "$jankenLabel\n" +
                "最終戦闘力: $myFinal vs $rivalFinal\n" +
                "🏆 勝利！ 報酬 +${rewardCoins}🪙 獲得！"
        } else {
            val lostStreak = onLose()
            battleOutcome = "LOSE"
            lostStreakForAd = if (lostStreak > 0) lostStreak else null
            battleResultText = "あなた: ${handNames[playerHand]} vs 相手: ${handNames[rivalHand]}\n" +
                "$jankenLabel\n" +
                "最終戦闘力: $myFinal vs $rivalFinal\n" +
                "💥 敗北… 連勝記録がリセットされました"
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Column {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("🏆 お供対戦アリーナ", fontSize = 17.sp, fontWeight = FontWeight.Bold)
                    Text(
                        text = "🔥 ${stats.arenaWinStreak}連勝 (最高:${stats.arenaBestWinStreak})",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color(0xFFD97706)
                    )
                }
            }
        },
        text = {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                if (companion == null) {
                    Card(
                        colors = CardDefaults.cardColors(containerColor = Color(0xFFFFF7ED)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text("お供が設定されていません！", fontWeight = FontWeight.Bold, fontSize = 14.sp)
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                "図鑑から好きなブレインロットをお供にすると対戦に参加できます。",
                                fontSize = 12.sp,
                                textAlign = TextAlign.Center,
                                color = Color.DarkGray
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            Button(onClick = {
                                onDismiss()
                                onOpenDex()
                            }) {
                                Text("📖 図鑑を開いてお供を選ぶ")
                            }
                        }
                    }
                } else {
                    // 自分のパーティ情報
                    Surface(
                        color = Color(0xFFEFF6FF),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .border(1.dp, Color(0xFF3B82F6), RoundedCornerShape(10.dp))
                    ) {
                        Row(
                            modifier = Modifier.padding(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            MonsterAvatar(monster = companion, size = 48.dp, borderWidth = 2.dp, emojiFontSize = 24.sp)
                            Spacer(modifier = Modifier.width(8.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    "${stats.dexTitle} / [${companion.rarity}] ${companion.name}",
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 12.sp
                                )
                                Text(
                                    "Lv.${stats.level} / ❤️${stats.currentCompanionIntimacy} / ${stats.equippedWeapon.emoji}[${stats.equippedWeapon.rarity}]+${stats.equippedWeaponUpgradeLevel}",
                                    fontSize = 10.sp,
                                    color = Color(0xFF374151)
                                )
                                Text(
                                    "ベース戦闘力: ${stats.arenaBasePower}",
                                    fontWeight = FontWeight.ExtraBold,
                                    fontSize = 12.sp,
                                    color = Color(0xFF1D4ED8)
                                )
                            }
                        }
                    }

                    Text(
                        text = "VS",
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 13.sp,
                        color = Color(0xFFDC2626),
                        textAlign = TextAlign.Center,
                        modifier = Modifier.fillMaxWidth()
                    )

                    // 相手のパーティ情報
                    Surface(
                        color = Color(0xFFFEF2F2),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .border(1.dp, Color(0xFFEF4444), RoundedCornerShape(10.dp))
                    ) {
                        Row(
                            modifier = Modifier.padding(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            MonsterAvatar(monster = rival.companion, size = 48.dp, borderWidth = 2.dp, emojiFontSize = 24.sp)
                            Spacer(modifier = Modifier.width(8.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    "${rival.name} / [${rival.companion.rarity}] ${rival.companion.name}",
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 12.sp
                                )
                                Text(
                                    "Lv.${rival.trainerLevel} / ❤️${rival.intimacy} / ${rival.weapon.emoji}[${rival.weapon.rarity}]+${rival.weaponUpgradeLevel}",
                                    fontSize = 10.sp,
                                    color = Color(0xFF374151)
                                )
                                Text(
                                    "ベース戦闘力: ${rival.basePower}",
                                    fontWeight = FontWeight.ExtraBold,
                                    fontSize = 12.sp,
                                    color = Color(0xFFB91C1C)
                                )
                            }
                        }
                    }

                    // じゃんけん選択または結果表示
                    if (battleOutcome == null) {
                        Text(
                            "じゃんけんで勝負！（勝ち:+30% / 負け:-30%）",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color(0xFF4B5563),
                            textAlign = TextAlign.Center,
                            modifier = Modifier.fillMaxWidth()
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Button(
                                onClick = { playRound(0) },
                                modifier = Modifier.weight(1f),
                                contentPadding = PaddingValues(horizontal = 4.dp, vertical = 6.dp)
                            ) { Text("✊グー", fontSize = 12.sp) }
                            Button(
                                onClick = { playRound(1) },
                                modifier = Modifier.weight(1f),
                                contentPadding = PaddingValues(horizontal = 4.dp, vertical = 6.dp)
                            ) { Text("✌️チョキ", fontSize = 12.sp) }
                            Button(
                                onClick = { playRound(2) },
                                modifier = Modifier.weight(1f),
                                contentPadding = PaddingValues(horizontal = 4.dp, vertical = 6.dp)
                            ) { Text("🖐️パー", fontSize = 12.sp) }
                        }
                        OutlinedButton(
                            onClick = { playRound(Random.nextInt(3)) },
                            modifier = Modifier.fillMaxWidth(),
                            contentPadding = PaddingValues(vertical = 4.dp)
                        ) {
                            Text("🎲 おまかせで勝負！", fontSize = 11.sp)
                        }
                    } else {
                        Card(
                            colors = CardDefaults.cardColors(
                                containerColor = if (battleOutcome == "WIN") Color(0xFFECFDF5) else Color(0xFFFEF2F2)
                            ),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(10.dp)) {
                                Text(
                                    text = battleResultText ?: "",
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = if (battleOutcome == "WIN") Color(0xFF047857) else Color(0xFFB91C1C)
                                )
                                adStatusMsg?.let { msg ->
                                    Spacer(modifier = Modifier.height(4.dp))
                                    Text(msg, fontSize = 11.sp, color = Color(0xFF1D4ED8))
                                }
                            }
                        }

                        lostStreakForAd?.let { lost ->
                            Button(
                                onClick = {
                                    onAdRestoreStreak(lost) { restored, msg ->
                                        adStatusMsg = msg
                                        if (restored) {
                                            lostStreakForAd = null
                                        }
                                    }
                                },
                                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF2563EB)),
                                modifier = Modifier.fillMaxWidth(),
                                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 6.dp)
                            ) {
                                Text(
                                    if (stats.hasAdSkipPass) "👑 パス特典で ${lost}連勝 カウントを即復活"
                                    else "🎬 動画広告を見て ${lost}連勝 カウントを戻す",
                                    fontSize = 11.sp
                                )
                            }
                        }

                        Button(
                            onClick = {
                                rival = generateArenaRival(stats.arenaWinStreak)
                                battleOutcome = null
                                battleResultText = null
                                lostStreakForAd = null
                                adStatusMsg = null
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFD97706)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(if (battleOutcome == "WIN") "🔥 次の相手と対戦する" else "🔄 新しい相手にリベンジ")
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text("閉じる") }
        }
    )
}
