package com.example.lastmileapp

import android.Manifest
import android.annotation.SuppressLint
import android.app.Activity
import android.content.Context
import com.google.android.gms.ads.MobileAds
import android.content.pm.PackageManager
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import androidx.core.content.ContextCompat
import android.os.Looper
import com.google.android.gms.location.LocationCallback
import com.google.android.gms.location.LocationRequest
import com.google.android.gms.location.LocationResult
import com.google.android.gms.location.LocationServices
import com.google.android.gms.location.Priority
import com.google.android.gms.maps.CameraUpdateFactory
import com.google.android.gms.maps.MapsInitializer
import com.google.android.gms.maps.model.BitmapDescriptorFactory
import com.google.android.gms.maps.model.CameraPosition
import com.google.android.gms.maps.model.LatLng
import com.google.maps.android.compose.GoogleMap
import com.google.maps.android.compose.MapProperties
import com.google.maps.android.compose.MapUiSettings
import com.google.maps.android.compose.Marker
import com.google.maps.android.compose.MarkerState
import com.google.maps.android.compose.rememberCameraPositionState
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // assets/*.json からブレインロット・武器・ショップデータをロード
        MasterData.init(applicationContext)
        SfxManager.init(applicationContext)
        // Google Maps SDK 初期化（カスタムマーカーアイコン用）
        MapsInitializer.initialize(applicationContext)
        // Google Mobile Ads (AdMob) 初期化＆リワード広告プリロード
        MobileAds.initialize(applicationContext) {
            RewardedAdManager.loadAd(applicationContext)
        }
        setContent {
            MaterialTheme {
                LastMileAppScreen()
            }
        }
    }

    override fun onResume() {
        super.onResume()
        BgmManager.resume(this)
    }

    override fun onPause() {
        super.onPause()
        BgmManager.pause()
    }

    override fun onDestroy() {
        super.onDestroy()
        BgmManager.release()
    }
}

