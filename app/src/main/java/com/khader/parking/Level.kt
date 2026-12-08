package com.khader.parking

import kotlin.math.*

fun col(v: Long): Int = v.toInt()
fun withA(c: Int, a: Int): Int = (c and 0x00FFFFFF) or (a.coerceIn(0, 255) shl 24)

enum class Kind { WALL, CAR, CONE, BARREL, TREE }

class Obs(
    val kind: Kind, val x: Float, val y: Float, val w: Float, val h: Float, val a: Float = 0f,
    val color: Int = 0, val ax: Float = 0f, val ay: Float = 0f, val spd: Float = 0f, val ph: Float = 0f
) {
    var cx = x
    var cy = y
    val moving: Boolean get() = spd != 0f
    fun update(t: Float) {
        if (spd != 0f) {
            val s = sin(t * spd + ph)
            cx = x + ax * s; cy = y + ay * s
        } else { cx = x; cy = y }
    }
}

class Slot(val x: Float, val y: Float, val w: Float, val h: Float, val a: Float)

class Level(
    val name: String, val hint: String, val w: Float, val h: Float,
    val sx: Float, val sy: Float, val sa: Float, val slot: Slot, val par: Int, val obs: List<Obs>, val theme: Int = 0
) {
    /** index into Floors.styles (arena floor look) */
    var floor = 0
}

object Levels {
    private val P = Math.PI.toFloat()
    private val Q = P / 2f

    private class B(val w: Float, val h: Float) {
        val o = ArrayList<Obs>()
        init {
            o.add(Obs(Kind.WALL, w / 2, -0.5f, w + 2f, 1f, 0f, 1))
            o.add(Obs(Kind.WALL, w / 2, h + 0.5f, w + 2f, 1f, 0f, 1))
            o.add(Obs(Kind.WALL, -0.5f, h / 2, 1f, h + 2f, 0f, 1))
            o.add(Obs(Kind.WALL, w + 0.5f, h / 2, 1f, h + 2f, 0f, 1))
        }
        fun wall(x1: Float, y1: Float, x2: Float, y2: Float, t: Float = 0.7f) {
            o.add(Obs(Kind.WALL, (x1 + x2) / 2, (y1 + y2) / 2, hypot(x2 - x1, y2 - y1), t, atan2(y2 - y1, x2 - x1), 0))
        }
        fun car(x: Float, y: Float, a: Float, c: Int) { o.add(Obs(Kind.CAR, x, y, 4.4f, 1.8f, a, c)) }
        fun cone(x: Float, y: Float) { o.add(Obs(Kind.CONE, x, y, 0.55f, 0.55f)) }
        fun barrel(x: Float, y: Float, c: Int = 0) { o.add(Obs(Kind.BARREL, x, y, 0.9f, 0.9f, 0f, c)) }
        fun tree(x: Float, y: Float) { o.add(Obs(Kind.TREE, x, y, 1.6f, 1.6f)) }
        fun mover(x: Float, y: Float, a: Float, c: Int, ax: Float, ay: Float, spd: Float, ph: Float) {
            o.add(Obs(Kind.CAR, x, y, 4.4f, 1.8f, a, c, ax, ay, spd, ph))
        }
        fun bays(y: Float, a: Float, x0: Float, x1: Float, pitch: Float, skip: Float) {
            val n = floor((x1 - x0) / pitch + 0.001f).toInt()
            for (i in 0..n) { val x = x0 + i * pitch; if (abs(x - skip) > 0.05f) car(x, y, a, i * 3 + 1) }
        }
        fun baysV(x: Float, a: Float, y0: Float, y1: Float, pitch: Float, skip: Float) {
            val n = floor((y1 - y0) / pitch + 0.001f).toInt()
            for (i in 0..n) { val y = y0 + i * pitch; if (abs(y - skip) > 0.05f) car(x, y, a, i * 3 + 2) }
        }
    }

    private fun make(
        name: String, hint: String, w: Float, h: Float, sx: Float, sy: Float, sa: Float,
        slot: Slot, par: Int, theme: Int = 0, f: B.() -> Unit
    ): Level {
        val b = B(w, h); b.f()
        return Level(name, hint, w, h, sx, sy, sa, slot, par, b.o, theme)
    }

