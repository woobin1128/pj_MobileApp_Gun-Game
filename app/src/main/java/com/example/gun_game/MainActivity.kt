package com.example.gun_game

import android.annotation.SuppressLint
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.gun_game.ui.theme.Gun_gameTheme
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.sqrt
import kotlin.random.Random

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            Gun_gameTheme {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = MaterialTheme.colorScheme.background
                ) {
                    MainApp()
                }
            }
        }
    }
}

enum class Screen {
    HOME,
    GAME
}

// 총기 종류 및 스펙 정의
enum class WeaponType(
    val title: String,
    val subtitle: String,
    val maxBullets: Int,
    val fireIntervalMs: Long,
    val reloadTimeMs: Long,
    val crosshairRadiusDp: Dp,
    val multiHit: Boolean,
    val specialTargetHp: Int
) {
    SMG(
        title = "기관단총",
        subtitle = "빠른 연사 속도로 빠르게 타겟들을 해치울 수 있다",
        maxBullets = 30,
        fireIntervalMs = 200L,
        reloadTimeMs = 1750L,
        crosshairRadiusDp = 5.dp, // 지름 10dp (10px)
        multiHit = false,
        specialTargetHp = 10
    ),
    PUMP_SHOTGUN(
        title = "펌프액션 샷건",
        subtitle = "조준 범위 내에 존재하는 모든 타겟을 일망타진할 수 있다",
        maxBullets = 4,
        fireIntervalMs = 750L, // 격발 텀 0.75초
        reloadTimeMs = 1250L,
        crosshairRadiusDp = 75.dp, // 지름 150dp (150px)
        multiHit = true,
        specialTargetHp = 3
    ),
    DESERT_EAGLE(
        title = "데저트 이글",
        subtitle = "느리지만 정확하고 강력한 위력으로 타겟을 여럿 꿰뚫을 수 있다",
        maxBullets = 8,
        fireIntervalMs = 500L,
        reloadTimeMs = 750L,
        crosshairRadiusDp = 5.dp, // 지름 10dp (10px)
        multiHit = true,
        specialTargetHp = 3
    )
}

data class Bubble(
    val id: Int,
    var position: Offset,
    val radius: Float,
    val color: Color,
    val creationTime: Long = System.currentTimeMillis(),
    val velocityX: Float = 0f,
    val velocityY: Float = 0f,
    val isSpecial: Boolean = false,
    var hp: Int = 1,
    val maxHp: Int = 1
)

class GameState(
    initialBubbles: List<Bubble> = emptyList(),
    maxBullets: Int = 8
) {
    var bubbles by mutableStateOf(initialBubbles)
    var score by mutableIntStateOf(0)
    var isGameOver by mutableStateOf(false)
    var timeLeft by mutableIntStateOf(60)
    var bullets by mutableIntStateOf(maxBullets)
    var isReloading by mutableStateOf(false)
}

// 랜덤 생성되는 타겟 크기를 기존(30~55)에서 20px 증가시켜 (50~75px)로 변경
fun makeNewBubble(maxWidth: Dp, maxHeight: Dp): Bubble {
    return Bubble(
        id = Random.nextInt(),
        position = Offset(
            x = Random.nextFloat() * (maxWidth.value - 80).coerceAtLeast(10f),
            y = Random.nextFloat() * (maxHeight.value - 80).coerceAtLeast(10f)
        ),
        radius = Random.nextFloat() * 25 + 50, // 최소 50px, 최대 75px
        color = Color(
            red = Random.nextInt(100, 256),
            green = Random.nextInt(100, 256),
            blue = Random.nextInt(100, 256),
            alpha = 200
        )
    )
}

