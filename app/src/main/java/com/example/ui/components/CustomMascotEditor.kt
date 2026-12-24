package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Redo
import androidx.compose.material.icons.automirrored.filled.Undo
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Brush
import androidx.compose.material.icons.filled.Casino
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CleaningServices
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Flip
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.RestartAlt
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.data.local.LocalSecurityPrefs
import com.example.data.model.BlazeMood
import com.example.data.model.CustomAccessory
import com.example.data.model.CustomAuraStyle
import com.example.data.model.CustomBaseShape
import com.example.data.model.CustomBlushStyle
import com.example.data.model.CustomColorOption
import com.example.data.model.CustomCreatorCatalog
import com.example.data.model.CustomEyeStyle
import com.example.data.model.CustomFaceGear
import com.example.data.model.CustomMascotSpec
import com.example.data.model.CustomMouthStyle
import com.example.data.model.CustomOutfitStyle
import com.example.data.model.MascotDoodleStroke
import com.example.data.model.MascotStyle
import com.example.ui.theme.LocalLasticPalette
import kotlin.math.hypot

private enum class DoodleTool { BRUSH, MIRROR, ERASER }

private enum class ColorSlot(val label: String) {
    SHELL("Head"),
    CLOAK("Outfit"),
    ACCENT("Accent"),
    EYE("Eyes"),
    OUTLINE("Outline")
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun CustomMascotStudioCard(
    draftSpec: CustomMascotSpec,
    savedSpec: CustomMascotSpec,
    previewMood: BlazeMood,
    localPrefs: LocalSecurityPrefs,
    onMoodChange: (BlazeMood) -> Unit,
    onDraftChange: (CustomMascotSpec) -> Unit,
    onRequestUnlockPart: (partKey: String, label: String, coinCost: Int, onUnlocked: () -> Unit) -> Unit,
    onSave: (CustomMascotSpec) -> Unit
) {
    val palette = LocalLasticPalette.current
    var editorTab by remember { mutableIntStateOf(0) } // 0=Body, 1=Face, 2=Gear, 3=Colors, 4=Doodle
    var showDoodleDialog by remember { mutableStateOf(false) }
    var activeColorSlot by remember { mutableStateOf(ColorSlot.SHELL) }
    var showCustomMixer by remember { mutableStateOf(false) }

    val hasUnsavedChanges = draftSpec != savedSpec

    if (showDoodleDialog) {
        CustomMascotDoodleDialog(
            spec = draftSpec,
            previewMood = previewMood,
            onDismiss = { showDoodleDialog = false },
            onApply = { strokes, doodleOnly ->
                onDraftChange(
                    draftSpec.copy(
                        doodleStrokes = strokes,
                        doodleOnly = doodleOnly
                    )
                )
                showDoodleDialog = false
            }
        )
    }

    StickerCard(
        modifier = Modifier.fillMaxWidth(),
        backgroundColor = palette.noteBg,
        borderColor = palette.accent
    ) {
        // Header
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Filled.AutoAwesome, contentDescription = null, tint = palette.accent, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Custom Companion Studio", style = MaterialTheme.typography.titleLarge, color = palette.heading)
                }
                Text(
                    "Mix shapes, outfits, faces, custom colors — or doodle your own mascot!",
                    style = MaterialTheme.typography.bodyMedium,
                    color = palette.secondary
                )
            }
            Column(horizontalAlignment = Alignment.End, verticalArrangement = Arrangement.spacedBy(4.dp)) {
                TopPillBadge(
                    text = "FREE",
                    backgroundColor = palette.accent,
                    textColor = palette.onAccent,
                    borderColor = palette.accent
                )
                if (hasUnsavedChanges) {
                    TopPillBadge(
                        text = "UNSAVED",
                        backgroundColor = palette.primary,
                        textColor = palette.onPrimary,
                        borderColor = palette.primary
                    )
                }
            }
        }

        Spacer(Modifier.height(12.dp))

        // Live preview stage with subtle dot-grid paper + quick action buttons
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(20.dp),
            color = palette.background,
            border = BorderStroke(1.5.dp, palette.border)
        ) {
            Column(
                modifier = Modifier.fillMaxWidth().padding(12.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(166.dp)
                        .clip(RoundedCornerShape(16.dp))
                        .background(palette.softFill)
                ) {
                    // Subtle dot-grid backdrop
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        val step = 18.dp.toPx()
                        var y = step / 2f
                        while (y < size.height) {
                            var x = step / 2f
                            while (x < size.width) {
                                drawCircle(
                                    color = palette.border.copy(alpha = 0.25f),
                                    radius = 1.4.dp.toPx(),
                                    center = Offset(x, y)
                                )
                                x += step
                            }
                            y += step
                        }
                    }

                    LasticMascot(
                        style = MascotStyle.CUSTOM_MASCOT,
                        mood = previewMood,
                        customSpec = draftSpec,
                        size = 138.dp,
                        modifier = Modifier.align(Alignment.Center)
                    )

                    // Top-left doodle badge
                    if (draftSpec.hasDoodle || draftSpec.doodleOnly) {
                        TopPillBadge(
                            text = if (draftSpec.doodleOnly) "DOODLE MASCOT" else "${draftSpec.doodleStrokes.size} STROKES",
                            backgroundColor = palette.accentSoft,
                            textColor = palette.heading,
                            borderColor = palette.accent,
                            modifier = Modifier.align(Alignment.TopStart).padding(8.dp)
                        )
                    }

                    // Top-right quick studio actions
                    Row(
                        modifier = Modifier.align(Alignment.TopEnd).padding(2.dp),
                        horizontalArrangement = Arrangement.spacedBy(0.dp)
                    ) {
                        IconButton(
                            onClick = {
                                val freeAcc = CustomAccessory.entries.filter {
                                    localPrefs.isCustomPartUnlocked("acc:${it.key}", it.isFree)
                                }
                                val freeAuras = CustomAuraStyle.entries.filter {
                                    localPrefs.isCustomPartUnlocked(it.partKey, it.isFree)
                                }
                                val freeFace = CustomFaceGear.entries.filter {
                                    localPrefs.isCustomPartUnlocked(it.partKey, it.isFree)
                                }
                                val freeShell = CustomCreatorCatalog.shellColors.filter {
                                    localPrefs.isCustomPartUnlocked(it.key, it.isFree)
                                }
                                val freeCloak = CustomCreatorCatalog.cloakColors.filter {
                                    localPrefs.isCustomPartUnlocked(it.key, it.isFree)
                                }
                                val freeAccent = CustomCreatorCatalog.accentColors.filter {
                                    localPrefs.isCustomPartUnlocked(it.key, it.isFree)
                                }
                                onDraftChange(
                                    draftSpec.copy(
                                        baseShape = CustomBaseShape.entries.random(),
                                        eyeStyle = CustomEyeStyle.entries.random(),
                                        mouthStyle = CustomMouthStyle.entries.random(),
                                        blushStyle = CustomBlushStyle.entries.random(),
                                        outfitStyle = CustomOutfitStyle.entries.random(),
                                        accessory = freeAcc.random(),
                                        auraStyle = freeAuras.random(),
                                        faceGear = freeFace.random(),
                                        shellColorHex = freeShell.random().hex,
                                        cloakColorHex = freeCloak.random().hex,
                                        accentColorHex = freeAccent.random().hex,
                                        eyeColorHex = CustomCreatorCatalog.eyeColors.random().hex,
                                        outlineColorHex = CustomCreatorCatalog.outlineColors.random().hex,
                                        doodleOnly = false
                                    )
                                )
                            },
                            modifier = Modifier.testTag("shop_custom_randomize_button")
                        ) {
                            Icon(Icons.Filled.Casino, contentDescription = "Randomize mascot", tint = palette.heading, modifier = Modifier.size(21.dp))
                        }
                        IconButton(
                            onClick = { onDraftChange(savedSpec) },
                            enabled = hasUnsavedChanges,
                            modifier = Modifier.testTag("shop_custom_reset_button")
                        ) {
                            Icon(
                                Icons.Filled.RestartAlt,
                                contentDescription = "Reset unsaved changes",
                                tint = if (hasUnsavedChanges) palette.heading else palette.muted.copy(alpha = 0.45f),
                                modifier = Modifier.size(21.dp)
                            )
                        }
                    }
                }

                Spacer(Modifier.height(8.dp))

                // Mood preview strip (48.dp touch target)
                Row(
                    modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    BlazeMood.entries.forEach { m ->
                        val active = previewMood == m
                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = if (active) palette.primary else palette.softFill,
                            border = BorderStroke(1.dp, if (active) palette.primary else palette.border),
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .clip(RoundedCornerShape(999.dp))
                                .clickable { onMoodChange(m) }
                        ) {
                            Text(
                                text = m.name.lowercase().replaceFirstChar { it.uppercase() },
                                style = MaterialTheme.typography.labelSmall,
                                color = if (active) palette.onPrimary else palette.heading,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp)
                            )
                        }
                    }
                }
            }
        }

        Spacer(Modifier.height(10.dp))

        // Companion name + quick Doodle CTA side-by-side
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            OutlinedTextField(
                value = draftSpec.name,
                onValueChange = { onDraftChange(draftSpec.copy(name = it.take(24))) },
                label = { Text("Companion name") },
                singleLine = true,
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = palette.heading,
                    unfocusedBorderColor = palette.border,
                    focusedTextColor = palette.heading,
                    unfocusedTextColor = palette.heading
                ),
                modifier = Modifier.weight(1f).testTag("shop_custom_name_input")
            )
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = palette.accent,
                modifier = Modifier
                    .height(54.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .clickable { showDoodleDialog = true }
                    .testTag("shop_custom_open_doodle_top")
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(Icons.Filled.Brush, contentDescription = "Doodle mascot", tint = palette.onAccent, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Doodle", style = MaterialTheme.typography.labelLarge, color = palette.onAccent)
                }
            }
        }

        Spacer(Modifier.height(12.dp))

        // 5 clean studio section tabs
        val tabs = listOf("Body", "Face", "Gear", "Colors", "Doodle")
        Row(
            modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            tabs.forEachIndexed { idx, label ->
                val selected = editorTab == idx
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = if (selected) palette.primary else palette.background,
                    border = BorderStroke(1.5.dp, if (selected) palette.primary else palette.border),
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .heightIn(min = 48.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .clickable { editorTab = idx }
                        .testTag("shop_custom_tab_${label.lowercase()}")
                ) {
                    Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 14.dp)) {
                        Text(
                            text = if (idx == 4 && draftSpec.hasDoodle) "$label (${draftSpec.doodleStrokes.size})" else label,
                            style = MaterialTheme.typography.labelLarge,
                            color = if (selected) palette.onPrimary else palette.heading,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }

        Spacer(Modifier.height(12.dp))

        when (editorTab) {
            0 -> {
                EditorSectionLabel("BASE SHAPE (8 FREE)")
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    CustomBaseShape.entries.forEach { shape ->
                        EditorChip(
                            label = shape.label,
                            selected = draftSpec.baseShape == shape && !draftSpec.doodleOnly,
                            onClick = { onDraftChange(draftSpec.copy(baseShape = shape, doodleOnly = false)) }
                        )
                    }
                }

                Spacer(Modifier.height(12.dp))
                EditorSectionLabel("OUTFIT / BODY (6 FREE)")
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    CustomOutfitStyle.entries.forEach { outfit ->
                        EditorChip(
                            label = outfit.label,
                            selected = draftSpec.outfitStyle == outfit,
                            onClick = { onDraftChange(draftSpec.copy(outfitStyle = outfit, doodleOnly = false)) }
                        )
                    }
                }

                Spacer(Modifier.height(12.dp))
                EditorSectionLabel("BACKDROP AURA")
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    CustomAuraStyle.entries.forEach { aura ->
                        val unlocked = localPrefs.isCustomPartUnlocked(aura.partKey, aura.isFree)
                        EditorChip(
                            label = if (unlocked) aura.label else "${aura.label} (${aura.coinPrice}c)",
                            selected = draftSpec.auraStyle == aura,
                            locked = !unlocked,
                            onClick = {
                                if (unlocked) {
                                    onDraftChange(draftSpec.copy(auraStyle = aura))
                                } else {
                                    onRequestUnlockPart(aura.partKey, "${aura.label} Aura", aura.coinPrice) {
                                        onDraftChange(draftSpec.copy(auraStyle = aura))
                                    }
                                }
                            }
                        )
                    }
                }
            }

            1 -> {
                EditorSectionLabel("EYES (8 FREE)")
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    CustomEyeStyle.entries.forEach { eye ->
                        EditorChip(
                            label = eye.label,
                            selected = draftSpec.eyeStyle == eye,
                            onClick = { onDraftChange(draftSpec.copy(eyeStyle = eye, doodleOnly = false)) }
                        )
                    }
                }

                Spacer(Modifier.height(12.dp))
                EditorSectionLabel("MOUTH (7 FREE)")
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    CustomMouthStyle.entries.forEach { mouth ->
                        EditorChip(
                            label = mouth.label,
                            selected = draftSpec.mouthStyle == mouth,
                            onClick = { onDraftChange(draftSpec.copy(mouthStyle = mouth, doodleOnly = false)) }
                        )
                    }
                }

                Spacer(Modifier.height(12.dp))
                EditorSectionLabel("CHEEKS & MARKINGS (6 FREE)")
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    CustomBlushStyle.entries.forEach { blush ->
                        EditorChip(
                            label = blush.label,
                            selected = draftSpec.blushStyle == blush,
                            onClick = { onDraftChange(draftSpec.copy(blushStyle = blush, doodleOnly = false)) }
                        )
                    }
                }
            }

            2 -> {
                EditorSectionLabel("HEAD ACCESSORY (KEEPS YOUR EARS!)")
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    CustomAccessory.entries.forEach { acc ->
                        val partKey = "acc:${acc.key}"
                        val unlocked = localPrefs.isCustomPartUnlocked(partKey, acc.isFree)
                        EditorChip(
                            label = if (unlocked) acc.label else "${acc.label} (${acc.coinPrice}c)",
                            selected = draftSpec.accessory == acc,
                            locked = !unlocked,
                            onClick = {
                                if (unlocked) {
                                    onDraftChange(draftSpec.copy(accessory = acc, doodleOnly = false))
                                } else {
                                    onRequestUnlockPart(partKey, acc.label, acc.coinPrice) {
                                        onDraftChange(draftSpec.copy(accessory = acc, doodleOnly = false))
                                    }
                                }
                            }
                        )
                    }
                }

                Spacer(Modifier.height(12.dp))
                EditorSectionLabel("FACE GEAR & EXTRAS (STACKABLE!)")
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    CustomFaceGear.entries.forEach { gear ->
                        val unlocked = localPrefs.isCustomPartUnlocked(gear.partKey, gear.isFree)
                        EditorChip(
                            label = if (unlocked) gear.label else "${gear.label} (${gear.coinPrice}c)",
                            selected = draftSpec.faceGear == gear,
                            locked = !unlocked,
                            onClick = {
                                if (unlocked) {
                                    onDraftChange(draftSpec.copy(faceGear = gear, doodleOnly = false))
                                } else {
                                    onRequestUnlockPart(gear.partKey, gear.label, gear.coinPrice) {
                                        onDraftChange(draftSpec.copy(faceGear = gear, doodleOnly = false))
                                    }
                                }
                            }
                        )
                    }
                }
            }

            3 -> {
                // Slot selector so user can pick preset swatches OR dial any custom color freely
                EditorSectionLabel("PICK PART TO COLOR")
                Row(
                    modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    ColorSlot.entries.forEach { slot ->
                        val currentHex = when (slot) {
                            ColorSlot.SHELL -> draftSpec.shellColorHex
                            ColorSlot.CLOAK -> draftSpec.cloakColorHex
                            ColorSlot.ACCENT -> draftSpec.accentColorHex
                            ColorSlot.EYE -> draftSpec.eyeColorHex
                            ColorSlot.OUTLINE -> draftSpec.outlineColorHex
                        }
                        val active = activeColorSlot == slot
                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = if (active) palette.primary else palette.background,
                            border = BorderStroke(1.5.dp, if (active) palette.primary else palette.border),
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .clip(RoundedCornerShape(999.dp))
                                .clickable { activeColorSlot = slot }
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(16.dp)
                                        .clip(CircleShape)
                                        .background(Color(currentHex))
                                        .border(1.dp, palette.heading.copy(alpha = 0.45f), CircleShape)
                                )
                                Spacer(Modifier.width(6.dp))
                                Text(
                                    slot.label,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = if (active) palette.onPrimary else palette.heading
                                )
                            }
                        }
                    }
                }

                Spacer(Modifier.height(10.dp))

                val options = when (activeColorSlot) {
                    ColorSlot.SHELL -> CustomCreatorCatalog.shellColors
                    ColorSlot.CLOAK -> CustomCreatorCatalog.cloakColors
                    ColorSlot.ACCENT -> CustomCreatorCatalog.accentColors
                    ColorSlot.EYE -> CustomCreatorCatalog.eyeColors
                    ColorSlot.OUTLINE -> CustomCreatorCatalog.outlineColors
                }
                val selectedHex = when (activeColorSlot) {
                    ColorSlot.SHELL -> draftSpec.shellColorHex
                    ColorSlot.CLOAK -> draftSpec.cloakColorHex
                    ColorSlot.ACCENT -> draftSpec.accentColorHex
                    ColorSlot.EYE -> draftSpec.eyeColorHex
                    ColorSlot.OUTLINE -> draftSpec.outlineColorHex
                }
                val applyColor: (Long) -> Unit = { hex ->
                    onDraftChange(
                        when (activeColorSlot) {
                            ColorSlot.SHELL -> draftSpec.copy(shellColorHex = hex)
                            ColorSlot.CLOAK -> draftSpec.copy(cloakColorHex = hex)
                            ColorSlot.ACCENT -> draftSpec.copy(accentColorHex = hex)
                            ColorSlot.EYE -> draftSpec.copy(eyeColorHex = hex)
                            ColorSlot.OUTLINE -> draftSpec.copy(outlineColorHex = hex)
                        }
                    )
                }

                EditorSwatchRow(
                    options = options,
                    selectedHex = selectedHex,
                    isUnlocked = { opt -> localPrefs.isCustomPartUnlocked(opt.key, opt.isFree) },
                    onSelect = { opt -> applyColor(opt.hex) },
                    onRequestUnlock = { opt ->
                        onRequestUnlockPart(opt.key, "${opt.label} ${activeColorSlot.label}", opt.coinPrice) {
                            applyColor(opt.hex)
                        }
                    }
                )

                Spacer(Modifier.height(8.dp))
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = palette.background,
                    border = BorderStroke(1.dp, palette.border),
                    modifier = Modifier
                        .fillMaxWidth()
                        .minimumInteractiveComponentSize()
                        .clip(RoundedCornerShape(12.dp))
                        .clickable { showCustomMixer = !showCustomMixer }
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Filled.Palette, contentDescription = null, tint = palette.accent, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(8.dp))
                            Text(
                                "Custom Color Mixer (FREE)",
                                style = MaterialTheme.typography.labelLarge,
                                color = palette.heading
                            )
                        }
                        Text(
                            if (showCustomMixer) "Hide" else "Open",
                            style = MaterialTheme.typography.labelMedium,
                            color = palette.accent
                        )
                    }
                }

                AnimatedVisibility(visible = showCustomMixer) {
                    HslColorMixer(
                        colorHex = selectedHex,
                        mixerKey = activeColorSlot.name,
                        onColorChanged = applyColor,
                        modifier = Modifier.padding(top = 8.dp)
                    )
                }
            }

            4 -> {
                EditorSectionLabel("DOODLE MODE & FREEHAND DRAWING")
                Text(
                    "Sketch directly over your mascot (hats, whiskers, scars, stars) or switch to Doodle-Only to draw a brand-new mascot from scratch!",
                    style = MaterialTheme.typography.bodyMedium,
                    color = palette.secondary
                )
                Spacer(Modifier.height(10.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    EditorChip(
                        label = "Overlay on Mascot",
                        selected = !draftSpec.doodleOnly,
                        onClick = { onDraftChange(draftSpec.copy(doodleOnly = false)) },
                        modifier = Modifier.weight(1f)
                    )
                    EditorChip(
                        label = "Doodle Only",
                        selected = draftSpec.doodleOnly,
                        onClick = { onDraftChange(draftSpec.copy(doodleOnly = true)) },
                        modifier = Modifier.weight(1f)
                    )
                }

                Spacer(Modifier.height(10.dp))
                StickerButton(
                    text = if (draftSpec.hasDoodle) "Edit Doodle Canvas (${draftSpec.doodleStrokes.size} strokes)" else "Open Doodle Canvas",
                    leadingIcon = Icons.Filled.Brush,
                    style = StickerButtonStyle.PRIMARY_BLACK,
                    height = 48.dp,
                    onClick = { showDoodleDialog = true },
                    testTag = "shop_custom_open_doodle"
                )

                if (draftSpec.hasDoodle) {
                    Spacer(Modifier.height(8.dp))
                    StickerButton(
                        text = "Clear Doodle Strokes",
                        leadingIcon = Icons.Filled.DeleteOutline,
                        style = StickerButtonStyle.SECONDARY_WHITE,
                        height = 48.dp,
                        onClick = { onDraftChange(draftSpec.copy(doodleStrokes = emptyList(), doodleOnly = false)) },
                        testTag = "shop_custom_clear_doodle"
                    )
                }
            }
        }

        Spacer(Modifier.height(14.dp))
        StickerButton(
            text = if (hasUnsavedChanges) "Save & Equip Custom (FREE)" else "Saved & Active — Tap to Re-Equip",
            leadingIcon = Icons.Filled.Check,
            style = if (hasUnsavedChanges) StickerButtonStyle.EMBER_ORANGE else StickerButtonStyle.PRIMARY_BLACK,
            height = 50.dp,
            onClick = { onSave(draftSpec) },
            testTag = "shop_custom_save_button"
        )
    }
}

