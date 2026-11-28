package com.example.renderer

import android.content.Context
import android.opengl.GLES30
import android.opengl.GLSurfaceView
import android.opengl.Matrix
import com.example.engine.GameEngine
import com.example.engine.GyroController
import com.example.map.MapBox
import com.example.map.MapDefinition
import com.example.map.MapMaterial
import com.example.map.MapRamp
import com.example.map.TacticalMaps
import com.example.model.CameraPerspective
import com.example.model.CombatantSnapshot
import com.example.model.GameMapId
import com.example.model.GameSettings
import com.example.model.KillEffectSnapshot
import com.example.model.Stance
import com.example.model.Team
import com.example.model.Vec3
import com.example.model.WeaponSkin
import com.example.model.WeaponType
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.nio.FloatBuffer
import javax.microedition.khronos.egl.EGLConfig
import javax.microedition.khronos.opengles.GL10
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin

class SanitariumRenderer(
    private val context: Context,
    private val gameEngine: GameEngine,
    private val gyroController: GyroController,
    private val onFpsMeasured: (fps: Int, frameMs: Float) -> Unit
) : GLSurfaceView.Renderer {

    private var program = 0
    private var uMvpLoc = 0
    private var uModelLoc = 0
    private var uColorLoc = 0
    private var uTexLoc = 0
    private var uCamPosLoc = 0
    private var uFogEnabledLoc = 0
    private var uFogColorLoc = 0
    private var uMuzzlePosLoc = 0
    private var uMuzzleStrengthLoc = 0
    private var uUnlitLoc = 0
    private var uSpecStrengthLoc = 0
    private var uIsViewmodelLoc = 0

    private val projMatrix = FloatArray(16)
    private val viewMatrix = FloatArray(16)
    private val vpMatrix = FloatArray(16)
    private val modelMatrix = FloatArray(16)
    private val mvpMatrix = FloatArray(16)
    private val vmProjMatrix = FloatArray(16)

    private var surfaceWidth = 1280
    private var surfaceHeight = 720

    private lateinit var materialTextures: Map<MapMaterial, Int>
    private var weaponSkinTextures: Map<WeaponSkin, Int> = emptyMap()
    private var soldierArmorTexture = 0
    private var whiteTexture = 0
    private var pulseTime = 0f

    private class StaticMesh(val vboId: Int, val vertexCount: Int)
    private val mapMeshes = HashMap<MapMaterial, StaticMesh>()
    private var builtMapId: GameMapId? = null
    private lateinit var unitCubeMesh: StaticMesh
    private lateinit var diamondCoreMesh: StaticMesh
    private lateinit var bevelWedgeMesh: StaticMesh
    private lateinit var cylinderMesh: StaticMesh
    private lateinit var domeMesh: StaticMesh
    private var dynamicLineVbo = 0
    private var dynamicLineBuffer: FloatBuffer = allocateFloatBuffer(8 * 6)

    // Timing & FPS tracking
    private var lastFrameNs = System.nanoTime()
    private var fpsAccumSec = 0f
    private var fpsFrames = 0
    private var smoothFrameMs = 16.6f

    @Volatile
    var isPaused: Boolean = false

    override fun onSurfaceCreated(gl: GL10?, config: EGLConfig?) {
        GLES30.glClearColor(0.46f, 0.54f, 0.64f, 1.0f)
        GLES30.glEnable(GLES30.GL_DEPTH_TEST)
        GLES30.glEnable(GLES30.GL_CULL_FACE)
        GLES30.glCullFace(GLES30.GL_BACK)
        GLES30.glEnable(GLES30.GL_BLEND)
        GLES30.glBlendFunc(GLES30.GL_SRC_ALPHA, GLES30.GL_ONE_MINUS_SRC_ALPHA)

        program = buildProgram(VERTEX_SHADER, FRAGMENT_SHADER)
        uMvpLoc = GLES30.glGetUniformLocation(program, "uMVP")
        uModelLoc = GLES30.glGetUniformLocation(program, "uModel")
        uColorLoc = GLES30.glGetUniformLocation(program, "uColor")
        uTexLoc = GLES30.glGetUniformLocation(program, "uTex")
        uCamPosLoc = GLES30.glGetUniformLocation(program, "uCamPos")
        uFogEnabledLoc = GLES30.glGetUniformLocation(program, "uFogEnabled")
        uFogColorLoc = GLES30.glGetUniformLocation(program, "uFogColor")
        uMuzzlePosLoc = GLES30.glGetUniformLocation(program, "uMuzzlePos")
        uMuzzleStrengthLoc = GLES30.glGetUniformLocation(program, "uMuzzleStrength")
        uUnlitLoc = GLES30.glGetUniformLocation(program, "uUnlit")
        uSpecStrengthLoc = GLES30.glGetUniformLocation(program, "uSpecStrength")
        uIsViewmodelLoc = GLES30.glGetUniformLocation(program, "uIsViewmodel")

        materialTextures = TextureGenerator.loadAllMaterialTextures()
        weaponSkinTextures = TextureGenerator.loadAllWeaponSkinTextures()
        soldierArmorTexture = TextureGenerator.loadSoldierArmorTexture()
        whiteTexture = TextureGenerator.createWhiteTexture()

        mapMeshes.clear()
        builtMapId = null
        buildStaticMeshesForMap(TacticalMaps.get(gameEngine.captureRenderFrame().mapId))
        unitCubeMesh = createUnitCubeMesh()
        diamondCoreMesh = createDiamondCoreMesh()
        bevelWedgeMesh = createBevelWedgeMesh()
        cylinderMesh = createCylinderMesh(12)
        domeMesh = createDomeMesh(12)

        val vbos = IntArray(1)
        GLES30.glGenBuffers(1, vbos, 0)
        dynamicLineVbo = vbos[0]

        lastFrameNs = System.nanoTime()
    }

    override fun onSurfaceChanged(gl: GL10?, width: Int, height: Int) {
        surfaceWidth = max(1, width)
        surfaceHeight = max(1, height)
        GLES30.glViewport(0, 0, surfaceWidth, surfaceHeight)
    }

    override fun onDrawFrame(gl: GL10?) {
        val nowNs = System.nanoTime()
        val rawDt = ((nowNs - lastFrameNs) * 1e-9f).coerceIn(0.001f, 0.08f)
        lastFrameNs = nowNs

        val settings = gameEngine.settings
        pulseTime += rawDt * 3.8f

        // Frame limiter for Target FPS (30..165)
        val clampedTargetFps = settings.targetFps.coerceIn(30, 165)
        val targetFrameNs = 1_000_000_000L / clampedTargetFps

        // FPS readout
        smoothFrameMs = smoothFrameMs * 0.85f + (rawDt * 1000f) * 0.15f
        fpsAccumSec += rawDt
        fpsFrames++
        if (fpsAccumSec >= 0.4f) {
            val measuredFps = (fpsFrames / fpsAccumSec).toInt().coerceAtLeast(1)
            onFpsMeasured(measuredFps, smoothFrameMs)
            fpsAccumSec = 0f
            fpsFrames = 0
        }

        if (!isPaused) {
            // Poll Gyroscope delta if active
            val preFrame = gameEngine.captureRenderFrame()
            val gyroActive = when (settings.gyroMode) {
                com.example.model.GyroMode.OFF -> false
                com.example.model.GyroMode.ALWAYS_ON -> true
                com.example.model.GyroMode.ADS_ONLY -> preFrame.adsBlend > 0.15f
            }
            val (gYaw, gPitch) = gyroController.consumeDeltaDegrees()
            if (gyroActive) {
                val sens = settings.gyroSensitivity * 1.15f
                val pitchSign = if (settings.invertGyroY) -1f else 1f
                gameEngine.addLookDelta(gYaw * sens, gPitch * sens * pitchSign)
            }
            gameEngine.step(rawDt)
        }

        val frame = gameEngine.captureRenderFrame()
        val mapDef = TacticalMaps.get(frame.mapId)
        if (frame.mapId != builtMapId) {
            buildStaticMeshesForMap(mapDef)
        }

        val (skyR, skyG, skyB) = frame.mapId.skyRgb
        GLES30.glViewport(0, 0, surfaceWidth, surfaceHeight)
        GLES30.glClearColor(skyR, skyG, skyB, 1.0f)
        GLES30.glClear(GLES30.GL_COLOR_BUFFER_BIT or GLES30.GL_DEPTH_BUFFER_BIT)
        GLES30.glUseProgram(program)

        val aspect = surfaceWidth.toFloat() / surfaceHeight.toFloat()
        Matrix.perspectiveM(projMatrix, 0, frame.fovDeg, aspect, 0.1f, 190f)

        val yr = Math.toRadians(frame.cameraYawDeg.toDouble())
        val pr = Math.toRadians(frame.cameraPitchDeg.toDouble())
        val cp = cos(pr)
        val lookX = frame.cameraPos.x + (sin(yr) * cp).toFloat()
        val lookY = frame.cameraPos.y + sin(pr).toFloat()
        val lookZ = frame.cameraPos.z + (cos(yr) * cp).toFloat()

        val rollRad = Math.toRadians(frame.cameraRollDeg.toDouble())
        val rightX = -cos(yr).toFloat()
        val rightZ = sin(yr).toFloat()
        val upX = (rightX * sin(rollRad)).toFloat()
        val upY = cos(rollRad).toFloat()
        val upZ = (rightZ * sin(rollRad)).toFloat()

        Matrix.setLookAtM(
            viewMatrix, 0,
            frame.cameraPos.x, frame.cameraPos.y, frame.cameraPos.z,
            lookX, lookY, lookZ,
            upX, upY, upZ
        )
        Matrix.multiplyMM(vpMatrix, 0, projMatrix, 0, viewMatrix, 0)

        GLES30.glUniform3f(uCamPosLoc, frame.cameraPos.x, frame.cameraPos.y, frame.cameraPos.z)
        GLES30.glUniform1i(uFogEnabledLoc, if (settings.graphicsQuality.fogEnabled) 1 else 0)
        GLES30.glUniform3f(uFogColorLoc, skyR, skyG, skyB)

        // Dynamic muzzle flash point light
        val flashStrength = if (settings.graphicsQuality.dynamicLights && settings.dynamicShadows && frame.muzzleFlashTimer > 0f) {
            (frame.muzzleFlashTimer / 0.085f).coerceIn(0f, 1f)
        } else 0f
        GLES30.glUniform3f(
            uMuzzlePosLoc,
            frame.cameraPos.x + (sin(yr) * 1.1).toFloat(),
            frame.cameraPos.y - 0.1f,
            frame.cameraPos.z + (cos(yr) * 1.1).toFloat()
        )
        GLES30.glUniform1f(uMuzzleStrengthLoc, flashStrength)

        // 0. Atmospheric Sky Horizon Glow, Distant Skyline & Sun Halo
        GLES30.glActiveTexture(GLES30.GL_TEXTURE0)
        GLES30.glBindTexture(GLES30.GL_TEXTURE_2D, whiteTexture)
        GLES30.glUniform1i(uUnlitLoc, 1)
        GLES30.glDepthMask(false)
        // Warm sun disc & outer golden-white solar bloom
        drawBoxTransform(frame.cameraPos.x + 44f, frame.cameraPos.y + 46f, frame.cameraPos.z + 36f, 10f, 10f, 10f, 45f, 30f, 1.0f, 0.95f, 0.80f, 0.95f)
        drawBoxTransform(frame.cameraPos.x + 44f, frame.cameraPos.y + 46f, frame.cameraPos.z + 36f, 28f, 28f, 28f, 20f, 15f, 0.98f, 0.84f, 0.62f, 0.28f)
        // Distant misty skyline blocks framing all 4 horizons for tactical map scale
        val skySilhouetteR = (skyR * 0.62f).coerceIn(0.10f, 0.55f)
        val skySilhouetteG = (skyG * 0.62f).coerceIn(0.10f, 0.55f)
        val skySilhouetteB = (skyB * 0.68f).coerceIn(0.14f, 0.62f)
        drawBoxTransform(0f, 14f, -68f, 120f, 28f, 8f, 0f, 0f, skySilhouetteR, skySilhouetteG, skySilhouetteB, 0.48f)
        drawBoxTransform(0f, 12f, 68f, 120f, 24f, 8f, 0f, 0f, skySilhouetteR, skySilhouetteG, skySilhouetteB, 0.45f)
        drawBoxTransform(-68f, 13f, 0f, 8f, 26f, 120f, 0f, 0f, skySilhouetteR, skySilhouetteG, skySilhouetteB, 0.46f)
        drawBoxTransform(68f, 15f, 0f, 8f, 30f, 120f, 0f, 0f, skySilhouetteR, skySilhouetteG, skySilhouetteB, 0.48f)
        GLES30.glDepthMask(true)

        // 1. Draw Active Map World Geometry
        Matrix.setIdentityM(modelMatrix, 0)
        GLES30.glUniformMatrix4fv(uModelLoc, 1, false, modelMatrix, 0)
        GLES30.glUniformMatrix4fv(uMvpLoc, 1, false, vpMatrix, 0)
        GLES30.glUniform4f(uColorLoc, 1f, 1f, 1f, 1f)
        GLES30.glUniform1i(uUnlitLoc, 0)

        GLES30.glUniform1i(uIsViewmodelLoc, 0)
        GLES30.glUniform1f(uSpecStrengthLoc, 0.22f)

        for ((mat, mesh) in mapMeshes) {
            val texId = materialTextures[mat] ?: whiteTexture
            GLES30.glActiveTexture(GLES30.GL_TEXTURE0)
            GLES30.glBindTexture(GLES30.GL_TEXTURE_2D, texId)
            GLES30.glUniform1i(uTexLoc, 0)
            drawStaticMesh(mesh)
        }

        // 1b. Per-Map Ground Contact Shadows & Tactical Emergency Beacons
        GLES30.glActiveTexture(GLES30.GL_TEXTURE0)
        GLES30.glBindTexture(GLES30.GL_TEXTURE_2D, whiteTexture)
        GLES30.glUniform1i(uUnlitLoc, 1)
        for (sh in mapDef.shadows) {
            drawBoxTransform(sh.x, 0.015f, sh.z, sh.sx, 0.015f, sh.sz, 0f, 0f, 0.04f, 0.05f, 0.06f, sh.alpha)
        }
        val flicker = if ((sin(pulseTime * 2.7f) + sin(pulseTime * 6.3f)) > -0.6f) 1.0f else 0.28f
        for (b in mapDef.beacons) {
            val mult = if (b.flickers) flicker else 1.0f
            drawBoxTransform(b.x, b.y, b.z, b.sx, b.sy, b.sz, 0f, 0f, b.r * mult, b.g * mult, b.b * mult, 0.92f)
        }
        GLES30.glUniform1i(uUnlitLoc, 0)

        // 2. Draw Realistic Articulated Combatants (including local player in 3rd Person!)
        val showLocalInWorld = frame.cameraPerspective == CameraPerspective.THIRD_PERSON &&
            !(frame.localWeapon == WeaponType.SNIPER && frame.adsBlend > 0.72f)
        GLES30.glUniform1f(uSpecStrengthLoc, 0.52f)
        for (c in frame.combatants) {
            if (!c.alive) continue
            if (c.isLocalPlayer && !showLocalInWorld) continue
            val skin = if (c.isLocalPlayer) frame.localSkin else WeaponSkin.defaultFor(c.weapon)
            drawSoldier(c, skin)
        }

        // 3. Draw Bullet Tracers, Particles & Mythic Kill Effect Plasma Pillars
        GLES30.glUniform1i(uUnlitLoc, 1)
        GLES30.glBindTexture(GLES30.GL_TEXTURE_2D, whiteTexture)
        val (trR, trG, trB) = frame.localSkin.glowRgb
        for (t in frame.tracers) {
            val alpha = (t.life / t.maxLife).coerceIn(0f, 1f)
            if (t.isSniper) {
                drawBeam(t.start, t.end, 0.038f, trR, trG, trB, alpha)
            } else {
                drawBeam(t.start, t.end, 0.022f, trR, trG, trB, alpha * 0.90f)
            }
        }
        for (p in frame.particles) {
            val alpha = (p.life / p.maxLife).coerceIn(0f, 1f)
            drawBoxTransform(
                p.pos.x, p.pos.y, p.pos.z,
                p.size, p.size, p.size,
                0f, 0f,
                p.colorR, p.colorG, p.colorB, alpha
            )
        }
        for (ke in frame.killEffects) {
            drawKillEffect(ke)
        }

        // 4. Draw First-Person Weapon Viewmodel (FPP only, foreground pass)
        if (frame.isAlive &&
            frame.cameraPerspective == CameraPerspective.FIRST_PERSON &&
            !(frame.localWeapon == WeaponType.SNIPER && frame.adsBlend > 0.72f)
        ) {
            GLES30.glClear(GLES30.GL_DEPTH_BUFFER_BIT)
            GLES30.glUniform1i(uUnlitLoc, 0)
            GLES30.glUniform1i(uIsViewmodelLoc, 1)
            GLES30.glUniform1f(uSpecStrengthLoc, 1.15f)
            Matrix.perspectiveM(vmProjMatrix, 0, settings.viewmodelFovDegrees.coerceIn(45f, 95f), aspect, 0.03f, 15f)
            drawFirstPersonViewmodel(frame)
            GLES30.glUniform1i(uIsViewmodelLoc, 0)
        }

        // Gentle sleep if rendering faster than Target FPS (unthrottled at 165 FPS)
        val elapsedNs = System.nanoTime() - nowNs
        val remainNs = targetFrameNs - elapsedNs
        if (remainNs > 1_200_000L && clampedTargetFps < 165) {
            runCatching {
                Thread.sleep((remainNs / 1_000_000L) - 1L)
            }
        }
    }

    private fun drawKillEffect(ke: KillEffectSnapshot) {
        val progress = 1f - (ke.life / ke.maxLife).coerceIn(0f, 1f)
        val fade = (ke.life / ke.maxLife).coerceIn(0f, 1f)
        val pillarHeight = 3.8f + progress * 2.2f
        val pillarWidth = (0.48f - progress * 0.24f).coerceAtLeast(0.12f)

        // Core vertical golden-white plasma beam + outer colored aura (like KRM Glorious Blaze / Lotus Flames)
        drawBoxTransform(
            ke.pos.x, ke.pos.y + pillarHeight * 0.5f, ke.pos.z,
            pillarWidth * 0.45f, pillarHeight, pillarWidth * 0.45f,
            progress * 180f, 0f,
            1.0f, 0.94f, 0.65f, fade * 0.92f,
            cylinderMesh
        )
        drawBoxTransform(
            ke.pos.x, ke.pos.y + pillarHeight * 0.48f, ke.pos.z,
            pillarWidth * 1.15f, pillarHeight * 0.95f, pillarWidth * 1.15f,
            -progress * 120f, 0f,
            ke.colorR, ke.colorG, ke.colorB, fade * 0.48f,
            cylinderMesh
        )
        // Ground energy blast disc & rising fiery shards
        val ringRadius = 0.55f + progress * 1.45f
        drawBoxTransform(
            ke.pos.x, ke.pos.y + 0.04f, ke.pos.z,
            ringRadius, 0.04f, ringRadius,
            progress * 90f, 0f,
            ke.colorR, ke.colorG, ke.colorB, fade * 0.78f,
            cylinderMesh
        )
        for (i in 0 until 4) {
            val ang = progress * 3.5f + i * 1.57f
            val r = 0.35f + progress * 0.45f
            val sy = ke.pos.y + 0.4f + progress * 2.4f + i * 0.25f
            drawBoxTransform(
                ke.pos.x + cos(ang) * r, sy, ke.pos.z + sin(ang) * r,
                0.14f, 0.26f, 0.14f,
                ang * 57f, 20f,
                1.0f, 0.72f, 0.22f, fade * 0.85f,
                diamondCoreMesh
            )
        }
    }

    private fun drawSoldier(c: CombatantSnapshot, weaponSkin: WeaponSkin) {
        val isBlue = c.team == Team.BLUE
        val teamR = if (isBlue) 0.16f else 0.92f
        val teamG = if (isBlue) 0.64f else 0.18f
        val teamB = if (isBlue) 0.98f else 0.20f

        val op = c.operatorSkin
        val (armR, armG, armB) = op.armorRgb
        val (accR, accG, accB) = op.accentRgb
        val (glR, glG, glB) = op.glowRgb

        val bduR = armR * 0.78f + (if (isBlue) 0.04f else 0.08f)
        val bduG = armG * 0.78f + 0.05f
        val bduB = armB * 0.78f + (if (isBlue) 0.08f else 0.04f)
        val vestR = (armR * 1.15f).coerceAtMost(0.95f)
        val vestG = (armG * 1.15f).coerceAtMost(0.95f)
        val vestB = (armB * 1.15f).coerceAtMost(0.95f)
        val skinR = 0.62f
        val skinG = 0.46f
        val skinB = 0.38f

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
        val rx = -cos(yr)
        val rz = sin(yr)
        val fx = sin(yr)
        val fz = cos(yr)

        // Grounded soft elliptical contact shadow under operator
        GLES30.glBindTexture(GLES30.GL_TEXTURE_2D, whiteTexture)
        GLES30.glUniform1i(uUnlitLoc, 1)
        drawBoxTransform(
            c.x, c.y + 0.02f, c.z,
            0.84f, 0.018f, 0.84f, c.yawDeg, 0f,
            0.03f, 0.04f, 0.05f, 0.54f,
            cylinderMesh
        )
        GLES30.glUniform1i(uUnlitLoc, 0)

        // Textured Operator Armored Legs, Boots & Kneepads
        GLES30.glBindTexture(GLES30.GL_TEXTURE_2D, soldierArmorTexture)
        val thighH = 0.38f * heightScale
        val shinH = 0.38f * heightScale
        for (side in listOf(-1f, 1f)) {
            val sx = rx * 0.14f * side
            val sz = rz * 0.14f * side
            val swing = legSwing * side
            // Combat Boot with Operator Trim
            drawBoxTransform(
                c.x + sx + fx * swing * 1.15f, c.y + 0.09f * heightScale, c.z + sz + fz * swing * 1.15f,
                0.15f, 0.18f * heightScale, 0.25f, c.yawDeg, 0f,
                0.11f, 0.11f, 0.13f, 1f
            )
            // Lower Shin + Operator Accent Knee Guard
            drawBoxTransform(
                c.x + sx + fx * swing * 0.85f, c.y + 0.26f * heightScale, c.z + sz + fz * swing * 0.85f,
                0.17f, shinH, 0.18f, c.yawDeg, swing * 38f,
                bduR * 1.45f, bduG * 1.45f, bduB * 1.45f, 1f,
                cylinderMesh
            )
            drawBoxTransform(
                c.x + sx + fx * (swing * 0.85f + 0.08f), c.y + 0.42f * heightScale, c.z + sz + fz * (swing * 0.85f + 0.08f),
                0.14f, 0.11f * heightScale, 0.07f, c.yawDeg, 0f,
                accR, accG, accB, 1f
            )
            // Upper Thigh
            drawBoxTransform(
                c.x + sx + fx * swing * 0.35f, c.y + 0.60f * heightScale, c.z + sz + fz * swing * 0.35f,
                0.20f, thighH, 0.21f, c.yawDeg, -swing * 30f,
                bduR * 1.5f, bduG * 1.5f, bduB * 1.5f, 1f,
                cylinderMesh
            )
        }

        // Tactical Utility Belt & Mythic Plate Carrier Torso
        val torsoY = c.y + 1.07f * heightScale
        drawBoxTransform(
            c.x, c.y + 0.80f * heightScale, c.z,
            0.44f, 0.13f * heightScale, 0.30f, c.yawDeg, 0f,
            accR * 0.65f, accG * 0.65f, accB * 0.65f, 1f
        )
        drawBoxTransform(
            c.x, torsoY, c.z,
            0.46f, 0.56f * heightScale, 0.28f, c.yawDeg, leanPitch,
            bduR * 1.45f, bduG * 1.45f, bduB * 1.45f, 1f
        )
        // Front Sculpted Ballistic Armor Rig + Operator Accent Ribs
        drawBoxTransform(
            c.x + fx * 0.04f, torsoY + 0.05f * heightScale, c.z + fz * 0.04f,
            0.44f, 0.40f * heightScale, 0.32f, c.yawDeg, leanPitch,
            vestR * 1.25f, vestG * 1.25f, vestB * 1.25f, 1f,
            bevelWedgeMesh
        )

        // Emissive Operator Chest Core + Unmistakable Team IFF Strip
        GLES30.glBindTexture(GLES30.GL_TEXTURE_2D, whiteTexture)
        GLES30.glUniform1i(uUnlitLoc, 1)
        drawBoxTransform(
            c.x + fx * 0.165f, torsoY + 0.10f * heightScale, c.z + fz * 0.165f,
            0.12f, 0.14f * heightScale, 0.05f, c.yawDeg, leanPitch,
            glR, glG, glB, 0.96f,
            diamondCoreMesh
        )
        drawBoxTransform(
            c.x + fx * 0.155f, torsoY - 0.04f * heightScale, c.z + fz * 0.155f,
            0.30f, 0.055f * heightScale, 0.045f, c.yawDeg, leanPitch,
            teamR, teamG, teamB, 1f
        )
        GLES30.glUniform1i(uUnlitLoc, 0)

        // Rear Tactical Spine Pack / Cape Fin
        drawBoxTransform(
            c.x - fx * 0.17f, torsoY + 0.04f * heightScale, c.z - fz * 0.17f,
            0.30f, 0.38f * heightScale, 0.14f, c.yawDeg, leanPitch,
            vestR, vestG, vestB, 1f
        )
        drawBoxTransform(
            c.x - fx * 0.18f - rx * 0.12f, torsoY + 0.34f * heightScale, c.z - fz * 0.18f - rz * 0.12f,
            0.020f, 0.36f * heightScale, 0.020f, c.yawDeg, 0f,
            accR, accG, accB, 1f,
            cylinderMesh
        )

        // Articulated Shoulders, Arms & Pauldron Armor Fins
        val armPitch = -c.pitchDeg * 0.55f
        for (side in listOf(-1f, 1f)) {
            val shX = c.x + rx * 0.27f * side
            val shZ = c.z + rz * 0.27f * side
            val shY = torsoY + 0.21f * heightScale
            drawBoxTransform(shX, shY, shZ, 0.17f, 0.17f, 0.19f, c.yawDeg, 0f, vestR * 1.25f, vestG * 1.25f, vestB * 1.25f, 1f, domeMesh)
            if (op.helmetStyle >= 1) {
                drawBoxTransform(
                    shX + rx * 0.05f * side, shY + 0.09f * heightScale, shZ + rz * 0.05f * side,
                    0.07f, 0.16f * heightScale, 0.14f, c.yawDeg, -18f,
                    accR, accG, accB, 1f,
                    bevelWedgeMesh
                )
            }
            // Team IFF Armband
            GLES30.glUniform1i(uUnlitLoc, 1)
            drawBoxTransform(shX, shY - 0.05f, shZ, 0.172f, 0.048f, 0.172f, c.yawDeg, 0f, teamR, teamG, teamB, 1f, cylinderMesh)
            GLES30.glUniform1i(uUnlitLoc, 0)

            val reachFwd = if (side < 0f) 0.26f else 0.36f
            val reachSide = if (side < 0f) -0.15f else -0.04f
            drawBoxTransform(
                c.x + fx * reachFwd + rx * reachSide,
                torsoY + 0.06f * heightScale,
                c.z + fz * reachFwd + rz * reachSide,
                0.11f, 0.30f, 0.11f,
                c.yawDeg, 72f + armPitch,
                bduR * 1.35f, bduG * 1.35f, bduB * 1.35f, 1f,
                cylinderMesh
            )
            drawBoxTransform(
                c.x + fx * (reachFwd + 0.10f) + rx * reachSide,
                torsoY + 0.10f * heightScale,
                c.z + fz * (reachFwd + 0.10f) + rz * reachSide,
                0.088f, 0.088f, 0.10f,
                c.yawDeg, armPitch,
                accR * 0.7f, accG * 0.7f, accB * 0.7f, 1f
            )
        }

        // Head, Mask & Signature Operator Helmet Silhouette
        val headY = c.y + (1.60f * heightScale)
        drawBoxTransform(c.x, headY - 0.14f, c.z, 0.15f, 0.14f, 0.15f, c.yawDeg, 0f, skinR * 0.65f, skinG * 0.65f, skinB * 0.65f, 1f, cylinderMesh)
        // Lower Mask / Armored Jaw
        drawBoxTransform(c.x, headY - 0.03f, c.z, 0.24f, 0.22f, 0.26f, c.yawDeg, c.pitchDeg * 0.3f, vestR * 0.85f, vestG * 0.85f, vestB * 0.85f, 1f, cylinderMesh)
        // Helmet Shell
        drawBoxTransform(c.x, headY + 0.04f, c.z, 0.32f, 0.28f, 0.34f, c.yawDeg, c.pitchDeg * 0.3f, vestR * 1.1f, vestG * 1.1f, vestB * 1.1f, 1f, domeMesh)

        when (op.helmetStyle) {
            1 -> {
                // Valkyrie Winged Crown Fins (Siren)
                drawBoxTransform(c.x - rx * 0.15f, headY + 0.13f, c.z - rz * 0.15f, 0.06f, 0.20f, 0.14f, c.yawDeg - 18f, -18f, accR, accG, accB, 1f, bevelWedgeMesh)
                drawBoxTransform(c.x + rx * 0.15f, headY + 0.13f, c.z + rz * 0.15f, 0.06f, 0.20f, 0.14f, c.yawDeg + 18f, -18f, accR, accG, accB, 1f, bevelWedgeMesh)
            }
            2 -> {
                // Mythic Spiked Crown / Oni Horns (Lazarus, Templar, Ronin)
                drawBoxTransform(c.x - rx * 0.11f, headY + 0.17f, c.z - rz * 0.11f, 0.045f, 0.24f, 0.045f, c.yawDeg, -14f, accR, accG, accB, 1f, diamondCoreMesh)
                drawBoxTransform(c.x + rx * 0.11f, headY + 0.17f, c.z + rz * 0.11f, 0.045f, 0.24f, 0.045f, c.yawDeg, -14f, accR, accG, accB, 1f, diamondCoreMesh)
                drawBoxTransform(c.x, headY + 0.19f, c.z, 0.055f, 0.20f, 0.055f, c.yawDeg, -10f, glR, glG, glB, 1f, diamondCoreMesh)
            }
            3 -> {
                // Cyber Blade Crest (Spectre)
                drawBoxTransform(c.x, headY + 0.16f, c.z - fz * 0.02f, 0.045f, 0.18f, 0.32f, c.yawDeg, -10f, accR, accG, accB, 1f, bevelWedgeMesh)
            }
            else -> {
                // Tactical NVG Shroud Mount (Ghost, Spec Ops)
                drawBoxTransform(
                    c.x + fx * 0.15f, headY + 0.11f, c.z + fz * 0.15f,
                    0.09f, 0.07f, 0.07f, c.yawDeg, c.pitchDeg * 0.3f,
                    accR * 0.6f, accG * 0.6f, accB * 0.6f, 1f
                )
            }
        }

        // Signature Glowing Operator Visor + Team Eye Highlight
        GLES30.glUniform1i(uUnlitLoc, 1)
        val visorHeight = if (op.helmetStyle == 1) 0.11f else 0.068f
        drawBoxTransform(
            c.x + fx * 0.145f, headY + 0.02f, c.z + fz * 0.145f,
            0.22f, visorHeight, 0.055f, c.yawDeg, c.pitchDeg * 0.3f,
            glR, glG, glB, 0.98f
        )
        GLES30.glUniform1i(uUnlitLoc, 0)

        // Detailed 3rd-Person Mythic Weapon Held by Operator
        val (bR, bG, bB) = weaponSkin.baseRgb
        val (tR, tG, tB) = weaponSkin.trimRgb
        val (gR, gG, gB) = weaponSkin.glowRgb
        val gunPitch = -c.pitchDeg * 0.55f
        val gunX = c.x + fx * 0.44f - rx * 0.16f
        val gunY = torsoY + 0.14f * heightScale
        val gunZ = c.z + fz * 0.44f - rz * 0.16f

        val skinTex = weaponSkinTextures[weaponSkin] ?: whiteTexture
        GLES30.glBindTexture(GLES30.GL_TEXTURE_2D, skinTex)
        if (c.weapon == WeaponType.SNIPER) {
            // DL-Q33 3rd-Person Chassis, Long Fluted Barrel, Scope & Lotus Core
            drawBoxTransform(gunX, gunY, gunZ, 0.085f, 0.105f, 0.68f, c.yawDeg, gunPitch, bR, bG, bB, 1f)
            GLES30.glBindTexture(GLES30.GL_TEXTURE_2D, whiteTexture)
            drawBoxTransform(gunX + fx * 0.52f, gunY + 0.02f, gunZ + fz * 0.52f, 0.036f, 0.036f, 0.58f, c.yawDeg, gunPitch, tR, tG, tB, 1f, cylinderMesh)
            drawBoxTransform(gunX + fx * 0.04f, gunY + 0.10f, gunZ + fz * 0.04f, 0.055f, 0.055f, 0.30f, c.yawDeg, gunPitch, 0.22f, 0.22f, 0.24f, 1f, cylinderMesh)
            GLES30.glUniform1i(uUnlitLoc, 1)
            drawBoxTransform(gunX - rx * 0.055f, gunY + 0.05f, gunZ - rz * 0.055f, 0.04f, 0.08f, 0.08f, c.yawDeg, gunPitch, gR, gG, gB, 0.95f, diamondCoreMesh)
            GLES30.glUniform1i(uUnlitLoc, 0)
        } else {
            // KRM-262 3rd-Person Mecha Shotgun with Swept Shroud & Blaze Core
            drawBoxTransform(gunX, gunY, gunZ, 0.10f, 0.125f, 0.58f, c.yawDeg, gunPitch, bR, bG, bB, 1f, bevelWedgeMesh)
            GLES30.glBindTexture(GLES30.GL_TEXTURE_2D, whiteTexture)
            drawBoxTransform(gunX + fx * 0.32f, gunY + 0.03f, gunZ + fz * 0.32f, 0.046f, 0.046f, 0.38f, c.yawDeg, gunPitch, 0.16f, 0.18f, 0.22f, 1f, cylinderMesh)
            drawBoxTransform(gunX - fx * 0.16f, gunY + 0.05f, gunZ - fz * 0.16f, 0.12f, 0.08f, 0.18f, c.yawDeg, gunPitch, tR, tG, tB, 1f)
            GLES30.glUniform1i(uUnlitLoc, 1)
            drawBoxTransform(gunX - rx * 0.06f, gunY + 0.02f, gunZ - rz * 0.06f, 0.035f, 0.06f, 0.10f, c.yawDeg, gunPitch, gR, gG, gB, 0.95f, diamondCoreMesh)
            GLES30.glUniform1i(uUnlitLoc, 0)
        }

        // Muzzle flash star on shot
        if (c.muzzleFlashTimer > 0f) {
            GLES30.glUniform1i(uUnlitLoc, 1)
            val mDist = if (c.weapon == WeaponType.SNIPER) 0.92f else 0.56f
            drawBoxTransform(
                gunX + fx * mDist, gunY + 0.02f, gunZ + fz * mDist,
                0.30f, 0.30f, 0.30f, c.yawDeg + 45f, 20f,
                1.0f, 0.72f, 0.24f, 0.94f,
                diamondCoreMesh
            )
            GLES30.glUniform1i(uUnlitLoc, 0)
        }
    }

    private fun drawFirstPersonViewmodel(frame: GameEngine.RenderFrame) {
        val bobX = cos(frame.walkPhase) * 0.014f * (1f - frame.adsBlend * 0.85f)
        val bobY = sin(frame.walkPhase * 2f) * 0.013f * (1f - frame.adsBlend * 0.85f)
        val kickBack = frame.viewmodelKick * 0.13f
        val kickTilt = frame.viewmodelKick * 11f
        val reloadDrop = if (frame.isReloading) -0.20f else 0f

        val insp = frame.inspectProgress
        val skinYaw = (10.5f * (1f - frame.adsBlend)) + insp * 46f
        val rollTilt = insp * -18f
        val baseX = (0.24f * (1f - frame.adsBlend)) - insp * 0.17f + bobX
        val baseY = (-0.21f + 0.055f * frame.adsBlend) + insp * 0.06f + bobY + reloadDrop
        val baseZ = -0.45f + insp * 0.06f + kickBack
        val glowPulse = 0.78f + 0.22f * sin(pulseTime)

        val skin = frame.localSkin
        val (bR, bG, bB) = skin.baseRgb
        val (aR, aG, aB) = skin.accentRgb
        val (tR, tG, tB) = skin.trimRgb
        val (gR, gG, gB) = skin.glowRgb
        val skinTex = weaponSkinTextures[skin] ?: whiteTexture

        // Animated bolt/pump rack curve (peaks halfway through fire cooldown)
        val cycleSin = if (frame.boltPumpProgress in 0.08f..0.78f) {
            sin(((frame.boltPumpProgress - 0.08f) / 0.70f) * kotlin.math.PI).toFloat()
        } else 0f

        // Operator Gloved Right Trigger Hand & Forearm
        GLES30.glBindTexture(GLES30.GL_TEXTURE_2D, whiteTexture)
        drawViewmodelPart(baseX + 0.02f, baseY - 0.08f, baseZ + 0.14f, 0.068f, 0.075f, 0.12f, kickTilt - 18f, skinYaw, rollTilt, 0.16f, 0.17f, 0.20f)
        drawViewmodelPart(baseX + 0.09f, baseY - 0.15f, baseZ + 0.34f, 0.085f, 0.085f, 0.32f, kickTilt - 8f, skinYaw - 14f, rollTilt, 0.10f, 0.12f, 0.15f)
        // Tactical gold/accent glove knuckle trim
        drawViewmodelPart(baseX + 0.02f, baseY - 0.045f, baseZ + 0.11f, 0.072f, 0.018f, 0.06f, kickTilt - 18f, skinYaw, rollTilt, tR, tG, tB)

        // Left Support Hand gripping forend (tracks shotgun pump rack)
        val leftHandZ = if (frame.localWeapon == WeaponType.SHOTGUN) baseZ - 0.26f + cycleSin * 0.11f else baseZ - 0.28f
        drawViewmodelPart(baseX - 0.055f, baseY - 0.055f, leftHandZ, 0.066f, 0.068f, 0.11f, kickTilt + 12f, skinYaw + 22f, rollTilt, 0.16f, 0.17f, 0.20f)
        drawViewmodelPart(baseX - 0.17f, baseY - 0.13f, leftHandZ + 0.22f, 0.082f, 0.082f, 0.34f, kickTilt + 14f, skinYaw + 28f, rollTilt, 0.10f, 0.12f, 0.15f)

        if (frame.localWeapon == WeaponType.SNIPER) {
            // === DL-Q33 LOTUS FLAMES (Pearl-Crimson Crystalline Body + Twin Glowing Lotus Medallions + Flame Petals + Bipod) ===
            GLES30.glBindTexture(GLES30.GL_TEXTURE_2D, skinTex)
            // Crystalline textured upper receiver
            drawViewmodelPart(baseX, baseY + 0.015f, baseZ - 0.12f, 0.082f, 0.095f, 0.56f, kickTilt, skinYaw, rollTilt, 0.72f + bR * 0.35f, 0.72f + bG * 0.35f, 0.72f + bB * 0.35f)

            GLES30.glBindTexture(GLES30.GL_TEXTURE_2D, whiteTexture)
            // Skeletal Pearl-Gold Rear Stock & Curved Lotus Flame Tail
            drawViewmodelPart(baseX, baseY - 0.012f, baseZ + 0.23f, 0.046f, 0.078f, 0.22f, kickTilt, skinYaw, rollTilt, bR, bG, bB)
            drawViewmodelPart(baseX, baseY + 0.042f, baseZ + 0.26f, 0.028f, 0.036f, 0.18f, kickTilt + 22f, skinYaw, rollTilt, tR, tG, tB, bevelWedgeMesh)
            drawViewmodelPart(baseX - 0.028f, baseY + 0.036f, baseZ + 0.22f, 0.014f, 0.068f, 0.14f, kickTilt + 28f, skinYaw, rollTilt, aR, aG, aB, diamondCoreMesh)
            // Pistol grip & angled magazine
            drawViewmodelPart(baseX, baseY - 0.080f, baseZ + 0.08f, 0.044f, 0.11f, 0.055f, kickTilt - 20f, skinYaw, rollTilt, bR, bG, bB)
            drawViewmodelPart(baseX, baseY - 0.095f, baseZ - 0.10f, 0.042f, 0.10f, 0.095f, kickTilt + 8f, skinYaw, rollTilt, aR, aG, aB)

            // Swept Crimson & Gold Lotus Flame Fins along dorsal rail & shroud
            for (tier in 0 until 4) {
                val zOff = -0.04f - tier * 0.085f
                val yOff = 0.072f + tier * 0.008f
                drawViewmodelPart(baseX, baseY + yOff, baseZ + zOff, 0.105f - tier * 0.008f, 0.034f, 0.072f, kickTilt - 24f, skinYaw, rollTilt, aR, aG, aB, bevelWedgeMesh)
                drawViewmodelPart(baseX, baseY + yOff + 0.016f, baseZ + zOff, 0.068f - tier * 0.005f, 0.014f, 0.058f, kickTilt - 24f, skinYaw, rollTilt, tR, tG, tB, diamondCoreMesh)
            }

            // Brushed 24K Gold Skeletal Side Filigree Rails
            drawViewmodelPart(baseX + 0.048f, baseY + 0.018f, baseZ - 0.16f, 0.016f, 0.024f, 0.66f, kickTilt, skinYaw, rollTilt, tR, tG, tB)
            drawViewmodelPart(baseX - 0.048f, baseY + 0.018f, baseZ - 0.16f, 0.016f, 0.024f, 0.66f, kickTilt, skinYaw, rollTilt, tR, tG, tB)
            drawViewmodelPart(baseX - 0.046f, baseY - 0.026f, baseZ - 0.22f, 0.014f, 0.018f, 0.52f, kickTilt, skinYaw, rollTilt, tR, tG, tB)

            // Folding Gold Tactical Bipod Legs angled forward
            drawViewmodelPart(baseX - 0.042f, baseY - 0.068f, baseZ - 0.44f, 0.018f, 0.115f, 0.026f, kickTilt + 36f, skinYaw, rollTilt, tR, tG, tB)
            drawViewmodelPart(baseX + 0.042f, baseY - 0.068f, baseZ - 0.44f, 0.018f, 0.115f, 0.026f, kickTilt + 36f, skinYaw, rollTilt, tR, tG, tB)

            // Animated Gold Bolt Handle (rotates & pulls back after each shot)
            drawViewmodelPart(baseX - 0.058f, baseY + 0.040f + cycleSin * 0.025f, baseZ - 0.01f + cycleSin * 0.09f, 0.048f, 0.018f, 0.022f, kickTilt, skinYaw, rollTilt, tR, tG, tB)

            // Heavy Fluted Barrel + Lotus Dragon-Head Muzzle Brake
            drawViewmodelPart(baseX, baseY + 0.026f, baseZ - 0.58f, 0.030f, 0.030f, 0.68f, kickTilt + 90f, skinYaw, rollTilt, 0.22f, 0.20f, 0.22f, cylinderMesh)
            drawViewmodelPart(baseX, baseY + 0.026f, baseZ - 0.90f, 0.052f, 0.048f, 0.095f, kickTilt, skinYaw, rollTilt, tR, tG, tB, bevelWedgeMesh)
            drawViewmodelPart(baseX, baseY + 0.032f, baseZ - 0.96f, 0.046f, 0.042f, 0.045f, kickTilt, skinYaw, rollTilt, aR, aG, aB, diamondCoreMesh)

            // Elevated Tactical Scope Tube + Gold Rings
            drawViewmodelPart(baseX, baseY + 0.096f, baseZ - 0.02f, 0.026f, 0.034f, 0.22f, kickTilt, skinYaw, rollTilt, bR, bG, bB)
            drawViewmodelPart(baseX, baseY + 0.132f, baseZ - 0.02f, 0.056f, 0.30f, 0.056f, kickTilt + 90f, skinYaw, rollTilt, bR * 0.85f, bG * 0.85f, bB * 0.85f, cylinderMesh)
            drawViewmodelPart(baseX, baseY + 0.132f, baseZ - 0.17f, 0.072f, 0.07f, 0.072f, kickTilt + 90f, skinYaw, rollTilt, aR, aG, aB, cylinderMesh)
            drawViewmodelPart(baseX, baseY + 0.132f, baseZ + 0.13f, 0.064f, 0.04f, 0.064f, kickTilt + 90f, skinYaw, rollTilt, tR, tG, tB, cylinderMesh)

            // Twin Glowing Fiery Lotus Flame Halo Medallions (Scope Side + Rear Receiver!)
            drawLotusHalo(
                cx = baseX - 0.055f, cy = baseY + 0.095f, cz = baseZ - 0.04f,
                radius = 0.052f,
                pitchTilt = kickTilt, yawTilt = skinYaw, rollTilt = rollTilt,
                trimR = tR, trimG = tG, trimB = tB,
                glowR = gR * glowPulse, glowG = gG * glowPulse, glowB = gB * glowPulse
            )
            drawLotusHalo(
                cx = baseX - 0.054f, cy = baseY + 0.035f, cz = baseZ + 0.12f,
                radius = 0.042f,
                pitchTilt = kickTilt, yawTilt = skinYaw, rollTilt = rollTilt,
                trimR = tR, trimG = tG, trimB = tB,
                glowR = gR * glowPulse, glowG = gG * glowPulse, glowB = gB * glowPulse
            )

            // Glowing Ember Core Strip, Live Rising Lotus Embers & Scope Ocular Glow
            GLES30.glUniform1i(uUnlitLoc, 1)
            drawViewmodelPart(baseX, baseY + 0.018f, baseZ - 0.24f, 0.034f, 0.026f, 0.56f, kickTilt, skinYaw, rollTilt, gR * glowPulse, gG * glowPulse, gB * glowPulse)
            drawViewmodelPart(baseX, baseY + 0.132f, baseZ + 0.155f, 0.042f, 0.042f, 0.01f, kickTilt, skinYaw, rollTilt, gR * 0.85f, gG * 0.85f, gB * 0.85f)
            // Floating Golden Rune Seals during Weapon Inspection (like CODM Lotus Flames inspect)
            if (insp > 0.08f) {
                for (rune in 0 until 4) {
                    val rxOff = (if (rune % 2 == 0) -0.22f else 0.18f) * insp
                    val ryOff = (0.14f - (rune / 2) * 0.22f) * insp
                    drawViewmodelPart(
                        baseX + rxOff, baseY + ryOff, baseZ - 0.22f - rune * 0.06f,
                        0.09f, 0.14f, 0.012f,
                        kickTilt + pulseTime * 15f, skinYaw, rollTilt,
                        tR, tG * 0.92f, 0.22f, diamondCoreMesh
                    )
                }
            }
            // Animated floating lotus flame wisps rising off the medallions & rear stock
            for (wisp in 0 until 4) {
                val wp = ((pulseTime * 0.38f + wisp * 0.27f) % 1f)
                val wy = baseY + 0.04f + wp * 0.14f
                val wz = baseZ + 0.12f - wisp * 0.065f + wp * 0.04f
                val ws = (1f - wp) * 0.018f
                drawViewmodelPart(baseX - 0.045f, wy, wz, ws, ws * 1.8f, ws, kickTilt + wp * 35f, skinYaw, rollTilt, gR, gG, gB, diamondCoreMesh)
            }
            if (frame.muzzleFlashTimer > 0f) {
                drawViewmodelPart(baseX, baseY + 0.026f, baseZ - 1.03f, 0.24f, 0.24f, 0.08f, 45f, skinYaw, rollTilt, gR, gG, gB, diamondCoreMesh)
            }
            GLES30.glUniform1i(uUnlitLoc, 0)
        } else {
            // === KRM-262 GLORIOUS BLAZE (Swept Mecha Armor Shrouds + Thruster Core + Crown Iron Sight + Animated Pump) ===
            GLES30.glBindTexture(GLES30.GL_TEXTURE_2D, skinTex)
            drawViewmodelPart(baseX, baseY + 0.008f, baseZ - 0.03f, 0.096f, 0.122f, 0.50f, kickTilt, skinYaw, rollTilt, 0.92f, 0.92f, 0.92f)

            GLES30.glBindTexture(GLES30.GL_TEXTURE_2D, whiteTexture)
            // Gunmetal Slate-Blue Internal Chassis & Angled Grip/Stock
            drawViewmodelPart(baseX, baseY - 0.012f, baseZ + 0.24f, 0.056f, 0.092f, 0.20f, kickTilt + 6f, skinYaw, rollTilt, aR, aG, aB)
            drawViewmodelPart(baseX, baseY - 0.085f, baseZ + 0.10f, 0.046f, 0.105f, 0.055f, kickTilt - 22f, skinYaw, rollTilt, aR, aG, aB)

            // Swept Olive-Gold Mecha Upper Wing Cowlings (Left & Right) using textured bevelWedgeMesh
            GLES30.glBindTexture(GLES30.GL_TEXTURE_2D, skinTex)
            drawViewmodelPart(baseX - 0.056f, baseY + 0.048f, baseZ - 0.16f, 0.046f, 0.098f, 0.48f, kickTilt - 6f, skinYaw + 8f, rollTilt + 18f, 0.96f, 0.96f, 0.96f, bevelWedgeMesh)
            drawViewmodelPart(baseX + 0.056f, baseY + 0.048f, baseZ - 0.16f, 0.046f, 0.098f, 0.48f, kickTilt - 6f, skinYaw - 8f, rollTilt - 18f, 0.96f, 0.96f, 0.96f, bevelWedgeMesh)
            GLES30.glBindTexture(GLES30.GL_TEXTURE_2D, whiteTexture)

            // Dark Gunmetal Slate Lower Armor Plates + Slotted Cooling Vents
            drawViewmodelPart(baseX - 0.062f, baseY + 0.002f, baseZ - 0.10f, 0.026f, 0.068f, 0.34f, kickTilt, skinYaw, rollTilt + 10f, aR, aG, aB, bevelWedgeMesh)
            drawViewmodelPart(baseX + 0.062f, baseY + 0.002f, baseZ - 0.10f, 0.026f, 0.068f, 0.34f, kickTilt, skinYaw, rollTilt - 10f, aR, aG, aB, bevelWedgeMesh)
            for (v in 0 until 4) {
                val vz = -0.02f - v * 0.048f
                drawViewmodelPart(baseX - 0.068f, baseY + 0.012f, baseZ + vz, 0.018f, 0.022f, 0.018f, kickTilt, skinYaw, rollTilt, 0.06f, 0.07f, 0.09f)
            }

            // Crimson Rear Stabilizer Wings & Side Trim Fins (trimRgb)
            drawViewmodelPart(baseX - 0.068f, baseY + 0.040f, baseZ + 0.12f, 0.022f, 0.095f, 0.22f, kickTilt - 28f, skinYaw + 10f, rollTilt + 16f, tR, tG, tB, bevelWedgeMesh)
            drawViewmodelPart(baseX + 0.068f, baseY + 0.040f, baseZ + 0.12f, 0.022f, 0.095f, 0.22f, kickTilt - 28f, skinYaw - 10f, rollTilt - 16f, tR, tG, tB, bevelWedgeMesh)

            // Peaked Mecha Crown Iron Sight (Dual Horn Fins + Top Rail Bridge)
            drawViewmodelPart(baseX, baseY + 0.096f, baseZ - 0.12f, 0.058f, 0.022f, 0.42f, kickTilt, skinYaw, rollTilt, bR, bG, bB)
            drawViewmodelPart(baseX - 0.026f, baseY + 0.126f, baseZ - 0.02f, 0.014f, 0.052f, 0.055f, kickTilt - 14f, skinYaw, rollTilt + 22f, aR, aG, aB, bevelWedgeMesh)
            drawViewmodelPart(baseX + 0.026f, baseY + 0.126f, baseZ - 0.02f, 0.014f, 0.052f, 0.055f, kickTilt - 14f, skinYaw, rollTilt - 22f, aR, aG, aB, bevelWedgeMesh)
            drawViewmodelPart(baseX - 0.016f, baseY + 0.130f, baseZ - 0.34f, 0.010f, 0.044f, 0.036f, kickTilt, skinYaw, rollTilt + 16f, bR, bG, bB, diamondCoreMesh)
            drawViewmodelPart(baseX + 0.016f, baseY + 0.130f, baseZ - 0.34f, 0.010f, 0.044f, 0.036f, kickTilt, skinYaw, rollTilt - 16f, bR, bG, bB, diamondCoreMesh)

            // Heavy Ported Shotgun Barrel & Underbarrel Tube
            drawViewmodelPart(baseX, baseY + 0.045f, baseZ - 0.37f, 0.042f, 0.042f, 0.44f, kickTilt, skinYaw, rollTilt, 0.16f, 0.18f, 0.22f)
            drawViewmodelPart(baseX, baseY - 0.002f, baseZ - 0.34f, 0.032f, 0.032f, 0.38f, kickTilt, skinYaw, rollTilt, aR, aG, aB)
            drawViewmodelPart(baseX, baseY + 0.045f, baseZ - 0.56f, 0.056f, 0.052f, 0.065f, kickTilt, skinYaw, rollTilt, tR, tG, tB)

            // Animated Pump-Action Forend Grip (slides backward during pump cycle)
            val pumpZ = baseZ - 0.28f + cycleSin * 0.11f
            drawViewmodelPart(baseX, baseY - 0.026f, pumpZ, 0.072f, 0.056f, 0.25f, kickTilt, skinYaw, rollTilt, aR, aG, aB)
            drawViewmodelPart(baseX, baseY - 0.060f, pumpZ - 0.02f, 0.040f, 0.038f, 0.09f, kickTilt + 15f, skinYaw, rollTilt, tR, tG, tB)

            // Blazing Orange-Gold Plasma Thruster Core, Rising Exhaust Sparks & Crown Reticle Blade
            GLES30.glUniform1i(uUnlitLoc, 1)
            // Central front glowing sight post + rear flame emitter
            drawViewmodelPart(baseX, baseY + 0.128f, baseZ - 0.34f, 0.008f, 0.036f, 0.012f, kickTilt, skinYaw, rollTilt, gR, gG, gB)
            drawViewmodelPart(baseX, baseY + 0.120f, baseZ - 0.02f, 0.012f, 0.016f, 0.012f, kickTilt, skinYaw, rollTilt, tR, tG, tB)
            // Side blazing thruster exhaust orb under left mecha wing (seen clearly in screenshot)
            drawViewmodelPart(baseX - 0.068f, baseY + 0.032f, baseZ - 0.09f, 0.030f, 0.050f, 0.11f, kickTilt, skinYaw, rollTilt, gR * glowPulse, gG * glowPulse, gB * glowPulse, diamondCoreMesh)
            drawViewmodelPart(baseX + 0.064f, baseY + 0.032f, baseZ - 0.09f, 0.020f, 0.038f, 0.10f, kickTilt, skinYaw, rollTilt, gR * glowPulse, gG * glowPulse, gB * glowPulse, diamondCoreMesh)
            // Thruster exhaust flame plumes drifting backward from the intake vent
            for (spark in 0 until 3) {
                val sp = ((pulseTime * 0.55f + spark * 0.33f) % 1f)
                val sz = baseZ - 0.08f + sp * 0.14f
                val ss = (1f - sp) * 0.018f
                drawViewmodelPart(baseX - 0.072f, baseY + 0.032f + sp * 0.025f, sz, ss, ss * 1.4f, ss * 2.2f, kickTilt, skinYaw, rollTilt, gR, gG, gB, diamondCoreMesh)
            }
            if (frame.muzzleFlashTimer > 0f) {
                drawViewmodelPart(baseX, baseY + 0.042f, baseZ - 0.64f, 0.26f, 0.26f, 0.08f, 35f, skinYaw, rollTilt, gR, gG, gB, diamondCoreMesh)
            }
            GLES30.glUniform1i(uUnlitLoc, 0)
        }
    }

    private fun drawLotusHalo(
        cx: Float, cy: Float, cz: Float,
        radius: Float,
        pitchTilt: Float, yawTilt: Float, rollTilt: Float,
        trimR: Float, trimG: Float, trimB: Float,
        glowR: Float, glowG: Float, glowB: Float
    ) {
        // Gold filigree outer petals (rotated 0° & 45°)
        drawViewmodelPart(cx, cy, cz, radius * 0.26f, radius * 1.95f, radius * 1.95f, pitchTilt, yawTilt, rollTilt, trimR, trimG, trimB)
        drawViewmodelPart(cx, cy, cz, radius * 0.24f, radius * 1.75f, radius * 1.75f, pitchTilt + 45f, yawTilt, rollTilt, trimR, trimG, trimB)
        // Blazing fiery lotus ember diamond core inside the medallion
        GLES30.glUniform1i(uUnlitLoc, 1)
        drawViewmodelPart(cx - 0.004f, cy, cz, radius * 0.34f, radius * 1.45f, radius * 1.45f, pitchTilt + 22f, yawTilt, rollTilt, glowR, glowG, glowB, diamondCoreMesh)
        drawViewmodelPart(cx - 0.006f, cy, cz, radius * 0.38f, radius * 0.92f, radius * 0.92f, pitchTilt, yawTilt, rollTilt, 1.0f, 0.92f, 0.55f, diamondCoreMesh)
        GLES30.glUniform1i(uUnlitLoc, 0)
    }

    private fun drawViewmodelPart(
        cx: Float, cy: Float, cz: Float,
        sx: Float, sy: Float, sz: Float,
        pitchTilt: Float,
        yawTilt: Float,
        rollTilt: Float,
        r: Float, g: Float, b: Float,
        mesh: StaticMesh = unitCubeMesh
    ) {
        Matrix.setIdentityM(modelMatrix, 0)
        Matrix.translateM(modelMatrix, 0, cx, cy, cz)
        if (yawTilt != 0f) Matrix.rotateM(modelMatrix, 0, yawTilt, 0f, 1f, 0f)
        if (rollTilt != 0f) Matrix.rotateM(modelMatrix, 0, rollTilt, 0f, 0f, 1f)
        Matrix.rotateM(modelMatrix, 0, pitchTilt, 1f, 0f, 0f)
        Matrix.scaleM(modelMatrix, 0, sx, sy, sz)
        Matrix.multiplyMM(mvpMatrix, 0, vmProjMatrix, 0, modelMatrix, 0)
        GLES30.glUniformMatrix4fv(uModelLoc, 1, false, modelMatrix, 0)
        GLES30.glUniformMatrix4fv(uMvpLoc, 1, false, mvpMatrix, 0)
        GLES30.glUniform4f(uColorLoc, r, g, b, 1f)
        drawStaticMesh(mesh)
    }

    private fun drawBoxTransform(
        cx: Float, cy: Float, cz: Float,
        sx: Float, sy: Float, sz: Float,
        yawDeg: Float, pitchDeg: Float,
        r: Float, g: Float, b: Float, a: Float,
        mesh: StaticMesh = unitCubeMesh
    ) {
        Matrix.setIdentityM(modelMatrix, 0)
        Matrix.translateM(modelMatrix, 0, cx, cy, cz)
        if (yawDeg != 0f) Matrix.rotateM(modelMatrix, 0, yawDeg, 0f, 1f, 0f)
        if (pitchDeg != 0f) Matrix.rotateM(modelMatrix, 0, pitchDeg, 1f, 0f, 0f)
        Matrix.scaleM(modelMatrix, 0, sx, sy, sz)
        Matrix.multiplyMM(mvpMatrix, 0, vpMatrix, 0, modelMatrix, 0)
        GLES30.glUniformMatrix4fv(uModelLoc, 1, false, modelMatrix, 0)
        GLES30.glUniformMatrix4fv(uMvpLoc, 1, false, mvpMatrix, 0)
        GLES30.glUniform4f(uColorLoc, r, g, b, a)
        drawStaticMesh(mesh)
    }

    private fun drawBeam(start: Vec3, end: Vec3, thickness: Float, r: Float, g: Float, b: Float, a: Float) {
        val mid = (start + end) * 0.5f
        val diff = end - start
        val len = diff.length()
        if (len < 0.05f) return
        val yaw = Math.toDegrees(kotlin.math.atan2(diff.x.toDouble(), diff.z.toDouble())).toFloat()
        val horiz = kotlin.math.sqrt(diff.x * diff.x + diff.z * diff.z).coerceAtLeast(0.001f)
        val pitch = -Math.toDegrees(kotlin.math.atan2(diff.y.toDouble(), horiz.toDouble())).toFloat()
        drawBoxTransform(mid.x, mid.y, mid.z, thickness, thickness, len, yaw, pitch, r, g, b, a)
    }

    private fun drawStaticMesh(mesh: StaticMesh) {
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

    private fun buildStaticMeshesForMap(mapDef: MapDefinition) {
        if (mapMeshes.isNotEmpty()) {
            val ids = mapMeshes.values.map { it.vboId }.toIntArray()
            GLES30.glDeleteBuffers(ids.size, ids, 0)
            mapMeshes.clear()
        }

        val grouped = HashMap<MapMaterial, ArrayList<Float>>()
        for (m in MapMaterial.entries) grouped[m] = ArrayList()

        for (box in mapDef.boxes) {
            appendBoxVertices(grouped.getValue(box.material), box)
        }
        for (ramp in mapDef.ramps) {
            appendRampVertices(grouped.getValue(ramp.material), ramp)
        }

        for ((mat, list) in grouped) {
            if (list.isEmpty()) continue
            val arr = list.toFloatArray()
            val vbo = uploadVbo(arr)
            mapMeshes[mat] = StaticMesh(vbo, arr.size / 8)
        }
        builtMapId = mapDef.id
    }

    private fun createUnitCubeMesh(): StaticMesh {
        val verts = ArrayList<Float>(36 * 8)
        appendBoxVertices(
            verts,
            MapBox(-0.5f, -0.5f, -0.5f, 0.5f, 0.5f, 0.5f, MapMaterial.CONCRETE_WALL, uvScale = 1f)
        )
        val arr = verts.toFloatArray()
        return StaticMesh(uploadVbo(arr), arr.size / 8)
    }

    private fun createDiamondCoreMesh(): StaticMesh {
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

        // Top 4 faces (CCW outward)
        tri(top, pz, px)
        tri(top, px, nz)
        tri(top, nz, nx)
        tri(top, nx, pz)
        // Bottom 4 faces
        tri(bot, px, pz)
        tri(bot, nz, px)
        tri(bot, nx, nz)
        tri(bot, pz, nx)

        val arr = out.toFloatArray()
        return StaticMesh(uploadVbo(arr), arr.size / 8)
    }

    private fun createBevelWedgeMesh(): StaticMesh {
        // Tapered angular armor shroud with verified outward CCW winding: wider back (+Z = 0.5), razor-swept front nose (-Z = -0.5)
        val out = ArrayList<Float>(36 * 8)
        val xL = -0.5f; val xR = 0.5f
        val yB = -0.5f; val yT = 0.5f
        val zF = -0.5f; val zK = 0.5f
        val fL = -0.18f; val fR = 0.18f; val fB = -0.22f; val fT = 0.25f

        pushQuad(out, fR, fB, zF, fL, fB, zF, fL, fT, zF, fR, fT, zF, 0f, 0f, -1f, 1f, 1f)     // Front tip (-Z)
        pushQuad(out, xL, yB, zK, xR, yB, zK, xR, yT, zK, xL, yT, zK, 0f, 0f, 1f, 1f, 1f)      // Back (+Z)
        pushQuad(out, fL, fB, zF, xL, yB, zK, xL, yT, zK, fL, fT, zF, -0.94f, 0f, -0.34f, 1f, 1f) // Left swept wall (-X)
        pushQuad(out, xR, yB, zK, fR, fB, zF, fR, fT, zF, xR, yT, zK, 0.94f, 0f, -0.34f, 1f, 1f)  // Right swept wall (+X)
        pushQuad(out, xL, yT, zK, xR, yT, zK, fR, fT, zF, fL, fT, zF, 0f, 0.94f, -0.32f, 1f, 1f)  // Top cowl (+Y)
        pushQuad(out, fL, fB, zF, fR, fB, zF, xR, yB, zK, xL, yB, zK, 0f, -0.94f, -0.32f, 1f, 1f) // Bottom (-Y)

        val arr = out.toFloatArray()
        return StaticMesh(uploadVbo(arr), arr.size / 8)
    }

    private fun createCylinderMesh(segments: Int): StaticMesh {
        val out = ArrayList<Float>(segments * 12 * 8)
        val step = (2.0 * Math.PI) / segments
        for (i in 0 until segments) {
            val a0 = i * step
            val a1 = (i + 1) * step
            val s0 = sin(a0).toFloat(); val c0 = cos(a0).toFloat()
            val s1 = sin(a1).toFloat(); val c1 = cos(a1).toFloat()
            val x0 = 0.5f * s0; val z0 = 0.5f * c0
            val x1 = 0.5f * s1; val z1 = 0.5f * c1
            val nx = ((s0 + s1) * 0.5f)
            val nz = ((c0 + c1) * 0.5f)
            // Side quad (CCW outward)
            pushQuad(out, x0, -0.5f, z0, x1, -0.5f, z1, x1, 0.5f, z1, x0, 0.5f, z0, nx, 0f, nz, 1f, 1f)
            // Top cap (+Y)
            pushVert(out, 0f, 0.5f, 0f, 0f, 1f, 0f, 0.5f, 0.5f)
            pushVert(out, x0, 0.5f, z0, 0f, 1f, 0f, 0f, 1f)
            pushVert(out, x1, 0.5f, z1, 0f, 1f, 0f, 1f, 1f)
            // Bottom cap (-Y)
            pushVert(out, 0f, -0.5f, 0f, 0f, -1f, 0f, 0.5f, 0.5f)
            pushVert(out, x1, -0.5f, z1, 0f, -1f, 0f, 1f, 0f)
            pushVert(out, x0, -0.5f, z0, 0f, -1f, 0f, 0f, 0f)
        }
        val arr = out.toFloatArray()
        return StaticMesh(uploadVbo(arr), arr.size / 8)
    }

    private fun createDomeMesh(segments: Int): StaticMesh {
        val out = ArrayList<Float>(segments * 18 * 8)
        val rings = listOf(-0.40f to 0.50f, 0.05f to 0.50f, 0.34f to 0.36f, 0.50f to 0.02f)
        val step = (2.0 * Math.PI) / segments
        for (r in 0 until rings.lastIndex) {
            val (yB, radB) = rings[r]
            val (yT, radT) = rings[r + 1]
            for (i in 0 until segments) {
                val a0 = i * step
                val a1 = (i + 1) * step
                val s0 = sin(a0).toFloat(); val c0 = cos(a0).toFloat()
                val s1 = sin(a1).toFloat(); val c1 = cos(a1).toFloat()
                val nx = ((s0 + s1) * 0.5f)
                val nz = ((c0 + c1) * 0.5f)
                val ny = if (r == 0) 0f else 0.55f
                pushQuad(
                    out,
                    radB * s0, yB, radB * c0,
                    radB * s1, yB, radB * c1,
                    radT * s1, yT, radT * c1,
                    radT * s0, yT, radT * c0,
                    nx, ny, nz, 1f, 1f
                )
            }
        }
        val arr = out.toFloatArray()
        return StaticMesh(uploadVbo(arr), arr.size / 8)
    }

    private fun uploadVbo(data: FloatArray): Int {
        val buf = allocateFloatBuffer(data.size)
        buf.put(data).position(0)
        val ids = IntArray(1)
        GLES30.glGenBuffers(1, ids, 0)
        GLES30.glBindBuffer(GLES30.GL_ARRAY_BUFFER, ids[0])
        GLES30.glBufferData(GLES30.GL_ARRAY_BUFFER, data.size * 4, buf, GLES30.GL_STATIC_DRAW)
        GLES30.glBindBuffer(GLES30.GL_ARRAY_BUFFER, 0)
        return ids[0]
    }

    private fun appendBoxVertices(out: ArrayList<Float>, b: MapBox) {
        val x0 = b.minX; val y0 = b.minY; val z0 = b.minZ
        val x1 = b.maxX; val y1 = b.maxY; val z1 = b.maxZ
        val s = b.uvScale
        val dx = (x1 - x0) * s
        val dy = (y1 - y0) * s
        val dz = (z1 - z0) * s

        // Front (+Z)
        pushQuad(out, x0, y0, z1, x1, y0, z1, x1, y1, z1, x0, y1, z1, 0f, 0f, 1f, dx, dy)
        // Back (-Z)
        pushQuad(out, x1, y0, z0, x0, y0, z0, x0, y1, z0, x1, y1, z0, 0f, 0f, -1f, dx, dy)
        // Left (-X)
        pushQuad(out, x0, y0, z0, x0, y0, z1, x0, y1, z1, x0, y1, z0, -1f, 0f, 0f, dz, dy)
        // Right (+X)
        pushQuad(out, x1, y0, z1, x1, y0, z0, x1, y1, z0, x1, y1, z1, 1f, 0f, 0f, dz, dy)
        // Top (+Y)
        pushQuad(out, x0, y1, z1, x1, y1, z1, x1, y1, z0, x0, y1, z0, 0f, 1f, 0f, dx, dz)
        // Bottom (-Y)
        pushQuad(out, x0, y0, z0, x1, y0, z0, x1, y0, z1, x0, y0, z1, 0f, -1f, 0f, dx, dz)
    }

    private fun appendRampVertices(out: ArrayList<Float>, r: MapRamp) {
        val x0 = r.minX; val x1 = r.maxX; val z0 = r.minZ; val z1 = r.maxZ
        val y00: Float; val y10: Float; val y11: Float; val y01: Float
        if (r.alongZ) {
            y00 = r.startY; y10 = r.startY
            y11 = r.endY; y01 = r.endY
        } else {
            y00 = r.startY; y01 = r.startY
            y10 = r.endY; y11 = r.endY
        }
        // Top sloped surface (CCW from above)
        pushQuad(out, x0, y01, z1, x1, y11, z1, x1, y10, z0, x0, y00, z0, 0f, 0.92f, 0.35f, (x1 - x0) * 0.4f, (z1 - z0) * 0.4f)
        // Underside & skirt walls
        pushQuad(out, x0, 0f, z1, x1, 0f, z1, x1, y11, z1, x0, y01, z1, 0f, 0f, 1f, 1f, 1f)
        pushQuad(out, x1, 0f, z0, x0, 0f, z0, x0, y00, z0, x1, y10, z0, 0f, 0f, -1f, 1f, 1f)
        pushQuad(out, x0, 0f, z0, x0, 0f, z1, x0, y01, z1, x0, y00, z0, -1f, 0f, 0f, 1f, 1f)
        pushQuad(out, x1, 0f, z1, x1, 0f, z0, x1, y10, z0, x1, y11, z1, 1f, 0f, 0f, 1f, 1f)
    }

    private fun pushQuad(
        out: ArrayList<Float>,
        x0: Float, y0: Float, z0: Float,
        x1: Float, y1: Float, z1: Float,
        x2: Float, y2: Float, z2: Float,
        x3: Float, y3: Float, z3: Float,
        nx: Float, ny: Float, nz: Float,
        uMax: Float, vMax: Float
    ) {
        // Triangle 1: 0, 1, 2
        pushVert(out, x0, y0, z0, nx, ny, nz, 0f, vMax)
        pushVert(out, x1, y1, z1, nx, ny, nz, uMax, vMax)
        pushVert(out, x2, y2, z2, nx, ny, nz, uMax, 0f)
        // Triangle 2: 0, 2, 3
        pushVert(out, x0, y0, z0, nx, ny, nz, 0f, vMax)
        pushVert(out, x2, y2, z2, nx, ny, nz, uMax, 0f)
        pushVert(out, x3, y3, z3, nx, ny, nz, 0f, 0f)
    }

    private fun pushVert(
        out: ArrayList<Float>,
        x: Float, y: Float, z: Float,
        nx: Float, ny: Float, nz: Float,
        u: Float, v: Float
    ) {
        out.add(x); out.add(y); out.add(z)
        out.add(nx); out.add(ny); out.add(nz)
        out.add(u); out.add(v)
    }

    private fun allocateFloatBuffer(count: Int): FloatBuffer =
        ByteBuffer.allocateDirect(count * 4).order(ByteOrder.nativeOrder()).asFloatBuffer()

    private fun buildProgram(vs: String, fs: String): Int {
        val vShader = compileShader(GLES30.GL_VERTEX_SHADER, vs)
        val fShader = compileShader(GLES30.GL_FRAGMENT_SHADER, fs)
        val prog = GLES30.glCreateProgram()
        GLES30.glAttachShader(prog, vShader)
        GLES30.glAttachShader(prog, fShader)
        GLES30.glLinkProgram(prog)
        return prog
    }

    private fun compileShader(type: Int, src: String): Int {
        val s = GLES30.glCreateShader(type)
        GLES30.glShaderSource(s, src)
        GLES30.glCompileShader(s)
        return s
    }

    companion object {
        private const val VERTEX_SHADER = """#version 300 es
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

        private const val FRAGMENT_SHADER = """#version 300 es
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
                vec3 sunDir = normalize(vec3(0.45, 0.82, 0.35));
                float sunDiff = max(dot(n, sunDir), 0.0);

                // View direction & Blinn-Phong metallic specular + Fresnel rim
                vec3 camOrigin = (uIsViewmodel == 1) ? vec3(0.0, 0.0, 0.0) : uCamPos;
                vec3 viewDir = normalize(camOrigin - vWorldPos);
                vec3 halfVec = normalize(sunDir + viewDir);
                float spec = pow(max(dot(n, halfVec), 0.0001), 32.0) * uSpecStrength;
                float rim = pow(max(1.0 - max(dot(n, viewDir), 0.0), 0.0001), 3.0) * (uSpecStrength * 0.35);

                // Hemisphere ambient (sunlit tactical sky + warm concrete bounce)
                float hemi = n.y * 0.5 + 0.5;
                vec3 ambient = mix(vec3(0.32, 0.34, 0.36), vec3(0.60, 0.68, 0.78), hemi);

                float ao = (uIsViewmodel == 1) ? 1.0 : (0.76 + 0.24 * clamp(vWorldPos.y / 3.2, 0.0, 1.0));
                vec3 lit = tex.rgb * (ambient * ao + vec3(1.04, 0.96, 0.84) * sunDiff)
                         + vec3(1.0, 0.94, 0.86) * spec
                         + vec3(0.75, 0.84, 0.98) * rim;

                // Muzzle flash point light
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

                // Subtle filmic tone-mapping
                lit = lit / (lit + vec3(0.38));
                lit *= 1.30;

                fragColor = vec4(lit, tex.a);
            }
        """
    }
}
