package com.example.renderer

import android.opengl.GLES30
import android.opengl.Matrix
import com.example.map.MapBox
import com.example.map.MapMaterial
import com.example.model.CombatantSnapshot
import com.example.model.OperatorSkin
import com.example.model.OperatorTier
import com.example.model.ResolvedWeaponAppearance
import com.example.model.Stance
import com.example.model.Team
import com.example.model.WeaponCategory
import com.example.model.WeaponModelProfile
import com.example.renderer.Tactical3DDraw.appendBoxVertices
import com.example.renderer.Tactical3DDraw.pushQuad
import com.example.renderer.Tactical3DDraw.pushVert
import com.example.renderer.Tactical3DDraw.uploadVbo
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.nio.FloatBuffer
import kotlin.math.cos
import kotlin.math.sin

class TacticalMesh(val vboId: Int, val vertexCount: Int)

class TacticalMeshBank {
    val unitCube: TacticalMesh = createUnitCubeMesh()
    val diamondCore: TacticalMesh = createDiamondCoreMesh()
    val bevelWedge: TacticalMesh = createBevelWedgeMesh()
    val cylinder: TacticalMesh = createCylinderMesh(16)
    val zTube: TacticalMesh = createZTubeMesh(16)
    val chamferedBox: TacticalMesh = createChamferedBoxMesh()
    val curvedMag: TacticalMesh = createCurvedMagMesh()
    val contouredStock: TacticalMesh = createContouredStockMesh()
    val dome: TacticalMesh = createDomeMesh(12)

    private fun createUnitCubeMesh(): TacticalMesh {
        val verts = ArrayList<Float>(36 * 8)
        appendBoxVertices(
            verts,
            MapBox(-0.5f, -0.5f, -0.5f, 0.5f, 0.5f, 0.5f, MapMaterial.CONCRETE_WALL, uvScale = 1f)
        )
        val arr = verts.toFloatArray()
        return TacticalMesh(uploadVbo(arr), arr.size / 8)
    }

    private fun createDiamondCoreMesh(): TacticalMesh {
        val out = ArrayList<Float>(24 * 8)
        val top = floatArrayOf(0f, 0.5f, 0f)
        val bot = floatArrayOf(0f, -0.5f, 0f)
        val px = floatArrayOf(0.5f, 0f, 0f)
        val nx = floatArrayOf(-0.5f, 0f, 0f)
        val pz = floatArrayOf(0f, 0f, 0.5f)
        val nz = floatArrayOf(0f, 0f, -0.5f)

        fun tri(a: FloatArray, b: FloatArray, c: FloatArray) {
            val ux = b[0] - a[0]; val uy = b[1] - a[1]; val uz = b[2] - a[2]
            val vx = c[0] - a[0]; val vy = c[1] - a[1]; val vz = c[2] - a[2]
            val nxv = uy * vz - uz * vy
            val nyv = uz * vx - ux * vz
            val nzv = ux * vy - uy * vx
            val len = kotlin.math.sqrt(nxv * nxv + nyv * nyv + nzv * nzv).coerceAtLeast(1e-4f)
            pushVert(out, a[0], a[1], a[2], nxv / len, nyv / len, nzv / len, 0.5f, 0f)
            pushVert(out, b[0], b[1], b[2], nxv / len, nyv / len, nzv / len, 0f, 1f)
            pushVert(out, c[0], c[1], c[2], nxv / len, nyv / len, nzv / len, 1f, 1f)
        }

        tri(top, pz, px); tri(top, px, nz); tri(top, nz, nx); tri(top, nx, pz)
        tri(bot, px, pz); tri(bot, nz, px); tri(bot, nx, nz); tri(bot, pz, nx)
        val arr = out.toFloatArray()
        return TacticalMesh(uploadVbo(arr), arr.size / 8)
    }

    private fun createBevelWedgeMesh(): TacticalMesh {
        val out = ArrayList<Float>(36 * 8)
        val xL = -0.5f; val xR = 0.5f
        val yB = -0.5f; val yT = 0.5f
        val zF = -0.5f; val zK = 0.5f
        val fL = -0.18f; val fR = 0.18f; val fB = -0.22f; val fT = 0.25f

        pushQuad(out, fR, fB, zF, fL, fB, zF, fL, fT, zF, fR, fT, zF, 0f, 0f, -1f, 1f, 1f)
        pushQuad(out, xL, yB, zK, xR, yB, zK, xR, yT, zK, xL, yT, zK, 0f, 0f, 1f, 1f, 1f)
        pushQuad(out, fL, fB, zF, xL, yB, zK, xL, yT, zK, fL, fT, zF, -0.94f, 0f, -0.34f, 1f, 1f)
        pushQuad(out, xR, yB, zK, fR, fB, zF, fR, fT, zF, xR, yT, zK, 0.94f, 0f, -0.34f, 1f, 1f)
        pushQuad(out, xL, yT, zK, xR, yT, zK, fR, fT, zF, fL, fT, zF, 0f, 0.94f, -0.32f, 1f, 1f)
        pushQuad(out, fL, fB, zF, fR, fB, zF, xR, yB, zK, xL, yB, zK, 0f, -0.94f, -0.32f, 1f, 1f)
        val arr = out.toFloatArray()
        return TacticalMesh(uploadVbo(arr), arr.size / 8)
    }

    private fun createCylinderMesh(segments: Int): TacticalMesh {
        val out = ArrayList<Float>(segments * 12 * 8)
        val step = (2.0 * Math.PI) / segments
        for (i in 0 until segments) {
            val a0 = i * step; val a1 = (i + 1) * step
            val s0 = sin(a0).toFloat(); val c0 = cos(a0).toFloat()
            val s1 = sin(a1).toFloat(); val c1 = cos(a1).toFloat()
            val x0 = 0.5f * s0; val z0 = 0.5f * c0
            val x1 = 0.5f * s1; val z1 = 0.5f * c1
            val nx = (s0 + s1) * 0.5f; val nz = (c0 + c1) * 0.5f
            pushQuad(out, x0, -0.5f, z0, x1, -0.5f, z1, x1, 0.5f, z1, x0, 0.5f, z0, nx, 0f, nz, 1f, 1f)
            pushVert(out, 0f, 0.5f, 0f, 0f, 1f, 0f, 0.5f, 0.5f)
            pushVert(out, x0, 0.5f, z0, 0f, 1f, 0f, 0f, 1f)
            pushVert(out, x1, 0.5f, z1, 0f, 1f, 0f, 1f, 1f)
            pushVert(out, 0f, -0.5f, 0f, 0f, -1f, 0f, 0.5f, 0.5f)
            pushVert(out, x1, -0.5f, z1, 0f, -1f, 0f, 1f, 0f)
            pushVert(out, x0, -0.5f, z0, 0f, -1f, 0f, 0f, 0f)
        }
        val arr = out.toFloatArray()
        return TacticalMesh(uploadVbo(arr), arr.size / 8)
    }

    private fun createZTubeMesh(segments: Int): TacticalMesh {
        val out = ArrayList<Float>(segments * 12 * 8)
        val step = (2.0 * Math.PI) / segments
        for (i in 0 until segments) {
            val a0 = i * step; val a1 = (i + 1) * step
            val c0 = cos(a0).toFloat(); val s0 = sin(a0).toFloat()
            val c1 = cos(a1).toFloat(); val s1 = sin(a1).toFloat()
            val x0 = 0.5f * c0; val y0 = 0.5f * s0
            val x1 = 0.5f * c1; val y1 = 0.5f * s1
            val nx = (c0 + c1) * 0.5f; val ny = (s0 + s1) * 0.5f
            pushQuad(out, x0, y0, -0.5f, x1, y1, -0.5f, x1, y1, 0.5f, x0, y0, 0.5f, nx, ny, 0f, 1f, 1f)
            pushVert(out, 0f, 0f, 0.5f, 0f, 0f, 1f, 0.5f, 0.5f)
            pushVert(out, x0, y0, 0.5f, 0f, 0f, 1f, 0f, 1f)
            pushVert(out, x1, y1, 0.5f, 0f, 0f, 1f, 1f, 1f)
            pushVert(out, 0f, 0f, -0.5f, 0f, 0f, -1f, 0.5f, 0.5f)
            pushVert(out, x1, y1, -0.5f, 0f, 0f, -1f, 1f, 0f)
            pushVert(out, x0, y0, -0.5f, 0f, 0f, -1f, 0f, 0f)
        }
        val arr = out.toFloatArray()
        return TacticalMesh(uploadVbo(arr), arr.size / 8)
    }

    private fun createChamferedBoxMesh(): TacticalMesh {
        val c = 0.50f; val k = 0.36f
        val pts = arrayOf(
            floatArrayOf(c, -k), floatArrayOf(c, k), floatArrayOf(k, c), floatArrayOf(-k, c),
            floatArrayOf(-c, k), floatArrayOf(-c, -k), floatArrayOf(-k, -c), floatArrayOf(k, -c)
        )
        val out = ArrayList<Float>(pts.size * 12 * 8)
        for (i in pts.indices) {
            val p0 = pts[i]; val p1 = pts[(i + 1) % pts.size]
            val mx = (p0[0] + p1[0]) * 0.5f; val my = (p0[1] + p1[1]) * 0.5f
            val len = kotlin.math.sqrt(mx * mx + my * my).coerceAtLeast(1e-4f)
            pushQuad(out, p0[0], p0[1], -0.5f, p1[0], p1[1], -0.5f, p1[0], p1[1], 0.5f, p0[0], p0[1], 0.5f, mx / len, my / len, 0f, 1f, 1f)
            pushVert(out, 0f, 0f, 0.5f, 0f, 0f, 1f, 0.5f, 0.5f)
            pushVert(out, p0[0], p0[1], 0.5f, 0f, 0f, 1f, 0f, 1f)
            pushVert(out, p1[0], p1[1], 0.5f, 0f, 0f, 1f, 1f, 1f)
            pushVert(out, 0f, 0f, -0.5f, 0f, 0f, -1f, 0.5f, 0.5f)
            pushVert(out, p1[0], p1[1], -0.5f, 0f, 0f, -1f, 1f, 0f)
            pushVert(out, p0[0], p0[1], -0.5f, 0f, 0f, -1f, 0f, 0f)
        }
        val arr = out.toFloatArray()
        return TacticalMesh(uploadVbo(arr), arr.size / 8)
    }