@Composable
private fun EditorSectionLabel(text: String) {
    val palette = LocalLasticPalette.current
    Text(
        text = text,
        style = MaterialTheme.typography.labelSmall,
        color = palette.secondary,
        modifier = Modifier.padding(bottom = 6.dp)
    )
}

@Composable
private fun EditorChip(
    label: String,
    selected: Boolean,
    locked: Boolean = false,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = LocalLasticPalette.current
    Surface(
        shape = RoundedCornerShape(999.dp),
        color = when {
            selected -> palette.primary
            locked -> palette.accentSoft
            else -> palette.background
        },
        border = BorderStroke(
            width = if (selected) 2.dp else 1.2.dp,
            color = when {
                selected -> palette.primary
                locked -> palette.accent
                else -> palette.border
            }
        ),
        modifier = modifier
            .minimumInteractiveComponentSize()
            .heightIn(min = 42.dp)
            .clip(RoundedCornerShape(999.dp))
            .clickable(onClick = onClick)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            if (locked) {
                Icon(Icons.Filled.Lock, contentDescription = null, tint = palette.accent, modifier = Modifier.size(13.dp))
                Spacer(Modifier.width(4.dp))
            }
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                color = if (selected) palette.onPrimary else palette.heading,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun EditorSwatchRow(
    options: List<CustomColorOption>,
    selectedHex: Long,
    isUnlocked: (CustomColorOption) -> Boolean,
    onSelect: (CustomColorOption) -> Unit,
    onRequestUnlock: (CustomColorOption) -> Unit
) {
    val palette = LocalLasticPalette.current
    Row(
        modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        options.forEach { opt ->
            val unlocked = isUnlocked(opt)
            val active = (opt.hex and 0xFFFFFFL) == (selectedHex and 0xFFFFFFL) && unlocked
            val swatchColor = Color(opt.hex)
            val lockTint = if (swatchColor.luminance() > 0.5f) Color(0xFF141722) else Color.White

            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Box(
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .size(if (active) 38.dp else 34.dp)
                        .clip(CircleShape)
                        .background(swatchColor)
                        .border(
                            width = if (active) 3.dp else 1.5.dp,
                            color = if (active) palette.accent else palette.border,
                            shape = CircleShape
                        )
                        .clickable { if (unlocked) onSelect(opt) else onRequestUnlock(opt) },
                    contentAlignment = Alignment.Center
                ) {
                    if (!unlocked) {
                        Icon(
                            imageVector = Icons.Filled.Lock,
                            contentDescription = "Unlock ${opt.label} for ${opt.coinPrice} Coins",
                            tint = lockTint,
                            modifier = Modifier.size(14.dp)
                        )
                    } else if (active) {
                        Icon(
                            imageVector = Icons.Filled.Check,
                            contentDescription = "Selected",
                            tint = lockTint,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }
                if (!unlocked) {
                    Text(
                        text = "${opt.coinPrice}c",
                        style = MaterialTheme.typography.labelSmall,
                        color = palette.accent
                    )
                }
            }
        }
    }
}

@Composable
private fun HslColorMixer(
    colorHex: Long,
    onColorChanged: (Long) -> Unit,
    modifier: Modifier = Modifier,
    mixerKey: String = "default"
) {
    val palette = LocalLasticPalette.current
    var hue by remember(mixerKey) { mutableFloatStateOf(0f) }
    var sat by remember(mixerKey) { mutableFloatStateOf(0f) }
    var value by remember(mixerKey) { mutableFloatStateOf(1f) }
    var lastEmittedHex by remember(mixerKey) { mutableStateOf(-1L) }

    val normalizedIncoming = colorHex or 0xFF000000L
    if (normalizedIncoming != lastEmittedHex) {
        val hsv = FloatArray(3)
        android.graphics.Color.colorToHSV(normalizedIncoming.toInt(), hsv)
        hue = hsv[0]
        sat = hsv[1]
        value = hsv[2]
        lastEmittedHex = normalizedIncoming
    }

    val emit: (Float, Float, Float) -> Unit = { h, s, v ->
        val argb = android.graphics.Color.HSVToColor(floatArrayOf(h, s, v))
        val hex = (argb.toLong() and 0xFFFFFFFFL) or 0xFF000000L
        lastEmittedHex = hex
        onColorChanged(hex)
    }

    Surface(
        shape = RoundedCornerShape(14.dp),
        color = palette.background,
        border = BorderStroke(1.dp, palette.border),
        modifier = modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Box(
                    modifier = Modifier
                        .size(28.dp)
                        .clip(CircleShape)
                        .background(Color(colorHex))
                        .border(1.5.dp, palette.heading, CircleShape)
                )
                Text(
                    "Hue ${hue.toInt()}° • Shade ${(value * 100).toInt()}%",
                    style = MaterialTheme.typography.labelMedium,
                    color = palette.heading
                )
            }
            Slider(
                value = hue,
                onValueChange = { hue = it; emit(it, sat, value) },
                valueRange = 0f..360f,
                colors = SliderDefaults.colors(thumbColor = Color(colorHex), activeTrackColor = palette.accent)
            )
            Slider(
                value = sat,
                onValueChange = { sat = it; emit(hue, it, value) },
                valueRange = 0f..1f,
                colors = SliderDefaults.colors(thumbColor = palette.heading, activeTrackColor = palette.primary)
            )
            Slider(
                value = value,
                onValueChange = { value = it; emit(hue, sat, it) },
                valueRange = 0.08f..1f,
                colors = SliderDefaults.colors(thumbColor = palette.heading, activeTrackColor = palette.secondary)
            )
        }
    }
}

@Composable
fun CustomMascotDoodleDialog(
    spec: CustomMascotSpec,
    previewMood: BlazeMood,
    onDismiss: () -> Unit,
    onApply: (strokes: List<MascotDoodleStroke>, doodleOnly: Boolean) -> Unit
) {
    val palette = LocalLasticPalette.current
    val strokes = remember { mutableStateListOf<MascotDoodleStroke>().apply { addAll(spec.doodleStrokes) } }
    val redoStack = remember { mutableStateListOf<List<MascotDoodleStroke>>() }
    var activeStrokePoints by remember { mutableStateOf<List<Pair<Float, Float>>>(emptyList()) }
    var doodleOnly by remember { mutableStateOf(spec.doodleOnly) }
    var tool by remember { mutableStateOf(DoodleTool.BRUSH) }
    var brushColorHex by remember { mutableStateOf(0xFF141722L) }
    var brushWidthNorm by remember { mutableFloatStateOf(0.032f) }
    var showColorSlider by remember { mutableStateOf(false) }

    val undoStack = remember { mutableStateListOf<List<MascotDoodleStroke>>() }

    fun pushUndoSnapshot() {
        undoStack.add(strokes.toList())
        if (undoStack.size > 24) undoStack.removeAt(0)
        redoStack.clear()
    }

    fun eraseNear(nx: Float, ny: Float) {
        val threshold = 0.065f
        val idx = strokes.indexOfLast { s ->
            s.points.any { (px, py) -> hypot(px - nx, py - ny) <= threshold + s.widthNorm * 0.6f }
        }
        if (idx >= 0) {
            pushUndoSnapshot()
            strokes.removeAt(idx)
        }
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 18.dp),
            shape = RoundedCornerShape(24.dp),
            color = palette.background,
            border = BorderStroke(2.dp, palette.heading)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(14.dp)
            ) {
                // Header
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Doodle Your Mascot", style = MaterialTheme.typography.titleLarge, color = palette.heading)
                        Text(
                            "${strokes.size}/${MascotDoodleStroke.MAX_STROKES} strokes • Scales & bounces with your pet",
                            style = MaterialTheme.typography.labelSmall,
                            color = palette.secondary
                        )
                    }
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Filled.Close, contentDescription = "Close doodle pad", tint = palette.heading)
                    }
                }

                Spacer(Modifier.height(8.dp))

                // Mode toggle
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    EditorChip(
                        label = "Draw Over Mascot",
                        selected = !doodleOnly,
                        onClick = { doodleOnly = false },
                        modifier = Modifier.weight(1f)
                    )
                    EditorChip(
                        label = "Blank Doodle Only",
                        selected = doodleOnly,
                        onClick = { doodleOnly = true },
                        modifier = Modifier.weight(1f)
                    )
                }

                Spacer(Modifier.height(10.dp))

                // Drawing Canvas (scroll-free inside dialog for smooth finger strokes!)
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = palette.softFill,
                    border = BorderStroke(2.dp, palette.heading),
                    modifier = Modifier.fillMaxWidth().aspectRatio(1f)
                ) {
                    Box(modifier = Modifier.fillMaxSize()) {
                        // Ghost preview of current mascot when drawing in Overlay mode
                        val baseWithoutDoodle = remember(spec, doodleOnly) {
                            spec.copy(doodleStrokes = emptyList(), doodleOnly = false)
                        }

                        Canvas(
                            modifier = Modifier
                                .fillMaxSize()
                                .testTag("doodle_pad_canvas")
                                .pointerInput(tool, brushColorHex, brushWidthNorm) {
                                    detectTapGestures { offset ->
                                        val nx = (offset.x / size.width).coerceIn(0f, 1f)
                                        val ny = (offset.y / size.height).coerceIn(0f, 1f)
                                        if (tool == DoodleTool.ERASER) {
                                            eraseNear(nx, ny)
                                        } else if (strokes.size < MascotDoodleStroke.MAX_STROKES) {
                                            pushUndoSnapshot()
                                            strokes.add(
                                                MascotDoodleStroke(
                                                    colorHex = brushColorHex,
                                                    widthNorm = brushWidthNorm,
                                                    points = listOf(nx to ny)
                                                )
                                            )
                                            if (tool == DoodleTool.MIRROR && strokes.size < MascotDoodleStroke.MAX_STROKES) {
                                                strokes.add(
                                                    MascotDoodleStroke(
                                                        colorHex = brushColorHex,
                                                        widthNorm = brushWidthNorm,
                                                        points = listOf((1f - nx) to ny)
                                                    )
                                                )
                                            }
                                        }
                                    }
                                }
                                .pointerInput(tool, brushColorHex, brushWidthNorm) {
                                    detectDragGestures(
                                        onDragStart = { start ->
                                            val nx = (start.x / size.width).coerceIn(0f, 1f)
                                            val ny = (start.y / size.height).coerceIn(0f, 1f)
                                            if (tool == DoodleTool.ERASER) {
                                                eraseNear(nx, ny)
                                            } else {
                                                activeStrokePoints = listOf(nx to ny)
                                            }
                                        },
                                        onDrag = { change, _ ->
                                            change.consume()
                                            val nx = (change.position.x / size.width).coerceIn(0f, 1f)
                                            val ny = (change.position.y / size.height).coerceIn(0f, 1f)
                                            if (tool == DoodleTool.ERASER) {
                                                eraseNear(nx, ny)
                                            } else {
                                                val last = activeStrokePoints.lastOrNull()
                                                if (last == null || hypot(nx - last.first, ny - last.second) >= 0.018f) {
                                                    if (activeStrokePoints.size < MascotDoodleStroke.MAX_POINTS_PER_STROKE) {
                                                        activeStrokePoints = activeStrokePoints + (nx to ny)
                                                    }
                                                }
                                            }
                                        },
                                        onDragEnd = {
                                            if (tool != DoodleTool.ERASER && activeStrokePoints.isNotEmpty() && strokes.size < MascotDoodleStroke.MAX_STROKES) {
                                                pushUndoSnapshot()
                                                strokes.add(
                                                    MascotDoodleStroke(
                                                        colorHex = brushColorHex,
                                                        widthNorm = brushWidthNorm,
                                                        points = activeStrokePoints
                                                    )
                                                )
                                                if (tool == DoodleTool.MIRROR && strokes.size < MascotDoodleStroke.MAX_STROKES) {
                                                    strokes.add(
                                                        MascotDoodleStroke(
                                                            colorHex = brushColorHex,
                                                            widthNorm = brushWidthNorm,
                                                            points = activeStrokePoints.map { (x, y) -> (1f - x) to y }
                                                        )
                                                    )
                                                }
                                            }
                                            activeStrokePoints = emptyList()
                                        },
                                        onDragCancel = { activeStrokePoints = emptyList() }
                                    )
                                }
                        ) {
                            val w = this.size.width
                            val h = this.size.height

                            // Subtle guide grid
                            val step = w / 8f
                            for (i in 1..7) {
                                val alpha = if (i == 4) 0.25f else 0.10f
                                drawLine(palette.border.copy(alpha = alpha), Offset(step * i, 0f), Offset(step * i, h), 1.5f)
                                drawLine(palette.border.copy(alpha = alpha), Offset(0f, step * i), Offset(w, step * i), 1.5f)
                            }

                            // Mirror symmetry guide
                            if (tool == DoodleTool.MIRROR) {
                                val dash = PathEffect.dashPathEffect(floatArrayOf(12f, 10f))
                                drawLine(
                                    color = palette.accent.copy(alpha = 0.7f),
                                    start = Offset(w * 0.5f, 0f),
                                    end = Offset(w * 0.5f, h),
                                    strokeWidth = 3f,
                                    pathEffect = dash
                                )
                            }

                            // Draw base mascot underneath strokes when overlaying
                            if (!doodleOnly) {
                                drawCustomMascotLayered(
                                    w = w,
                                    h = h,
                                    dy = 0f,
                                    mood = previewMood,
                                    spec = baseWithoutDoodle,
                                    strokeW = (w * 0.036f).coerceAtLeast(2.0f)
                                )
                            }

                            // Committed strokes
                            drawMascotDoodleStrokes(strokes, w, h, dy = 0f)

                            // Live dragging stroke
                            if (activeStrokePoints.isNotEmpty()) {
                                val preview = buildList {
                                    add(MascotDoodleStroke(brushColorHex, brushWidthNorm, activeStrokePoints))
                                    if (tool == DoodleTool.MIRROR) {
                                        add(
                                            MascotDoodleStroke(
                                                brushColorHex,
                                                brushWidthNorm,
                                                activeStrokePoints.map { (x, y) -> (1f - x) to y }
                                            )
                                        )
                                    }
                                }
                                drawMascotDoodleStrokes(preview, w, h, dy = 0f)
                            }
                        }

                        if (strokes.isEmpty() && activeStrokePoints.isEmpty()) {
                            Text(
                                text = if (doodleOnly) "Draw your mascot here!" else "Sketch hats, scars, whiskers & stickers!",
                                style = MaterialTheme.typography.labelMedium,
                                color = palette.muted.copy(alpha = 0.8f),
                                modifier = Modifier.align(Alignment.BottomCenter).padding(bottom = 10.dp)
                            )
                        }
                    }
                }

                Spacer(Modifier.height(10.dp))

                // Tools + Undo/Redo/Clear row
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        ToolIconPill(Icons.Filled.Brush, "Brush", tool == DoodleTool.BRUSH) { tool = DoodleTool.BRUSH }
                        ToolIconPill(Icons.Filled.Flip, "Mirror", tool == DoodleTool.MIRROR) { tool = DoodleTool.MIRROR }
                        ToolIconPill(Icons.Filled.CleaningServices, "Erase", tool == DoodleTool.ERASER) { tool = DoodleTool.ERASER }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(0.dp)) {
                        IconButton(
                            onClick = {
                                if (undoStack.isNotEmpty()) {
                                    redoStack.add(strokes.toList())
                                    val prev = undoStack.removeAt(undoStack.lastIndex)
                                    strokes.clear()
                                    strokes.addAll(prev)
                                }
                            },
                            enabled = undoStack.isNotEmpty(),
                            modifier = Modifier.testTag("doodle_undo_button")
                        ) {
                            Icon(Icons.AutoMirrored.Filled.Undo, contentDescription = "Undo", tint = if (undoStack.isNotEmpty()) palette.heading else palette.muted.copy(alpha = 0.4f))
                        }
                        IconButton(
                            onClick = {
                                if (redoStack.isNotEmpty()) {
                                    undoStack.add(strokes.toList())
                                    val next = redoStack.removeAt(redoStack.lastIndex)
                                    strokes.clear()
                                    strokes.addAll(next)
                                }
                            },
                            enabled = redoStack.isNotEmpty()
                        ) {
                            Icon(Icons.AutoMirrored.Filled.Redo, contentDescription = "Redo", tint = if (redoStack.isNotEmpty()) palette.heading else palette.muted.copy(alpha = 0.4f))
                        }
                        IconButton(
                            onClick = {
                                if (strokes.isNotEmpty()) {
                                    pushUndoSnapshot()
                                    strokes.clear()
                                }
                            },
                            enabled = strokes.isNotEmpty(),
                            modifier = Modifier.testTag("doodle_clear_button")
                        ) {
                            Icon(Icons.Filled.DeleteOutline, contentDescription = "Clear doodle", tint = if (strokes.isNotEmpty()) Color(0xFFD93B4E) else palette.muted.copy(alpha = 0.4f))
                        }
                    }
                }

                Spacer(Modifier.height(8.dp))

                // Brush sizes
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text("SIZE", style = MaterialTheme.typography.labelSmall, color = palette.secondary)
                    listOf(
                        0.018f to "Fine",
                        0.032f to "Soft",
                        0.052f to "Bold",
                        0.080f to "Chunky"
                    ).forEach { (norm, label) ->
                        val active = brushWidthNorm == norm
                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = if (active) palette.primary else palette.softFill,
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .clip(RoundedCornerShape(999.dp))
                                .clickable { brushWidthNorm = norm }
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size((norm * 180f).dp.coerceIn(5.dp, 15.dp))
                                        .clip(CircleShape)
                                        .background(if (active) palette.onPrimary else Color(brushColorHex))
                                        .border(0.8.dp, palette.border, CircleShape)
                                )
                                Spacer(Modifier.width(5.dp))
                                Text(label, style = MaterialTheme.typography.labelSmall, color = if (active) palette.onPrimary else palette.heading)
                            }
                        }
                    }
                }

                Spacer(Modifier.height(8.dp))

                // Color swatches + custom slider toggle
                Row(
                    modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    CustomCreatorCatalog.doodlePalette.forEach { hex ->
                        val active = (brushColorHex and 0xFFFFFFL) == (hex and 0xFFFFFFL)
                        Box(
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .size(if (active) 36.dp else 30.dp)
                                .clip(CircleShape)
                                .background(Color(hex))
                                .border(
                                    width = if (active) 3.dp else 1.5.dp,
                                    color = if (active) palette.accent else palette.border,
                                    shape = CircleShape
                                )
                                .clickable {
                                    brushColorHex = hex
                                    if (tool == DoodleTool.ERASER) tool = DoodleTool.BRUSH
                                }
                        )
                    }
                    Surface(
                        shape = CircleShape,
                        color = palette.softFill,
                        border = BorderStroke(1.5.dp, palette.border),
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .size(34.dp)
                            .clip(CircleShape)
                            .clickable { showColorSlider = !showColorSlider }
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(Icons.Filled.Palette, contentDescription = "Custom brush color", tint = palette.heading, modifier = Modifier.size(18.dp))
                        }
                    }
                }

                AnimatedVisibility(visible = showColorSlider) {
                    HslColorMixer(
                        colorHex = brushColorHex,
                        onColorChanged = {
                            brushColorHex = it
                            if (tool == DoodleTool.ERASER) tool = DoodleTool.BRUSH
                        },
                        modifier = Modifier.padding(top = 8.dp)
                    )
                }

                Spacer(Modifier.height(14.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    StickerButton(
                        text = "Cancel",
                        style = StickerButtonStyle.SECONDARY_WHITE,
                        height = 48.dp,
                        onClick = onDismiss,
                        modifier = Modifier.weight(1f)
                    )
                    StickerButton(
                        text = "Apply Doodle",
                        leadingIcon = Icons.Filled.Check,
                        style = StickerButtonStyle.EMBER_ORANGE,
                        height = 48.dp,
                        onClick = { onApply(strokes.toList(), doodleOnly) },
                        modifier = Modifier.weight(1.3f),
                        testTag = "doodle_done_button"
                    )
                }
            }
        }
    }
}

@Composable
private fun ToolIconPill(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    active: Boolean,
    onClick: () -> Unit
) {
    val palette = LocalLasticPalette.current
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = if (active) palette.primary else palette.softFill,
        border = BorderStroke(1.2.dp, if (active) palette.primary else palette.border),
        modifier = Modifier
            .minimumInteractiveComponentSize()
            .heightIn(min = 42.dp)
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClick = onClick)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(icon, contentDescription = label, tint = if (active) palette.onPrimary else palette.heading, modifier = Modifier.size(16.dp))
            Spacer(Modifier.width(4.dp))
            Text(label, style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.SemiBold, color = if (active) palette.onPrimary else palette.heading)
        }
    }
}
