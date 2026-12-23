package com.example.ui.screens

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Backspace
import androidx.compose.material.icons.filled.Abc
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.audio.SoundEngine
import com.example.ui.components.StickerButton
import com.example.ui.components.StickerButtonStyle
import com.example.ui.components.StickerCard
import com.example.ui.components.TopPillBadge
import com.example.ui.theme.LocalEmberA11y
import com.example.ui.theme.LocalLasticPalette
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

enum class WordleTileState {
    EMPTY,
    TYPING,
    CORRECT,
    PRESENT,
    ABSENT
}

object WordleEngine {
    val targetWords: List<String> = listOf(
        "ABOUT", "ABOVE", "ACTOR", "ACUTE", "ADMIT", "ADOPT", "ADULT", "AFTER", "AGAIN", "AGENT",
        "AGREE", "AHEAD", "ALARM", "ALBUM", "ALERT", "ALIEN", "ALIGN", "ALIKE", "ALIVE", "ALLOW",
        "ALONE", "ALONG", "ALTER", "AMBER", "AMONG", "ANGEL", "ANGER", "ANGLE", "ANGRY", "APART",
        "APPLE", "APPLY", "ARENA", "ARGUE", "ARISE", "ARMOR", "ARRAY", "ARROW", "ASIDE", "ASSET",
        "AUDIO", "AUDIT", "AVOID", "AWAKE", "AWARD", "AWARE", "BADGE", "BAKER", "BASIC", "BEACH",
        "BEARD", "BEAST", "BEGIN", "BEING", "BENCH", "BERRY", "BIRTH", "BLACK", "BLADE", "BLAME",
        "BLANK", "BLAST", "BLAZE", "BLEND", "BLESS", "BLIND", "BLINK", "BLOCK", "BLOOM", "BLUES",
        "BLUNT", "BOARD", "BOOST", "BOOTH", "BOUND", "BRAIN", "BRAND", "BRAVE", "BREAD", "BREAK",
        "BREED", "BRICK", "BRIDE", "BRIEF", "BRING", "BROAD", "BROKE", "BROOK", "BROWN", "BRUSH",
        "BUILD", "BUILT", "BUNCH", "BURST", "CABIN", "CABLE", "CAMEL", "CANAL", "CANDY", "CARRY", "CATCH", "CAUSE", "CEDAR", "CHAIN", "CHAIR", "CHALK", "CHAMP", "CHANT", "CHAOS",
        "CHARM", "CHART", "CHASE", "CHEAP", "CHECK", "CHEEK", "CHEER", "CHESS", "CHEST", "CHICK",
        "CHIEF", "CHILD", "CHILL", "CHIME", "CHINA", "CHORD", "CIVIC", "CLAIM", "CLAMP", "CLASH", "CLASS",
        "CLEAN", "CLEAR", "CLERK", "CLICK", "CLIFF", "CLIMB", "CLING", "CLOCK", "CLOSE", "CLOTH",
        "CLOUD", "CLOWN", "COACH", "COAST", "COLOR", "COMET", "COMIC", "CORAL", "COUCH", "COULD",
        "COUNT", "COURT", "COVER", "CRACK", "CRAFT", "CRANE", "CRASH", "CRAWL", "CRAZY", "CREAM",
        "CREEK", "CREST", "CRIME", "CRISP", "CROSS", "CROWD", "CROWN", "CRUSH", "CRUST", "CURVE",
        "CYCLE", "DAILY", "DANCE", "DATED", "DEALT", "DEBUT", "DECAY", "DELAY", "DELTA", "DENSE",
        "DEPTH", "DIARY", "DIGIT", "DIVER", "DIZZY", "DOUBT", "DOUGH", "DRAFT", "DRAIN", "DRAMA",
        "DRANK", "DRAWN", "DREAM", "DRESS", "DRIED", "DRIFT", "DRILL", "DRINK", "DRIVE", "DRONE",
        "DROVE", "DYING", "EAGER", "EAGLE", "EARLY", "EARTH", "EIGHT", "ELITE", "EMBER", "EMPTY",
        "ENEMY", "ENJOY", "ENTER", "ENTRY", "EQUAL", "ERROR", "EVENT", "EVERY", "EXACT", "EXIST",
        "EXTRA", "FAITH", "FALSE", "FANCY", "FAULT", "FAVOR", "FEAST", "FENCE", "FERRY", "FEVER",
        "FIBER", "FIELD", "FIFTH", "FIFTY", "FIGHT", "FINAL", "FIRST", "FIXED", "FLAME", "FLASH",
        "FLEET", "FLESH", "FLOAT", "FLOCK", "FLOOD", "FLOOR", "FLORA", "FLOUR", "FLUID", "FLUSH",
        "FLUTE", "FOCUS", "FORCE", "FORGE", "FORTH", "FORTY", "FORUM", "FOUND", "FRAME", "FRANK",
        "FRESH", "FRONT", "FROST", "FRUIT", "FULLY", "FUNNY", "GHOST", "GIANT", "GIVEN", "GLASS",
        "GLEAM", "GLIDE", "GLOBE", "GLORY", "GLOVE", "GRACE", "GRADE", "GRAIN", "GRAND", "GRANT",
        "GRAPE", "GRAPH", "GRASP", "GRASS", "GRAVE", "GREAT", "GREEN", "GREET", "GRILL", "GRIND",
        "GROUP", "GROVE", "GROWN", "GUARD", "GUESS", "GUEST", "GUIDE", "GUILD", "HABIT", "HAPPY",
        "HARSH", "HASTE", "HAVEN", "HEART", "HEAVY", "HEDGE", "HELLO", "HERBS", "HINGE", "HOBBY",
        "HONEY", "HONOR", "HORSE", "HOTEL", "HOUSE", "HUMAN", "HUMOR", "HURRY", "IDEAL", "IMAGE",
        "INDEX", "INNER", "INPUT", "ISSUE", "IVORY", "JELLY", "JEWEL", "JOINT", "JOKER", "JOLLY",
        "JUDGE", "JUICE", "JUMBO", "KAYAK", "KNACK", "KNEEL", "KNIFE", "KNOCK", "KNOWN", "LABEL",
        "LABOR", "LANCE", "LARGE", "LASER", "LATER", "LAUGH", "LAYER", "LEARN", "LEASE", "LEAST",
        "LEAVE", "LEGAL", "LEMON", "LEVEL", "LIGHT", "LIMIT", "LINEN", "LINKS", "LIONS", "LOCAL",
        "LOGIC", "LOOSE", "LOTUS", "LOVER", "LOWER", "LOYAL", "LUCKY", "LUNAR", "LUNCH", "LYRIC",
        "MAGIC", "MAJOR", "MAKER", "MANGO", "MANOR", "MAPLE", "MARCH", "MATCH", "MAYBE", "MAYOR",
        "MEANT", "MEDAL", "MEDIA", "MERCY", "MERGE", "MERIT", "MERRY", "METAL", "METER", "MIDST",
        "MIGHT", "MINER", "MINOR", "MINUS", "MIRTH", "MIXED", "MODEL", "MOIST", "MONEY", "MONTH",
        "MORAL", "MOTOR", "MOUNT", "MOUSE", "MOUTH", "MOVIE", "MUSIC", "NAIVE", "NERVE", "NEVER",
        "NEWLY", "NIGHT", "NINJA", "NOBLE", "NOISE", "NORTH", "NOTCH", "NOVEL", "NURSE", "NYLON",
        "OASIS", "OCCUR", "OCEAN", "OFFER", "OFTEN", "OLIVE", "ONION", "OPERA", "ORBIT", "ORDER",
        "OTHER", "OTTER", "OUGHT", "OUNCE", "OUTER", "OWNER", "OXIDE", "PAINT", "PANEL", "PANIC",
        "PAPER", "PARTY", "PATCH", "PAUSE", "PEACE", "PEACH", "PEARL", "PEDAL", "PENNY", "PERCH",
        "PHASE", "PHONE", "PHOTO", "PIANO", "PIECE", "PILOT", "PINCH", "PIXEL", "PIZZA", "PLACE",
        "PLAIN", "PLANE", "PLANT", "PLATE", "PLAZA", "PLEAD", "PLUCK", "PLUMB", "PLUME", "PLUMP",
        "POINT", "POISE", "POLAR", "PORCH", "POUND", "POWER", "PRESS", "PRICE", "PRIDE", "PRIME",
        "PRINT", "PRIOR", "PRIZE", "PROBE", "PROOF", "PROUD", "PROVE", "PULSE", "PUNCH", "PUPIL",
        "PURSE", "QUAKE", "QUEEN", "QUERY", "QUEST", "QUICK", "QUIET", "QUILL", "QUILT", "QUITE",
        "QUOTA", "QUOTE", "RADAR", "RADIO", "RAISE", "RALLY", "RANCH", "RANGE", "RAPID", "RATIO",
        "REACH", "REACT", "READY", "REALM", "REBEL", "REFER", "REIGN", "RELAX", "RELAY", "RELIC",
        "REPLY", "RESET", "RIDER", "RIDGE", "RIFLE", "RIGHT", "RIGID", "RIVER", "ROAST", "ROBIN",
        "ROBOT", "ROCKY", "RODEO", "ROGUE", "ROMAN", "ROOST", "ROUGH", "ROUND", "ROUTE", "ROYAL",
        "RULER", "RURAL", "SAINT", "SALAD", "SALON", "SALSA", "SANDY", "SAUCE", "SCALE", "SCARE",
        "SCARF", "SCENE", "SCENT", "SCOOP", "SCOPE", "SCORE", "SCOUT", "SCRAP", "SEIZE", "SENSE",
        "SERVE", "SEVEN", "SHADE", "SHAKE", "SHALL", "SHAME", "SHAPE", "SHARE", "SHARK", "SHARP",
        "SHEEP", "SHEER", "SHEET", "SHELF", "SHELL", "SHIFT", "SHINE", "SHIRT", "SHOCK", "SHOOT",
        "SHORE", "SHORT", "SHOUT", "SHOVE", "SHOWN", "SIGHT", "SIGMA", "SILKY", "SILLY", "SINCE",
        "SIXTH", "SIXTY", "SIZED", "SKATE", "SKILL", "SKIRT", "SKULL", "SLATE", "SLICE", "SLIDE",
        "SLOPE", "SMALL", "SMART", "SMASH", "SMELL", "SMILE", "SMOKE", "SNACK", "SNAKE", "SOLAR",
        "SOLID", "SOLVE", "SOUND", "SOUTH", "SPACE", "SPARE", "SPARK", "SPEAK", "SPEED", "SPELL",
        "SPEND", "SPICE", "SPICY", "SPIKE", "SPINE", "SPLIT", "SPOKE", "SPOON", "SPORT", "SPRAY",
        "SQUAD", "STACK", "STAFF", "STAGE", "STAIN", "STAIR", "STAKE", "STALE", "STAMP", "STAND",
        "STARE", "STARK", "START", "STATE", "STEAD", "STEAM", "STEEL", "STEEP", "STEER", "STERN",
        "STICK", "STILL", "STING", "STOCK", "STONE", "STOOD", "STORM", "STORY", "STOVE", "STRAP",
        "STRAW", "STRAY", "STRIP", "STUDY", "STUFF", "STYLE", "SUGAR", "SUITE", "SUNNY", "SUPER",
        "SURGE", "SWAMP", "SWEAR", "SWEAT", "SWEEP", "SWEET", "SWIFT", "SWING", "SWIRL", "SWORD",
        "SYRUP", "TABLE", "TASTE", "TEACH", "TEETH", "TEMPO", "TENSE", "THANK", "THEFT", "THEIR",
        "THEME", "THERE", "THICK", "THING", "THINK", "THIRD", "THORN", "THOSE", "THREE", "THREW",
        "THROW", "THUMB", "TIGER", "TIGHT", "TIMER", "TIRED", "TITLE", "TOAST", "TODAY", "TOKEN",
        "TOPIC", "TORCH", "TOTAL", "TOUCH", "TOUGH", "TOWER", "TRACK", "TRADE", "TRAIL", "TRAIN",
        "TRAIT", "TRASH", "TREAT", "TREND", "TRIAL", "TRIBE", "TRICK", "TRIED", "TROOP", "TRUCK",
        "TRULY", "TRUMP", "TRUNK", "TRUST", "TRUTH", "TULIP", "TUMOR", "TUNER", "TWICE", "TWIST",
        "ULTRA", "UNCLE", "UNDER", "UNIFY", "UNION", "UNITY", "UNTIL", "UPPER", "UPSET", "URBAN",
        "USAGE", "USUAL", "VALID", "VALUE", "VALVE", "VAPOR", "VAULT", "VERSE", "VIDEO", "VIGOR",
        "VINYL", "VIRAL", "VIRUS", "VISIT", "VITAL", "VIVID", "VOCAL", "VOICE", "VOTER", "WAGON",
        "WAIST", "WASTE", "WATCH", "WATER", "WEAVE", "WEDGE", "WEIGH", "WEIRD", "WHALE", "WHEAT",
        "WHEEL", "WHERE", "WHICH", "WHILE", "WHITE", "WHOLE", "WHOSE", "WIDEN", "WIDER", "WIDTH",
        "WIELD", "WITCH", "WOMAN", "WORLD", "WORRY", "WORSE", "WORST", "WORTH", "WOULD", "WOUND",
        "WOVEN", "WRATH", "WRECK", "WRIST", "WRITE", "WRONG", "WROTE", "YACHT", "YEARN", "YEAST",
        "YIELD", "YOUNG", "YOUTH", "ZEBRA", "ZESTY"
    )