fun makeSpecialBubble(maxWidth: Dp, maxHeight: Dp, selectedWeapon: WeaponType): Bubble {
    return Bubble(
        id = Random.nextInt(),
        position = Offset(
            x = Random.nextFloat() * (maxWidth.value - 90).coerceAtLeast(10f),
            y = Random.nextFloat() * (maxHeight.value - 90).coerceAtLeast(10f)
        ),
        radius = 55f,
        color = Color(0xFFFFD700), // Gold
        isSpecial = true,
        hp = selectedWeapon.specialTargetHp,
        maxHp = selectedWeapon.specialTargetHp
    )
}

@Composable
fun MainApp() {
    var currentScreen by remember { mutableStateOf(Screen.HOME) }
    var selectedWeapon by remember { mutableStateOf(WeaponType.SMG) }

    // 총기별 최고 기록 저장 Map (초기값: 모두 0점)
    var highScores by remember {
        mutableStateOf(
            mapOf(
                WeaponType.SMG to 0,
                WeaponType.PUMP_SHOTGUN to 0,
                WeaponType.DESERT_EAGLE to 0
            )
        )
    }

    // 기록 갱신 함수
    val updateHighScore: (WeaponType, Int) -> Unit = { weapon, score ->
        val currentHigh = highScores[weapon] ?: 0
        if (score > currentHigh) {
            highScores = highScores.toMutableMap().apply {
                this[weapon] = score
            }
        }
    }

    when (currentScreen) {
        Screen.HOME -> {
            HomeScreen(
                selectedWeapon = selectedWeapon,
                highScores = highScores,
                onWeaponSelected = { selectedWeapon = it },
                onStartGame = { currentScreen = Screen.GAME }
            )
        }
        Screen.GAME -> {
            // 물리적 뒤로가기 버튼 클릭 시 타이틀 화면으로 이동
            BackHandler {
                currentScreen = Screen.HOME
            }

            BubbleGameScreen(
                selectedWeapon = selectedWeapon,
                onUpdateHighScore = { score -> updateHighScore(selectedWeapon, score) },
                onReturnToHome = { currentScreen = Screen.HOME }
            )
        }
    }
}

// --- HOME 화면 ---
@Composable
fun HomeScreen(
    selectedWeapon: WeaponType,
    highScores: Map<WeaponType, Int>,
    onWeaponSelected: (WeaponType) -> Unit,
    onStartGame: () -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFF1E1E2C))
            .padding(24.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Text(
                text = "🎯 BUBBLE SHOOTER",
                fontSize = 32.sp,
                fontWeight = FontWeight.ExtraBold,
                color = Color(0xFFFFD700)
            )

            Text(
                text = "사람이 총을 뽑았다면 무라도 쏴야하지 않겠는가",
                fontSize = 14.sp,
                color = Color.LightGray,
                modifier = Modifier.padding(top = 8.dp, bottom = 24.dp)
            )

            Text(
                text = "무기 선택",
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold,
                color = Color.White,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 12.dp),
                textAlign = TextAlign.Start
            )

            WeaponType.entries.forEach { weapon ->
                val isSelected = weapon == selectedWeapon
                val weaponHighScore = highScores[weapon] ?: 0

                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 6.dp)
                        .clickable { onWeaponSelected(weapon) },
                    colors = CardDefaults.cardColors(
                        containerColor = if (isSelected) Color(0xFF2A2D43) else Color(0xFF161622)
                    ),
                    border = CardDefaults.outlinedCardBorder().copy(
                        brush = SolidColor(
                            if (isSelected) Color(0xFFFF8C00) else Color(0xFF333348)
                        ),
                        width = if (isSelected) 2.dp else 1.dp
                    ),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        RadioButton(
                            selected = isSelected,
                            onClick = { onWeaponSelected(weapon) }
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = weapon.title,
                                    fontSize = 16.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = if (isSelected) Color(0xFFFF8C00) else Color.White
                                )
                                // 해당 총기 최고 기록 표시
                                Text(
                                    text = "최고 기록: ${weaponHighScore}점",
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = if (weaponHighScore > 0) Color(0xFFFFD700) else Color.Gray
                                )
                            }
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = weapon.subtitle,
                                fontSize = 12.sp,
                                color = Color.Gray
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(32.dp))

            Button(
                onClick = onStartGame,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(56.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = Color(0xFFFF8C00)
                ),
                shape = RoundedCornerShape(16.dp)
            ) {
                Text(
                    text = "게임 시작",
                    fontSize = 20.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color.White
                )
            }
        }
    }
}

