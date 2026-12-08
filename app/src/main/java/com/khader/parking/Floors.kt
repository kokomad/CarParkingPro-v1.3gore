package com.khader.parking

import android.graphics.Bitmap
import android.graphics.Color
import kotlin.math.*

/** Arena floor look: texture tile, world size of one tile, edge band colour and bay-line colour. */
class FloorStyle(
    val name: String, val tile: Int, val scale: Float, val band: Int, val bandW: Float, val bay: Int
)

/** Procedural floor textures inspired by the attached wallpapers (all tileable). */
object Floors {
    val styles = listOf(
        FloorStyle("أسفلت", 0, 8f, col(0xFFD9A21B), 0.14f, col(0x99FFFFFF)),
        FloorStyle("جدار أزرق", 1, 16f, col(0xFF29B6F6), 0.3f, col(0x99FFFFFF)),
        FloorStyle("ألياف كربون", 2, 6.4f, col(0xFFFF7A1A), 0.9f, col(0xAAFFFFFF)),
        FloorStyle("جلد وذهب", 3, 8f, col(0xFFD4A53A), 0.7f, col(0xAAF3E2B0)),
        FloorStyle("أحمر داكن", 4, 20f, col(0xFFFF2A2A), 0.5f, col(0xAAFFFFFF)),
        FloorStyle("حلبة زرقاء", 5, 24f, col(0xFFF2F4F8), 1.0f, col(0xCCFFFFFF)),
        FloorStyle("برتقالي", 6, 24f, col(0xFFDADAD4), 0.55f, col(0xCCFFFFFF)),
        FloorStyle("ثلج", 7, 20f, col(0xFFE53935), 0.5f, col(0xCC10161E)),
        FloorStyle("بحر القمر", 8, 12f, col(0xFFD32F2F), 0.35f, col(0xAAFFFFFF)),
        FloorStyle("حمم وبرق", 9, 14f, col(0xFFFF6A1A), 0.4f, col(0xAAFFFFFF)),
        FloorStyle("رمال زن", 10, 12f, col(0xFFB71C1C), 0.6f, col(0xCCFFFFFF)),
        FloorStyle("نيون أخضر", 11, 8f, col(0xFF76D14A), 0.8f, col(0xAAFFFFFF)),
        FloorStyle("نيون أزرق", 11, 8f, col(0xFF42B8FF), 0.8f, col(0xAAFFFFFF)),
        FloorStyle("نيون ذهبي", 11, 8f, col(0xFFFFB84D), 0.8f, col(0xAAFFFFFF))
    )

    private val order = intArrayOf(0, 11, 1, 3, 2, 4, 5, 6, 7, 8, 9, 10, 12)

    /** floor style of level i: a new world every four levels. */
    fun forLevel(i: Int): Int = if (i >= 50) 13 else order[(i / 4).coerceAtMost(order.size - 1)]

    private val cache = HashMap<Int, Bitmap>()

    fun tile(id: Int): Bitmap = cache.getOrPut(id) { build(id) }

    // ---- tileable value noise ----
    private fun hsh(ix: Int, iy: Int, seed: Int): Float {
        var h = ix * 374761393 + iy * 668265263 + seed * 1442695041
        h = (h xor (h ushr 13)) * 1274126177
        h = h xor (h ushr 16)
        return (h and 0xFFFF) / 65535f
    }

    private fun g(a: Int, b: Int, nx: Int, ny: Int, seed: Int) = hsh(Math.floorMod(a, nx), Math.floorMod(b, ny), seed)

    private fun noise(u: Float, v: Float, nx: Int, ny: Int, seed: Int): Float {
        val x = u * nx; val y = v * ny
        val xi = floor(x).toInt(); val yi = floor(y).toInt()
        var fx = x - xi; var fy = y - yi
        fx = fx * fx * (3f - 2f * fx); fy = fy * fy * (3f - 2f * fy)
        val a = g(xi, yi, nx, ny, seed); val b = g(xi + 1, yi, nx, ny, seed)
        val c = g(xi, yi + 1, nx, ny, seed); val d = g(xi + 1, yi + 1, nx, ny, seed)
        val top = a + (b - a) * fx; val bot = c + (d - c) * fx
        return top + (bot - top) * fy
    }

