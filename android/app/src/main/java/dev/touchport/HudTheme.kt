package dev.touchport

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.RectF

/**
 * Draws the active profile's real game logo and top accent tint behind the touch controls,
 * without any synthetic/static HUD telemetry.
 */
class HudThemeOverlay(private val ctx: Context) {

    private class ThemeSpec(
        val id: String,
        val logoRes: Int,
        val primaryColor: Int,
    )

    private val specs: Map<String, ThemeSpec> = listOf(
        ThemeSpec("cs2", R.drawable.hud_logo_cs2, 0xFFECEFF1.toInt()),
        ThemeSpec("dota2", R.drawable.hud_logo_dota2, 0xFFD4AF37.toInt()),
        ThemeSpec("pubg", R.drawable.hud_logo_pubg, 0xFFF2A900.toInt()),
        ThemeSpec("lol", R.drawable.hud_logo_lol, 0xFFC89B3C.toInt()),
        ThemeSpec("valorant", R.drawable.hud_logo_valorant, 0xFFFF4655.toInt()),
        ThemeSpec("fortnite", R.drawable.hud_logo_fortnite, 0xFF00D1FF.toInt()),
        ThemeSpec("minecraft", R.drawable.hud_logo_minecraft, 0xFF55FF55.toInt()),
        ThemeSpec("roblox", R.drawable.hud_logo_roblox, 0xFF00A2FF.toInt()),
        ThemeSpec("pbz", R.drawable.hud_logo_pbz, 0xFFC62828.toInt()),
        ThemeSpec("deltaforce", R.drawable.hud_logo_deltaforce, 0xFF7CFF4F.toInt()),
    ).associateBy { it.id }

    private val logos = HashMap<Int, Bitmap?>()
    private val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val logoPaint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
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
        val cx = w * 0.50f
        val cy = h * 0.50f
        if (id == null) {
            val bmp = logoBitmap(R.drawable.ic_launcher) ?: return
            val sz = 48f * dp
            dst.set(cx - sz / 2f, cy - sz / 2f, cx + sz / 2f, cy + sz / 2f)
            logoPaint.alpha = 165
            canvas.drawBitmap(bmp, null, dst, logoPaint)
            return
        }
        val s = specs[id] ?: return

        // Subtle themed accent bar along top edge.
        bgPaint.color = s.primaryColor
        bgPaint.alpha = 26
        canvas.drawRect(0f, 0f, w.toFloat(), 3f * dp, bgPaint)

        // Screen-center: Game Logo.
        val bmp = logoBitmap(s.logoRes)
        if (bmp != null && bmp.height > 0 && bmp.width > 0) {
            val aspect = bmp.width.toFloat() / bmp.height.toFloat()
            val targetH = if (aspect < 1.3f) 46f * dp else 36f * dp
            val maxW = w * 0.42f
            var lw = targetH * aspect
            var lh = targetH
            if (lw > maxW) {
                lw = maxW
                lh = lw / aspect
            }
            dst.set(cx - lw / 2f, cy - lh / 2f, cx + lw / 2f, cy + lh / 2f)
            logoPaint.alpha = 175
            canvas.drawBitmap(bmp, null, dst, logoPaint)
        }
    }
}
