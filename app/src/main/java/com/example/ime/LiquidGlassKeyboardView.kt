package com.example.ime

import android.annotation.SuppressLint
import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.PointF
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import android.util.AttributeSet
import android.util.TypedValue
import android.view.HapticFeedbackConstants
import android.view.MotionEvent
import android.view.SoundEffectConstants
import android.view.View
import androidx.core.content.res.ResourcesCompat
import com.example.R
import com.example.data.model.BackgroundType
import com.example.data.model.BanglaInputMode
import com.example.data.model.ClipboardEntity
import com.example.data.model.KeyShape
import com.example.data.model.KeyboardLanguage
import com.example.data.model.PresetThemes
import com.example.data.model.ThemeEntity
import com.example.data.prefs.TyporaSettings
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin

interface KeyboardActionListener {
    fun onCommitText(text: String)
    fun onCommitSuggestion(suggestion: String)
    fun onBackspace()
    fun onEnter()
    fun onSpace()
    fun onShiftToggle(isDoubleTap: Boolean)
    fun onLanguageSwitch()
    fun onCursorMove(deltaChars: Int)
    fun onSwipeDecoded(visitedKeys: List<Char>)
    fun onVoiceInputRequested()
    fun onOpenSettingsRequested()
    fun onOpenThemeStudioRequested()
    fun onCollapseRequested()
    fun onClipboardItemSelected(item: ClipboardEntity)
    fun onClipboardPinToggle(item: ClipboardEntity)
    fun onClipboardDelete(item: ClipboardEntity)
    fun onClipboardClearAll()
}

private data class KeyBox(
    val spec: KeySpec,
    val rect: RectF,
    val rowIndex: Int,
    val keyIndex: Int
)

private enum class PanelMode {
    KEYS,
    EMOJI,
    CLIPBOARD
}

private enum class ToolbarAction {
    EMOJI,
    CLIPBOARD,
    THEME,
    VOICE,
    LANGUAGE,
    COLLAPSE
}

private data class ToolbarButton(
    val action: ToolbarAction,
    val rect: RectF
)

private data class RippleEffect(
    val x: Float,
    val y: Float,
    val startMs: Long,
    val durationMs: Long = 260L
)