// --- 게임 화면 ---
@SuppressLint("UnusedBoxWithConstraintsScope")
@Composable
fun BubbleGameScreen(
    selectedWeapon: WeaponType,
    onUpdateHighScore: (Int) -> Unit,
    onReturnToHome: () -> Unit
) {
    val gameState = remember { GameState(maxBullets = selectedWeapon.maxBullets) }

    var crosshairPosition by remember { mutableStateOf(Offset.Unspecified) }
    var isHitEffectActive by remember { mutableStateOf(false) }
    var hitEffectPosition by remember { mutableStateOf(Offset.Unspecified) }
    val coroutineScope = rememberCoroutineScope()

    var lastSpecialSpawnTime by remember { mutableIntStateOf(-1) }

    // 점수 변경 시 최고 기록 실시간 업데이트
    LaunchedEffect(gameState.score) {
        onUpdateHighScore(gameState.score)
    }

    // 1. 타이머 & 특수 타겟 생성 로직 (25초 경과 시마다)
    LaunchedEffect(gameState.isGameOver) {
        if (!gameState.isGameOver && gameState.timeLeft > 0) {
            while (true) {
                delay(1000)
                gameState.timeLeft--

                val elapsedTime = 60 - gameState.timeLeft
                // 25초, 50초 경과 시 특수 타겟 출현
                if (elapsedTime > 0 && elapsedTime % 25 == 0 && lastSpecialSpawnTime != elapsedTime) {
                    lastSpecialSpawnTime = elapsedTime
                    gameState.bubbles = gameState.bubbles + makeSpecialBubble(300.dp, 600.dp, selectedWeapon)
                }

                // 일반 버블 3초 지나면 제거
                val currentTime = System.currentTimeMillis()
                gameState.bubbles = gameState.bubbles.filter {
                    it.isSpecial || (currentTime - it.creationTime < 3000)
                }

                if (gameState.timeLeft <= 0) {
                    gameState.isGameOver = true
                    onUpdateHighScore(gameState.score)
                    break
                }
            }
        }
    }

    // 2. 재장전 로직 (총기별 재장전 속도 적용)
    LaunchedEffect(gameState.bullets, gameState.isGameOver) {
        if (!gameState.isGameOver && gameState.bullets <= 0 && !gameState.isReloading) {
            gameState.isReloading = true
            delay(selectedWeapon.reloadTimeMs)
            gameState.bullets = selectedWeapon.maxBullets
            gameState.isReloading = false
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFF12121C))
    ) {
        // 상단 UI (점수 / 남은 시간 / 장탄수 / 타이틀)
        GameStatusRow(
            score = gameState.score,
            timeLeft = gameState.timeLeft,
            bullets = gameState.bullets,
            maxBullets = selectedWeapon.maxBullets,
            weaponName = selectedWeapon.title,
            onReturnToHome = onReturnToHome
        )

        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .pointerInput(Unit) {
                    awaitPointerEventScope {
                        while (true) {
                            val event = awaitPointerEvent()
                            event.changes.firstOrNull()?.let { change ->
                                crosshairPosition = change.position
                            }
                        }
                    }
                }
        ) {
            val density = LocalDensity.current
            val canvasWidthPx = with(density) { maxWidth.toPx() }
            val canvasHeightPx = with(density) { maxHeight.toPx() }

            if (crosshairPosition == Offset.Unspecified && canvasWidthPx > 0 && canvasHeightPx > 0) {
                crosshairPosition = Offset(canvasWidthPx / 2f, canvasHeightPx / 2f)
            }

            // 버블 물리 엔진
            LaunchedEffect(key1 = gameState.isGameOver) {
                if (!gameState.isGameOver) {
                    while (true) {
                        delay(16)
                        if (gameState.bubbles.none { !it.isSpecial }) {
                            gameState.bubbles = gameState.bubbles + List(2) { makeNewBubble(maxWidth, maxHeight) }
                        }

                        if (Random.nextFloat() < 0.05f && gameState.bubbles.size < 12) {
                            gameState.bubbles = gameState.bubbles + makeNewBubble(maxWidth, maxHeight)
                        }

                        gameState.bubbles = updateBubblePositions(
                            gameState.bubbles,
                            canvasWidthPx,
                            canvasHeightPx,
                            density
                        )
                    }
                }
            }

            // 격발 판정 (관통/단일, 조준점 크기, 특수 타겟 처치시 +5점 추가)
            LaunchedEffect(key1 = gameState.isGameOver) {
                if (!gameState.isGameOver) {
                    while (true) {
                        delay(16)
                        if (crosshairPosition != Offset.Unspecified &&
                            !gameState.isReloading &&
                            gameState.bullets > 0
                        ) {
                            with(density) {
                                val crosshairRadiusPx = selectedWeapon.crosshairRadiusDp.toPx()

                                // 조준점 범위 내 모든 버블 감지
                                val overlappingBubbles = gameState.bubbles.filter { bubble ->
                                    val bubbleCenterX = (bubble.position.x + bubble.radius).dp.toPx()
                                    val bubbleCenterY = (bubble.position.y + bubble.radius).dp.toPx()
                                    val bubbleRadiusPx = bubble.radius.dp.toPx()

                                    val dx = crosshairPosition.x - bubbleCenterX
                                    val dy = crosshairPosition.y - bubbleCenterY
                                    sqrt(dx * dx + dy * dy) <= (bubbleRadiusPx + crosshairRadiusPx)
                                }

                                // 기관단총(SMG): 단일 타겟, 펌프액션 샷건/데저트이글: 범위 내 관통 피격
                                val targetBubbles = if (selectedWeapon.multiHit) {
                                    overlappingBubbles
                                } else {
                                    overlappingBubbles.take(1)
                                }

                                if (targetBubbles.isNotEmpty()) {
                                    gameState.bullets--

                                    val updatedBubbles = gameState.bubbles.toMutableList()
                                    targetBubbles.forEach { hitBubble ->
                                        if (hitBubble.isSpecial) {
                                            // 특수 타겟: 체력 1 차감
                                            hitBubble.hp--
                                            if (hitBubble.hp <= 0) {
                                                updatedBubbles.remove(hitBubble)
                                                gameState.score += 5 // 특수 타겟 처치 시 +5점 추가!
                                            }
                                        } else {
                                            // 일반 타겟: 즉시 제거 및 점수 +1
                                            updatedBubbles.remove(hitBubble)
                                            gameState.score++
                                        }
                                    }
                                    gameState.bubbles = updatedBubbles

                                    // 최고 기록 실시간 업데이트
                                    onUpdateHighScore(gameState.score)

                                    // 피격 이펙트
                                    hitEffectPosition = crosshairPosition
                                    isHitEffectActive = true
                                    coroutineScope.launch {
                                        delay(130)
                                        isHitEffectActive = false
                                    }

                                    delay(selectedWeapon.fireIntervalMs) // 총기별 격발 텀
                                }
                            }
                        }
                    }
                }
            }

            // 버블 그려주기
            gameState.bubbles.forEach { bubble ->
                BubbleComposable(bubble = bubble)
            }

            // 재장전 메시지
            if (gameState.isReloading) {
                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "RELOADING...",
                        fontSize = 32.sp,
                        fontWeight = FontWeight.Black,
                        color = Color(0xFFFF3333)
                    )
                }
            }

            // 이펙트 및 조준점
            Canvas(modifier = Modifier.fillMaxSize()) {
                // 피격 이펙트 (주황 원 + 스트로크)
                if (isHitEffectActive && hitEffectPosition != Offset.Unspecified) {
                    val centerPx = hitEffectPosition
                    val orangeColor = Color(0xFFFF8C00)

                    drawCircle(
                        color = orangeColor.copy(alpha = 0.85f),
                        radius = selectedWeapon.crosshairRadiusDp.toPx() + 8.dp.toPx(),
                        center = centerPx
                    )

                    drawCircle(
                        color = orangeColor,
                        radius = selectedWeapon.crosshairRadiusDp.toPx() + 18.dp.toPx(),
                        center = centerPx,
                        style = Stroke(width = 3.dp.toPx())
                    )
                }

                // 총기별 조준점
                if (crosshairPosition != Offset.Unspecified) {
                    val crosshairRadiusPx = selectedWeapon.crosshairRadiusDp.toPx()

                    if (selectedWeapon.crosshairRadiusDp > 10.dp) {
                        // 펌프액션 샷건 등 확장된 조준점(150px): 시야 확보를 위해 반투명 채우기 및 스트로크 적용
                        drawCircle(
                            color = Color.Red.copy(alpha = 0.2f), // 반투명 채우기
                            radius = crosshairRadiusPx,
                            center = crosshairPosition
                        )
                        drawCircle(
                            color = Color.Red.copy(alpha = 0.7f), // 테두리 선
                            radius = crosshairRadiusPx,
                            center = crosshairPosition,
                            style = Stroke(width = 3.dp.toPx())
                        )
                    } else {
                        // 소형 조준점 (10px)
                        drawCircle(
                            color = Color.Red,
                            radius = crosshairRadiusPx,
                            center = crosshairPosition
                        )
                    }
                }
            }

            // 게임 오버 결과 UI 화면
            if (gameState.isGameOver) {
                GameOverResultOverlay(
                    score = gameState.score,
                    selectedWeapon = selectedWeapon,
                    onRestart = {
                        restartGame(gameState, selectedWeapon)
                    },
                    onReturnToHome = onReturnToHome
                )
            }
        }
    }
}