    private fun createContouredStockMesh(): TacticalMesh {
        val out = ArrayList<Float>(36 * 8)
        val xL = -0.5f; val xR = 0.5f
        val zF = -0.5f; val zK = 0.5f
        val yFB = -0.14f; val yFT = 0.46f
        val yKB = -0.50f; val yKT = 0.50f
        val xFL = -0.36f; val xFR = 0.36f

        pushQuad(out, xFR, yFB, zF, xFL, yFB, zF, xFL, yFT, zF, xFR, yFT, zF, 0f, 0f, -1f, 1f, 1f)
        pushQuad(out, xL, yKB, zK, xR, yKB, zK, xR, yKT, zK, xL, yKT, zK, 0f, 0f, 1f, 1f, 1f)
        pushQuad(out, xFL, yFB, zF, xL, yKB, zK, xL, yKT, zK, xFL, yFT, zF, -0.98f, 0f, -0.18f, 1f, 1f)
        pushQuad(out, xR, yKB, zK, xFR, yFB, zF, xFR, yFT, zF, xR, yKT, zK, 0.98f, 0f, -0.18f, 1f, 1f)
        pushQuad(out, xL, yKT, zK, xR, yKT, zK, xFR, yFT, zF, xFL, yFT, zF, 0f, 0.99f, -0.04f, 1f, 1f)
        pushQuad(out, xFL, yFB, zF, xFR, yFB, zF, xR, yKB, zK, xL, yKB, zK, 0f, -0.92f, -0.38f, 1f, 1f)
        val arr = out.toFloatArray()
        return TacticalMesh(uploadVbo(arr), arr.size / 8)
    }

    private fun createCurvedMagMesh(): TacticalMesh {
        val out = ArrayList<Float>(120 * 8)
        val slices = 5
        val zCenters = floatArrayOf(0.18f, 0.12f, 0.02f, -0.13f, -0.32f, -0.52f)
        val yLevels = floatArrayOf(0.50f, 0.30f, 0.10f, -0.10f, -0.30f, -0.50f)
        val zHalf = 0.42f; val xHalf = 0.50f

        for (i in 0 until slices) {
            val yT = yLevels[i]; val yB = yLevels[i + 1]
            val zTf = zCenters[i] - zHalf; val zTb = zCenters[i] + zHalf
            val zBf = zCenters[i + 1] - zHalf; val zBb = zCenters[i + 1] + zHalf
            pushQuad(out, xHalf, yB, zBf, -xHalf, yB, zBf, -xHalf, yT, zTf, xHalf, yT, zTf, 0f, -0.25f, -0.96f, 1f, 1f)
            pushQuad(out, -xHalf, yB, zBb, xHalf, yB, zBb, xHalf, yT, zTb, -xHalf, yT, zTb, 0f, 0.25f, 0.96f, 1f, 1f)
            pushQuad(out, -xHalf, yB, zBf, -xHalf, yB, zBb, -xHalf, yT, zTb, -xHalf, yT, zTf, -1f, 0f, 0f, 1f, 1f)
            pushQuad(out, xHalf, yB, zBb, xHalf, yB, zBf, xHalf, yT, zTf, xHalf, yT, zTb, 1f, 0f, 0f, 1f, 1f)
        }
        pushQuad(out, -xHalf, yLevels[0], zCenters[0] + zHalf, xHalf, yLevels[0], zCenters[0] + zHalf, xHalf, yLevels[0], zCenters[0] - zHalf, -xHalf, yLevels[0], zCenters[0] - zHalf, 0f, 1f, 0f, 1f, 1f)
        pushQuad(out, -xHalf, yLevels[slices], zCenters[slices] - zHalf, xHalf, yLevels[slices], zCenters[slices] - zHalf, xHalf, yLevels[slices], zCenters[slices] + zHalf, -xHalf, yLevels[slices], zCenters[slices] + zHalf, 0f, -1f, 0f, 1f, 1f)
        val arr = out.toFloatArray()
        return TacticalMesh(uploadVbo(arr), arr.size / 8)
    }

    private fun createDomeMesh(segments: Int): TacticalMesh {
        val out = ArrayList<Float>(segments * 18 * 8)
        val rings = listOf(-0.40f to 0.50f, 0.05f to 0.50f, 0.34f to 0.36f, 0.50f to 0.02f)
        val step = (2.0 * Math.PI) / segments
        for (r in 0 until rings.lastIndex) {
            val (yB, radB) = rings[r]; val (yT, radT) = rings[r + 1]
            for (i in 0 until segments) {
                val a0 = i * step; val a1 = (i + 1) * step
                val s0 = sin(a0).toFloat(); val c0 = cos(a0).toFloat()
                val s1 = sin(a1).toFloat(); val c1 = cos(a1).toFloat()
                val nx = (s0 + s1) * 0.5f; val nz = (c0 + c1) * 0.5f
                val ny = if (r == 0) 0f else 0.55f
                pushQuad(out, radB * s0, yB, radB * c0, radB * s1, yB, radB * c1, radT * s1, yT, radT * c1, radT * s0, yT, radT * c0, nx, ny, nz, 1f, 1f)
            }
        }
        val arr = out.toFloatArray()
        return TacticalMesh(uploadVbo(arr), arr.size / 8)
    }
}

class TacticalShaderBindings(val program: Int) {
    val uMvpLoc = GLES30.glGetUniformLocation(program, "uMVP")
    val uModelLoc = GLES30.glGetUniformLocation(program, "uModel")
    val uColorLoc = GLES30.glGetUniformLocation(program, "uColor")
    val uTexLoc = GLES30.glGetUniformLocation(program, "uTex")
    val uCamPosLoc = GLES30.glGetUniformLocation(program, "uCamPos")
    val uFogEnabledLoc = GLES30.glGetUniformLocation(program, "uFogEnabled")
    val uFogColorLoc = GLES30.glGetUniformLocation(program, "uFogColor")
    val uMuzzlePosLoc = GLES30.glGetUniformLocation(program, "uMuzzlePos")
    val uMuzzleStrengthLoc = GLES30.glGetUniformLocation(program, "uMuzzleStrength")
    val uUnlitLoc = GLES30.glGetUniformLocation(program, "uUnlit")
    val uSpecStrengthLoc = GLES30.glGetUniformLocation(program, "uSpecStrength")
    val uIsViewmodelLoc = GLES30.glGetUniformLocation(program, "uIsViewmodel")
}

object Tactical3DDraw {
    private val localPartMatrix = FloatArray(16)
    private val finalModelMatrix = FloatArray(16)
    private val finalMvpMatrix = FloatArray(16)

    fun drawMesh(mesh: TacticalMesh) {
        GLES30.glBindBuffer(GLES30.GL_ARRAY_BUFFER, mesh.vboId)
        val stride = 8 * 4
        GLES30.glEnableVertexAttribArray(0)
        GLES30.glVertexAttribPointer(0, 3, GLES30.GL_FLOAT, false, stride, 0)
        GLES30.glEnableVertexAttribArray(1)
        GLES30.glVertexAttribPointer(1, 3, GLES30.GL_FLOAT, false, stride, 3 * 4)
        GLES30.glEnableVertexAttribArray(2)
        GLES30.glVertexAttribPointer(2, 2, GLES30.GL_FLOAT, false, stride, 6 * 4)
        GLES30.glDrawArrays(GLES30.GL_TRIANGLES, 0, mesh.vertexCount)
        GLES30.glBindBuffer(GLES30.GL_ARRAY_BUFFER, 0)
    }

    private fun drawWeaponLocal(
        parentMatrix: FloatArray,
        vpMatrix: FloatArray,
        shaders: TacticalShaderBindings,
        lx: Float, ly: Float, lz: Float,
        sx: Float, sy: Float, sz: Float,
        localPitchDeg: Float,
        localYawDeg: Float,
        localRollDeg: Float,
        r: Float, g: Float, b: Float, a: Float = 1f,
        mesh: TacticalMesh
    ) {
        Matrix.setIdentityM(localPartMatrix, 0)
        Matrix.translateM(localPartMatrix, 0, lx, ly, lz)
        if (localYawDeg != 0f) Matrix.rotateM(localPartMatrix, 0, localYawDeg, 0f, 1f, 0f)
        if (localRollDeg != 0f) Matrix.rotateM(localPartMatrix, 0, localRollDeg, 0f, 0f, 1f)
        if (localPitchDeg != 0f) Matrix.rotateM(localPartMatrix, 0, localPitchDeg, 1f, 0f, 0f)
        Matrix.scaleM(localPartMatrix, 0, sx, sy, sz)
        Matrix.multiplyMM(finalModelMatrix, 0, parentMatrix, 0, localPartMatrix, 0)
        Matrix.multiplyMM(finalMvpMatrix, 0, vpMatrix, 0, finalModelMatrix, 0)
        GLES30.glUniformMatrix4fv(shaders.uModelLoc, 1, false, finalModelMatrix, 0)
        GLES30.glUniformMatrix4fv(shaders.uMvpLoc, 1, false, finalMvpMatrix, 0)
        GLES30.glUniform4f(shaders.uColorLoc, r, g, b, a)
        drawMesh(mesh)
    }