    fun evaluateWordleGuess(guessRaw: String, targetRaw: String): List<WordleTileState> {
        val guess = guessRaw.uppercase()
        val target = targetRaw.uppercase()
        require(guess.length == 5 && target.length == 5) { "Word Spark words must be 5 letters" }

        val result = MutableList(5) { WordleTileState.ABSENT }
        val remainingTargetCounts = mutableMapOf<Char, Int>()

        // Pass 1: exact matches
        for (i in 0 until 5) {
            if (guess[i] == target[i]) {
                result[i] = WordleTileState.CORRECT
            } else {
                val ch = target[i]
                remainingTargetCounts[ch] = (remainingTargetCounts[ch] ?: 0) + 1
            }
        }

        // Pass 2: misplaced letters respecting duplicate counts
        for (i in 0 until 5) {
            if (result[i] == WordleTileState.CORRECT) continue
            val ch = guess[i]
            val avail = remainingTargetCounts[ch] ?: 0
            if (avail > 0) {
                result[i] = WordleTileState.PRESENT
                remainingTargetCounts[ch] = avail - 1
            }
        }

        return result
    }

    private val targetWordSet: Set<String> = targetWords.toSet()

    fun isPlausibleWordleGuess(guessRaw: String): Boolean {
        val guess = guessRaw.trim().uppercase()
        if (guess.length != 5 || !guess.all { it in 'A'..'Z' }) return false
        if (guess in targetWordSet) return true
        val hasVowel = guess.any { it in "AEIOUY" }
        val maxSameChar = guess.groupingBy { it }.eachCount().values.maxOrNull() ?: 0
        return hasVowel && maxSameChar <= 3
    }
}

