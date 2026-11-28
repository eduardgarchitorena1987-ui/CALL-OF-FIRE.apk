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

    fun loadAllWeaponSkinTextures(): Map<WeaponSkin, Int> {
        return WeaponSkin.entries.associateWith { skin ->
            val bmp = generateWeaponSkinBitmap(skin)
            val texId = uploadTexture(bmp, repeat = true)
            bmp.recycle()
            texId
        }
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
        paint.strokeWidth = 1.5f
        for (y in 0 until size step 2) {
            val delta = rng.nextInt(-18, 18)
            paint.color = Color.argb(
                36,
                ((bR * 255f).toInt() + delta).coerceIn(0, 255),
                ((bG * 255f).toInt() + delta).coerceIn(0, 255),
                ((bB * 255f).toInt() + delta).coerceIn(0, 255)
            )
            canvas.drawLine(0f, y.toFloat(), size.toFloat(), y.toFloat(), paint)
        }

        if (skin.weapon == WeaponType.SNIPER) {
            // Crystalline shards & glowing lotus filigree veins
            for (i in 0 until 26) {
                paint.color = toColor(aR, aG, aB, rng.nextInt(45, 130))
                val cx = rng.nextFloat() * size
                val cy = rng.nextFloat() * size
                val w = rng.nextFloat() * 58f + 16f
                val h = rng.nextFloat() * 24f + 6f
                canvas.drawRect(cx, cy, cx + w, cy + h, paint)
            }
            paint.color = toColor(tR, tG, tB, 210)
            paint.strokeWidth = 3.2f
            for (i in 0 until 12) {
                val y = 18f + i * 20f
                canvas.drawLine(0f, y, size.toFloat(), y + (rng.nextFloat() - 0.5f) * 26f, paint)
            }
            // Inner glowing plasma trace line
            paint.color = toColor(gR, gG, gB, 230)
            paint.strokeWidth = 4f
            canvas.drawLine(0f, 128f, size.toFloat(), 128f, paint)
        } else {
            // Mecha armor panel seams, beveled diagonal hazard stripes & cooling grille
            paint.color = toColor(aR, aG, aB, 210)
            canvas.drawRect(0f, 152f, size.toFloat(), size.toFloat(), paint)

            paint.color = toColor(tR, tG, tB, 235)
            paint.strokeWidth = 5f
            canvas.drawLine(0f, 150f, size.toFloat(), 150f, paint)
            canvas.drawLine(0f, 34f, size.toFloat(), 34f, paint)

            // Precision armor seams & rivets
            paint.color = Color.argb(175, 18, 22, 26)
            paint.strokeWidth = 2.6f
            for (x in 32 until size step 64) {
                canvas.drawLine(x.toFloat(), 0f, x - 24f, size.toFloat(), paint)
                canvas.drawCircle(x - 8f, 48f, 3.2f, paint)
                canvas.drawCircle(x - 16f, 136f, 3.2f, paint)
            }
            // Glowing thruster energy seam
            paint.color = toColor(gR, gG, gB, 215)
            paint.strokeWidth = 4.5f
            canvas.drawLine(18f, 94f, 148f, 94f, paint)
        }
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
                canvas.drawColor(Color.rgb(92, 96, 94))
                // Weathered concrete blotches & vertical stains
                for (i in 0 until 450) {
                    val v = rng.nextInt(70, 118)
                    paint.color = Color.argb(42, v, v + 2, v)
                    val x = rng.nextFloat() * size
                    val y = rng.nextFloat() * size
                    val r = rng.nextFloat() * 18f + 4f
                    canvas.drawCircle(x, y, r, paint)
                }
                // Peeling paint / cracks
                paint.color = Color.argb(110, 42, 46, 44)
                paint.strokeWidth = 2f
                for (i in 0 until 14) {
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
                // Panel seam lines
                paint.color = Color.argb(80, 35, 38, 38)
                paint.strokeWidth = 3f
                canvas.drawLine(0f, 128f, 256f, 128f, paint)
                canvas.drawLine(128f, 0f, 128f, 256f, paint)
            }

            MapMaterial.HOSPITAL_TILE -> {
                canvas.drawColor(Color.rgb(126, 134, 128))
                val step = 32
                for (y in 0 until size step step) {
                    for (x in 0 until size step step) {
                        val shade = rng.nextInt(-14, 14)
                        val greenish = rng.nextInt(0, 10)
                        paint.color = Color.rgb(
                            (124 + shade).coerceIn(60, 180),
                            (134 + shade + greenish).coerceIn(65, 190),
                            (126 + shade).coerceIn(60, 180)
                        )
                        canvas.drawRect(x + 1f, y + 1f, x + step - 1f, y + step - 1f, paint)
                    }
                }
                // Grimy grout lines & mildew stains
                paint.color = Color.argb(135, 48, 52, 46)
                paint.strokeWidth = 2f
                for (i in 0..size step step) {
                    canvas.drawLine(i.toFloat(), 0f, i.toFloat(), size.toFloat(), paint)
                    canvas.drawLine(0f, i.toFloat(), size.toFloat(), i.toFloat(), paint)
                }
                for (i in 0 until 120) {
                    paint.color = Color.argb(38, 56, 62, 42)
                    canvas.drawCircle(rng.nextFloat() * size, rng.nextFloat() * size, rng.nextFloat() * 14f + 4f, paint)
                }
            }

            MapMaterial.ASPHALT_GROUND -> {
                canvas.drawColor(Color.rgb(54, 58, 62))
                for (i in 0 until 1600) {
                    val v = rng.nextInt(34, 88)
                    paint.color = Color.rgb(v, v + 2, v + 4)
                    val x = rng.nextFloat() * size
                    val y = rng.nextFloat() * size
                    canvas.drawRect(x, y, x + 2.5f, y + 2.5f, paint)
                }
                // Faint courtyard moss & cracks
                for (i in 0 until 70) {
                    paint.color = Color.argb(40, 48, 68, 44)
                    canvas.drawCircle(rng.nextFloat() * size, rng.nextFloat() * size, rng.nextFloat() * 16f + 4f, paint)
                }
            }

            MapMaterial.WOOD_CRATE -> {
                canvas.drawColor(Color.rgb(112, 82, 48))
                for (i in 0 until 64) {
                    paint.color = Color.argb(45, 72, 48, 26)
                    val y = i * 4f
                    canvas.drawLine(0f, y, 256f, y + rng.nextFloat() * 3f, paint)
                }
                // Military crate border & cross brace
                paint.color = Color.rgb(78, 54, 30)
                paint.style = Paint.Style.STROKE
                paint.strokeWidth = 18f
                canvas.drawRect(9f, 9f, 247f, 247f, paint)
                paint.strokeWidth = 12f
                canvas.drawLine(16f, 16f, 240f, 240f, paint)
                paint.style = Paint.Style.FILL
            }

            MapMaterial.RUSTED_METAL -> {
                canvas.drawColor(Color.rgb(66, 70, 76))
                for (i in 0 until 320) {
                    val rust = rng.nextBoolean()
                    paint.color = if (rust) Color.argb(55, 118, 56, 32) else Color.argb(45, 90, 96, 102)
                    canvas.drawCircle(rng.nextFloat() * size, rng.nextFloat() * size, rng.nextFloat() * 14f + 3f, paint)
                }
                paint.color = Color.argb(110, 32, 34, 38)
                paint.strokeWidth = 3f
                canvas.drawRect(4f, 4f, 252f, 252f, paint)
            }

            MapMaterial.DARK_ROOF -> {
                canvas.drawColor(Color.rgb(38, 41, 46))
                for (i in 0 until 240) {
                    val v = rng.nextInt(26, 56)
                    paint.color = Color.argb(65, v, v, v + 4)
                    canvas.drawCircle(rng.nextFloat() * size, rng.nextFloat() * size, rng.nextFloat() * 16f + 4f, paint)
                }
            }

            MapMaterial.MEDICAL_BED -> {
                canvas.drawColor(Color.rgb(138, 144, 146))
                paint.color = Color.rgb(86, 40, 40)
                canvas.drawRect(0f, 0f, 256f, 36f, paint)
                for (i in 0 until 150) {
                    paint.color = Color.argb(35, 92, 96, 98)
                    canvas.drawCircle(rng.nextFloat() * size, rng.nextFloat() * size, rng.nextFloat() * 10f + 2f, paint)
                }
            }

            MapMaterial.SANDBAG -> {
                canvas.drawColor(Color.rgb(122, 110, 82))
                for (y in 0 until size step 32) {
                    paint.color = Color.argb(90, 68, 58, 40)
                    paint.strokeWidth = 3f
                    canvas.drawLine(0f, y.toFloat(), 256f, y.toFloat(), paint)
                    val offset = if ((y / 32) % 2 == 0) 0 else 32
                    for (x in offset until size step 64) {
                        canvas.drawLine(x.toFloat(), y.toFloat(), x.toFloat(), y + 32f, paint)
                    }
                }
            }
        }
        return bmp
    }
}