    val all: List<Level> = listOf(
        make("البداية", "اضغط البنزين وانعطف بالأسهم ثم اركن داخل المستطيل الأخضر", 44f, 26f, 5f, 13f, 0f,
            Slot(35f, 13f, 5.8f, 3.2f, 0f), 30) {
            cone(18f, 9f); cone(18f, 17f); cone(24f, 13f); tree(30f, 4.5f); tree(30f, 21.5f)
        },
        make("الركن العمودي", "ادخل بالسيارة إلى الفراغ بين السيارتين", 46f, 28f, 8f, 19f, 0f,
            Slot(23f, 7f, 5.6f, 2.8f, Q), 40) {
            wall(0f, 3f, 46f, 3f, 0.8f)
            bays(7f, Q, 23f - 12.75f, 23f + 12.75f, 2.55f, 23f)
            bays(25f, -Q, 14f, 44f, 2.55f, -99f)
            cone(15f, 13f); cone(33f, 14f); tree(40f, 17f)
        },
        make("الركن الموازي", "تقدّم قليلًا ثم ارجع للخلف إلى الفراغ بجانب الرصيف", 50f, 24f, 8f, 12f, 0f,
            Slot(25f, 4.4f, 6.2f, 2.7f, 0f), 45) {
            wall(0f, 1.5f, 50f, 1.5f, 1f)
            listOf(9.95f, 14.75f, 19.55f, 30.45f, 35.25f, 40.05f, 44.85f).forEachIndexed { i, x -> car(x, 4.4f, 0f, i * 3 + 1) }
            listOf(12f, 20f, 34f, 42f).forEachIndexed { i, x -> car(x, 19.6f, P, i * 3 + 2) }
        },
        make("سلالم المخاريط", "تعرّج بين المخاريط ثم اركن بين السيارتين", 52f, 30f, 5f, 15f, 0f,
            Slot(44.5f, 15f, 5.6f, 2.8f, 0f), 55) {
            wall(49.2f, 0f, 49.2f, 30f, 0.8f)
            baysV(44.5f, 0f, 15f - 12.75f, 15f + 12.75f, 2.55f, 15f)
            wall(10f, 9.5f, 38f, 9.5f, 0.7f); wall(10f, 20.5f, 38f, 20.5f, 0.7f)
            cone(13f, 15f); cone(19f, 15f); cone(25f, 15f); cone(31f, 15f); cone(37f, 15f)
        },
        make("الكراج", "ادخل الكراج واركن عند الجدار الخلفي", 50f, 30f, 8f, 24f, 0f,
            Slot(44f, 15.5f, 5.6f, 3.0f, 0f), 50) {
            wall(33f, 10.8f, 49.6f, 10.8f, 0.8f); wall(33f, 20.2f, 49.6f, 20.2f, 0.8f)
            wall(49.4f, 10f, 49.4f, 21f, 1f)
            barrel(35.5f, 12.3f, 0); barrel(35.5f, 18.7f, 1); barrel(47.8f, 12f, 1); barrel(47.8f, 19f, 0)
            listOf(8f, 14f, 20f).forEachIndexed { i, x -> car(x, 5f, Q, i * 3 + 1) }
            tree(26f, 14f); cone(20f, 24f)
        },
        make("الركن المائل", "اركن بزاوية داخل الفراغ المائل", 52f, 30f, 6f, 22f, 0f,
            Slot(26f, 9f, 5.6f, 2.8f, 1.0f), 50) {
            wall(0f, 3.3f, 52f, 3.3f, 1f)
            bays(9f, 1.0f, 26f - 6 * 3.03f, 26f + 6 * 3.03f, 3.03f, 26f)
            bays(27.5f, -Q, 10f, 46f, 2.55f, -99f)
            tree(42f, 17f); cone(18f, 18f)
        },
        make("الفراغ الضيق", "فراغ أصغر وعقبات أكثر... تمهّل", 50f, 24f, 7f, 12f, 0f,
            Slot(25f, 4.4f, 5.5f, 2.5f, 0f), 50) {
            wall(0f, 1.5f, 50f, 1.5f, 1f)
            listOf(10.3f, 15.1f, 19.9f, 30.1f, 34.9f, 39.7f, 44.5f).forEachIndexed { i, x -> car(x, 4.4f, 0f, i * 3 + 1) }
            listOf(10f, 18f, 26f, 36f, 44f).forEachIndexed { i, x -> car(x, 19.6f, P, i * 3 + 2) }
            tree(14f, 11f); barrel(28f, 9f, 1); barrel(40f, 12f, 0); tree(20f, 15f)
        },
        make("حركة المرور", "انتبه للسيارات المتحركة واعبر في الوقت المناسب", 56f, 30f, 5f, 24f, 0f,
            Slot(46f, 7f, 5.6f, 2.8f, Q), 60) {
            wall(30f, 3f, 56f, 3f, 0.8f)
            bays(7f, Q, 46f - 10.2f, 46f + 7.65f, 2.55f, 46f)
            mover(20f, 17f, Q, 0, 0f, 7f, 0.9f, 0f)
            mover(31f, 17f, -Q, 4, 0f, 7f, 0.8f, P)
            cone(12f, 20f); cone(12f, 28f); tree(42f, 20f); tree(50f, 22f)
        },
        make("الزقاق الضيق", "اعبر الممر الضيق بحذر دون لمس الجدران", 58f, 30f, 4f, 15.6f, 0f,
            Slot(46f, 21f, 5.6f, 2.8f, Q), 60) {
            wall(10f, 13f, 34f, 13f, 0.8f); wall(10f, 18.2f, 34f, 18.2f, 0.8f)
            barrel(18f, 14.2f, 0); barrel(26f, 17f, 1); barrel(31f, 14.3f, 0)
            wall(34f, 25.4f, 58f, 25.4f, 0.8f)
            bays(21f, Q, 46f - 10.2f, 46f + 10.2f, 2.55f, 46f)
            tree(40f, 8f); tree(52f, 10f)
        },
        make("الموقف المزدحم", "ابحث عن المكان الفارغ بين السيارات المصطفة", 60f, 34f, 4f, 17f, 0f,
            Slot(30f, 7f, 5.6f, 2.8f, Q), 65) {
            wall(0f, 3f, 60f, 3f, 0.8f)
            bays(7f, Q, 30f - 11f * 2.55f, 30f + 11f * 2.55f, 2.55f, 30f)
            bays(27f, -Q, 2.55f, 57f, 2.55f, -99f)
            tree(20f, 12f); tree(42f, 22f); barrel(12f, 21f, 1); barrel(50f, 12f, 0)
            car(36f, 17f, 0f, 5); car(14f, 15f, P, 2)
        },
        make("تحدي المناورة", "مخاريط وسيارات متحركة وفراغ ضيق", 60f, 34f, 4f, 19f, 0f,
            Slot(50f, 7f, 5.6f, 2.55f, Q), 75) {
            wall(30f, 3f, 60f, 3f, 0.8f)
            bays(7f, Q, 50f - 9.6f, 50f + 7.2f, 2.4f, 50f)
            cone(10f, 17f); cone(14f, 22f); cone(18f, 17f); cone(22f, 22f)
            mover(30f, 19f, Q, 2, 0f, 8f, 0.9f, 0f)
            mover(41f, 17f, 0f, 6, 5f, 0f, 0.8f, 1.5f)
            barrel(36f, 28f, 1); barrel(46f, 26f, 0); tree(54f, 20f)
        },
        make("المحترف", "فراغ ضيق وحركة مرور... أثبت مهارتك", 64f, 34f, 4f, 24f, 0f,
            Slot(46f, 4.4f, 5.4f, 2.4f, 0f), 80) {
            wall(0f, 1.4f, 64f, 1.4f, 1f)
            listOf(31.35f, 36.15f, 40.95f, 51.05f, 55.85f, 60.65f).forEachIndexed { i, x -> car(x, 4.4f, 0f, i * 3 + 1) }
            listOf(26f, 31f, 36f, 41f, 46f, 51f, 56f, 61f).forEachIndexed { i, x -> car(x, 14.2f, P, i * 3 + 2) }
            mover(20f, 9.5f, 0f, 3, 10f, 0f, 0.7f, 0f)
            barrel(40f, 9f, 1); barrel(52f, 10f, 0)
            tree(10f, 20f); cone(14f, 28f); cone(30f, 24f); tree(44f, 26f)
        },
        make("الحي القديم", "اركن بين السيارتين وتجنّب المخاريط", 54f, 30f, 5f, 22f, 0f,
            Slot(30f, 7f, 5.6f, 2.8f, Q), 45, 1) {
            wall(0f, 3f, 54f, 3f, 0.8f)
            bays(7f, Q, 19.8f, 40.2f, 2.55f, 30f)
            bays(27.5f, -Q, 6f, 50f, 2.55f, -99f)
            tree(14f, 14f)
            tree(44f, 16f)
            cone(22f, 17f)
            cone(38f, 13f)
        },
        make("الأعمدة", "تعرّج بين الأعمدة ثم اركن في الفراغ", 56f, 30f, 5f, 24f, 0f,
            Slot(48f, 7f, 5.6f, 2.8f, Q), 55) {
            wall(30f, 3f, 56f, 3f, 0.8f)
            bays(7f, Q, 37.8f, 55.65f, 2.55f, 48f)
            wall(14f, 11.3f, 14f, 12.7f, 1.4f)
            wall(14f, 19.3f, 14f, 20.7f, 1.4f)
            wall(24f, 11.3f, 24f, 12.7f, 1.4f)
            wall(24f, 19.3f, 24f, 20.7f, 1.4f)
            wall(34f, 11.3f, 34f, 12.7f, 1.4f)
            wall(34f, 19.3f, 34f, 20.7f, 1.4f)
            barrel(42f, 15f, 1)
            barrel(52f, 18f, 0)
            cone(28f, 26f)
            tree(8f, 10f)
        },
        make("ركن الليل", "الرؤية ضعيفة... شغّل الأضواء واركن بهدوء", 50f, 24f, 6f, 12f, 0f,
            Slot(25f, 4.4f, 5.7f, 2.6f, 0f), 50, 2) {
            wall(0f, 1.5f, 50f, 1.5f, 1f)
            car(10.05f, 4.4f, 0f, 1)
            car(14.85f, 4.4f, 0f, 4)
            car(19.65f, 4.4f, 0f, 7)
            car(30.35f, 4.4f, 0f, 10)
            car(35.15f, 4.4f, 0f, 13)
            car(39.95f, 4.4f, 0f, 16)
            car(44.75f, 4.4f, 0f, 19)
            car(12f, 19.6f, P, 2)
            car(20f, 19.6f, P, 5)
            car(34f, 19.6f, P, 8)
            car(42f, 19.6f, P, 11)
            barrel(28f, 10f, 1)
            barrel(40f, 12f, 0)
            cone(16f, 12f)
            tree(46f, 12f)
        },
        make("الزاوية المائلة", "الرصيف مبلّل... اركن بزاوية بحذر", 54f, 30f, 48f, 20f, P,
            Slot(28f, 9f, 5.6f, 2.8f, 2.14f), 50, 3) {
            wall(0f, 3.3f, 54f, 3.3f, 1f)
            bays(9f, 2.14f, 9.82f, 46.18f, 3.03f, 28f)
            bays(27.5f, -Q, 6f, 50f, 2.55f, -99f)
            tree(10f, 17f)
            cone(36f, 18f)
        },
        make("شارع مزدوج", "اعبر بين السيارات المتحركة", 60f, 34f, 5f, 26f, 0f,
            Slot(50f, 7f, 5.6f, 2.6f, Q), 65) {
            wall(30f, 3f, 60f, 3f, 0.8f)
            bays(7f, Q, 40.4f, 57.2f, 2.4f, 50f)
            mover(20f, 17f, Q, 0, 0f, 7f, 0.9f, 0f)
            mover(31f, 17f, -Q, 4, 0f, 7f, 0.8f, P)
            mover(44f, 14f, 0f, 6, 6f, 0f, 0.7f, 1.5f)
            tree(10f, 12f)
            barrel(24f, 29f, 1)
            cone(10f, 30f)
        },
        make("الدوّار", "دُر حول الجزيرة ثم اركن عند الجدار", 60f, 34f, 5f, 17f, 0f,
            Slot(55f, 17f, 5.6f, 2.8f, 0f), 60, 1) {
            wall(22f, 17f, 38f, 17f, 14f)
            wall(59.2f, 0f, 59.2f, 34f, 0.8f)
            baysV(55f, 0f, 4.25f, 29.75f, 2.55f, 17f)
            mover(46f, 17f, Q, 3, 0f, 12f, 0.6f, 0f)
            cone(46f, 6f)
            cone(46f, 28f)
            tree(10f, 6f)
            tree(10f, 28f)
        },
        make("ممر البراميل", "تعرّج بين البراميل ثم اركن بالأعلى", 58f, 30f, 4f, 15.6f, 0f,
            Slot(46f, 7f, 5.6f, 2.6f, Q), 65, 2) {
            wall(10f, 13f, 34f, 13f, 0.8f)
            wall(10f, 18.2f, 34f, 18.2f, 0.8f)
            barrel(16f, 14.3f, 0)
            barrel(21f, 17f, 1)
            barrel(26f, 14.3f, 0)
            barrel(31f, 17f, 1)
            wall(34f, 3f, 58f, 3f, 0.8f)
            bays(7f, Q, 35.8f, 56.2f, 2.55f, 46f)
            tree(40f, 26f)
            tree(52f, 24f)
            cone(44f, 14f)
            cone(50f, 17f)
            mover(46f, 22f, 0f, 5, 6f, 0f, 0.7f, 0f)
        },
        make("الازدحام الكبير", "موقف مليء بالسيارات... ابحث عن الفراغ", 64f, 34f, 4f, 17f, 0f,
            Slot(40f, 7f, 5.6f, 2.6f, Q), 70, 1) {
            wall(0f, 3f, 64f, 3f, 0.8f)
            bays(7f, Q, 2.5f, 61.5f, 2.5f, 40f)
            bays(27f, -Q, 2.5f, 61.5f, 2.5f, -99f)
            mover(24f, 17f, Q, 3, 0f, 5f, 0.9f, 0f)
            mover(48f, 17f, -Q, 6, 0f, 5f, 0.8f, P)
            barrel(14f, 14f, 1)
            barrel(34f, 20f, 0)
            tree(58f, 17f)
        },
        make("التوازي القاسي", "فراغ ضيق جدًا وسيارة تعبر في الممر", 60f, 24f, 6f, 12f, 0f,
            Slot(30f, 4.4f, 5.4f, 2.5f, 0f), 70, 2) {
            wall(0f, 1.5f, 60f, 1.5f, 1f)
            car(10.55f, 4.4f, 0f, 1)
            car(15.35f, 4.4f, 0f, 4)
            car(20.15f, 4.4f, 0f, 7)
            car(24.95f, 4.4f, 0f, 10)
            car(35.05f, 4.4f, 0f, 13)
            car(39.85f, 4.4f, 0f, 16)
            car(44.65f, 4.4f, 0f, 19)
            car(49.45f, 4.4f, 0f, 22)
            car(54.25f, 4.4f, 0f, 25)
            car(10f, 19.6f, P, 2)
            car(18f, 19.6f, P, 5)
            car(26f, 19.6f, P, 8)
            car(36f, 19.6f, P, 11)
            car(44f, 19.6f, P, 14)
            car(52f, 19.6f, P, 17)
            mover(32f, 12f, 0f, 2, 9f, 0f, 0.7f, 0f)
            barrel(46f, 12f, 1)
            tree(14f, 13f)
        },
        make("المتاهة", "اتبع الممرات المتعرجة حتى تصل إلى الفراغ", 60f, 34f, 4f, 28f, 0f,
            Slot(56.8f, 24f, 5.6f, 2.8f, 0f), 80, 3) {
            wall(10f, 0f, 10f, 22f, 0.8f)
            wall(21f, 12f, 21f, 34f, 0.8f)
            wall(32f, 0f, 32f, 22f, 0.8f)
            wall(43f, 12f, 43f, 34f, 0.8f)
            baysV(56.8f, 0f, 13.8f, 31.65f, 2.55f, 24f)
            cone(15f, 18f)
            cone(26f, 28f)
            cone(37f, 18f)
            barrel(5f, 12f, 1)
            tree(50f, 8f)
        },
        make("سباق الوقت", "مخاريط وسيارات متحركة وفراغ ضيق في الليل", 64f, 34f, 4f, 26f, 0f,
            Slot(52f, 7f, 5.5f, 2.4f, Q), 70, 2) {
            wall(36f, 3f, 64f, 3f, 0.8f)
            bays(7f, Q, 42.4f, 59.2f, 2.4f, 52f)
            cone(12f, 22f)
            cone(18f, 28f)
            cone(24f, 22f)
            cone(30f, 28f)
            mover(36f, 20f, Q, 2, 0f, 8f, 0.9f, 0f)
            mover(44f, 17f, 0f, 6, 6f, 0f, 0.8f, 1.5f)
            barrel(38f, 30f, 1)
            barrel(48f, 28f, 0)
            tree(58f, 24f)
        },
        make("الأسطورة", "أصعب تحدٍّ: بوابة ضيقة وسيارات متحركة وفراغ صغير", 64f, 34f, 4f, 26f, 0f,
            Slot(50f, 7f, 5.4f, 2.35f, Q), 90, 2) {
            wall(26f, 0f, 26f, 14f, 0.8f)
            wall(26f, 19f, 26f, 34f, 0.8f)
            wall(36f, 3f, 64f, 3f, 0.8f)
            bays(7f, Q, 40.4f, 57.2f, 2.4f, 50f)
            cone(10f, 25f)
            cone(15f, 19f)
            cone(20f, 25f)
            mover(34f, 24f, Q, 3, 0f, 8f, 0.9f, 0f)
            mover(44f, 17f, 0f, 6, 6f, 0f, 0.8f, 1.5f)
            barrel(36f, 12f, 1)
            barrel(36f, 30f, 0)
            tree(58f, 22f)
            tree(58f, 28f)
        },
        make("الجسر", "اعبر بين صفّي البراميل ثم اركن بالتوازي في نهاية الجسر", 60.0f, 30.0f, 4.0f, 15.0f, 0.0f,
            Slot(52.0f, 24.0f, 5.6f, 2.6f, 0.0f), 55, 1) {
            barrel(10.0f, 10.5f, 1)
            barrel(10.0f, 19.5f, 0)
            barrel(13.0f, 10.5f, 0)
            barrel(13.0f, 19.5f, 1)
            barrel(16.0f, 10.5f, 1)
            barrel(16.0f, 19.5f, 0)
            barrel(19.0f, 10.5f, 0)
            barrel(19.0f, 19.5f, 1)
            barrel(22.0f, 10.5f, 1)
            barrel(22.0f, 19.5f, 0)
            barrel(25.0f, 10.5f, 0)
            barrel(25.0f, 19.5f, 1)
            barrel(28.0f, 10.5f, 1)
            barrel(28.0f, 19.5f, 0)
            barrel(31.0f, 10.5f, 0)
            barrel(31.0f, 19.5f, 1)
            barrel(34.0f, 10.5f, 1)
            barrel(34.0f, 19.5f, 0)
            barrel(37.0f, 10.5f, 0)
            barrel(37.0f, 19.5f, 1)
            wall(40.0f, 27.3f, 60.0f, 27.3f, 0.8f)
            car(46.7f, 24.0f, 0.0f, 1)
            car(57.3f, 24.0f, 0.0f, 4)
            tree(48.0f, 8.0f)
            tree(56.0f, 12.0f)
            cone(44.0f, 16.0f)
        },
        make("الحلزون", "اتبع الممر الحلزوني إلى قلب الساحة", 50.0f, 34.0f, 3.0f, 3.0f, 0.0f,
            Slot(25.0f, 17.0f, 5.6f, 2.8f, 0.0f), 80, 0) {
            wall(6.0f, 6.0f, 34.0f, 6.0f, 0.8f)
            wall(44.0f, 6.0f, 44.0f, 28.0f, 0.8f)
            wall(6.0f, 28.0f, 44.0f, 28.0f, 0.8f)
            wall(6.0f, 6.0f, 6.0f, 28.0f, 0.8f)
            wall(15.0f, 12.0f, 35.0f, 12.0f, 0.8f)
            wall(35.0f, 12.0f, 35.0f, 22.0f, 0.8f)
            wall(23.0f, 22.0f, 35.0f, 22.0f, 0.8f)
            wall(15.0f, 12.0f, 15.0f, 22.0f, 0.8f)
            cone(25.0f, 3.0f)
            cone(47.0f, 17.0f)
            barrel(25.0f, 31.0f, 1)
            tree(3.5f, 31.0f)
        },
        make("هيكل السمكة", "صفّان مائلان بعكس بعضهما... اركن في الفراغ المائل", 54.0f, 32.0f, 4.0f, 16.0f, 0.0f,
            Slot(27.0f, 8.0f, 5.6f, 2.8f, 1.0f), 55, 0) {
            wall(0.0f, 3.3f, 54.0f, 3.3f, 1.0f)
            car(8.82f, 8.0f, 1.0f, 1)
            car(11.85f, 8.0f, 1.0f, 4)
            car(14.88f, 8.0f, 1.0f, 7)
            car(17.91f, 8.0f, 1.0f, 10)
            car(20.94f, 8.0f, 1.0f, 13)
            car(23.97f, 8.0f, 1.0f, 16)
            car(30.03f, 8.0f, 1.0f, 22)
            car(33.06f, 8.0f, 1.0f, 25)
            car(36.09f, 8.0f, 1.0f, 28)
            car(39.12f, 8.0f, 1.0f, 31)
            car(42.15f, 8.0f, 1.0f, 34)
            car(45.18f, 8.0f, 1.0f, 37)
            car(11.85f, 24.5f, -1.0f, 1)
            car(14.88f, 24.5f, -1.0f, 4)
            car(17.91f, 24.5f, -1.0f, 7)
            car(20.94f, 24.5f, -1.0f, 10)
            car(23.97f, 24.5f, -1.0f, 13)
            car(27.0f, 24.5f, -1.0f, 16)
            car(30.03f, 24.5f, -1.0f, 19)
            car(33.06f, 24.5f, -1.0f, 22)
            car(36.09f, 24.5f, -1.0f, 25)
            car(39.12f, 24.5f, -1.0f, 28)
            car(42.15f, 24.5f, -1.0f, 31)
            cone(14.0f, 16.0f)
            cone(40.0f, 16.0f)
            tree(50.0f, 15.0f)
        },
        make("القوس", "دُر حول القوس واركن خلفه بين السيارتين", 56.0f, 36.0f, 4.0f, 30.0f, 0.0f,
            Slot(28.0f, 6.0f, 5.6f, 2.8f, Q), 60, 2) {
            wall(49.67f, 34.18f, 47.05f, 27.0f, 0.8f)
            wall(47.05f, 27.0f, 42.14f, 21.15f, 0.8f)
            wall(42.14f, 21.15f, 35.52f, 17.33f, 0.8f)
            wall(35.52f, 17.33f, 28.0f, 16.0f, 0.8f)
            wall(28.0f, 16.0f, 20.48f, 17.33f, 0.8f)
            wall(20.48f, 17.33f, 13.86f, 21.15f, 0.8f)
            wall(13.86f, 21.15f, 8.95f, 27.0f, 0.8f)
            wall(8.95f, 27.0f, 6.33f, 34.18f, 0.8f)
            car(23.2f, 6.0f, Q, 1)
            car(32.8f, 6.0f, Q, 4)
            cone(14.0f, 20.0f)
            cone(42.0f, 20.0f)
            tree(28.0f, 26.0f)
        },
        make("حقل الأعمدة", "تعرّج بين الأشجار حتى الفراغ عند الجدار", 58.0f, 34.0f, 4.0f, 17.0f, 0.0f,
            Slot(53.0f, 17.0f, 5.6f, 2.8f, 0.0f), 60, 0) {
            tree(15.0f, 8.0f)
            tree(22.0f, 8.0f)
            tree(29.0f, 8.0f)
            tree(36.0f, 8.0f)
            tree(43.0f, 8.0f)
            tree(18.5f, 17.0f)
            tree(25.5f, 17.0f)
            tree(32.5f, 17.0f)
            tree(39.5f, 17.0f)
            tree(46.5f, 17.0f)
            tree(15.0f, 26.0f)
            tree(22.0f, 26.0f)
            tree(29.0f, 26.0f)
            tree(36.0f, 26.0f)
            tree(43.0f, 26.0f)
            wall(57.7f, 0.0f, 57.7f, 34.0f, 0.8f)
            car(53.0f, 6.8f, 0.0f, 2)
            car(53.0f, 9.35f, 0.0f, 5)
            car(53.0f, 11.9f, 0.0f, 8)
            car(53.0f, 14.45f, 0.0f, 11)
            car(53.0f, 19.55f, 0.0f, 17)
            car(53.0f, 22.1f, 0.0f, 20)
            car(53.0f, 24.65f, 0.0f, 23)
            car(53.0f, 27.2f, 0.0f, 26)
            cone(8.0f, 28.0f)
        },
        make("الزجزاج", "اتبع الجدران المائلة يمينًا ويسارًا", 66.0f, 32.0f, 4.0f, 16.0f, 0.0f,
            Slot(58.8f, 16.0f, 5.6f, 2.8f, 0.0f), 65, 3) {
            wall(10.0f, 0.0f, 20.0f, 22.0f, 0.8f)
            wall(26.0f, 32.0f, 36.0f, 10.0f, 0.8f)
            wall(42.0f, 0.0f, 50.0f, 20.0f, 0.8f)
            wall(63.5f, 0.0f, 63.5f, 32.0f, 0.8f)
            car(58.8f, 8.35f, 0.0f, 2)
            car(58.8f, 10.9f, 0.0f, 5)
            car(58.8f, 13.45f, 0.0f, 8)
            car(58.8f, 18.55f, 0.0f, 14)
            car(58.8f, 21.1f, 0.0f, 17)
            car(58.8f, 23.65f, 0.0f, 20)
            barrel(6.0f, 14.0f, 0)
            barrel(30.0f, 4.0f, 1)
            cone(38.0f, 28.0f)
        },
        make("الصليب", "تقاطع مزدحم... اعبر المركز واركن في الذراع العلوية", 50.0f, 50.0f, 4.0f, 25.0f, 0.0f,
            Slot(25.0f, 6.0f, 5.6f, 2.8f, Q), 70, 0) {
            wall(0.0f, 9.0f, 18.0f, 9.0f, 18.0f)
            wall(32.0f, 9.0f, 50.0f, 9.0f, 18.0f)
            wall(0.0f, 41.0f, 18.0f, 41.0f, 18.0f)
            wall(32.0f, 41.0f, 50.0f, 41.0f, 18.0f)
            car(20.5f, 6.0f, Q, 1)
            car(29.5f, 6.0f, Q, 7)
            mover(25.0f, 22.0f, 0.0f, 5, 6.0f, 0.0f, 0.8f, 0.0f)
            mover(42.0f, 25.0f, Q, 2, 0.0f, 4.0f, 0.7f, 1.5f)
            cone(25.0f, 36.0f)
            barrel(8.0f, 22.0f, 1)
        },
        make("الدرج", "ادخل إلى الزاوية العلوية عبر فتحة السلّم", 56.0f, 34.0f, 50.0f, 28.0f, P,
            Slot(6.0f, 9.0f, 5.6f, 2.8f, 0.0f), 70, 1) {
            wall(0.0f, 26.0f, 10.0f, 26.0f, 0.8f)
            wall(10.0f, 26.0f, 10.0f, 18.0f, 0.8f)
            wall(10.0f, 18.0f, 20.0f, 18.0f, 0.8f)
            wall(20.0f, 18.0f, 20.0f, 10.0f, 0.8f)
            wall(20.0f, 10.0f, 30.0f, 10.0f, 0.8f)
            wall(30.0f, 10.0f, 30.0f, 6.0f, 0.8f)
            cone(4.0f, 16.0f)
            tree(14.0f, 6.0f)
            barrel(40.0f, 14.0f, 0)
            barrel(44.0f, 24.0f, 1)
        },
        make("الفناء", "دُر حول المبنى واركن بين السيارتين خلفه", 60.0f, 36.0f, 5.0f, 30.0f, 0.0f,
            Slot(30.0f, 5.0f, 5.6f, 2.8f, Q), 75, 2) {
            wall(24.0f, 18.0f, 36.0f, 18.0f, 12.0f)
            tree(22.0f, 6.0f)
            tree(38.0f, 6.0f)
            tree(22.0f, 30.0f)
            tree(38.0f, 30.0f)
            car(26.5f, 5.0f, Q, 1)
            car(33.5f, 5.0f, Q, 4)
            mover(48.0f, 18.0f, Q, 3, 0.0f, 8.0f, 0.7f, 0.0f)
            cone(12.0f, 20.0f)
            barrel(15.0f, 28.0f, 1)
        },
        make("كراجان", "كراج مليء وكراج فيه فراغ... اختر الصحيح", 64.0f, 32.0f, 4.0f, 26.0f, 0.0f,
            Slot(46.0f, 7.0f, 5.6f, 2.8f, Q), 65, 0) {
            wall(8.0f, 2.0f, 28.0f, 2.0f, 0.8f)
            wall(8.0f, 2.0f, 8.0f, 16.0f, 0.8f)
            wall(28.0f, 2.0f, 28.0f, 16.0f, 0.8f)
            wall(36.0f, 2.0f, 56.0f, 2.0f, 0.8f)
            wall(36.0f, 2.0f, 36.0f, 16.0f, 0.8f)
            wall(56.0f, 2.0f, 56.0f, 16.0f, 0.8f)
            car(10.5f, 7.0f, Q, 1)
            car(13.05f, 7.0f, Q, 4)
            car(15.6f, 7.0f, Q, 7)
            car(18.15f, 7.0f, Q, 10)
            car(20.7f, 7.0f, Q, 13)
            car(23.25f, 7.0f, Q, 16)
            car(38.35f, 7.0f, Q, 1)
            car(40.9f, 7.0f, Q, 4)
            car(43.45f, 7.0f, Q, 7)
            car(48.55f, 7.0f, Q, 13)
            car(51.1f, 7.0f, Q, 16)
            car(53.65f, 7.0f, Q, 19)
            barrel(18.0f, 24.0f, 0)
            barrel(46.0f, 24.0f, 1)
            tree(30.0f, 28.0f)
        },
        make("الرصيف المائل", "الرصيف مائل... اركن بالتوازي بزاوية", 60.0f, 34.0f, 6.0f, 30.0f, 0.0f,
            Slot(33.31f, 15.38f, 5.6f, 2.6f, -0.322f), 60, 3) {
            wall(6.0f, 22.0f, 54.0f, 6.0f, 0.8f)
            car(28.18f, 17.08f, -0.322f, 1)
            car(23.53f, 18.63f, -0.322f, 4)
            car(18.89f, 20.18f, -0.322f, 7)
            car(14.24f, 21.73f, -0.322f, 10)
            car(9.59f, 23.28f, -0.322f, 13)
            car(38.43f, 13.67f, -0.322f, 16)
            car(43.08f, 12.12f, -0.322f, 19)
            car(47.73f, 10.57f, -0.322f, 22)
            car(52.37f, 9.02f, -0.322f, 25)
            cone(14.0f, 28.0f)
            tree(48.0f, 26.0f)
        },
        make("البوابات الثلاث", "ثلاث بوابات ضيقة بارتفاعات مختلفة", 66.0f, 30.0f, 4.0f, 15.0f, 0.0f,
            Slot(59.5f, 15.0f, 5.6f, 2.8f, 0.0f), 70, 0) {
            wall(16.0f, 0.0f, 16.0f, 10.0f, 0.8f)
            wall(16.0f, 15.4f, 16.0f, 30.0f, 0.8f)
            wall(30.0f, 0.0f, 30.0f, 19.0f, 0.8f)
            wall(30.0f, 24.2f, 30.0f, 30.0f, 0.8f)
            wall(44.0f, 0.0f, 44.0f, 6.0f, 0.8f)
            wall(44.0f, 11.2f, 44.0f, 30.0f, 0.8f)
            cone(8.0f, 6.0f)
            cone(22.0f, 26.0f)
            barrel(37.0f, 8.0f, 1)
            barrel(51.0f, 22.0f, 0)
            car(59.5f, 11.6f, 0.0f, 1)
            car(59.5f, 18.4f, 0.0f, 4)
        },
        make("ساحة الدوريات", "سيارات متناثرة بزوايا مختلفة... اعثر على الطريق", 62.0f, 38.0f, 4.0f, 26.0f, 0.0f,
            Slot(31.0f, 8.0f, 5.6f, 2.8f, Q), 70, 2) {
            car(7.0f, 8.0f, Q, 1)
            car(10.0f, 8.0f, Q, 4)
            car(13.0f, 8.0f, Q, 7)
            car(16.0f, 8.0f, Q, 10)
            car(19.0f, 8.0f, Q, 13)
            car(22.0f, 8.0f, Q, 16)
            car(25.0f, 8.0f, Q, 19)
            car(28.0f, 8.0f, Q, 22)
            car(34.0f, 8.0f, Q, 28)
            car(37.0f, 8.0f, Q, 31)
            car(40.0f, 8.0f, Q, 34)
            car(43.0f, 8.0f, Q, 37)
            car(46.0f, 8.0f, Q, 40)
            car(49.0f, 8.0f, Q, 43)
            car(52.0f, 8.0f, Q, 46)
            car(55.0f, 8.0f, Q, 49)
            car(10.0f, 20.0f, 0.35f, 2)
            car(22.0f, 18.0f, -0.4f, 5)
            car(40.0f, 20.0f, 0.6f, 8)
            car(52.0f, 18.0f, -0.3f, 3)
            car(6.0f, 32.0f, -Q, 1)
            car(9.0f, 32.0f, -Q, 4)
            car(12.0f, 32.0f, -Q, 7)
            car(15.0f, 32.0f, -Q, 10)
            car(18.0f, 32.0f, -Q, 13)
            car(21.0f, 32.0f, -Q, 16)
            car(24.0f, 32.0f, -Q, 19)
            car(27.0f, 32.0f, -Q, 22)
            car(30.0f, 32.0f, -Q, 25)
            car(33.0f, 32.0f, -Q, 28)
            car(36.0f, 32.0f, -Q, 31)
            car(39.0f, 32.0f, -Q, 34)
            car(42.0f, 32.0f, -Q, 37)
            car(45.0f, 32.0f, -Q, 40)
            car(48.0f, 32.0f, -Q, 43)
            car(51.0f, 32.0f, -Q, 46)
            car(54.0f, 32.0f, -Q, 49)
            barrel(31.0f, 18.0f, 1)
            cone(46.0f, 26.0f)
        },
        make("الدوران الثلاثي", "ممر مسدود... تراجع ثم ادخل إلى الفجوة الجانبية", 50.0f, 26.0f, 4.0f, 16.0f, 0.0f,
            Slot(38.0f, 5.0f, 5.6f, 2.8f, Q), 75, 1) {
            wall(0.0f, 10.0f, 32.0f, 10.0f, 0.8f)
            wall(44.0f, 10.0f, 50.0f, 10.0f, 0.8f)
            wall(32.0f, 0.0f, 32.0f, 10.0f, 0.8f)
            wall(44.0f, 0.0f, 44.0f, 10.0f, 0.8f)
            wall(0.0f, 22.0f, 50.0f, 22.0f, 0.8f)
            barrel(14.0f, 13.0f, 0)
            barrel(24.0f, 19.0f, 1)
            cone(46.0f, 18.0f)
        },
        make("نبض المرور", "ثلاثة مسارات من السيارات المتحركة... اعبر بتوقيت دقيق", 60.0f, 38.0f, 6.0f, 34.0f, -Q,
            Slot(30.0f, 6.0f, 5.6f, 2.8f, Q), 75, 2) {
            mover(20.0f, 14.0f, 0.0f, 0, 12.0f, 0.0f, 0.8f, 0.0f)
            mover(44.0f, 14.0f, P, 3, 12.0f, 0.0f, 0.8f, 1.2f)
            mover(38.0f, 21.0f, 0.0f, 4, 14.0f, 0.0f, 1.0f, P)
            mover(18.0f, 21.0f, P, 6, 14.0f, 0.0f, 1.0f, 0.5f)
            mover(26.0f, 28.0f, 0.0f, 2, 12.0f, 0.0f, 0.9f, 1.0f)
            car(25.5f, 6.0f, Q, 1)
            car(34.5f, 6.0f, Q, 7)
            cone(6.0f, 25.0f)
            cone(54.0f, 25.0f)
        },
        make("السوق", "ممرات ضيقة بين الأكشاك وعربة متحركة", 56.0f, 34.0f, 4.0f, 17.0f, 0.0f,
            Slot(51.0f, 17.0f, 5.6f, 2.8f, 0.0f), 70, 1) {
            barrel(12.0f, 8.0f, 0)
            barrel(13.0f, 8.0f, 1)
            barrel(12.0f, 9.0f, 1)
            barrel(13.0f, 9.0f, 0)
            barrel(12.0f, 25.0f, 0)
            barrel(13.0f, 25.0f, 1)
            barrel(12.0f, 26.0f, 1)
            barrel(13.0f, 26.0f, 0)
            barrel(24.0f, 8.0f, 0)
            barrel(25.0f, 8.0f, 1)
            barrel(24.0f, 9.0f, 1)
            barrel(25.0f, 9.0f, 0)
            barrel(24.0f, 25.0f, 0)
            barrel(25.0f, 25.0f, 1)
            barrel(24.0f, 26.0f, 1)
            barrel(25.0f, 26.0f, 0)
            barrel(36.0f, 8.0f, 0)
            barrel(37.0f, 8.0f, 1)
            barrel(36.0f, 9.0f, 1)
            barrel(37.0f, 9.0f, 0)
            barrel(36.0f, 25.0f, 0)
            barrel(37.0f, 25.0f, 1)
            barrel(36.0f, 26.0f, 1)
            barrel(37.0f, 26.0f, 0)
            tree(46.0f, 6.0f)
            tree(46.0f, 30.0f)
            wall(55.7f, 0.0f, 55.7f, 34.0f, 0.8f)
            car(51.0f, 9.35f, 0.0f, 2)
            car(51.0f, 11.9f, 0.0f, 5)
            car(51.0f, 14.45f, 0.0f, 8)
            car(51.0f, 19.55f, 0.0f, 14)
            car(51.0f, 22.1f, 0.0f, 17)
            car(51.0f, 24.65f, 0.0f, 20)
            mover(30.0f, 17.0f, 0.0f, 5, 8.0f, 0.0f, 0.7f, 0.0f)
        },
        make("المصعد", "ادخل الممر العمودي الضيق حتى نهايته", 40.0f, 44.0f, 6.0f, 38.0f, -Q,
            Slot(20.0f, 5.0f, 5.6f, 2.8f, Q), 70, 3) {
            wall(15.0f, 0.0f, 15.0f, 30.0f, 0.8f)
            wall(25.0f, 0.0f, 25.0f, 30.0f, 0.8f)
            barrel(17.2f, 22.0f, 0)
            barrel(22.8f, 14.0f, 1)
            cone(6.0f, 30.0f)
            tree(34.0f, 20.0f)
            tree(34.0f, 8.0f)
        },
        make("الميناء", "ساحة الحاويات الضخمة... تعرّج بين الصفوف", 72.0f, 34.0f, 3.0f, 12.0f, 0.0f,
            Slot(42.0f, 7.0f, 5.6f, 2.8f, Q), 80, 2) {
            wall(6.0f, 7.0f, 14.0f, 7.0f, 2.6f)
            wall(18.0f, 7.0f, 26.0f, 7.0f, 2.6f)
            wall(30.0f, 7.0f, 38.0f, 7.0f, 2.6f)
            wall(46.0f, 7.0f, 54.0f, 7.0f, 2.6f)
            wall(58.0f, 7.0f, 66.0f, 7.0f, 2.6f)
            wall(10.0f, 17.0f, 22.0f, 17.0f, 2.6f)
            wall(28.0f, 17.0f, 40.0f, 17.0f, 2.6f)
            wall(46.0f, 17.0f, 58.0f, 17.0f, 2.6f)
            wall(6.0f, 27.0f, 18.0f, 27.0f, 2.6f)
            wall(24.0f, 27.0f, 36.0f, 27.0f, 2.6f)
            wall(42.0f, 27.0f, 54.0f, 27.0f, 2.6f)
            wall(60.0f, 27.0f, 66.0f, 27.0f, 2.6f)
            barrel(60.0f, 22.0f, 1)
            cone(26.0f, 12.0f)
        },
        make("النفق", "نفق طويل ضيق فيه عوائق وسيارة تروح وتجيء", 72.0f, 26.0f, 3.0f, 13.0f, 0.0f,
            Slot(66.0f, 13.0f, 5.6f, 2.8f, 0.0f), 80, 2) {
            wall(8.0f, 8.0f, 60.0f, 8.0f, 0.8f)
            wall(8.0f, 18.0f, 60.0f, 18.0f, 0.8f)
            barrel(20.0f, 10.5f, 0)
            barrel(30.0f, 15.5f, 1)
            barrel(40.0f, 10.5f, 0)
            barrel(50.0f, 15.5f, 1)
            mover(34.0f, 13.0f, 0.0f, 2, 7.0f, 0.0f, 0.5f, 0.0f)
            wall(70.2f, 8.0f, 70.2f, 18.0f, 0.8f)
            cone(64.0f, 6.0f)
            cone(64.0f, 20.0f)
            tree(66.0f, 24.0f)
        },
        make("السربنتين", "اصعد عبر الممرات المتعرجة إلى الأعلى", 50.0f, 40.0f, 4.0f, 36.0f, 0.0f,
            Slot(25.0f, 3.8f, 5.6f, 2.6f, 0.0f), 85, 0) {
            wall(0.0f, 8.0f, 42.0f, 8.0f, 0.8f)
            wall(8.0f, 16.0f, 50.0f, 16.0f, 0.8f)
            wall(0.0f, 24.0f, 42.0f, 24.0f, 0.8f)
            wall(8.0f, 32.0f, 50.0f, 32.0f, 0.8f)
            car(28.0f, 12.0f, 0.0f, 1)
            car(22.0f, 28.0f, 0.0f, 4)
            cone(30.0f, 20.0f)
            barrel(36.0f, 36.0f, 1)
        },
        make("الجليد المفتوح", "ساحة واسعة وفراغ مائل صغير في أقصى الزاوية", 70.0f, 40.0f, 6.0f, 20.0f, 0.0f,
            Slot(60.0f, 31.0f, 5.4f, 2.45f, 0.3f), 70, 3) {
            tree(16.0f, 8.0f)
            tree(26.0f, 30.0f)
            tree(36.0f, 12.0f)
            tree(46.0f, 24.0f)
            tree(14.0f, 22.0f)
            tree(56.0f, 8.0f)
            car(60.74f, 28.61f, 0.3f, 1)
            car(59.26f, 33.39f, 0.3f, 4)
            cone(40.0f, 34.0f)
            barrel(30.0f, 18.0f, 1)
        },
        make("الركن الخلفي", "تجاوز الفراغ ثم ارجع للخلف إليه", 46.0f, 24.0f, 42.0f, 16.0f, P,
            Slot(14.0f, 5.6f, 5.6f, 2.45f, Q), 65, 1) {
            wall(0.0f, 2.3f, 46.0f, 2.3f, 1.0f)
            car(4.2f, 5.6f, Q, 1)
            car(6.65f, 5.6f, Q, 4)
            car(9.1f, 5.6f, Q, 7)
            car(11.55f, 5.6f, Q, 10)
            car(16.45f, 5.6f, Q, 16)
            car(18.9f, 5.6f, Q, 19)
            car(21.35f, 5.6f, Q, 22)
            car(23.8f, 5.6f, Q, 25)
            car(26.25f, 5.6f, Q, 28)
            car(28.7f, 5.6f, Q, 31)
            car(31.15f, 5.6f, Q, 34)
            car(33.6f, 5.6f, Q, 37)
            car(36.05f, 5.6f, Q, 40)
            car(38.5f, 5.6f, Q, 43)
            car(40.95f, 5.6f, Q, 46)
            wall(0.0f, 22.0f, 46.0f, 22.0f, 0.8f)
            barrel(26.0f, 14.0f, 1)
            cone(36.0f, 17.0f)
        },
        make("حلبة البراميل", "اعثر على الفتحة في حلقة البراميل واركن بداخلها", 56.0f, 38.0f, 5.0f, 19.0f, 0.0f,
            Slot(28.0f, 19.0f, 5.6f, 2.6f, 0.0f), 70, 1) {
            barrel(36.0f, 19.0f, 0)
            barrel(35.52f, 21.74f, 1)
            barrel(34.13f, 24.14f, 0)
            barrel(32.0f, 25.93f, 1)
            barrel(29.39f, 26.88f, 0)
            barrel(26.61f, 26.88f, 1)
            barrel(24.0f, 25.93f, 0)
            barrel(21.87f, 24.14f, 1)
            barrel(20.48f, 21.74f, 0)
            barrel(20.48f, 16.26f, 0)
            barrel(21.87f, 13.86f, 1)
            barrel(24.0f, 12.07f, 0)
            barrel(26.61f, 11.12f, 1)
            barrel(29.39f, 11.12f, 0)
            barrel(32.0f, 12.07f, 1)
            barrel(34.13f, 13.86f, 0)
            barrel(35.52f, 16.26f, 1)
            tree(10.0f, 8.0f)
            tree(46.0f, 8.0f)
            tree(10.0f, 30.0f)
            tree(46.0f, 30.0f)
            cone(18.0f, 33.0f)
            cone(38.0f, 5.0f)
        },
        make("الوادي", "اصعد الوادي المائل حتى نهايته", 66.0f, 40.0f, 10.0f, 34.0f, -0.5f,
            Slot(47.21f, 13.67f, 5.6f, 2.8f, -0.5f), 70, 2) {
            wall(7.41f, 29.26f, 47.78f, 7.21f, 0.8f)
            wall(12.59f, 38.74f, 52.96f, 16.69f, 0.8f)
            wall(51.98f, 8.01f, 57.16f, 17.49f, 0.8f)
            tree(40.0f, 34.0f)
            tree(8.0f, 10.0f)
            tree(24.0f, 6.0f)
            cone(52.0f, 34.0f)
        },
        make("حقل الألغام", "براميل متناثرة في كل مكان... شقّ طريقك بدقة", 60.0f, 36.0f, 4.0f, 18.0f, 0.0f,
            Slot(54.6f, 18.0f, 5.6f, 2.8f, 0.0f), 85, 0) {
            barrel(14.5f, 15.6f, 0)
            barrel(16.2f, 25.1f, 1)
            barrel(31.4f, 5.4f, 0)
            barrel(36.0f, 18.1f, 1)
            barrel(44.5f, 20.9f, 0)
            barrel(21.5f, 7.9f, 1)
            barrel(28.1f, 14.5f, 0)
            barrel(41.4f, 11.5f, 1)
            barrel(27.1f, 30.5f, 0)
            barrel(38.1f, 29.5f, 1)
            barrel(21.7f, 16.2f, 0)
            barrel(48.7f, 25.7f, 1)
            barrel(15.2f, 30.4f, 0)
            barrel(43.5f, 5.8f, 1)
            barrel(35.3f, 24.3f, 0)
            barrel(21.7f, 29.7f, 1)
            barrel(12.3f, 4.9f, 0)
            barrel(35.0f, 12.7f, 1)
            barrel(27.9f, 22.0f, 0)
            barrel(47.3f, 14.5f, 1)
            barrel(49.3f, 9.1f, 0)
            barrel(45.8f, 31.0f, 1)
            barrel(21.8f, 22.6f, 0)
            barrel(12.8f, 20.8f, 1)
            barrel(38.1f, 6.5f, 0)
            barrel(49.8f, 19.3f, 1)
            wall(59.3f, 0.0f, 59.3f, 36.0f, 0.8f)
            car(54.6f, 10.35f, 0.0f, 2)
            car(54.6f, 12.9f, 0.0f, 5)
            car(54.6f, 15.45f, 0.0f, 8)
            car(54.6f, 20.55f, 0.0f, 14)
            car(54.6f, 23.1f, 0.0f, 17)
            car(54.6f, 25.65f, 0.0f, 20)
        },
        make("الدوّامة المزدوجة", "جزيرتان وسيارات تدور حولهما", 62.0f, 36.0f, 4.0f, 6.0f, 0.0f,
            Slot(56.6f, 28.0f, 5.6f, 2.8f, 0.0f), 90, 2) {
            wall(14.0f, 12.0f, 26.0f, 12.0f, 8.0f)
            wall(36.0f, 24.0f, 48.0f, 24.0f, 8.0f)
            mover(20.0f, 24.0f, Q, 3, 0.0f, 5.0f, 0.9f, 0.0f)
            mover(8.0f, 18.0f, Q, 6, 0.0f, 8.0f, 0.8f, P)
            mover(42.0f, 12.0f, Q, 2, 0.0f, 5.0f, 0.9f, 1.0f)
            mover(51.0f, 16.0f, Q, 5, 0.0f, 8.0f, 0.8f, 0.5f)
            wall(61.3f, 0.0f, 61.3f, 36.0f, 0.8f)
            car(56.6f, 20.35f, 0.0f, 2)
            car(56.6f, 22.9f, 0.0f, 5)
            car(56.6f, 25.45f, 0.0f, 8)
            car(56.6f, 30.55f, 0.0f, 14)
            car(56.6f, 33.1f, 0.0f, 17)
            car(56.6f, 35.65f, 0.0f, 20)
            tree(30.0f, 6.0f)
            tree(30.0f, 32.0f)
        },
        make("ساحة الأبطال", "بوابات وسيارات متحركة وفراغ صغير جدًا", 72.0f, 40.0f, 4.0f, 17.0f, 0.0f,
            Slot(62.0f, 37.0f, 5.4f, 2.35f, Q), 100, 0) {
            wall(24.0f, 0.0f, 24.0f, 14.0f, 0.8f)
            wall(24.0f, 20.0f, 24.0f, 40.0f, 0.8f)
            wall(48.0f, 0.0f, 48.0f, 24.0f, 0.8f)
            wall(48.0f, 30.0f, 48.0f, 40.0f, 0.8f)
            car(54.8f, 37.0f, -Q, 1)
            car(57.2f, 37.0f, -Q, 4)
            car(59.6f, 37.0f, -Q, 7)
            car(64.4f, 37.0f, -Q, 13)
            car(66.8f, 37.0f, -Q, 16)
            car(69.2f, 37.0f, -Q, 19)
            mover(36.0f, 22.0f, Q, 3, 0.0f, 8.0f, 0.9f, 0.0f)
            mover(36.0f, 10.0f, 0.0f, 6, 6.0f, 0.0f, 0.8f, 1.5f)
            mover(60.0f, 20.0f, 0.0f, 2, 8.0f, 0.0f, 0.7f, 0.5f)
            cone(10.0f, 28.0f)
            cone(14.0f, 10.0f)
            cone(18.0f, 28.0f)
            barrel(54.0f, 14.0f, 1)
        },
        make("القمة", "التحدي الأخير: متاهة وحلقة وسيارات متحركة وفراغ صغير", 76.0f, 42.0f, 4.0f, 3.0f, 0.0f,
            Slot(62.0f, 33.0f, 5.2f, 2.3f, 0.0f), 120, 2) {
            wall(0.0f, 10.0f, 56.0f, 10.0f, 0.8f)
            wall(14.0f, 20.0f, 70.0f, 20.0f, 0.8f)
            wall(0.0f, 30.0f, 56.0f, 30.0f, 0.8f)
            barrel(67.5f, 33.0f, 0)
            barrel(66.96f, 35.39f, 1)
            barrel(65.43f, 37.3f, 0)
            barrel(63.22f, 38.36f, 1)
            barrel(60.78f, 38.36f, 0)
            barrel(58.57f, 37.3f, 1)
            barrel(57.04f, 35.39f, 0)
            barrel(57.04f, 30.61f, 0)
            barrel(58.57f, 28.7f, 1)
            barrel(60.78f, 27.64f, 0)
            barrel(63.22f, 27.64f, 1)
            barrel(65.43f, 28.7f, 0)
            barrel(66.96f, 30.61f, 1)
            mover(28.0f, 5.0f, 0.0f, 3, 10.0f, 0.0f, 0.8f, 0.0f)
            mover(40.0f, 15.0f, P, 6, 12.0f, 0.0f, 0.9f, 1.0f)
            mover(30.0f, 25.0f, 0.0f, 2, 12.0f, 0.0f, 0.7f, 2.0f)
            cone(8.0f, 14.0f)
            cone(8.0f, 26.0f)
            barrel(60.0f, 12.0f, 1)
            tree(70.0f, 8.0f)
        }
    ).also { l -> l.forEachIndexed { i, lv -> lv.floor = Floors.forLevel(i) } }
}