@SuppressLint("MissingPermission")
@Composable
fun LastMileAppScreen() {
    val context = LocalContext.current
    val fusedLocationClient = remember { LocationServices.getFusedLocationProviderClient(context) }
    val gameStorage = remember { GameStorage(context) }

    var playerStats by remember { mutableStateOf(gameStorage.recordLaunch()) }
    var showPlayerMenuDialog by remember { mutableStateOf(false) }
    var showGachaDialog by remember { mutableStateOf(false) }
    var showShopDialog by remember { mutableStateOf(false) }
    var showDexDialog by remember { mutableStateOf(false) }
    var showDebugDialog by remember { mutableStateOf(false) }
    var showArenaDialog by remember { mutableStateOf(false) }
    var showSaveRouteDialog by remember { mutableStateOf(false) }
    var showSugorokuDialog by remember { mutableStateOf(false) }
    var showUserEventDialog by remember { mutableStateOf(false) }
    var eventIdeas by remember { mutableStateOf(gameStorage.loadUserEventIdeas()) }
    var votedIdeaIds by remember { mutableStateOf(gameStorage.getVotedIdeaIds()) }
    var hasClaimedSubmitBonus by remember { mutableStateOf(gameStorage.hasClaimedEventSubmitBonus()) }
    var canClaimDailyDice by remember { mutableStateOf(gameStorage.canClaimDailyAdDice()) }
    var savedRoutes by remember { mutableStateOf(gameStorage.loadSavedRoutes()) }
    var cooldownTick by remember { mutableStateOf(0L) }
    var bgmEnabled by remember { mutableStateOf(BgmManager.isEnabled(context)) }
    var activeBattle by remember { mutableStateOf<FieldSpawn?>(null) }

    var currentLocation by remember { mutableStateOf(LatLng(35.6812, 139.7671)) }
    var destination by remember { mutableStateOf<LatLng?>(null) }
    var lastCenteredTarget by remember { mutableStateOf<LatLng?>(null) }
    var lastSpawnCenter by remember { mutableStateOf<LatLng?>(null) }
    var stations by remember { mutableStateOf<List<BikeStation>>(emptyList()) }
    var busStops by remember { mutableStateOf<List<BusStop>>(emptyList()) }
    var showBikeMarkers by remember { mutableStateOf(true) }
    var showBusMarkers by remember { mutableStateOf(true) }
    var isRefreshingTransit by remember { mutableStateOf(false) }
    var lastTransitCenter by remember { mutableStateOf<LatLng?>(null) }
    var fieldSpawns by remember { mutableStateOf<List<FieldSpawn>>(emptyList()) }
    var coinDrops by remember { mutableStateOf<List<CoinDrop>>(emptyList()) }
    var statusText by remember { mutableStateOf("ブレインロットをタップでバトル！長押しで目的地を設定") }

    val cameraPositionState = rememberCameraPositionState {
        position = CameraPosition.fromLatLngZoom(currentLocation, 15.8f)
    }

    var hasLocationPermission by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(
                context, Manifest.permission.ACCESS_FINE_LOCATION
            ) == PackageManager.PERMISSION_GRANTED
        )
    }

    var hasActivityPermission by remember {
        mutableStateOf(
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                ContextCompat.checkSelfPermission(
                    context, Manifest.permission.ACTIVITY_RECOGNITION
                ) == PackageManager.PERMISSION_GRANTED
            } else true
        )
    }

    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { perms ->
        hasLocationPermission = perms[Manifest.permission.ACCESS_FINE_LOCATION] == true ||
                perms[Manifest.permission.ACCESS_COARSE_LOCATION] == true
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            hasActivityPermission = perms[Manifest.permission.ACTIVITY_RECOGNITION] == true
        }
    }

    fun handleNewLocation(newPoint: LatLng) {
        val lastPoint = gameStorage.getLastSavedLocation()
        if (lastPoint == null) {
            gameStorage.saveLastLocation(newPoint)
        } else {
            val moved = distanceBetween(lastPoint, newPoint)
            if (moved >= 10f) {
                if (moved <= 50000f) {
                    playerStats = gameStorage.addDistance(moved)
                }
                // 10m以上移動したときだけ基準点を更新（10m未満の細切れ移動が切り捨てられるのを防ぐ）
                gameStorage.saveLastLocation(newPoint)
            }
        }
        currentLocation = newPoint
    }

    LaunchedEffect(hasLocationPermission, hasActivityPermission) {
        val needed = mutableListOf<String>()
        if (!hasLocationPermission) {
            needed.add(Manifest.permission.ACCESS_FINE_LOCATION)
            needed.add(Manifest.permission.ACCESS_COARSE_LOCATION)
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q && !hasActivityPermission) {
            needed.add(Manifest.permission.ACTIVITY_RECOGNITION)
        }

        if (needed.isNotEmpty()) {
            permissionLauncher.launch(needed.toTypedArray())
        }

        if (hasLocationPermission) {
            fusedLocationClient.lastLocation.addOnSuccessListener { loc ->
                if (loc != null) {
                    handleNewLocation(LatLng(loc.latitude, loc.longitude))
                }
            }
        }
    }

    // 外部マップアプリ等から戻ったときにも即座に現在地を取り直して移動距離をカウント
    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner, hasLocationPermission) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME && hasLocationPermission) {
                fusedLocationClient.getCurrentLocation(Priority.PRIORITY_HIGH_ACCURACY, null)
                    .addOnSuccessListener { loc ->
                        if (loc != null) {
                            handleNewLocation(LatLng(loc.latitude, loc.longitude))
                        }
                    }
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
        }
    }

    // 移動に合わせて現在地をリアルタイム更新
    DisposableEffect(hasLocationPermission) {
        if (!hasLocationPermission) return@DisposableEffect onDispose {}

        val locationRequest = LocationRequest.Builder(Priority.PRIORITY_HIGH_ACCURACY, 5000L)
            .setMinUpdateIntervalMillis(3000L)
            .setMinUpdateDistanceMeters(10f)
            .build()

        val locationCallback = object : LocationCallback() {
            override fun onLocationResult(result: LocationResult) {
                val loc = result.lastLocation ?: return
                handleNewLocation(LatLng(loc.latitude, loc.longitude))
            }
        }

        fusedLocationClient.requestLocationUpdates(
            locationRequest,
            locationCallback,
            Looper.getMainLooper()
        )

        onDispose {
            fusedLocationClient.removeLocationUpdates(locationCallback)
        }
    }

    DisposableEffect(hasActivityPermission) {
        if (!hasActivityPermission) return@DisposableEffect onDispose {}

        val sensorManager = context.getSystemService(Context.SENSOR_SERVICE) as SensorManager
        val stepSensor = sensorManager.getDefaultSensor(Sensor.TYPE_STEP_COUNTER)

        val listener = object : SensorEventListener {
            override fun onSensorChanged(event: SensorEvent?) {
                val totalSinceBoot = event?.values?.firstOrNull()?.toInt() ?: return
                playerStats = gameStorage.updateStepsFromSensor(totalSinceBoot)
            }
            override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) {}
        }

        if (stepSensor != null) {
            sensorManager.registerListener(listener, stepSensor, SensorManager.SENSOR_DELAY_UI)
        }

        onDispose {
            sensorManager.unregisterListener(listener)
        }
    }

    LaunchedEffect(activeBattle, showArenaDialog) {
        BgmManager.setBattleMode(context, activeBattle != null || showArenaDialog)
    }

    LaunchedEffect(Unit) {
        while (true) {
            delay(15000L)
            cooldownTick = System.currentTimeMillis()
        }
    }

    suspend fun refreshTransitAround(center: LatLng, announce: Boolean = false) {
        if (isRefreshingTransit) return
        isRefreshingTransit = true
        if (announce) statusText = "🔄 周辺の自転車ポート・バス停を検索中..."
        try {
            val fetchedBikes = fetchAllNearbyBikeStations(center.latitude, center.longitude)
            val fetchedBuses = fetchNearbyBusStops(center.latitude, center.longitude)
            stations = fetchedBikes
            busStops = fetchedBuses
            lastTransitCenter = center
            if (announce || !statusText.startsWith("⏳")) {
                statusText = "ブレインウォーク｜敵 ${fieldSpawns.size}体 / 🚲 ${fetchedBikes.size}件 / 🚌 ${fetchedBuses.size}件"
            }
        } finally {
            isRefreshingTransit = false
        }
    }

    LaunchedEffect(currentLocation) {
        val movedFar = lastSpawnCenter?.let { distanceBetween(it, currentLocation) > 150f } ?: true
        if (fieldSpawns.isEmpty() || movedFar) {
            fieldSpawns = spawnNearbyBrainrots(currentLocation, 6)
            coinDrops = spawnNearbyCoins(currentLocation)
            lastSpawnCenter = currentLocation
            // 初回起動時の自動スポーンでも探索記録を残し、直後の探索連打を抑止
            if (gameStorage.getLastExploreRecord() == null) {
                gameStorage.saveExploreRecord(currentLocation)
                cooldownTick = System.currentTimeMillis()
            }
        }
        val transitMoved = lastTransitCenter?.let { distanceBetween(it, currentLocation) > 250f } ?: true
        if (transitMoved) {
            refreshTransitAround(currentLocation, announce = false)
        }
    }

    // マップをスクロール（カメラ移動）したときも移動先のポート・バス停を自動再取得
    LaunchedEffect(cameraPositionState.isMoving) {
        if (!cameraPositionState.isMoving) {
            val camTarget = cameraPositionState.position.target
            val movedFromLast = lastTransitCenter?.let { distanceBetween(it, camTarget) > 300f } ?: false
            if (movedFromLast) {
                refreshTransitAround(camTarget, announce = false)
            }
        }
    }

    // 現在地または目的地が更新されたらカメラをスムーズに移動
    LaunchedEffect(currentLocation, destination) {
        val target = destination ?: currentLocation
        if (lastCenteredTarget != target) {
            cameraPositionState.animate(
                update = CameraUpdateFactory.newLatLngZoom(target, 15.8f),
                durationMs = 600
            )
            lastCenteredTarget = target
        }
    }

    val activeBuffs = remember(playerStats) {
        val list = mutableListOf<String>()
        if (playerStats.hasAdSkipPass) list.add("👑快適パス(広告スキップ/XP+20%/探索30分)")
        playerStats.companionMonster?.let { c ->
            val intimacy = playerStats.currentCompanionIntimacy
            list.add("⭐お供:${c.emoji}❤️$intimacy/$MAX_INTIMACY ${companionSkillDesc(c, intimacy)}")
        }
        if (playerStats.nextUncaughtRadar) list.add("🧭未取得確定")
        if (playerStats.nextRareIncense) list.add("✨SR以上確定")
        playerStats.nextHabitatFilter?.let { list.add(if (it == "街") "🏙️街のみ" else "🌴ジャングルのみ") }
        if (playerStats.xpBoostBattlesLeft > 0) list.add("👟コイン2倍(残${playerStats.xpBoostBattlesLeft})")
        list
    }

    Column(modifier = Modifier.fillMaxSize()) {
        // ヘッダー
        Surface(
            color = MaterialTheme.colorScheme.primaryContainer,
            tonalElevation = 4.dp,
            modifier = Modifier
                .fillMaxWidth()
                .zIndex(2f)
        ) {
            Column(modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    val comp = playerStats.companionMonster
                    if (comp != null) {
                        MonsterAvatar(
                            monster = comp,
                            size = 44.dp,
                            borderWidth = 2.5.dp,
                            emojiFontSize = 22.sp,
                            modifier = Modifier.clickable { showPlayerMenuDialog = true }
                        )
                    } else {
                        Box(
                            modifier = Modifier
                                .size(44.dp)
                                .clip(CircleShape)
                                .background(MaterialTheme.colorScheme.primary)
                                .border(2.5.dp, Color.White, CircleShape)
                                .clickable { showPlayerMenuDialog = true },
                            contentAlignment = Alignment.Center
                        ) {
                            Text("🧭", fontSize = 22.sp)
                        }
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            val upgradeText = if (playerStats.equippedWeaponUpgradeLevel > 0) "+${playerStats.equippedWeaponUpgradeLevel}" else ""
                            Text(
                                text = "Lv.${playerStats.level} ATK:${playerStats.totalAtk} (${playerStats.equippedWeapon.emoji}$upgradeText)",
                                fontWeight = FontWeight.Bold,
                                fontSize = 13.sp
                            )
                            Text(
                                text = "🪙 ${playerStats.coins}",
                                fontWeight = FontWeight.ExtraBold,
                                fontSize = 15.sp,
                                color = Color(0xFFD97706)
                            )
                        }
                        Text(
                            text = "${playerStats.dexTitle}｜移動:${(playerStats.totalDistanceMeters / 1000f).let { "%.2f".format(it) }}km / ${playerStats.totalSteps}歩｜図鑑:${playerStats.normalCaughtCount}/${MasterData.brainrots.size}(${playerStats.dexCompletionPercent}%)",
                            fontSize = 10.sp,
                            color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.85f)
                        )
                        Spacer(modifier = Modifier.height(3.dp))
                        LinearProgressIndicator(
                            progress = { playerStats.levelProgress },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(5.dp)
                        )
                    }
                }

                if (activeBuffs.isNotEmpty()) {
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "発動中: ${activeBuffs.joinToString(" / ")}",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color(0xFFB45309)
                    )
                }

                Spacer(modifier = Modifier.height(6.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Button(
                        onClick = { showGachaDialog = true },
                        modifier = Modifier.weight(1f),
                        contentPadding = PaddingValues(horizontal = 1.dp, vertical = 4.dp)
                    ) {
                        Text("⚔️ガチャ", fontSize = 10.sp)
                    }
                    Button(
                        onClick = { showShopDialog = true },
                        modifier = Modifier.weight(1f),
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFD97706)),
                        contentPadding = PaddingValues(horizontal = 1.dp, vertical = 4.dp)
                    ) {
                        Text("🛒店", fontSize = 10.sp)
                    }
                    Button(
                        onClick = { showDexDialog = true },
                        modifier = Modifier.weight(1f),
                        contentPadding = PaddingValues(horizontal = 1.dp, vertical = 4.dp)
                    ) {
                        Text("📖図鑑", fontSize = 10.sp)
                    }
                    Button(
                        onClick = { showArenaDialog = true },
                        modifier = Modifier.weight(1f),
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFDC2626)),
                        contentPadding = PaddingValues(horizontal = 1.dp, vertical = 4.dp)
                    ) {
                        Text("🏆対戦", fontSize = 10.sp)
                    }
                    OutlinedButton(
                        onClick = {
                            fun executeExplore(targetLoc: LatLng) {
                                val usedRadar = playerStats.nextUncaughtRadar
                                val usedIncense = playerStats.nextRareIncense
                                val usedHabitat = playerStats.nextHabitatFilter
                                val hasExploreItem = usedRadar || usedIncense || usedHabitat != null

                                val cooldownMs = if (playerStats.hasAdSkipPass) 30 * 60 * 1000L else 60 * 60 * 1000L // 通常1時間 / パス30分
                                val moveUnlockMeters = 100f      // 100m移動で解除
                                val lastExplore = gameStorage.getLastExploreRecord()

                                if (!hasExploreItem && lastExplore != null) {
                                    val (lastLoc, lastTime) = lastExplore
                                    val distFromLast = distanceBetween(lastLoc, targetLoc)
                                    val elapsed = System.currentTimeMillis() - lastTime
                                    if (distFromLast < moveUnlockMeters && elapsed < cooldownMs) {
                                        val remainSec = ((cooldownMs - elapsed) / 1000L).coerceAtLeast(1L)
                                        val remainMin = remainSec / 60L
                                        val remainS = remainSec % 60L
                                        val timeLabel = if (remainMin > 0) "${remainMin}分${remainS}秒" else "${remainS}秒"
                                        val needMeters = (moveUnlockMeters - distFromLast).roundToInt().coerceAtLeast(1)
                                        statusText = "⏳ 同じ場所ではあと${timeLabel}後に探索可能（あと約${needMeters}m移動で即解除！）"
                                        return
                                    }
                                }

                                val newSpawns = spawnNearbyBrainrots(
                                    center = targetLoc,
                                    count = 6,
                                    caughtIds = playerStats.caughtMonsterIds,
                                    guaranteeUncaught = usedRadar,
                                    guaranteeRare = usedIncense,
                                    habitatFilter = usedHabitat
                                )
                                val newCoins = spawnNearbyCoins(targetLoc)
                                fieldSpawns = newSpawns
                                coinDrops = newCoins
                                lastSpawnCenter = targetLoc
                                gameStorage.saveExploreRecord(targetLoc)
                                cooldownTick = System.currentTimeMillis()
                                playerStats = gameStorage.consumeExplorationBuffs()

                                val effectNotes = mutableListOf<String>()
                                if (usedRadar) effectNotes.add("未取得レーダー発動")
                                if (usedIncense) effectNotes.add("SR以上確定")
                                if (usedHabitat != null) effectNotes.add("${usedHabitat}限定")
                                val prefix = if (effectNotes.isNotEmpty()) "【${effectNotes.joinToString("・")}】" else ""

                                statusText = if (newCoins.isNotEmpty()) {
                                    "${prefix}探索完了！敵 ${newSpawns.size}体 と 🪙 ${newCoins.size}個 を発見！"
                                } else {
                                    "${prefix}探索完了！ブレインロット ${newSpawns.size}体 が出現！"
                                }
                            }

                            if (hasLocationPermission) {
                                statusText = "📡 現在地を取得中..."
                                fusedLocationClient.getCurrentLocation(Priority.PRIORITY_HIGH_ACCURACY, null)
                                    .addOnSuccessListener { loc ->
                                        val targetLoc = if (loc != null) {
                                            val newPoint = LatLng(loc.latitude, loc.longitude)
                                            handleNewLocation(newPoint)
                                            newPoint
                                        } else {
                                            currentLocation
                                        }
                                        executeExplore(targetLoc)
                                    }
                                    .addOnFailureListener {
                                        executeExplore(currentLocation)
                                    }
                            } else {
                                executeExplore(currentLocation)
                            }
                        },
                        modifier = Modifier.weight(0.95f),
                        contentPadding = PaddingValues(horizontal = 2.dp, vertical = 4.dp)
                    ) {
                        val hasExploreItemNow = playerStats.nextUncaughtRadar || playerStats.nextRareIncense || playerStats.nextHabitatFilter != null
                        val remainMinNow = remember(currentLocation, cooldownTick, playerStats.hasAdSkipPass, hasExploreItemNow) {
                            if (hasExploreItemNow) return@remember 0L
                            val lastRec = gameStorage.getLastExploreRecord() ?: return@remember 0L
                            val cdMs = if (playerStats.hasAdSkipPass) 30 * 60 * 1000L else 60 * 60 * 1000L
                            val dist = distanceBetween(lastRec.first, currentLocation)
                            val elapsed = System.currentTimeMillis() - lastRec.second
                            if (dist < 100f && elapsed < cdMs) {
                                ((cdMs - elapsed) / 60000L) + 1L
                            } else 0L
                        }
                        Text(
                            text = if (remainMinNow > 0L) "⏳${remainMinNow}分" else "🔄探索",
                            fontSize = 10.sp
                        )
                    }
                }
            }
        }

        // サブステータス ＋ 取得済みスキップ切替
        Surface(
            color = MaterialTheme.colorScheme.surfaceVariant,
            modifier = Modifier
                .fillMaxWidth()
                .zIndex(2f)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 10.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = statusText,
                    fontSize = 11.sp,
                    modifier = Modifier.weight(1f)
                )
                Spacer(modifier = Modifier.width(4.dp))
                Surface(
                    color = Color(0xFFF3E8FF),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .border(1.dp, Color(0xFF7C3AED), RoundedCornerShape(12.dp))
                        .clickable {
                            canClaimDailyDice = gameStorage.canClaimDailyAdDice()
                            showSugorokuDialog = true
                        }
                ) {
                    Text(
                        text = "🎲${playerStats.sugorokuDice}",
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color(0xFF6D28D9),
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 3.dp)
                    )
                }
                Spacer(modifier = Modifier.width(4.dp))
                Surface(
                    color = Color(0xFFFCE7F3),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .border(1.dp, Color(0xFFDB2777), RoundedCornerShape(12.dp))
                        .clickable {
                            eventIdeas = gameStorage.loadUserEventIdeas()
                            votedIdeaIds = gameStorage.getVotedIdeaIds()
                            hasClaimedSubmitBonus = gameStorage.hasClaimedEventSubmitBonus()
                            showUserEventDialog = true
                        }
                ) {
                    Text(
                        text = "🗳️企画",
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color(0xFFBE185D),
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 3.dp)
                    )
                }
                Spacer(modifier = Modifier.width(4.dp))
                Surface(
                    color = if (bgmEnabled) Color(0xFFDBEAFE) else Color(0xFFE5E7EB),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .border(
                            1.dp,
                            if (bgmEnabled) Color(0xFF2563EB) else Color.Gray,
                            RoundedCornerShape(12.dp)
                        )
                        .clickable {
                            bgmEnabled = BgmManager.toggle(context)
                            statusText = if (bgmEnabled) "🔊 BGMをONにしました" else "🔇 BGMをOFFにしました"
                        }
                ) {
                    Text(
                        text = if (bgmEnabled) "🔊BGM" else "🔇BGM",
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        color = if (bgmEnabled) Color(0xFF1D4ED8) else Color.DarkGray,
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 3.dp)
                    )
                }
                Spacer(modifier = Modifier.width(4.dp))
                Surface(
                    color = if (playerStats.skipCaughtBattle) Color(0xFFDCFCE7) else Color(0xFFE5E7EB),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .border(
                            1.dp,
                            if (playerStats.skipCaughtBattle) Color(0xFF16A34A) else Color.Gray,
                            RoundedCornerShape(12.dp)
                        )
                        .clickable {
                            playerStats = gameStorage.toggleSkipCaughtBattle()
                            statusText = if (playerStats.skipCaughtBattle) {
                                "⚡ 取得済みスキップON（捕獲済みキャラはタップで即決着）"
                            } else {
                                "取得済みスキップOFF（通常バトル）"
                            }
                        }
                ) {
                    Text(
                        text = if (playerStats.skipCaughtBattle) "⚡既得スキップ:ON" else "既得スキップ:OFF",
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        color = if (playerStats.skipCaughtBattle) Color(0xFF15803D) else Color.DarkGray,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                    )
                }
                if (DEBUG_MODE_ENABLED) {
                    Spacer(modifier = Modifier.width(4.dp))
                    Surface(
                        color = Color(0xFFFEE2E2),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .border(1.dp, Color(0xFFDC2626), RoundedCornerShape(12.dp))
                            .clickable { showDebugDialog = true }
                    ) {
                        Text(
                            text = "🛠️DBG",
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color(0xFFB91C1C),
                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp)
                        )
                    }
                }
            }
        }

        // いつもの経路（ワンアクション目的地設定バー）
        if (savedRoutes.isNotEmpty()) {
            Surface(
                color = Color(0xFFFFFBEB),
                tonalElevation = 2.dp,
                modifier = Modifier
                    .fillMaxWidth()
                    .zIndex(2f)
            ) {
                LazyRow(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 8.dp, vertical = 4.dp),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    item {
                        Text("⭐いつもの経路:", fontSize = 10.sp, fontWeight = FontWeight.Bold, color = Color(0xFFB45309))
                    }
                    items(savedRoutes) { route ->
                        val isSelected = destination?.let {
                            distanceBetween(it, LatLng(route.lat, route.lon)) < 15f
                        } ?: false
                        Surface(
                            color = if (isSelected) Color(0xFFFDE68A) else Color.White,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .border(
                                    1.dp,
                                    if (isSelected) Color(0xFFD97706) else Color(0xFFF59E0B),
                                    RoundedCornerShape(12.dp)
                                )
                                .clickable {
                                    destination = LatLng(route.lat, route.lon)
                                    statusText = "📍 「${route.name}」を目的地に設定しました！"
                                }
                        ) {
                            Text(
                                text = "📍${route.name}",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color(0xFF92400E),
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                            )
                        }
                    }
                }
            }
        }

        // Googleマップエリア
        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .clipToBounds()
                .zIndex(0f)
        ) {
            val coinBitmap = remember { createCoinMarkerBitmap() }
            val heroBitmap = remember { createPixelHeroMarkerBitmap() }
            val busBitmap = remember { createBusStopMarkerBitmap() }
            val coroutineScope = rememberCoroutineScope()

            GoogleMap(
                modifier = Modifier.fillMaxSize(),
                cameraPositionState = cameraPositionState,
                properties = MapProperties(isMyLocationEnabled = false),
                uiSettings = MapUiSettings(
                    myLocationButtonEnabled = false,
                    zoomControlsEnabled = false,
                    compassEnabled = true
                ),
                onMapLongClick = { latLng ->
                    destination = latLng
                }
            ) {
                // 現在地（ドット絵キャラクター）
                key("player_hero_marker") {
                    val heroState = remember { MarkerState(position = currentLocation) }
                    LaunchedEffect(currentLocation) {
                        heroState.position = currentLocation
                    }
                    val heroIcon = remember {
                        runCatching { BitmapDescriptorFactory.fromBitmap(heroBitmap) }.getOrNull()
                    }
                    Marker(
                        state = heroState,
                        title = "🚶 あなた (Lv.${playerStats.level})",
                        snippet = playerStats.companionMonster?.let { "お供: ${it.emoji}${it.name}" } ?: "お散歩探索中！",
                        anchor = Offset(0.5f, 0.78f),
                        zIndex = 10f,
                        icon = heroIcon
                    )
                }

                // シェアサイクルポート（HELLO CYCLING / ドコモ・バイクシェア / LUUP等）
                if (showBikeMarkers) {
                    stations.forEach { st ->
                        key(st.id) {
                            val state = remember(st.id) { MarkerState(position = LatLng(st.lat, st.lon)) }
                            val hue = when {
                                st.brand.contains("ドコモ") || st.brand.contains("docomo", true) -> BitmapDescriptorFactory.HUE_RED
                                st.brand.contains("LUUP", true) -> BitmapDescriptorFactory.HUE_GREEN
                                else -> BitmapDescriptorFactory.HUE_AZURE
                            }
                            Marker(
                                state = state,
                                title = "🚲 [${st.brand}] ${st.name}",
                                snippet = "利用可能: ${st.bikesAvailable}台（タップで目的地セット可）",
                                icon = runCatching {
                                    BitmapDescriptorFactory.defaultMarker(hue)
                                }.getOrNull()
                            )
                        }
                    }
                }

                // バス停マーカー
                if (showBusMarkers) {
                    busStops.forEach { bus ->
                        key(bus.id) {
                            val state = remember(bus.id) { MarkerState(position = LatLng(bus.lat, bus.lon)) }
                            val busIcon = remember(bus.id) {
                                runCatching { BitmapDescriptorFactory.fromBitmap(busBitmap) }.getOrNull()
                            }
                            Marker(
                                state = state,
                                title = "🚌 ${bus.name}",
                                snippet = if (bus.operator.isNotEmpty()) "運行: ${bus.operator}" else "バス停",
                                anchor = Offset(0.5f, 0.5f),
                                icon = busIcon
                            )
                        }
                    }
                }

                // フィールド上のドロップコイン（タップで即獲得）
                coinDrops.forEach { drop ->
                    key(drop.dropId) {
                        val state = remember(drop.dropId) { MarkerState(position = drop.location) }
                        val coinIcon = remember(drop.dropId) {
                            runCatching { BitmapDescriptorFactory.fromBitmap(coinBitmap) }.getOrNull()
                        }
                        Marker(
                            state = state,
                            title = "🪙 ドロップコイン (+${drop.amount}🪙)",
                            anchor = Offset(0.5f, 0.5f),
                            icon = coinIcon,
                            onClick = {
                                SfxManager.playCoin()
                                playerStats = gameStorage.addCoins(drop.amount)
                                coinDrops = coinDrops.filter { it.dropId != drop.dropId }
                                statusText = "🪙 フィールドのコイン（+${drop.amount}🪙）を拾った！"
                                true
                            }
                        )
                    }
                }

                // フィールド上のブレインロット（タップでバトル / 既得スキップ）
                fieldSpawns.forEach { spawn ->
                    key(spawn.spawnId) {
                        val state = remember(spawn.spawnId) { MarkerState(position = spawn.location) }
                        val monsterIcon = remember(spawn.spawnId) {
                            runCatching {
                                BitmapDescriptorFactory.fromBitmap(
                                    createMonsterMarkerBitmap(context, spawn.monster)
                                )
                            }.getOrNull()
                        }
                        Marker(
                            state = state,
                            title = "${spawn.monster.name} [${spawn.monster.rarity}]",
                            anchor = Offset(0.5f, 0.5f),
                            icon = monsterIcon,
                            onClick = {
                                val isCaught = playerStats.caughtMonsterIds.contains(spawn.monster.id)
                                if (playerStats.skipCaughtBattle && isCaught) {
                                    val won = simulateQuickBattle(playerStats, spawn.monster)
                                    if (won) {
                                        val (updated, gainedCoins, _) = gameStorage.recordMonsterCatch(spawn.monster)
                                        playerStats = updated
                                        fieldSpawns = fieldSpawns.filter { it.spawnId != spawn.spawnId }
                                        statusText = "⚡スキップ勝利！${spawn.monster.name} (+${gainedCoins}🪙)"
                                    } else {
                                        statusText = "⚡スキップ敗北… ${spawn.monster.name} は強すぎた！武器を強化しよう"
                                    }
                                } else {
                                    activeBattle = spawn
                                }
                                true
                            }
                        )
                    }
                }

                // 目的地ピン
                destination?.let { dest ->
                    key(dest) {
                        val destState = remember(dest) { MarkerState(position = dest) }
                        Marker(
                            state = destState,
                            title = "目的地",
                            icon = runCatching {
                                BitmapDescriptorFactory.defaultMarker(BitmapDescriptorFactory.HUE_RED)
                            }.getOrNull()
                        )
                    }
                }
            }

            // マップ右上オーバーレイ：自転車・バス表示切替 ＋ このエリアを再読込 ＋ 現在地へ戻る
            Column(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(10.dp),
                horizontalAlignment = Alignment.End,
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    // 自転車ポート表示トグル
                    Surface(
                        color = if (showBikeMarkers) Color(0xFF0284C7) else Color.White.copy(alpha = 0.92f),
                        shadowElevation = 4.dp,
                        shape = RoundedCornerShape(20.dp),
                        modifier = Modifier
                            .border(1.5.dp, Color(0xFF0284C7), RoundedCornerShape(20.dp))
                            .clickable {
                                showBikeMarkers = !showBikeMarkers
                                statusText = if (showBikeMarkers) "🚲 自転車ポート表示ON (${stations.size}件)" else "🚲 自転車ポートを非表示にしました"
                            }
                    ) {
                        Text(
                            text = "🚲 ${stations.size}",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = if (showBikeMarkers) Color.White else Color(0xFF0369A1),
                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp)
                        )
                    }

                    // バス停表示トグル
                    Surface(
                        color = if (showBusMarkers) Color(0xFF16A34A) else Color.White.copy(alpha = 0.92f),
                        shadowElevation = 4.dp,
                        shape = RoundedCornerShape(20.dp),
                        modifier = Modifier
                            .border(1.5.dp, Color(0xFF16A34A), RoundedCornerShape(20.dp))
                            .clickable {
                                showBusMarkers = !showBusMarkers
                                statusText = if (showBusMarkers) "🚌 バス停表示ON (${busStops.size}件)" else "🚌 バス停を非表示にしました"
                            }
                    ) {
                        Text(
                            text = "🚌 ${busStops.size}",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = if (showBusMarkers) Color.White else Color(0xFF15803D),
                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp)
                        )
                    }
                }

                // リロード（今見ている地図の中心で再検索）＋ 現在地へ戻るボタン
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Surface(
                        color = Color.White.copy(alpha = 0.95f),
                        shadowElevation = 4.dp,
                        shape = RoundedCornerShape(20.dp),
                        modifier = Modifier
                            .border(1.5.dp, Color(0xFF4B5563), RoundedCornerShape(20.dp))
                            .clickable(enabled = !isRefreshingTransit) {
                                val camCenter = cameraPositionState.position.target
                                coroutineScope.launch {
                                    refreshTransitAround(camCenter, announce = true)
                                }
                            }
                    ) {
                        Text(
                            text = if (isRefreshingTransit) "⏳読込中" else "🔄再読込",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color(0xFF1F2937),
                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp)
                        )
                    }

                    Surface(
                        color = Color.White.copy(alpha = 0.95f),
                        shadowElevation = 4.dp,
                        shape = CircleShape,
                        modifier = Modifier
                            .size(32.dp)
                            .border(1.5.dp, Color(0xFF2563EB), CircleShape)
                            .clickable {
                                coroutineScope.launch {
                                    cameraPositionState.animate(
                                        update = CameraUpdateFactory.newLatLngZoom(currentLocation, 15.8f),
                                        durationMs = 500
                                    )
                                    refreshTransitAround(currentLocation, announce = false)
                                }
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        Box(
                            modifier = Modifier.fillMaxSize(),
                            contentAlignment = Alignment.Center
                        ) {
                            Text("🎯", fontSize = 14.sp)
                        }
                    }
                }
            }
        }

        // 目的地設定時の移動手段比較カード
        destination?.let { dest ->
            val options = remember(currentLocation, dest, stations) {
                buildTransportOptions(currentLocation, dest, stations)
            }
            Surface(
                tonalElevation = 6.dp,
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 260.dp)
                    .zIndex(2f)
            ) {
                Column(modifier = Modifier.padding(12.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        val distM = distanceBetween(currentLocation, dest).roundToInt()
                        Text(
                            text = "目的地まで 約${distM}m (+10🪙)",
                            fontWeight = FontWeight.Bold,
                            fontSize = 15.sp
                        )
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            OutlinedButton(
                                onClick = { showSaveRouteDialog = true },
                                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp)
                            ) {
                                Text("⭐経路登録", fontSize = 11.sp)
                            }
                            Spacer(modifier = Modifier.width(4.dp))
                            TextButton(onClick = { destination = null }) {
                                Text("閉じる")
                            }
                        }
                    }
                    LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(options) { opt ->
                            Card(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable {
                                        playerStats = gameStorage.addActionBonus()
                                        openExternalUrl(context, opt.actionUrl)
                                    }
                            ) {
                                Row(
                                    modifier = Modifier
                                        .padding(12.dp)
                                        .fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(opt.title, fontWeight = FontWeight.Bold, fontSize = 15.sp)
                                        Text(opt.subtitle, fontSize = 12.sp, color = Color.Gray)
                                    }
                                    Text(
                                        opt.estimate,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showSaveRouteDialog && destination != null) {
        SaveRouteDialog(
            savedRoutes = savedRoutes,
            onSave = { slot, name ->
                savedRoutes = gameStorage.saveRoute(slot, name, destination!!)
                statusText = "⭐ いつもの経路「$name」を登録しました！"
            },
            onDelete = { slot ->
                savedRoutes = gameStorage.deleteRoute(slot)
                statusText = "🗑️ 登録経路を削除しました"
            },
            onDismiss = { showSaveRouteDialog = false }
        )
    }

    if (showPlayerMenuDialog) {
        PlayerMenuDialog(
            stats = playerStats,
            onSetCompanion = { mId ->
                playerStats = gameStorage.setCompanion(mId)
                val comp = playerStats.companionMonster
                statusText = if (comp != null) {
                    val intimacy = playerStats.currentCompanionIntimacy
                    "⭐ ${comp.name} をお供にした！（❤️$intimacy/$MAX_INTIMACY｜${companionSkillDesc(comp, intimacy)}）"
                } else {
                    "お供を外しました"
                }
            },
            onEquipWeapon = { weaponId ->
                playerStats = gameStorage.equipWeapon(weaponId)
                statusText = "⚔️ 「${playerStats.equippedWeapon.name}」を装備しました！"
            },
            onUpgradeWithDuplicate = { weaponId ->
                val res = gameStorage.upgradeWeaponWithDuplicate(weaponId)
                if (res != null) {
                    playerStats = res.first
                    statusText = res.second
                    res.second
                } else null
            },
            onAdRetryUpgrade = { weaponId, onResult ->
                if (playerStats.hasAdSkipPass) {
                    val res = gameStorage.retryWeaponUpgradeFree(weaponId)
                    if (res != null) {
                        playerStats = res.first
                        statusText = res.second
                        onResult(res.second)
                    }
                } else {
                    RewardedAdManager.showAd(
                        activity = context as? Activity,
                        onRewardEarned = {
                            val res = gameStorage.retryWeaponUpgradeFree(weaponId)
                            if (res != null) {
                                playerStats = res.first
                                statusText = res.second
                                onResult(res.second)
                            }
                        },
                        onUnavailable = { errMsg ->
                            statusText = errMsg
                            onResult(errMsg)
                        }
                    )
                }
            },
            onSelectTitle = { title ->
                playerStats = gameStorage.setSelectedTitle(title)
                statusText = "🏅 称号を「${playerStats.dexTitle}」に変更しました！"
            },
            onOpenDex = { showDexDialog = true },
            onDismiss = { showPlayerMenuDialog = false }
        )
    }

    if (showGachaDialog) {
        WeaponGachaDialog(
            stats = playerStats,
            onPullGacha = {
                val res = gameStorage.pullGacha()
                if (res != null) {
                    playerStats = res.first
                    res.second
                } else null
            },
            onPullGacha10 = {
                val res = gameStorage.pullGachaTen()
                if (res != null) {
                    playerStats = res.first
                    res.second
                } else null
            },
            onEquipWeapon = { weaponId ->
                playerStats = gameStorage.equipWeapon(weaponId)
            },
            onUpgradeWithDuplicate = { weaponId ->
                val res = gameStorage.upgradeWeaponWithDuplicate(weaponId)
                if (res != null) {
                    playerStats = res.first
                    statusText = res.second
                    res.second
                } else null
            },
            onAdRetryUpgrade = { weaponId, onResult ->
                if (playerStats.hasAdSkipPass) {
                    val res = gameStorage.retryWeaponUpgradeFree(weaponId)
                    if (res != null) {
                        playerStats = res.first
                        statusText = res.second
                        onResult(res.second)
                    }
                } else {
                    RewardedAdManager.showAd(
                        activity = context as? Activity,
                        onRewardEarned = {
                            val res = gameStorage.retryWeaponUpgradeFree(weaponId)
                            if (res != null) {
                                playerStats = res.first
                                statusText = res.second
                                onResult(res.second)
                            }
                        },
                        onUnavailable = { errMsg ->
                            statusText = errMsg
                            onResult(errMsg)
                        }
                    )
                }
            },
            onDismiss = { showGachaDialog = false }
        )
    }

    if (showShopDialog) {
        ItemShopDialog(
            stats = playerStats,
            onBuyItem = { item ->
                val res = gameStorage.buyShopItem(item)
                if (res != null) {
                    playerStats = res.first
                    statusText = res.second
                    res.second
                } else null
            },
            onAdRetryUpgrade = { weaponId, onResult ->
                if (playerStats.hasAdSkipPass) {
                    val res = gameStorage.retryWeaponUpgradeFree(weaponId)
                    if (res != null) {
                        playerStats = res.first
                        statusText = res.second
                        onResult(res.second)
                    }
                } else {
                    RewardedAdManager.showAd(
                        activity = context as? Activity,
                        onRewardEarned = {
                            val res = gameStorage.retryWeaponUpgradeFree(weaponId)
                            if (res != null) {
                                playerStats = res.first
                                statusText = res.second
                                onResult(res.second)
                            }
                        },
                        onUnavailable = { errMsg ->
                            statusText = errMsg
                            onResult(errMsg)
                        }
                    )
                }
            },
            onPurchaseAdSkipPass = {
                playerStats = gameStorage.setAdSkipPass(true)
                statusText = "👑 広告スキップ＆快適パスを有効化しました！"
            },
            onDismiss = { showShopDialog = false }
        )
    }

    if (showDexDialog) {
        BrainrotDexDialog(
            caughtIds = playerStats.caughtMonsterIds,
            companionId = playerStats.companionMonsterId,
            intimacyMap = playerStats.companionIntimacy,
            intimacyPointsMap = playerStats.companionIntimacyPoints,
            defeatedSecretBoss = playerStats.defeatedSecretBoss,
            onSetCompanion = { mId ->
                playerStats = gameStorage.setCompanion(mId)
                val comp = playerStats.companionMonster
                statusText = if (comp != null) {
                    val intimacy = playerStats.currentCompanionIntimacy
                    "⭐ ${comp.name} をお供にした！（❤️$intimacy/$MAX_INTIMACY｜${companionSkillDesc(comp, intimacy)}）"
                } else {
                    "お供を外しました"
                }
            },
            onChallengeSecretBoss = {
                activeBattle = FieldSpawn(
                    spawnId = "secret_boss_encounter",
                    monster = SECRET_BOSS_MONSTER,
                    location = currentLocation
                )
            },
            onDismiss = { showDexDialog = false }
        )
    }

    if (showUserEventDialog) {
        UserEventDialog(
            stats = playerStats,
            ideas = eventIdeas,
            votedIds = votedIdeaIds,
            hasClaimedSubmitBonus = hasClaimedSubmitBonus,
            onVoteIdea = { idea ->
                val res = gameStorage.voteUserBrainrotIdea(idea)
                if (res != null) {
                    playerStats = res.first
                    eventIdeas = gameStorage.loadUserEventIdeas()
                    votedIdeaIds = gameStorage.getVotedIdeaIds()
                    statusText = res.second
                    res.second
                } else null
            },
            onSubmitIdea = { name, enName, habitat, motif, desc, emoji, skillType, skillName, author ->
                val res = gameStorage.submitUserBrainrotIdea(
                    name = name,
                    englishName = enName,
                    habitat = habitat,
                    motif = motif,
                    description = desc,
                    emoji = emoji,
                    skillType = skillType,
                    skillName = skillName,
                    authorName = author
                )
                playerStats = res.first
                eventIdeas = gameStorage.loadUserEventIdeas()
                votedIdeaIds = gameStorage.getVotedIdeaIds()
                hasClaimedSubmitBonus = gameStorage.hasClaimedEventSubmitBonus()
                statusText = res.second
                res.second
            },
            onDismiss = { showUserEventDialog = false }
        )
    }

    if (showSugorokuDialog) {
        SugorokuEventDialog(
            stats = playerStats,
            canClaimDailyAdDice = canClaimDailyDice,
            onRollResult = { roll ->
                val res = gameStorage.rollSugoroku(roll)
                if (res != null) {
                    playerStats = res.first
                    statusText = if (res.third) {
                        "🌟 お散歩すごろくゴール！EXキャラ＆報酬ゲット！"
                    } else {
                        "🎲 すごろく ${res.first.sugorokuPos}/${SUGOROKU_GOAL_POS}マス目！"
                    }
                    Pair(res.second, res.third)
                } else null
            },
            onClaimDailyAdDice = { onResult ->
                if (playerStats.hasAdSkipPass) {
                    playerStats = gameStorage.claimDailyAdDice()
                    canClaimDailyDice = false
                    onResult("👑 パス特典で今日のボーナスサイコロ +1個 を獲得！")
                } else {
                    RewardedAdManager.showAd(
                        activity = context as? Activity,
                        onRewardEarned = {
                            playerStats = gameStorage.claimDailyAdDice()
                            canClaimDailyDice = false
                            onResult("🎬 動画視聴完了！今日のボーナスサイコロ +1個 を獲得！")
                        },
                        onUnavailable = { errMsg ->
                            onResult(errMsg)
                        }
                    )
                }
            },
            onOpenDex = { showDexDialog = true },
            onDismiss = { showSugorokuDialog = false }
        )
    }

    if (showArenaDialog) {
        ArenaBattleDialog(
            stats = playerStats,
            onWin = {
                val (updated, rewardCoins) = gameStorage.recordArenaWin()
                playerStats = updated
                statusText = "🏆 アリーナ勝利！${updated.arenaWinStreak}連勝 (+${rewardCoins}🪙)"
                rewardCoins
            },
            onLose = {
                val (updated, lostStreak) = gameStorage.recordArenaLose()
                playerStats = updated
                statusText = "💥 アリーナ敗北…（連勝リセット）"
                lostStreak
            },
            onAdRestoreStreak = { lostStreak, onResult ->
                if (playerStats.hasAdSkipPass) {
                    playerStats = gameStorage.restoreArenaWinStreak(lostStreak)
                    val msg = "👑 パス特典で連勝カウント（${lostStreak}連勝）を即復活しました！"
                    statusText = msg
                    onResult(true, msg)
                } else {
                    RewardedAdManager.showAd(
                        activity = context as? Activity,
                        onRewardEarned = {
                            playerStats = gameStorage.restoreArenaWinStreak(lostStreak)
                            val msg = "🎬 連勝カウント（${lostStreak}連勝）を復活しました！"
                            statusText = msg
                            onResult(true, msg)
                        },
                        onUnavailable = { errMsg ->
                            statusText = errMsg
                            onResult(false, errMsg)
                        }
                    )
                }
            },
            onOpenDex = { showDexDialog = true },
            onDismiss = { showArenaDialog = false }
        )
    }

    if (DEBUG_MODE_ENABLED && showDebugDialog) {
        DebugModeDialog(
            stats = playerStats,
            onSetLevel = { lv -> playerStats = gameStorage.debugSetLevel(lv) },
            onAddCoins = { d -> playerStats = gameStorage.debugAddCoins(d) },
            onSetCoins = { amt -> playerStats = gameStorage.debugSetCoins(amt) },
            onSetWeaponLevel = { lv -> playerStats = gameStorage.debugSetEquippedWeaponLevel(lv) },
            onSetCompanionIntimacy = { v -> playerStats = gameStorage.debugSetCompanionIntimacy(v) },
            onResetCooldown = {
                gameStorage.debugResetExploreCooldown()
                cooldownTick = System.currentTimeMillis()
                statusText = "🛠️ 探索クールダウンを解除しました"
            },
            onUnlockAllDex = { playerStats = gameStorage.debugUnlockAllDex() },
            onUnlockAllWeapons = { playerStats = gameStorage.debugUnlockAllWeapons() },
            onToggleAdSkipPass = { playerStats = gameStorage.setAdSkipPass(!playerStats.hasAdSkipPass) },
            onAddSugorokuDice = { d -> playerStats = gameStorage.debugAddSugorokuDice(d) },
            onResetAllData = {
                playerStats = gameStorage.debugResetAllData()
                statusText = "🛠️ セーブデータを初期化しました"
            },
            onDismiss = { showDebugDialog = false }
        )
    }

    activeBattle?.let { spawn ->
        BattleDialog(
            spawn = spawn,
            playerStats = playerStats,
            onConsumeItem = { itemType ->
                playerStats = gameStorage.consumeBattleItem(itemType)
            },
            onWin = { openDex ->
                if (spawn.monster.id == SECRET_BOSS_MONSTER.id) {
                    val (updated, gainedCoins) = gameStorage.recordSecretBossDefeat()
                    playerStats = updated
                    statusText = "🌌 隠しボス撃破！称号「${updated.dexTitle}」獲得！(+${gainedCoins}🪙)"
                } else {
                    val (updated, gainedCoins, _) = gameStorage.recordMonsterCatch(spawn.monster)
                    playerStats = updated
                    fieldSpawns = fieldSpawns.filter { it.spawnId != spawn.spawnId }
                    statusText = "${spawn.monster.name} をゲット！(+${gainedCoins}🪙)"
                }
                activeBattle = null
                if (openDex) {
                    showDexDialog = true
                }
            },
            onEscapeOrLose = {
                activeBattle = null
            }
        )
    }
}


private fun createPixelHeroMarkerBitmap(): android.graphics.Bitmap {
    // 16x16 レトロRPG風ドット絵キャラクター（お散歩勇者）を拡大描画
    val size = 128
    val bmp = android.graphics.Bitmap.createBitmap(size, size, android.graphics.Bitmap.Config.ARGB_8888)
    val canvas = android.graphics.Canvas(bmp)
    val paint = android.graphics.Paint().apply { isAntiAlias = false }

    // 足元の影＆レーダーリング
    val ringPaint = android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG).apply {
        color = android.graphics.Color.argb(65, 37, 99, 235)
        style = android.graphics.Paint.Style.FILL
    }
    canvas.drawCircle(size / 2f, size * 0.78f, size * 0.30f, ringPaint)

    val borderRing = android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG).apply {
        color = android.graphics.Color.rgb(59, 130, 246)
        style = android.graphics.Paint.Style.STROKE
        strokeWidth = 4f
    }
    canvas.drawCircle(size / 2f, size * 0.78f, size * 0.30f, borderRing)

    val grid = listOf(
        "....RRRRRR......",
        "...RRRRRRRR.....",
        "...WWWWWWWW.....",
        "...SSSSSSSS.....",
        "..SSKSSSSKSS....",
        "..SSSSSSSSSS....",
        "...SSSSSSSS.....",
        "..BBBBBBBBBB....",
        ".BBBBYYYYBBBB...",
        ".SSBBBBBBBBSS...",
        ".SSBBBBBBBBSS...",
        "...BBBBBBBB.....",
        "...NNN..NNN.....",
        "...NNN..NNN.....",
        "..KKKK..KKKK....",
        "................"
    )
    val palette = mapOf(
        'R' to android.graphics.Color.rgb(239, 68, 68),   // 赤いキャップ
        'W' to android.graphics.Color.rgb(255, 255, 255), // 白いツバ・ハイライト
        'S' to android.graphics.Color.rgb(253, 224, 171), // 肌色
        'K' to android.graphics.Color.rgb(30, 41, 59),    // 黒（目・靴）
        'B' to android.graphics.Color.rgb(37, 99, 235),   // 青い冒険ジャケット
        'Y' to android.graphics.Color.rgb(250, 204, 21),  // 黄金バックル
        'N' to android.graphics.Color.rgb(30, 58, 138)    // 紺ズボン
    )
    val pxSize = 6f
    val offsetX = (size - 16 * pxSize) / 2f + 3f
    val offsetY = 12f
    for (y in grid.indices) {
        val row = grid[y]
        for (x in row.indices) {
            val ch = row[x]
            val col = palette[ch] ?: continue
            paint.color = col
            canvas.drawRect(
                offsetX + x * pxSize,
                offsetY + y * pxSize,
                offsetX + (x + 1) * pxSize,
                offsetY + (y + 1) * pxSize,
                paint
            )
        }
    }
    return bmp
}