    /**
     * Renders any of the 30 realistic CODM firearms as a single rigid parent-transformed assembly.
     * Forward muzzle faces -Z in weapon-local space (or rotated by parentMatrix in 3P / Lobby).
     */
    fun drawRigidWeapon(
        parentMatrix: FloatArray,
        vpMatrix: FloatArray,
        shaders: TacticalShaderBindings,
        meshes: TacticalMeshBank,
        appearance: ResolvedWeaponAppearance,
        skinTex: Int,
        whiteTexture: Int,
        boltKickZ: Float = 0f,
        cycleSin: Float = 0f,
        magDrop: Float = 0f,
        muzzleFlashTimer: Float = 0f,
        pulseTime: Float = 0f,
        isShowcase: Boolean = false,
        bladeExtend: Float = 1f
    ) {
        val (rawBR, rawBG, rawBB) = appearance.baseRgb
        val bR = (rawBR * 1.05f + 0.04f).coerceIn(0.08f, 0.95f)
        val bG = (rawBG * 1.05f + 0.04f).coerceIn(0.08f, 0.95f)
        val bB = (rawBB * 1.05f + 0.04f).coerceIn(0.08f, 0.95f)
        val (aR, aG, aB) = appearance.accentRgb
        val (tR, tG, tB) = appearance.trimRgb
        val (gR, gG, gB) = appearance.glowRgb
        val mythic = appearance.hasMythicCore
        val glowPulse = 0.80f + 0.20f * sin(pulseTime)
        val steelR = 0.17f; val steelG = 0.18f; val steelB = 0.22f
        val darkSteelR = 0.11f; val darkSteelG = 0.12f; val darkSteelB = 0.14f
        val polymerR = 0.10f; val polymerG = 0.11f; val polymerB = 0.13f
        val woodR = 0.44f; val woodG = 0.24f; val woodB = 0.13f
        val profile = appearance.weapon.modelProfile

        fun part(
            lx: Float, ly: Float, lz: Float,
            sx: Float, sy: Float, sz: Float,
            r: Float, g: Float, b: Float,
            mesh: TacticalMesh = meshes.unitCube,
            p: Float = 0f, y: Float = 0f, rl: Float = 0f
        ) {
            drawWeaponLocal(parentMatrix, vpMatrix, shaders, lx, ly, lz, sx, sy, sz, p, y, rl, r, g, b, 1f, mesh)
        }

        GLES30.glUniform1f(shaders.uSpecStrengthLoc, if (isShowcase) 1.55f else 1.38f)

        when (profile) {
            WeaponModelProfile.AR_CARBINE, WeaponModelProfile.AR_MODULAR -> {
                val isMod = profile == WeaponModelProfile.AR_MODULAR
                GLES30.glBindTexture(GLES30.GL_TEXTURE_2D, whiteTexture)
                if (!isMod) {
                    part(0f, 0.014f, 0.16f, 0.030f, 0.030f, 0.16f, steelR, steelG, steelB, meshes.zTube)
                }
                part(0f, -0.006f, 0.21f, if (isMod) 0.050f else 0.044f, 0.078f, 0.19f, polymerR, polymerG, polymerB, meshes.contouredStock)

                GLES30.glBindTexture(GLES30.GL_TEXTURE_2D, skinTex)
                part(0f, 0.014f, -0.04f, 0.058f, 0.076f, 0.34f, bR, bG, bB, meshes.chamferedBox)
                part(0f, 0.020f, -0.34f, if (isMod) 0.056f else 0.050f, 0.062f, 0.28f, bR * 0.94f, bG * 0.94f, bB * 0.94f, meshes.chamferedBox)

                GLES30.glBindTexture(GLES30.GL_TEXTURE_2D, whiteTexture)
                part(-0.027f, 0.024f, -0.04f + boltKickZ, 0.008f, 0.020f, 0.078f, 0.56f, 0.58f, 0.62f)
                part(0f, 0.042f, 0.115f + boltKickZ * 0.5f, 0.042f, 0.012f, 0.018f, tR * 0.85f, tG * 0.85f, tB * 0.85f, meshes.chamferedBox)
                // Pistol grip + trigger guard + curved trigger
                part(0f, -0.070f, 0.075f, 0.036f, 0.096f, 0.046f, polymerR, polymerG, polymerB, meshes.chamferedBox, p = -20f)
                part(0f, -0.044f, 0.020f, 0.014f, 0.008f, 0.054f, steelR, steelG, steelB)
                part(0f, -0.032f, 0.030f, 0.006f, 0.020f, 0.007f, tR, tG, tB, p = -16f)
                // Curved 30-rd STANAG magazine + baseplate
                part(0f, -0.095f + magDrop, -0.088f, 0.034f, 0.145f, 0.068f, darkSteelR * 1.25f, darkSteelG * 1.25f, darkSteelB * 1.25f, meshes.curvedMag)
                // Foregrip
                part(0f, -0.034f, -0.30f, 0.032f, if (isMod) 0.076f else 0.054f, 0.044f, polymerR, polymerG, polymerB, meshes.chamferedBox, p = if (isMod) 0f else 22f)
                // Barrel + suppressor or 3-prong brake
                part(0f, 0.022f, -0.56f, 0.022f, 0.022f, 0.24f, steelR, steelG, steelB, meshes.zTube)
                if (!isMod) {
                    part(0f, 0.022f, -0.70f, 0.038f, 0.038f, 0.13f, darkSteelR, darkSteelG, darkSteelB, meshes.zTube)
                    part(0f, 0.022f, -0.766f, 0.016f, 0.016f, 0.006f, 0.02f, 0.02f, 0.03f, meshes.zTube)
                } else {
                    part(0f, 0.022f, -0.70f, 0.032f, 0.032f, 0.065f, tR * 0.8f, tG * 0.8f, tB * 0.8f, meshes.zTube)
                    part(0f, 0.022f, -0.734f, 0.015f, 0.015f, 0.006f, 0.02f, 0.02f, 0.03f, meshes.zTube)
                }
                // Full Picatinny Rail + Holographic EOTech / Prism Optic centered at ly = +0.088
                part(0f, 0.054f, -0.15f, 0.030f, 0.010f, 0.48f, steelR, steelG, steelB, meshes.chamferedBox)
                part(0f, 0.063f, -0.02f, 0.036f, 0.012f, 0.072f, polymerR, polymerG, polymerB, meshes.chamferedBox)
                part(-0.021f, 0.088f, -0.02f, 0.006f, 0.044f, 0.066f, steelR * 1.15f, steelG * 1.15f, steelB * 1.15f)
                part(0.021f, 0.088f, -0.02f, 0.006f, 0.044f, 0.066f, steelR * 1.15f, steelG * 1.15f, steelB * 1.15f)
                part(0f, 0.110f, -0.02f, 0.048f, 0.008f, 0.068f, steelR * 1.15f, steelG * 1.15f, steelB * 1.15f, meshes.chamferedBox)
                part(0f, 0.068f, -0.45f, 0.014f, 0.022f, 0.018f, steelR, steelG, steelB)

                GLES30.glUniform1i(shaders.uUnlitLoc, 1)
                part(0f, 0.088f, -0.02f, 0.0045f, 0.0045f, 0.004f, gR, gG, gB)
                if (mythic) {
                    part(-0.027f, 0.020f, -0.32f, 0.004f, 0.008f, 0.20f, gR * glowPulse, gG * glowPulse, gB * glowPulse)
                    if (!isMod) part(0f, 0.022f, -0.642f, 0.039f, 0.039f, 0.008f, gR * glowPulse, gG * glowPulse, gB * glowPulse, meshes.zTube)
                }
                if (muzzleFlashTimer > 0f) {
                    part(0f, 0.022f, -0.80f, 0.20f, 0.20f, 0.08f, 1.0f, 0.74f, 0.26f, meshes.diamondCore, p = 45f)
                }
                GLES30.glUniform1i(shaders.uUnlitLoc, 0)
            }

            WeaponModelProfile.AR_KALASH -> {
                // Iconic AK-47 / AK117 Kalashnikov geometry: wood/polymer stock, stamped receiver, gas tube, front sight tower, high-sweep curved mag
                val isAk47 = appearance.weapon == com.example.model.WeaponType.AK47
                val stockR = if (isAk47) woodR else polymerR
                val stockG = if (isAk47) woodG else polymerG
                val stockB = if (isAk47) woodB else polymerB

                GLES30.glBindTexture(GLES30.GL_TEXTURE_2D, whiteTexture)
                part(0f, -0.012f, 0.20f, 0.046f, 0.082f, 0.21f, stockR, stockG, stockB, meshes.contouredStock, p = 5f)
                GLES30.glBindTexture(GLES30.GL_TEXTURE_2D, skinTex)
                part(0f, 0.012f, -0.04f, 0.058f, 0.074f, 0.34f, bR, bG, bB, meshes.chamferedBox)
                part(0f, 0.006f, -0.31f, 0.048f, 0.052f, 0.22f, if (isAk47) woodR * 1.1f else bR, if (isAk47) woodG * 1.1f else bG, if (isAk47) woodB * 1.1f else bB, meshes.chamferedBox)

                GLES30.glBindTexture(GLES30.GL_TEXTURE_2D, whiteTexture)
                // Side Kalashnikov charging handle + trigger
                part(-0.034f, 0.022f, -0.02f + boltKickZ, 0.022f, 0.012f, 0.018f, steelR * 1.4f, steelG * 1.4f, steelB * 1.4f, meshes.chamferedBox)
                part(0f, -0.072f, 0.078f, 0.035f, 0.094f, 0.046f, polymerR, polymerG, polymerB, meshes.chamferedBox, p = -22f)
                part(0f, -0.044f, 0.020f, 0.014f, 0.008f, 0.054f, steelR, steelG, steelB)
                part(0f, -0.032f, 0.030f, 0.006f, 0.020f, 0.007f, tR, tG, tB, p = -16f)

                // Classic high-curve banana mag
                part(0f, -0.106f + magDrop, -0.098f, 0.034f, 0.165f, 0.072f, aR * 0.72f, aG * 0.72f, aB * 0.72f, meshes.curvedMag, p = 8f)
                // Exposed AK upper gas tube + front gas block + iconic AK front sight tower + slant brake
                part(0f, 0.036f, -0.34f, 0.020f, 0.020f, 0.28f, steelR * 0.9f, steelG * 0.9f, steelB * 0.9f, meshes.zTube)
                part(0f, 0.016f, -0.54f, 0.024f, 0.024f, 0.30f, steelR, steelG, steelB, meshes.zTube)
                part(0f, 0.046f, -0.60f, 0.016f, 0.042f, 0.024f, steelR, steelG, steelB)
                part(0f, 0.016f, -0.70f, 0.030f, 0.030f, 0.056f, steelR * 1.25f, steelG * 1.25f, steelB * 1.25f, meshes.zTube)
                part(0f, 0.016f, -0.73f, 0.016f, 0.016f, 0.006f, 0.02f, 0.02f, 0.03f, meshes.zTube)

                // Top dust-cover rail + compact reflex sight
                part(0f, 0.054f, -0.03f, 0.028f, 0.010f, 0.24f, steelR, steelG, steelB, meshes.chamferedBox)
                part(-0.020f, 0.088f, -0.03f, 0.006f, 0.042f, 0.060f, steelR, steelG, steelB)
                part(0.020f, 0.088f, -0.03f, 0.006f, 0.042f, 0.060f, steelR, steelG, steelB)
                part(0f, 0.108f, -0.03f, 0.046f, 0.008f, 0.062f, steelR, steelG, steelB, meshes.chamferedBox)

                GLES30.glUniform1i(shaders.uUnlitLoc, 1)
                part(0f, 0.088f, -0.03f, 0.0045f, 0.0045f, 0.004f, gR, gG, gB)
                if (mythic) {
                    part(-0.030f, 0.014f, -0.06f, 0.004f, 0.008f, 0.22f, gR * glowPulse, gG * glowPulse, gB * glowPulse)
                }
                if (muzzleFlashTimer > 0f) {
                    part(0f, 0.016f, -0.77f, 0.22f, 0.22f, 0.08f, 1.0f, 0.72f, 0.22f, meshes.diamondCore, p = 45f)
                }
                GLES30.glUniform1i(shaders.uUnlitLoc, 0)
            }

            WeaponModelProfile.SHOTGUN_PUMP,
            WeaponModelProfile.SHOTGUN_LEVER,
            WeaponModelProfile.SHOTGUN_DRUM,
            WeaponModelProfile.SHOTGUN_DOUBLE -> {
                GLES30.glBindTexture(GLES30.GL_TEXTURE_2D, whiteTexture)
                part(0f, -0.014f, 0.20f, 0.050f, 0.086f, 0.20f, polymerR, polymerG, polymerB, meshes.contouredStock, p = 4f)
                part(0f, -0.076f, 0.088f, 0.038f, 0.092f, 0.048f, polymerR, polymerG, polymerB, meshes.chamferedBox, p = -22f)
                part(0f, -0.046f, 0.028f, 0.014f, 0.008f, 0.056f, steelR, steelG, steelB)

                GLES30.glBindTexture(GLES30.GL_TEXTURE_2D, skinTex)
                part(0f, 0.010f, -0.05f, 0.068f, 0.086f, 0.34f, bR, bG, bB, meshes.chamferedBox)

                GLES30.glBindTexture(GLES30.GL_TEXTURE_2D, whiteTexture)
                part(-0.032f, 0.018f, -0.04f + boltKickZ, 0.010f, 0.022f, 0.085f, 0.52f, 0.54f, 0.58f)

                when (profile) {
                    WeaponModelProfile.SHOTGUN_DOUBLE -> {
                        // R9-0 Twin side-by-side barrels + twin underbarrel tubes
                        part(-0.018f, 0.032f, -0.37f, 0.028f, 0.028f, 0.42f, steelR, steelG, steelB, meshes.zTube)
                        part(0.018f, 0.032f, -0.37f, 0.028f, 0.028f, 0.42f, steelR, steelG, steelB, meshes.zTube)
                        part(-0.018f, -0.004f, -0.34f, 0.024f, 0.024f, 0.36f, darkSteelR, darkSteelG, darkSteelB, meshes.zTube)
                        part(0.018f, -0.004f, -0.34f, 0.024f, 0.024f, 0.36f, darkSteelR, darkSteelG, darkSteelB, meshes.zTube)
                        part(0f, -0.014f, -0.25f, 0.068f, 0.048f, 0.22f, polymerR * 1.25f, polymerG * 1.25f, polymerB * 1.25f, meshes.chamferedBox)
                        part(0f, 0.032f, -0.582f, 0.064f, 0.034f, 0.024f, tR * 0.7f, tG * 0.7f, tB * 0.7f, meshes.chamferedBox)
                    }
                    WeaponModelProfile.SHOTGUN_DRUM -> {
                        // JAK-12 Quad-rail shroud + round 12G drum mag + heavy barrel
                        part(0f, 0.016f, -0.30f, 0.062f, 0.068f, 0.26f, aR * 0.85f, aG * 0.85f, aB * 0.85f, meshes.chamferedBox)
                        part(0f, 0.026f, -0.44f, 0.036f, 0.036f, 0.36f, steelR, steelG, steelB, meshes.zTube)
                        part(0f, 0.026f, -0.622f, 0.022f, 0.022f, 0.006f, 0.02f, 0.02f, 0.03f, meshes.zTube)
                        part(0f, -0.095f + magDrop, -0.08f, 0.130f, 0.130f, 0.082f, darkSteelR, darkSteelG, darkSteelB, meshes.zTube)
                        part(0f, -0.038f, -0.31f, 0.034f, 0.072f, 0.044f, polymerR, polymerG, polymerB, meshes.chamferedBox)
                    }
                    WeaponModelProfile.SHOTGUN_LEVER -> {
                        // HS0405 Lever-Action + short heavy barrel + lever loop
                        part(0f, 0.030f, -0.35f, 0.034f, 0.034f, 0.38f, steelR, steelG, steelB, meshes.zTube)
                        part(0f, -0.006f, -0.33f, 0.028f, 0.028f, 0.34f, darkSteelR, darkSteelG, darkSteelB, meshes.zTube)
                        part(0f, -0.012f, -0.24f, 0.056f, 0.048f, 0.19f, woodR, woodG, woodB, meshes.chamferedBox)
                        // Lever loop below grip
                        part(0f, -0.068f, 0.04f, 0.016f, 0.040f, 0.092f, steelR * 1.3f, steelG * 1.3f, steelB * 1.3f, p = -12f)
                        part(0f, 0.030f, -0.542f, 0.022f, 0.022f, 0.008f, 0.02f, 0.02f, 0.03f, meshes.zTube)
                    }
                    else -> {
                        // KRM-262 / BY15 Pump-action combat shotgun
                        part(0f, 0.032f, -0.38f, 0.032f, 0.032f, 0.44f, steelR, steelG, steelB, meshes.zTube)
                        part(0f, -0.006f, -0.35f, 0.028f, 0.028f, 0.38f, steelR * 1.15f, steelG * 1.15f, steelB * 1.15f, meshes.zTube)
                        part(0f, 0.013f, -0.50f, 0.038f, 0.066f, 0.028f, aR * 0.85f, aG * 0.85f, aB * 0.85f, meshes.chamferedBox)
                        part(0f, 0.032f, -0.59f, 0.040f, 0.040f, 0.055f, tR * 0.75f, tG * 0.75f, tB * 0.75f, meshes.zTube)
                        part(0f, 0.032f, -0.618f, 0.022f, 0.022f, 0.008f, 0.02f, 0.02f, 0.03f, meshes.zTube)
                        val pumpZ = -0.27f + cycleSin * 0.10f
                        part(0f, -0.012f, pumpZ, 0.058f, 0.052f, 0.21f, polymerR * 1.3f, polymerG * 1.3f, polymerB * 1.3f, meshes.chamferedBox)
                        for (rib in 0 until 5) {
                            part(0f, -0.012f, pumpZ - 0.06f + rib * 0.030f, 0.062f, 0.054f, 0.010f, aR * 0.8f, aG * 0.8f, aB * 0.8f, meshes.chamferedBox)
                        }
                    }
                }

                // Picatinny + Compact Reflex centered at ly = +0.088
                part(0f, 0.056f, -0.05f, 0.030f, 0.010f, 0.24f, steelR, steelG, steelB, meshes.chamferedBox)
                part(-0.020f, 0.086f, -0.04f, 0.006f, 0.038f, 0.052f, steelR, steelG, steelB)
                part(0.020f, 0.086f, -0.04f, 0.006f, 0.038f, 0.052f, steelR, steelG, steelB)
                part(0f, 0.104f, -0.04f, 0.046f, 0.007f, 0.052f, steelR, steelG, steelB)
                part(0f, 0.056f, -0.55f, 0.010f, 0.020f, 0.014f, steelR, steelG, steelB)

                GLES30.glUniform1i(shaders.uUnlitLoc, 1)
                part(0f, 0.086f, -0.04f, 0.0045f, 0.0045f, 0.004f, gR, gG, gB)
                part(0f, 0.068f, -0.55f, 0.005f, 0.005f, 0.008f, 0.25f, 1.0f, 0.45f)
                if (mythic) {
                    part(-0.035f, 0.012f, -0.05f, 0.004f, 0.009f, 0.20f, gR * glowPulse, gG * glowPulse, gB * glowPulse)
                }
                if (muzzleFlashTimer > 0f) {
                    part(0f, 0.032f, -0.66f, 0.24f, 0.24f, 0.08f, 1.0f, 0.72f, 0.24f, meshes.diamondCore, p = 35f)
                }
                GLES30.glUniform1i(shaders.uUnlitLoc, 0)
            }

            WeaponModelProfile.SNIPER_BOLT,
            WeaponModelProfile.SNIPER_AMR,
            WeaponModelProfile.SNIPER_SEMI -> {
                val isAmr = profile == WeaponModelProfile.SNIPER_AMR
                val isSemi = profile == WeaponModelProfile.SNIPER_SEMI

                GLES30.glBindTexture(GLES30.GL_TEXTURE_2D, whiteTexture)
                part(0f, -0.010f, 0.20f, if (isAmr) 0.056f else 0.048f, 0.084f, 0.21f, polymerR, polymerG, polymerB, meshes.contouredStock)
                part(0f, 0.030f, 0.20f, 0.046f, 0.024f, 0.13f, bR, bG, bB, meshes.chamferedBox)

                GLES30.glBindTexture(GLES30.GL_TEXTURE_2D, skinTex)
                part(0f, 0.012f, -0.08f, if (isAmr) 0.074f else 0.064f, if (isAmr) 0.088f else 0.078f, 0.44f, bR, bG, bB, meshes.chamferedBox)
                part(0f, 0.016f, -0.35f, if (isAmr) 0.062f else 0.054f, 0.060f, 0.28f, bR * 0.92f, bG * 0.92f, bB * 0.92f, meshes.chamferedBox)

                GLES30.glBindTexture(GLES30.GL_TEXTURE_2D, whiteTexture)
                part(0f, -0.072f, 0.085f, 0.036f, 0.095f, 0.048f, polymerR, polymerG, polymerB, meshes.chamferedBox, p = -20f)
                part(0f, -0.046f, 0.025f, 0.014f, 0.008f, 0.058f, steelR, steelG, steelB)
                part(0f, -0.034f, 0.035f, 0.006f, 0.022f, 0.008f, tR, tG, tB, p = -18f)

                part(0f, -0.076f + magDrop, -0.09f, if (isAmr || isSemi) 0.042f else 0.034f, 0.094f, if (isAmr || isSemi) 0.11f else 0.086f, steelR, steelG, steelB, meshes.chamferedBox, p = 6f)
                part(0f, -0.120f + magDrop, -0.092f, if (isAmr || isSemi) 0.046f else 0.038f, 0.016f, if (isAmr || isSemi) 0.114f else 0.092f, aR, aG, aB, meshes.chamferedBox, p = 6f)

                // Folding bipod
                part(-0.038f, -0.030f, -0.39f, 0.016f, 0.016f, 0.18f, steelR, steelG, steelB, meshes.zTube, p = 12f)
                part(0.038f, -0.030f, -0.39f, 0.016f, 0.016f, 0.18f, steelR, steelG, steelB, meshes.zTube, p = 12f)

                if (!isSemi) {
                    part(-0.040f, 0.030f + cycleSin * 0.018f, 0.015f + boltKickZ, 0.034f, 0.012f, 0.014f, steelR * 1.4f, steelG * 1.4f, steelB * 1.4f, meshes.chamferedBox)
                    part(-0.058f, 0.024f + cycleSin * 0.018f, 0.018f + boltKickZ, 0.020f, 0.020f, 0.020f, tR, tG, tB, meshes.dome)
                } else {
                    part(-0.036f, 0.024f, -0.02f + boltKickZ, 0.022f, 0.012f, 0.018f, steelR * 1.4f, steelG * 1.4f, steelB * 1.4f, meshes.chamferedBox)
                }

                // Heavy fluted match barrel + dual-baffle tank brake
                part(0f, 0.022f, -0.65f, if (isAmr) 0.032f else 0.026f, if (isAmr) 0.032f else 0.026f, 0.58f, steelR, steelG, steelB, meshes.zTube)
                part(0f, 0.022f, -0.94f, if (isAmr) 0.062f else 0.046f, if (isAmr) 0.044f else 0.038f, if (isAmr) 0.11f else 0.088f, steelR * 1.25f, steelG * 1.25f, steelB * 1.25f, meshes.chamferedBox)
                part(0f, 0.022f, -0.996f, 0.020f, 0.020f, 0.008f, 0.02f, 0.02f, 0.03f, meshes.zTube)

                // Picatinny rail + CNC Scope Rings + 8x/10x Precision Scope
                part(0f, 0.056f, -0.08f, 0.030f, 0.012f, 0.30f, steelR, steelG, steelB, meshes.chamferedBox)
                part(0f, 0.072f, -0.10f, 0.046f, 0.048f, 0.022f, aR * 0.8f, aG * 0.8f, aB * 0.8f, meshes.zTube)
                part(0f, 0.072f, 0.02f, 0.046f, 0.048f, 0.022f, aR * 0.8f, aG * 0.8f, aB * 0.8f, meshes.zTube)
                part(0f, 0.098f, -0.04f, 0.042f, 0.042f, 0.25f, darkSteelR, darkSteelG, darkSteelB, meshes.zTube)
                part(0f, 0.098f, -0.18f, 0.058f, 0.058f, 0.068f, darkSteelR * 1.1f, darkSteelG * 1.1f, darkSteelB * 1.1f, meshes.zTube)
                part(0f, 0.098f, 0.09f, 0.050f, 0.050f, 0.052f, darkSteelR * 1.1f, darkSteelG * 1.1f, darkSteelB * 1.1f, meshes.zTube)
                part(0f, 0.124f, -0.04f, 0.022f, 0.018f, 0.022f, tR * 0.85f, tG * 0.85f, tB * 0.85f, meshes.cylinder)
                part(-0.026f, 0.098f, -0.04f, 0.016f, 0.020f, 0.020f, tR * 0.85f, tG * 0.85f, tB * 0.85f, meshes.cylinder, rl = 90f)
                part(0f, 0.098f, 0.118f, 0.040f, 0.040f, 0.006f, 0.05f, 0.10f, 0.18f, meshes.zTube)

                if (mythic) {
                    GLES30.glUniform1i(shaders.uUnlitLoc, 1)
                    part(-0.035f, 0.016f, -0.24f, 0.004f, 0.010f, 0.22f, gR * glowPulse, gG * glowPulse, gB * glowPulse)
                    part(0f, 0.098f, -0.146f, 0.060f, 0.060f, 0.007f, gR * 0.85f, gG * 0.85f, gB * 0.85f, meshes.zTube)
                    GLES30.glUniform1i(shaders.uUnlitLoc, 0)
                }
                if (muzzleFlashTimer > 0f) {
                    GLES30.glUniform1i(shaders.uUnlitLoc, 1)
                    part(0f, 0.022f, -1.04f, 0.24f, 0.24f, 0.09f, 1.0f, 0.78f, 0.30f, meshes.diamondCore, p = 45f)
                    GLES30.glUniform1i(shaders.uUnlitLoc, 0)
                }
            }

            WeaponModelProfile.LMG_SADDLE,
            WeaponModelProfile.LMG_SHROUD,
            WeaponModelProfile.LMG_BELT -> {
                GLES30.glBindTexture(GLES30.GL_TEXTURE_2D, whiteTexture)
                part(0f, -0.010f, 0.21f, 0.054f, 0.090f, 0.21f, polymerR, polymerG, polymerB, meshes.contouredStock)

                GLES30.glBindTexture(GLES30.GL_TEXTURE_2D, skinTex)
                part(0f, 0.012f, -0.06f, 0.084f, 0.098f, 0.44f, bR, bG, bB, meshes.chamferedBox)
                part(0f, 0.026f, -0.42f, 0.064f, 0.064f, 0.32f, bR * 0.9f, bG * 0.9f, bB * 0.9f, meshes.zTube)

                GLES30.glBindTexture(GLES30.GL_TEXTURE_2D, whiteTexture)
                part(0f, 0.064f, -0.04f, 0.072f, 0.014f, 0.30f, steelR, steelG, steelB, meshes.chamferedBox)
                part(0f, -0.074f, 0.08f, 0.040f, 0.096f, 0.050f, polymerR, polymerG, polymerB, meshes.chamferedBox, p = -20f)
                part(0f, -0.048f, 0.025f, 0.016f, 0.008f, 0.056f, steelR, steelG, steelB)

                when (profile) {
                    WeaponModelProfile.LMG_SADDLE -> {
                        // Holger/UL736 Twin Saddle Drum Magazine
                        part(-0.052f, -0.065f + magDrop, -0.08f, 0.086f, 0.086f, 0.085f, polymerR * 1.2f, polymerG * 1.2f, polymerB * 1.2f, meshes.zTube)
                        part(0.052f, -0.065f + magDrop, -0.08f, 0.086f, 0.086f, 0.085f, polymerR * 1.2f, polymerG * 1.2f, polymerB * 1.2f, meshes.zTube)
                        part(0f, -0.070f + magDrop, -0.08f, 0.068f, 0.075f, 0.105f, steelR, steelG, steelB, meshes.chamferedBox)
                    }
                    WeaponModelProfile.LMG_SHROUD -> {
                        // MG42 / Chopper side belt drum + heavy bipod
                        part(-0.066f, -0.018f + magDrop, -0.09f, 0.048f, 0.105f, 0.105f, darkSteelR, darkSteelG, darkSteelB, meshes.zTube, y = 90f)
                        part(-0.036f, -0.035f, -0.52f, 0.018f, 0.018f, 0.22f, steelR, steelG, steelB, meshes.zTube, p = 14f)
                        part(0.036f, -0.035f, -0.52f, 0.018f, 0.018f, 0.22f, steelR, steelG, steelB, meshes.zTube, p = 14f)
                    }
                    else -> {
                        // RPD / PKM Underslung ammo box + brass belt feed + carry handle
                        part(0f, -0.082f + magDrop, -0.09f, 0.105f, 0.095f, 0.115f, darkSteelR, darkSteelG, darkSteelB, meshes.chamferedBox)
                        part(-0.052f, -0.010f, -0.08f, 0.014f, 0.060f, 0.042f, 0.85f, 0.68f, 0.24f)
                        part(-0.036f, -0.035f, -0.52f, 0.018f, 0.018f, 0.22f, steelR, steelG, steelB, meshes.zTube, p = 14f)
                        part(0.036f, -0.035f, -0.52f, 0.018f, 0.018f, 0.22f, steelR, steelG, steelB, meshes.zTube, p = 14f)
                    }
                }

                // Heavy barrel + slotted flash suppressor
                part(0f, 0.026f, -0.68f, 0.030f, 0.030f, 0.28f, steelR, steelG, steelB, meshes.zTube)
                part(0f, 0.026f, -0.82f, 0.042f, 0.042f, 0.085f, steelR * 1.25f, steelG * 1.25f, steelB * 1.25f, meshes.zTube)
                part(0f, 0.026f, -0.864f, 0.018f, 0.018f, 0.006f, 0.02f, 0.02f, 0.03f, meshes.zTube)

                // Heavy Reflex Optic centered at ly = +0.094
                part(-0.024f, 0.094f, -0.03f, 0.008f, 0.044f, 0.074f, steelR, steelG, steelB)
                part(0.024f, 0.094f, -0.03f, 0.008f, 0.044f, 0.074f, steelR, steelG, steelB)
                part(0f, 0.116f, -0.03f, 0.056f, 0.010f, 0.076f, steelR, steelG, steelB, meshes.chamferedBox)

                GLES30.glUniform1i(shaders.uUnlitLoc, 1)
                part(0f, 0.094f, -0.03f, 0.005f, 0.005f, 0.004f, gR, gG, gB)
                if (mythic) {
                    for (v in 0 until 4) {
                        part(-0.033f, 0.026f, -0.30f - v * 0.065f, 0.004f, 0.012f, 0.032f, gR * glowPulse, gG * glowPulse, gB * glowPulse)
                    }
                }
                if (muzzleFlashTimer > 0f) {
                    part(0f, 0.026f, -0.89f, 0.26f, 0.26f, 0.09f, 1.0f, 0.72f, 0.24f, meshes.diamondCore, p = 45f)
                }
                GLES30.glUniform1i(shaders.uUnlitLoc, 0)
            }

            WeaponModelProfile.MARKSMAN_BOLT, WeaponModelProfile.MARKSMAN_DMR -> {
                val isDmr = profile == WeaponModelProfile.MARKSMAN_DMR
                val isClassicWood = appearance.weapon == com.example.model.WeaponType.M1_GARAND
                GLES30.glBindTexture(GLES30.GL_TEXTURE_2D, whiteTexture)
                part(0f, -0.016f, 0.20f, 0.044f, 0.078f, 0.22f, if (isClassicWood) woodR else bR * 0.9f, if (isClassicWood) woodG else bG * 0.9f, if (isClassicWood) woodB else bB * 0.9f, meshes.contouredStock, p = 4f)

                GLES30.glBindTexture(GLES30.GL_TEXTURE_2D, skinTex)
                part(0f, 0.010f, -0.09f, 0.058f, 0.072f, 0.44f, bR, bG, bB, meshes.chamferedBox)

                GLES30.glBindTexture(GLES30.GL_TEXTURE_2D, whiteTexture)
                part(0f, -0.068f, 0.07f, 0.036f, 0.090f, 0.046f, polymerR, polymerG, polymerB, meshes.chamferedBox, p = -22f)
                part(0f, -0.044f, 0.018f, 0.014f, 0.008f, 0.052f, steelR, steelG, steelB)

                part(0f, -0.076f + magDrop, -0.11f, 0.032f, if (isDmr) 0.098f else 0.076f, 0.072f, steelR, steelG, steelB, meshes.chamferedBox, p = 10f)
                part(-0.036f, 0.026f + cycleSin * 0.012f, -0.02f + boltKickZ, 0.028f, 0.012f, 0.016f, steelR * 1.4f, steelG * 1.4f, steelB * 1.4f, meshes.chamferedBox)

                // Match fluted barrel + gas tube + compensator
                part(0f, 0.020f, -0.56f, 0.024f, 0.024f, 0.52f, steelR, steelG, steelB, meshes.zTube)
                part(0f, 0.034f, -0.40f, 0.014f, 0.014f, 0.22f, steelR * 0.85f, steelG * 0.85f, steelB * 0.85f, meshes.zTube)
                part(0f, 0.020f, -0.84f, 0.036f, 0.036f, 0.075f, steelR * 1.2f, steelG * 1.2f, steelB * 1.2f, meshes.zTube)
                part(0f, 0.020f, -0.878f, 0.016f, 0.016f, 0.006f, 0.02f, 0.02f, 0.03f, meshes.zTube)

                // 3x ACOG / Scout Scope centered at ly = +0.088
                part(0f, 0.058f, -0.04f, 0.026f, 0.018f, 0.14f, steelR, steelG, steelB, meshes.chamferedBox)
                part(0f, 0.088f, -0.04f, 0.038f, 0.038f, 0.18f, darkSteelR, darkSteelG, darkSteelB, meshes.zTube)
                part(0f, 0.088f, -0.14f, 0.048f, 0.048f, 0.046f, darkSteelR * 1.1f, darkSteelG * 1.1f, darkSteelB * 1.1f, meshes.zTube)
                part(0f, 0.088f, 0.052f, 0.034f, 0.034f, 0.006f, 0.05f, 0.10f, 0.18f, meshes.zTube)

                GLES30.glUniform1i(shaders.uUnlitLoc, 1)
                if (mythic) {
                    part(-0.030f, 0.012f, -0.18f, 0.004f, 0.008f, 0.24f, gR * glowPulse, gG * glowPulse, gB * glowPulse)
                }
                if (muzzleFlashTimer > 0f) {
                    part(0f, 0.020f, -0.90f, 0.21f, 0.21f, 0.08f, 1.0f, 0.74f, 0.26f, meshes.diamondCore, p = 45f)
                }
                GLES30.glUniform1i(shaders.uUnlitLoc, 0)
            }

            WeaponModelProfile.MELEE_KARAMBIT -> {
                // Tactical Karambit Knife: retention finger ring, ergonomic curved G10 handle, bolster & 4-segment talon blade
                GLES30.glBindTexture(GLES30.GL_TEXTURE_2D, whiteTexture)
                // Signature Karambit index-finger retention ring at pommel (8-segment open ring)
                val ringZ = 0.145f
                val ringY = -0.012f
                val ringR = 0.026f
                for (seg in 0 until 8) {
                    val ang = seg * 45f
                    val rad = Math.toRadians(ang.toDouble()).toFloat()
                    val ry = ringY + sin(rad) * ringR
                    val rz = ringZ + cos(rad) * ringR
                    part(0f, ry, rz, 0.015f, 0.011f, 0.021f, tR * 0.9f, tG * 0.9f, tB * 0.9f, meshes.chamferedBox, p = -ang)
                }

                // Angled chamfered G10 handle scales + finger grooves
                GLES30.glBindTexture(GLES30.GL_TEXTURE_2D, skinTex)
                part(0f, 0.004f, 0.048f, 0.024f, 0.036f, 0.145f, bR, bG, bB, meshes.chamferedBox, p = -10f)
                GLES30.glBindTexture(GLES30.GL_TEXTURE_2D, whiteTexture)
                for (g in 0 until 3) {
                    part(0f, -0.015f + g * 0.004f, 0.088f - g * 0.036f, 0.027f, 0.012f, 0.016f, polymerR, polymerG, polymerB, meshes.chamferedBox, p = -10f)
                }
                // Titanium guard bolster
                part(0f, 0.014f, -0.028f, 0.028f, 0.044f, 0.022f, tR * 0.85f, tG * 0.85f, tB * 0.85f, meshes.chamferedBox, p = -14f)

                // 4-segment forward-curving talon blade sweeping toward -Z and -Y
                val bladeMetalR = 0.54f; val bladeMetalG = 0.58f; val bladeMetalB = 0.64f
                part(0f, 0.018f, -0.068f, 0.009f, 0.040f, 0.072f, aR * 0.65f + 0.16f, aG * 0.65f + 0.16f, aB * 0.65f + 0.16f, meshes.bevelWedge, p = 10f)
                part(0f, 0.004f, -0.130f, 0.008f, 0.034f, 0.072f, bladeMetalR, bladeMetalG, bladeMetalB, meshes.bevelWedge, p = 24f)
                part(0f, -0.024f, -0.184f, 0.007f, 0.025f, 0.064f, bladeMetalR * 1.1f, bladeMetalG * 1.1f, bladeMetalB * 1.1f, meshes.bevelWedge, p = 40f)
                part(0f, -0.062f, -0.222f, 0.005f, 0.014f, 0.048f, 0.82f, 0.86f, 0.92f, meshes.diamondCore, p = 56f)

                // Razor belly highlight & glowing mythic spine vein
                GLES30.glUniform1i(shaders.uUnlitLoc, 1)
                if (mythic) {
                    part(0f, 0.028f, -0.070f, 0.011f, 0.006f, 0.066f, gR * glowPulse, gG * glowPulse, gB * glowPulse, p = 10f)
                    part(0f, 0.013f, -0.130f, 0.010f, 0.005f, 0.064f, gR * glowPulse, gG * glowPulse, gB * glowPulse, p = 24f)
                    part(0f, -0.016f, -0.180f, 0.009f, 0.004f, 0.052f, gR * glowPulse, gG * glowPulse, gB * glowPulse, p = 40f)
                    part(0f, ringY, ringZ, 0.016f, 0.012f, 0.012f, gR * 0.85f, gG * 0.85f, gB * 0.85f, meshes.diamondCore)
                }
                GLES30.glUniform1i(shaders.uUnlitLoc, 0)
            }

            WeaponModelProfile.MELEE_LIGHTSABER -> {
                // Star Wars Lightsaber Sword: precision machined hilt + activation box + flared emitter + luminous plasma blade
                GLES30.glBindTexture(GLES30.GL_TEXTURE_2D, whiteTexture)
                // Pommel cap + retention ring
                part(0f, 0f, 0.215f, 0.044f, 0.044f, 0.036f, steelR * 1.25f, steelG * 1.25f, steelB * 1.25f, meshes.zTube)
                part(0f, -0.026f, 0.225f, 0.014f, 0.018f, 0.018f, tR, tG, tB, meshes.chamferedBox)

                // Main machined alloy hilt
                GLES30.glBindTexture(GLES30.GL_TEXTURE_2D, skinTex)
                part(0f, 0f, 0.075f, 0.036f, 0.036f, 0.24f, bR * 1.15f, bG * 1.15f, bB * 1.15f, meshes.zTube)

                // Gripped ribbed T-tracks along lower hilt
                GLES30.glBindTexture(GLES30.GL_TEXTURE_2D, whiteTexture)
                for (rib in 0 until 5) {
                    part(0f, 0f, 0.165f - rib * 0.024f, 0.041f, 0.041f, 0.012f, polymerR, polymerG, polymerB, meshes.zTube)
                }
                // Activation clamp collar + switch plate + copper/gold trim pin
                part(0f, 0f, 0.025f, 0.042f, 0.042f, 0.034f, tR * 0.88f, tG * 0.88f, tB * 0.88f, meshes.zTube)
                part(-0.021f, 0.008f, 0.025f, 0.012f, 0.022f, 0.044f, steelR * 1.4f, steelG * 1.4f, steelB * 1.4f, meshes.chamferedBox)
                part(-0.027f, 0.010f, 0.025f, 0.005f, 0.010f, 0.014f, gR, gG, gB)

                // Upper heatsink fins + flared emitter shroud
                for (fin in 0 until 3) {
                    part(0f, 0f, -0.015f - fin * 0.022f, 0.044f, 0.044f, 0.010f, darkSteelR, darkSteelG, darkSteelB, meshes.zTube)
                }
                part(0f, 0f, -0.078f, 0.052f, 0.052f, 0.046f, steelR * 1.35f, steelG * 1.35f, steelB * 1.35f, meshes.zTube)
                part(0f, 0.022f, -0.088f, 0.016f, 0.014f, 0.040f, tR, tG, tB, meshes.chamferedBox)

                // Kyber crystal window vents + extending Plasma Blade
                val ext = bladeExtend.coerceIn(0f, 1f)
                val plasmaBoost = if (muzzleFlashTimer > 0f) 1.18f else glowPulse
                GLES30.glUniform1i(shaders.uUnlitLoc, 1)
                part(0f, 0.018f, -0.048f, 0.008f, 0.008f, 0.030f, gR, gG, gB)
                part(-0.018f, 0f, -0.048f, 0.008f, 0.008f, 0.030f, gR, gG, gB)
                part(0.018f, 0f, -0.048f, 0.008f, 0.008f, 0.030f, gR, gG, gB)

                if (ext > 0.02f) {
                    val bladeLen = 0.78f * ext
                    val bladeCenterZ = -0.095f - bladeLen * 0.5f
                    // Blazing white-hot plasma core
                    part(0f, 0f, bladeCenterZ, 0.017f, 0.017f, bladeLen, 0.98f, 0.99f, 1.0f, meshes.zTube)
                    // Tapered plasma tip
                    part(0f, 0f, -0.095f - bladeLen - 0.016f, 0.015f, 0.015f, 0.036f, 0.98f, 0.99f, 1.0f, meshes.diamondCore)
                    // Luminous outer colored plasma sheath + soft bloom aura
                    drawWeaponLocal(
                        parentMatrix, vpMatrix, shaders,
                        0f, 0f, bladeCenterZ,
                        0.032f, 0.032f, bladeLen + 0.02f,
                        0f, 0f, 0f,
                        (gR * plasmaBoost).coerceAtMost(1f),
                        (gG * plasmaBoost).coerceAtMost(1f),
                        (gB * plasmaBoost).coerceAtMost(1f),
                        0.46f,
                        meshes.zTube
                    )
                    drawWeaponLocal(
                        parentMatrix, vpMatrix, shaders,
                        0f, 0f, bladeCenterZ,
                        0.052f, 0.052f, bladeLen + 0.04f,
                        0f, 0f, 0f,
                        gR, gG, gB, 0.16f,
                        meshes.zTube
                    )
                    // Emitter plasma flare
                    drawWeaponLocal(
                        parentMatrix, vpMatrix, shaders,
                        0f, 0f, -0.098f,
                        0.068f, 0.068f, 0.038f,
                        0f, 0f, 0f,
                        gR, gG, gB, 0.62f,
                        meshes.diamondCore
                    )
                }
                GLES30.glUniform1i(shaders.uUnlitLoc, 0)
            }
        }
    }