private data class WordleSubmittedRow(
    val word: String,
    val states: List<WordleTileState>
)

@Composable
fun WordleGame(
    totalWins: Int,
    soundEngine: SoundEngine,
    onRequestStartPlay: (onGranted: () -> Unit) -> Unit,
    onRoundFinished: (won: Boolean, coinsEarned: Int) -> Unit,
    onRunningChanged: (Boolean) -> Unit = {}
) {
    val pal = LocalLasticPalette.current
    val a11y = LocalEmberA11y.current
    val scope = rememberCoroutineScope()

    var running by remember { mutableStateOf(false) }
    var won by remember { mutableStateOf(false) }

    LaunchedEffect(running) {
        onRunningChanged(running)
    }
    var finished by remember { mutableStateOf(false) }
    var targetWord by remember { mutableStateOf(WordleEngine.targetWords.random()) }
    val submittedRows = remember { mutableStateListOf<WordleSubmittedRow>() }
    var currentInput by remember { mutableStateOf("") }
    var hintMessage by remember { mutableStateOf("Tap Start to guess a 5-letter word in 6 tries!") }
    var revealedRowIndex by remember { mutableIntStateOf(-1) }
    var lastCoinsEarned by remember { mutableIntStateOf(0) }

    val shakeOffset = remember { Animatable(0f) }

    fun triggerShake(msg: String) {
        hintMessage = msg
        soundEngine.playMemeBonk()
        if (!a11y.reduceMotion) {
            scope.launch {
                shakeOffset.snapTo(0f)
                listOf(-18f, 18f, -14f, 14f, -8f, 8f, 0f).forEach { target ->
                    shakeOffset.animateTo(target, tween(42))
                }
            }
        }
    }

    // Track highest priority state per keyboard key
    val keyStates = remember(submittedRows.size) {
        val map = mutableMapOf<Char, WordleTileState>()
        fun priority(s: WordleTileState) = when (s) {
            WordleTileState.CORRECT -> 3
            WordleTileState.PRESENT -> 2
            WordleTileState.ABSENT -> 1
            else -> 0
        }
        submittedRows.forEach { row ->
            row.word.forEachIndexed { i, ch ->
                val next = row.states[i]
                val prev = map[ch]
                if (prev == null || priority(next) > priority(prev)) {
                    map[ch] = next
                }
            }
        }
        map
    }

    fun submitCurrentGuess() {
        if (!running || finished) return
        if (currentInput.length < 5) {
            triggerShake("Need all 5 letters first!")
            return
        }
        if (!WordleEngine.isPlausibleWordleGuess(currentInput)) {
            triggerShake("Try a real 5-letter English word!")
            return
        }
        val eval = WordleEngine.evaluateWordleGuess(currentInput, targetWord)
        val rowIdx = submittedRows.size
        submittedRows.add(WordleSubmittedRow(currentInput, eval))
        revealedRowIndex = rowIdx
        currentInput = ""

        val isExact = eval.all { it == WordleTileState.CORRECT }
        if (isExact) {
            val attempts = submittedRows.size
            val coins = when (attempts) {
                1 -> 25
                2 -> 24
                3 -> 21
                4 -> 18
                5 -> 16
                else -> 14
            }
            won = true
            finished = true
            running = false
            lastCoinsEarned = coins
            hintMessage = "Brilliantly solved in $attempts/6! +$coins Coins!"
            soundEngine.playShopUnlockJingle()
            onRoundFinished(true, coins)
        } else if (submittedRows.size >= 6) {
            val coins = 8
            won = false
            finished = true
            running = false
            lastCoinsEarned = coins
            hintMessage = "Out of tries! Word was $targetWord • +$coins Coins"
            soundEngine.playMemeBonk()
            onRoundFinished(false, coins)
        } else {
            val hits = eval.count { it == WordleTileState.CORRECT }
            val nears = eval.count { it == WordleTileState.PRESENT }
            if (hits > 0 || nears > 0) {
                soundEngine.playComboHit(hits + 1)
                hintMessage = "$hits exact, $nears in word — ${6 - submittedRows.size} tries left"
            } else {
                soundEngine.playTap()
                hintMessage = "No match yet — ${6 - submittedRows.size} tries left"
            }
        }
    }

    val keyboardRows = remember {
        listOf(
            listOf('Q', 'W', 'E', 'R', 'T', 'Y', 'U', 'I', 'O', 'P'),
            listOf('A', 'S', 'D', 'F', 'G', 'H', 'J', 'K', 'L'),
            listOf('Z', 'X', 'C', 'V', 'B', 'N', 'M')
        )
    }

    StickerCard(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text("Word Spark 5×6", style = MaterialTheme.typography.titleLarge, color = pal.heading)
                Text("Wins: $totalWins • Guess the 5-letter word in 6 tries", style = MaterialTheme.typography.bodyMedium, color = pal.muted)
            }
            TopPillBadge(
                text = "${submittedRows.size}/6",
                icon = Icons.Filled.Abc,
                backgroundColor = pal.accentSoft,
                borderColor = pal.accent
            )
        }

        Spacer(Modifier.height(8.dp))
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(12.dp),
            color = if (won) Color(0xFFD9F7E6) else pal.softFill,
            border = BorderStroke(1.5.dp, if (won) Color(0xFF2E9E63) else pal.border)
        ) {
            Text(
                text = hintMessage,
                style = MaterialTheme.typography.labelMedium,
                color = if (won) Color(0xFF141722) else pal.heading,
                textAlign = TextAlign.Center,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 10.dp, vertical = 7.dp)
            )
        }

        Spacer(Modifier.height(12.dp))

        // 6 x 5 Animated Tile Grid
        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(6.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            for (rowIdx in 0 until 6) {
                val isCurrentRow = running && rowIdx == submittedRows.size
                val submitted = submittedRows.getOrNull(rowIdx)

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .then(
                            if (isCurrentRow) {
                                Modifier.offset { IntOffset(shakeOffset.value.roundToInt(), 0) }
                            } else Modifier
                        ),
                    horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally)
                ) {
                    for (colIdx in 0 until 5) {
                        val letterChar: Char? = when {
                            submitted != null -> submitted.word[colIdx]
                            isCurrentRow && colIdx < currentInput.length -> currentInput[colIdx]
                            else -> null
                        }
                        val tileState = when {
                            submitted != null -> submitted.states[colIdx]
                            letterChar != null -> WordleTileState.TYPING
                            else -> WordleTileState.EMPTY
                        }

                        WordleGridTile(
                            letter = letterChar,
                            state = tileState,
                            revealIndex = colIdx,
                            justRevealed = rowIdx == revealedRowIndex,
                            reduceMotion = a11y.reduceMotion,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }
        }

        Spacer(Modifier.height(12.dp))

        // On-Screen QWERTY Keyboard
        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            keyboardRows.forEachIndexed { rowIdx, keys ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(4.dp, Alignment.CenterHorizontally)
                ) {
                    if (rowIdx == 2) {
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = pal.accent,
                            border = BorderStroke(1.5.dp, pal.heading),
                            modifier = Modifier
                                .weight(1.65f)
                                .height(48.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .clickable(enabled = running) { submitCurrentGuess() }
                                .testTag("wordle_enter_key")
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Text(
                                    text = "ENTER",
                                    fontSize = 9.5.sp,
                                    maxLines = 1,
                                    softWrap = false,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = pal.onAccent
                                )
                            }
                        }
                    }

                    keys.forEach { ch ->
                        val kState = keyStates[ch]
                        val keyBg by animateColorAsState(
                            targetValue = when (kState) {
                                WordleTileState.CORRECT -> Color(0xFF2E9E63)
                                WordleTileState.PRESENT -> Color(0xFFE5A93B)
                                WordleTileState.ABSENT -> Color(0xFF6B7280)
                                else -> pal.softFill
                            },
                            animationSpec = tween(220),
                            label = "keyBg_$ch"
                        )
                        val keyFg = if (kState != null) Color.White else pal.heading
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = keyBg,
                            border = BorderStroke(1.2.dp, pal.border),
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .clickable(enabled = running && currentInput.length < 5) {
                                    currentInput += ch
                                    soundEngine.playTap()
                                }
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Text(
                                    text = ch.toString(),
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                    softWrap = false,
                                    color = keyFg
                                )
                            }
                        }
                    }

                    if (rowIdx == 2) {
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = pal.softSurface,
                            border = BorderStroke(1.5.dp, pal.heading),
                            modifier = Modifier
                                .weight(1.45f)
                                .height(48.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .clickable(enabled = running && currentInput.isNotEmpty()) {
                                    currentInput = currentInput.dropLast(1)
                                    soundEngine.playTap()
                                }
                                .testTag("wordle_backspace_key")
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.Backspace,
                                    contentDescription = "Delete letter",
                                    tint = pal.heading,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }
                }
            }
        }

        Spacer(Modifier.height(12.dp))
        if (finished) {
            TopPillBadge(
                text = if (won) "SOLVED! +$lastCoinsEarned COINS EARNED!" else "WORD WAS $targetWord • +$lastCoinsEarned COINS",
                icon = Icons.Filled.CheckCircle,
                backgroundColor = pal.accentSoft,
                borderColor = pal.accent
            )
            Spacer(Modifier.height(8.dp))
        }

        StickerButton(
            text = if (running) "Guess the 5-letter word!" else if (finished) "Play New Word (1 Play)" else "Start Word Spark (1 Play)",
            enabled = !running,
            style = StickerButtonStyle.PRIMARY_BLACK,
            onClick = {
                onRequestStartPlay {
                    targetWord = WordleEngine.targetWords.random()
                    submittedRows.clear()
                    currentInput = ""
                    revealedRowIndex = -1
                    won = false
                    finished = false
                    lastCoinsEarned = 0
                    hintMessage = "Green = right spot • Gold = wrong spot"
                    running = true
                }
            },
            testTag = "arcade_wordle_start"
        )
    }
}

