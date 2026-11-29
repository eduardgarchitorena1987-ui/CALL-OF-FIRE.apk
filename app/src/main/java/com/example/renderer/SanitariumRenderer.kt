package com.example.renderer

import android.content.Context
import android.opengl.GLES30
import android.opengl.GLSurfaceView
import android.opengl.Matrix
import com.example.engine.GameEngine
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
import com.example.model.OperatorTier
import com.example.model.ResolvedWeaponAppearance
import com.example.model.Stance
import com.example.model.Team
import com.example.model.Vec3
import com.example.model.WeaponCategory
import com.example.model.WeaponFinishTier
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

    private var materialTextures: Map<MapMaterial, Int> = emptyMap()
    private var weaponSkinTextures: Map<WeaponSkin, Int> = emptyMap()
    private var categoryWeaponTextures: Map<WeaponCategory, Int> = emptyMap()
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
    private lateinit var zTubeMesh: StaticMesh
    private lateinit var chamferedBoxMesh: StaticMesh
    private lateinit var curvedMagMesh: StaticMesh
    private lateinit var contouredStockMesh: StaticMesh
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
        if (program != 0) {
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
        }

        materialTextures = TextureGenerator.loadAllMaterialTextures()
        weaponSkinTextures = TextureGenerator.loadAllWeaponSkinTextures()
        categoryWeaponTextures = TextureGenerator.loadCategoryWeaponTextures()
        soldierArmorTexture = TextureGenerator.loadSoldierArmorTexture()
        whiteTexture = TextureGenerator.createWhiteTexture()

        mapMeshes.clear()
        builtMapId = null
        buildStaticMeshesForMap(TacticalMaps.get(gameEngine.captureRenderFrame().mapId))
        unitCubeMesh = createUnitCubeMesh()
        diamondCoreMesh = createDiamondCoreMesh()
        bevelWedgeMesh = createBevelWedgeMesh()
        cylinderMesh = createCylinderMesh(16)
        zTubeMesh = createZTubeMesh(16)
        chamferedBoxMesh = createChamferedBoxMesh()
        curvedMagMesh = createCurvedMagMesh()
        contouredStockMesh = createContouredStockMesh()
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
        if (program == 0 || !::unitCubeMesh.isInitialized) return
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
        val isSniperScoped = frame.localWeapon.category == WeaponCategory.SNIPER && frame.adsBlend > 0.72f
        val showLocalInWorld = frame.cameraPerspective == CameraPerspective.THIRD_PERSON && !isSniperScoped
        GLES30.glUniform1f(uSpecStrengthLoc, 0.56f)
        for (c in frame.combatants) {
            if (!c.alive) continue
            if (c.isLocalPlayer && !showLocalInWorld) continue
            val appearance = if (c.isLocalPlayer) {
                frame.localAppearance
            } else {
                settings.resolveWeaponAppearance(c.weapon)
            }
            val opTier = if (c.isLocalPlayer) frame.operatorTier else OperatorTier.MYTHIC
            drawSoldier(c, appearance, opTier)
        }

        // 3. Draw Bullet Tracers, Particles & Mythic Kill Effect Plasma Pillars
        GLES30.glUniform1i(uUnlitLoc, 1)
        GLES30.glBindTexture(GLES30.GL_TEXTURE_2D, whiteTexture)
        val (trR, trG, trB) = frame.localAppearance.glowRgb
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
            !isSniperScoped
        ) {
            GLES30.glClear(GLES30.GL_DEPTH_BUFFER_BIT)
            GLES30.glUniform1i(uUnlitLoc, 0)
            GLES30.glUniform1i(uIsViewmodelLoc, 1)
            GLES30.glUniform1f(uSpecStrengthLoc, 1.22f)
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

    private fun resolveWeaponTexId(appearance: ResolvedWeaponAppearance): Int {
        val weapon = appearance.weapon
        if (appearance.tier == WeaponFinishTier.MYTHIC) {
            if (weapon == WeaponType.DL_Q33) {
                return weaponSkinTextures[gameEngine.settings.sniperSkin] ?: categoryWeaponTextures[weapon.category] ?: whiteTexture
            }
            if (weapon == WeaponType.KRM_262) {
                return weaponSkinTextures[gameEngine.settings.shotgunSkin] ?: categoryWeaponTextures[weapon.category] ?: whiteTexture
            }
        }
        return categoryWeaponTextures[weapon.category] ?: whiteTexture
    }

    private fun drawSoldier(c: CombatantSnapshot, appearance: ResolvedWeaponAppearance, opTier: OperatorTier) {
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
            drawBoxTransform(
                c.x + sx + fx * swing * 1.15f, c.y + 0.09f * heightScale, c.z + sz + fz * swing * 1.15f,
                0.15f, 0.18f * heightScale, 0.25f, c.yawDeg, 0f,
                0.11f, 0.11f, 0.13f, 1f
            )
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
        drawBoxTransform(
            c.x + fx * 0.04f, torsoY + 0.05f * heightScale, c.z + fz * 0.04f,
            0.44f, 0.40f * heightScale, 0.32f, c.yawDeg, leanPitch,
            vestR * 1.25f, vestG * 1.25f, vestB * 1.25f, 1f,
            bevelWedgeMesh
        )

        // Emissive Operator Mythic Chest Core + Team IFF Strip
        GLES30.glBindTexture(GLES30.GL_TEXTURE_2D, whiteTexture)
        GLES30.glUniform1i(uUnlitLoc, 1)
        if (isMythicOp) {
            drawBoxTransform(
                c.x + fx * 0.165f, torsoY + 0.10f * heightScale, c.z + fz * 0.165f,
                0.13f, 0.15f * heightScale, 0.055f, c.yawDeg, leanPitch,
                glR, glG, glB, 0.96f,
                diamondCoreMesh
            )
        }
        drawBoxTransform(
            c.x + fx * 0.155f, torsoY - 0.04f * heightScale, c.z + fz * 0.155f,
            0.30f, 0.055f * heightScale, 0.045f, c.yawDeg, leanPitch,
            teamR, teamG, teamB, 1f
        )
        GLES30.glUniform1i(uUnlitLoc, 0)

        // Rear Tactical Spine Pack / Hooded Cloak Fin
        drawBoxTransform(
            c.x - fx * 0.17f, torsoY + 0.04f * heightScale, c.z - fz * 0.17f,
            0.30f, 0.38f * heightScale, 0.14f, c.yawDeg, leanPitch,
            vestR, vestG, vestB, 1f
        )
        if (isMythicOp && op.helmetStyle == 4) {
            // Swept Hooded Recon Cape behind shoulders/back
            drawBoxTransform(
                c.x - fx * 0.22f, torsoY - 0.08f * heightScale, c.z - fz * 0.22f,
                0.52f, 0.88f * heightScale, 0.06f, c.yawDeg, leanPitch + 10f,
                armR * 0.85f, armG * 0.85f, armB * 0.85f, 1f,
                bevelWedgeMesh
            )
        }
        drawBoxTransform(
            c.x - fx * 0.18f - rx * 0.12f, torsoY + 0.34f * heightScale, c.z - fz * 0.18f - rz * 0.12f,
            0.020f, 0.36f * heightScale, 0.020f, c.yawDeg, 0f,
            accR, accG, accB, 1f,
            cylinderMesh
        )

        // Articulated Shoulders, Arms & Mythic Pauldron Armor Fins
        val armPitch = -c.pitchDeg * 0.55f
        for (side in listOf(-1f, 1f)) {
            val shX = c.x + rx * 0.27f * side
            val shZ = c.z + rz * 0.27f * side
            val shY = torsoY + 0.21f * heightScale
            drawBoxTransform(shX, shY, shZ, 0.17f, 0.17f, 0.19f, c.yawDeg, 0f, vestR * 1.25f, vestG * 1.25f, vestB * 1.25f, 1f, domeMesh)
            if (isMythicOp && op.helmetStyle >= 1) {
                drawBoxTransform(
                    shX + rx * 0.05f * side, shY + 0.09f * heightScale, shZ + rz * 0.05f * side,
                    0.07f, 0.16f * heightScale, 0.14f, c.yawDeg, -18f,
                    accR, accG, accB, 1f,
                    bevelWedgeMesh
                )
            }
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
        drawBoxTransform(c.x, headY - 0.03f, c.z, 0.24f, 0.22f, 0.26f, c.yawDeg, c.pitchDeg * 0.3f, vestR * 0.85f, vestG * 0.85f, vestB * 0.85f, 1f, cylinderMesh)
        drawBoxTransform(c.x, headY + 0.04f, c.z, 0.32f, 0.28f, 0.34f, c.yawDeg, c.pitchDeg * 0.3f, vestR * 1.1f, vestG * 1.1f, vestB * 1.1f, 1f, domeMesh)

        if (isMythicOp) {
            when (op.helmetStyle) {
                1 -> {
                    // Valkyrie Winged Crown Fins (Siren, Sophia, Mara, Artery, Urban Tracker, Manta Ray)
                    drawBoxTransform(c.x - rx * 0.15f, headY + 0.13f, c.z - rz * 0.15f, 0.06f, 0.20f, 0.14f, c.yawDeg - 18f, -18f, accR, accG, accB, 1f, bevelWedgeMesh)
                    drawBoxTransform(c.x + rx * 0.15f, headY + 0.13f, c.z + rz * 0.15f, 0.06f, 0.20f, 0.14f, c.yawDeg + 18f, -18f, accR, accG, accB, 1f, bevelWedgeMesh)
                }
                2 -> {
                    // Mythic Spiked Crown / Oni Horns (Lazarus, Templar, Ronin, Mace, Seraph, Gunzo)
                    drawBoxTransform(c.x - rx * 0.11f, headY + 0.17f, c.z - rz * 0.11f, 0.045f, 0.24f, 0.045f, c.yawDeg, -14f, accR, accG, accB, 1f, diamondCoreMesh)
                    drawBoxTransform(c.x + rx * 0.11f, headY + 0.17f, c.z + rz * 0.11f, 0.045f, 0.24f, 0.045f, c.yawDeg, -14f, accR, accG, accB, 1f, diamondCoreMesh)
                    drawBoxTransform(c.x, headY + 0.19f, c.z, 0.055f, 0.20f, 0.055f, c.yawDeg, -10f, glR, glG, glB, 1f, diamondCoreMesh)
                }
                3 -> {
                    // Cyber Blade Crest (Spectre, Alias, Reaper)
                    drawBoxTransform(c.x, headY + 0.16f, c.z - fz * 0.02f, 0.045f, 0.18f, 0.32f, c.yawDeg, -10f, accR, accG, accB, 1f, bevelWedgeMesh)
                }
                4 -> {
                    // Hooded Recon Cowl & Crown Crest (Nikto, Phantom, Krueger, Dark Shepherd)
                    drawBoxTransform(c.x, headY + 0.08f, c.z - fz * 0.03f, 0.38f, 0.34f, 0.40f, c.yawDeg, c.pitchDeg * 0.3f, armR * 0.9f, armG * 0.9f, armB * 0.9f, 1f, bevelWedgeMesh)
                    drawBoxTransform(c.x, headY + 0.21f, c.z, 0.05f, 0.16f, 0.05f, c.yawDeg, -12f, glR, glG, glB, 1f, diamondCoreMesh)
                }
                else -> {
                    // Tactical NVG Shroud Mount (Ghost, Soap, Price, Gaz, Spec Ops 1)
                    drawBoxTransform(
                        c.x + fx * 0.15f, headY + 0.11f, c.z + fz * 0.15f,
                        0.09f, 0.07f, 0.07f, c.yawDeg, c.pitchDeg * 0.3f,
                        accR * 0.6f, accG * 0.6f, accB * 0.6f, 1f
                    )
                }
            }
        }

        // Signature Glowing Operator Visor
        GLES30.glUniform1i(uUnlitLoc, 1)
        val visorHeight = if (op.helmetStyle == 1) 0.11f else 0.068f
        drawBoxTransform(
            c.x + fx * 0.145f, headY + 0.02f, c.z + fz * 0.145f,
            0.22f, visorHeight, 0.055f, c.yawDeg, c.pitchDeg * 0.3f,
            glR, glG, glB, 0.98f
        )
        GLES30.glUniform1i(uUnlitLoc, 0)

        // Detailed 3rd-Person Realistic Weapon Held by Operator (proper Z-aligned barrels, stocks, optics, mags)
        val (bR, bG, bB) = appearance.baseRgb
        val (aR, aG, aB) = appearance.accentRgb
        val (tR, tG, tB) = appearance.trimRgb
        val (gR, gG, gB) = appearance.glowRgb
        val gunPitch = -c.pitchDeg * 0.55f
        val gunX = c.x + fx * 0.44f - rx * 0.16f
        val gunY = torsoY + 0.14f * heightScale
        val gunZ = c.z + fz * 0.44f - rz * 0.16f

        GLES30.glBindTexture(GLES30.GL_TEXTURE_2D, resolveWeaponTexId(appearance))
        when (c.weapon.category) {
            WeaponCategory.SNIPER -> {
                // Contoured stock + long-action receiver + fluted barrel + 8x scope + bipod
                drawBoxTransform(gunX - fx * 0.24f, gunY - 0.01f, gunZ - fz * 0.24f, 0.052f, 0.088f, 0.24f, c.yawDeg, gunPitch, aR, aG, aB, 1f, contouredStockMesh)
                drawBoxTransform(gunX, gunY, gunZ, 0.068f, 0.086f, 0.48f, c.yawDeg, gunPitch, bR, bG, bB, 1f, chamferedBoxMesh)
                GLES30.glBindTexture(GLES30.GL_TEXTURE_2D, whiteTexture)
                drawBoxTransform(gunX + fx * 0.48f, gunY + 0.02f, gunZ + fz * 0.48f, 0.028f, 0.028f, 0.54f, c.yawDeg, gunPitch, 0.16f, 0.17f, 0.20f, 1f, zTubeMesh)
                drawBoxTransform(gunX + fx * 0.74f, gunY + 0.02f, gunZ + fz * 0.74f, 0.044f, 0.040f, 0.08f, c.yawDeg, gunPitch, tR, tG, tB, 1f, chamferedBoxMesh)
                drawBoxTransform(gunX + fx * 0.02f, gunY + 0.09f, gunZ + fz * 0.02f, 0.046f, 0.046f, 0.26f, c.yawDeg, gunPitch, 0.12f, 0.13f, 0.15f, 1f, zTubeMesh)
                drawBoxTransform(gunX + fx * 0.04f, gunY - 0.09f, gunZ + fz * 0.04f, 0.040f, 0.09f, 0.08f, c.yawDeg, gunPitch + 8f, aR, aG, aB, 1f, chamferedBoxMesh)
            }
            WeaponCategory.SHOTGUN -> {
                // Combat stock + steel receiver + round barrel + underbarrel tube + pump forend
                drawBoxTransform(gunX - fx * 0.22f, gunY - 0.015f, gunZ - fz * 0.22f, 0.056f, 0.092f, 0.22f, c.yawDeg, gunPitch, aR, aG, aB, 1f, contouredStockMesh)
                drawBoxTransform(gunX, gunY, gunZ, 0.074f, 0.094f, 0.38f, c.yawDeg, gunPitch, bR, bG, bB, 1f, chamferedBoxMesh)
                GLES30.glBindTexture(GLES30.GL_TEXTURE_2D, whiteTexture)
                drawBoxTransform(gunX + fx * 0.34f, gunY + 0.024f, gunZ + fz * 0.34f, 0.036f, 0.036f, 0.42f, c.yawDeg, gunPitch, 0.16f, 0.18f, 0.21f, 1f, zTubeMesh)
                drawBoxTransform(gunX + fx * 0.30f, gunY - 0.016f, gunZ + fz * 0.30f, 0.030f, 0.030f, 0.36f, c.yawDeg, gunPitch, tR * 0.7f, tG * 0.7f, tB * 0.7f, 1f, zTubeMesh)
                drawBoxTransform(gunX + fx * 0.26f, gunY - 0.024f, gunZ + fz * 0.26f, 0.064f, 0.052f, 0.20f, c.yawDeg, gunPitch, aR, aG, aB, 1f, chamferedBoxMesh)
            }
            WeaponCategory.AR -> {
                // Collapsible stock + forged receiver + handguard + round barrel/suppressor + curved mag + reflex
                drawBoxTransform(gunX - fx * 0.22f, gunY - 0.01f, gunZ - fz * 0.22f, 0.048f, 0.084f, 0.20f, c.yawDeg, gunPitch, aR, aG, aB, 1f, contouredStockMesh)
                drawBoxTransform(gunX, gunY, gunZ, 0.066f, 0.084f, 0.42f, c.yawDeg, gunPitch, bR, bG, bB, 1f, chamferedBoxMesh)
                GLES30.glBindTexture(GLES30.GL_TEXTURE_2D, whiteTexture)
                drawBoxTransform(gunX + fx * 0.34f, gunY + 0.016f, gunZ + fz * 0.34f, 0.026f, 0.026f, 0.34f, c.yawDeg, gunPitch, 0.16f, 0.18f, 0.20f, 1f, zTubeMesh)
                drawBoxTransform(gunX + fx * 0.49f, gunY + 0.016f, gunZ + fz * 0.49f, 0.038f, 0.038f, 0.10f, c.yawDeg, gunPitch, tR * 0.75f, tG * 0.75f, tB * 0.75f, 1f, zTubeMesh)
                drawBoxTransform(gunX + fx * 0.06f, gunY - 0.11f, gunZ + fz * 0.06f, 0.038f, 0.16f, 0.072f, c.yawDeg, gunPitch, aR, aG, aB, 1f, curvedMagMesh)
                drawBoxTransform(gunX, gunY + 0.072f, gunZ, 0.042f, 0.042f, 0.085f, c.yawDeg, gunPitch, 0.14f, 0.15f, 0.18f, 1f, chamferedBoxMesh)
            }
            WeaponCategory.LMG -> {
                // Heavy stock + stamped LMG receiver + perforated barrel shroud + box/drum mag
                drawBoxTransform(gunX - fx * 0.24f, gunY - 0.01f, gunZ - fz * 0.24f, 0.058f, 0.096f, 0.22f, c.yawDeg, gunPitch, aR, aG, aB, 1f, contouredStockMesh)
                drawBoxTransform(gunX, gunY, gunZ, 0.094f, 0.108f, 0.48f, c.yawDeg, gunPitch, bR, bG, bB, 1f, chamferedBoxMesh)
                GLES30.glBindTexture(GLES30.GL_TEXTURE_2D, whiteTexture)
                drawBoxTransform(gunX + fx * 0.38f, gunY + 0.020f, gunZ + fz * 0.38f, 0.062f, 0.062f, 0.32f, c.yawDeg, gunPitch, aR, aG, aB, 1f, zTubeMesh)
                drawBoxTransform(gunX + fx * 0.56f, gunY + 0.020f, gunZ + fz * 0.56f, 0.034f, 0.034f, 0.26f, c.yawDeg, gunPitch, 0.17f, 0.18f, 0.21f, 1f, zTubeMesh)
                drawBoxTransform(gunX + fx * 0.05f, gunY - 0.10f, gunZ + fz * 0.05f, 0.13f, 0.11f, 0.14f, c.yawDeg, gunPitch, aR, aG, aB, 1f, chamferedBoxMesh)
            }
            WeaponCategory.MARKSMAN -> {
                // Classic/tactical marksman stock + long slim receiver + fluted barrel + scout scope
                drawBoxTransform(gunX - fx * 0.22f, gunY - 0.018f, gunZ - fz * 0.22f, 0.048f, 0.082f, 0.24f, c.yawDeg, gunPitch, bR, bG, bB, 1f, contouredStockMesh)
                drawBoxTransform(gunX, gunY, gunZ, 0.062f, 0.080f, 0.48f, c.yawDeg, gunPitch, bR, bG, bB, 1f, chamferedBoxMesh)
                GLES30.glBindTexture(GLES30.GL_TEXTURE_2D, whiteTexture)
                drawBoxTransform(gunX + fx * 0.44f, gunY + 0.018f, gunZ + fz * 0.44f, 0.024f, 0.024f, 0.48f, c.yawDeg, gunPitch, 0.18f, 0.19f, 0.22f, 1f, zTubeMesh)
                drawBoxTransform(gunX + fx * 0.02f, gunY + 0.075f, gunZ + fz * 0.02f, 0.040f, 0.040f, 0.18f, c.yawDeg, gunPitch, 0.14f, 0.15f, 0.17f, 1f, zTubeMesh)
            }
        }
        if (appearance.hasMythicCore) {
            GLES30.glUniform1i(uUnlitLoc, 1)
            // Subtle integrated barrel/receiver glow strip (no floating diamonds)
            drawBoxTransform(gunX + fx * 0.14f, gunY + 0.015f, gunZ + fz * 0.14f, 0.072f, 0.014f, 0.18f, c.yawDeg, gunPitch, gR, gG, gB, 0.90f)
            GLES30.glUniform1i(uUnlitLoc, 0)
        }

        // Muzzle flash star on shot
        if (c.muzzleFlashTimer > 0f) {
            GLES30.glUniform1i(uUnlitLoc, 1)
            val mDist = when (c.weapon.category) {
                WeaponCategory.SNIPER, WeaponCategory.MARKSMAN -> 0.84f
                WeaponCategory.LMG -> 0.74f
                else -> 0.56f
            }
            drawBoxTransform(
                gunX + fx * mDist, gunY + 0.02f, gunZ + fz * mDist,
                0.28f, 0.28f, 0.28f, c.yawDeg + 45f, 20f,
                1.0f, 0.72f, 0.24f, 0.94f,
                diamondCoreMesh
            )
            GLES30.glUniform1i(uUnlitLoc, 0)
        }
    }

    private fun drawFirstPersonViewmodel(frame: GameEngine.RenderFrame) {
        val bobX = cos(frame.walkPhase) * 0.012f * (1f - frame.adsBlend * 0.88f)
        val bobY = sin(frame.walkPhase * 2f) * 0.010f * (1f - frame.adsBlend * 0.88f)
        val kickBack = frame.viewmodelKick * 0.095f
        val kickTilt = frame.viewmodelKick * 8.5f
        val reloadDrop = if (frame.isReloading) -0.17f else 0f

        val insp = frame.inspectProgress
        val skinYaw = (8.5f * (1f - frame.adsBlend)) + insp * 42f
        val rollTilt = insp * -16f
        val baseX = (0.21f * (1f - frame.adsBlend)) - insp * 0.15f + bobX
        val baseY = (-0.195f + 0.062f * frame.adsBlend) + insp * 0.05f + bobY + reloadDrop
        val baseZ = -0.44f + insp * 0.05f + kickBack
        val glowPulse = 0.78f + 0.22f * sin(pulseTime)

        val appearance = frame.localAppearance
        val (rawBR, rawBG, rawBB) = appearance.baseRgb
        val bR = (rawBR * 1.04f + 0.04f).coerceIn(0.08f, 0.95f)
        val bG = (rawBG * 1.04f + 0.04f).coerceIn(0.08f, 0.95f)
        val bB = (rawBB * 1.04f + 0.04f).coerceIn(0.08f, 0.95f)
        val (aR, aG, aB) = appearance.accentRgb
        val (tR, tG, tB) = appearance.trimRgb
        val (gR, gG, gB) = appearance.glowRgb
        val mythic = appearance.hasMythicCore
        val skinTex = resolveWeaponTexId(appearance)

        val steelR = 0.17f; val steelG = 0.18f; val steelB = 0.21f
        val polymerR = 0.10f; val polymerG = 0.11f; val polymerB = 0.13f

        val cycleSin = if (frame.boltPumpProgress in 0.08f..0.78f) {
            sin(((frame.boltPumpProgress - 0.08f) / 0.70f) * kotlin.math.PI).toFloat()
        } else 0f
        val boltKickZ = (frame.viewmodelKick * 0.055f) + (cycleSin * 0.075f)

        // Realistic Operator Gloved Trigger Hand & Tactical Forearms (cylindrical sleeves + matte gloves)
        GLES30.glUniform1f(uSpecStrengthLoc, 0.38f)
        GLES30.glBindTexture(GLES30.GL_TEXTURE_2D, soldierArmorTexture)
        // Right forearm sleeve & armored wrist cuff
        drawViewmodelPart(baseX + 0.088f, baseY - 0.155f, baseZ + 0.28f, 0.078f, 0.082f, 0.30f, kickTilt - 10f, skinYaw - 12f, rollTilt, 0.24f, 0.26f, 0.28f, zTubeMesh)
        GLES30.glBindTexture(GLES30.GL_TEXTURE_2D, whiteTexture)
        drawViewmodelPart(baseX + 0.036f, baseY - 0.105f, baseZ + 0.145f, 0.068f, 0.070f, 0.036f, kickTilt - 16f, skinYaw - 6f, rollTilt, 0.14f, 0.15f, 0.18f, zTubeMesh)
        // Right gloved hand wrapping pistol grip + thumb saddle + trigger finger
        drawViewmodelPart(baseX + 0.012f, baseY - 0.076f, baseZ + 0.086f, 0.060f, 0.068f, 0.095f, kickTilt - 18f, skinYaw, rollTilt, 0.13f, 0.14f, 0.16f, chamferedBoxMesh)
        drawViewmodelPart(baseX - 0.018f, baseY - 0.044f, baseZ + 0.055f, 0.020f, 0.020f, 0.055f, kickTilt - 6f, skinYaw + 8f, rollTilt, 0.15f, 0.16f, 0.18f, zTubeMesh)

        // Left Support Hand & Tactical Forearm gripping handguard / pump
        val leftHandZ = if (frame.localWeapon.category == WeaponCategory.SHOTGUN) baseZ - 0.26f + cycleSin * 0.10f else baseZ - 0.26f
        GLES30.glBindTexture(GLES30.GL_TEXTURE_2D, soldierArmorTexture)
        drawViewmodelPart(baseX - 0.145f, baseY - 0.135f, leftHandZ + 0.21f, 0.076f, 0.080f, 0.32f, kickTilt + 14f, skinYaw + 24f, rollTilt, 0.24f, 0.26f, 0.28f, zTubeMesh)
        GLES30.glBindTexture(GLES30.GL_TEXTURE_2D, whiteTexture)
        drawViewmodelPart(baseX - 0.068f, baseY - 0.078f, leftHandZ + 0.065f, 0.064f, 0.064f, 0.034f, kickTilt + 12f, skinYaw + 18f, rollTilt, 0.14f, 0.15f, 0.18f, zTubeMesh)
        drawViewmodelPart(baseX - 0.022f, baseY - 0.046f, leftHandZ, 0.058f, 0.056f, 0.096f, kickTilt + 10f, skinYaw + 14f, rollTilt, 0.13f, 0.14f, 0.16f, chamferedBoxMesh)

        // Switch specular back to machined metal for weapon parts
        GLES30.glUniform1f(uSpecStrengthLoc, 1.38f)

        when (frame.localWeapon.category) {
            WeaponCategory.SNIPER -> {
                // === PRECISION BOLT-ACTION SNIPER RIFLE ===
                // Contoured buttstock + cheek rest + rubber buttpad
                GLES30.glBindTexture(GLES30.GL_TEXTURE_2D, whiteTexture)
                drawViewmodelPart(baseX, baseY - 0.010f, baseZ + 0.20f, 0.048f, 0.082f, 0.21f, kickTilt, skinYaw, rollTilt, polymerR, polymerG, polymerB, contouredStockMesh)
                drawViewmodelPart(baseX, baseY + 0.030f, baseZ + 0.20f, 0.046f, 0.024f, 0.13f, kickTilt, skinYaw, rollTilt, bR, bG, bB, chamferedBoxMesh)

                // Long-action machined chassis receiver + lower magwell + forend
                GLES30.glBindTexture(GLES30.GL_TEXTURE_2D, skinTex)
                drawViewmodelPart(baseX, baseY + 0.012f, baseZ - 0.08f, 0.064f, 0.078f, 0.42f, kickTilt, skinYaw, rollTilt, bR, bG, bB, chamferedBoxMesh)
                drawViewmodelPart(baseX, baseY + 0.016f, baseZ - 0.34f, 0.054f, 0.060f, 0.26f, kickTilt, skinYaw, rollTilt, bR * 0.92f, bG * 0.92f, bB * 0.92f, chamferedBoxMesh)

                GLES30.glBindTexture(GLES30.GL_TEXTURE_2D, whiteTexture)
                // Ergonomic pistol grip + trigger guard + curved trigger
                drawViewmodelPart(baseX, baseY - 0.072f, baseZ + 0.085f, 0.036f, 0.095f, 0.048f, kickTilt - 20f, skinYaw, rollTilt, polymerR, polymerG, polymerB, chamferedBoxMesh)
                drawViewmodelPart(baseX, baseY - 0.046f, baseZ + 0.025f, 0.014f, 0.008f, 0.058f, kickTilt, skinYaw, rollTilt, steelR, steelG, steelB)
                drawViewmodelPart(baseX, baseY - 0.034f, baseZ + 0.035f, 0.006f, 0.022f, 0.008f, kickTilt - 18f, skinYaw, rollTilt, tR, tG, tB)

                // Detachable steel sniper box magazine
                val magDrop = if (frame.isReloading) -0.09f else 0f
                drawViewmodelPart(baseX, baseY - 0.074f + magDrop, baseZ - 0.09f, 0.034f, 0.092f, 0.086f, kickTilt + 6f, skinYaw, rollTilt, steelR, steelG, steelB, chamferedBoxMesh)
                drawViewmodelPart(baseX, baseY - 0.118f + magDrop, baseZ - 0.092f, 0.038f, 0.016f, 0.092f, kickTilt + 6f, skinYaw, rollTilt, aR, aG, aB, chamferedBoxMesh)

                // Folding tactical bipod tucked cleanly under forend
                drawViewmodelPart(baseX - 0.036f, baseY - 0.030f, baseZ - 0.38f, 0.016f, 0.016f, 0.18f, kickTilt + 12f, skinYaw, rollTilt, steelR, steelG, steelB, zTubeMesh)
                drawViewmodelPart(baseX + 0.036f, baseY - 0.030f, baseZ - 0.38f, 0.016f, 0.016f, 0.18f, kickTilt + 12f, skinYaw, rollTilt, steelR, steelG, steelB, zTubeMesh)

                // Animated Steel Bolt Handle + Bolt Knob (lifts & cycles back after shot)
                drawViewmodelPart(baseX - 0.038f, baseY + 0.030f + cycleSin * 0.018f, baseZ + 0.015f + boltKickZ, 0.034f, 0.012f, 0.014f, kickTilt, skinYaw, rollTilt, steelR * 1.4f, steelG * 1.4f, steelB * 1.4f, chamferedBoxMesh)
                drawViewmodelPart(baseX - 0.056f, baseY + 0.024f + cycleSin * 0.018f, baseZ + 0.018f + boltKickZ, 0.020f, 0.020f, 0.020f, kickTilt, skinYaw, rollTilt, tR, tG, tB, domeMesh)

                // True Cylindrical Fluted Heavy Match Barrel + Tank Muzzle Brake
                drawViewmodelPart(baseX, baseY + 0.022f, baseZ - 0.64f, 0.026f, 0.026f, 0.56f, kickTilt, skinYaw, rollTilt, steelR, steelG, steelB, zTubeMesh)
                drawViewmodelPart(baseX, baseY + 0.022f, baseZ - 0.92f, 0.046f, 0.038f, 0.088f, kickTilt, skinYaw, rollTilt, steelR * 1.2f, steelG * 1.2f, steelB * 1.2f, chamferedBoxMesh)
                // Baffle slots & muzzle bore
                drawViewmodelPart(baseX, baseY + 0.022f, baseZ - 0.965f, 0.018f, 0.018f, 0.008f, kickTilt, skinYaw, rollTilt, 0.02f, 0.02f, 0.03f, zTubeMesh)

                // Top Picatinny Rail + Twin CNC Scope Rings + 8x Precision Scope + Turrets + Coated Lenses
                drawViewmodelPart(baseX, baseY + 0.056f, baseZ - 0.08f, 0.030f, 0.012f, 0.30f, kickTilt, skinYaw, rollTilt, steelR, steelG, steelB, chamferedBoxMesh)
                drawViewmodelPart(baseX, baseY + 0.072f, baseZ - 0.10f, 0.046f, 0.048f, 0.022f, kickTilt, skinYaw, rollTilt, aR * 0.8f, aG * 0.8f, aB * 0.8f, zTubeMesh)
                drawViewmodelPart(baseX, baseY + 0.072f, baseZ + 0.02f, 0.046f, 0.048f, 0.022f, kickTilt, skinYaw, rollTilt, aR * 0.8f, aG * 0.8f, aB * 0.8f, zTubeMesh)
                // Main 34mm scope tube, flared front objective bell, rear ocular bell, turrets
                drawViewmodelPart(baseX, baseY + 0.098f, baseZ - 0.04f, 0.042f, 0.042f, 0.25f, kickTilt, skinYaw, rollTilt, 0.11f, 0.12f, 0.14f, zTubeMesh)
                drawViewmodelPart(baseX, baseY + 0.098f, baseZ - 0.18f, 0.058f, 0.058f, 0.068f, kickTilt, skinYaw, rollTilt, 0.12f, 0.13f, 0.15f, zTubeMesh)
                drawViewmodelPart(baseX, baseY + 0.098f, baseZ + 0.09f, 0.050f, 0.050f, 0.052f, kickTilt, skinYaw, rollTilt, 0.12f, 0.13f, 0.15f, zTubeMesh)
                drawViewmodelPart(baseX, baseY + 0.124f, baseZ - 0.04f, 0.022f, 0.018f, 0.022f, kickTilt, skinYaw, rollTilt, tR * 0.85f, tG * 0.85f, tB * 0.85f, cylinderMesh)
                drawViewmodelPart(baseX - 0.026f, baseY + 0.098f, baseZ - 0.04f, 0.016f, 0.020f, 0.020f, kickTilt, skinYaw, rollTilt + 90f, tR * 0.85f, tG * 0.85f, tB * 0.85f, cylinderMesh)
                // Dark coated ocular glass lens
                drawViewmodelPart(baseX, baseY + 0.098f, baseZ + 0.118f, 0.040f, 0.040f, 0.006f, kickTilt, skinYaw, rollTilt, 0.05f, 0.10f, 0.18f, zTubeMesh)

                if (mythic) {
                    GLES30.glUniform1i(uUnlitLoc, 1)
                    // Integrated Mythic cooling-vent glow strip along chassis + subtle optic ring trim
                    drawViewmodelPart(baseX - 0.033f, baseY + 0.016f, baseZ - 0.24f, 0.004f, 0.010f, 0.22f, kickTilt, skinYaw, rollTilt, gR * glowPulse, gG * glowPulse, gB * glowPulse)
                    drawViewmodelPart(baseX, baseY + 0.098f, baseZ - 0.146f, 0.060f, 0.060f, 0.007f, kickTilt, skinYaw, rollTilt, gR * 0.85f, gG * 0.85f, gB * 0.85f, zTubeMesh)
                    GLES30.glUniform1i(uUnlitLoc, 0)
                }
                if (frame.muzzleFlashTimer > 0f) {
                    GLES30.glUniform1i(uUnlitLoc, 1)
                    drawViewmodelPart(baseX, baseY + 0.022f, baseZ - 1.02f, 0.22f, 0.22f, 0.08f, 45f, skinYaw, rollTilt, 1.0f, 0.78f, 0.30f, diamondCoreMesh)
                    GLES30.glUniform1i(uUnlitLoc, 0)
                }
            }

            WeaponCategory.SHOTGUN -> {
                // === TACTICAL COMBAT SHOTGUN ===
                GLES30.glBindTexture(GLES30.GL_TEXTURE_2D, whiteTexture)
                // Contoured tactical stock + pistol grip + trigger guard
                drawViewmodelPart(baseX, baseY - 0.014f, baseZ + 0.20f, 0.050f, 0.086f, 0.20f, kickTilt + 4f, skinYaw, rollTilt, polymerR, polymerG, polymerB, contouredStockMesh)
                drawViewmodelPart(baseX, baseY - 0.076f, baseZ + 0.088f, 0.038f, 0.092f, 0.048f, kickTilt - 22f, skinYaw, rollTilt, polymerR, polymerG, polymerB, chamferedBoxMesh)
                drawViewmodelPart(baseX, baseY - 0.046f, baseZ + 0.028f, 0.014f, 0.008f, 0.056f, kickTilt, skinYaw, rollTilt, steelR, steelG, steelB)

                // Forged shotgun receiver
                GLES30.glBindTexture(GLES30.GL_TEXTURE_2D, skinTex)
                drawViewmodelPart(baseX, baseY + 0.010f, baseZ - 0.05f, 0.068f, 0.086f, 0.34f, kickTilt, skinYaw, rollTilt, bR, bG, bB, chamferedBoxMesh)

                GLES30.glBindTexture(GLES30.GL_TEXTURE_2D, whiteTexture)
                // Steel Bolt Carrier inside ejection port (cycles with pump)
                drawViewmodelPart(baseX - 0.032f, baseY + 0.018f, baseZ - 0.04f + boltKickZ, 0.010f, 0.022f, 0.085f, kickTilt, skinYaw, rollTilt, 0.52f, 0.54f, 0.58f)

                // Cylindrical Combat Barrel + Underbarrel Magazine Tube + Barrel Clamp
                drawViewmodelPart(baseX, baseY + 0.032f, baseZ - 0.38f, 0.032f, 0.032f, 0.44f, kickTilt, skinYaw, rollTilt, steelR, steelG, steelB, zTubeMesh)
                drawViewmodelPart(baseX, baseY - 0.006f, baseZ - 0.35f, 0.028f, 0.028f, 0.38f, kickTilt, skinYaw, rollTilt, steelR * 1.15f, steelG * 1.15f, steelB * 1.15f, zTubeMesh)
                drawViewmodelPart(baseX, baseY + 0.013f, baseZ - 0.50f, 0.038f, 0.066f, 0.028f, kickTilt, skinYaw, rollTilt, aR * 0.85f, aG * 0.85f, aB * 0.85f, chamferedBoxMesh)
                // Breacher / Choke muzzle cap & bore hole
                drawViewmodelPart(baseX, baseY + 0.032f, baseZ - 0.59f, 0.040f, 0.040f, 0.055f, kickTilt, skinYaw, rollTilt, tR * 0.75f, tG * 0.75f, tB * 0.75f, zTubeMesh)
                drawViewmodelPart(baseX, baseY + 0.032f, baseZ - 0.618f, 0.022f, 0.022f, 0.008f, kickTilt, skinYaw, rollTilt, 0.02f, 0.02f, 0.03f, zTubeMesh)

                // Ribbed Pump-Action Forend (slides back on cycleSin)
                val pumpZ = baseZ - 0.27f + cycleSin * 0.10f
                drawViewmodelPart(baseX, baseY - 0.012f, pumpZ, 0.058f, 0.052f, 0.21f, kickTilt, skinYaw, rollTilt, polymerR * 1.3f, polymerG * 1.3f, polymerB * 1.3f, chamferedBoxMesh)
                for (rib in 0 until 5) {
                    drawViewmodelPart(baseX, baseY - 0.012f, pumpZ - 0.06f + rib * 0.030f, 0.062f, 0.054f, 0.010f, kickTilt, skinYaw, rollTilt, aR * 0.8f, aG * 0.8f, aB * 0.8f, chamferedBoxMesh)
                }

                // JAK-12 drum mag if JAK12
                if (frame.localWeapon == WeaponType.JAK12) {
                    val magDrop = if (frame.isReloading) -0.08f else 0f
                    drawViewmodelPart(baseX, baseY - 0.09f + magDrop, baseZ - 0.08f, 0.125f, 0.125f, 0.075f, kickTilt, skinYaw, rollTilt, polymerR * 1.2f, polymerG * 1.2f, polymerB * 1.2f, zTubeMesh)
                }

                // Top Picatinny Rail + Compact Reflex Sight + Front Iron Sight Post
                drawViewmodelPart(baseX, baseY + 0.056f, baseZ - 0.05f, 0.030f, 0.010f, 0.24f, kickTilt, skinYaw, rollTilt, steelR, steelG, steelB, chamferedBoxMesh)
                drawViewmodelPart(baseX - 0.020f, baseY + 0.078f, baseZ - 0.04f, 0.006f, 0.036f, 0.052f, kickTilt, skinYaw, rollTilt, steelR, steelG, steelB)
                drawViewmodelPart(baseX + 0.020f, baseY + 0.078f, baseZ - 0.04f, 0.006f, 0.036f, 0.052f, kickTilt, skinYaw, rollTilt, steelR, steelG, steelB)
                drawViewmodelPart(baseX, baseY + 0.095f, baseZ - 0.04f, 0.046f, 0.007f, 0.052f, kickTilt, skinYaw, rollTilt, steelR, steelG, steelB)
                drawViewmodelPart(baseX, baseY + 0.056f, baseZ - 0.56f, 0.010f, 0.020f, 0.014f, kickTilt, skinYaw, rollTilt, steelR, steelG, steelB)

                GLES30.glUniform1i(uUnlitLoc, 1)
                drawViewmodelPart(baseX, baseY + 0.078f, baseZ - 0.04f, 0.0045f, 0.0045f, 0.004f, kickTilt, skinYaw, rollTilt, gR, gG, gB)
                drawViewmodelPart(baseX, baseY + 0.068f, baseZ - 0.56f, 0.005f, 0.005f, 0.008f, kickTilt, skinYaw, rollTilt, 0.25f, 1.0f, 0.45f)
                if (mythic) {
                    drawViewmodelPart(baseX - 0.035f, baseY + 0.012f, baseZ - 0.05f, 0.004f, 0.009f, 0.20f, kickTilt, skinYaw, rollTilt, gR * glowPulse, gG * glowPulse, gB * glowPulse)
                }
                if (frame.muzzleFlashTimer > 0f) {
                    drawViewmodelPart(baseX, baseY + 0.032f, baseZ - 0.66f, 0.24f, 0.24f, 0.08f, 35f, skinYaw, rollTilt, 1.0f, 0.72f, 0.24f, diamondCoreMesh)
                }
                GLES30.glUniform1i(uUnlitLoc, 0)
            }

            WeaponCategory.AR -> {
                // === MODERN TACTICAL ASSAULT RIFLE (M4, AK-47, AK117, Kilo 141, Grau, M13, Krig 6) ===
                GLES30.glBindTexture(GLES30.GL_TEXTURE_2D, whiteTexture)
                // Buffer Tube + Collapsible Tactical Buttstock + Rubber Buttpad
                drawViewmodelPart(baseX, baseY + 0.014f, baseZ + 0.16f, 0.030f, 0.030f, 0.16f, kickTilt, skinYaw, rollTilt, steelR, steelG, steelB, zTubeMesh)
                drawViewmodelPart(baseX, baseY - 0.006f, baseZ + 0.21f, 0.044f, 0.078f, 0.19f, kickTilt, skinYaw, rollTilt, polymerR, polymerG, polymerB, contouredStockMesh)

                // Forged Upper & Lower Receiver
                GLES30.glBindTexture(GLES30.GL_TEXTURE_2D, skinTex)
                drawViewmodelPart(baseX, baseY + 0.014f, baseZ - 0.04f, 0.058f, 0.074f, 0.34f, kickTilt, skinYaw, rollTilt, bR, bG, bB, chamferedBoxMesh)
                // Sleek Octagonal M-LOK Handguard
                drawViewmodelPart(baseX, baseY + 0.020f, baseZ - 0.34f, 0.052f, 0.060f, 0.28f, kickTilt, skinYaw, rollTilt, bR * 0.94f, bG * 0.94f, bB * 0.94f, chamferedBoxMesh)

                GLES30.glBindTexture(GLES30.GL_TEXTURE_2D, whiteTexture)
                // Reciprocating Steel Bolt Carrier inside Ejection Port + Rear Charging Handle
                drawViewmodelPart(baseX - 0.027f, baseY + 0.024f, baseZ - 0.04f + boltKickZ, 0.008f, 0.020f, 0.078f, kickTilt, skinYaw, rollTilt, 0.56f, 0.58f, 0.62f)
                drawViewmodelPart(baseX, baseY + 0.042f, baseZ + 0.115f + boltKickZ * 0.5f, 0.042f, 0.012f, 0.018f, kickTilt, skinYaw, rollTilt, tR * 0.85f, tG * 0.85f, tB * 0.85f, chamferedBoxMesh)

                // Ergonomic Angled Pistol Grip + Trigger Guard + Curved Trigger
                drawViewmodelPart(baseX, baseY - 0.070f, baseZ + 0.075f, 0.036f, 0.096f, 0.046f, kickTilt - 20f, skinYaw, rollTilt, polymerR, polymerG, polymerB, chamferedBoxMesh)
                drawViewmodelPart(baseX, baseY - 0.044f, baseZ + 0.020f, 0.014f, 0.008f, 0.054f, kickTilt, skinYaw, rollTilt, steelR, steelG, steelB)
                drawViewmodelPart(baseX, baseY - 0.032f, baseZ + 0.030f, 0.006f, 0.020f, 0.007f, kickTilt - 16f, skinYaw, rollTilt, tR, tG, tB)

                // Curved 30-Round Tactical Magazine (drops on reload)
                val magDrop = if (frame.isReloading) -0.10f else 0f
                drawViewmodelPart(baseX, baseY - 0.095f + magDrop, baseZ - 0.088f, 0.034f, 0.145f, 0.068f, kickTilt, skinYaw, rollTilt, polymerR * 1.25f, polymerG * 1.25f, polymerB * 1.25f, curvedMagMesh)

                // Angled Foregrip under M-LOK handguard
                drawViewmodelPart(baseX, baseY - 0.030f, baseZ - 0.30f, 0.032f, 0.054f, 0.046f, kickTilt + 20f, skinYaw, rollTilt, polymerR, polymerG, polymerB, chamferedBoxMesh)

                // Free-Float Round Cylindrical Barrel + Gas Block + Tactical Suppressor / Flash Hider
                drawViewmodelPart(baseX, baseY + 0.022f, baseZ - 0.56f, 0.022f, 0.022f, 0.24f, kickTilt, skinYaw, rollTilt, steelR, steelG, steelB, zTubeMesh)
                drawViewmodelPart(baseX, baseY + 0.022f, baseZ - 0.70f, 0.038f, 0.038f, 0.13f, kickTilt, skinYaw, rollTilt, 0.12f, 0.13f, 0.15f, zTubeMesh)
                drawViewmodelPart(baseX, baseY + 0.022f, baseZ - 0.766f, 0.016f, 0.016f, 0.006f, kickTilt, skinYaw, rollTilt, 0.02f, 0.02f, 0.03f, zTubeMesh)

                // Full-Length Picatinny Rail + Holographic EOTech Reflex Sight + Folded Front Sight
                drawViewmodelPart(baseX, baseY + 0.054f, baseZ - 0.15f, 0.030f, 0.010f, 0.48f, kickTilt, skinYaw, rollTilt, steelR, steelG, steelB, chamferedBoxMesh)
                drawViewmodelPart(baseX, baseY + 0.064f, baseZ - 0.02f, 0.036f, 0.014f, 0.072f, kickTilt, skinYaw, rollTilt, polymerR, polymerG, polymerB, chamferedBoxMesh)
                drawViewmodelPart(baseX - 0.021f, baseY + 0.090f, baseZ - 0.02f, 0.006f, 0.044f, 0.066f, kickTilt, skinYaw, rollTilt, steelR * 1.1f, steelG * 1.1f, steelB * 1.1f)
                drawViewmodelPart(baseX + 0.021f, baseY + 0.090f, baseZ - 0.02f, 0.006f, 0.044f, 0.066f, kickTilt, skinYaw, rollTilt, steelR * 1.1f, steelG * 1.1f, steelB * 1.1f)
                drawViewmodelPart(baseX, baseY + 0.112f, baseZ - 0.02f, 0.048f, 0.008f, 0.068f, kickTilt, skinYaw, rollTilt, steelR * 1.1f, steelG * 1.1f, steelB * 1.1f, chamferedBoxMesh)
                drawViewmodelPart(baseX, baseY + 0.068f, baseZ - 0.45f, 0.014f, 0.022f, 0.018f, kickTilt, skinYaw, rollTilt, steelR, steelG, steelB)

                GLES30.glUniform1i(uUnlitLoc, 1)
                // Crisp Holographic Reticle Dot
                drawViewmodelPart(baseX, baseY + 0.090f, baseZ - 0.02f, 0.0045f, 0.0045f, 0.004f, kickTilt, skinYaw, rollTilt, gR, gG, gB)
                if (mythic) {
                    // Sleek integrated barrel-vent heat strip & recessed receiver accent line
                    drawViewmodelPart(baseX - 0.027f, baseY + 0.020f, baseZ - 0.32f, 0.004f, 0.008f, 0.20f, kickTilt, skinYaw, rollTilt, gR * glowPulse, gG * glowPulse, gB * glowPulse)
                    drawViewmodelPart(baseX, baseY + 0.022f, baseZ - 0.642f, 0.039f, 0.039f, 0.008f, kickTilt, skinYaw, rollTilt, gR * glowPulse, gG * glowPulse, gB * glowPulse, zTubeMesh)
                }
                if (frame.muzzleFlashTimer > 0f) {
                    drawViewmodelPart(baseX, baseY + 0.022f, baseZ - 0.80f, 0.20f, 0.20f, 0.08f, 45f, skinYaw, rollTilt, 1.0f, 0.74f, 0.26f, diamondCoreMesh)
                }
                GLES30.glUniform1i(uUnlitLoc, 0)
            }

            WeaponCategory.LMG -> {
                // === HEAVY SQUAD AUTOMATIC WEAPON / LMG ===
                GLES30.glBindTexture(GLES30.GL_TEXTURE_2D, whiteTexture)
                drawViewmodelPart(baseX, baseY - 0.010f, baseZ + 0.21f, 0.054f, 0.090f, 0.21f, kickTilt, skinYaw, rollTilt, polymerR, polymerG, polymerB, contouredStockMesh)

                GLES30.glBindTexture(GLES30.GL_TEXTURE_2D, skinTex)
                // Reinforced Stamped Steel Receiver + Hinged Feed Tray Cover
                drawViewmodelPart(baseX, baseY + 0.012f, baseZ - 0.06f, 0.084f, 0.098f, 0.44f, kickTilt, skinYaw, rollTilt, bR, bG, bB, chamferedBoxMesh)
                // Perforated Heavy Cylindrical Barrel Heat-Shield Shroud
                drawViewmodelPart(baseX, baseY + 0.026f, baseZ - 0.42f, 0.064f, 0.064f, 0.32f, kickTilt, skinYaw, rollTilt, bR * 0.9f, bG * 0.9f, bB * 0.9f, zTubeMesh)

                GLES30.glBindTexture(GLES30.GL_TEXTURE_2D, whiteTexture)
                drawViewmodelPart(baseX, baseY + 0.064f, baseZ - 0.04f, 0.072f, 0.014f, 0.30f, kickTilt, skinYaw, rollTilt, steelR, steelG, steelB, chamferedBoxMesh)
                drawViewmodelPart(baseX, baseY - 0.074f, baseZ + 0.08f, 0.040f, 0.096f, 0.050f, kickTilt - 20f, skinYaw, rollTilt, polymerR, polymerG, polymerB, chamferedBoxMesh)
                drawViewmodelPart(baseX, baseY - 0.048f, baseZ + 0.025f, 0.016f, 0.008f, 0.056f, kickTilt, skinYaw, rollTilt, steelR, steelG, steelB)

                // Twin Saddle Drum / Heavy Belt Box Magazine
                val magDrop = if (frame.isReloading) -0.09f else 0f
                drawViewmodelPart(baseX - 0.052f, baseY - 0.065f + magDrop, baseZ - 0.08f, 0.086f, 0.086f, 0.085f, kickTilt, skinYaw, rollTilt, polymerR * 1.2f, polymerG * 1.2f, polymerB * 1.2f, zTubeMesh)
                drawViewmodelPart(baseX + 0.052f, baseY - 0.065f + magDrop, baseZ - 0.08f, 0.086f, 0.086f, 0.085f, kickTilt, skinYaw, rollTilt, polymerR * 1.2f, polymerG * 1.2f, polymerB * 1.2f, zTubeMesh)
                drawViewmodelPart(baseX, baseY - 0.070f + magDrop, baseZ - 0.08f, 0.068f, 0.075f, 0.105f, kickTilt, skinYaw, rollTilt, steelR, steelG, steelB, chamferedBoxMesh)

                // Heavy Quick-Change Barrel + Slotted Flash Suppressor + Bore
                drawViewmodelPart(baseX, baseY + 0.026f, baseZ - 0.68f, 0.030f, 0.030f, 0.28f, kickTilt, skinYaw, rollTilt, steelR, steelG, steelB, zTubeMesh)
                drawViewmodelPart(baseX, baseY + 0.026f, baseZ - 0.82f, 0.042f, 0.042f, 0.085f, kickTilt, skinYaw, rollTilt, steelR * 1.25f, steelG * 1.25f, steelB * 1.25f, zTubeMesh)
                drawViewmodelPart(baseX, baseY + 0.026f, baseZ - 0.864f, 0.018f, 0.018f, 0.006f, kickTilt, skinYaw, rollTilt, 0.02f, 0.02f, 0.03f, zTubeMesh)

                // Heavy Reflex Optic Hood
                drawViewmodelPart(baseX - 0.024f, baseY + 0.095f, baseZ - 0.03f, 0.008f, 0.044f, 0.074f, kickTilt, skinYaw, rollTilt, steelR, steelG, steelB)
                drawViewmodelPart(baseX + 0.024f, baseY + 0.095f, baseZ - 0.03f, 0.008f, 0.044f, 0.074f, kickTilt, skinYaw, rollTilt, steelR, steelG, steelB)
                drawViewmodelPart(baseX, baseY + 0.116f, baseZ - 0.03f, 0.056f, 0.010f, 0.076f, kickTilt, skinYaw, rollTilt, steelR, steelG, steelB, chamferedBoxMesh)

                GLES30.glUniform1i(uUnlitLoc, 1)
                drawViewmodelPart(baseX, baseY + 0.095f, baseZ - 0.03f, 0.005f, 0.005f, 0.004f, kickTilt, skinYaw, rollTilt, gR, gG, gB)
                if (mythic) {
                    // Subtle barrel heat-shield vents glowing internally
                    for (v in 0 until 4) {
                        drawViewmodelPart(baseX - 0.033f, baseY + 0.026f, baseZ - 0.30f - v * 0.065f, 0.004f, 0.012f, 0.032f, kickTilt, skinYaw, rollTilt, gR * glowPulse, gG * glowPulse, gB * glowPulse)
                    }
                }
                if (frame.muzzleFlashTimer > 0f) {
                    drawViewmodelPart(baseX, baseY + 0.026f, baseZ - 0.89f, 0.26f, 0.26f, 0.09f, 45f, skinYaw, rollTilt, 1.0f, 0.72f, 0.24f, diamondCoreMesh)
                }
                GLES30.glUniform1i(uUnlitLoc, 0)
            }

            WeaponCategory.MARKSMAN -> {
                // === PRECISION MARKSMAN / DMR RIFLE ===
                GLES30.glBindTexture(GLES30.GL_TEXTURE_2D, whiteTexture)
                drawViewmodelPart(baseX, baseY - 0.016f, baseZ + 0.20f, 0.044f, 0.078f, 0.22f, kickTilt + 4f, skinYaw, rollTilt, bR * 0.9f, bG * 0.9f, bB * 0.9f, contouredStockMesh)

                GLES30.glBindTexture(GLES30.GL_TEXTURE_2D, skinTex)
                drawViewmodelPart(baseX, baseY + 0.010f, baseZ - 0.09f, 0.058f, 0.072f, 0.44f, kickTilt, skinYaw, rollTilt, bR, bG, bB, chamferedBoxMesh)

                GLES30.glBindTexture(GLES30.GL_TEXTURE_2D, whiteTexture)
                drawViewmodelPart(baseX, baseY - 0.068f, baseZ + 0.07f, 0.036f, 0.090f, 0.046f, kickTilt - 22f, skinYaw, rollTilt, polymerR, polymerG, polymerB, chamferedBoxMesh)
                drawViewmodelPart(baseX, baseY - 0.044f, baseZ + 0.018f, 0.014f, 0.008f, 0.052f, kickTilt, skinYaw, rollTilt, steelR, steelG, steelB)

                val magDrop = if (frame.isReloading) -0.09f else 0f
                drawViewmodelPart(baseX, baseY - 0.076f + magDrop, baseZ - 0.11f, 0.032f, 0.096f, 0.072f, kickTilt + 10f, skinYaw, rollTilt, steelR, steelG, steelB, chamferedBoxMesh)

                // Animated Charging Handle / Bolt
                drawViewmodelPart(baseX - 0.036f, baseY + 0.026f + cycleSin * 0.012f, baseZ - 0.02f + boltKickZ, 0.028f, 0.012f, 0.016f, kickTilt, skinYaw, rollTilt, steelR * 1.4f, steelG * 1.4f, steelB * 1.4f, chamferedBoxMesh)

                // Match-Grade Fluted Barrel + Gas Tube + Compensator + Bore
                drawViewmodelPart(baseX, baseY + 0.020f, baseZ - 0.56f, 0.024f, 0.024f, 0.52f, kickTilt, skinYaw, rollTilt, steelR, steelG, steelB, zTubeMesh)
                drawViewmodelPart(baseX, baseY + 0.034f, baseZ - 0.40f, 0.014f, 0.014f, 0.22f, kickTilt, skinYaw, rollTilt, steelR * 0.85f, steelG * 0.85f, steelB * 0.85f, zTubeMesh)
                drawViewmodelPart(baseX, baseY + 0.020f, baseZ - 0.84f, 0.036f, 0.036f, 0.075f, kickTilt, skinYaw, rollTilt, steelR * 1.2f, steelG * 1.2f, steelB * 1.2f, zTubeMesh)
                drawViewmodelPart(baseX, baseY + 0.020f, baseZ - 0.878f, 0.016f, 0.016f, 0.006f, kickTilt, skinYaw, rollTilt, 0.02f, 0.02f, 0.03f, zTubeMesh)

                // Tactical 3x ACOG / Scout Scope
                drawViewmodelPart(baseX, baseY + 0.058f, baseZ - 0.04f, 0.026f, 0.018f, 0.14f, kickTilt, skinYaw, rollTilt, steelR, steelG, steelB, chamferedBoxMesh)
                drawViewmodelPart(baseX, baseY + 0.088f, baseZ - 0.04f, 0.038f, 0.038f, 0.18f, kickTilt, skinYaw, rollTilt, 0.12f, 0.13f, 0.15f, zTubeMesh)
                drawViewmodelPart(baseX, baseY + 0.088f, baseZ - 0.14f, 0.048f, 0.048f, 0.046f, kickTilt, skinYaw, rollTilt, 0.13f, 0.14f, 0.16f, zTubeMesh)
                drawViewmodelPart(baseX, baseY + 0.088f, baseZ + 0.052f, 0.034f, 0.034f, 0.006f, kickTilt, skinYaw, rollTilt, 0.05f, 0.10f, 0.18f, zTubeMesh)

                GLES30.glUniform1i(uUnlitLoc, 1)
                if (mythic) {
                    drawViewmodelPart(baseX - 0.030f, baseY + 0.012f, baseZ - 0.18f, 0.004f, 0.008f, 0.24f, kickTilt, skinYaw, rollTilt, gR * glowPulse, gG * glowPulse, gB * glowPulse)
                }
                if (frame.muzzleFlashTimer > 0f) {
                    drawViewmodelPart(baseX, baseY + 0.020f, baseZ - 0.90f, 0.21f, 0.21f, 0.08f, 45f, skinYaw, rollTilt, 1.0f, 0.74f, 0.26f, diamondCoreMesh)
                }
                GLES30.glUniform1i(uUnlitLoc, 0)
            }
        }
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

    private fun createZTubeMesh(segments: Int): StaticMesh {
        // Cylinder aligned along Z (-0.5..+0.5) so sx,sy scale diameter and sz scales barrel/scope length directly
        val out = ArrayList<Float>(segments * 12 * 8)
        val step = (2.0 * Math.PI) / segments
        for (i in 0 until segments) {
            val a0 = i * step
            val a1 = (i + 1) * step
            val c0 = cos(a0).toFloat(); val s0 = sin(a0).toFloat()
            val c1 = cos(a1).toFloat(); val s1 = sin(a1).toFloat()
            val x0 = 0.5f * c0; val y0 = 0.5f * s0
            val x1 = 0.5f * c1; val y1 = 0.5f * s1
            val nx = (c0 + c1) * 0.5f
            val ny = (s0 + s1) * 0.5f
            // Outward CCW side quad
            pushQuad(out, x0, y0, -0.5f, x1, y1, -0.5f, x1, y1, 0.5f, x0, y0, 0.5f, nx, ny, 0f, 1f, 1f)
            // Front cap (+Z)
            pushVert(out, 0f, 0f, 0.5f, 0f, 0f, 1f, 0.5f, 0.5f)
            pushVert(out, x0, y0, 0.5f, 0f, 0f, 1f, 0f, 1f)
            pushVert(out, x1, y1, 0.5f, 0f, 0f, 1f, 1f, 1f)
            // Back cap (-Z)
            pushVert(out, 0f, 0f, -0.5f, 0f, 0f, -1f, 0.5f, 0.5f)
            pushVert(out, x1, y1, -0.5f, 0f, 0f, -1f, 1f, 0f)
            pushVert(out, x0, y0, -0.5f, 0f, 0f, -1f, 0f, 0f)
        }
        val arr = out.toFloatArray()
        return StaticMesh(uploadVbo(arr), arr.size / 8)
    }

    private fun createChamferedBoxMesh(): StaticMesh {
        // 8-sided chamfered receiver/handguard cross-section in XY extruded along Z (-0.5..+0.5)
        val c = 0.50f
        val k = 0.36f
        val pts = arrayOf(
            floatArrayOf(c, -k),
            floatArrayOf(c, k),
            floatArrayOf(k, c),
            floatArrayOf(-k, c),
            floatArrayOf(-c, k),
            floatArrayOf(-c, -k),
            floatArrayOf(-k, -c),
            floatArrayOf(k, -c)
        )
        val out = ArrayList<Float>(pts.size * 12 * 8)
        for (i in pts.indices) {
            val p0 = pts[i]
            val p1 = pts[(i + 1) % pts.size]
            val mx = (p0[0] + p1[0]) * 0.5f
            val my = (p0[1] + p1[1]) * 0.5f
            val len = kotlin.math.sqrt(mx * mx + my * my).coerceAtLeast(1e-4f)
            val nx = mx / len
            val ny = my / len
            pushQuad(out, p0[0], p0[1], -0.5f, p1[0], p1[1], -0.5f, p1[0], p1[1], 0.5f, p0[0], p0[1], 0.5f, nx, ny, 0f, 1f, 1f)
            // Front cap (+Z)
            pushVert(out, 0f, 0f, 0.5f, 0f, 0f, 1f, 0.5f, 0.5f)
            pushVert(out, p0[0], p0[1], 0.5f, 0f, 0f, 1f, 0f, 1f)
            pushVert(out, p1[0], p1[1], 0.5f, 0f, 0f, 1f, 1f, 1f)
            // Back cap (-Z)
            pushVert(out, 0f, 0f, -0.5f, 0f, 0f, -1f, 0.5f, 0.5f)
            pushVert(out, p1[0], p1[1], -0.5f, 0f, 0f, -1f, 1f, 0f)
            pushVert(out, p0[0], p0[1], -0.5f, 0f, 0f, -1f, 0f, 0f)
        }
        val arr = out.toFloatArray()
        return StaticMesh(uploadVbo(arr), arr.size / 8)
    }

    private fun createContouredStockMesh(): StaticMesh {
        // Realistic rifle buttstock: narrower at receiver (-Z), fuller cheek rest & angled toe at buttpad (+Z)
        val out = ArrayList<Float>(36 * 8)
        val xL = -0.5f; val xR = 0.5f
        val zF = -0.5f; val zK = 0.5f
        val yFB = -0.14f; val yFT = 0.46f
        val yKB = -0.50f; val yKT = 0.50f
        val xFL = -0.36f; val xFR = 0.36f

        pushQuad(out, xFR, yFB, zF, xFL, yFB, zF, xFL, yFT, zF, xFR, yFT, zF, 0f, 0f, -1f, 1f, 1f) // Front (-Z)
        pushQuad(out, xL, yKB, zK, xR, yKB, zK, xR, yKT, zK, xL, yKT, zK, 0f, 0f, 1f, 1f, 1f)    // Buttpad (+Z)
        pushQuad(out, xFL, yFB, zF, xL, yKB, zK, xL, yKT, zK, xFL, yFT, zF, -0.98f, 0f, -0.18f, 1f, 1f) // Left (-X)
        pushQuad(out, xR, yKB, zK, xFR, yFB, zF, xFR, yFT, zF, xR, yKT, zK, 0.98f, 0f, -0.18f, 1f, 1f)  // Right (+X)
        pushQuad(out, xL, yKT, zK, xR, yKT, zK, xFR, yFT, zF, xFL, yFT, zF, 0f, 0.99f, -0.04f, 1f, 1f)  // Top cheek (+Y)
        pushQuad(out, xFL, yFB, zF, xFR, yFB, zF, xR, yKB, zK, xL, yKB, zK, 0f, -0.92f, -0.38f, 1f, 1f) // Sloped toe (-Y)
        val arr = out.toFloatArray()
        return StaticMesh(uploadVbo(arr), arr.size / 8)
    }

    private fun createCurvedMagMesh(): StaticMesh {
        // Curved 30-round tactical rifle magazine sweeping from top (+Y) downward (-Y) & forward (-Z)
        val out = ArrayList<Float>(120 * 8)
        val slices = 5
        val zCenters = floatArrayOf(0.18f, 0.12f, 0.02f, -0.13f, -0.32f, -0.52f)
        val yLevels = floatArrayOf(0.50f, 0.30f, 0.10f, -0.10f, -0.30f, -0.50f)
        val zHalf = 0.42f
        val xHalf = 0.50f

        for (i in 0 until slices) {
            val yT = yLevels[i]; val yB = yLevels[i + 1]
            val zTf = zCenters[i] - zHalf; val zTb = zCenters[i] + zHalf
            val zBf = zCenters[i + 1] - zHalf; val zBb = zCenters[i + 1] + zHalf
            // Front (-Z), Back (+Z), Left (-X), Right (+X)
            pushQuad(out, xHalf, yB, zBf, -xHalf, yB, zBf, -xHalf, yT, zTf, xHalf, yT, zTf, 0f, -0.25f, -0.96f, 1f, 1f)
            pushQuad(out, -xHalf, yB, zBb, xHalf, yB, zBb, xHalf, yT, zTb, -xHalf, yT, zTb, 0f, 0.25f, 0.96f, 1f, 1f)
            pushQuad(out, -xHalf, yB, zBf, -xHalf, yB, zBb, -xHalf, yT, zTb, -xHalf, yT, zTf, -1f, 0f, 0f, 1f, 1f)
            pushQuad(out, xHalf, yB, zBb, xHalf, yB, zBf, xHalf, yT, zTf, xHalf, yT, zTb, 1f, 0f, 0f, 1f, 1f)
        }
        // Top & Floorplate caps
        pushQuad(out, -xHalf, yLevels[0], zCenters[0] + zHalf, xHalf, yLevels[0], zCenters[0] + zHalf, xHalf, yLevels[0], zCenters[0] - zHalf, -xHalf, yLevels[0], zCenters[0] - zHalf, 0f, 1f, 0f, 1f, 1f)
        pushQuad(out, -xHalf, yLevels[slices], zCenters[slices] - zHalf, xHalf, yLevels[slices], zCenters[slices] - zHalf, xHalf, yLevels[slices], zCenters[slices] + zHalf, -xHalf, yLevels[slices], zCenters[slices] + zHalf, 0f, -1f, 0f, 1f, 1f)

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
        if (vShader == 0 || fShader == 0) return 0
        val prog = GLES30.glCreateProgram()
        GLES30.glAttachShader(prog, vShader)
        GLES30.glAttachShader(prog, fShader)
        GLES30.glLinkProgram(prog)
        val linkStatus = IntArray(1)
        GLES30.glGetProgramiv(prog, GLES30.GL_LINK_STATUS, linkStatus, 0)
        if (linkStatus[0] == 0) {
            android.util.Log.e("SanitariumRenderer", "GL program link failed: ${GLES30.glGetProgramInfoLog(prog)}")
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
            android.util.Log.e("SanitariumRenderer", "GL shader compile failed: ${GLES30.glGetShaderInfoLog(s)}")
            GLES30.glDeleteShader(s)
            return 0
        }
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
