package com.example.renderer

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.opengl.GLES30
import android.opengl.GLUtils
import com.example.R
import com.example.map.MapMaterial
import com.example.model.WeaponCategory
import com.example.model.WeaponSkin
import com.example.model.WeaponType
import kotlin.random.Random

object TextureGenerator {

    fun loadAllMaterialTextures(): Map<MapMaterial, Int> {
        return MapMaterial.entries.associateWith { mat ->
            val bmp = generateTextureBitmap(mat)
            val texId = uploadTexture(bmp, repeat = true)
            bmp.recycle()
            texId
        }
    }

    fun loadSoldierArmorTexture(): Int {
        val size = 256
        val bmp = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bmp)
        val paint = Paint(Paint.ANTI_ALIAS_FLAG)
        val rng = Random(4049)

        // Charcoal-olive tactical Kevlar weave
        canvas.drawColor(Color.rgb(52, 56, 52))
        paint.strokeWidth = 2f
        for (y in 0 until size step 6) {
            for (x in 0 until size step 6) {
                val shade = rng.nextInt(-10, 12)
                paint.color = Color.rgb(
                    (50 + shade).coerceIn(24, 90),
                    (54 + shade).coerceIn(26, 94),
                    (50 + shade).coerceIn(24, 90)
                )
                canvas.drawRect(x.toFloat(), y.toFloat(), x + 4f, y + 4f, paint)
            }
        }
        // Digital multi-cam tactical patches & MOLLE webbing lines
        for (i in 0 until 44) {
            paint.color = if (i % 2 == 0) Color.argb(65, 34, 38, 34) else Color.argb(55, 78, 76, 62)
            val cx = rng.nextFloat() * size
            val cy = rng.nextFloat() * size
            canvas.drawRect(cx, cy, cx + rng.nextFloat() * 32f + 10f, cy + rng.nextFloat() * 18f + 8f, paint)
        }
        paint.color = Color.argb(120, 24, 26, 28)
        paint.strokeWidth = 3f
        for (y in 24 until size step 32) {
            canvas.drawLine(0f, y.toFloat(), size.toFloat(), y.toFloat(), paint)
        }
        val id = uploadTexture(bmp, repeat = true)
        bmp.recycle()
        return id
    }

    fun loadAllWeaponSkinTextures(): Map<WeaponSkin, Int> {
        return WeaponSkin.entries.associateWith { skin ->
            val bmp = generateWeaponSkinBitmap(skin)
            val texId = uploadTexture(bmp, repeat = true)
            bmp.recycle()
            texId
        }
    }

    fun loadCategoryWeaponTextures(): Map<WeaponCategory, Int> {
        return WeaponCategory.entries.associateWith { cat ->
            val bmp = generateCategoryWeaponBitmap(cat)
            val texId = uploadTexture(bmp, repeat = true)
            bmp.recycle()
            texId
        }
    }

    private fun generateCategoryWeaponBitmap(category: WeaponCategory): Bitmap {
        val size = 256
        val bmp = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bmp)
        val paint = Paint(Paint.ANTI_ALIAS_FLAG)
        val rng = Random(category.ordinal * 2113 + 79)

        // Neutral brushed gunmetal base so uColor tints accurately without milky washout
        canvas.drawColor(Color.rgb(192, 196, 202))

        // Fine CNC-machined brushed steel grain
        paint.strokeWidth = 1.2f
        for (y in 0 until size step 2) {
            val v = (188 + rng.nextInt(-14, 14)).coerceIn(148, 226)
            paint.color = Color.argb(54, v, v, v + 2)
            canvas.drawLine(0f, y.toFloat(), size.toFloat(), y.toFloat(), paint)
        }

        // Subtle matte parkerized micro-speckle for realistic metal roughness
        for (i in 0 until 420) {
            val s = rng.nextInt(145, 215)
            paint.color = Color.argb(24, s, s, s)
            canvas.drawRect(
                rng.nextFloat() * size,
                rng.nextFloat() * size,
                rng.nextFloat() * size + 2f,
                rng.nextFloat() * size + 2f,
                paint
            )
        }

        when (category) {
            WeaponCategory.SNIPER -> {
                // Precision CNC fluted receiver & subtle satin bevel lines
                paint.color = Color.argb(62, 120, 126, 136)
                canvas.drawRect(0f, 148f, size.toFloat(), size.toFloat(), paint)
                paint.color = Color.argb(120, 64, 68, 76)
                paint.strokeWidth = 2.4f
                canvas.drawLine(0f, 64f, size.toFloat(), 64f, paint)
                canvas.drawLine(0f, 148f, size.toFloat(), 148f, paint)
                // Takedown pin & bolt recess shading
                for (x in 48 until size step 80) {
                    paint.color = Color.argb(115, 58, 62, 70)
                    canvas.drawCircle(x.toFloat(), 112f, 3.2f, paint)
                }
            }
            WeaponCategory.SHOTGUN -> {
                // Matte combat steel upper + stippled polymer forend texture
                paint.color = Color.argb(68, 92, 96, 102)
                canvas.drawRect(0f, 156f, size.toFloat(), size.toFloat(), paint)
                paint.color = Color.argb(115, 48, 52, 58)
                paint.strokeWidth = 2.5f
                canvas.drawLine(0f, 52f, size.toFloat(), 52f, paint)
                canvas.drawLine(0f, 156f, size.toFloat(), 156f, paint)
                for (x in 24 until size step 16) {
                    paint.color = Color.argb(46, 70, 74, 80)
                    canvas.drawLine(x.toFloat(), 164f, x.toFloat(), 246f, paint)
                }
            }
            WeaponCategory.AR -> {
                // Forged AR upper/lower seam + subtle woven polymer/carbon grip finish
                paint.strokeWidth = 1.5f
                for (y in 0 until size step 8) {
                    for (x in 0 until size step 8) {
                        val shade = if (((x + y) / 8) % 2 == 0) 172 else 206
                        paint.color = Color.argb(30, shade, shade, shade)
                        canvas.drawRect(x.toFloat(), y.toFloat(), x + 5f, y + 5f, paint)
                    }
                }
                paint.color = Color.argb(125, 54, 58, 66)
                paint.strokeWidth = 2.6f
                canvas.drawLine(0f, 44f, size.toFloat(), 44f, paint)
                canvas.drawLine(0f, 160f, size.toFloat(), 160f, paint)
                canvas.drawCircle(52f, 134f, 3.2f, paint)
                canvas.drawCircle(186f, 134f, 3.2f, paint)
            }
            WeaponCategory.LMG -> {
                // Heavy stamped steel feed-cover ribs & machined receiver rivets
                paint.color = Color.argb(64, 82, 86, 94)
                for (x in 20 until size step 28) {
                    canvas.drawRect(x.toFloat(), 30f, x + 10f, 96f, paint)
                }
                paint.color = Color.argb(130, 48, 52, 58)
                paint.strokeWidth = 2.6f
                canvas.drawLine(0f, 132f, size.toFloat(), 132f, paint)
                for (x in 28 until size step 52) {
                    canvas.drawCircle(x.toFloat(), 148f, 3.0f, paint)
                }
            }
            WeaponCategory.MARKSMAN -> {
                // Satin blued barrel & stock wood/polymer grain lines
                paint.strokeWidth = 2.0f
                for (y in 18 until size step 18) {
                    paint.color = Color.argb(44, 118, 122, 128)
                    canvas.drawLine(0f, y.toFloat(), size.toFloat(), y + (rng.nextFloat() - 0.5f) * 3f, paint)
                }
                paint.color = Color.argb(115, 62, 64, 68)
                paint.strokeWidth = 2.4f
                canvas.drawLine(0f, 124f, size.toFloat(), 124f, paint)
            }
            WeaponCategory.MELEE -> {
                // Forged Damascus steel swirl grain & satin bevel edge
                paint.strokeWidth = 1.8f
                for (y in 12 until size step 10) {
                    val shade = if ((y / 10) % 2 == 0) 220 else 156
                    paint.color = Color.argb(48, shade, shade + 4, shade + 10)
                    canvas.drawLine(0f, y.toFloat(), size.toFloat(), y + (rng.nextFloat() - 0.5f) * 6f, paint)
                }
                paint.color = Color.argb(120, 232, 240, 248)
                paint.strokeWidth = 3.0f
                canvas.drawLine(0f, 36f, size.toFloat(), 36f, paint)
            }
        }
        return bmp
    }

    private fun generateWeaponSkinBitmap(skin: WeaponSkin): Bitmap {
        val size = 256
        val bmp = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bmp)
        val paint = Paint(Paint.ANTI_ALIAS_FLAG)
        val rng = Random(skin.ordinal * 1301 + 43)

        val (bR, bG, bB) = skin.baseRgb
        val (aR, aG, aB) = skin.accentRgb
        val (tR, tG, tB) = skin.trimRgb
        val (gR, gG, gB) = skin.glowRgb

        fun toColor(r: Float, g: Float, b: Float, alpha: Int = 255): Int = Color.argb(
            alpha,
            (r * 255f).toInt().coerceIn(0, 255),
            (g * 255f).toInt().coerceIn(0, 255),
            (b * 255f).toInt().coerceIn(0, 255)
        )

        canvas.drawColor(toColor(bR, bG, bB))

        // Brushed anodized metallic micro-grain
        paint.strokeWidth = 1.4f
        for (y in 0 until size step 2) {
            val delta = rng.nextInt(-14, 14)
            paint.color = Color.argb(
                38,
                ((bR * 255f).toInt() + delta).coerceIn(0, 255),
                ((bG * 255f).toInt() + delta).coerceIn(0, 255),
                ((bB * 255f).toInt() + delta).coerceIn(0, 255)
            )
            canvas.drawLine(0f, y.toFloat(), size.toFloat(), y.toFloat(), paint)
        }

        // Clean two-tone lower receiver & precision machined panel seams
        paint.color = toColor(aR, aG, aB, 185)
        canvas.drawRect(0f, 164f, size.toFloat(), size.toFloat(), paint)

        paint.color = Color.argb(170, 20, 24, 28)
        paint.strokeWidth = 2.4f
        canvas.drawLine(0f, 44f, size.toFloat(), 44f, paint)
        canvas.drawLine(0f, 162f, size.toFloat(), 162f, paint)

        // Precision metallic pinstripe & takedown pins
        paint.color = toColor(tR, tG, tB, 210)
        paint.strokeWidth = 2.2f
        canvas.drawLine(0f, 156f, size.toFloat(), 156f, paint)

        paint.color = Color.argb(165, 22, 24, 28)
        for (x in 42 until size step 72) {
            canvas.drawCircle(x.toFloat(), 126f, 3.0f, paint)
        }

        // Subtle recessed glowing seam along upper receiver
        paint.color = toColor(gR, gG, gB, 145)
        paint.strokeWidth = 2.0f
        canvas.drawLine(24f, 92f, 180f, 92f, paint)

        return bmp
    }

    fun createWhiteTexture(): Int {
        val bmp = Bitmap.createBitmap(4, 4, Bitmap.Config.ARGB_8888)
        bmp.eraseColor(Color.WHITE)
        val id = uploadTexture(bmp, repeat = true)
        bmp.recycle()
        return id
    }

    private fun uploadTexture(bitmap: Bitmap, repeat: Boolean): Int {
        val ids = IntArray(1)
        GLES30.glGenTextures(1, ids, 0)
        val id = ids[0]
        GLES30.glBindTexture(GLES30.GL_TEXTURE_2D, id)
        val wrap = if (repeat) GLES30.GL_REPEAT else GLES30.GL_CLAMP_TO_EDGE
        GLES30.glTexParameteri(GLES30.GL_TEXTURE_2D, GLES30.GL_TEXTURE_WRAP_S, wrap)
        GLES30.glTexParameteri(GLES30.GL_TEXTURE_2D, GLES30.GL_TEXTURE_WRAP_T, wrap)
        GLES30.glTexParameteri(GLES30.GL_TEXTURE_2D, GLES30.GL_TEXTURE_MIN_FILTER, GLES30.GL_LINEAR_MIPMAP_LINEAR)
        GLES30.glTexParameteri(GLES30.GL_TEXTURE_2D, GLES30.GL_TEXTURE_MAG_FILTER, GLES30.GL_LINEAR)
        GLUtils.texImage2D(GLES30.GL_TEXTURE_2D, 0, bitmap, 0)
        GLES30.glGenerateMipmap(GLES30.GL_TEXTURE_2D)
        return id
    }

    private fun generateTextureBitmap(material: MapMaterial): Bitmap {
        val size = 256
        val bmp = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bmp)
        val paint = Paint()
        val rng = Random(material.ordinal * 997 + 17)

        when (material) {
            MapMaterial.CONCRETE_WALL -> {
                canvas.drawColor(Color.rgb(128, 130, 126))
                // Sunlit weathered concrete variation & rain streaks
                for (i in 0 until 520) {
                    val v = rng.nextInt(98, 152)
                    paint.color = Color.argb(46, v, v + 1, v - 2)
                    canvas.drawCircle(rng.nextFloat() * size, rng.nextFloat() * size, rng.nextFloat() * 18f + 4f, paint)
                }
                for (x in 0 until size step 18) {
                    paint.color = Color.argb(26, 62, 64, 58)
                    paint.strokeWidth = rng.nextFloat() * 4f + 1.5f
                    canvas.drawLine(x.toFloat(), 0f, x + (rng.nextFloat() - 0.5f) * 8f, size.toFloat(), paint)
                }
                // Cracks & architectural panel seams
                paint.color = Color.argb(115, 48, 50, 48)
                paint.strokeWidth = 2f
                for (i in 0 until 16) {
                    var cx = rng.nextFloat() * size
                    var cy = rng.nextFloat() * size
                    for (s in 0 until 5) {
                        val nx = cx + (rng.nextFloat() - 0.5f) * 28f
                        val ny = cy + rng.nextFloat() * 24f
                        canvas.drawLine(cx, cy, nx, ny, paint)
                        cx = nx
                        cy = ny
                    }
                }
                paint.color = Color.argb(95, 40, 42, 42)
                paint.strokeWidth = 3.2f
                canvas.drawLine(0f, 128f, 256f, 128f, paint)
                canvas.drawLine(128f, 0f, 128f, 256f, paint)
            }

            MapMaterial.HOSPITAL_TILE -> {
                canvas.drawColor(Color.rgb(154, 160, 152))
                val step = 32
                for (y in 0 until size step step) {
                    for (x in 0 until size step step) {
                        val shade = rng.nextInt(-14, 14)
                        paint.color = Color.rgb(
                            (152 + shade).coerceIn(90, 205),
                            (160 + shade + rng.nextInt(0, 8)).coerceIn(95, 212),
                            (150 + shade).coerceIn(90, 200)
                        )
                        canvas.drawRect(x + 1f, y + 1f, x + step - 1f, y + step - 1f, paint)
                    }
                }
                paint.color = Color.argb(145, 58, 62, 56)
                paint.strokeWidth = 2f
                for (i in 0..size step step) {
                    canvas.drawLine(i.toFloat(), 0f, i.toFloat(), size.toFloat(), paint)
                    canvas.drawLine(0f, i.toFloat(), size.toFloat(), i.toFloat(), paint)
                }
                for (i in 0 until 110) {
                    paint.color = Color.argb(34, 68, 72, 54)
                    canvas.drawCircle(rng.nextFloat() * size, rng.nextFloat() * size, rng.nextFloat() * 14f + 4f, paint)
                }
            }

            MapMaterial.ASPHALT_GROUND -> {
                canvas.drawColor(Color.rgb(88, 90, 92))
                for (i in 0 until 2000) {
                    val v = rng.nextInt(64, 118)
                    paint.color = Color.rgb(v, v + 1, v + 2)
                    canvas.drawRect(rng.nextFloat() * size, rng.nextFloat() * size, rng.nextFloat() * size + 2.5f, rng.nextFloat() * size + 2.5f, paint)
                }
                // Tire marks & courtyard grit
                for (i in 0 until 75) {
                    paint.color = Color.argb(32, 54, 58, 48)
                    canvas.drawCircle(rng.nextFloat() * size, rng.nextFloat() * size, rng.nextFloat() * 18f + 4f, paint)
                }
            }

            MapMaterial.WOOD_CRATE -> {
                canvas.drawColor(Color.rgb(138, 102, 62))
                for (i in 0 until 64) {
                    paint.color = Color.argb(50, 84, 56, 30)
                    val y = i * 4f
                    canvas.drawLine(0f, y, 256f, y + rng.nextFloat() * 3f, paint)
                }
                paint.color = Color.rgb(92, 64, 34)
                paint.style = Paint.Style.STROKE
                paint.strokeWidth = 18f
                canvas.drawRect(9f, 9f, 247f, 247f, paint)
                paint.strokeWidth = 12f
                canvas.drawLine(16f, 16f, 240f, 240f, paint)
                canvas.drawLine(240f, 16f, 16f, 240f, paint)
                paint.style = Paint.Style.FILL
                // Military stencil mark
                paint.color = Color.argb(120, 32, 30, 26)
                canvas.drawRect(92f, 114f, 164f, 142f, paint)
            }

            MapMaterial.RUSTED_METAL -> {
                canvas.drawColor(Color.rgb(90, 98, 108))
                for (i in 0 until 340) {
                    val rust = rng.nextBoolean()
                    paint.color = if (rust) Color.argb(56, 138, 72, 42) else Color.argb(46, 118, 126, 134)
                    canvas.drawCircle(rng.nextFloat() * size, rng.nextFloat() * size, rng.nextFloat() * 14f + 3f, paint)
                }
                // Corrugated container ribs
                paint.color = Color.argb(72, 42, 48, 54)
                paint.strokeWidth = 5f
                for (x in 16 until size step 24) {
                    canvas.drawLine(x.toFloat(), 0f, x.toFloat(), size.toFloat(), paint)
                }
                paint.color = Color.argb(125, 36, 40, 44)
                paint.strokeWidth = 3f
                canvas.drawRect(4f, 4f, 252f, 252f, paint)
            }

            MapMaterial.DARK_ROOF -> {
                canvas.drawColor(Color.rgb(54, 58, 64))
                for (i in 0 until 240) {
                    val v = rng.nextInt(40, 74)
                    paint.color = Color.argb(65, v, v, v + 4)
                    canvas.drawCircle(rng.nextFloat() * size, rng.nextFloat() * size, rng.nextFloat() * 16f + 4f, paint)
                }
            }

            MapMaterial.MEDICAL_BED -> {
                canvas.drawColor(Color.rgb(162, 168, 170))
                paint.color = Color.rgb(112, 46, 46)
                canvas.drawRect(0f, 0f, 256f, 36f, paint)
                for (i in 0 until 150) {
                    paint.color = Color.argb(35, 102, 106, 108)
                    canvas.drawCircle(rng.nextFloat() * size, rng.nextFloat() * size, rng.nextFloat() * 10f + 2f, paint)
                }
            }

            MapMaterial.SANDBAG -> {
                canvas.drawColor(Color.rgb(148, 134, 102))
                for (y in 0 until size step 32) {
                    paint.color = Color.argb(95, 76, 66, 46)
                    paint.strokeWidth = 3f
                    canvas.drawLine(0f, y.toFloat(), 256f, y.toFloat(), paint)
                    val offset = if ((y / 32) % 2 == 0) 0 else 32
                    for (x in offset until size step 64) {
                        canvas.drawLine(x.toFloat(), y.toFloat(), x.toFloat(), y + 32f, paint)
                    }
                }
            }

            MapMaterial.CONTAINER_BLUE -> {
                canvas.drawColor(Color.rgb(34, 72, 118))
                for (x in 0 until size step 16) {
                    paint.color = Color.argb(110, 18, 42, 74)
                    canvas.drawRect(x.toFloat(), 0f, x + 6f, size.toFloat(), paint)
                    paint.color = Color.argb(55, 86, 138, 196)
                    canvas.drawRect(x + 6f, 0f, x + 10f, size.toFloat(), paint)
                }
                for (i in 0 until 90) {
                    paint.color = Color.argb(42, 128, 72, 42)
                    canvas.drawCircle(rng.nextFloat() * size, rng.nextFloat() * size, rng.nextFloat() * 10f + 2f, paint)
                }
                paint.color = Color.argb(180, 224, 232, 240)
                canvas.drawRect(26f, 44f, 112f, 64f, paint)
            }

            MapMaterial.CONTAINER_RED -> {
                canvas.drawColor(Color.rgb(142, 42, 36))
                for (x in 0 until size step 16) {
                    paint.color = Color.argb(110, 88, 22, 18)
                    canvas.drawRect(x.toFloat(), 0f, x + 6f, size.toFloat(), paint)
                    paint.color = Color.argb(55, 196, 86, 72)
                    canvas.drawRect(x + 6f, 0f, x + 10f, size.toFloat(), paint)
                }
                for (i in 0 until 95) {
                    paint.color = Color.argb(46, 98, 52, 28)
                    canvas.drawCircle(rng.nextFloat() * size, rng.nextFloat() * size, rng.nextFloat() * 11f + 2f, paint)
                }
                paint.color = Color.argb(185, 240, 224, 190)
                canvas.drawRect(136f, 44f, 224f, 64f, paint)
            }

            MapMaterial.BRICK_WALL -> {
                canvas.drawColor(Color.rgb(138, 86, 68))
                val rowH = 24
                val brickW = 48
                for (y in 0 until size step rowH) {
                    val shift = if ((y / rowH) % 2 == 0) 0 else brickW / 2
                    for (x in -brickW until size step brickW) {
                        val shade = rng.nextInt(-18, 18)
                        paint.color = Color.rgb(
                            (138 + shade).coerceIn(85, 185),
                            (84 + shade / 2).coerceIn(52, 125),
                            (66 + shade / 2).coerceIn(40, 102)
                        )
                        canvas.drawRect((x + shift + 2).toFloat(), (y + 2).toFloat(), (x + shift + brickW - 2).toFloat(), (y + rowH - 2).toFloat(), paint)
                    }
                    paint.color = Color.argb(135, 168, 162, 152)
                    paint.strokeWidth = 2.5f
                    canvas.drawLine(0f, y.toFloat(), size.toFloat(), y.toFloat(), paint)
                }
            }

            MapMaterial.DESERT_SAND -> {
                canvas.drawColor(Color.rgb(184, 156, 114))
                for (i in 0 until 1400) {
                    val delta = rng.nextInt(-22, 22)
                    paint.color = Color.rgb(
                        (184 + delta).coerceIn(130, 222),
                        (156 + delta).coerceIn(110, 194),
                        (114 + delta).coerceIn(82, 152)
                    )
                    canvas.drawRect(rng.nextFloat() * size, rng.nextFloat() * size, rng.nextFloat() * size + 3f, rng.nextFloat() * size + 2f, paint)
                }
                for (y in 12 until size step 28) {
                    paint.color = Color.argb(36, 138, 110, 74)
                    paint.strokeWidth = 4f
                    canvas.drawLine(0f, y.toFloat(), size.toFloat(), y + (rng.nextFloat() - 0.5f) * 10f, paint)
                }
            }

            MapMaterial.SCHOOL_BUS -> {
                canvas.drawColor(Color.rgb(204, 148, 34))
                // Dark weathered lower trim + shattered dark window band + black safety stripe
                paint.color = Color.rgb(34, 38, 44)
                canvas.drawRect(0f, 38f, size.toFloat(), 112f, paint)
                paint.color = Color.rgb(22, 24, 28)
                canvas.drawRect(0f, 132f, size.toFloat(), 150f, paint)
                for (x in 16 until size step 64) {
                    paint.color = Color.rgb(188, 136, 30)
                    canvas.drawRect(x.toFloat(), 44f, x + 10f, 108f, paint)
                }
                for (i in 0 until 85) {
                    paint.color = Color.argb(46, 108, 64, 28)
                    canvas.drawCircle(rng.nextFloat() * size, rng.nextFloat() * size, rng.nextFloat() * 12f + 3f, paint)
                }
            }
        }
        return bmp
    }
}
