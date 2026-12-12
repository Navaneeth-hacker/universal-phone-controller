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

    fun draw(canvas: Canvas, profile: Profile, w: Int, dp: Float) {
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

        // Subtle themed accent bar along top edge.
        bgPaint.color = s.primaryColor
        bgPaint.alpha = 26
        canvas.drawRect(0f, 0f, w.toFloat(), 3f * dp, bgPaint)

        // Top-center: Game Logo.
        val cx = w * 0.50f
        val bmp = logoBitmap(s.logoRes)
        if (bmp != null && bmp.height > 0) {
            val lh = 22f * dp
            val lw = lh * bmp.width / bmp.height
            dst.set(cx - lw / 2f, 6f * dp, cx + lw / 2f, 6f * dp + lh)
            logoPaint.alpha = 220
            canvas.drawBitmap(bmp, null, dst, logoPaint)
        }
    }
}