private fun createBusStopMarkerBitmap(): android.graphics.Bitmap {
    val size = 84
    val bmp = android.graphics.Bitmap.createBitmap(size, size, android.graphics.Bitmap.Config.ARGB_8888)
    val canvas = android.graphics.Canvas(bmp)
    val bgPaint = android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG).apply {
        color = android.graphics.Color.rgb(22, 163, 74)
        style = android.graphics.Paint.Style.FILL
    }
    val borderPaint = android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG).apply {
        color = android.graphics.Color.WHITE
        style = android.graphics.Paint.Style.STROKE
        strokeWidth = 5f
    }
    canvas.drawCircle(size / 2f, size / 2f, size * 0.42f, bgPaint)
    canvas.drawCircle(size / 2f, size / 2f, size * 0.42f, borderPaint)

    val textPaint = android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG).apply {
        color = android.graphics.Color.WHITE
        textSize = 36f
        textAlign = android.graphics.Paint.Align.CENTER
        isFakeBoldText = true
    }
    val yPos = (size / 2f) - ((textPaint.descent() + textPaint.ascent()) / 2f)
    canvas.drawText("🚌", size / 2f, yPos, textPaint)
    return bmp
}

private suspend fun fetchAllNearbyBikeStations(lat: Double, lon: Double): List<BikeStation> =
    kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
        val all = mutableListOf<BikeStation>()
        // 1. 既存の HELLO CYCLING 取得
        runCatching {
            all.addAll(fetchNearbyHelloCycling(lat, lon))
        }

        // 2. ドコモ・バイクシェア (GBFS公開API)
        val gbfsFeeds = listOf(
            "ドコモ・バイクシェア" to Pair(
                "https://api-public.odpt.org/api/v4/gbfs/docomo-cycle/station_information.json",
                "https://api-public.odpt.org/api/v4/gbfs/docomo-cycle/station_status.json"
            ),
            "LUUP" to Pair(
                "https://gbfs.luup.sc/gbfs/2.3/tokyo/en/station_information.json",
                "https://gbfs.luup.sc/gbfs/2.3/tokyo/en/station_status.json"
            )
        )

        for ((brandName, urls) in gbfsFeeds) {
            runCatching {
                val (infoUrl, statusUrl) = urls
                val infoJsonStr = java.net.URL(infoUrl).openConnection().apply {
                    connectTimeout = 5000
                    readTimeout = 5000
                }.getInputStream().bufferedReader().use { it.readText() }

                val statusMap = mutableMapOf<String, Int>()
                runCatching {
                    val statusJsonStr = java.net.URL(statusUrl).openConnection().apply {
                        connectTimeout = 5000
                        readTimeout = 5000
                    }.getInputStream().bufferedReader().use { it.readText() }
                    val sArr = org.json.JSONObject(statusJsonStr).getJSONObject("data").getJSONArray("stations")
                    for (i in 0 until sArr.length()) {
                        val obj = sArr.getJSONObject(i)
                        val sid = obj.optString("station_id")
                        val bikes = obj.optInt("num_bikes_available", obj.optInt("num_vehicles_available", 0))
                        if (sid.isNotEmpty()) statusMap[sid] = bikes
                    }
                }

                val iArr = org.json.JSONObject(infoJsonStr).getJSONObject("data").getJSONArray("stations")
                for (i in 0 until iArr.length()) {
                    val obj = iArr.getJSONObject(i)
                    val sLat = obj.optDouble("lat", 0.0)
                    val sLon = obj.optDouble("lon", 0.0)
                    if (sLat == 0.0 && sLon == 0.0) continue
                    val dist = distanceBetween(LatLng(lat, lon), LatLng(sLat, sLon))
                    if (dist <= 1200f) {
                        val sid = obj.optString("station_id", "${brandName}_$i")
                        val name = obj.optString("name", "${brandName}ポート")
                        all.add(
                            BikeStation(
                                id = "${brandName}_$sid",
                                name = name,
                                lat = sLat,
                                lon = sLon,
                                bikesAvailable = statusMap[sid] ?: 1,
                                distanceMeters = dist,
                                brand = brandName
                            )
                        )
                    }
                }
            }
        }

        all.distinctBy { "${(it.lat * 10000).toInt()}_${(it.lon * 10000).toInt()}_${it.brand}" }
            .sortedBy { it.distanceMeters }
            .take(45)
    }