@Composable
private fun WordleGridTile(
    letter: Char?,
    state: WordleTileState,
    revealIndex: Int,
    justRevealed: Boolean,
    reduceMotion: Boolean,
    modifier: Modifier = Modifier
) {
    val pal = LocalLasticPalette.current
    var popScale by remember { mutableStateOf(1f) }
    var flipTrigger by remember { mutableStateOf(false) }

    LaunchedEffect(letter, state) {
        if (state == WordleTileState.EMPTY || letter == null) {
            popScale = 1f
            flipTrigger = false
        } else if (state == WordleTileState.TYPING && !reduceMotion) {
            popScale = 1.12f
            delay(90)
            popScale = 1f
        }
    }

    LaunchedEffect(justRevealed, state) {
        if (justRevealed && (state == WordleTileState.CORRECT || state == WordleTileState.PRESENT || state == WordleTileState.ABSENT)) {
            if (!reduceMotion) {
                delay(revealIndex * 85L)
                flipTrigger = true
                delay(150L)
                flipTrigger = false
            }
        }
    }

    val animatedScale by animateFloatAsState(
        targetValue = if (flipTrigger) 1.09f else popScale,
        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessMedium),
        label = "wordleTileScale"
    )

    val bgColor by animateColorAsState(
        targetValue = when (state) {
            WordleTileState.CORRECT -> Color(0xFF2E9E63)
            WordleTileState.PRESENT -> Color(0xFFE5A93B)
            WordleTileState.ABSENT -> Color(0xFF5D6575)
            WordleTileState.TYPING -> pal.softSurface
            WordleTileState.EMPTY -> pal.softFill
        },
        animationSpec = tween(260),
        label = "wordleTileBg"
    )

    val borderColor = when (state) {
        WordleTileState.CORRECT, WordleTileState.PRESENT, WordleTileState.ABSENT -> pal.heading
        WordleTileState.TYPING -> pal.heading
        WordleTileState.EMPTY -> pal.border
    }

    val textColor = when (state) {
        WordleTileState.CORRECT, WordleTileState.PRESENT, WordleTileState.ABSENT -> Color.White
        else -> pal.heading
    }

    Surface(
        shape = RoundedCornerShape(12.dp),
        color = bgColor,
        border = BorderStroke(2.dp, borderColor),
        modifier = modifier
            .defaultMinSize(minHeight = 50.dp)
            .height(52.dp)
            .graphicsLayer {
                scaleX = animatedScale
                scaleY = animatedScale
            }
    ) {
        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            Text(
                text = letter?.toString() ?: "",
                fontSize = 22.sp,
                fontWeight = FontWeight.ExtraBold,
                color = textColor,
                textAlign = TextAlign.Center
            )
        }
    }
}
