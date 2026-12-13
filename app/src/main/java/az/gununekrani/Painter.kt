package az.gununekrani

import android.content.Context
import android.graphics.*
import android.text.StaticLayout
import android.text.TextPaint
import org.json.JSONObject
import java.util.Calendar
import java.util.Locale
import kotlin.math.*

class Pal(val bg1: Int, val bg2: Int, val acc: Int, val line: Int)
class Ev(val year: Int, val text: String)

/** mode 0 = Şəbəkə, mode 1 = Xalça */
class Painter(ctx: Context, private val mode: Int) {
    private val pals = listOf(
        Pal(0xFF0B1B3A.toInt(), 0xFF16407A.toInt(), 0xFFE8B84A.toInt(), 0xFF4FA3C7.toInt()), // lacivərd
        Pal(0xFF2A0A12.toInt(), 0xFF6B1426.toInt(), 0xFFF2C46B.toInt(), 0xFFC9485B.toInt()), // nar
        Pal(0xFF04201A.toInt(), 0xFF0F4A3C.toInt(), 0xFFE9D27A.toInt(), 0xFF3DBE9A.toInt()), // zümrüd
        Pal(0xFF062226.toInt(), 0xFF0F5E66.toInt(), 0xFFF4A261.toInt(), 0xFF48CAE4.toInt()), // firuzə
        Pal(0xFF1D0A24.toInt(), 0xFF4A1A5E.toInt(), 0xFFFFB86B.toInt(), 0xFFB46BD6.toInt()), // şərab
        Pal(0xFF1A0E04.toInt(), 0xFF5A310E.toInt(), 0xFFFFD27A.toInt(), 0xFFE08A2E.toInt()), // kəhrəba
        Pal(0xFF0A0A14.toInt(), 0xFF26264A.toInt(), 0xFFD9C5A0.toInt(), 0xFF8C8CD9.toInt()), // sürmə
        Pal(0xFF211604.toInt(), 0xFF6B4A0A.toInt(), 0xFFFFE08A.toInt(), 0xFFE8A317.toInt())  // zəfəran
    )
    private val months = arrayOf("yanvar", "fevral", "mart", "aprel", "may", "iyun", "iyul", "avqust", "sentyabr", "oktyabr", "noyabr", "dekabr")
    private val wdays = arrayOf("bazar", "bazar ertəsi", "çərşənbə axşamı", "çərşənbə", "cümə axşamı", "cümə", "şənbə")
    private val data: JSONObject? = try {
        ctx.assets.open("events.json").bufferedReader().use { JSONObject(it.readText()) }
    } catch (e: Exception) { null }

    private val t0 = System.nanoTime()
    private var key = ""
    private var lastCheck = 0L
    private var w = 0
    private var h = 0
    private var my = 0f
    private var pal = pals[0]
    private var dayStr = ""
    private var monStr = ""
    private var topStr = ""
    private var evs = listOf<Ev>()
    private var layouts = listOf<StaticLayout>()

