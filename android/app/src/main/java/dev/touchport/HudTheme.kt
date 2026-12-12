package dev.touchport

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.graphics.Typeface

/**
 * Draws a game-authentic HUD overlay (real game logo, accent palette, font style, health/armor,
 * ammo/abilities, minimap area, timer/score, crosshair preview, and kill feed) behind the touch controls.
 */
class HudThemeOverlay(private val ctx: Context) {

    enum class FrameStyle { MINIMAL, ANGULAR, PIXEL, ORNATE, ROUNDED }
    enum class CrosshairStyle { CS2, MOBA, TACTICAL, VALORANT, FORTNITE, MINECRAFT, ROBLOX, WUXIA }

    class ThemeSpec(
        val id: String,
        val displayName: String,
        val logoRes: Int,
        val primaryColor: Int,
        val accentColor: Int,
        val bgColor: Int,
        val typeface: Typeface,
        val frame: FrameStyle,
        val crosshair: CrosshairStyle,
        val minimapPos: Int,        // 0=top-left, 1=bottom-left, 2=top-right, 3=bottom-right
        val minimapLabel: String,
        val healthText: String,
        val armorText: String,
        val healthFrac: Float,
        val armorFrac: Float,
        val resourceLabel: String,
        val timerScore: String,
        val killFeed: String,
    )