    /**
     * Renders a full 3D articulated soldier/operator holding their equipped 3D firearm.
     * Used in both in-game 3rd-person/enemy combat AND the live 3D Lobby Stage!
     */
    fun drawArticulatedSoldier(
        c: CombatantSnapshot,
        appearance: ResolvedWeaponAppearance,
        opTier: OperatorTier,
        vpMatrix: FloatArray,
        shaders: TacticalShaderBindings,
        meshes: TacticalMeshBank,
        soldierArmorTexture: Int,
        skinTex: Int,
        whiteTexture: Int,
        pulseTime: Float,
        worldBoxFn: (Float, Float, Float, Float, Float, Float, Float, Float, Float, Float, Float, Float, TacticalMesh) -> Unit
    ) {
        val isBlue = c.team == Team.BLUE
        val teamR = if (isBlue) 0.16f else 0.92f
        val teamG = if (isBlue) 0.64f else 0.18f
        val teamB = if (isBlue) 0.98f else 0.20f

        val op = c.operatorSkin
        val isMythicOp = opTier == OperatorTier.MYTHIC
        val (rawArmR, rawArmG, rawArmB) = op.armorRgb
        val (accR, accG, accB) = op.accentRgb
        val (glR, glG, glB) = op.glowRgb

        val armR = if (isMythicOp) rawArmR else rawArmR * 0.75f + 0.06f
        val armG = if (isMythicOp) rawArmG else rawArmG * 0.75f + 0.07f
        val armB = if (isMythicOp) rawArmB else rawArmB * 0.75f + 0.06f

        val bduR = armR * 0.78f + (if (isBlue) 0.04f else 0.08f)
        val bduG = armG * 0.78f + 0.05f
        val bduB = armB * 0.78f + (if (isBlue) 0.08f else 0.04f)
        val vestR = (armR * 1.15f).coerceAtMost(0.95f)
        val vestG = (armG * 1.15f).coerceAtMost(0.95f)
        val vestB = (armB * 1.15f).coerceAtMost(0.95f)
        val skinR = 0.62f; val skinG = 0.46f; val skinB = 0.38f

        val heightScale = when (c.stance) {
            Stance.SLIDING -> 0.56f
            Stance.CROUCHING -> 0.73f
            else -> 1.0f
        }
        val legSwing = sin(c.walkPhase) * 0.22f * heightScale
        val leanPitch = when (c.stance) {
            Stance.SLIDING -> -28f
            Stance.CROUCHING -> 14f
            else -> 4f
        }

        val yr = Math.toRadians(c.yawDeg.toDouble()).toFloat()
        val rx = -cos(yr); val rz = sin(yr)
        val fx = sin(yr); val fz = cos(yr)

        // Contact shadow under boots
        GLES30.glBindTexture(GLES30.GL_TEXTURE_2D, whiteTexture)
        GLES30.glUniform1i(shaders.uUnlitLoc, 1)
        worldBoxFn(c.x, c.y + 0.02f, c.z, 0.86f, 0.018f, 0.86f, c.yawDeg, 0f, 0.03f, 0.04f, 0.05f, 0.56f, meshes.cylinder)
        GLES30.glUniform1i(shaders.uUnlitLoc, 0)

        // Armored Legs, Combat Boots & Kneepads
        GLES30.glBindTexture(GLES30.GL_TEXTURE_2D, soldierArmorTexture)
        val thighH = 0.38f * heightScale
        val shinH = 0.38f * heightScale
        for (side in listOf(-1f, 1f)) {
            val sx = rx * 0.14f * side
            val sz = rz * 0.14f * side
            val swing = legSwing * side
            worldBoxFn(c.x + sx + fx * swing * 1.15f, c.y + 0.09f * heightScale, c.z + sz + fz * swing * 1.15f, 0.15f, 0.18f * heightScale, 0.25f, c.yawDeg, 0f, 0.11f, 0.11f, 0.13f, 1f, meshes.chamferedBox)
            worldBoxFn(c.x + sx + fx * swing * 0.85f, c.y + 0.26f * heightScale, c.z + sz + fz * swing * 0.85f, 0.17f, shinH, 0.18f, c.yawDeg, swing * 38f, bduR * 1.45f, bduG * 1.45f, bduB * 1.45f, 1f, meshes.cylinder)
            worldBoxFn(c.x + sx + fx * (swing * 0.85f + 0.08f), c.y + 0.42f * heightScale, c.z + sz + fz * (swing * 0.85f + 0.08f), 0.14f, 0.11f * heightScale, 0.07f, c.yawDeg, 0f, accR, accG, accB, 1f, meshes.chamferedBox)
            worldBoxFn(c.x + sx + fx * swing * 0.35f, c.y + 0.60f * heightScale, c.z + sz + fz * swing * 0.35f, 0.20f, thighH, 0.21f, c.yawDeg, -swing * 30f, bduR * 1.5f, bduG * 1.5f, bduB * 1.5f, 1f, meshes.cylinder)
        }

        // Utility Belt & Armored Torso
        val torsoY = c.y + 1.07f * heightScale
        worldBoxFn(c.x, c.y + 0.80f * heightScale, c.z, 0.44f, 0.13f * heightScale, 0.30f, c.yawDeg, 0f, accR * 0.65f, accG * 0.65f, accB * 0.65f, 1f, meshes.chamferedBox)
        worldBoxFn(c.x, torsoY, c.z, 0.46f, 0.56f * heightScale, 0.28f, c.yawDeg, leanPitch, bduR * 1.45f, bduG * 1.45f, bduB * 1.45f, 1f, meshes.chamferedBox)
        worldBoxFn(c.x + fx * 0.04f, torsoY + 0.05f * heightScale, c.z + fz * 0.04f, 0.44f, 0.40f * heightScale, 0.32f, c.yawDeg, leanPitch, vestR * 1.25f, vestG * 1.25f, vestB * 1.25f, 1f, meshes.bevelWedge)

        // Emissive Chest Core + IFF Strip
        GLES30.glBindTexture(GLES30.GL_TEXTURE_2D, whiteTexture)
        GLES30.glUniform1i(shaders.uUnlitLoc, 1)
        if (isMythicOp) {
            worldBoxFn(c.x + fx * 0.165f, torsoY + 0.10f * heightScale, c.z + fz * 0.165f, 0.13f, 0.15f * heightScale, 0.055f, c.yawDeg, leanPitch, glR, glG, glB, 0.96f, meshes.diamondCore)
        }
        worldBoxFn(c.x + fx * 0.155f, torsoY - 0.04f * heightScale, c.z + fz * 0.155f, 0.30f, 0.055f * heightScale, 0.045f, c.yawDeg, leanPitch, teamR, teamG, teamB, 1f, meshes.unitCube)
        GLES30.glUniform1i(shaders.uUnlitLoc, 0)

        // Rear Pack / Royal Cape (Sovereign / Hooded Recon)
        worldBoxFn(c.x - fx * 0.17f, torsoY + 0.04f * heightScale, c.z - fz * 0.17f, 0.30f, 0.38f * heightScale, 0.14f, c.yawDeg, leanPitch, vestR, vestG, vestB, 1f, meshes.chamferedBox)
        if (isMythicOp && (op.helmetStyle == 4 || op == OperatorSkin.AURELIUS_SOVEREIGN)) {
            val capeR = if (op == OperatorSkin.AURELIUS_SOVEREIGN) 0.62f else armR * 0.85f
            val capeG = if (op == OperatorSkin.AURELIUS_SOVEREIGN) 0.11f else armG * 0.85f
            val capeB = if (op == OperatorSkin.AURELIUS_SOVEREIGN) 0.14f else armB * 0.85f
            worldBoxFn(c.x - fx * 0.22f, torsoY - 0.08f * heightScale, c.z - fz * 0.22f, 0.54f, 0.90f * heightScale, 0.06f, c.yawDeg, leanPitch + 10f, capeR, capeG, capeB, 1f, meshes.bevelWedge)
        }
        worldBoxFn(c.x - fx * 0.18f - rx * 0.12f, torsoY + 0.34f * heightScale, c.z - fz * 0.18f - rz * 0.12f, 0.020f, 0.36f * heightScale, 0.020f, c.yawDeg, 0f, accR, accG, accB, 1f, meshes.cylinder)

        // Shoulders, Arms & Pauldrons
        val armPitch = -c.pitchDeg * 0.55f
        for (side in listOf(-1f, 1f)) {
            val shX = c.x + rx * 0.27f * side
            val shZ = c.z + rz * 0.27f * side
            val shY = torsoY + 0.21f * heightScale
            worldBoxFn(shX, shY, shZ, 0.17f, 0.17f, 0.19f, c.yawDeg, 0f, vestR * 1.25f, vestG * 1.25f, vestB * 1.25f, 1f, meshes.dome)
            if (isMythicOp && op.helmetStyle >= 1) {
                worldBoxFn(shX + rx * 0.05f * side, shY + 0.09f * heightScale, shZ + rz * 0.05f * side, 0.07f, 0.16f * heightScale, 0.14f, c.yawDeg, -18f, accR, accG, accB, 1f, meshes.bevelWedge)
            }
            GLES30.glUniform1i(shaders.uUnlitLoc, 1)
            worldBoxFn(shX, shY - 0.05f, shZ, 0.172f, 0.048f, 0.172f, c.yawDeg, 0f, teamR, teamG, teamB, 1f, meshes.cylinder)
            GLES30.glUniform1i(shaders.uUnlitLoc, 0)

            val reachFwd = if (side < 0f) 0.26f else 0.36f
            val reachSide = if (side < 0f) -0.15f else -0.04f
            worldBoxFn(c.x + fx * reachFwd + rx * reachSide, torsoY + 0.06f * heightScale, c.z + fz * reachFwd + rz * reachSide, 0.11f, 0.30f, 0.11f, c.yawDeg, 72f + armPitch, bduR * 1.35f, bduG * 1.35f, bduB * 1.35f, 1f, meshes.cylinder)
            worldBoxFn(c.x + fx * (reachFwd + 0.10f) + rx * reachSide, torsoY + 0.10f * heightScale, c.z + fz * (reachFwd + 0.10f) + rz * reachSide, 0.088f, 0.088f, 0.10f, c.yawDeg, armPitch, accR * 0.7f, accG * 0.7f, accB * 0.7f, 1f, meshes.chamferedBox)
        }

        // Head, Mask & Signature Operator Helmet Silhouette
        val headY = c.y + 1.60f * heightScale
        worldBoxFn(c.x, headY - 0.14f, c.z, 0.15f, 0.14f, 0.15f, c.yawDeg, 0f, skinR * 0.65f, skinG * 0.65f, skinB * 0.65f, 1f, meshes.cylinder)
        worldBoxFn(c.x, headY - 0.03f, c.z, 0.24f, 0.22f, 0.26f, c.yawDeg, c.pitchDeg * 0.3f, vestR * 0.85f, vestG * 0.85f, vestB * 0.85f, 1f, meshes.cylinder)
        worldBoxFn(c.x, headY + 0.04f, c.z, 0.32f, 0.28f, 0.34f, c.yawDeg, c.pitchDeg * 0.3f, vestR * 1.1f, vestG * 1.1f, vestB * 1.1f, 1f, meshes.dome)

        if (isMythicOp) {
            when (op.helmetStyle) {
                1 -> {
                    worldBoxFn(c.x - rx * 0.15f, headY + 0.13f, c.z - rz * 0.15f, 0.06f, 0.20f, 0.14f, c.yawDeg - 18f, -18f, accR, accG, accB, 1f, meshes.bevelWedge)
                    worldBoxFn(c.x + rx * 0.15f, headY + 0.13f, c.z + rz * 0.15f, 0.06f, 0.20f, 0.14f, c.yawDeg + 18f, -18f, accR, accG, accB, 1f, meshes.bevelWedge)
                }
                2 -> {
                    worldBoxFn(c.x - rx * 0.11f, headY + 0.17f, c.z - rz * 0.11f, 0.045f, 0.24f, 0.045f, c.yawDeg, -14f, accR, accG, accB, 1f, meshes.diamondCore)
                    worldBoxFn(c.x + rx * 0.11f, headY + 0.17f, c.z + rz * 0.11f, 0.045f, 0.24f, 0.045f, c.yawDeg, -14f, accR, accG, accB, 1f, meshes.diamondCore)
                    worldBoxFn(c.x, headY + 0.19f, c.z, 0.055f, 0.20f, 0.055f, c.yawDeg, -10f, glR, glG, glB, 1f, meshes.diamondCore)
                }
                3 -> {
                    worldBoxFn(c.x, headY + 0.16f, c.z - fz * 0.02f, 0.045f, 0.18f, 0.32f, c.yawDeg, -10f, accR, accG, accB, 1f, meshes.bevelWedge)
                }
                4 -> {
                    worldBoxFn(c.x, headY + 0.08f, c.z - fz * 0.03f, 0.38f, 0.34f, 0.40f, c.yawDeg, c.pitchDeg * 0.3f, armR * 0.9f, armG * 0.9f, armB * 0.9f, 1f, meshes.bevelWedge)
                    worldBoxFn(c.x, headY + 0.21f, c.z, 0.05f, 0.16f, 0.05f, c.yawDeg, -12f, glR, glG, glB, 1f, meshes.diamondCore)
                }
                else -> {
                    worldBoxFn(c.x + fx * 0.15f, headY + 0.11f, c.z + fz * 0.15f, 0.09f, 0.07f, 0.07f, c.yawDeg, c.pitchDeg * 0.3f, accR * 0.6f, accG * 0.6f, accB * 0.6f, 1f, meshes.unitCube)
                }
            }
        }

        // Glowing Operator Visor
        GLES30.glUniform1i(shaders.uUnlitLoc, 1)
        val visorHeight = if (op.helmetStyle == 1) 0.11f else 0.068f
        worldBoxFn(c.x + fx * 0.145f, headY + 0.02f, c.z + fz * 0.145f, 0.22f, visorHeight, 0.055f, c.yawDeg, c.pitchDeg * 0.3f, glR, glG, glB, 0.98f, meshes.unitCube)
        GLES30.glUniform1i(shaders.uUnlitLoc, 0)

        // Rigid-body 3rd-person Realistic Firearm or Melee Blade held in operator's hands!
        // Note: Weapon-local forward is -Z, whereas combatant forward at yaw=0 is +Z, so rotate 180 deg around Y!
        val isMelee = c.weapon.isMelee
        val gunX = c.x + fx * (if (isMelee) 0.44f else 0.42f) - rx * (if (isMelee) 0.24f else 0.14f)
        val gunY = torsoY + (if (isMelee) 0.20f else 0.13f) * heightScale
        val gunZ = c.z + fz * (if (isMelee) 0.44f else 0.42f) - rz * (if (isMelee) 0.24f else 0.14f)
        val weaponParent = FloatArray(16)
        Matrix.setIdentityM(weaponParent, 0)
        Matrix.translateM(weaponParent, 0, gunX, gunY, gunZ)
        Matrix.rotateM(weaponParent, 0, c.yawDeg + (if (isMelee) 168f else 180f), 0f, 1f, 0f)
        Matrix.rotateM(weaponParent, 0, if (isMelee) -56f else c.pitchDeg * 0.55f, 1f, 0f, 0f)
        if (isMelee) Matrix.rotateM(weaponParent, 0, -18f, 0f, 0f, 1f)
        val wScale = if (c.weapon == com.example.model.WeaponType.KARAMBIT) 1.25f else 1.08f
        Matrix.scaleM(weaponParent, 0, wScale, wScale, wScale)

        drawRigidWeapon(
            parentMatrix = weaponParent,
            vpMatrix = vpMatrix,
            shaders = shaders,
            meshes = meshes,
            appearance = appearance,
            skinTex = skinTex,
            whiteTexture = whiteTexture,
            muzzleFlashTimer = c.muzzleFlashTimer,
            pulseTime = pulseTime
        )
    }