    private val bgPaint = Paint()
    private val shade = Paint()
    private val shimmer = Paint()
    private val halo = Paint()
    private val panel = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0x70000000 }
    private val lp = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE }
    private val fp = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.FILL }
    private val path = Path()
    private val bp = Path()
    private val numPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
        typeface = Typeface.create(Typeface.SERIF, Typeface.NORMAL); textAlign = Paint.Align.CENTER; color = 0xFFFFF4E0.toInt()
    }
    private val monPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
        typeface = Typeface.create(Typeface.SERIF, Typeface.ITALIC); textAlign = Paint.Align.CENTER
    }
    private val topPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
        textAlign = Paint.Align.CENTER; color = 0xBBFFF4E0.toInt(); letterSpacing = 0.05f
    }
    private val yrPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
        typeface = Typeface.create(Typeface.SERIF, Typeface.BOLD)
    }
    private val evPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply { color = 0xFFF4EBDD.toInt() }

    // ---------- məlumat ----------
    private fun pick(k: String): List<Ev> {
        val arr = data?.optJSONArray(k) ?: return emptyList()
        val az = mutableListOf<Ev>()
        val wd = mutableListOf<Ev>()
        for (i in 0 until arr.length()) {
            val o = arr.getJSONObject(i)
            val e = Ev(o.optInt("y", 0), o.getString("t"))
            if (o.optString("c") == "az") az.add(e) else wd.add(e)
        }
        return (az.take(1) + wd).take(3)
    }

    private fun refresh(cw: Int, ch: Int) {
        val now = System.currentTimeMillis()
        val sizeChanged = cw != w || ch != h
        if (!sizeChanged && key.isNotEmpty() && now - lastCheck < 30000) return
        lastCheck = now
        val cal = Calendar.getInstance()
        val m = cal.get(Calendar.MONTH)
        val d = cal.get(Calendar.DAY_OF_MONTH)
        val k = String.format(Locale.US, "%04d-%02d-%02d", cal.get(Calendar.YEAR), m + 1, d)
        if (!sizeChanged && k == key) return
        key = k; w = cw; h = ch
        pal = pals[cal.get(Calendar.DAY_OF_YEAR) % pals.size]
        dayStr = d.toString()
        monStr = months[m]
        topStr = wdays[cal.get(Calendar.DAY_OF_WEEK) - 1] + ", " + cal.get(Calendar.YEAR)
        evs = pick(String.format(Locale.US, "%02d-%02d", m + 1, d))
        build()
    }

    private fun build() {
        val wf = w.toFloat(); val hf = h.toFloat()
        my = hf * 0.42f - wf * 0.2f
        bgPaint.shader = LinearGradient(0f, 0f, 0f, hf, pal.bg1, pal.bg2, Shader.TileMode.CLAMP)
        shade.shader = LinearGradient(0f, hf * 0.5f, 0f, hf, 0x00000000, 0xD0000000.toInt(), Shader.TileMode.CLAMP)
        shimmer.shader = LinearGradient(0f, 0f, wf * 0.5f, 0f, intArrayOf(0x00FFFFFF, 0x30FFFFFF, 0x00FFFFFF), null, Shader.TileMode.CLAMP)
        halo.shader = RadialGradient(wf / 2f, my, wf * 0.62f, intArrayOf(0xB8000000.toInt(), 0x00000000), null, Shader.TileMode.CLAMP)
        numPaint.textSize = wf * 0.40f
        numPaint.setShadowLayer(wf * 0.04f, 0f, 0f, (pal.acc and 0x00FFFFFF) or 0x99000000.toInt())
        monPaint.textSize = wf * 0.095f; monPaint.color = pal.acc
        topPaint.textSize = wf * 0.04f
        yrPaint.textSize = wf * 0.048f; yrPaint.color = pal.acc
        evPaint.textSize = wf * 0.037f
        val tw = (wf - wf * 0.16f - wf * 0.17f).toInt()
        layouts = evs.map {
            StaticLayout.Builder.obtain(it.text, 0, it.text.length, evPaint, tw).setLineSpacing(0f, 1.1f).build()
        }
    }

    // ---------- çəkiliş ----------
    fun draw(c: Canvas) {
        refresh(c.width, c.height)
        val t = (System.nanoTime() - t0) / 1e9f
        val wf = w.toFloat(); val hf = h.toFloat()
        c.drawRect(0f, 0f, wf, hf, bgPaint)
        if (mode == 0) sebeke(c, t) else xalca(c, t)
        c.drawRect(0f, 0f, wf, hf, halo)
        c.save()
        c.rotate(18f, wf / 2f, hf / 2f)
        c.translate(-wf * 0.6f + ((t * 0.09f) % 1f) * wf * 1.8f, 0f)
        c.drawRect(0f, -hf * 0.3f, wf * 0.5f, hf * 1.3f, shimmer)
        c.restore()
        c.drawRect(0f, 0f, wf, hf, shade)
        text(c)
    }

    private fun star(p: Path, cx: Float, cy: Float, r: Float) {
        p.reset()
        for (i in 0 until 16) {
            val a = i * (PI / 8).toFloat() - (PI / 2).toFloat()
            val rr = if (i % 2 == 0) r else r * 0.6f
            val x = cx + cos(a) * rr; val y = cy + sin(a) * rr
            if (i == 0) p.moveTo(x, y) else p.lineTo(x, y)
        }
        p.close()
    }

    private fun diamond(p: Path, cx: Float, cy: Float, r: Float) {
        p.reset(); p.moveTo(cx, cy - r); p.lineTo(cx + r, cy); p.lineTo(cx, cy + r); p.lineTo(cx - r, cy); p.close()
    }

    /** Şəbəkə: səkkizguşəli ulduzlar + romblar, daim təkrarlanan və yavaş sürüşən tor */
    private fun sebeke(c: Canvas, t: Float) {
        val s = w / 3.0f
        val ox = (t * 9f) % s
        val oy = (t * 5f) % s
        val cols = (w / s).toInt() + 2
        val rows = (h / s).toInt() + 2
        lp.strokeWidth = w * 0.0035f
        for (r in -1..rows) for (q in -1..cols) {
            val cx = q * s + ox; val cy = r * s + oy
            val pulse = sin(t * 0.9f + q * 0.8f + r * 0.6f)
            // rombvari çərçivə
            path.reset()
            path.moveTo(cx, cy + s / 2); path.lineTo(cx + s / 2, cy); path.lineTo(cx + s, cy + s / 2); path.lineTo(cx + s / 2, cy + s); path.close()
            lp.color = pal.line; lp.alpha = 130
            c.drawPath(path, lp)
            // səkkizguşəli ulduz
            star(path, cx, cy, s * 0.36f)
            fp.color = pal.line; fp.alpha = (35 + 30 * pulse).toInt().coerceIn(0, 255)
            c.drawPath(path, fp)
            lp.color = pal.acc; lp.alpha = 170
            c.drawPath(path, lp)
            // mərkəzdəki kiçik romb
            diamond(path, cx + s / 2, cy + s / 2, s * 0.11f)
            fp.color = pal.acc; fp.alpha = (110 + 90 * pulse).toInt().coerceIn(0, 255)
            c.drawPath(path, fp)
        }
    }

    /** Buta (badam) naxışı */
    private fun buta(c: Canvas, cx: Float, cy: Float, r: Float, rot: Float, a: Int) {
        c.save(); c.translate(cx, cy); c.rotate(rot); c.scale(r, r)
        bp.reset()
        bp.moveTo(0f, -1f)
        bp.cubicTo(0.2f, -0.5f, 0.95f, -0.1f, 0.8f, 0.45f)
        bp.cubicTo(0.65f, 0.95f, -0.2f, 1.05f, -0.6f, 0.65f)
        bp.cubicTo(-0.95f, 0.3f, -0.6f, -0.4f, 0f, -1f)
        bp.close()
        fp.color = pal.line; fp.alpha = a / 3
        c.drawPath(bp, fp)
        lp.color = pal.acc; lp.alpha = a; lp.strokeWidth = w * 0.004f / r
        c.drawPath(bp, lp)
        c.scale(0.55f, 0.55f)
        lp.color = pal.line; lp.strokeWidth = w * 0.004f / (r * 0.55f)
        c.drawPath(bp, lp)
        fp.color = pal.acc; fp.alpha = a
        c.drawCircle(0.1f, 0.25f, 0.13f, fp)
        c.restore()
    }

    /** Xalça: buta cərgələri, mərkəzi gül (medalyon) və hərəkət edən haşiyə */
    private fun xalca(c: Canvas, t: Float) {
        val s = w / 3.6f
        val rowH = s * 0.95f
        val oy = (t * 7f) % (rowH * 2f)
        val rows = (h / rowH).toInt() + 4
        val cols = (w / s).toInt() + 3
        for (r in -3..rows) for (q in -1..cols) {
            val cx = q * s + (if (r.mod(2) == 0) 0f else s / 2f)
            val cy = r * rowH + oy - rowH
            val pulse = (170 + 60 * sin(t * 0.7f + q * 0.5f + r * 0.9f)).toInt().coerceIn(0, 255)
            buta(c, cx, cy, s * 0.30f, if ((q + r).mod(2) == 0) -28f else 28f, pulse)
            diamond(path, cx + s / 2f, cy + rowH / 2f, s * 0.06f)
            fp.color = pal.acc; fp.alpha = 120
            c.drawPath(path, fp)
        }
        // mərkəzi gül
        val mx = w / 2f
        lp.color = pal.acc; lp.strokeWidth = w * 0.004f
        for (k in 0..2) {
            c.save()
            c.rotate(t * 5f * (if (k % 2 == 0) 1f else -1f), mx, my)
            star(path, mx, my, w * (0.46f - 0.09f * k))
            lp.alpha = 150 - k * 30
            c.drawPath(path, lp)
            c.restore()
        }
        // haşiyə
        val a = w * 0.03f; val bw = w * 0.07f
        val wf = w.toFloat(); val hf = h.toFloat()
        bp.reset(); bp.fillType = Path.FillType.EVEN_ODD
        bp.addRect(a, a, wf - a, hf - a, Path.Direction.CW)
        bp.addRect(a + bw, a + bw, wf - a - bw, hf - a - bw, Path.Direction.CW)
        fp.color = pal.bg1; fp.alpha = 238
        c.drawPath(bp, fp)
        bp.fillType = Path.FillType.WINDING
        lp.color = pal.acc; lp.alpha = 200; lp.strokeWidth = w * 0.004f
        c.drawRect(a, a, wf - a, hf - a, lp)
        c.drawRect(a + bw, a + bw, wf - a - bw, hf - a - bw, lp)
        val off = (t * 14f) % bw
        val dr = bw * 0.28f
        fp.color = pal.acc; fp.alpha = 210
        var x = a + bw / 2f - bw + off
        while (x < wf - a - bw / 2f) {
            if (x >= a + bw / 2f) {
                diamond(path, x, a + bw / 2f, dr); c.drawPath(path, fp)
                val xb = wf - x
                diamond(path, xb, hf - a - bw / 2f, dr); c.drawPath(path, fp)
            }
            x += bw
        }
        var y = a + bw / 2f - bw + off
        while (y < hf - a - bw / 2f) {
            if (y >= a + bw / 2f) {
                diamond(path, wf - a - bw / 2f, y, dr); c.drawPath(path, fp)
                val yl = hf - y
                diamond(path, a + bw / 2f, yl, dr); c.drawPath(path, fp)
            }
            y += bw
        }
    }

    private fun text(c: Canvas) {
        val wf = w.toFloat(); val hf = h.toFloat()
        val cx = wf / 2f
        val base = hf * 0.42f
        c.drawText(topStr, cx, base - wf * 0.40f * 0.80f, topPaint)
        c.drawText(dayStr, cx, base, numPaint)
        c.drawText(monStr, cx, base + wf * 0.12f, monPaint)
        if (layouts.isEmpty()) return
        val m = wf * 0.08f
        val gap = wf * 0.04f
        val total = layouts.sumOf { it.height }.toFloat() + gap * (layouts.size - 1)
        val bottom = hf * 0.90f
        var y = bottom - total
        c.drawRoundRect(RectF(m * 0.6f, y - wf * 0.04f, wf - m * 0.6f, bottom + wf * 0.03f), wf * 0.03f, wf * 0.03f, panel)
        for (i in layouts.indices) {
            val l = layouts[i]
            if (evs[i].year > 0) c.drawText(evs[i].year.toString(), m, y + yrPaint.textSize, yrPaint)
            c.save(); c.translate(m + wf * 0.17f, y); l.draw(c); c.restore()
            y += l.height + gap
        }
    }
}