    private fun fbm(u: Float, v: Float, nx: Int, ny: Int, oct: Int, seed: Int): Float {
        var s = 0f; var a = 1f; var tot = 0f
        for (o in 0 until oct) { s += a * noise(u, v, nx shl o, ny shl o, seed + o * 17); tot += a; a *= 0.5f }
        return s / tot
    }

    private fun sm(a: Float, b: Float, x: Float): Float {
        val t = ((x - a) / (b - a)).coerceIn(0f, 1f); return t * t * (3f - 2f * t)
    }

    private fun lerp(a: Float, b: Float, t: Float) = a + (b - a) * t

    private fun grain(px: Int, py: Int, seed: Int, amp: Float) = (hsh(px, py, seed) - 0.5f) * 2f * amp

    private fun sizeOf(id: Int) = if (id == 1 || id == 7) 512 else 256

    private fun build(id: Int): Bitmap {
        val n = sizeOf(id)
        val px = IntArray(n * n)
        val o = FloatArray(3)
        for (py in 0 until n) for (pxx in 0 until n) {
            val u = (pxx + 0.5f) / n; val v = (py + 0.5f) / n
            pixel(id, n, pxx, py, u, v, o)
            px[py * n + pxx] = Color.rgb(o[0].coerceIn(0f, 255f).toInt(), o[1].coerceIn(0f, 255f).toInt(), o[2].coerceIn(0f, 255f).toInt())
        }
        val bmp = Bitmap.createBitmap(n, n, Bitmap.Config.ARGB_8888)
        bmp.setPixels(px, 0, n, 0, 0, n, n)
        return bmp
    }

    private fun mix3(o: FloatArray, r0: Float, g0: Float, b0: Float, r1: Float, g1: Float, b1: Float, t: Float) {
        o[0] = lerp(r0, r1, t); o[1] = lerp(g0, g1, t); o[2] = lerp(b0, b1, t)
    }

    private fun flat(o: FloatArray, r: Float, gg: Float, b: Float, px: Int, py: Int, u: Float, v: Float, seed: Int) {
        val k = 0.92f + 0.16f * fbm(u, v, 2, 2, 3, seed)
        val gr = grain(px, py, seed + 1, 4f)
        o[0] = r * k + gr; o[1] = gg * k + gr; o[2] = b * k + gr
    }