class LiquidGlassKeyboardView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null
) : View(context, attrs) {

    var listener: KeyboardActionListener? = null
    var previewOnly: Boolean = false

    private var theme: ThemeEntity = PresetThemes.all.first()
    private var settings: TyporaSettings = TyporaSettings()
    private var language: KeyboardLanguage = KeyboardLanguage.ENGLISH
    private var keyboardMode: KeyboardMode = KeyboardMode.ALPHA
    private var panelMode: PanelMode = PanelMode.KEYS
    private var isShifted: Boolean = false
    private var isCapsLock: Boolean = false
    private var enterLabel: String = "↵"
    private var isPasswordField: Boolean = false
    private var isVoiceListening: Boolean = false
    private var suggestions: List<String> = listOf("I", "The", "Thanks")
    private var clipboardItems: List<ClipboardEntity> = emptyList()

    // Cached layout geometry
    private var keyBoxes: List<KeyBox> = emptyList()
    private var toolbarButtons: List<ToolbarButton> = emptyList()
    private var suggestionRects: List<RectF> = emptyList()
    private var panelRect: RectF = RectF()
    private var emojiTabRects: List<RectF> = emptyList()
    private var emojiCellRects: List<Pair<String, RectF>> = emptyList()
    private var selectedEmojiCat: Int = 0
    private var emojiScrollY: Float = 0f
    private var emojiMaxScrollY: Float = 0f
    private var emojiGridTop: Float = 0f
    private var emojiGridBottom: Float = 0f
    private var emojiBackToKeysRect: RectF = RectF()
    private var emojiBackspaceRect: RectF = RectF()
    private var isEmojiScrolling: Boolean = false
    private var lastEmojiTouchY: Float = 0f
    private var clipboardRowRects: List<Triple<ClipboardEntity, RectF, Pair<RectF, RectF>>> = emptyList()
    private var clipboardClearRect: RectF = RectF()

    // Cached blurred background bitmap (rebuilt ONLY when theme/size changes!)
    private var cachedBgBitmap: Bitmap? = null
    private var cachedBgSignature: String = ""

    // Typefaces
    private val latinTypeface: Typeface = runCatching {
        ResourcesCompat.getFont(context, R.font.plus_jakarta_sans)
    }.getOrNull() ?: Typeface.DEFAULT

    private val banglaTypeface: Typeface = runCatching {
        ResourcesCompat.getFont(context, R.font.noto_sans_bengali)
    }.getOrNull() ?: latinTypeface

    // Paints (reused — zero allocation in onDraw!)
    private val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
    private val frostPaint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val shadowPaint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val glowPaint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val keyFillPaint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val keyGlossPaint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val keyBorderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE }
    private val textPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { textAlign = Paint.Align.CENTER }
    private val subTextPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { textAlign = Paint.Align.RIGHT }
    private val iconPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeCap = Paint.Cap.ROUND
        strokeJoin = Paint.Join.ROUND
    }
    private val ripplePaint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val swipePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeCap = Paint.Cap.ROUND
        strokeJoin = Paint.Join.ROUND
    }
    private val popupPaint = Paint(Paint.ANTI_ALIAS_FLAG)

    // Reusable paths/rects
    private val tempRect = RectF()
    private val tempPath = Path()
    private val swipePath = Path()

    // Touch & gesture state
    private val handler = Handler(Looper.getMainLooper())
    private var pressedKey: KeyBox? = null
    private var activePointerId: Int = MotionEvent.INVALID_POINTER_ID
    private var downX = 0f
    private var downY = 0f
    private var downTime = 0L
    private var lastShiftTapTime = 0L
    private var isLongPressPopup = false
    private var altPopupChars: List<String> = emptyList()
    private var altSelectedIndex = 0
    private var altPopupRect = RectF()
    private var isSpaceCursorDragging = false
    private var lastCursorStepX = 0f
    private var isSwiping = false
    private val swipePoints = mutableListOf<PointF>()
    private val swipeVisitedChars = mutableListOf<Char>()
    private val ripples = mutableListOf<RippleEffect>()
    private var isBackspaceHeld = false
    private var lastRenderedHeightPx = 0

    // Vibrator
    private val vibrator: Vibrator? by lazy {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            context.getSystemService(VibratorManager::class.java)?.defaultVibrator
        } else {
            @Suppress("DEPRECATION")
            context.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
        }
    }

    private val longPressRunnable = Runnable {
        val key = pressedKey ?: return@Runnable
        when {
            key.spec.type == KeyType.BACKSPACE -> {
                isBackspaceHeld = true
                handler.post(backspaceRepeatRunnable)
            }
            key.spec.alternates.isNotEmpty() -> {
                isLongPressPopup = true
                altPopupChars = key.spec.alternates
                altSelectedIndex = 0
                computeAltPopupRect(key)
                performKeyHaptic(strong = true)
                invalidate()
            }
        }
    }

    private val backspaceRepeatRunnable = object : Runnable {
        override fun run() {
            if (!isBackspaceHeld) return
            performKeyHaptic(strong = false)
            listener?.onBackspace()
            handler.postDelayed(this, 58L)
        }
    }

    private val animationFrameRunnable = object : Runnable {
        override fun run() {
            val now = System.currentTimeMillis()
            ripples.removeAll { now - it.startMs >= it.durationMs }
            if (ripples.isNotEmpty() || isVoiceListening) {
                invalidate()
                postOnAnimation(this)
            }
        }
    }

    init {
        isClickable = true
        isFocusable = false
        contentDescription = context.getString(R.string.cd_keyboard_preview)
    }

    fun applyTheme(newTheme: ThemeEntity) {
        if (theme != newTheme) {
            theme = newTheme
            cachedBgSignature = ""
            rebuildLayout()
            requestLayout()
            invalidate()
        }
    }

    fun applySettings(newSettings: TyporaSettings) {
        val layoutChanged = settings.numberRowEnabled != newSettings.numberRowEnabled ||
            settings.keyHeightScale != newSettings.keyHeightScale ||
            settings.keySpacingOverrideDp != newSettings.keySpacingOverrideDp ||
            settings.banglaMode != newSettings.banglaMode ||
            settings.keyFontScale != newSettings.keyFontScale
        settings = newSettings
        if (layoutChanged) {
            rebuildLayout()
            requestLayout()
        }
        invalidate()
    }

    fun setState(
        language: KeyboardLanguage = this.language,
        isShifted: Boolean = this.isShifted,
        isCapsLock: Boolean = this.isCapsLock,
        enterLabel: String = this.enterLabel,
        isPasswordField: Boolean = this.isPasswordField,
        suggestions: List<String> = this.suggestions,
        clipboardItems: List<ClipboardEntity> = this.clipboardItems,
        isVoiceListening: Boolean = this.isVoiceListening
    ) {
        val rebuild = this.language != language || this.isShifted != isShifted ||
            this.isCapsLock != isCapsLock || this.enterLabel != enterLabel
        this.language = language
        this.isShifted = isShifted
        this.isCapsLock = isCapsLock
        this.enterLabel = enterLabel
        this.isPasswordField = isPasswordField
        this.suggestions = suggestions
        this.clipboardItems = clipboardItems
        val voiceStarted = !this.isVoiceListening && isVoiceListening
        this.isVoiceListening = isVoiceListening
        if (rebuild) rebuildLayout()
        if (voiceStarted) postOnAnimation(animationFrameRunnable)
        invalidate()
    }

    fun resetToKeys() {
        if (panelMode != PanelMode.KEYS || keyboardMode != KeyboardMode.ALPHA) {
            panelMode = PanelMode.KEYS
            keyboardMode = KeyboardMode.ALPHA
            rebuildLayout()
            invalidate()
        }
    }

    private fun dp(v: Float): Float =
        TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_DIP, v, resources.displayMetrics)

    private fun sp(v: Float): Float =
        TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_SP, v, resources.displayMetrics)

    private fun toolbarHeightPx(): Float = dp(44f)

    override fun onMeasure(widthMeasureSpec: Int, heightMeasureSpec: Int) {
        val desiredWidth = MeasureSpec.getSize(widthMeasureSpec)
        val extraNumberRow = if (settings.numberRowEnabled && keyboardMode == KeyboardMode.ALPHA) 40f else 0f
        val bodyDp = (theme.keyboardHeightDp * settings.keyHeightScale + extraNumberRow).coerceIn(200f, 390f)
        val desiredHeight = (toolbarHeightPx() + dp(bodyDp) + dp(8f)).toInt()
        val heightMode = MeasureSpec.getMode(heightMeasureSpec)
        val heightSize = MeasureSpec.getSize(heightMeasureSpec)
        val finalH = when (heightMode) {
            MeasureSpec.EXACTLY -> heightSize
            MeasureSpec.AT_MOST -> min(desiredHeight, heightSize)
            else -> desiredHeight
        }
        setMeasuredDimension(desiredWidth, finalH)
    }

    override fun onSizeChanged(w: Int, h: Int, oldw: Int, oldh: Int) {
        super.onSizeChanged(w, h, oldw, oldh)
        lastRenderedHeightPx = h
        cachedBgSignature = ""
        rebuildLayout()
    }

    private fun rebuildLayout() {
        val w = width.toFloat()
        val h = height.toFloat()
        if (w <= 0f || h <= 0f) return

        val padH = dp(5f)
        val topStripH = toolbarHeightPx()

        // 1. Toolbar buttons & suggestion rects
        val leftIcons = listOf(ToolbarAction.EMOJI, ToolbarAction.CLIPBOARD, ToolbarAction.THEME, ToolbarAction.VOICE)
        val rightIcons = if (previewOnly) {
            listOf(ToolbarAction.LANGUAGE)
        } else {
            listOf(ToolbarAction.LANGUAGE, ToolbarAction.COLLAPSE)
        }
        val btnW = dp(38f)
        val tbList = mutableListOf<ToolbarButton>()
        var lx = padH
        for (action in leftIcons) {
            tbList.add(ToolbarButton(action, RectF(lx, dp(4f), lx + btnW, topStripH - dp(4f))))
            lx += btnW
        }
        var rx = w - padH
        for (action in rightIcons.reversed()) {
            val left = if (action == ToolbarAction.LANGUAGE) rx - dp(40f) else rx - btnW
            tbList.add(ToolbarButton(action, RectF(left, dp(4f), rx, topStripH - dp(4f))))
            rx = left
        }
        toolbarButtons = tbList

        val sugLeft = lx + dp(4f)
        val sugRight = rx - dp(4f)
        val sugW = max(0f, sugRight - sugLeft)
        val sRects = mutableListOf<RectF>()
        if (sugW > dp(80f)) {
            val slotW = sugW / 3f
            for (i in 0 until 3) {
                sRects.add(RectF(sugLeft + i * slotW, dp(6f), sugLeft + (i + 1) * slotW, topStripH - dp(6f)))
            }
        }
        suggestionRects = sRects

        // 2. Main panel area
        val bodyTop = topStripH + dp(2f)
        val bodyBottom = h - dp(8f)
        panelRect = RectF(padH, bodyTop, w - padH, bodyBottom)

        // 3. Key rects
        val rows = KeyboardLayouts.buildRows(
            language = language,
            banglaMode = settings.banglaMode,
            mode = keyboardMode,
            isShifted = isShifted,
            isCapsLock = isCapsLock,
            includeNumberRow = settings.numberRowEnabled,
            enterLabel = enterLabel
        )
        val spacing = dp(
            if (settings.keySpacingOverrideDp > 0f) settings.keySpacingOverrideDp else theme.keySpacingDp
        ).coerceIn(dp(2f), dp(10f))
        val totalRows = rows.size
        val rowH = (panelRect.height() - spacing * (totalRows - 1)) / totalRows.toFloat()

        val boxes = mutableListOf<KeyBox>()
        rows.forEachIndexed { rIdx, row ->
            val totalWeight = row.sumOf { it.weight.toDouble() }.toFloat()
            val sideInset = if (rIdx == 1 && row.size == 9) panelRect.width() * 0.048f else 0f
            val availW = panelRect.width() - sideInset * 2f - spacing * (row.size - 1)
            var x = panelRect.left + sideInset
            val y = panelRect.top + rIdx * (rowH + spacing)
            row.forEachIndexed { kIdx, spec ->
                val kw = availW * (spec.weight / totalWeight)
                boxes.add(KeyBox(spec, RectF(x, y, x + kw, y + rowH), rIdx, kIdx))
                x += kw + spacing
            }
        }
        keyBoxes = boxes

        // 4. Emoji panel geometry (ALL emojis, vertically scrollable!)
        val cats = KeyboardLayouts.emojiCategories
        val tabH = dp(34f)
        val bottomBarH = dp(36f)
        val tabW = panelRect.width() / cats.size
        emojiTabRects = cats.indices.map { i ->
            RectF(panelRect.left + i * tabW, panelRect.top, panelRect.left + (i + 1) * tabW, panelRect.top + tabH)
        }
        emojiGridTop = panelRect.top + tabH + dp(4f)
        emojiGridBottom = panelRect.bottom - bottomBarH - dp(2f)
        val emojis = cats[selectedEmojiCat.coerceIn(cats.indices)].emojis
        val cols = 8
        val cellW = (panelRect.width() - dp(6f)) / cols
        val cellH = dp(40f)
        val emojiTotalRows = (emojis.size + cols - 1) / cols
        val totalContentH = emojiTotalRows * cellH
        val visibleH = max(0f, emojiGridBottom - emojiGridTop)
        emojiMaxScrollY = max(0f, totalContentH - visibleH)
        emojiScrollY = emojiScrollY.coerceIn(0f, emojiMaxScrollY)
        val eCells = mutableListOf<Pair<String, RectF>>()
        emojis.forEachIndexed { idx, emoji ->
            val c = idx % cols
            val r = idx / cols
            val cx = panelRect.left + dp(2f) + c * cellW
            val cy = emojiGridTop + r * cellH
            eCells.add(emoji to RectF(cx, cy, cx + cellW, cy + cellH))
        }
        emojiCellRects = eCells
        val barTop = panelRect.bottom - bottomBarH
        emojiBackToKeysRect = RectF(panelRect.left + dp(4f), barTop + dp(3f), panelRect.left + dp(68f), panelRect.bottom - dp(2f))
        emojiBackspaceRect = RectF(panelRect.right - dp(64f), barTop + dp(3f), panelRect.right - dp(4f), panelRect.bottom - dp(2f))

        // 5. Clipboard geometry
        clipboardClearRect = RectF(panelRect.right - dp(76f), panelRect.top, panelRect.right, panelRect.top + dp(32f))
        val cRows = mutableListOf<Triple<ClipboardEntity, RectF, Pair<RectF, RectF>>>()
        val itemH = dp(42f)
        var cy = panelRect.top + dp(36f)
        for (item in clipboardItems) {
            if (cy + itemH > panelRect.bottom) break
            val rowRect = RectF(panelRect.left + dp(2f), cy, panelRect.right - dp(2f), cy + itemH - dp(4f))
            val delRect = RectF(rowRect.right - dp(38f), rowRect.top, rowRect.right, rowRect.bottom)
            val pinRect = RectF(delRect.left - dp(38f), rowRect.top, delRect.left, rowRect.bottom)
            cRows.add(Triple(item, rowRect, pinRect to delRect))
            cy += itemH
        }
        clipboardRowRects = cRows
    }

    private fun ensureBackgroundCache() {
        val w = width
        val h = height
        if (w <= 0 || h <= 0) return
        val sig = "${w}x${h}_${theme.id}_${theme.backgroundType}_${theme.backgroundImageKey}_${theme.blurIntensity}_${theme.backgroundBrightness}_${theme.updatedAt}"
        if (cachedBgSignature == sig && cachedBgBitmap != null) return
        cachedBgSignature = sig

        if (theme.bgType != BackgroundType.IMAGE || theme.backgroundImageKey.isNullOrBlank()) {
            cachedBgBitmap?.recycle()
            cachedBgBitmap = null
            return
        }

        val rawBitmap = loadThemeBitmap(theme.backgroundImageKey)
        if (rawBitmap != null) {
            cachedBgBitmap?.recycle()
            cachedBgBitmap = BlurUtils.createBlurredScaledBitmap(
                source = rawBitmap,
                targetWidth = w,
                targetHeight = h,
                blurIntensity = theme.blurIntensity,
                brightness = theme.backgroundBrightness
            )
            rawBitmap.recycle()
        } else {
            cachedBgBitmap = null
        }
    }

    private fun loadThemeBitmap(key: String?): Bitmap? {
        if (key.isNullOrBlank()) return null
        return runCatching {
            when {
                key.startsWith("drawable:") -> {
                    val resName = key.removePrefix("drawable:")
                    val resId = context.resources.getIdentifier(resName, "drawable", context.packageName)
                    if (resId != 0) BitmapFactory.decodeResource(context.resources, resId) else null
                }
                key.startsWith("file:") -> {
                    val path = key.removePrefix("file:")
                    BitmapFactory.decodeFile(path)
                }
                else -> null
            }
        }.getOrNull()
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        val w = width.toFloat()
        val h = height.toFloat()
        if (w <= 0f || h <= 0f) return

        val dark = theme.isDarkTheme()

        // 1. Background (cached blur bitmap / gradient / solid / transparent)
        drawBackground(canvas, w, h, dark)

        // 2. Top Toolbar & Suggestions Strip
        drawToolbar(canvas, dark)

        // 3. Body panel
        when (panelMode) {
            PanelMode.KEYS -> drawKeys(canvas, dark)
            PanelMode.EMOJI -> drawEmojiPanel(canvas, dark)
            PanelMode.CLIPBOARD -> drawClipboardPanel(canvas, dark)
        }

        // 4. Swipe typing luminous ribbon trail
        if (isSwiping && swipePoints.size > 1) {
            drawSwipeTrail(canvas)
        }

        // 5. Key ripples
        drawRipples(canvas, dark)

        // 6. Floating pressed key popup or long-press alternates strip
        val pressed = pressedKey
        if (pressed != null && panelMode == PanelMode.KEYS && !isSpaceCursorDragging && !isSwiping) {
            if (isLongPressPopup && altPopupChars.isNotEmpty()) {
                drawAltPopup(canvas, dark)
            } else if (pressed.spec.type == KeyType.CHAR || pressed.spec.type == KeyType.COMMA || pressed.spec.type == KeyType.PERIOD) {
                drawKeyPreviewPopup(canvas, pressed, dark)
            }
        }
    }

    private fun drawBackground(canvas: Canvas, w: Float, h: Float, dark: Boolean) {
        val alphaInt = (theme.backgroundOpacity.coerceIn(0f, 1f) * 255).toInt()
        when (theme.bgType) {
            BackgroundType.IMAGE -> {
                ensureBackgroundCache()
                val bmp = cachedBgBitmap
                if (bmp != null) {
                    bgPaint.alpha = alphaInt
                    canvas.drawBitmap(bmp, 0f, 0f, bgPaint)
                } else {
                    drawGradientBg(canvas, w, h, alphaInt)
                }
            }
            BackgroundType.GRADIENT -> drawGradientBg(canvas, w, h, alphaInt)
            BackgroundType.SOLID -> {
                bgPaint.shader = null
                bgPaint.color = withAlpha(theme.backgroundColorHex.toInt(), alphaInt)
                canvas.drawRect(0f, 0f, w, h, bgPaint)
            }
            BackgroundType.TRANSPARENT -> {
                val tint = if (dark) Color.argb((alphaInt * 0.45f).toInt(), 18, 22, 34)
                else Color.argb((alphaInt * 0.45f).toInt(), 238, 244, 255)
                bgPaint.shader = null
                bgPaint.color = tint
                canvas.drawRect(0f, 0f, w, h, bgPaint)
            }
        }

        // Frosted liquid glass atmospheric overlay veil
        val frostAlpha = (theme.frostedIntensity * if (dark) 48f else 72f).toInt().coerceIn(0, 110)
        frostPaint.shader = LinearGradient(
            0f, 0f, 0f, h,
            if (dark) Color.argb(frostAlpha, 180, 200, 255) else Color.argb(frostAlpha, 255, 255, 255),
            if (dark) Color.argb(frostAlpha / 3, 20, 26, 42) else Color.argb(frostAlpha / 4, 215, 228, 248),
            Shader.TileMode.CLAMP
        )
        canvas.drawRect(0f, 0f, w, h, frostPaint)

        // Subtle refractive top edge highlight
        keyBorderPaint.strokeWidth = dp(1f)
        keyBorderPaint.color = if (dark) Color.argb(90, 255, 255, 255) else Color.argb(190, 255, 255, 255)
        canvas.drawLine(0f, dp(0.5f), w, dp(0.5f), keyBorderPaint)
    }

    private fun drawGradientBg(canvas: Canvas, w: Float, h: Float, alphaInt: Int) {
        val rad = Math.toRadians(theme.gradientAngleDeg.toDouble())
        val dx = (cos(rad) * w * 0.5).toFloat()
        val dy = (sin(rad) * h * 0.5).toFloat()
        bgPaint.shader = LinearGradient(
            w * 0.5f - dx, h * 0.5f - dy,
            w * 0.5f + dx, h * 0.5f + dy,
            withAlpha(theme.gradientStartHex.toInt(), alphaInt),
            withAlpha(theme.gradientEndHex.toInt(), alphaInt),
            Shader.TileMode.CLAMP
        )
        canvas.drawRect(0f, 0f, w, h, bgPaint)
        bgPaint.shader = null
    }

    private fun drawToolbar(canvas: Canvas, dark: Boolean) {
        val fgColor = if (isVoiceListening) theme.accentKeyColorHex.toInt() else theme.keyTextColorHex.toInt()
        val chipBg = if (dark) Color.argb(46, 255, 255, 255) else Color.argb(115, 255, 255, 255)
        val activeBg = withAlpha(theme.accentKeyColorHex.toInt(), 58)

        // Toolbar divider line
        keyBorderPaint.strokeWidth = dp(0.75f)
        keyBorderPaint.color = if (dark) Color.argb(38, 255, 255, 255) else Color.argb(65, 255, 255, 255)
        canvas.drawLine(dp(12f), toolbarHeightPx() - dp(1f), width - dp(12f), toolbarHeightPx() - dp(1f), keyBorderPaint)

        for (btn in toolbarButtons) {
            val isActive = (btn.action == ToolbarAction.EMOJI && panelMode == PanelMode.EMOJI) ||
                (btn.action == ToolbarAction.CLIPBOARD && panelMode == PanelMode.CLIPBOARD) ||
                (btn.action == ToolbarAction.VOICE && isVoiceListening)
            if (isActive) {
                keyFillPaint.shader = null
                keyFillPaint.color = activeBg
                tempRect.set(btn.rect)
                tempRect.inset(dp(3f), dp(3f))
                canvas.drawRoundRect(tempRect, dp(10f), dp(10f), keyFillPaint)
            }
            val cx = btn.rect.centerX()
            val cy = btn.rect.centerY()
            iconPaint.color = if (isActive) theme.accentKeyColorHex.toInt() else withAlpha(fgColor, 215)
            iconPaint.strokeWidth = dp(1.8f)

            when (btn.action) {
                ToolbarAction.EMOJI -> {
                    canvas.drawCircle(cx, cy, dp(8.5f), iconPaint)
                    iconPaint.style = Paint.Style.FILL
                    canvas.drawCircle(cx - dp(3f), cy - dp(2f), dp(1.2f), iconPaint)
                    canvas.drawCircle(cx + dp(3f), cy - dp(2f), dp(1.2f), iconPaint)
                    iconPaint.style = Paint.Style.STROKE
                    tempRect.set(cx - dp(4f), cy - dp(1f), cx + dp(4f), cy + dp(4.5f))
                    canvas.drawArc(tempRect, 15f, 150f, false, iconPaint)
                }
                ToolbarAction.CLIPBOARD -> {
                    tempRect.set(cx - dp(6.5f), cy - dp(7f), cx + dp(6.5f), cy + dp(8.5f))
                    canvas.drawRoundRect(tempRect, dp(2.2f), dp(2.2f), iconPaint)
                    tempRect.set(cx - dp(3.5f), cy - dp(9f), cx + dp(3.5f), cy - dp(5f))
                    canvas.drawRoundRect(tempRect, dp(1.5f), dp(1.5f), iconPaint)
                }
                ToolbarAction.THEME -> {
                    canvas.drawCircle(cx, cy, dp(8f), iconPaint)
                    iconPaint.style = Paint.Style.FILL
                    canvas.drawCircle(cx - dp(3f), cy - dp(2.5f), dp(1.5f), iconPaint)
                    canvas.drawCircle(cx + dp(3f), cy - dp(2.5f), dp(1.5f), iconPaint)
                    canvas.drawCircle(cx - dp(2f), cy + dp(3.2f), dp(1.5f), iconPaint)
                    iconPaint.style = Paint.Style.STROKE
                }
                ToolbarAction.VOICE -> {
                    val pulse = if (isVoiceListening) (1f + 0.25f * sin(System.currentTimeMillis() / 120.0).toFloat()) else 1f
                    if (isVoiceListening) {
                        ripplePaint.color = withAlpha(theme.accentKeyColorHex.toInt(), 65)
                        canvas.drawCircle(cx, cy, dp(12f) * pulse, ripplePaint)
                    }
                    tempRect.set(cx - dp(3.2f), cy - dp(8.2f), cx + dp(3.2f), cy + dp(1.5f))
                    canvas.drawRoundRect(tempRect, dp(3.2f), dp(3.2f), iconPaint)
                    tempRect.set(cx - dp(6.2f), cy - dp(3f), cx + dp(6.2f), cy + dp(5f))
                    canvas.drawArc(tempRect, 0f, 180f, false, iconPaint)
                    canvas.drawLine(cx, cy + dp(5f), cx, cy + dp(8.8f), iconPaint)
                }
                ToolbarAction.LANGUAGE -> {
                    keyFillPaint.shader = null
                    keyFillPaint.color = chipBg
                    tempRect.set(btn.rect)
                    tempRect.inset(dp(2f), dp(5f))
                    canvas.drawRoundRect(tempRect, dp(8f), dp(8f), keyFillPaint)
                    textPaint.typeface = if (language == KeyboardLanguage.BANGLA) banglaTypeface else latinTypeface
                    textPaint.textSize = sp(11.5f)
                    textPaint.color = withAlpha(fgColor, 240)
                    val baseline = cy - (textPaint.descent() + textPaint.ascent()) / 2f
                    val langTag = if (language == KeyboardLanguage.BANGLA) settings.banglaMode.shortTag else language.shortLabel
                    canvas.drawText(langTag, cx, baseline, textPaint)
                }
                ToolbarAction.COLLAPSE -> {
                    tempPath.reset()
                    tempPath.moveTo(cx - dp(6f), cy - dp(2.5f))
                    tempPath.lineTo(cx, cy + dp(3.5f))
                    tempPath.lineTo(cx + dp(6f), cy - dp(2.5f))
                    canvas.drawPath(tempPath, iconPaint)
                }
            }
        }

        // Suggestion pills (hidden on password fields for privacy!)
        if (isPasswordField) {
            if (suggestionRects.isNotEmpty()) {
                val cx = (suggestionRects.first().left + suggestionRects.last().right) / 2f
                val cy = toolbarHeightPx() / 2f
                textPaint.typeface = latinTypeface
                textPaint.textSize = sp(11.5f)
                textPaint.color = withAlpha(fgColor, 150)
                val baseline = cy - (textPaint.descent() + textPaint.ascent()) / 2f
                canvas.drawText("🔒 Protected field", cx, baseline, textPaint)
            }
            return
        }

        if (settings.suggestionsEnabled && panelMode == PanelMode.KEYS) {
            val activeList = suggestions.take(3)
            activeList.forEachIndexed { idx, word ->
                val rect = suggestionRects.getOrNull(idx) ?: return@forEachIndexed
                if (idx == 0) {
                    keyFillPaint.shader = null
                    keyFillPaint.color = if (dark) Color.argb(40, 255, 255, 255) else Color.argb(115, 255, 255, 255)
                    tempRect.set(rect)
                    tempRect.inset(dp(2f), dp(2f))
                    canvas.drawRoundRect(tempRect, dp(10f), dp(10f), keyFillPaint)
                }
                textPaint.typeface = if (word.any { it in '\u0980'..'\u09FF' }) banglaTypeface else latinTypeface
                textPaint.textSize = sp(12.5f)
                textPaint.color = if (idx == 0) theme.accentKeyColorHex.toInt() else withAlpha(fgColor, 225)
                val label = if (word.length > 13) word.take(12) + "…" else word
                val baseline = rect.centerY() - (textPaint.descent() + textPaint.ascent()) / 2f
                canvas.drawText(label, rect.centerX(), baseline, textPaint)
            }
        }
    }

    private fun drawKeys(canvas: Canvas, dark: Boolean) {
        val baseKeyAlpha = ((1f - theme.keyTransparency.coerceIn(0f, 0.94f)) * 255).toInt().coerceIn(18, 250)
        val borderBaseAlpha = (70 + theme.borderGlow * 155).toInt().coerceIn(40, 240)
        val shadowAlpha = (theme.keyShadowIntensity * 95f).toInt().coerceIn(0, 120)

        for (kb in keyBoxes) {
            val pressed = kb == pressedKey && !isLongPressPopup && !isSwiping
            val scale = if (pressed) 0.93f else 1.0f
            val r = keyCornerRadiusPx(kb.rect)

            canvas.save()
            if (pressed) {
                canvas.scale(scale, scale, kb.rect.centerX(), kb.rect.centerY())
            }

            // Determine key color role
            val isEnter = kb.spec.type == KeyType.ENTER
            val isSpecial = kb.spec.type in listOf(
                KeyType.SHIFT, KeyType.BACKSPACE, KeyType.MODE_SWITCH, KeyType.LANG_SWITCH,
                KeyType.EMOJI, KeyType.COMMA, KeyType.PERIOD
            )
            val isShiftActive = kb.spec.type == KeyType.SHIFT && (isShifted || isCapsLock)

            val rawFill = when {
                isEnter || isShiftActive -> theme.accentKeyColorHex.toInt()
                isSpecial -> theme.specialKeyColorHex.toInt()
                else -> theme.keyColorHex.toInt()
            }
            val effectiveAlpha = when {
                isEnter || isShiftActive -> max(baseKeyAlpha, 210)
                else -> baseKeyAlpha
            }

            // Soft drop shadow
            if (shadowAlpha > 0) {
                tempRect.set(kb.rect)
                tempRect.offset(0f, dp(if (pressed) 1f else 2.2f))
                shadowPaint.color = Color.argb(if (pressed) shadowAlpha / 2 else shadowAlpha, 6, 12, 28)
                canvas.drawRoundRect(tempRect, r, r, shadowPaint)
            }

            // Outer border glow (great for Neon Cyber & Crystal Blue)
            if (theme.borderGlow > 0.55f && (isEnter || isShiftActive || dark)) {
                glowPaint.color = withAlpha(
                    if (isEnter) theme.accentKeyColorHex.toInt() else theme.keyBorderColorHex.toInt(),
                    ((theme.borderGlow - 0.5f) * 90f).toInt().coerceIn(0, 60)
                )
                tempRect.set(kb.rect)
                tempRect.inset(-dp(1.2f), -dp(1.2f))
                canvas.drawRoundRect(tempRect, r + dp(1f), r + dp(1f), glowPaint)
            }

            // Main frosted glass key surface with subtle vertical convexity
            val topColor = if (pressed) brightenColor(rawFill, 1.12f) else brightenColor(rawFill, 1.07f)
            val bottomColor = if (pressed) rawFill else brightenColor(rawFill, 0.94f)
            keyFillPaint.shader = LinearGradient(
                0f, kb.rect.top, 0f, kb.rect.bottom,
                withAlpha(topColor, min(255, effectiveAlpha + 18)),
                withAlpha(bottomColor, effectiveAlpha),
                Shader.TileMode.CLAMP
            )
            canvas.drawRoundRect(kb.rect, r, r, keyFillPaint)
            keyFillPaint.shader = null

            // Liquid glass top specular sheen
            tempRect.set(
                kb.rect.left + dp(2.5f),
                kb.rect.top + dp(1.5f),
                kb.rect.right - dp(2.5f),
                kb.rect.top + kb.rect.height() * 0.48f
            )
            val glossAlpha = (if (dark) 44f else 108f) * (0.4f + theme.frostedIntensity * 0.6f)
            keyGlossPaint.shader = LinearGradient(
                0f, tempRect.top, 0f, tempRect.bottom,
                Color.argb(glossAlpha.toInt().coerceIn(0, 145), 255, 255, 255),
                Color.argb(0, 255, 255, 255),
                Shader.TileMode.CLAMP
            )
            canvas.drawRoundRect(tempRect, max(dp(2f), r - dp(2f)), max(dp(2f), r - dp(2f)), keyGlossPaint)
            keyGlossPaint.shader = null

            // Crisp thin refractive glass rim border
            keyBorderPaint.strokeWidth = dp(if (isEnter) 1.1f else 0.9f)
            keyBorderPaint.color = withAlpha(
                if (isEnter) Color.WHITE else theme.keyBorderColorHex.toInt(),
                if (pressed) 245 else borderBaseAlpha
            )
            canvas.drawRoundRect(kb.rect, r, r, keyBorderPaint)

            // Key glyph / icon
            val textColor = when {
                isEnter || isShiftActive -> contrastTextFor(theme.accentKeyColorHex.toInt())
                isSpecial -> theme.specialKeyTextColorHex.toInt()
                else -> theme.keyTextColorHex.toInt()
            }
            drawKeyContent(canvas, kb, textColor)
            canvas.restore()
        }
    }

    private fun drawKeyContent(canvas: Canvas, kb: KeyBox, textColor: Int) {
        val cx = kb.rect.centerX()
        val cy = kb.rect.centerY()
        val spec = kb.spec

        when (spec.type) {
            KeyType.SHIFT -> {
                iconPaint.color = textColor
                iconPaint.strokeWidth = dp(1.8f)
                iconPaint.style = if (isCapsLock || isShifted) Paint.Style.FILL_AND_STROKE else Paint.Style.STROKE
                tempPath.reset()
                tempPath.moveTo(cx, cy - dp(8f))
                tempPath.lineTo(cx + dp(8f), cy + dp(0.5f))
                tempPath.lineTo(cx + dp(3.5f), cy + dp(0.5f))
                tempPath.lineTo(cx + dp(3.5f), cy + dp(6.5f))
                tempPath.lineTo(cx - dp(3.5f), cy + dp(6.5f))
                tempPath.lineTo(cx - dp(3.5f), cy + dp(0.5f))
                tempPath.lineTo(cx - dp(8f), cy + dp(0.5f))
                tempPath.close()
                canvas.drawPath(tempPath, iconPaint)
                iconPaint.style = Paint.Style.STROKE
                if (isCapsLock) {
                    canvas.drawLine(cx - dp(4.5f), cy + dp(9.5f), cx + dp(4.5f), cy + dp(9.5f), iconPaint)
                }
            }
            KeyType.BACKSPACE -> {
                iconPaint.color = textColor
                iconPaint.strokeWidth = dp(1.8f)
                tempPath.reset()
                tempPath.moveTo(cx - dp(9f), cy)
                tempPath.lineTo(cx - dp(4f), cy - dp(6f))
                tempPath.lineTo(cx + dp(8.5f), cy - dp(6f))
                tempPath.lineTo(cx + dp(8.5f), cy + dp(6f))
                tempPath.lineTo(cx - dp(4f), cy + dp(6f))
                tempPath.close()
                canvas.drawPath(tempPath, iconPaint)
                canvas.drawLine(cx - dp(0.5f), cy - dp(2.8f), cx + dp(4.8f), cy + dp(2.8f), iconPaint)
                canvas.drawLine(cx + dp(4.8f), cy - dp(2.8f), cx - dp(0.5f), cy + dp(2.8f), iconPaint)
            }
            KeyType.SPACE -> {
                textPaint.typeface = if (language == KeyboardLanguage.BANGLA) banglaTypeface else latinTypeface
                textPaint.textSize = sp(11.5f * settings.keyFontScale)
                textPaint.color = withAlpha(textColor, if (isSpaceCursorDragging) 255 else 175)
                val label = if (isSpaceCursorDragging) "◀  Trackpad  ▶" else spec.label
                val baseline = cy - (textPaint.descent() + textPaint.ascent()) / 2f
                canvas.drawText(label, cx, baseline, textPaint)
            }
            else -> {
                val isBanglaChar = spec.label.any { it in '\u0980'..'\u09FF' }
                textPaint.typeface = if (isBanglaChar) banglaTypeface else latinTypeface
                val baseSp = when {
                    spec.type == KeyType.MODE_SWITCH || spec.type == KeyType.LANG_SWITCH -> 12.5f
                    spec.type == KeyType.ENTER -> if (spec.label.length > 2) 12.5f else 18f
                    spec.label.length > 1 -> 14f
                    else -> 20.5f
                }
                textPaint.textSize = sp(baseSp * settings.keyFontScale)
                textPaint.color = textColor
                val baseline = cy - (textPaint.descent() + textPaint.ascent()) / 2f
                canvas.drawText(spec.label, cx, baseline, textPaint)

                if (!spec.hint.isNullOrEmpty() && kb.rect.width() >= dp(26f)) {
                    subTextPaint.typeface = if (spec.hint.any { it in '\u0980'..'\u09FF' }) banglaTypeface else latinTypeface
                    subTextPaint.textSize = sp(8.5f)
                    subTextPaint.color = withAlpha(textColor, 125)
                    canvas.drawText(spec.hint, kb.rect.right - dp(4f), kb.rect.top + dp(10.5f), subTextPaint)
                }
            }
        }
    }

    private fun drawEmojiPanel(canvas: Canvas, dark: Boolean) {
        val cats = KeyboardLayouts.emojiCategories
        val fg = theme.keyTextColorHex.toInt()
        // Category tabs
        cats.forEachIndexed { idx, cat ->
            val rect = emojiTabRects.getOrNull(idx) ?: return@forEachIndexed
            if (idx == selectedEmojiCat) {
                keyFillPaint.shader = null
                keyFillPaint.color = withAlpha(theme.accentKeyColorHex.toInt(), 70)
                tempRect.set(rect)
                tempRect.inset(dp(2f), dp(3f))
                canvas.drawRoundRect(tempRect, dp(10f), dp(10f), keyFillPaint)
            }
            textPaint.typeface = Typeface.DEFAULT
            textPaint.textAlign = Paint.Align.CENTER
            textPaint.textSize = sp(15f)
            val baseline = rect.centerY() - (textPaint.descent() + textPaint.ascent()) / 2f
            canvas.drawText(cat.icon, rect.centerX(), baseline, textPaint)
        }

        // Scrollable clipped emoji grid
        canvas.save()
        canvas.clipRect(panelRect.left, emojiGridTop, panelRect.right, emojiGridBottom)
        textPaint.typeface = Typeface.DEFAULT
        textPaint.textAlign = Paint.Align.CENTER
        textPaint.textSize = sp(22f)
        for ((emoji, rect) in emojiCellRects) {
            val drawTop = rect.top - emojiScrollY
            val drawBottom = rect.bottom - emojiScrollY
            if (drawBottom < emojiGridTop || drawTop > emojiGridBottom) continue
            val centerY = (drawTop + drawBottom) / 2f
            val baseline = centerY - (textPaint.descent() + textPaint.ascent()) / 2f
            canvas.drawText(emoji, rect.centerX(), baseline, textPaint)
        }
        // Subtle frosted scroll thumb on right edge
        if (emojiMaxScrollY > 1f) {
            val trackH = emojiGridBottom - emojiGridTop
            val visibleRatio = (trackH / (trackH + emojiMaxScrollY)).coerceIn(0.14f, 0.9f)
            val thumbH = trackH * visibleRatio
            val scrollRatio = (emojiScrollY / emojiMaxScrollY).coerceIn(0f, 1f)
            val thumbTop = emojiGridTop + (trackH - thumbH) * scrollRatio
            keyFillPaint.shader = null
            keyFillPaint.color = if (dark) Color.argb(115, 255, 255, 255) else Color.argb(115, 20, 35, 65)
            tempRect.set(panelRect.right - dp(4.5f), thumbTop, panelRect.right - dp(1.5f), thumbTop + thumbH)
            canvas.drawRoundRect(tempRect, dp(2f), dp(2f), keyFillPaint)
        }
        canvas.restore()

        // Bottom quick bar: ABC return | Category count | Backspace
        val pillBg = if (dark) Color.argb(56, 255, 255, 255) else Color.argb(150, 255, 255, 255)
        keyFillPaint.shader = null
        keyFillPaint.color = pillBg
        canvas.drawRoundRect(emojiBackToKeysRect, dp(10f), dp(10f), keyFillPaint)
        canvas.drawRoundRect(emojiBackspaceRect, dp(10f), dp(10f), keyFillPaint)

        val isBnLabel = language == KeyboardLanguage.BANGLA
        textPaint.textAlign = Paint.Align.CENTER
        textPaint.textSize = sp(12f)
        textPaint.color = withAlpha(fg, 235)
        textPaint.typeface = if (isBnLabel) banglaTypeface else latinTypeface
        val backBase = emojiBackToKeysRect.centerY() - (textPaint.descent() + textPaint.ascent()) / 2f
        canvas.drawText(if (isBnLabel) "অভ্র" else "ABC", emojiBackToKeysRect.centerX(), backBase, textPaint)
        textPaint.typeface = latinTypeface
        canvas.drawText("⌫", emojiBackspaceRect.centerX(), backBase, textPaint)

        val activeCat = cats[selectedEmojiCat.coerceIn(cats.indices)]
        textPaint.textSize = sp(11f)
        textPaint.color = withAlpha(fg, 165)
        canvas.drawText("${activeCat.label} • ${activeCat.emojis.size} emojis", panelRect.centerX(), backBase, textPaint)
    }

    private fun drawClipboardPanel(canvas: Canvas, dark: Boolean) {
        val fg = theme.keyTextColorHex.toInt()
        textPaint.typeface = latinTypeface
        textPaint.textAlign = Paint.Align.LEFT
        textPaint.textSize = sp(12.5f)
        textPaint.color = withAlpha(fg, 220)
        canvas.drawText("Clipboard History", panelRect.left + dp(8f), panelRect.top + dp(20f), textPaint)

        if (clipboardItems.isNotEmpty() && !isPasswordField) {
            keyFillPaint.shader = null
            keyFillPaint.color = if (dark) Color.argb(46, 255, 255, 255) else Color.argb(120, 255, 255, 255)
            canvas.drawRoundRect(clipboardClearRect, dp(8f), dp(8f), keyFillPaint)
            textPaint.textAlign = Paint.Align.CENTER
            textPaint.textSize = sp(11f)
            textPaint.color = theme.accentKeyColorHex.toInt()
            canvas.drawText("Clear", clipboardClearRect.centerX(), clipboardClearRect.centerY() + dp(4f), textPaint)
        }

        if (isPasswordField) {
            textPaint.textAlign = Paint.Align.CENTER
            textPaint.textSize = sp(13f)
            textPaint.color = withAlpha(fg, 170)
            canvas.drawText("🔒 Clipboard paused in password fields", panelRect.centerX(), panelRect.centerY(), textPaint)
            textPaint.textAlign = Paint.Align.CENTER
            return
        }

        if (clipboardItems.isEmpty()) {
            textPaint.textAlign = Paint.Align.CENTER
            textPaint.textSize = sp(13f)
            textPaint.color = withAlpha(fg, 165)
            canvas.drawText("Copied text appears here privately", panelRect.centerX(), panelRect.centerY(), textPaint)
            return
        }

        val cardAlpha = ((1f - theme.keyTransparency) * 210).toInt().coerceIn(50, 225)
        for ((item, rowRect, actions) in clipboardRowRects) {
            val (pinRect, delRect) = actions
            keyFillPaint.shader = null
            keyFillPaint.color = withAlpha(theme.keyColorHex.toInt(), cardAlpha)
            canvas.drawRoundRect(rowRect, dp(10f), dp(10f), keyFillPaint)
            keyBorderPaint.strokeWidth = dp(0.8f)
            keyBorderPaint.color = withAlpha(theme.keyBorderColorHex.toInt(), 110)
            canvas.drawRoundRect(rowRect, dp(10f), dp(10f), keyBorderPaint)

            textPaint.textAlign = Paint.Align.LEFT
            textPaint.textSize = sp(12.5f)
            textPaint.color = fg
            val singleLine = item.content.replace('\n', ' ')
            val clipped = if (singleLine.length > 34) singleLine.take(33) + "…" else singleLine
            val baseline = rowRect.centerY() - (textPaint.descent() + textPaint.ascent()) / 2f
            canvas.drawText(clipped, rowRect.left + dp(12f), baseline, textPaint)

            textPaint.textAlign = Paint.Align.CENTER
            textPaint.textSize = sp(13f)
            textPaint.color = if (item.isPinned) theme.accentKeyColorHex.toInt() else withAlpha(fg, 150)
            canvas.drawText("📌", pinRect.centerX(), baseline, textPaint)
            textPaint.color = withAlpha(fg, 180)
            canvas.drawText("✕", delRect.centerX(), baseline, textPaint)
        }
        textPaint.textAlign = Paint.Align.CENTER
    }

    private fun drawSwipeTrail(canvas: Canvas) {
        swipePath.reset()
        swipePoints.forEachIndexed { idx, pt ->
            if (idx == 0) swipePath.moveTo(pt.x, pt.y) else swipePath.lineTo(pt.x, pt.y)
        }
        swipePaint.strokeWidth = dp(10f)
        swipePaint.color = withAlpha(theme.accentKeyColorHex.toInt(), 68)
        canvas.drawPath(swipePath, swipePaint)
        swipePaint.strokeWidth = dp(4f)
        swipePaint.color = withAlpha(Color.WHITE, 215)
        canvas.drawPath(swipePath, swipePaint)
    }

    private fun drawRipples(canvas: Canvas, dark: Boolean) {
        val now = System.currentTimeMillis()
        for (rip in ripples) {
            val t = ((now - rip.startMs).toFloat() / rip.durationMs).coerceIn(0f, 1f)
            val radius = dp(10f) + dp(30f) * t
            val alpha = ((1f - t) * (if (dark) 95f else 115f)).toInt()
            ripplePaint.color = withAlpha(if (dark) theme.accentKeyColorHex.toInt() else Color.WHITE, alpha)
            canvas.drawCircle(rip.x, rip.y, radius, ripplePaint)
        }
    }

    private fun drawKeyPreviewPopup(canvas: Canvas, kb: KeyBox, dark: Boolean) {
        val pw = max(kb.rect.width() * 1.28f, dp(44f))
        val ph = dp(52f)
        val left = (kb.rect.centerX() - pw / 2f).coerceIn(dp(4f), width - pw - dp(4f))
        val top = (kb.rect.top - ph - dp(6f)).coerceAtLeast(dp(2f))
        tempRect.set(left, top, left + pw, top + ph)

        shadowPaint.color = Color.argb(65, 10, 16, 30)
        canvas.drawRoundRect(tempRect, dp(14f), dp(14f), shadowPaint)
        popupPaint.color = withAlpha(theme.keyColorHex.toInt(), 242)
        canvas.drawRoundRect(tempRect, dp(14f), dp(14f), popupPaint)
        keyBorderPaint.strokeWidth = dp(1.1f)
        keyBorderPaint.color = withAlpha(theme.keyBorderColorHex.toInt(), 210)
        canvas.drawRoundRect(tempRect, dp(14f), dp(14f), keyBorderPaint)

        textPaint.typeface = if (kb.spec.label.any { it in '\u0980'..'\u09FF' }) banglaTypeface else latinTypeface
        textPaint.textSize = sp(26f)
        textPaint.color = theme.keyTextColorHex.toInt()
        val baseline = tempRect.centerY() - (textPaint.descent() + textPaint.ascent()) / 2f
        canvas.drawText(kb.spec.label, tempRect.centerX(), baseline, textPaint)
    }

    private fun computeAltPopupRect(kb: KeyBox) {
        val count = altPopupChars.size
        val cellW = dp(38f)
        val totalW = count * cellW + dp(8f)
        val h = dp(48f)
        val left = (kb.rect.centerX() - totalW / 2f).coerceIn(dp(4f), width - totalW - dp(4f))
        val top = (kb.rect.top - h - dp(8f)).coerceAtLeast(dp(2f))
        altPopupRect = RectF(left, top, left + totalW, top + h)
    }

    private fun drawAltPopup(canvas: Canvas, dark: Boolean) {
        shadowPaint.color = Color.argb(85, 8, 14, 28)
        canvas.drawRoundRect(altPopupRect, dp(14f), dp(14f), shadowPaint)
        popupPaint.color = withAlpha(theme.keyColorHex.toInt(), 245)
        canvas.drawRoundRect(altPopupRect, dp(14f), dp(14f), popupPaint)
        keyBorderPaint.strokeWidth = dp(1.1f)
        keyBorderPaint.color = withAlpha(theme.keyBorderColorHex.toInt(), 220)
        canvas.drawRoundRect(altPopupRect, dp(14f), dp(14f), keyBorderPaint)

        val cellW = (altPopupRect.width() - dp(8f)) / altPopupChars.size
        altPopupChars.forEachIndexed { idx, ch ->
            val r = RectF(
                altPopupRect.left + dp(4f) + idx * cellW,
                altPopupRect.top + dp(4f),
                altPopupRect.left + dp(4f) + (idx + 1) * cellW,
                altPopupRect.bottom - dp(4f)
            )
            if (idx == altSelectedIndex) {
                keyFillPaint.shader = null
                keyFillPaint.color = theme.accentKeyColorHex.toInt()
                canvas.drawRoundRect(r, dp(10f), dp(10f), keyFillPaint)
            }
            textPaint.typeface = if (ch.any { it in '\u0980'..'\u09FF' }) banglaTypeface else latinTypeface
            textPaint.textSize = sp(19f)
            textPaint.color = if (idx == altSelectedIndex) contrastTextFor(theme.accentKeyColorHex.toInt()) else theme.keyTextColorHex.toInt()
            val baseline = r.centerY() - (textPaint.descent() + textPaint.ascent()) / 2f
            canvas.drawText(ch, r.centerX(), baseline, textPaint)
        }
    }

    @SuppressLint("ClickableViewAccessibility")
    override fun onTouchEvent(event: MotionEvent): Boolean {
        val x = event.x
        val y = event.y

        when (event.actionMasked) {
            MotionEvent.ACTION_DOWN -> {
                activePointerId = event.getPointerId(0)
                downX = x
                downY = y
                downTime = System.currentTimeMillis()
                isLongPressPopup = false
                isSpaceCursorDragging = false
                isSwiping = false
                swipePoints.clear()
                swipeVisitedChars.clear()

                // Toolbar hit test
                if (y <= toolbarHeightPx()) {
                    handleToolbarTap(x, y)
                    return true
                }

                // Panel-specific hit tests
                when (panelMode) {
                    PanelMode.EMOJI -> {
                        isEmojiScrolling = false
                        lastEmojiTouchY = y
                        // Allow quick repeated backspace on emoji bar press
                        if (emojiBackspaceRect.contains(x, y)) {
                            performKeyHaptic(strong = false)
                            listener?.onBackspace()
                        }
                        return true
                    }
                    PanelMode.CLIPBOARD -> {
                        handleClipboardTap(x, y)
                        return true
                    }
                    PanelMode.KEYS -> {
                        val hit = findKeyAt(x, y)
                        pressedKey = hit
                        if (hit != null) {
                            spawnRipple(x, y)
                            performKeyHaptic(strong = false)
                            if (settings.keySoundEnabled) playSoundEffect(SoundEffectConstants.CLICK)
                            handler.postDelayed(longPressRunnable, 340L)
                            if (hit.spec.type == KeyType.CHAR && settings.swipeTypingEnabled && keyboardMode == KeyboardMode.ALPHA) {
                                swipePoints.add(PointF(x, y))
                                hit.spec.label.firstOrNull()?.let { swipeVisitedChars.add(it) }
                            }
                            lastCursorStepX = x
                        }
                        invalidate()
                        return true
                    }
                }
            }

            MotionEvent.ACTION_MOVE -> {
                if (panelMode == PanelMode.EMOJI) {
                    if (downY in emojiGridTop..emojiGridBottom) {
                        val dy = lastEmojiTouchY - y
                        if (abs(y - downY) > dp(8f)) {
                            isEmojiScrolling = true
                        }
                        if (isEmojiScrolling && emojiMaxScrollY > 0f) {
                            emojiScrollY = (emojiScrollY + dy).coerceIn(0f, emojiMaxScrollY)
                            lastEmojiTouchY = y
                            invalidate()
                        }
                    }
                    return true
                }
                if (panelMode != PanelMode.KEYS) return true
                val key = pressedKey ?: return true

                if (isLongPressPopup && altPopupChars.isNotEmpty()) {
                    val cellW = (altPopupRect.width() - dp(8f)) / altPopupChars.size
                    altSelectedIndex = ((x - (altPopupRect.left + dp(4f))) / cellW).toInt()
                        .coerceIn(0, altPopupChars.lastIndex)
                    invalidate()
                    return true
                }

                // Spacebar cursor trackpad drag
                if (key.spec.type == KeyType.SPACE && abs(x - downX) > dp(16f)) {
                    isSpaceCursorDragging = true
                    handler.removeCallbacks(longPressRunnable)
                    val step = dp(12f)
                    val delta = x - lastCursorStepX
                    if (abs(delta) >= step) {
                        val chars = (delta / step).toInt()
                        lastCursorStepX += chars * step
                        listener?.onCursorMove(chars)
                        performKeyHaptic(strong = false)
                    }
                    invalidate()
                    return true
                }

                // Swipe typing trail
                if (settings.swipeTypingEnabled &&
                    keyboardMode == KeyboardMode.ALPHA &&
                    key.spec.type == KeyType.CHAR &&
                    !isLongPressPopup &&
                    (abs(x - downX) > dp(22f) || abs(y - downY) > dp(22f))
                ) {
                    isSwiping = true
                    handler.removeCallbacks(longPressRunnable)
                    swipePoints.add(PointF(x, y))
                    if (swipePoints.size > 60) swipePoints.removeAt(0)
                    val hover = findKeyAt(x, y)
                    if (hover != null && hover.spec.type == KeyType.CHAR) {
                        val ch = hover.spec.label.firstOrNull()
                        if (ch != null && (swipeVisitedChars.isEmpty() || swipeVisitedChars.last() != ch)) {
                            swipeVisitedChars.add(ch)
                        }
                    }
                    invalidate()
                    return true
                }
            }

            MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> {
                handler.removeCallbacks(longPressRunnable)
                isBackspaceHeld = false
                handler.removeCallbacks(backspaceRepeatRunnable)

                if (event.actionMasked == MotionEvent.ACTION_UP && panelMode == PanelMode.EMOJI) {
                    if (!isEmojiScrolling && !emojiBackspaceRect.contains(x, y)) {
                        handleEmojiTap(x, y)
                    }
                    isEmojiScrolling = false
                    invalidate()
                    return true
                }
                val key = pressedKey
                if (event.actionMasked == MotionEvent.ACTION_UP && panelMode == PanelMode.KEYS && key != null) {
                    when {
                        isLongPressPopup && altPopupChars.isNotEmpty() -> {
                            listener?.onCommitText(altPopupChars[altSelectedIndex])
                        }
                        isSpaceCursorDragging -> {
                            // Cursor already moved incrementally
                        }
                        isSwiping && swipeVisitedChars.size >= 2 -> {
                            listener?.onSwipeDecoded(swipeVisitedChars.toList())
                        }
                        else -> dispatchKeyTap(key.spec)
                    }
                }
                pressedKey = null
                isLongPressPopup = false
                isSpaceCursorDragging = false
                isSwiping = false
                swipePoints.clear()
                swipeVisitedChars.clear()
                invalidate()
                return true
            }
        }
        return super.onTouchEvent(event)
    }

    private fun handleToolbarTap(x: Float, y: Float) {
        performKeyHaptic(strong = false)
        for (btn in toolbarButtons) {
            if (btn.rect.contains(x, y)) {
                when (btn.action) {
                    ToolbarAction.EMOJI -> {
                        panelMode = if (panelMode == PanelMode.EMOJI) PanelMode.KEYS else PanelMode.EMOJI
                        rebuildLayout()
                        invalidate()
                    }
                    ToolbarAction.CLIPBOARD -> {
                        panelMode = if (panelMode == PanelMode.CLIPBOARD) PanelMode.KEYS else PanelMode.CLIPBOARD
                        rebuildLayout()
                        invalidate()
                    }
                    ToolbarAction.THEME -> listener?.onOpenThemeStudioRequested()
                    ToolbarAction.VOICE -> listener?.onVoiceInputRequested()
                    ToolbarAction.LANGUAGE -> {
                        listener?.onLanguageSwitch()
                        rebuildLayout()
                        invalidate()
                    }
                    ToolbarAction.COLLAPSE -> listener?.onCollapseRequested()
                }
                return
            }
        }
        if (!isPasswordField && settings.suggestionsEnabled && panelMode == PanelMode.KEYS) {
            suggestionRects.forEachIndexed { idx, rect ->
                if (rect.contains(x, y)) {
                    val word = suggestions.getOrNull(idx)
                    if (!word.isNullOrEmpty()) {
                        listener?.onCommitSuggestion(word)
                    }
                    return
                }
            }
        }
    }

    private fun handleEmojiTap(x: Float, y: Float) {
        if (emojiBackToKeysRect.contains(x, y)) {
            panelMode = PanelMode.KEYS
            performKeyHaptic(strong = false)
            rebuildLayout()
            invalidate()
            return
        }
        emojiTabRects.forEachIndexed { idx, rect ->
            if (rect.contains(x, y)) {
                selectedEmojiCat = idx
                emojiScrollY = 0f
                performKeyHaptic(strong = false)
                rebuildLayout()
                invalidate()
                return
            }
        }
        if (y in emojiGridTop..emojiGridBottom) {
            val contentY = y + emojiScrollY
            for ((emoji, rect) in emojiCellRects) {
                if (x in rect.left..rect.right && contentY in rect.top..rect.bottom) {
                    performKeyHaptic(strong = false)
                    listener?.onCommitText(emoji)
                    return
                }
            }
        }
    }

    private fun handleClipboardTap(x: Float, y: Float) {
        if (clipboardItems.isNotEmpty() && clipboardClearRect.contains(x, y)) {
            performKeyHaptic(strong = true)
            listener?.onClipboardClearAll()
            return
        }
        for ((item, rowRect, actions) in clipboardRowRects) {
            val (pinRect, delRect) = actions
            if (delRect.contains(x, y)) {
                performKeyHaptic(strong = false)
                listener?.onClipboardDelete(item)
                return
            }
            if (pinRect.contains(x, y)) {
                performKeyHaptic(strong = false)
                listener?.onClipboardPinToggle(item)
                return
            }
            if (rowRect.contains(x, y)) {
                performKeyHaptic(strong = false)
                listener?.onClipboardItemSelected(item)
                panelMode = PanelMode.KEYS
                invalidate()
                return
            }
        }
    }

    private fun dispatchKeyTap(spec: KeySpec) {
        when (spec.type) {
            KeyType.SHIFT -> {
                val now = System.currentTimeMillis()
                val isDouble = (now - lastShiftTapTime) < 320L
                lastShiftTapTime = now
                listener?.onShiftToggle(isDouble)
            }
            KeyType.BACKSPACE -> listener?.onBackspace()
            KeyType.ENTER -> listener?.onEnter()
            KeyType.SPACE -> listener?.onSpace()
            KeyType.LANG_SWITCH -> listener?.onLanguageSwitch()
            KeyType.EMOJI -> {
                panelMode = PanelMode.EMOJI
                rebuildLayout()
            }
            KeyType.MODE_SWITCH -> {
                keyboardMode = when (keyboardMode) {
                    KeyboardMode.ALPHA -> KeyboardMode.NUMBERS
                    KeyboardMode.NUMBERS -> if (spec.label == "#+=") KeyboardMode.SYMBOLS else KeyboardMode.ALPHA
                    KeyboardMode.SYMBOLS -> if (spec.label == "123" || spec.label == "১২৩") KeyboardMode.NUMBERS else KeyboardMode.ALPHA
                }
                rebuildLayout()
            }
            KeyType.CHAR, KeyType.COMMA, KeyType.PERIOD -> {
                listener?.onCommitText(spec.output)
            }
        }
    }

    private fun findKeyAt(x: Float, y: Float): KeyBox? {
        keyBoxes.firstOrNull { it.rect.contains(x, y) }?.let { return it }
        // Nearest key fallback within forgiving tap radius
        var best: KeyBox? = null
        var bestDist = dp(18f)
        for (kb in keyBoxes) {
            val dx = max(0f, max(kb.rect.left - x, x - kb.rect.right))
            val dy = max(0f, max(kb.rect.top - y, y - kb.rect.bottom))
            val d = kotlin.math.hypot(dx, dy)
            if (d < bestDist) {
                bestDist = d
                best = kb
            }
        }
        return best
    }

    private fun spawnRipple(x: Float, y: Float) {
        val wasEmpty = ripples.isEmpty() && !isVoiceListening
        ripples.add(RippleEffect(x, y, System.currentTimeMillis()))
        if (wasEmpty) postOnAnimation(animationFrameRunnable)
    }

    private fun performKeyHaptic(strong: Boolean) {
        if (!settings.hapticEnabled) return
        val v = vibrator
        if (v != null && v.hasVibrator() && Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val ms = if (strong) 22L else 11L
            val amp = ((if (strong) 180f else 110f) * settings.hapticStrength.coerceIn(0.2f, 1f)).toInt().coerceIn(20, 255)
            runCatching { v.vibrate(VibrationEffect.createOneShot(ms, amp)) }
        } else {
            performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
        }
    }

    private fun keyCornerRadiusPx(rect: RectF): Float {
        return when (theme.shape) {
            KeyShape.PILL -> min(rect.width(), rect.height()) * 0.48f
            KeyShape.SQUIRCLE -> dp(theme.keyCornerRadiusDp.coerceIn(8f, 18f))
            KeyShape.SOFT_RECT -> dp(theme.keyCornerRadiusDp.coerceIn(4f, 9f))
            KeyShape.ROUNDED -> dp(theme.keyCornerRadiusDp.coerceIn(5f, 20f))
        }
    }

    private fun withAlpha(color: Int, alpha: Int): Int {
        return Color.argb(alpha.coerceIn(0, 255), Color.red(color), Color.green(color), Color.blue(color))
    }

    private fun brightenColor(color: Int, factor: Float): Int {
        val r = (Color.red(color) * factor).toInt().coerceIn(0, 255)
        val g = (Color.green(color) * factor).toInt().coerceIn(0, 255)
        val b = (Color.blue(color) * factor).toInt().coerceIn(0, 255)
        return Color.rgb(r, g, b)
    }

    private fun contrastTextFor(bgColor: Int): Int {
        val lum = (0.299 * Color.red(bgColor) + 0.587 * Color.green(bgColor) + 0.114 * Color.blue(bgColor)) / 255.0
        return if (lum > 0.62) Color.rgb(16, 24, 40) else Color.WHITE
    }

    override fun onDetachedFromWindow() {
        removeCallbacks(animationFrameRunnable)
        handler.removeCallbacksAndMessages(null)
        cachedBgBitmap?.recycle()
        cachedBgBitmap = null
        super.onDetachedFromWindow()
    }
}