    fun appendBoxVertices(out: ArrayList<Float>, b: MapBox) {
        val x0 = b.minX; val y0 = b.minY; val z0 = b.minZ
        val x1 = b.maxX; val y1 = b.maxY; val z1 = b.maxZ
        val s = b.uvScale
        val dx = (x1 - x0) * s; val dy = (y1 - y0) * s; val dz = (z1 - z0) * s
        pushQuad(out, x0, y0, z1, x1, y0, z1, x1, y1, z1, x0, y1, z1, 0f, 0f, 1f, dx, dy)
        pushQuad(out, x1, y0, z0, x0, y0, z0, x0, y1, z0, x1, y1, z0, 0f, 0f, -1f, dx, dy)
        pushQuad(out, x0, y0, z0, x0, y0, z1, x0, y1, z1, x0, y1, z0, -1f, 0f, 0f, dz, dy)
        pushQuad(out, x1, y0, z1, x1, y0, z0, x1, y1, z0, x1, y1, z1, 1f, 0f, 0f, dz, dy)
        pushQuad(out, x0, y1, z1, x1, y1, z1, x1, y1, z0, x0, y1, z0, 0f, 1f, 0f, dx, dz)
        pushQuad(out, x0, y0, z0, x1, y0, z0, x1, y0, z1, x0, y0, z1, 0f, -1f, 0f, dx, dz)
    }