// --- 상단 상태 UI ---
@Composable
fun GameStatusRow(
    score: Int,
    timeLeft: Int,
    bullets: Int,
    maxBullets: Int,
    weaponName: String,
    onReturnToHome: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(Color(0xFF1E1E2C))
            .padding(horizontal = 16.dp, vertical = 12.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column {
            Text(text = weaponName, fontSize = 12.sp, color = Color(0xFFFF8C00), fontWeight = FontWeight.Bold)
            Text(text = "Score: $score", fontSize = 18.sp, fontWeight = FontWeight.Bold, color = Color.White)
        }
        Text(text = "Time: ${timeLeft}s", fontSize = 18.sp, fontWeight = FontWeight.Bold, color = Color.White)
        Text(text = "Bullet: $bullets/$maxBullets", fontSize = 18.sp, fontWeight = FontWeight.Bold, color = Color(0xFFFFD700))

        TextButton(onClick = onReturnToHome) {
            Text(text = "타이틀", fontSize = 14.sp, color = Color.LightGray)
        }
    }
}

// --- 게임 오버 UI Overlay ---
@Composable
fun GameOverResultOverlay(
    score: Int,
    selectedWeapon: WeaponType,
    onRestart: () -> Unit,
    onReturnToHome: () -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.85f)),
        contentAlignment = Alignment.Center
    ) {
        Card(
            modifier = Modifier
                .fillMaxWidth(0.85f)
                .padding(16.dp),
            colors = CardDefaults.cardColors(containerColor = Color(0xFF232334)),
            shape = RoundedCornerShape(24.dp),
            border = CardDefaults.outlinedCardBorder().copy(
                brush = SolidColor(Color(0xFFFF8C00)),
                width = 2.dp
            )
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = "🏆 GAME OVER",
                    fontSize = 28.sp,
                    fontWeight = FontWeight.Black,
                    color = Color(0xFFFF8C00)
                )

                Spacer(modifier = Modifier.height(16.dp))

                Text(
                    text = "최종 점수",
                    fontSize = 14.sp,
                    color = Color.Gray
                )
                Text(
                    text = "$score 점",
                    fontSize = 42.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = Color(0xFFFFD700)
                )

                Spacer(modifier = Modifier.height(12.dp))

                Text(
                    text = "사용 무기: ${selectedWeapon.title}",
                    fontSize = 14.sp,
                    color = Color.LightGray
                )

                Spacer(modifier = Modifier.height(28.dp))

                Button(
                    onClick = onRestart,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFFF8C00)),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Text(text = "다시 도전", fontSize = 16.sp, fontWeight = FontWeight.Bold, color = Color.White)
                }

                Spacer(modifier = Modifier.height(12.dp))

                Button(
                    onClick = onReturnToHome,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF383850)),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Text(text = "타이틀로 돌아가기", fontSize = 16.sp, fontWeight = FontWeight.Bold, color = Color.White)
                }
            }
        }
    }
}

