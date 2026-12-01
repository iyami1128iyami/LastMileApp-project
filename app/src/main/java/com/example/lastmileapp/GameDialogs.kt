package com.example.lastmileapp

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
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
private fun WeaponUpgradeEffectCard(
    step: Int,
    onSkip: () -> Unit
) {
    val frames = listOf("🔨", "⚡", "🔥", "✨", "🔨", "💥", "🔥", "🌟")
    val icon = frames[step % frames.size]
    val accent = when {
        step >= 6 -> Color(0xFFD97706)
        step >= 4 -> Color(0xFFEA580C)
        else -> Color(0xFF2563EB)
    }
    val label = when {
        step >= 6 -> "🔥 限界突破なるか…！？"
        step >= 4 -> "⚡ 武器に力が宿っていく…"
        else -> "🔨 武器を鍛錬中…"
    }
    Card(
        colors = CardDefaults.cardColors(containerColor = accent.copy(alpha = 0.14f)),
        modifier = Modifier
            .fillMaxWidth()
            .border(2.dp, accent, RoundedCornerShape(12.dp))
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(icon, fontSize = 34.sp)
            Spacer(modifier = Modifier.height(4.dp))
            Text(label, fontSize = 13.sp, fontWeight = FontWeight.ExtraBold, color = accent)
            Spacer(modifier = Modifier.height(6.dp))
            LinearProgressIndicator(
                progress = { (step / 8f).coerceIn(0f, 1f) },
                color = accent,
                modifier = Modifier.fillMaxWidth().height(6.dp)
            )
            Spacer(modifier = Modifier.height(2.dp))
            TextButton(
                onClick = onSkip,
                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 0.dp)
            ) {
                Text("スキップ >>", fontSize = 11.sp)
            }
        }
    }
}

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
    var isUpgrading by remember { mutableStateOf(false) }
    var upgradeStep by remember { mutableStateOf(0) }
    var pendingUpgradeMsg by remember { mutableStateOf<String?>(null) }
    var pendingRetryWeaponId by remember { mutableStateOf<String?>(null) }

    fun finishShopUpgradeEffect() {
        val msg = pendingUpgradeMsg
        feedbackMessage = msg
        failedRetryWeaponId = pendingRetryWeaponId
        pendingUpgradeMsg = null
        pendingRetryWeaponId = null
        isUpgrading = false
        if (msg != null) {
            if (msg.contains("失敗")) SfxManager.playUpgradeFail() else SfxManager.playUpgradeSuccess()
        }
    }

    LaunchedEffect(isUpgrading) {
        if (isUpgrading && pendingUpgradeMsg != null) {
            for (s in 1..8) {
                upgradeStep = s
                SfxManager.playUpgradeTick(s)
                delay(95L)
            }
            if (isUpgrading) finishShopUpgradeEffect()
        }
    }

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
                if (isUpgrading) {
                    WeaponUpgradeEffectCard(
                        step = upgradeStep,
                        onSkip = { finishShopUpgradeEffect() }
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                } else {
                    feedbackMessage?.let { msg ->
                        val isFail = msg.contains("失敗")
                        val isSuccess = msg.contains("成功")
                        val cardBg = when {
                            isSuccess -> Color(0xFFECFDF5)
                            isFail -> Color(0xFFFEF2F2)
                            else -> Color(0xFFFFF7ED)
                        }
                        val borderCol = when {
                            isSuccess -> Color(0xFF10B981)
                            isFail -> Color(0xFFEF4444)
                            else -> Color(0xFFF59E0B)
                        }
                        val textCol = when {
                            isSuccess -> Color(0xFF047857)
                            isFail -> Color(0xFFB91C1C)
                            else -> Color(0xFFB45309)
                        }
                        Card(
                            colors = CardDefaults.cardColors(containerColor = cardBg),
                            modifier = Modifier
                                .fillMaxWidth()
                                .border(1.5.dp, borderCol, RoundedCornerShape(10.dp))
                        ) {
                            Column(modifier = Modifier.padding(8.dp)) {
                                Text(msg, fontSize = 11.sp, fontWeight = FontWeight.Bold, color = textCol)
                                failedRetryWeaponId?.let { wId ->
                                    Spacer(modifier = Modifier.height(6.dp))
                                    Button(
                                        onClick = {
                                            onAdRetryUpgrade(wId) { resultMsg ->
                                                if (resultMsg.startsWith("🎬 広告リトライ")) {
                                                    pendingUpgradeMsg = resultMsg
                                                    pendingRetryWeaponId = null
                                                    isUpgrading = true
                                                } else {
                                                    feedbackMessage = resultMsg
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
                                    if (item.id == "item_stone" && msg != null) {
                                        pendingUpgradeMsg = msg
                                        pendingRetryWeaponId = if (msg.startsWith("💥")) stats.equippedWeaponId else null
                                        isUpgrading = true
                                    } else if (msg != null) {
                                        SfxManager.playCoin()
                                        feedbackMessage = msg
                                        failedRetryWeaponId = null
                                    }
                                },
                                enabled = canBuy && !isUpgrading,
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
    var pendingPulledList by remember { mutableStateOf<List<Weapon>>(emptyList()) }
    var isRolling by remember { mutableStateOf(false) }
    var rollingStep by remember { mutableStateOf(0) }
    var upgradeFeedback by remember { mutableStateOf<String?>(null) }
    var failedRetryWeaponId by remember { mutableStateOf<String?>(null) }
    var isUpgrading by remember { mutableStateOf(false) }
    var upgradeStep by remember { mutableStateOf(0) }
    var pendingUpgradeMsg by remember { mutableStateOf<String?>(null) }
    var pendingRetryWeaponId by remember { mutableStateOf<String?>(null) }

    fun finishGachaUpgradeEffect() {
        val msg = pendingUpgradeMsg
        upgradeFeedback = msg
        failedRetryWeaponId = pendingRetryWeaponId
        pendingUpgradeMsg = null
        pendingRetryWeaponId = null
        isUpgrading = false
        if (msg != null) {
            if (msg.contains("失敗")) SfxManager.playUpgradeFail() else SfxManager.playUpgradeSuccess()
        }
    }

    LaunchedEffect(isUpgrading) {
        if (isUpgrading && pendingUpgradeMsg != null) {
            for (s in 1..8) {
                upgradeStep = s
                SfxManager.playUpgradeTick(s)
                delay(95L)
            }
            if (isUpgrading) finishGachaUpgradeEffect()
        }
    }

    fun highestRarityOf(list: List<Weapon>): String = when {
        list.any { it.rarity == "SSR" } -> "SSR"
        list.any { it.rarity == "SR" }  -> "SR"
        list.any { it.rarity == "R" }   -> "R"
        else -> "N"
    }

    LaunchedEffect(isRolling) {
        if (isRolling && pendingPulledList.isNotEmpty()) {
            for (step in 1..10) {
                rollingStep = step
                SfxManager.playGachaTick(step)
                delay(105L)
            }
            val finalResults = pendingPulledList
            lastPulledList = finalResults
            pendingPulledList = emptyList()
            isRolling = false
            SfxManager.playGachaResult(highestRarityOf(finalResults))
        }
    }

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
                            if (res != null) {
                                lastPulledList = emptyList()
                                pendingPulledList = listOf(res)
                                isRolling = true
                            }
                        },
                        enabled = stats.coins >= GACHA_COST && !isRolling,
                        modifier = Modifier.weight(1f),
                        contentPadding = PaddingValues(horizontal = 4.dp, vertical = 6.dp)
                    ) {
                        Text("1回 (🪙$GACHA_COST)", fontSize = 12.sp)
                    }
                    Button(
                        onClick = {
                            val res = onPullGacha10()
                            if (res != null) {
                                lastPulledList = emptyList()
                                pendingPulledList = res
                                isRolling = true
                            }
                        },
                        enabled = stats.coins >= GACHA_10_COST && !isRolling,
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFD97706)),
                        modifier = Modifier.weight(1.3f),
                        contentPadding = PaddingValues(horizontal = 4.dp, vertical = 6.dp)
                    ) {
                        Text("10連 (🪙$GACHA_10_COST / SR確定)", fontSize = 11.sp)
                    }
                }

                if (isRolling && pendingPulledList.isNotEmpty()) {
                    Spacer(modifier = Modifier.height(8.dp))
                    val topRarity = highestRarityOf(pendingPulledList)
                    val revealColor = if (rollingStep >= 7) rarityColorCompose(topRarity) else Color(0xFF3B82F6)
                    val spinIcons = listOf("✨", "⚔️", "🌟", "💎", "🔥", "⚡")
                    val icon = spinIcons[rollingStep % spinIcons.size]
                    val hypeText = when {
                        rollingStep >= 8 && topRarity == "SSR" -> "🌈 激アツ！！金色の光が溢れ出す…！！"
                        rollingStep >= 8 && topRarity == "SR"  -> "🟣 紫のオーラが輝いている…！"
                        else -> "抽選中… $icon"
                    }
                    Card(
                        colors = CardDefaults.cardColors(containerColor = revealColor.copy(alpha = 0.14f)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .border(2.dp, revealColor, RoundedCornerShape(12.dp))
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(14.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text(icon, fontSize = 36.sp)
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = hypeText,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = revealColor
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            LinearProgressIndicator(
                                progress = { rollingStep / 10f },
                                color = revealColor,
                                modifier = Modifier.fillMaxWidth().height(6.dp)
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            TextButton(
                                onClick = {
                                    val finalResults = pendingPulledList
                                    isRolling = false
                                    pendingPulledList = emptyList()
                                    lastPulledList = finalResults
                                    SfxManager.playGachaResult(highestRarityOf(finalResults))
                                },
                                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 0.dp)
                            ) {
                                Text("スキップ >>", fontSize = 11.sp)
                            }
                        }
                    }
                } else if (lastPulledList.isNotEmpty()) {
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

                if (isUpgrading) {
                    Spacer(modifier = Modifier.height(6.dp))
                    WeaponUpgradeEffectCard(
                        step = upgradeStep,
                        onSkip = { finishGachaUpgradeEffect() }
                    )
                } else {
                    upgradeFeedback?.let { msg ->
                        val isFail = msg.contains("失敗")
                        val isSuccess = msg.contains("成功")
                        val cardBg = when {
                            isSuccess -> Color(0xFFECFDF5)
                            isFail -> Color(0xFFFEF2F2)
                            else -> Color(0xFFECFDF5)
                        }
                        val borderCol = when {
                            isSuccess -> Color(0xFF10B981)
                            isFail -> Color(0xFFEF4444)
                            else -> Color(0xFF10B981)
                        }
                        val textCol = when {
                            isSuccess -> Color(0xFF047857)
                            isFail -> Color(0xFFB91C1C)
                            else -> Color(0xFF047857)
                        }
                        Spacer(modifier = Modifier.height(6.dp))
                        Card(
                            colors = CardDefaults.cardColors(containerColor = cardBg),
                            modifier = Modifier
                                .fillMaxWidth()
                                .border(1.5.dp, borderCol, RoundedCornerShape(10.dp))
                        ) {
                            Column(modifier = Modifier.padding(8.dp)) {
                                Text(msg, fontSize = 11.sp, fontWeight = FontWeight.Bold, color = textCol)
                                failedRetryWeaponId?.let { wId ->
                                    Spacer(modifier = Modifier.height(6.dp))
                                    Button(
                                        onClick = {
                                            onAdRetryUpgrade(wId) { resultMsg ->
                                                if (resultMsg.startsWith("🎬 広告リトライ")) {
                                                    pendingUpgradeMsg = resultMsg
                                                    pendingRetryWeaponId = null
                                                    isUpgrading = true
                                                } else {
                                                    upgradeFeedback = resultMsg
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
                                        if (msg != null) {
                                            pendingUpgradeMsg = msg
                                            pendingRetryWeaponId = if (msg.startsWith("💥")) w.id else null
                                            isUpgrading = true
                                        }
                                    },
                                    enabled = !isUpgrading && !isRolling,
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
    intimacyPointsMap: Map<String, Int> = emptyMap(),
    defeatedSecretBoss: Boolean,
    onSetCompanion: (String?) -> Unit,
    onChallengeSecretBoss: () -> Unit,
    onDismiss: () -> Unit
) {
    var selectedDexTab by remember { mutableStateOf("通常") }        // 通常, EX
    var selectedStatus by remember { mutableStateOf("すべて") }      // すべて, 取得済, 未取得
    var selectedHabitat by remember { mutableStateOf("すべて") }     // すべて, 街, ジャングル
    var selectedRarity by remember { mutableStateOf("すべて") }      // すべて, N, R, SR, SSR
    var selectedSkill by remember { mutableStateOf("すべて") }       // すべて, ATK, HP, COIN, XP, REGEN
    var selectedSort by remember { mutableStateOf("No.順") }         // No.順, レア度順, 親密度順
    var showDetailFilters by remember { mutableStateOf(false) }
    var selectedMonster by remember { mutableStateOf<BrainrotMonster?>(null) }

    val activeDetailCount = listOf(
        selectedHabitat != "すべて",
        selectedRarity != "すべて",
        selectedSkill != "すべて",
        selectedSort != "No.順"
    ).count { it }

    fun rarityRank(r: String): Int = when (r) {
        "SSR" -> 4
        "SR"  -> 3
        "R"   -> 2
        else  -> 1
    }

    val sourceList = if (selectedDexTab == "EX") ALL_EX_MONSTERS else MasterData.brainrots
    val filteredList = remember(
        selectedDexTab, selectedStatus, selectedHabitat, selectedRarity, selectedSkill, selectedSort, caughtIds, intimacyMap
    ) {
        val base = sourceList.filter { m ->
            val isCaught = caughtIds.contains(m.id)
            val statusOk = when (selectedStatus) {
                "取得済" -> isCaught
                "未取得" -> !isCaught
                else -> true
            }
            val habitatOk = selectedHabitat == "すべて" || m.habitat == selectedHabitat
            val rarityOk = selectedRarity == "すべて" || m.rarity == selectedRarity
            val skillOk = selectedSkill == "すべて" || (isCaught && m.skillType == selectedSkill)
            statusOk && habitatOk && rarityOk && skillOk
        }
        when (selectedSort) {
            "レア度順" -> base.sortedWith(compareByDescending<BrainrotMonster> { rarityRank(it.rarity) }.thenBy { it.no })
            "親密度順" -> base.sortedWith(compareByDescending<BrainrotMonster> { intimacyMap[it.id] ?: 0 }.thenBy { it.no })
            else -> base.sortedBy { it.no }
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Column {
                val totalDex = MasterData.brainrots.size
                val normalCaught = MasterData.brainrots.count { caughtIds.contains(it.id) }
                val exCaught = ALL_EX_MONSTERS.count { caughtIds.contains(it.id) }
                val pct = if (totalDex > 0) ((normalCaught * 100.0) / totalDex).toInt() else 0
                Text(
                    "📖 ブレインロット図鑑 ($normalCaught/$totalDex・${pct}%)",
                    fontSize = 17.sp,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    "称号: ${dexTitleFor(normalCaught, totalDex, defeatedSecretBoss)}",
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    color = if (defeatedSecretBoss) Color(0xFFDB2777) else Color(0xFFD97706)
                )
                Spacer(modifier = Modifier.height(4.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    FilterChip(
                        selected = selectedDexTab == "通常",
                        onClick = { selectedDexTab = "通常" },
                        label = { Text("📖 通常 ($normalCaught/$totalDex)", fontSize = 11.sp) }
                    )
                    FilterChip(
                        selected = selectedDexTab == "EX",
                        onClick = { selectedDexTab = "EX" },
                        label = { Text("🌟 EX ($exCaught/${ALL_EX_MONSTERS.size})", fontSize = 11.sp) }
                    )
                }
                if (totalDex > 0 && normalCaught >= totalDex) {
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
                // 1段目：所持状況フィルター ＋ 詳細絞り込みトグル
                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    items(listOf("すべて", "取得済", "未取得")) { tab ->
                        FilterChip(
                            selected = selectedStatus == tab,
                            onClick = { selectedStatus = tab },
                            label = { Text(tab, fontSize = 10.sp) }
                        )
                    }
                    item {
                        FilterChip(
                            selected = showDetailFilters || activeDetailCount > 0,
                            onClick = { showDetailFilters = !showDetailFilters },
                            label = {
                                val badge = if (activeDetailCount > 0) "($activeDetailCount)" else ""
                                Text(if (showDetailFilters) "▲絞り込み$badge" else "⚙️絞り込み$badge", fontSize = 10.sp)
                            }
                        )
                    }
                }

                // 詳細絞り込みパネル（生息・レアリティ・スキル・並び替え）
                if (showDetailFilters) {
                    Spacer(modifier = Modifier.height(4.dp))
                    Surface(
                        color = MaterialTheme.colorScheme.surfaceVariant,
                        shape = RoundedCornerShape(8.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(6.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            // 生息エリア
                            LazyRow(
                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                item { Text("生息:", fontSize = 10.sp, fontWeight = FontWeight.Bold) }
                                items(listOf("すべて", "街", "ジャングル")) { h ->
                                    FilterChip(
                                        selected = selectedHabitat == h,
                                        onClick = { selectedHabitat = h },
                                        label = { Text(h, fontSize = 10.sp) }
                                    )
                                }
                            }
                            // レアリティ
                            LazyRow(
                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                item { Text("レア:", fontSize = 10.sp, fontWeight = FontWeight.Bold) }
                                items(listOf("すべて", "N", "R", "SR", "SSR")) { r ->
                                    FilterChip(
                                        selected = selectedRarity == r,
                                        onClick = { selectedRarity = r },
                                        label = { Text(r, fontSize = 10.sp) }
                                    )
                                }
                            }
                            // お供スキル（取得済から検索）
                            val skillOptions = listOf(
                                "すべて" to "すべて",
                                "ATK" to "攻撃",
                                "HP" to "HP",
                                "COIN" to "コイン",
                                "XP" to "XP",
                                "REGEN" to "回復"
                            )
                            LazyRow(
                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                item { Text("スキル:", fontSize = 10.sp, fontWeight = FontWeight.Bold) }
                                items(skillOptions) { (key, label) ->
                                    FilterChip(
                                        selected = selectedSkill == key,
                                        onClick = { selectedSkill = key },
                                        label = { Text(label, fontSize = 10.sp) }
                                    )
                                }
                            }
                            // 並び替え ＋ リセット
                            LazyRow(
                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                item { Text("並び:", fontSize = 10.sp, fontWeight = FontWeight.Bold) }
                                items(listOf("No.順", "レア度順", "親密度順")) { s ->
                                    FilterChip(
                                        selected = selectedSort == s,
                                        onClick = { selectedSort = s },
                                        label = { Text(s, fontSize = 10.sp) }
                                    )
                                }
                                if (selectedStatus != "すべて" || activeDetailCount > 0) {
                                    item {
                                        TextButton(
                                            onClick = {
                                                selectedStatus = "すべて"
                                                selectedHabitat = "すべて"
                                                selectedRarity = "すべて"
                                                selectedSkill = "すべて"
                                                selectedSort = "No.順"
                                            },
                                            contentPadding = PaddingValues(horizontal = 6.dp, vertical = 0.dp)
                                        ) {
                                            Text("リセット", fontSize = 10.sp, color = Color(0xFFDC2626))
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = "表示中: ${filteredList.size}件",
                    fontSize = 10.sp,
                    color = Color.Gray
                )
            }
        },
        text = {
            if (filteredList.isEmpty()) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text("条件に一致するブレインロットがいません", fontSize = 12.sp, color = Color.Gray)
                    Spacer(modifier = Modifier.height(8.dp))
                    OutlinedButton(onClick = {
                        selectedStatus = "すべて"
                        selectedHabitat = "すべて"
                        selectedRarity = "すべて"
                        selectedSkill = "すべて"
                        selectedSort = "No.順"
                    }) {
                        Text("絞り込みをリセット", fontSize = 11.sp)
                    }
                }
            } else {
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
                    if (!isMax) {
                        val pts = (intimacyPointsMap[m.id] ?: 0).coerceIn(0, INTIMACY_POINTS_PER_LEVEL - 1)
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = "次の親密度+1まで: $pts / $INTIMACY_POINTS_PER_LEVEL pt（お供に設定中のみ増加）",
                            fontSize = 10.sp,
                            color = Color.Gray
                        )
                    }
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
                            if (m.isEx && m.creatorName.isNotEmpty()) {
                                Text(
                                    "✨ 考案: ${m.creatorName}（${m.implementedMonth}）",
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = Color(0xFFDB2777)
                                )
                            }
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
        SfxManager.playAttack()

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
            val coinBase = (monster.rewardCoins * 0.6 * (1.0 + playerStats.companionCoinPercent / 100.0)).roundToInt().coerceAtLeast(1)
            val coinPreview = if (playerStats.xpBoostBattlesLeft > 0) "${coinBase * 2}🪙 (2倍!)" else "${coinBase}🪙"
            battleLog = "${playerStats.equippedWeapon.name} で ${dmg} ダメージ！\n勝利！ ${monster.name} をゲットした！\n(+$coinPreview)"
            battleState = "WIN"
            SfxManager.playVictory()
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
    onAddSugorokuDice: (Int) -> Unit,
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

                        Button(
                            onClick = {
                                onAddSugorokuDice(5)
                                feedback = "🎲 すごろくサイコロを +5 しました"
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF7C3AED)),
                            modifier = Modifier.fillMaxWidth()
                        ) { Text("🎲 すごろくサイコロ +5 (現在: ${stats.sugorokuDice}個)", fontSize = 12.sp) }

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


@Composable
fun SaveRouteDialog(
    savedRoutes: List<SavedRoute>,
    onSave: (slot: Int, name: String) -> Unit,
    onDelete: (slot: Int) -> Unit,
    onDismiss: () -> Unit
) {
    val defaultSlot = (0..2).firstOrNull { s -> savedRoutes.none { it.slot == s } } ?: 0
    var selectedSlot by remember { mutableStateOf(defaultSlot) }
    var routeName by remember {
        mutableStateOf(
            savedRoutes.find { it.slot == defaultSlot }?.name ?: when (defaultSlot) {
                0 -> "通勤"
                1 -> "通学"
                else -> "自宅"
            }
        )
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text("⭐ いつもの経路に登録 (最大3件)", fontSize = 16.sp, fontWeight = FontWeight.Bold)
        },
        text = {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text("保存先スロットを選択:", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    (0..2).forEach { slot ->
                        val existing = savedRoutes.find { it.slot == slot }
                        val label = existing?.name ?: "枠${slot + 1}(空)"
                        FilterChip(
                            selected = selectedSlot == slot,
                            onClick = {
                                selectedSlot = slot
                                routeName = existing?.name ?: when (slot) {
                                    0 -> "通勤"
                                    1 -> "通学"
                                    else -> "自宅"
                                }
                            },
                            label = { Text(label, fontSize = 11.sp) }
                        )
                    }
                }

                Text("プリセット名:", fontSize = 11.sp, color = Color.Gray)
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf("通勤", "通学", "自宅", "駅").forEach { preset ->
                        AssistChip(
                            onClick = { routeName = preset },
                            label = { Text(preset, fontSize = 11.sp) }
                        )
                    }
                }

                OutlinedTextField(
                    value = routeName,
                    onValueChange = { if (it.length <= 10) routeName = it },
                    label = { Text("経路の名前 (10文字以内)", fontSize = 12.sp) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                val existingInSlot = savedRoutes.find { it.slot == selectedSlot }
                if (existingInSlot != null) {
                    OutlinedButton(
                        onClick = {
                            onDelete(selectedSlot)
                            onDismiss()
                        },
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = Color(0xFFDC2626)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("🗑️ 「${existingInSlot.name}」を削除する", fontSize = 11.sp)
                    }
                }
            }
        },
        confirmButton = {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                TextButton(onClick = onDismiss) { Text("キャンセル") }
                Button(onClick = {
                    onSave(selectedSlot, routeName)
                    onDismiss()
                }) {
                    Text("この目的地を登録")
                }
            }
        }
    )
}


@Composable
fun SugorokuEventDialog(
    stats: PlayerStats,
    canClaimDailyAdDice: Boolean,
    onRollResult: (roll: Int) -> Pair<String, Boolean>?,
    onClaimDailyAdDice: (onResult: (String) -> Unit) -> Unit,
    onOpenDex: () -> Unit,
    onDismiss: () -> Unit
) {
    var isRolling by remember { mutableStateOf(false) }
    var rollingFace by remember { mutableStateOf(1) }
    var feedbackMsg by remember { mutableStateOf<String?>(null) }
    var reachedGoal by remember { mutableStateOf(false) }

    val remainStepsForNextDice = SUGOROKU_STEPS_PER_DICE - (stats.totalSteps % SUGOROKU_STEPS_PER_DICE)
    val playerIcon = stats.companionMonster?.emoji ?: "🧭"

    LaunchedEffect(isRolling) {
        if (isRolling) {
            for (step in 1..8) {
                rollingFace = Random.nextInt(1, 7)
                SfxManager.playGachaTick(step)
                delay(85L)
            }
            val finalRoll = Random.nextInt(1, 7)
            rollingFace = finalRoll
            val res = onRollResult(finalRoll)
            if (res != null) {
                feedbackMsg = res.first
                reachedGoal = res.second
                if (res.second) SfxManager.playVictory() else SfxManager.playCoin()
            }
            isRolling = false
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
                    Text("🎲 お散歩すごろくイベント", fontSize = 16.sp, fontWeight = FontWeight.Bold)
                    Text(
                        text = "🎲 ${stats.sugorokuDice}個",
                        fontSize = 15.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = Color(0xFF7C3AED)
                    )
                }
                Text(
                    text = "ゴール報酬: ${EX_EVENT_MONSTER.emoji}[EX] ${EX_EVENT_MONSTER.name}（${stats.sugorokuLaps}周達成）",
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color(0xFFDB2777)
                )
                Text(
                    text = "あと ${remainStepsForNextDice}歩 でサイコロ+1（${SUGOROKU_STEPS_PER_DICE}歩ごと）",
                    fontSize = 10.sp,
                    color = Color.Gray
                )
            }
        },
        text = {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                // 20マス＋スタートを5列グリッド風で表示
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    SUGOROKU_BOARD.chunked(5).forEach { rowTiles ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            rowTiles.forEach { tile ->
                                val isHere = stats.sugorokuPos == tile.index
                                val isGoal = tile.type == "GOAL"
                                val bg = when {
                                    isHere -> Color(0xFFDDD6FE)
                                    isGoal -> Color(0xFFFCE7F3)
                                    tile.index < stats.sugorokuPos -> Color(0xFFF3F4F6)
                                    else -> Color.White
                                }
                                val borderCol = when {
                                    isHere -> Color(0xFF7C3AED)
                                    isGoal -> Color(0xFFDB2777)
                                    else -> Color.LightGray
                                }
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(48.dp)
                                        .clip(RoundedCornerShape(6.dp))
                                        .background(bg)
                                        .border(if (isHere || isGoal) 2.dp else 1.dp, borderCol, RoundedCornerShape(6.dp))
                                        .padding(2.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                        Text(
                                            text = if (isHere) playerIcon else tile.emoji,
                                            fontSize = 16.sp
                                        )
                                        Text(
                                            text = if (tile.index == 0) "S" else if (isGoal) "GOAL" else "${tile.index}.${tile.label}",
                                            fontSize = 7.sp,
                                            fontWeight = if (isHere || isGoal) FontWeight.Bold else FontWeight.Normal,
                                            maxLines = 1
                                        )
                                    }
                                }
                            }
                            repeat(5 - rowTiles.size) {
                                Spacer(modifier = Modifier.weight(1f))
                            }
                        }
                    }
                }

                // サイコロ演出／結果メッセージ
                if (isRolling) {
                    Card(
                        colors = CardDefaults.cardColors(containerColor = Color(0xFFF5F3FF)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .border(1.5.dp, Color(0xFF7C3AED), RoundedCornerShape(10.dp))
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(10.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text("🎲 $rollingFace", fontSize = 26.sp, fontWeight = FontWeight.ExtraBold, color = Color(0xFF7C3AED))
                            Text("サイコロを振っています…", fontSize = 11.sp, color = Color(0xFF5B21B6))
                        }
                    }
                } else if (feedbackMsg != null) {
                    Card(
                        colors = CardDefaults.cardColors(
                            containerColor = if (reachedGoal) Color(0xFFFDF2F8) else Color(0xFFECFDF5)
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .border(
                                1.5.dp,
                                if (reachedGoal) Color(0xFFDB2777) else Color(0xFF10B981),
                                RoundedCornerShape(10.dp)
                            )
                    ) {
                        Column(modifier = Modifier.padding(8.dp)) {
                            Text(
                                text = feedbackMsg!!,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                color = if (reachedGoal) Color(0xFF9D174D) else Color(0xFF047857)
                            )
                            if (reachedGoal) {
                                Spacer(modifier = Modifier.height(6.dp))
                                Button(
                                    onClick = {
                                        onDismiss()
                                        onOpenDex()
                                    },
                                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFDB2777)),
                                    modifier = Modifier.fillMaxWidth(),
                                    contentPadding = PaddingValues(vertical = 4.dp)
                                ) {
                                    Text("🌟 EX図鑑で確認する", fontSize = 11.sp)
                                }
                            }
                        }
                    }
                }

                // アクションボタン
                Button(
                    onClick = {
                        reachedGoal = false
                        isRolling = true
                    },
                    enabled = stats.sugorokuDice > 0 && !isRolling,
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF7C3AED)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = if (stats.sugorokuDice > 0) "🎲 サイコロを振る (残${stats.sugorokuDice}個)" else "🎲 サイコロがありません（歩いて貯めよう！）",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold
                    )
                }

                if (canClaimDailyAdDice) {
                    OutlinedButton(
                        onClick = {
                            onClaimDailyAdDice { msg ->
                                feedbackMsg = msg
                                reachedGoal = false
                            }
                        },
                        enabled = !isRolling,
                        modifier = Modifier.fillMaxWidth(),
                        contentPadding = PaddingValues(vertical = 4.dp)
                    ) {
                        Text(
                            text = if (stats.hasAdSkipPass) "👑 パス特典：今日のボーナスサイコロ+1（広告なし）"
                            else "🎬 動画広告を見て今日のサイコロ+1（1日1回）",
                            fontSize = 10.sp
                        )
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text("閉じる") }
        }
    )
}