    fun pushQuad(
        out: ArrayList<Float>,
        x0: Float, y0: Float, z0: Float,
        x1: Float, y1: Float, z1: Float,
        x2: Float, y2: Float, z2: Float,
        x3: Float, y3: Float, z3: Float,
        nx: Float, ny: Float, nz: Float,
        uMax: Float, vMax: Float
    ) {
        pushVert(out, x0, y0, z0, nx, ny, nz, 0f, vMax)
        pushVert(out, x1, y1, z1, nx, ny, nz, uMax, vMax)
        pushVert(out, x2, y2, z2, nx, ny, nz, uMax, 0f)
        pushVert(out, x0, y0, z0, nx, ny, nz, 0f, vMax)
        pushVert(out, x2, y2, z2, nx, ny, nz, uMax, 0f)
        pushVert(out, x3, y3, z3, nx, ny, nz, 0f, 0f)
    }

    fun pushVert(out: ArrayList<Float>, x: Float, y: Float, z: Float, nx: Float, ny: Float, nz: Float, u: Float, v: Float) {
        out.add(x); out.add(y); out.add(z); out.add(nx); out.add(ny); out.add(nz); out.add(u); out.add(v)
    }

    fun allocateFloatBuffer(count: Int): FloatBuffer =
        ByteBuffer.allocateDirect(count * 4).order(ByteOrder.nativeOrder()).asFloatBuffer()