// --- 버블 UI ---
@Composable
fun BubbleComposable(bubble: Bubble) {
    Box(
        modifier = Modifier
            .size((bubble.radius * 2).dp)
            .offset(x = bubble.position.x.dp, y = bubble.position.y.dp),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            drawCircle(
                color = bubble.color,
                radius = size.width / 2,
                center = center
            )
            if (bubble.isSpecial) {
                // 특수 타겟 테두리
                drawCircle(
                    color = Color(0xFFFF4500),
                    radius = size.width / 2,
                    center = center,
                    style = Stroke(width = 4.dp.toPx())
                )
            }
        }
        if (bubble.isSpecial) {
            Text(
                text = "★ ${bubble.hp}",
                fontSize = 14.sp,
                fontWeight = FontWeight.Black,
                color = Color.Black
            )
        }
    }
}

fun updateBubblePositions(
    bubbles: List<Bubble>,
    canvasWidthPx: Float,
    canvasHeightPx: Float,
    density: Density
): List<Bubble> {
    return bubbles.map { bubble ->
        with(density) {
            val radiusPx = bubble.radius.dp.toPx()
            var xPx = bubble.position.x.dp.toPx()
            var yPx = bubble.position.y.dp.toPx()
            val vxPx = bubble.velocityX.dp.toPx()
            val vyPx = bubble.velocityY.dp.toPx()

            xPx += vxPx
            yPx += vyPx

            var newVx = bubble.velocityX
            var newVy = bubble.velocityY

            if (xPx < radiusPx || xPx > canvasWidthPx - radiusPx) newVx *= -1
            if (yPx < radiusPx || yPx > canvasHeightPx - radiusPx) newVy *= -1

            xPx = xPx.coerceIn(radiusPx, canvasWidthPx - radiusPx)
            yPx = yPx.coerceIn(radiusPx, canvasHeightPx - radiusPx)

            bubble.copy(
                position = Offset(
                    x = xPx.toDp().value,
                    y = yPx.toDp().value
                ),
                velocityX = newVx,
                velocityY = newVy
            )
        }
    }
}

fun restartGame(gameState: GameState, selectedWeapon: WeaponType) {
    gameState.score = 0
    gameState.timeLeft = 60
    gameState.isGameOver = false
    gameState.bubbles = emptyList()
    gameState.bullets = selectedWeapon.maxBullets
    gameState.isReloading = false
}

@Preview(showBackground = true)
@Composable
fun BubbleGamePreview() {
    MainApp()
}
