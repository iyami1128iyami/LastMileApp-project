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
import androidx.compose.foundation.Canvas
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay
import kotlin.math.roundToInt
import kotlin.random.Random

@Composable
fun UserEventDialog(
    stats: PlayerStats,
    ideas: List<UserBrainrotIdea>,
    votedIds: Set<String>,
    hasClaimedSubmitBonus: Boolean,
    onVoteIdea: (UserBrainrotIdea) -> String?,
    onSubmitIdea: (
        name: String,
        englishName: String,
        habitat: String,
        motif: String,
        description: String,
        emoji: String,
        skillType: String,
        skillName: String,
        authorName: String
    ) -> String,
    onDismiss: () -> Unit
) {
    val schedule = remember { currentUserEventSchedule() }
    var selectedTab by remember { mutableStateOf("投票") } // 投票, 応募する
    var feedbackMsg by remember { mutableStateOf<String?>(null) }

    // 応募フォーム入力ステート
    var ideaName by remember { mutableStateOf("") }
    var ideaEnglishName by remember { mutableStateOf("") }
    var ideaHabitat by remember { mutableStateOf("街") }
    var ideaMotif by remember { mutableStateOf("") }
    var ideaDesc by remember { mutableStateOf("") }
    var ideaEmoji by remember { mutableStateOf("🧋") }
    var ideaSkillType by remember { mutableStateOf("COIN") }
    var ideaSkillName by remember { mutableStateOf("") }
    var ideaAuthor by remember { mutableStateOf("") }

    val emojiChoices = listOf("🧋", "🍈", "🚃", "🍙", "🍜", "🍕", "🦖", "🛸", "🎸", "🦊", "🍦", "⚡")
    val skillChoices = listOf(
        "ATK" to "攻撃力UP",
        "HP" to "最大HPUP",
        "COIN" to "報酬コインUP",
        "XP" to "移動XPUP",
        "REGEN" to "毎ターン回復"
    )

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Column {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("🗳️ 3ヶ月周期キャラ総選挙", fontSize = 16.sp, fontWeight = FontWeight.Bold)
                    Surface(
                        color = Color(0xFFFCE7F3),
                        shape = RoundedCornerShape(8.dp)
                    ) {
                        Text(
                            text = "残り${schedule.daysRemaining}日",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = Color(0xFFDB2777),
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                        )
                    }
                }
                Text(
                    text = "${schedule.title}（${schedule.periodText}）",
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color(0xFF7C3AED)
                )
                Text(
                    text = "${schedule.phaseLabel}｜1位は${schedule.implementTarget}",
                    fontSize = 10.sp,
                    color = Color(0xFF4B5563)
                )
                Spacer(modifier = Modifier.height(6.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    FilterChip(
                        selected = selectedTab == "投票",
                        onClick = {
                            selectedTab = "投票"
                            feedbackMsg = null
                        },
                        label = { Text("👑 候補一覧＆投票 (${ideas.size})", fontSize = 11.sp) }
                    )
                    FilterChip(
                        selected = selectedTab == "応募する",
                        onClick = {
                            selectedTab = "応募する"
                            feedbackMsg = null
                        },
                        label = {
                            Text(
                                if (hasClaimedSubmitBonus) "✏️ アイデア応募" else "✏️ 応募(+50🪙)",
                                fontSize = 11.sp
                            )
                        }
                    )
                }
            }
        },
        text = {
            Column(modifier = Modifier.fillMaxWidth()) {
                feedbackMsg?.let { msg ->
                    Card(
                        colors = CardDefaults.cardColors(containerColor = Color(0xFFECFDF5)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .border(1.5.dp, Color(0xFF10B981), RoundedCornerShape(10.dp))
                    ) {
                        Text(
                            text = msg,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color(0xFF047857),
                            modifier = Modifier.padding(8.dp)
                        )
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                }

                if (selectedTab == "投票") {
                    Text(
                        text = "気になるアイデアに投票しよう！（1票ごとに参加報酬 +10🪙）",
                        fontSize = 10.sp,
                        color = Color.Gray
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    LazyColumn(
                        modifier = Modifier.heightIn(max = 320.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        items(ideas.withIndex().toList()) { (idx, idea) ->
                            val rank = idx + 1
                            val isVoted = votedIds.contains(idea.id)
                            val rankBadge = when (rank) {
                                1 -> "🥇1位"
                                2 -> "🥈2位"
                                3 -> "🥉3位"
                                else -> "${rank}位"
                            }
                            Card(
                                colors = CardDefaults.cardColors(
                                    containerColor = if (rank == 1) Color(0xFFFFFBEB) else Color.White
                                ),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .border(
                                        if (rank == 1) 2.dp else 1.dp,
                                        if (rank == 1) Color(0xFFF59E0B) else Color.LightGray,
                                        RoundedCornerShape(10.dp)
                                    )
                            ) {
                                Column(modifier = Modifier.padding(8.dp)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            modifier = Modifier.weight(1f)
                                        ) {
                                            Text(idea.emoji, fontSize = 26.sp, modifier = Modifier.padding(end = 8.dp))
                                            Column {
                                                Row(verticalAlignment = Alignment.CenterVertically) {
                                                    Text(
                                                        text = "$rankBadge ",
                                                        fontSize = 11.sp,
                                                        fontWeight = FontWeight.ExtraBold,
                                                        color = if (rank == 1) Color(0xFFD97706) else Color(0xFF4B5563)
                                                    )
                                                    Text(
                                                        text = idea.name,
                                                        fontSize = 13.sp,
                                                        fontWeight = FontWeight.Bold
                                                    )
                                                }
                                                Text(
                                                    text = "考案: ${idea.authorName}｜${idea.habitat}タイプ",
                                                    fontSize = 10.sp,
                                                    color = Color(0xFF6B7280)
                                                )
                                            }
                                        }
                                        Button(
                                            onClick = {
                                                val msg = onVoteIdea(idea)
                                                if (msg != null) {
                                                    SfxManager.playCoin()
                                                    feedbackMsg = msg
                                                }
                                            },
                                            enabled = !isVoted,
                                            colors = ButtonDefaults.buttonColors(
                                                containerColor = if (isVoted) Color.Gray else Color(0xFFDB2777)
                                            ),
                                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp)
                                        ) {
                                            Text(
                                                text = if (isVoted) "✓ ${idea.votes}票" else "❤️投票 (${idea.votes})",
                                                fontSize = 11.sp,
                                                fontWeight = FontWeight.Bold
                                            )
                                        }
                                    }
                                    Spacer(modifier = Modifier.height(4.dp))
                                    Text(
                                        text = "モチーフ: ${idea.motif}｜案スキル: ${idea.skillName}",
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = Color(0xFF7C3AED)
                                    )
                                    Text(
                                        text = idea.description,
                                        fontSize = 11.sp,
                                        color = Color(0xFF374151)
                                    )
                                }
                            }
                        }
                    }
                } else {
                    LazyColumn(
                        modifier = Modifier.heightIn(max = 330.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        item {
                            Surface(
                                color = Color(0xFFF5F3FF),
                                shape = RoundedCornerShape(8.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    text = if (hasClaimedSubmitBonus) {
                                        "✨ 採用されるとあなたの考案者名入りでEX図鑑＆すごろく報酬に実装されます！"
                                    } else {
                                        "🎁 今期の初回応募で 🪙50 ＋ 🎲サイコロ1個 を即プレゼント！"
                                    },
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = Color(0xFF5B21B6),
                                    modifier = Modifier.padding(8.dp)
                                )
                            }
                        }

                        item {
                            OutlinedTextField(
                                value = ideaName,
                                onValueChange = { if (it.length <= 20) ideaName = it },
                                label = { Text("キャラ名 *（例: タピオカ・サムライ）", fontSize = 11.sp) },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth()
                            )
                        }

                        item {
                            OutlinedTextField(
                                value = ideaMotif,
                                onValueChange = { if (it.length <= 30) ideaMotif = it },
                                label = { Text("モチーフ *（例: タピオカ × 武士）", fontSize = 11.sp) },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth()
                            )
                        }

                        item {
                            Text("アイコン絵文字を選択:", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                            LazyRow(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                items(emojiChoices) { em ->
                                    FilterChip(
                                        selected = ideaEmoji == em,
                                        onClick = { ideaEmoji = em },
                                        label = { Text(em, fontSize = 16.sp) }
                                    )
                                }
                            }
                        }

                        item {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Text("生息エリア:", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                listOf("街", "ジャングル").forEach { hab ->
                                    FilterChip(
                                        selected = ideaHabitat == hab,
                                        onClick = { ideaHabitat = hab },
                                        label = { Text(hab, fontSize = 11.sp) }
                                    )
                                }
                            }
                        }

                        item {
                            Text("希望お供スキル:", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                            LazyRow(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                items(skillChoices) { (key, label) ->
                                    FilterChip(
                                        selected = ideaSkillType == key,
                                        onClick = { ideaSkillType = key },
                                        label = { Text(label, fontSize = 10.sp) }
                                    )
                                }
                            }
                        }

                        item {
                            OutlinedTextField(
                                value = ideaSkillName,
                                onValueChange = { if (it.length <= 18) ideaSkillName = it },
                                label = { Text("スキル名（例: ブラックパール斬り）", fontSize = 11.sp) },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth()
                            )
                        }

                        item {
                            OutlinedTextField(
                                value = ideaDesc,
                                onValueChange = { if (it.length <= 120) ideaDesc = it },
                                label = { Text("特徴・解説 *（120文字以内）", fontSize = 11.sp) },
                                maxLines = 3,
                                modifier = Modifier.fillMaxWidth()
                            )
                        }

                        item {
                            OutlinedTextField(
                                value = ideaAuthor,
                                onValueChange = { if (it.length <= 16) ideaAuthor = it },
                                label = { Text("考案者ニックネーム（図鑑に表示）", fontSize = 11.sp) },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth()
                            )
                        }

                        item {
                            val canSubmit = ideaName.isNotBlank() && ideaMotif.isNotBlank() && ideaDesc.isNotBlank()
                            Button(
                                onClick = {
                                    val msg = onSubmitIdea(
                                        ideaName,
                                        ideaEnglishName,
                                        ideaHabitat,
                                        ideaMotif,
                                        ideaDesc,
                                        ideaEmoji,
                                        ideaSkillType,
                                        ideaSkillName,
                                        ideaAuthor
                                    )
                                    SfxManager.playVictory()
                                    feedbackMsg = msg
                                    ideaName = ""
                                    ideaEnglishName = ""
                                    ideaMotif = ""
                                    ideaDesc = ""
                                    ideaSkillName = ""
                                    selectedTab = "投票"
                                },
                                enabled = canSubmit,
                                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF7C3AED)),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text("🚀 このアイデアを応募する！", fontSize = 13.sp, fontWeight = FontWeight.Bold)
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
fun PlayerMenuDialog(
    stats: PlayerStats,
    bgmEnabled: Boolean,
    onToggleBgm: () -> Boolean,
    onToggleSkipCaught: () -> Boolean,
    onOpenDebug: () -> Unit,
    onSetCompanion: (String?) -> Unit,
    onEquipWeapon: (String) -> Unit,
    onUpgradeWithDuplicate: (String) -> String?,
    onAdRetryUpgrade: (weaponId: String, onResult: (String) -> Unit) -> Unit,
    onSelectTitle: (String?) -> Unit,
    onOpenDex: () -> Unit,
    onDismiss: () -> Unit
) {
    var selectedTab by remember { mutableStateOf("お供") } // お供, 装備, 称号, アイテム
    var feedbackMsg by remember { mutableStateOf<String?>(null) }
    var failedRetryWeaponId by remember { mutableStateOf<String?>(null) }
    var isUpgrading by remember { mutableStateOf(false) }
    var upgradeStep by remember { mutableStateOf(0) }
    var pendingUpgradeMsg by remember { mutableStateOf<String?>(null) }
    var pendingRetryWeaponId by remember { mutableStateOf<String?>(null) }

    fun finishMenuUpgradeEffect() {
        val msg = pendingUpgradeMsg
        feedbackMsg = msg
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
            if (isUpgrading) finishMenuUpgradeEffect()
        }
    }

    LaunchedEffect(feedbackMsg, failedRetryWeaponId) {
        if (feedbackMsg != null && failedRetryWeaponId == null) {
            delay(3500L)
            feedbackMsg = null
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
                    Text("🎒 冒険者メニュー", fontSize = 16.sp, fontWeight = FontWeight.Bold)
                    OutlinedButton(
                        onClick = {
                            onDismiss()
                            onOpenDex()
                        },
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp),
                        modifier = Modifier.height(28.dp)
                    ) {
                        Text("📖 図鑑 (${stats.normalCaughtCount}/${MasterData.brainrots.size})", fontSize = 10.sp, fontWeight = FontWeight.Bold)
                    }
                }
                Text(
                    text = "Lv.${stats.level} / 🪙${stats.coins}｜称号: ${stats.dexTitle}",
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color(0xFF7C3AED)
                )
                Spacer(modifier = Modifier.height(6.dp))
                LazyRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    items(listOf("お供", "装備", "称号", "アイテム", "設定")) { tab ->
                        FilterChip(
                            selected = selectedTab == tab,
                            onClick = {
                                selectedTab = tab
                                feedbackMsg = null
                                failedRetryWeaponId = null
                            },
                            label = { Text(tab, fontSize = 11.sp) }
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
                        onSkip = { finishMenuUpgradeEffect() }
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                } else {
                    feedbackMsg?.let { msg ->
                        val isFail = msg.contains("失敗")
                        val isSuccess = msg.contains("成功")
                        val cardBg = when {
                            isSuccess -> Color(0xFFECFDF5)
                            isFail -> Color(0xFFFEF2F2)
                            else -> Color(0xFFEFF6FF)
                        }
                        val borderCol = when {
                            isSuccess -> Color(0xFF10B981)
                            isFail -> Color(0xFFEF4444)
                            else -> Color(0xFF3B82F6)
                        }
                        val textCol = when {
                            isSuccess -> Color(0xFF047857)
                            isFail -> Color(0xFFB91C1C)
                            else -> Color(0xFF1D4ED8)
                        }
                        Card(
                            colors = CardDefaults.cardColors(containerColor = cardBg),
                            modifier = Modifier
                                .fillMaxWidth()
                                .border(1.5.dp, borderCol, RoundedCornerShape(10.dp))
                                .clickable { feedbackMsg = null; failedRetryWeaponId = null }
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
                                                    feedbackMsg = resultMsg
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

                when (selectedTab) {
                    "お供" -> {
                        val comp = stats.companionMonster
                        Surface(
                            color = Color(0xFFFFFBEB),
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .border(1.dp, Color(0xFFF59E0B), RoundedCornerShape(10.dp))
                        ) {
                            Row(
                                modifier = Modifier.padding(8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                if (comp != null) {
                                    MonsterAvatar(monster = comp, size = 44.dp, borderWidth = 2.dp, emojiFontSize = 22.sp)
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        val intimacy = stats.currentCompanionIntimacy
                                        val pts = stats.currentCompanionIntimacyPoints
                                        Text("現在のお供: ${comp.name}", fontWeight = FontWeight.Bold, fontSize = 12.sp)
                                        Text(
                                            "❤️親密度 $intimacy/$MAX_INTIMACY（次まで $pts/$INTIMACY_POINTS_PER_LEVEL pt）",
                                            fontSize = 10.sp,
                                            color = Color(0xFFDB2777)
                                        )
                                        Text(
                                            "効果: ${companionSkillDesc(comp, intimacy)}",
                                            fontSize = 10.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = Color(0xFFB45309)
                                        )
                                    }
                                    TextButton(
                                        onClick = {
                                            onSetCompanion(null)
                                            feedbackMsg = "お供を外しました"
                                        },
                                        contentPadding = PaddingValues(horizontal = 4.dp)
                                    ) {
                                        Text("外す", fontSize = 11.sp, color = Color(0xFFDC2626))
                                    }
                                } else {
                                    Text(
                                        "お供が設定されていません。下のリストから捕獲済みキャラを選んで同行させよう！",
                                        fontSize = 11.sp,
                                        color = Color(0xFF92400E)
                                    )
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(6.dp))
                        val caughtList = (MasterData.brainrots + ALL_EX_MONSTERS)
                            .filter { stats.caughtMonsterIds.contains(it.id) }
                            .sortedWith(
                                compareByDescending<BrainrotMonster> { it.id == stats.companionMonsterId }
                                    .thenByDescending { stats.intimacyOf(it.id) }
                                    .thenBy { if (it.isEx) 1000 + it.no else it.no }
                            )

                        if (caughtList.isEmpty()) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 20.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Text("まだ捕獲したブレインロットがいません", fontSize = 12.sp, color = Color.Gray)
                                Spacer(modifier = Modifier.height(6.dp))
                                OutlinedButton(onClick = {
                                    onDismiss()
                                    onOpenDex()
                                }) {
                                    Text("📖 図鑑を見る", fontSize = 11.sp)
                                }
                            }
                        } else {
                            LazyColumn(
                                modifier = Modifier.heightIn(max = 260.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                items(caughtList) { m ->
                                    val isCurrent = stats.companionMonsterId == m.id
                                    val intimacy = stats.intimacyOf(m.id)
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .background(if (isCurrent) Color(0xFFFEF3C7) else Color.White, RoundedCornerShape(8.dp))
                                            .border(
                                                if (isCurrent) 2.dp else 1.dp,
                                                if (isCurrent) Color(0xFFD97706) else Color.LightGray,
                                                RoundedCornerShape(8.dp)
                                            )
                                            .clickable {
                                                onSetCompanion(if (isCurrent) null else m.id)
                                                feedbackMsg = if (isCurrent) "${m.name} をお供から外しました" else "⭐ ${m.name} をお供に設定しました！"
                                            }
                                            .padding(8.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        MonsterAvatar(monster = m, size = 40.dp, borderWidth = 1.5.dp, emojiFontSize = 20.sp)
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                "${if (isCurrent) "⭐" else ""}[${m.rarity}] ${m.name}",
                                                fontWeight = FontWeight.Bold,
                                                fontSize = 12.sp
                                            )
                                            Text(
                                                "❤️$intimacy/$MAX_INTIMACY｜${companionSkillDesc(m, intimacy)}",
                                                fontSize = 10.sp,
                                                color = Color(0xFF4B5563)
                                            )
                                        }
                                        Text(
                                            text = if (isCurrent) "同行中" else "選ぶ",
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = if (isCurrent) Color(0xFFD97706) else MaterialTheme.colorScheme.primary
                                        )
                                    }
                                }
                            }
                        }
                    }

                    "装備" -> {
                        Surface(
                            color = Color(0xFFEFF6FF),
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .border(1.dp, Color(0xFF3B82F6), RoundedCornerShape(10.dp))
                        ) {
                            val eq = stats.equippedWeapon
                            val eqLv = stats.equippedWeaponUpgradeLevel
                            Row(
                                modifier = Modifier.padding(8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        "装備中: ${eq.emoji} ${eq.name}${if (eqLv > 0) " (+$eqLv)" else ""}",
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 12.sp,
                                        color = Color(0xFF1E3A8A)
                                    )
                                    Text(
                                        "総合攻撃力 ATK: ${stats.totalAtk}（素手${stats.baseAtk} + 武器${eq.atkBonus + stats.equippedWeaponUpgrade} + お供${stats.companionAtkBonus}）",
                                        fontSize = 10.sp,
                                        color = Color(0xFF374151)
                                    )
                                }
                            }
                        }
                        Spacer(modifier = Modifier.height(6.dp))
                        Text("所持武器一覧（タップで装備変更）", fontSize = 11.sp, color = Color.Gray)
                        Spacer(modifier = Modifier.height(4.dp))

                        val ownedList = MasterData.weapons.filter { stats.ownedWeaponIds.contains(it.id) }
                            .sortedByDescending { it.atkBonus + stats.weaponUpgradeAtkOf(it.id) }

                        LazyColumn(
                            modifier = Modifier.heightIn(max = 260.dp),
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
                                        .background(if (isEquipped) Color(0xFFEFF6FF) else Color.White, RoundedCornerShape(8.dp))
                                        .border(
                                            width = if (isEquipped) 2.dp else 1.dp,
                                            color = if (isEquipped) MaterialTheme.colorScheme.primary else Color.LightGray,
                                            shape = RoundedCornerShape(8.dp)
                                        )
                                        .clickable {
                                            onEquipWeapon(w.id)
                                            feedbackMsg = "⚔️ 「${w.name}」を装備しました！"
                                        }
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
                                            enabled = !isUpgrading,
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

                    "称号" -> {
                        Text(
                            "解放済みの称号から好きなものをセットできます（現在 ${stats.unlockedTitles.size}個解放）",
                            fontSize = 11.sp,
                            color = Color.Gray
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        val titles = stats.unlockedTitles
                        LazyColumn(
                            modifier = Modifier.heightIn(max = 280.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            items(titles) { title ->
                                val isCurrentTitle = stats.dexTitle == title
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .background(if (isCurrentTitle) Color(0xFFF3E8FF) else Color.White, RoundedCornerShape(8.dp))
                                        .border(
                                            if (isCurrentTitle) 2.dp else 1.dp,
                                            if (isCurrentTitle) Color(0xFF7C3AED) else Color.LightGray,
                                            RoundedCornerShape(8.dp)
                                        )
                                        .clickable {
                                            onSelectTitle(title)
                                            feedbackMsg = "🏅 称号を「$title」に変更しました！"
                                        }
                                        .padding(10.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = title,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 13.sp,
                                        color = if (isCurrentTitle) Color(0xFF6D28D9) else Color(0xFF1F2937)
                                    )
                                    Text(
                                        text = if (isCurrentTitle) "設定中" else "変更する",
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = if (isCurrentTitle) Color(0xFF7C3AED) else Color.Gray
                                    )
                                }
                            }
                        }
                    }

                    "アイテム" -> {
                        val itemRows = listOf(
                            Triple("☕ カプチーノ回復薬", "バトル中にHPを全回復する", "${stats.potionCount}個"),
                            Triple("🌶️ 激辛タバスコ", "バトル中ずっと攻撃力1.5倍", "${stats.tabascoCount}個"),
                            Triple("⚡ スタン・ホットスポット", "次の敵の反撃を1ターン封じる", "${stats.stunCount}個"),
                            Triple("🎲 お散歩すごろくサイコロ", "500歩ごとに獲得・すごろくで使用", "${stats.sugorokuDice}個"),
                            Triple("🧭 未取得レーダー", "次の探索で未登録キャラ確定", if (stats.nextUncaughtRadar) "セット中" else "なし"),
                            Triple("✨ レア呼び寄せおこう", "次の探索でSR/SSR確定", if (stats.nextRareIncense) "セット中" else "なし"),
                            Triple("🗺️ 生息地フィルター", "次の探索エリアを指定", stats.nextHabitatFilter ?: "なし"),
                            Triple("👟 爆速スニーカーオイル", "バトル報酬コイン2倍効果", if (stats.xpBoostBattlesLeft > 0) "残${stats.xpBoostBattlesLeft}戦" else "なし"),
                            Triple("👑 広告スキップ＆快適パス", "広告なし再抽選＆復活・XP+20%・探索30分", if (stats.hasAdSkipPass) "有効中" else "未購入")
                        )
                        LazyColumn(
                            modifier = Modifier.heightIn(max = 290.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            items(itemRows) { (name, desc, countText) ->
                                val isActive = countText != "0個" && countText != "なし" && countText != "未購入"
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .background(if (isActive) Color(0xFFECFDF5) else Color(0xFFF9FAFB), RoundedCornerShape(8.dp))
                                        .border(1.dp, if (isActive) Color(0xFF10B981) else Color.LightGray, RoundedCornerShape(8.dp))
                                        .padding(8.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(name, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                                        Text(desc, fontSize = 10.sp, color = Color.Gray)
                                    }
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(
                                        text = countText,
                                        fontWeight = FontWeight.ExtraBold,
                                        fontSize = 12.sp,
                                        color = if (isActive) Color(0xFF047857) else Color.Gray
                                    )
                                }
                            }
                        }
                    }

                    "設定" -> {
                        var localBgm by remember { mutableStateOf(bgmEnabled) }
                        var localSkip by remember { mutableStateOf(stats.skipCaughtBattle) }

                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            // BGM ON/OFF
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .background(Color(0xFFF8FAFC), RoundedCornerShape(10.dp))
                                    .border(1.dp, Color.LightGray, RoundedCornerShape(10.dp))
                                    .clickable {
                                        localBgm = onToggleBgm()
                                        feedbackMsg = if (localBgm) "🔊 BGMをONにしました" else "🔇 BGMをOFFにしました"
                                    }
                                    .padding(10.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text("🔊 フィールド・バトルBGM", fontWeight = FontWeight.Bold, fontSize = 13.sp)
                                    Text("探索中とバトル中の音楽再生を切り替えます", fontSize = 10.sp, color = Color.Gray)
                                }
                                Switch(
                                    checked = localBgm,
                                    onCheckedChange = {
                                        localBgm = onToggleBgm()
                                        feedbackMsg = if (localBgm) "🔊 BGMをONにしました" else "🔇 BGMをOFFにしました"
                                    }
                                )
                            }

                            // 既得スキップ ON/OFF
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .background(Color(0xFFF8FAFC), RoundedCornerShape(10.dp))
                                    .border(1.dp, Color.LightGray, RoundedCornerShape(10.dp))
                                    .clickable {
                                        localSkip = onToggleSkipCaught()
                                        feedbackMsg = if (localSkip) "⚡ 既得スキップをONにしました" else "既得スキップをOFFにしました"
                                    }
                                    .padding(10.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text("⚡ 取得済みスキップ", fontWeight = FontWeight.Bold, fontSize = 13.sp)
                                    Text("図鑑登録済みキャラはタップで即決着します", fontSize = 10.sp, color = Color.Gray)
                                }
                                Switch(
                                    checked = localSkip,
                                    onCheckedChange = {
                                        localSkip = onToggleSkipCaught()
                                        feedbackMsg = if (localSkip) "⚡ 既得スキップをONにしました" else "既得スキップをOFFにしました"
                                    }
                                )
                            }

                            // デバッグモードボタン
                            if (DEBUG_MODE_ENABLED) {
                                Button(
                                    onClick = {
                                        onDismiss()
                                        onOpenDebug()
                                    },
                                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFDC2626)),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Text("🛠️ デバッグモードを開く", fontSize = 12.sp, fontWeight = FontWeight.Bold)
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

    LaunchedEffect(feedbackMessage, failedRetryWeaponId) {
        if (feedbackMessage != null && failedRetryWeaponId == null) {
            delay(3500L)
            feedbackMessage = null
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
                                .clickable { feedbackMessage = null; failedRetryWeaponId = null }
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

    LaunchedEffect(upgradeFeedback, failedRetryWeaponId) {
        if (upgradeFeedback != null && failedRetryWeaponId == null) {
            delay(3500L)
            upgradeFeedback = null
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
            for (step in 1..16) {
                rollingStep = step
                SfxManager.playGachaTick(step)
                val waitMs = when {
                    step <= 6 -> 85L
                    step <= 11 -> 115L
                    else -> 150L
                }
                delay(waitMs)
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
                                upgradeFeedback = null
                                failedRetryWeaponId = null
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
                                upgradeFeedback = null
                                failedRetryWeaponId = null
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
                    // 段階昇格演出：青(1-5) → 金(6-10) → 虹/確定昇格(11-16)
                    val stageLevel = when {
                        rollingStep <= 5 -> 1
                        rollingStep <= 10 -> if (topRarity in listOf("SR", "SSR")) 2 else 1
                        else -> when (topRarity) {
                            "SSR" -> 3
                            "SR"  -> 2
                            else  -> 1
                        }
                    }
                    val isReversal = (rollingStep == 6 && stageLevel >= 2) || (rollingStep == 11 && stageLevel == 3)
                    val stageBrush = when (stageLevel) {
                        3 -> Brush.linearGradient(
                            listOf(
                                Color(0xFFEF4444),
                                Color(0xFFF59E0B),
                                Color(0xFF10B981),
                                Color(0xFF3B82F6),
                                Color(0xFFA855F7)
                            )
                        )
                        2 -> Brush.linearGradient(listOf(Color(0xFFB45309), Color(0xFFF59E0B), Color(0xFFFDE047)))
                        else -> Brush.linearGradient(listOf(Color(0xFF1E3A8A), Color(0xFF2563EB), Color(0xFF38BDF8)))
                    }
                    val stageBorder = when (stageLevel) {
                        3 -> Color(0xFFFDE047)
                        2 -> Color(0xFFF59E0B)
                        else -> Color(0xFF60A5FA)
                    }
                    val orbIcons = when (stageLevel) {
                        3 -> listOf("🌈", "👑", "💎", "✨", "🔥", "⚡")
                        2 -> listOf("🌟", "✨", "⚔️", "💛", "🔥")
                        else -> listOf("🔮", "💠", "✨", "⚔️")
                    }
                    val orbIcon = orbIcons[rollingStep % orbIcons.size]
                    val cutInTitle = when {
                        isReversal && stageLevel == 3 -> "⚡ 昇格カットイン！！虹色オーブ覚醒！！ ⚡"
                        isReversal && stageLevel == 2 -> "✨ 昇格演出！！黄金の輝きへ変化！！ ✨"
                        rollingStep >= 13 && topRarity == "SSR" -> "🌈【SSR確定】伝説の武器が降臨する…！！"
                        rollingStep >= 13 && topRarity == "SR"  -> "🌟【SR以上確定】強い魔力を感じる…！！"
                        stageLevel == 3 -> "🌈 虹色の奔流が溢れ出す！！"
                        stageLevel == 2 -> "✨ 金色のオーラが共鳴している…！"
                        else -> "🔮 召喚陣に魔力をチャージ中…"
                    }
                    val pulseScale = if (rollingStep % 2 == 0) 1.0f else 0.85f

                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .background(stageBrush)
                            .border(if (stageLevel == 3) 3.dp else 2.dp, stageBorder, RoundedCornerShape(14.dp))
                            .padding(14.dp)
                    ) {
                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(if (stageLevel >= 2) "✨" else "🔹", fontSize = 18.sp)
                                Box(
                                    modifier = Modifier
                                        .size((54 * pulseScale).dp)
                                        .clip(CircleShape)
                                        .background(Color.White.copy(alpha = 0.25f))
                                        .border(2.dp, Color.White, CircleShape),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(orbIcon, fontSize = 30.sp)
                                }
                                Text(if (stageLevel >= 2) "✨" else "🔹", fontSize = 18.sp)
                            }
                            Spacer(modifier = Modifier.height(6.dp))
                            Surface(
                                color = Color.Black.copy(alpha = 0.55f),
                                shape = RoundedCornerShape(8.dp)
                            ) {
                                Text(
                                    text = cutInTitle,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = if (stageLevel == 3) Color(0xFFFDE047) else Color.White,
                                    textAlign = TextAlign.Center,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                )
                            }
                            Spacer(modifier = Modifier.height(6.dp))
                            LinearProgressIndicator(
                                progress = { rollingStep / 16f },
                                color = Color.White,
                                trackColor = Color.Black.copy(alpha = 0.3f),
                                modifier = Modifier.fillMaxWidth().height(7.dp).clip(CircleShape)
                            )
                            Spacer(modifier = Modifier.height(2.dp))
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
                                Text("演出スキップ >>", fontSize = 11.sp, color = Color.White)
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
                                .clickable { upgradeFeedback = null; failedRetryWeaponId = null }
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
private fun PixelMonsterCanvas(monster: BrainrotMonster, isHitFlash: Boolean, modifier: Modifier = Modifier) {
    // 16x16 レトロRPG風ドット絵スプライトをキャラの属性・モチーフに応じて自動描画
    val primaryColor = rarityColorCompose(monster.rarity)
    val subColor = when (monster.habitat) {
        "街" -> Color(0xFFF59E0B)
        "ジャングル" -> Color(0xFF10B981)
        else -> Color(0xFFA855F7)
    }
    val spriteType = when {
        monster.id.contains("boss") || monster.no == 67 -> "BOSS"
        monster.motif.contains("サメ") || monster.motif.contains("シャチ") || monster.motif.contains("イルカ") || monster.motif.contains("クジラ") -> "SHARK"
        monster.motif.contains("カップ") || monster.motif.contains("カプチーノ") || monster.motif.contains("エスプレッソ") || monster.motif.contains("トイレ") -> "CUP"
        monster.motif.contains("サフール") || monster.motif.contains("丸太") || monster.motif.contains("サボテン") -> "LOG"
        monster.motif.contains("ワニ") || monster.motif.contains("ドラゴン") || monster.motif.contains("恐竜") -> "DRAGON"
        else -> "BEAST"
    }

    val pattern = remember(spriteType) {
        when (spriteType) {
            "BOSS" -> listOf(
                "....PPPPPPPP....",
                "..PPYYYYYYYYPP..",
                ".PPYYWWPPWWYYPP.",
                ".PYYYKKPPKKYYYP.",
                "PPYYYYYYYYYYYYPP",
                "PPYYPPPPPPPPYYPP",
                ".PPYYYYYYYYYYPP.",
                "..PPPPYYYYPPPP..",
                ".BBBBBBBBBBBBBB.",
                "BBYYBBBBBBBBYYBB",
                "BB..BBBBBBBB..BB",
                "....BBBBBBBB....",
                "...BBB....BBB...",
                "..BBBB....BBBB..",
                ".YYYYY....YYYYY.",
                "................"
            )
            "SHARK" -> listOf(
                ".......BB.......",
                "......BBBB......",
                "....BBBBBBBB....",
                "..BBBBBBBBBBBB..",
                ".BBBBWWBBBBBBBB.",
                "BBBBBWKBBBBBBBBB",
                "BBBBBBBBBBBBBBBB",
                "BBBBWWWWWWWWBBBB",
                ".BBBBWW..WWBBBB.",
                "..BBBBBBBBBBBB..",
                "...BBB.BB.BBB...",
                "...BBB.BB.BBB...",
                "..WWWW.WW.WWWW..",
                ".WWWWWWWWWWWWWW.",
                "................",
                "................"
            )
            "CUP" -> listOf(
                ".....WWWWWW.....",
                "....WWWWWWWW....",
                "...BBBBBBBBBB...",
                "..BBBBBBBBBBBB..",
                "..BBWWBBBBWWBB..",
                "..BBWKBBBBWKBB..",
                "..BBBBBBBBBBBB..",
                "..BBBBWWWWBBBB..",
                "...BBBBBBBBBB...",
                "....BBBBBBBB....",
                ".....PPPPPP.....",
                "....PPPPPPPP....",
                "...PPPPPPPPPP...",
                "....SS....SS....",
                "...WWW....WWW...",
                "................"
            )
            "LOG" -> listOf(
                "....BBBBBBBB....",
                "...BBBBBBBBBB...",
                "...BBBBBBBBBB...",
                "...BBWWBBWWBB...",
                "...BBWKBBWKBB...",
                "...BBBBBBBBBB...",
                ".BBBBWWWWWWBBBB.",
                "BB.BBBBBBBBBB.BB",
                "BB.BBBBBBBBBB.BB",
                "...BBBBBBBBBB...",
                "...BBBBBBBBBB...",
                "....BBBBBBBB....",
                "....BB....BB....",
                "...WWW....WWW...",
                "..YYYY....YYYY..",
                "................"
            )
            "DRAGON" -> listOf(
                ".PP..........PP.",
                "PPP..BBBBBB..PPP",
                "PPP.BBBBBBBB.PPP",
                ".PP.BBWWBBWW.PP.",
                "..P.BBWKBBWK.P..",
                "....BBBBBBBB....",
                "...BBBBWWWWBB...",
                "..BBBBBBBBBBBB..",
                ".BBBBPPPPPPBBBB.",
                ".BBBBBBBBBBBBBB.",
                "..BBBBBBBBBBBB..",
                "...BBBB..BBBB...",
                "...BBB....BBB...",
                "..YYYY....YYYY..",
                "................",
                "................"
            )
            else -> listOf(
                "...BB......BB...",
                "..BBBB....BBBB..",
                "..BBBBBBBBBBBB..",
                ".BBBBBBBBBBBBBB.",
                ".BBBWWBBBBWWBBB.",
                ".BBBWKBBBBWKBBB.",
                ".BBBBBBBBBBBBBB.",
                "..BBBBWWWWBBBB..",
                "...BBBBBBBBBB...",
                "..BBBBPPPPBBBB..",
                "..BBBBPPPPBBBB..",
                "...BBBBBBBBBB...",
                "...BBB....BBB...",
                "..BBBB....BBBB..",
                ".YYYYY....YYYYY.",
                "................"
            )
        }
    }

    Canvas(modifier = modifier) {
        val cols = 16
        val rows = 16
        val cellW = size.width / cols
        val cellH = size.height / rows
        for (r in 0 until rows) {
            val rowStr = pattern[r]
            for (c in 0 until cols) {
                val ch = rowStr[c]
                if (ch == '.') continue
                val baseCol = when (ch) {
                    'B' -> primaryColor
                    'P' -> subColor
                    'W' -> Color.White
                    'K' -> Color(0xFF111827)
                    'Y' -> Color(0xFFFACC15)
                    'S' -> Color(0xFFFDE68A)
                    else -> primaryColor
                }
                val finalCol = if (isHitFlash) Color.White else baseCol
                drawRect(
                    color = finalCol,
                    topLeft = Offset(c * cellW, r * cellH),
                    size = Size(cellW + 0.5f, cellH + 0.5f)
                )
            }
        }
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
    var battleLog by remember { mutableStateOf("▶ ${monster.name} が あらわれた！\nコマンドを えらんでください。") }
    var battleState by remember { mutableStateOf("FIGHTING") }
    var isAutoBattle by remember { mutableStateOf(false) }
    var hitFlashTick by remember { mutableStateOf(0) }
    var isFlashing by remember { mutableStateOf(false) }
    val isAlreadyCaught = playerStats.caughtMonsterIds.contains(monster.id)

    LaunchedEffect(hitFlashTick) {
        if (hitFlashTick > 0) {
            isFlashing = true
            delay(110L)
            isFlashing = false
        }
    }

    fun performTurn(isSpecial: Boolean) {
        if (battleState != "FIGHTING") return
        SfxManager.playAttack()

        val hit = if (isSpecial) Random.nextInt(100) < 75 else true
        val dmg = if (!hit) {
            0
        } else {
            val base = playerStats.totalAtk * (if (isAtkBoosted) 1.5 else 1.0)
            val mult = if (isSpecial) 1.75 else 1.0
            ((base * mult) * Random.nextDouble(0.85, 1.15)).roundToInt().coerceAtLeast(1)
        }

        if (dmg > 0) hitFlashTick += 1

        val nextMonsterHp = (monsterHp - dmg).coerceAtLeast(0)
        monsterHp = nextMonsterHp

        if (nextMonsterHp <= 0) {
            val coinBase = (monster.rewardCoins * 0.6 * (1.0 + playerStats.companionCoinPercent / 100.0)).roundToInt().coerceAtLeast(1)
            val coinPreview = if (playerStats.xpBoostBattlesLeft > 0) "${coinBase * 2}G (2倍!)" else "${coinBase}G"
            battleLog = "▶ ${playerStats.equippedWeapon.name}の こうげき！ ${dmg}の ダメージ！\n▶ ${monster.name}を たおした！\n▶ ${coinPreview}と ずかんデータを てにいれた！"
            battleState = "WIN"
            SfxManager.playVictory()
            return
        }

        val attackText = if (hit) {
            "▶ ${playerStats.equippedWeapon.name}の こうげき！ ${dmg}の ダメージ！"
        } else {
            "▶ かいしんのいちげきは ミス！ ダメージを あたえられない！"
        }

        if (isEnemyStunned) {
            isEnemyStunned = false
            battleLog = "$attackText\n▶ ${monster.name}は しびれて うごけない！"
            return
        }

        val enemyDmg = (monster.atk * Random.nextDouble(0.8, 1.2)).roundToInt().coerceAtLeast(1)
        val nextPlayerHp = (playerHp - enemyDmg).coerceAtLeast(0)
        playerHp = nextPlayerHp

        if (nextPlayerHp <= 0) {
            battleLog = "$attackText\n▶ ${monster.name}の はんげき！ ${enemyDmg}の ダメージ！\n▶ あなたは ちからつきた……"
            battleState = "LOSE"
        } else if (playerStats.companionRegen > 0 && nextPlayerHp < playerStats.maxHp) {
            val healedHp = (nextPlayerHp + playerStats.companionRegen).coerceAtMost(playerStats.maxHp)
            playerHp = healedHp
            val compName = playerStats.companionMonster?.name ?: "おとも"
            battleLog = "$attackText\n▶ ${monster.name}の はんげき！ ${enemyDmg}の ダメージ！\n▶ ${compName}の スキルで HPが ${playerStats.companionRegen} かいふく！"
        } else {
            battleLog = "$attackText\n▶ ${monster.name}の はんげき！ ${enemyDmg}の ダメージを うけた！"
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

    val dqBlack = Color(0xFF0B0F19)
    val dqPanel = Color(0xFF111827)
    val dqBorder = Color(0xFFF8FAFC)
    val hpRatio = (playerHp.toFloat() / playerStats.maxHp.toFloat()).coerceIn(0f, 1f)
    val statusTextColor = when {
        hpRatio <= 0.25f -> Color(0xFFF87171) // 瀕死：赤文字
        hpRatio <= 0.5f  -> Color(0xFFFACC15) // 注意：黄文字
        else             -> Color.White
    }

    AlertDialog(
        onDismissRequest = { if (battleState != "WIN") onEscapeOrLose() else onWin(false) },
        containerColor = dqBlack,
        titleContentColor = Color.White,
        textContentColor = Color.White,
        title = {
            // ドラクエ風 上部ステータスウィンドウ
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(dqPanel, RoundedCornerShape(8.dp))
                    .border(2.dp, dqBorder, RoundedCornerShape(8.dp))
                    .padding(horizontal = 10.dp, vertical = 6.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    val buffTag = if (isAtkBoosted) " [攻UP]" else ""
                    Text(
                        text = "ゆうしゃ Lv.${playerStats.level}$buffTag",
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold,
                        fontFamily = FontFamily.Monospace,
                        color = statusTextColor
                    )
                    Text(
                        text = "HP $playerHp/${playerStats.maxHp}",
                        fontSize = 13.sp,
                        fontWeight = FontWeight.ExtraBold,
                        fontFamily = FontFamily.Monospace,
                        color = statusTextColor
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = "ぶき: ${playerStats.equippedWeapon.name}",
                        fontSize = 10.sp,
                        fontFamily = FontFamily.Monospace,
                        color = Color(0xFF93C5FD)
                    )
                    Text(
                        text = "ATK ${playerStats.totalAtk}",
                        fontSize = 10.sp,
                        fontFamily = FontFamily.Monospace,
                        color = Color(0xFFFDE047)
                    )
                }
            }
        },
        text = {
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                // ドット絵モンスター出現ステージ
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(146.dp)
                        .background(
                            Brush.verticalGradient(
                                listOf(Color(0xFF090D16), Color(0xFF1E293B), Color(0xFF0F172A))
                            ),
                            RoundedCornerShape(8.dp)
                        )
                        .border(2.dp, dqBorder, RoundedCornerShape(8.dp))
                        .padding(8.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                text = "[${monster.rarity}] ${monster.name}${if (isEnemyStunned) " ⚡" else ""}",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                fontFamily = FontFamily.Monospace,
                                color = Color.White
                            )
                        }
                        Spacer(modifier = Modifier.height(4.dp))
                        PixelMonsterCanvas(
                            monster = monster,
                            isHitFlash = isFlashing,
                            modifier = Modifier.size(84.dp)
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(0.82f),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text("HP", fontSize = 10.sp, fontFamily = FontFamily.Monospace, color = Color(0xFFFCA5A5))
                            LinearProgressIndicator(
                                progress = { (monsterHp.toFloat() / monster.maxHp.toFloat()).coerceIn(0f, 1f) },
                                color = Color(0xFFEF4444),
                                trackColor = Color(0xFF374151),
                                modifier = Modifier.weight(1f).height(7.dp)
                            )
                            Text(
                                text = "$monsterHp/${monster.maxHp}",
                                fontSize = 10.sp,
                                fontFamily = FontFamily.Monospace,
                                color = Color.White
                            )
                        }
                    }
                }

                // ドラクエ風 メッセージウィンドウ
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 68.dp)
                        .background(dqPanel, RoundedCornerShape(8.dp))
                        .border(2.dp, dqBorder, RoundedCornerShape(8.dp))
                        .padding(10.dp)
                ) {
                    Text(
                        text = battleLog,
                        fontSize = 12.sp,
                        lineHeight = 17.sp,
                        fontFamily = FontFamily.Monospace,
                        color = Color.White
                    )
                }

                // ドラクエ風 コマンドウィンドウ
                if (battleState == "FIGHTING") {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(dqPanel, RoundedCornerShape(8.dp))
                            .border(2.dp, dqBorder, RoundedCornerShape(8.dp))
                            .padding(8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Button(
                                onClick = { performTurn(isSpecial = false) },
                                enabled = !isAutoBattle,
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = Color(0xFF1D4ED8),
                                    contentColor = Color.White
                                ),
                                shape = RoundedCornerShape(6.dp),
                                modifier = Modifier.weight(1f),
                                contentPadding = PaddingValues(horizontal = 4.dp, vertical = 6.dp)
                            ) {
                                Text("▶ たたかう", fontSize = 12.sp, fontFamily = FontFamily.Monospace, fontWeight = FontWeight.Bold)
                            }
                            Button(
                                onClick = { performTurn(isSpecial = true) },
                                enabled = !isAutoBattle,
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = Color(0xFFB45309),
                                    contentColor = Color.White
                                ),
                                shape = RoundedCornerShape(6.dp),
                                modifier = Modifier.weight(1f),
                                contentPadding = PaddingValues(horizontal = 4.dp, vertical = 6.dp)
                            ) {
                                Text("▶ とくぎ", fontSize = 12.sp, fontFamily = FontFamily.Monospace, fontWeight = FontWeight.Bold)
                            }
                            Button(
                                onClick = { isAutoBattle = !isAutoBattle },
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = if (isAutoBattle) Color(0xFF15803D) else Color(0xFF374151),
                                    contentColor = Color.White
                                ),
                                shape = RoundedCornerShape(6.dp),
                                modifier = Modifier.weight(0.95f),
                                contentPadding = PaddingValues(horizontal = 4.dp, vertical = 6.dp)
                            ) {
                                Text(if (isAutoBattle) "▶ AI:ON" else "▶ AI:OFF", fontSize = 11.sp, fontFamily = FontFamily.Monospace)
                            }
                        }

                        // どうぐコマンド行
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            OutlinedButton(
                                onClick = {
                                    onConsumeItem("potion")
                                    playerHp = playerStats.maxHp
                                    battleLog = "▶ カプチーノかいふくやくを つかった！\n▶ HPが ぜんかいふく した！"
                                },
                                enabled = playerStats.potionCount > 0 && playerHp < playerStats.maxHp,
                                shape = RoundedCornerShape(6.dp),
                                modifier = Modifier.weight(1f),
                                contentPadding = PaddingValues(horizontal = 2.dp, vertical = 2.dp)
                            ) {
                                Text("☕やく(${playerStats.potionCount})", fontSize = 10.sp, fontFamily = FontFamily.Monospace, color = Color.White)
                            }
                            OutlinedButton(
                                onClick = {
                                    onConsumeItem("tabasco")
                                    isAtkBoosted = true
                                    battleLog = "▶ げきからタバスコを つかった！\n▶ こうげきりょくが 1.5ばいに あがった！"
                                },
                                enabled = playerStats.tabascoCount > 0 && !isAtkBoosted,
                                shape = RoundedCornerShape(6.dp),
                                modifier = Modifier.weight(1f),
                                contentPadding = PaddingValues(horizontal = 2.dp, vertical = 2.dp)
                            ) {
                                Text("🌶️強化(${playerStats.tabascoCount})", fontSize = 10.sp, fontFamily = FontFamily.Monospace, color = Color.White)
                            }
                            OutlinedButton(
                                onClick = {
                                    onConsumeItem("stun")
                                    isEnemyStunned = true
                                    battleLog = "▶ スタン・ホットスポットを はなった！\n▶ てきの うごきを ふうじた！"
                                },
                                enabled = playerStats.stunCount > 0 && !isEnemyStunned,
                                shape = RoundedCornerShape(6.dp),
                                modifier = Modifier.weight(1f),
                                contentPadding = PaddingValues(horizontal = 2.dp, vertical = 2.dp)
                            ) {
                                Text("⚡マヒ(${playerStats.stunCount})", fontSize = 10.sp, fontFamily = FontFamily.Monospace, color = Color.White)
                            }
                        }

                        if (isAlreadyCaught) {
                            OutlinedButton(
                                onClick = {
                                    isAutoBattle = false
                                    while (battleState == "FIGHTING") {
                                        performTurn(isSpecial = false)
                                    }
                                },
                                shape = RoundedCornerShape(6.dp),
                                modifier = Modifier.fillMaxWidth(),
                                contentPadding = PaddingValues(vertical = 2.dp)
                            ) {
                                Text("⚡ ずかんとうろくずみ（いっきに けっちゃく）", fontSize = 10.sp, fontFamily = FontFamily.Monospace, color = Color(0xFF93C5FD))
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            when (battleState) {
                "WIN" -> Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    TextButton(onClick = { onWin(false) }) {
                        Text("▶ とじる", fontFamily = FontFamily.Monospace, color = Color.White)
                    }
                    Button(
                        onClick = { onWin(true) },
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF2563EB))
                    ) {
                        Text("▶ ずかんをみる", fontFamily = FontFamily.Monospace, color = Color.White)
                    }
                }
                "LOSE" -> Button(
                    onClick = onEscapeOrLose,
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFDC2626))
                ) {
                    Text("▶ まちへ もどる", fontFamily = FontFamily.Monospace, color = Color.White)
                }
                else -> TextButton(onClick = onEscapeOrLose) {
                    Text("▶ にげる", fontFamily = FontFamily.Monospace, color = Color(0xFFCBD5E1))
                }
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
private fun SugorokuTownBackground(modifier: Modifier = Modifier) {
    // 俯瞰の街並み背景（道路・横断歩道・緑地・赤い屋根の建物・広場ベンチ）
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height

        // ベースの芝生・街区グリーン
        drawRect(color = Color(0xFF4ADE80), size = size)

        // 外周のアスファルト道路＆中央縦横ストリート
        val roadCol = Color(0xFF374151)
        val sidewalkCol = Color(0xFF9CA3AF)
        val roadW = w * 0.14f

        // 外周歩道＆道路
        drawRect(color = sidewalkCol, topLeft = Offset(w * 0.04f, h * 0.03f), size = Size(w * 0.92f, h * 0.94f))
        drawRect(color = roadCol, topLeft = Offset(w * 0.06f, h * 0.05f), size = Size(w * 0.88f, h * 0.90f))

        // 中央の街区島（芝生＋広場タイル）
        drawRect(color = Color(0xFF22C55E), topLeft = Offset(w * 0.18f, h * 0.16f), size = Size(w * 0.64f, h * 0.68f))
        drawRect(color = Color(0xFFE5E7EB), topLeft = Offset(w * 0.24f, h * 0.22f), size = Size(w * 0.52f, h * 0.56f))

        // 白線（破線）
        val dashCol = Color.White.copy(alpha = 0.75f)
        for (i in 0..8) {
            val x = w * (0.12f + i * 0.09f)
            drawRect(color = dashCol, topLeft = Offset(x, h * 0.095f), size = Size(w * 0.04f, 3f))
            drawRect(color = dashCol, topLeft = Offset(x, h * 0.90f), size = Size(w * 0.04f, 3f))
        }
        for (j in 0..8) {
            val y = h * (0.14f + j * 0.085f)
            drawRect(color = dashCol, topLeft = Offset(w * 0.115f, y), size = Size(3f, h * 0.035f))
            drawRect(color = dashCol, topLeft = Offset(w * 0.88f, y), size = Size(3f, h * 0.035f))
        }

        // 横断歩道
        for (k in 0..4) {
            drawRect(color = Color.White, topLeft = Offset(w * 0.20f, h * (0.055f + k * 0.016f)), size = Size(w * 0.05f, 3f))
            drawRect(color = Color.White, topLeft = Offset(w * 0.75f, h * (0.865f + k * 0.016f)), size = Size(w * 0.05f, 3f))
        }

        // 赤い屋根の建物・カフェ（左上・右上・左下・右下コーナー）
        val roofRed = Color(0xFFDC2626)
        val roofDark = Color(0xFF991B1B)
        val treeDark = Color(0xFF15803D)
        val treeLight = Color(0xFF86EFAC)

        // 上側建物
        drawRect(color = roofDark, topLeft = Offset(w * 0.42f, h * 0.005f), size = Size(w * 0.16f, h * 0.045f))
        drawRect(color = roofRed, topLeft = Offset(w * 0.43f, h * 0.005f), size = Size(w * 0.14f, h * 0.038f))

        // 下側建物＆パラソル広場
        drawRect(color = roofDark, topLeft = Offset(w * 0.42f, h * 0.95f), size = Size(w * 0.16f, h * 0.045f))
        drawRect(color = roofRed, topLeft = Offset(w * 0.43f, h * 0.955f), size = Size(w * 0.14f, h * 0.038f))

        // 街路樹（丸い木々）
        val treePositions = listOf(
            Offset(w * 0.30f, h * 0.025f), Offset(w * 0.35f, h * 0.025f),
            Offset(w * 0.65f, h * 0.025f), Offset(w * 0.70f, h * 0.025f),
            Offset(w * 0.30f, h * 0.975f), Offset(w * 0.35f, h * 0.975f),
            Offset(w * 0.65f, h * 0.975f), Offset(w * 0.70f, h * 0.975f)
        )
        treePositions.forEach { pos ->
            drawCircle(color = treeDark, radius = 11f, center = pos)
            drawCircle(color = treeLight, radius = 6f, center = Offset(pos.x - 2f, pos.y - 2f))
        }
    }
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
    val playerIcon = stats.companionMonster?.emoji ?: "🚶"

    LaunchedEffect(isRolling) {
        if (isRolling) {
            for (step in 1..10) {
                rollingFace = Random.nextInt(1, 7)
                SfxManager.playGachaTick(step)
                delay(80L)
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

    // 20マス（index 0〜19）を外周ぐるっと1周する5列×7行のボード配置
    // 上辺(左→右): 0, 1, 2, 3, 4
    // 右辺(上→下): 5, 6, 7, 8, 9
    // 下辺(右→左): 14, 13, 12, 11, 10
    // 左辺(下→上): 15, 16, 17, 18, 19(GOAL)
    val topRowIndices = listOf(0, 1, 2, 3, 4)
    val midRowsPairs = listOf(
        19 to 5,
        18 to 6,
        17 to 7,
        16 to 8,
        15 to 9
    )
    val bottomRowIndices = listOf(14, 13, 12, 11, 10)

    @Composable
    fun SugorokuLoopCell(tileIndex: Int, modifier: Modifier = Modifier) {
        val tile = SUGOROKU_BOARD.getOrElse(tileIndex) { SUGOROKU_BOARD.first() }
        val isHere = stats.sugorokuPos == tile.index
        val isGoal = tile.type == "GOAL"
        val isStart = tile.index == 0
        val bg = when {
            isHere -> Color(0xFFEDE9FE)
            isGoal -> Color(0xFFFCE7F3)
            isStart -> Color(0xFFDBEAFE)
            else -> Color.White.copy(alpha = 0.95f)
        }
        val borderCol = when {
            isHere -> Color(0xFF7C3AED)
            isGoal -> Color(0xFFDB2777)
            isStart -> Color(0xFF2563EB)
            else -> Color(0xFFEF4444)
        }
        Box(
            modifier = modifier
                .height(44.dp)
                .clip(RoundedCornerShape(8.dp))
                .background(bg)
                .border(if (isHere || isGoal || isStart) 2.5.dp else 1.5.dp, borderCol, RoundedCornerShape(8.dp))
                .padding(1.dp),
            contentAlignment = Alignment.Center
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    text = if (isHere) playerIcon else tile.emoji,
                    fontSize = if (isHere) 16.sp else 14.sp
                )
                Text(
                    text = when {
                        isStart -> "START"
                        isGoal -> "GOAL"
                        else -> tile.label
                    },
                    fontSize = 7.sp,
                    fontWeight = if (isHere || isGoal || isStart) FontWeight.ExtraBold else FontWeight.Bold,
                    color = if (isHere) Color(0xFF5B21B6) else Color(0xFF111827),
                    maxLines = 1
                )
            }
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Column {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "🎲 お散歩すごろく（全20マス）",
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        modifier = Modifier.weight(1f)
                    )
                    Surface(
                        color = Color(0xFFF3E8FF),
                        shape = RoundedCornerShape(8.dp),
                        modifier = Modifier.border(1.dp, Color(0xFF7C3AED), RoundedCornerShape(8.dp))
                    ) {
                        Text(
                            text = "🎲 ${stats.sugorokuDice}個",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = Color(0xFF6D28D9),
                            maxLines = 1,
                            softWrap = false,
                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                        )
                    }
                }
                Text(
                    text = "周回報酬: ${EX_EVENT_MONSTER.emoji}[EX] ${EX_EVENT_MONSTER.name}（現在 ${stats.sugorokuLaps}周達成 / 余り歩数繰越）",
                    fontSize = 10.sp,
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
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                // 街並み背景付き 20マス外周ループ盤面 ＋ 中央ルーレットドラム
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .border(2.dp, Color(0xFF1F2937), RoundedCornerShape(14.dp))
                ) {
                    SugorokuTownBackground(modifier = Modifier.matchParentSize())

                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(6.dp),
                        verticalArrangement = Arrangement.spacedBy(3.dp)
                    ) {
                        // 上辺（0 → 1 → 2 → 3 → 4）
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(3.dp)
                        ) {
                            topRowIndices.forEach { idx ->
                                SugorokuLoopCell(tileIndex = idx, modifier = Modifier.weight(1f))
                            }
                        }

                        // 中段（左列 19〜15 ＋ 中央ルーレット窓 ＋ 右列 5〜9）
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(3.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            // 左列（19 GOAL ← 18 ← 17 ← 16 ← 15）
                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(3.dp)
                            ) {
                                midRowsPairs.forEach { (leftIdx, _) ->
                                    SugorokuLoopCell(tileIndex = leftIdx, modifier = Modifier.fillMaxWidth())
                                }
                            }

                            // 中央ラッキールーレットドラム
                            Box(
                                modifier = Modifier
                                    .weight(3f)
                                    .height(232.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(
                                        Brush.verticalGradient(
                                            listOf(
                                                Color(0xFF111827),
                                                Color(0xFF450A0A),
                                                Color(0xFF7F1D1D),
                                                Color(0xFF450A0A),
                                                Color(0xFF111827)
                                            )
                                        )
                                    )
                                    .border(3.dp, Color(0xFFF3F4F6), RoundedCornerShape(12.dp))
                                    .padding(8.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                val prev2 = ((rollingFace + 3) % 6) + 1
                                val prev1 = ((rollingFace + 4) % 6) + 1
                                val next1 = (rollingFace % 6) + 1
                                val next2 = ((rollingFace + 1) % 6) + 1

                                Column(
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.SpaceEvenly,
                                    modifier = Modifier.fillMaxHeight()
                                ) {
                                    Text("$prev2", fontSize = 13.sp, color = Color.White.copy(alpha = 0.25f), fontWeight = FontWeight.Bold)
                                    Text("$prev1", fontSize = 20.sp, color = Color.White.copy(alpha = 0.55f), fontWeight = FontWeight.Bold)
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Text("▶ ", fontSize = 20.sp, color = Color(0xFFFACC15), fontWeight = FontWeight.ExtraBold)
                                        Text(
                                            text = "$rollingFace",
                                            fontSize = 38.sp,
                                            color = Color.White,
                                            fontWeight = FontWeight.ExtraBold
                                        )
                                    }
                                    Text("$next1", fontSize = 20.sp, color = Color.White.copy(alpha = 0.55f), fontWeight = FontWeight.Bold)
                                    Text("$next2", fontSize = 13.sp, color = Color.White.copy(alpha = 0.25f), fontWeight = FontWeight.Bold)
                                    Text(
                                        text = if (isRolling) "ルーレット回転中…" else "現在 ${stats.sugorokuPos + 1}/20マス",
                                        fontSize = 10.sp,
                                        color = Color(0xFFFDE047),
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }

                            // 右列（5 → 6 → 7 → 8 → 9）
                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(3.dp)
                            ) {
                                midRowsPairs.forEach { (_, rightIdx) ->
                                    SugorokuLoopCell(tileIndex = rightIdx, modifier = Modifier.fillMaxWidth())
                                }
                            }
                        }

                        // 下辺（14 ← 13 ← 12 ← 11 ← 10）
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(3.dp)
                        ) {
                            bottomRowIndices.forEach { idx ->
                                SugorokuLoopCell(tileIndex = idx, modifier = Modifier.weight(1f))
                            }
                        }
                    }
                }

                // 結果メッセージ
                if (feedbackMsg != null && !isRolling) {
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
                                Spacer(modifier = Modifier.height(4.dp))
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
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFDC2626)),
                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 6.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = if (stats.sugorokuDice > 0) "🎲 ルーレットを回す (残${stats.sugorokuDice}個)" else "🎲 サイコロ不足（歩いて貯めよう！）",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        textAlign = TextAlign.Center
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