    fun uploadVbo(data: FloatArray): Int {
        val buf = allocateFloatBuffer(data.size)
        buf.put(data).position(0)
        val ids = IntArray(1)
        GLES30.glGenBuffers(1, ids, 0)
        GLES30.glBindBuffer(GLES30.GL_ARRAY_BUFFER, ids[0])
        GLES30.glBufferData(GLES30.GL_ARRAY_BUFFER, data.size * 4, buf, GLES30.GL_STATIC_DRAW)
        GLES30.glBindBuffer(GLES30.GL_ARRAY_BUFFER, 0)
        return ids[0]
    }

    fun buildProgram(vs: String = VERTEX_SHADER, fs: String = FRAGMENT_SHADER): Int {
        val vShader = compileShader(GLES30.GL_VERTEX_SHADER, vs)
        val fShader = compileShader(GLES30.GL_FRAGMENT_SHADER, fs)
        if (vShader == 0 || fShader == 0) return 0
        val prog = GLES30.glCreateProgram()
        GLES30.glAttachShader(prog, vShader)
        GLES30.glAttachShader(prog, fShader)
        GLES30.glLinkProgram(prog)
        val linkStatus = IntArray(1)
        GLES30.glGetProgramiv(prog, GLES30.GL_LINK_STATUS, linkStatus, 0)
        if (linkStatus[0] == 0) {
            GLES30.glDeleteProgram(prog)
            return 0
        }
        return prog
    }