    private fun pixel(id: Int, n: Int, px: Int, py: Int, u: Float, v: Float, o: FloatArray) {
        when (id) {
            1 -> { // blue plaster wall, half in shadow
                val nb = fbm(u, v, 2, 2, 3, 11); val nd = fbm(u, v, 8, 8, 3, 12)
                val m = sm(0.30f, 0.70f, nb + (nd - 0.5f) * 0.40f)
                val b = fbm(u, v, 40, 40, 4, 13)
                val b2 = fbm((u + 1f / n) % 1f, (v + 1f / n) % 1f, 40, 40, 4, 13)
                val rel = (b - b2) * 14f
                val t = sm(0.25f, 0.8f, b); val t2 = sm(0.2f, 0.9f, b)
                val br = lerp(8f, 52f, t); val bg = lerp(78f, 178f, t); val bb = lerp(128f, 236f, t)
                val dr = lerp(3f, 18f, t2); val dg = lerp(7f, 30f, t2); val db = lerp(12f, 42f, t2)
                o[0] = lerp(dr, br, m) + rel * m * 0.6f
                o[1] = lerp(dg, bg, m) + rel * m * 1.0f
                o[2] = lerp(db, bb, m) + rel * m * 1.2f
            }
            2 -> { // carbon fibre twill
                val ev = ((px / 8) + (py / 8)) % 2 == 0
                val t = ((px % 8) + (py % 8)) / 14f
                val k = if (ev) t else 1f - t
                val gg = fbm(u, v, 3, 3, 2, 21)
                val c = (16f + 46f * k) * (0.75f + 0.6f * gg)
                o[0] = c; o[1] = c + 1f; o[2] = c + 3f
            }
            3 -> { // dark leather
                val a = fbm(u, v, 48, 48, 4, 31); val b = fbm(u, v, 5, 5, 2, 32)
                val cells = abs(noise(u, v, 64, 64, 33) - 0.5f)
                val c = (20f + 34f * a + 14f * sm(0f, 0.5f, cells)) * (0.72f + 0.7f * b)
                o[0] = c; o[1] = c + 1f; o[2] = c + 4f
            }
            4 -> { // deep red
                val t = sm(0.3f, 0.72f, fbm(u, v, 2, 2, 3, 41))
                val gr = grain(px, py, 42, 3f)
                mix3(o, 38f, 0f, 0f, 150f, 0f, 8f, t)
                o[0] += gr; o[2] += gr * 0.3f
            }
            5 -> flat(o, 0f, 40f, 176f, px, py, u, v, 101)
            6 -> flat(o, 255f, 88f, 0f, px, py, u, v, 111)
            7 -> { // night snow with dark rock
                val nn = fbm(u, v, 4, 4, 5, 51)
                val m = sm(0.34f, 0.62f, nn)
                val gg = fbm(u, v, 24, 24, 4, 52)
                val ts = sm(0.2f, 0.85f, gg)
                val sr = lerp(148f, 238f, ts); val sg = lerp(166f, 242f, ts); val sb = lerp(196f, 248f, ts)
                val rr = lerp(20f, 48f, gg); val rg = lerp(22f, 50f, gg); val rb = lerp(30f, 60f, gg)
                val sp = if (hsh(px, py, 53) > 0.992f) 60f * m else 0f
                o[0] = lerp(rr, sr, m) + sp; o[1] = lerp(rg, sg, m) + sp; o[2] = lerp(rb, sb, m) + sp
            }
            8 -> { // black sea with red moon glints
                val w = fbm(u, v, 5, 40, 4, 61)
                val bt = fbm(u, v, 3, 3, 2, 62)
                val gl = sm(0.60f, 0.78f, w); val sp = sm(0.80f, 0.9f, w)
                o[0] = lerp(3f, 14f, bt) + gl * 150f + sp * 105f
                o[1] = lerp(4f, 16f, bt) + gl * 10f + sp * 170f
                o[2] = lerp(8f, 24f, bt) + gl * 14f + sp * 150f
            }
            9 -> { // dark rock with glowing lightning cracks
                val gg = fbm(u, v, 8, 8, 5, 71)
                val r = fbm(u, v, 3, 3, 5, 72); val ridge = 1f - abs(2f * r - 1f)
                val r2 = fbm(u, v, 7, 7, 4, 73); val ridge2 = 1f - abs(2f * r2 - 1f)
                val glow = ridge.pow(22f); val core = ridge.pow(70f); val halo = ridge.pow(5f)
                val glow2 = ridge2.pow(30f) * 0.4f
                o[0] = lerp(12f, 46f, gg) + halo * 46f + (glow + glow2) * 235f + core * 20f
                o[1] = lerp(11f, 44f, gg) + halo * 3f + (glow + glow2) * 38f + core * 150f
                o[2] = lerp(16f, 56f, gg) + (glow + glow2) * 6f + core * 60f
            }
            10 -> { // raked grey sand with a red stream
                val wob = fbm(u, v, 3, 3, 3, 81)
                val ph = v * 32f + (wob - 0.5f) * 5f
                val s = 0.5f + 0.5f * sin(2f * PI.toFloat() * ph)
                val gg = fbm(u, v, 60, 60, 2, 82)
                val base = 60f + 110f * (0.35f + 0.65f * s) * (0.8f + 0.4f * gg)
                var r = base; var g2 = base; var b = base * 1.04f
                val yc = 0.5f + 0.13f * sin(2f * PI.toFloat() * u)
                val d = abs(v - yc); val w = 0.05f
                val band = sm(w, w * 0.7f, d); val rim = sm(w * 1.5f, w, d)
                val rf = fbm(u, v, 6, 6, 2, 83)
                val q = (v - yc + 0.012f) / 0.008f
                val hl = exp(-q * q)
                r *= 1f - rim * 0.65f; g2 *= 1f - rim * 0.65f; b *= 1f - rim * 0.65f
                val rr = lerp(96f, 235f, rf) + hl * 140f; val rg = lerp(2f, 28f, rf) + hl * 90f; val rb = lerp(4f, 16f, rf) + hl * 80f
                o[0] = r * (1f - band) + rr * band; o[1] = g2 * (1f - band) + rg * band; o[2] = b * (1f - band) + rb * band
            }
            else -> { // dark charcoal studio floor (neon variants)
                val c = 22f + 5f * fbm(u, v, 3, 3, 3, 91) + grain(px, py, 92, 2f)
                o[0] = c; o[1] = c; o[2] = c
            }
        }
    }
}
