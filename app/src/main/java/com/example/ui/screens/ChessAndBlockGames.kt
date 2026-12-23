package com.example.ui.screens

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.audio.SoundEngine
import com.example.ui.components.StickerButton
import com.example.ui.components.StickerButtonStyle
import com.example.ui.components.StickerCard
import com.example.ui.components.TopPillBadge
import com.example.ui.theme.LocalLasticPalette
import kotlinx.coroutines.delay

// --- BLOCK STACK 8x8 ---

private data class BlockShape(
    val cells: List<Pair<Int, Int>>,
    val color: Color
) {
    val label: String
        get() {
            val h = (cells.maxOfOrNull { it.first } ?: 0) + 1
            val w = (cells.maxOfOrNull { it.second } ?: 0) + 1
            return "${h}×${w}"
        }
}

private val blockPaletteShapes = listOf(
    BlockShape(listOf(0 to 0), Color(0xFF36D7E8)),
    BlockShape(listOf(0 to 0, 0 to 1), Color(0xFFFF7A2F)),
    BlockShape(listOf(0 to 0, 1 to 0), Color(0xFFFF7A2F)),
    BlockShape(listOf(0 to 0, 0 to 1, 0 to 2), Color(0xFF39D98A)),
    BlockShape(listOf(0 to 0, 1 to 0, 2 to 0), Color(0xFF39D98A)),
    BlockShape(listOf(0 to 0, 0 to 1, 1 to 0, 1 to 1), Color(0xFFFFD354)),
    BlockShape(listOf(0 to 0, 1 to 0, 2 to 0, 2 to 1), Color(0xFF9E7BFF)),
    BlockShape(listOf(0 to 0, 0 to 1, 0 to 2, 1 to 1), Color(0xFFFF6D8A)),
    BlockShape(listOf(0 to 0, 0 to 1, 1 to 1, 1 to 2), Color(0xFF56CCE0))
)