    private fun compileShader(type: Int, src: String): Int {
        val s = GLES30.glCreateShader(type)
        GLES30.glShaderSource(s, src)
        GLES30.glCompileShader(s)
        val compiled = IntArray(1)
        GLES30.glGetShaderiv(s, GLES30.GL_COMPILE_STATUS, compiled, 0)
        if (compiled[0] == 0) {
            GLES30.glDeleteShader(s)
            return 0
        }
        return s
    }

    const val VERTEX_SHADER = """#version 300 es
        layout(location = 0) in vec3 aPos;
        layout(location = 1) in vec3 aNormal;
        layout(location = 2) in vec2 aUV;

        uniform mat4 uMVP;
        uniform mat4 uModel;

        out vec3 vWorldPos;
        out vec3 vNormal;
        out vec2 vUV;

        void main() {
            vec4 world = uModel * vec4(aPos, 1.0);
            vWorldPos = world.xyz;
            vNormal = mat3(uModel) * aNormal;
            vUV = aUV;
            gl_Position = uMVP * vec4(aPos, 1.0);
        }
    """

    const val FRAGMENT_SHADER = """#version 300 es
        precision mediump float;

        in vec3 vWorldPos;
        in vec3 vNormal;
        in vec2 vUV;

        uniform sampler2D uTex;
        uniform vec4 uColor;
        uniform vec3 uCamPos;
        uniform int uFogEnabled;
        uniform vec3 uFogColor;
        uniform vec3 uMuzzlePos;
        uniform float uMuzzleStrength;
        uniform int uUnlit;
        uniform float uSpecStrength;
        uniform int uIsViewmodel;

        out vec4 fragColor;

        void main() {
            vec4 tex = texture(uTex, vUV) * uColor;
            if (uUnlit == 1) {
                fragColor = tex;
                return;
            }

            vec3 n = normalize(vNormal);
            vec3 sunDir = normalize(vec3(0.48, 0.80, 0.42));
            vec3 fillDir = normalize(vec3(-0.65, 0.25, -0.55));
            float sunDiff = max(dot(n, sunDir), 0.0);
            float fillDiff = max(dot(n, fillDir), 0.0) * 0.28;

            vec3 camOrigin = (uIsViewmodel == 1) ? vec3(0.0, 0.0, 0.0) : uCamPos;
            vec3 viewDir = normalize(camOrigin - vWorldPos);
            vec3 halfVec = normalize(sunDir + viewDir);
            float spec = pow(max(dot(n, halfVec), 0.0001), 36.0) * uSpecStrength;
            float rim = pow(max(1.0 - max(dot(n, viewDir), 0.0), 0.0001), 3.0) * (uSpecStrength * 0.40);

            float hemi = n.y * 0.5 + 0.5;
            vec3 ambient = mix(vec3(0.28, 0.30, 0.34), vec3(0.62, 0.70, 0.82), hemi);

            float ao = (uIsViewmodel == 1) ? 1.0 : (0.76 + 0.24 * clamp(vWorldPos.y / 3.2, 0.0, 1.0));
            vec3 lit = tex.rgb * (ambient * ao + vec3(1.06, 0.98, 0.86) * sunDiff + vec3(0.45, 0.62, 0.88) * fillDiff)
                     + vec3(1.0, 0.95, 0.88) * spec
                     + vec3(0.76, 0.86, 1.0) * rim;

            if (uMuzzleStrength > 0.01 && uIsViewmodel == 0) {
                vec3 toLight = uMuzzlePos - vWorldPos;
                float distSq = dot(toLight, toLight) + 0.4;
                float atten = uMuzzleStrength * clamp(6.5 / distSq, 0.0, 1.5);
                lit += tex.rgb * vec3(1.0, 0.66, 0.24) * atten;
            }

            if (uFogEnabled == 1 && uIsViewmodel == 0) {
                float dist = length(uCamPos - vWorldPos);
                float fogFactor = clamp((dist - 22.0) / 72.0, 0.0, 0.64);
                lit = mix(lit, uFogColor, fogFactor);
            }

            lit = lit / (lit + vec3(0.36));
            lit *= 1.32;

            fragColor = vec4(lit, tex.a);
        }
    """
}