    private val specs: Map<String, ThemeSpec> = listOf(
        ThemeSpec(
            id = "cs2",
            displayName = "COUNTER-STRIKE 2",
            logoRes = R.drawable.hud_logo_cs2,
            primaryColor = 0xFFECEFF1.toInt(),
            accentColor = 0xFFF5C518.toInt(),
            bgColor = 0xAA10151D.toInt(),
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD),
            frame = FrameStyle.MINIMAL,
            crosshair = CrosshairStyle.CS2,
            minimapPos = 0,
            minimapLabel = "MIRAGE · A SITE",
            healthText = "100",
            armorText = "100",
            healthFrac = 1.0f,
            armorFrac = 1.0f,
            resourceLabel = "30 / 90  ·  AK-47",
            timerScore = "1:42  ·  CT 11 | 9 T",
            killFeed = "Player  [AK-47]  ▸  Rival",
        ),
        ThemeSpec(
            id = "dota2",
            displayName = "DOTA 2",
            logoRes = R.drawable.hud_logo_dota2,
            primaryColor = 0xFFD4AF37.toInt(),
            accentColor = 0xFFE53935.toInt(),
            bgColor = 0xAA160E0F.toInt(),
            typeface = Typeface.create(Typeface.SERIF, Typeface.BOLD),
            frame = FrameStyle.ORNATE,
            crosshair = CrosshairStyle.MOBA,
            minimapPos = 1,
            minimapLabel = "RADIANT · MID",
            healthText = "1840 / 1840",
            armorText = "920 MANA",
            healthFrac = 0.88f,
            armorFrac = 0.78f,
            resourceLabel = "Q · W · E · R   |   2,450 G",
            timerScore = "24:18  ·  RAD 28 | 24 DIRE",
            killFeed = "Pudge  ▸  Invoker  (First Blood)",
        ),
        ThemeSpec(
            id = "pubg",
            displayName = "PUBG: BATTLEGROUNDS",
            logoRes = R.drawable.hud_logo_pubg,
            primaryColor = 0xFFF2A900.toInt(),
            accentColor = 0xFFDCE3EA.toInt(),
            bgColor = 0xAA131618.toInt(),
            typeface = Typeface.create(Typeface.MONOSPACE, Typeface.BOLD),
            frame = FrameStyle.MINIMAL,
            crosshair = CrosshairStyle.TACTICAL,
            minimapPos = 3,
            minimapLabel = "ERANGEL · 0:48",
            healthText = "HP 94",
            armorText = "BOOST 80%",
            healthFrac = 0.94f,
            armorFrac = 0.80f,
            resourceLabel = "30 / 120  ·  M416 AUTO",
            timerScore = "NW 330°  ·  ALIVE 27  ·  KILLS 5",
            killFeed = "M416  ▸  Survivor_92  (HS)",
        ),
        ThemeSpec(
            id = "lol",
            displayName = "LEAGUE OF LEGENDS",
            logoRes = R.drawable.hud_logo_lol,
            primaryColor = 0xFFC89B3C.toInt(),
            accentColor = 0xFF0AC8B9.toInt(),
            bgColor = 0xAA091428.toInt(),
            typeface = Typeface.create(Typeface.SERIF, Typeface.BOLD),
            frame = FrameStyle.ORNATE,
            crosshair = CrosshairStyle.MOBA,
            minimapPos = 3,
            minimapLabel = "RIFT · BOT",
            healthText = "1650 / 1650",
            armorText = "680 MANA",
            healthFrac = 0.92f,
            armorFrac = 0.72f,
            resourceLabel = "Q · W · E · R  |  D · F  |  CS 162",
            timerScore = "18:45  ·  14 vs 11",
            killFeed = "Yasuo  ▸  Lux  (Double Kill)",
        ),
        ThemeSpec(
            id = "valorant",
            displayName = "VALORANT",
            logoRes = R.drawable.hud_logo_valorant,
            primaryColor = 0xFFFF4655.toInt(),
            accentColor = 0xFFECE8E1.toInt(),
            bgColor = 0xAA0F1923.toInt(),
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD),
            frame = FrameStyle.ANGULAR,
            crosshair = CrosshairStyle.VALORANT,
            minimapPos = 0,
            minimapLabel = "ASCENT · MID",
            healthText = "100",
            armorText = "50 SHLD",
            healthFrac = 1.0f,
            armorFrac = 1.0f,
            resourceLabel = "C · Q · E · X   |   25 / 75 VANDAL",
            timerScore = "0:54  ·  10 | 8",
            killFeed = "Vandal  ▸  Jett",
        ),
        ThemeSpec(
            id = "fortnite",
            displayName = "FORTNITE",
            logoRes = R.drawable.hud_logo_fortnite,
            primaryColor = 0xFF00D1FF.toInt(),
            accentColor = 0xFFFFD426.toInt(),
            bgColor = 0xAA101B33.toInt(),
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD),
            frame = FrameStyle.ROUNDED,
            crosshair = CrosshairStyle.FORTNITE,
            minimapPos = 2,
            minimapLabel = "STORM · 0:42",
            healthText = "100",
            armorText = "100 SHLD",
            healthFrac = 1.0f,
            armorFrac = 1.0f,
            resourceLabel = "W 420 · B 280 · M 190  |  AR 30",
            timerScore = "ALIVE 18  ·  ELIMS 7",
            killFeed = "Eliminated Rival (142m)",
        ),
        ThemeSpec(
            id = "minecraft",
            displayName = "MINECRAFT",
            logoRes = R.drawable.hud_logo_minecraft,
            primaryColor = 0xFF55FF55.toInt(),
            accentColor = 0xFF55FFFF.toInt(),
            bgColor = 0xAA161916.toInt(),
            typeface = Typeface.create(Typeface.MONOSPACE, Typeface.BOLD),
            frame = FrameStyle.PIXEL,
            crosshair = CrosshairStyle.MINECRAFT,
            minimapPos = 0,
            minimapLabel = "XYZ 124 / 68 / -42",
            healthText = "♥♥♥♥♥ 20",
            armorText = "ARMOR 20  ·  LVL 30",
            healthFrac = 1.0f,
            armorFrac = 1.0f,
            resourceLabel = "[1][2][3][4][5][6][7][8][9]",
            timerScore = "DAY 14  ·  12:30",
            killFeed = "Slain Zombie [Diamond Sword]",
        ),
        ThemeSpec(
            id = "roblox",
            displayName = "ROBLOX",
            logoRes = R.drawable.hud_logo_roblox,
            primaryColor = 0xFF00A2FF.toInt(),
            accentColor = 0xFFFFFFFF.toInt(),
            bgColor = 0xAA17191E.toInt(),
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD),
            frame = FrameStyle.ROUNDED,
            crosshair = CrosshairStyle.ROBLOX,
            minimapPos = 0,
            minimapLabel = "ARENA ZONE",
            healthText = "100 / 100",
            armorText = "STREAK x4",
            healthFrac = 1.0f,
            armorFrac = 0.80f,
            resourceLabel = "[1] Sword  [2] Blaster  [3] Coil",
            timerScore = "ROUND 02:15  ·  #1",
            killFeed = "Bloxxer  ▸  Tagged Rival",
        ),
        ThemeSpec(
            id = "pbz",
            displayName = "PHANTOM BLADE ZERO",
            logoRes = R.drawable.hud_logo_pbz,
            primaryColor = 0xFFC62828.toInt(),
            accentColor = 0xFFD4AF37.toInt(),
            bgColor = 0xAA120B0C.toInt(),
            typeface = Typeface.create(Typeface.SERIF, Typeface.BOLD),
            frame = FrameStyle.ORNATE,
            crosshair = CrosshairStyle.WUXIA,
            minimapPos = 1,
            minimapLabel = "PANGSHUI · COURTYARD",
            healthText = "VITALITY 92%",
            armorText = "SHA-CHI 3/3",
            healthFrac = 0.92f,
            armorFrac = 1.0f,
            resourceLabel = "CHAIN 14x  ·  PHANTOM EDGE",
            timerScore = "DUEL 03:12  ·  PARRY READY",
            killFeed = "Deflected Execution  ▸  Blade",
        ),
        ThemeSpec(
            id = "deltaforce",
            displayName = "DELTA FORCE",
            logoRes = R.drawable.hud_logo_deltaforce,
            primaryColor = 0xFF7CFF4F.toInt(),
            accentColor = 0xFF94A3B8.toInt(),
            bgColor = 0xAA0B1114.toInt(),
            typeface = Typeface.create(Typeface.MONOSPACE, Typeface.BOLD),
            frame = FrameStyle.ANGULAR,
            crosshair = CrosshairStyle.TACTICAL,
            minimapPos = 1,
            minimapLabel = "HAVOC · OBJ A",
            healthText = "HP 100",
            armorText = "PLATE 3/3",
            healthFrac = 1.0f,
            armorFrac = 1.0f,
            resourceLabel = "30 / 150  ·  M4A1 · GADGET",
            timerScore = "090° E  ·  12:40  ·  SECURED",
            killFeed = "[M4A1]  ▸  Operator_07",
        ),
    ).associateBy { it.id }

    private val logos = HashMap<Int, Bitmap?>()
    private val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE }
    private val barPaint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val textPaint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val logoPaint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
    private val path = Path()
    private val box = RectF()
    private val dst = RectF()

    fun resolveId(profile: Profile): String? {
        if (profile.theme.isNotEmpty() && specs.containsKey(profile.theme)) return profile.theme
        val n = profile.name.lowercase()
        return when {
            "counter-strike" in n || "cs2" in n -> "cs2"
            "dota" in n -> "dota2"
            "pubg" in n -> "pubg"
            "league of legends" in n || n == "lol" -> "lol"
            "valorant" in n -> "valorant"
            "fortnite" in n -> "fortnite"
            "minecraft" in n -> "minecraft"
            "roblox" in n -> "roblox"
            "phantom blade" in n -> "pbz"
            "delta force" in n -> "deltaforce"
            else -> null
        }
    }

    private fun logoBitmap(resId: Int): Bitmap? =
        logos.getOrPut(resId) { BitmapFactory.decodeResource(ctx.resources, resId) }

    fun draw(canvas: Canvas, profile: Profile, w: Int, h: Int, dp: Float) {
        val id = resolveId(profile)
        if (id == null) {
            val bmp = logoBitmap(R.drawable.ic_launcher) ?: return
            val sz = 24f * dp
            dst.set(w * 0.50f - sz / 2f, 6f * dp, w * 0.50f + sz / 2f, 6f * dp + sz)
            logoPaint.alpha = 215
            canvas.drawBitmap(bmp, null, dst, logoPaint)
            return
        }
        val s = specs[id] ?: return

        // Subtle themed corner glow/tint bar along top edge.
        bgPaint.color = s.primaryColor
        bgPaint.alpha = 26
        canvas.drawRect(0f, 0f, w.toFloat(), 3f * dp, bgPaint)

        // 1. Top-center: Game Logo + Timer / Score badge.
        val cx = w * 0.50f
        val bmp = logoBitmap(s.logoRes)
        var topCursor = 6f * dp
        if (bmp != null && bmp.height > 0) {
            val lh = 22f * dp
            val lw = lh * bmp.width / bmp.height
            dst.set(cx - lw / 2f, topCursor, cx + lw / 2f, topCursor + lh)
            logoPaint.alpha = 220
            canvas.drawBitmap(bmp, null, dst, logoPaint)
            topCursor += lh + 3f * dp
        }
        drawPanelText(canvas, s, cx, topCursor, 138f * dp, 18f * dp, s.timerScore, 9.5f * dp, dp, center = true)

        // 2. Top-right (just below top buttons): Kill Feed badge.
        drawPanelText(
            canvas, s,
            w - 14f * dp - 76f * dp, 44f * dp,
            152f * dp, 18f * dp,
            s.killFeed, 8.8f * dp, dp, center = true,
        )

        // 3. Minimap area preview (compact translucent radar box placed away from primary buttons).
        val mmW = 74f * dp
        val mmH = 44f * dp
        val mmX = if (s.minimapPos == 0 || s.minimapPos == 1) 12f * dp else w - mmW - 12f * dp
        val mmY = if (s.minimapPos == 0 || s.minimapPos == 2) 48f * dp else h - mmH - 22f * dp
        box.set(mmX, mmY, mmX + mmW, mmY + mmH)
        drawStyledBox(canvas, box, s, dp)
        // Cross radar grid inside minimap box
        borderPaint.color = s.primaryColor
        borderPaint.alpha = 55
        borderPaint.strokeWidth = 1f * dp
        canvas.drawLine(box.centerX(), box.top + 3f * dp, box.centerX(), box.bottom - 12f * dp, borderPaint)
        canvas.drawLine(box.left + 3f * dp, box.centerY() - 4f * dp, box.right - 3f * dp, box.centerY() - 4f * dp, borderPaint)
        textPaint.typeface = s.typeface
        textPaint.textSize = 7.5f * dp
        textPaint.textAlign = Paint.Align.CENTER
        textPaint.color = s.accentColor
        textPaint.alpha = 210
        canvas.drawText(s.minimapLabel, box.centerX(), box.bottom - 4f * dp, textPaint)

        // 4. Bottom-center status strip: Health / Armor bars + Ammo / Abilities.
        val barW = 148f * dp
        val barH = 30f * dp
        val barX = cx - barW / 2f
        val barY = h - barH - 18f * dp
        box.set(barX, barY, barX + barW, barY + barH)
        drawStyledBox(canvas, box, s, dp)

        // Health + Armor mini bars
        val pad = 6f * dp
        val halfW = (barW - pad * 3f) / 2f
        val meterY = barY + 6f * dp
        val meterH = 5f * dp
        drawMeter(canvas, barX + pad, meterY, halfW, meterH, s.healthFrac, 0xFF43A047.toInt(), dp)
        drawMeter(canvas, barX + pad * 2f + halfW, meterY, halfW, meterH, s.armorFrac, s.primaryColor, dp)

        textPaint.typeface = s.typeface
        textPaint.textSize = 8f * dp
        textPaint.textAlign = Paint.Align.LEFT
        textPaint.color = Color.WHITE
        textPaint.alpha = 220
        canvas.drawText(s.healthText, barX + pad, meterY + 13f * dp, textPaint)
        textPaint.textAlign = Paint.Align.RIGHT
        textPaint.color = s.accentColor
        canvas.drawText(s.armorText, barX + barW - pad, meterY + 13f * dp, textPaint)

        textPaint.textAlign = Paint.Align.CENTER
        textPaint.textSize = 8f * dp
        textPaint.color = s.primaryColor
        textPaint.alpha = 235
        canvas.drawText(s.resourceLabel, cx, barY + barH - 4f * dp, textPaint)

        // 5. Center Crosshair Preview (right-center aim zone preview, subtle so it never blocks view).
        drawCrosshair(canvas, w * 0.56f, h * 0.44f, s, dp)
    }

    private fun drawPanelText(
        canvas: Canvas, s: ThemeSpec,
        cx: Float, top: Float, width: Float, height: Float,
        label: String, textSize: Float, dp: Float, center: Boolean,
    ) {
        box.set(cx - width / 2f, top, cx + width / 2f, top + height)
        drawStyledBox(canvas, box, s, dp)
        textPaint.typeface = s.typeface
        textPaint.textSize = textSize
        textPaint.textAlign = if (center) Paint.Align.CENTER else Paint.Align.LEFT
        textPaint.color = s.primaryColor
        textPaint.alpha = 230
        val ty = box.centerY() - (textPaint.descent() + textPaint.ascent()) / 2f
        canvas.drawText(label, if (center) box.centerX() else box.left + 6f * dp, ty, textPaint)
    }

    private fun drawMeter(canvas: Canvas, x: Float, y: Float, w: Float, h: Float, frac: Float, color: Int, dp: Float) {
        barPaint.color = 0x40FFFFFF
        canvas.drawRoundRect(x, y, x + w, y + h, 2f * dp, 2f * dp, barPaint)
        barPaint.color = color
        barPaint.alpha = 220
        canvas.drawRoundRect(x, y, x + w * frac.coerceIn(0f, 1f), y + h, 2f * dp, 2f * dp, barPaint)
    }

    private fun drawStyledBox(canvas: Canvas, r: RectF, s: ThemeSpec, dp: Float) {
        bgPaint.color = s.bgColor
        borderPaint.color = s.primaryColor
        borderPaint.alpha = 120
        borderPaint.strokeWidth = when (s.frame) {
            FrameStyle.PIXEL -> 1.8f * dp
            FrameStyle.ORNATE -> 1.5f * dp
            else -> 1.1f * dp
        }
        when (s.frame) {
            FrameStyle.MINIMAL, FrameStyle.PIXEL -> {
                canvas.drawRect(r, bgPaint)
                canvas.drawRect(r, borderPaint)
            }
            FrameStyle.ROUNDED -> {
                canvas.drawRoundRect(r, 7f * dp, 7f * dp, bgPaint)
                canvas.drawRoundRect(r, 7f * dp, 7f * dp, borderPaint)
            }
            FrameStyle.ANGULAR -> {
                val c = 6f * dp
                path.reset()
                path.moveTo(r.left + c, r.top)
                path.lineTo(r.right, r.top)
                path.lineTo(r.right, r.bottom - c)
                path.lineTo(r.right - c, r.bottom)
                path.lineTo(r.left, r.bottom)
                path.lineTo(r.left, r.top + c)
                path.close()
                canvas.drawPath(path, bgPaint)
                canvas.drawPath(path, borderPaint)
            }
            FrameStyle.ORNATE -> {
                canvas.drawRoundRect(r, 3f * dp, 3f * dp, bgPaint)
                canvas.drawRoundRect(r, 3f * dp, 3f * dp, borderPaint)
                // Gold corner accents
                borderPaint.color = s.accentColor
                borderPaint.alpha = 150
                val d = 4f * dp
                canvas.drawLine(r.left, r.top + d, r.left, r.top, borderPaint)
                canvas.drawLine(r.left, r.top, r.left + d, r.top, borderPaint)
                canvas.drawLine(r.right - d, r.bottom, r.right, r.bottom, borderPaint)
                canvas.drawLine(r.right, r.bottom - d, r.right, r.bottom, borderPaint)
            }
        }
    }

    private fun drawCrosshair(canvas: Canvas, cx: Float, cy: Float, s: ThemeSpec, dp: Float) {
        borderPaint.color = s.primaryColor
        borderPaint.alpha = 165
        borderPaint.strokeWidth = 1.6f * dp
        when (s.crosshair) {
            CrosshairStyle.CS2, CrosshairStyle.VALORANT -> {
                val gap = 3.5f * dp
                val len = 6.5f * dp
                canvas.drawLine(cx - gap - len, cy, cx - gap, cy, borderPaint)
                canvas.drawLine(cx + gap, cy, cx + gap + len, cy, borderPaint)
                canvas.drawLine(cx, cy - gap - len, cx, cy - gap, borderPaint)
                canvas.drawLine(cx, cy + gap, cx, cy + gap + len, borderPaint)
                if (s.crosshair == CrosshairStyle.VALORANT) {
                    barPaint.color = s.accentColor
                    barPaint.alpha = 200
                    canvas.drawCircle(cx, cy, 1.5f * dp, barPaint)
                }
            }
            CrosshairStyle.MINECRAFT -> {
                val len = 7f * dp
                borderPaint.color = Color.WHITE
                borderPaint.alpha = 150
                canvas.drawLine(cx - len, cy, cx + len, cy, borderPaint)
                canvas.drawLine(cx, cy - len, cx, cy + len, borderPaint)
            }
            CrosshairStyle.TACTICAL, CrosshairStyle.FORTNITE -> {
                val gap = 4.5f * dp
                val len = 5.5f * dp
                canvas.drawLine(cx - gap - len, cy, cx - gap, cy, borderPaint)
                canvas.drawLine(cx + gap, cy, cx + gap + len, cy, borderPaint)
                canvas.drawLine(cx, cy - gap - len, cx, cy - gap, borderPaint)
                canvas.drawLine(cx, cy + gap, cx, cy + gap + len, borderPaint)
                barPaint.color = s.accentColor
                barPaint.alpha = 180
                canvas.drawCircle(cx, cy, 1.6f * dp, barPaint)
            }
            CrosshairStyle.MOBA, CrosshairStyle.WUXIA -> {
                val r = 7f * dp
                path.reset()
                path.moveTo(cx, cy - r)
                path.lineTo(cx + r, cy)
                path.lineTo(cx, cy + r)
                path.lineTo(cx - r, cy)
                path.close()
                canvas.drawPath(path, borderPaint)
                barPaint.color = s.accentColor
                barPaint.alpha = 190
                canvas.drawCircle(cx, cy, 2f * dp, barPaint)
            }
            CrosshairStyle.ROBLOX -> {
                canvas.drawCircle(cx, cy, 6.5f * dp, borderPaint)
                barPaint.color = Color.WHITE
                barPaint.alpha = 200
                canvas.drawCircle(cx, cy, 1.8f * dp, barPaint)
            }
        }
    }
}