@Composable
fun BlockBlastGame(
    bestScore: Int,
    soundEngine: SoundEngine,
    onRequestStartPlay: (onGranted: () -> Unit) -> Unit,
    onRoundFinished: (score: Int, coinsEarned: Int) -> Unit,
    onRunningChanged: (Boolean) -> Unit = {}
) {
    val pal = LocalLasticPalette.current
    var running by remember { mutableStateOf(false) }
    var gameOver by remember { mutableStateOf(false) }
    var score by remember { mutableIntStateOf(0) }
    var combo by remember { mutableIntStateOf(0) }
    var board by remember { mutableStateOf(List(8) { List<Color?>(8) { null } }) }
    var tray by remember { mutableStateOf<List<BlockShape?>>(listOf(null, null, null)) }
    var selectedTrayIdx by remember { mutableIntStateOf(0) }
    var flashCells by remember { mutableStateOf<Set<Pair<Int, Int>>>(emptySet()) }
    var statusText by remember { mutableStateOf("Tap a shape below, then tap the board!") }

    LaunchedEffect(running) {
        onRunningChanged(running)
    }

    LaunchedEffect(flashCells) {
        if (flashCells.isNotEmpty()) {
            delay(210L)
            flashCells = emptySet()
        }
    }

    fun canPlace(grid: List<List<Color?>>, shape: BlockShape, row: Int, col: Int): Boolean {
        return shape.cells.all { (dr, dc) ->
            val r = row + dr
            val c = col + dc
            r in 0..7 && c in 0..7 && grid[r][c] == null
        }
    }

    /**
     * Tries exact (row, col) first, then snaps to any valid anchor where one of the shape's
     * cells covers the tapped cell so edge taps feel smooth instead of frustratingly failing.
     */
    fun findBestAnchor(grid: List<List<Color?>>, shape: BlockShape, tappedRow: Int, tappedCol: Int): Pair<Int, Int>? {
        if (canPlace(grid, shape, tappedRow, tappedCol)) return tappedRow to tappedCol
        return shape.cells
            .map { (dr, dc) -> (tappedRow - dr) to (tappedCol - dc) }
            .firstOrNull { (ar, ac) -> canPlace(grid, shape, ar, ac) }
    }

    fun anyMovePossible(grid: List<List<Color?>>, pieces: List<BlockShape?>): Boolean {
        val available = pieces.filterNotNull()
        if (available.isEmpty()) return true
        for (p in available) {
            for (r in 0..7) {
                for (c in 0..7) {
                    if (canPlace(grid, p, r, c)) return true
                }
            }
        }
        return false
    }

    fun refillTray(): List<BlockShape?> = List(3) { blockPaletteShapes.random() }

    fun placeSelectedAt(row: Int, col: Int) {
        if (!running || gameOver) return
        val shape = tray.getOrNull(selectedTrayIdx) ?: return
        val anchor = findBestAnchor(board, shape, row, col)
        if (anchor == null) {
            soundEngine.playMemeBonk()
            statusText = "Doesn't fit there — try another spot or shape!"
            return
        }
        val (ar, ac) = anchor

        val mutable = board.map { it.toMutableList() }.toMutableList()
        for ((dr, dc) in shape.cells) {
            mutable[ar + dr][ac + dc] = shape.color
        }

        val fullRows = (0..7).filter { r -> mutable[r].all { it != null } }
        val fullCols = (0..7).filter { c -> (0..7).all { r -> mutable[r][c] != null } }
        val linesCleared = fullRows.size + fullCols.size

        val justCleared = mutableSetOf<Pair<Int, Int>>()
        for (r in fullRows) {
            for (c in 0..7) {
                justCleared.add(r to c)
                mutable[r][c] = null
            }
        }
        for (c in fullCols) {
            for (r in 0..7) {
                justCleared.add(r to c)
                mutable[r][c] = null
            }
        }
        flashCells = justCleared

        if (linesCleared > 0) {
            combo += 1
            statusText = "CLEARED $linesCleared ${if (linesCleared == 1) "LINE" else "LINES"}! x$combo"
            soundEngine.playComboHit(combo + linesCleared)
        } else {
            combo = 0
            statusText = "Placed! Keep building full rows or columns."
            soundEngine.playTap()
        }

        score += shape.cells.size * 5 + linesCleared * 45 * (if (combo > 1) combo else 1)

        var nextTray = tray.toMutableList().apply { this[selectedTrayIdx] = null }
        if (nextTray.all { it == null }) {
            nextTray = refillTray().toMutableList()
        }
        val nextIdx = nextTray.indexOfFirst { it != null }.coerceAtLeast(0)

        val finalGrid = mutable.map { it.toList() }
        board = finalGrid
        tray = nextTray
        selectedTrayIdx = nextIdx

        if (!anyMovePossible(finalGrid, nextTray)) {
            running = false
            gameOver = true
            val coins = (10 + score / 75).coerceIn(10, 25)
            statusText = "No moves left! Final score: $score"
            onRoundFinished(score, coins)
        }
    }

    StickerCard(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text("Block Stack 8×8", style = MaterialTheme.typography.titleLarge, color = pal.heading)
                Text("Best: $bestScore pts • Tap shape, then tap board", style = MaterialTheme.typography.bodyMedium, color = pal.muted)
            }
            TopPillBadge(
                text = if (combo > 1) "COMBO x$combo!" else "SCORE: $score",
                backgroundColor = if (combo > 1) pal.accent else pal.softFill,
                textColor = if (combo > 1) pal.onAccent else pal.heading
            )
        }

        Spacer(Modifier.height(6.dp))
        Text(
            text = statusText,
            style = MaterialTheme.typography.bodySmall,
            color = if (combo > 0) pal.accent else pal.secondary
        )
        Spacer(Modifier.height(8.dp))

        // 8x8 Block Stack Board
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(14.dp))
                .background(Color(0xFF1A2033))
                .padding(6.dp),
            verticalArrangement = Arrangement.spacedBy(3.dp)
        ) {
            for (r in 0..7) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(3.dp)
                ) {
                    for (c in 0..7) {
                        val cellColor = board[r][c]
                        val isFlash = (r to c) in flashCells
                        val bg by animateColorAsState(
                            targetValue = when {
                                isFlash -> Color.White
                                cellColor != null -> cellColor
                                else -> Color(0xFF28314A)
                            },
                            animationSpec = tween(140),
                            label = "blockCell_${r}_$c"
                        )
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .aspectRatio(1f)
                                .clip(RoundedCornerShape(5.dp))
                                .background(bg)
                                .clickable(enabled = running && !gameOver) {
                                    placeSelectedAt(r, c)
                                }
                        )
                    }
                }
            }
        }

        Spacer(Modifier.height(10.dp))

        // 3-Piece Tray
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            tray.forEachIndexed { idx, piece ->
                val selected = idx == selectedTrayIdx && piece != null
                val fitsAnywhere = piece != null && anyMovePossible(board, listOf(piece))
                Surface(
                    modifier = Modifier
                        .weight(1f)
                        .height(82.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .clickable(enabled = piece != null && running) {
                            selectedTrayIdx = idx
                            statusText = if (fitsAnywhere) {
                                "Selected ${piece!!.label} piece — tap any open spot!"
                            } else {
                                "No room for this ${piece!!.label} piece yet!"
                            }
                            soundEngine.playTap()
                        },
                    shape = RoundedCornerShape(14.dp),
                    color = if (selected) pal.accentSoft else pal.softFill,
                    border = BorderStroke(2.dp, if (selected) pal.accent else if (!fitsAnywhere && running && piece != null) Color(0xFFD93B4E) else pal.border)
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center,
                        modifier = Modifier.fillMaxSize().padding(4.dp)
                    ) {
                        if (piece != null) {
                            val maxR = piece.cells.maxOf { it.first }
                            val maxC = piece.cells.maxOf { it.second }
                            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                for (pr in 0..maxR) {
                                    Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                                        for (pc in 0..maxC) {
                                            val has = (pr to pc) in piece.cells
                                            Box(
                                                modifier = Modifier
                                                    .size(13.dp)
                                                    .clip(RoundedCornerShape(3.dp))
                                                    .background(
                                                        if (has) {
                                                            if (fitsAnywhere || !running) piece.color else piece.color.copy(alpha = 0.45f)
                                                        } else Color.Transparent
                                                    )
                                            )
                                        }
                                    }
                                }
                            }
                            Spacer(Modifier.height(3.dp))
                            Text(
                                text = piece.label,
                                style = MaterialTheme.typography.labelSmall,
                                color = pal.muted
                            )
                        } else {
                            Text("—", color = pal.muted, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }

        Spacer(Modifier.height(10.dp))
        if (gameOver) {
            val coins = (10 + score / 75).coerceIn(10, 25)
            TopPillBadge(
                text = "NO MOVES LEFT! $score PTS • +$coins COINS",
                backgroundColor = pal.accentSoft,
                borderColor = pal.accent
            )
            Spacer(Modifier.height(8.dp))
        }
        StickerButton(
            text = if (running) "Tap board to snap & clear rows!" else if (gameOver) "Play Again (1 Play)" else "Start Block Stack (1 Play)",
            enabled = !running,
            style = StickerButtonStyle.PRIMARY_BLACK,
            onClick = {
                onRequestStartPlay {
                    board = List(8) { List<Color?>(8) { null } }
                    tray = refillTray()
                    selectedTrayIdx = 0
                    score = 0
                    combo = 0
                    flashCells = emptySet()
                    statusText = "Tap a shape below, then tap the board!"
                    gameOver = false
                    running = true
                }
            },
            testTag = "arcade_blockblast_start"
        )
    }
}