private suspend fun fetchNearbyBusStops(lat: Double, lon: Double): List<BusStop> =
    kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
        val result = mutableListOf<BusStop>()
        runCatching {
            val query = "[out:json][timeout:10];node(around:900,$lat,$lon)[highway=bus_stop];out body 40;"
            val encoded = java.net.URLEncoder.encode(query, "UTF-8")
            val url = java.net.URL("https://overpass-api.de/api/interpreter?data=$encoded")
            val conn = (url.openConnection() as java.net.HttpURLConnection).apply {
                connectTimeout = 6000
                readTimeout = 6000
                setRequestProperty("User-Agent", "BrainWalkApp/1.0")
            }
            val body = conn.inputStream.bufferedReader().use { it.readText() }
            val elements = org.json.JSONObject(body).optJSONArray("elements") ?: return@runCatching
            for (i in 0 until elements.length()) {
                val el = elements.getJSONObject(i)
                val bLat = el.optDouble("lat", 0.0)
                val bLon = el.optDouble("lon", 0.0)
                if (bLat == 0.0 && bLon == 0.0) continue
                val tags = el.optJSONObject("tags")
                val name = tags?.optString("name")?.takeIf { it.isNotEmpty() } ?: "バス停"
                val op = tags?.optString("operator")?.takeIf { it.isNotEmpty() }
                    ?: tags?.optString("network")?.takeIf { it.isNotEmpty() } ?: ""
                val dist = distanceBetween(LatLng(lat, lon), LatLng(bLat, bLon))
                result.add(
                    BusStop(
                        id = "bus_${el.optLong("id", i.toLong())}",
                        name = name,
                        operator = op,
                        lat = bLat,
                        lon = bLon,
                        distanceMeters = dist
                    )
                )
            }
        }
        result.sortedBy { it.distanceMeters }.take(35)
    }
