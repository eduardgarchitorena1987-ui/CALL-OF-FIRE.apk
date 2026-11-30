package com.example.renderer

import android.content.Context
import android.opengl.GLES30
import android.opengl.GLSurfaceView
import android.opengl.Matrix
import com.example.engine.GameEngine
import com.example.map.MapDefinition
import com.example.map.MapMaterial
import com.example.map.MapRamp
import com.example.map.TacticalMaps
import com.example.model.CameraPerspective
import com.example.model.CombatantSnapshot
import com.example.model.GameMapId
import com.example.model.KillEffectSnapshot
import com.example.model.OperatorTier
import com.example.model.ResolvedWeaponAppearance
import com.example.model.Team
import com.example.model.Vec3
import com.example.model.WeaponCategory
import com.example.model.WeaponFinishTier
import com.example.model.WeaponSkin
import com.example.model.WeaponType
import javax.microedition.khronos.egl.EGLConfig
import javax.microedition.khronos.opengles.GL10
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.sin

class SanitariumRenderer(
    private val context: Context,
    private val gameEngine: GameEngine,
    private val onFpsMeasured: (fps: Int, frameMs: Float) -> Unit
) : GLSurfaceView.Renderer {

    private var program = 0
    private lateinit var shaders: TacticalShaderBindings
    private lateinit var meshes: TacticalMeshBank

    private val projMatrix = FloatArray(16)
    private val viewMatrix = FloatArray(16)
    private val vpMatrix = FloatArray(16)
    private val modelMatrix = FloatArray(16)
    private val mvpMatrix = FloatArray(16)
    private val vmProjMatrix = FloatArray(16)
    private val vmParentMatrix = FloatArray(16)
    private val vmLocalMatrix = FloatArray(16)

    private var surfaceWidth = 1280
    private var surfaceHeight = 720

    private var materialTextures: Map<MapMaterial, Int> = emptyMap()
    private var weaponSkinTextures: Map<WeaponSkin, Int> = emptyMap()
    private var categoryWeaponTextures: Map<WeaponCategory, Int> = emptyMap()
    private var soldierArmorTexture = 0
    private var whiteTexture = 0
    private var pulseTime = 0f

    private val mapMeshes = HashMap<MapMaterial, TacticalMesh>()
    private var builtMapId: GameMapId? = null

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

        program = Tactical3DDraw.buildProgram(Tactical3DDraw.VERTEX_SHADER, Tactical3DDraw.FRAGMENT_SHADER)
        if (program != 0) {
            shaders = TacticalShaderBindings(program)
        }

        materialTextures = TextureGenerator.loadAllMaterialTextures()
        weaponSkinTextures = TextureGenerator.loadAllWeaponSkinTextures()
        categoryWeaponTextures = TextureGenerator.loadCategoryWeaponTextures()
        soldierArmorTexture = TextureGenerator.loadSoldierArmorTexture()
        whiteTexture = TextureGenerator.createWhiteTexture()

        meshes = TacticalMeshBank()
        mapMeshes.clear()
        builtMapId = null
        buildStaticMeshesForMap(TacticalMaps.get(gameEngine.captureRenderFrame().mapId))

        lastFrameNs = System.nanoTime()
    }

    override fun onSurfaceChanged(gl: GL10?, width: Int, height: Int) {
        surfaceWidth = max(1, width)
        surfaceHeight = max(1, height)
        GLES30.glViewport(0, 0, surfaceWidth, surfaceHeight)
    }

    override fun onDrawFrame(gl: GL10?) {
        if (program == 0 || !::meshes.isInitialized || !::shaders.isInitialized) return
        val nowNs = System.nanoTime()
        val rawDt = ((nowNs - lastFrameNs) * 1e-9f).coerceIn(0.001f, 0.08f)
        lastFrameNs = nowNs

        val settings = gameEngine.settings
        pulseTime += rawDt * 3.8f

        val clampedTargetFps = settings.targetFps.coerceIn(30, 165)
        val targetFrameNs = 1_000_000_000L / clampedTargetFps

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

        GLES30.glUniform3f(shaders.uCamPosLoc, frame.cameraPos.x, frame.cameraPos.y, frame.cameraPos.z)
        GLES30.glUniform1i(shaders.uFogEnabledLoc, if (settings.graphicsQuality.fogEnabled) 1 else 0)
        GLES30.glUniform3f(shaders.uFogColorLoc, skyR, skyG, skyB)
        GLES30.glUniform1i(shaders.uTexLoc, 0)

        val flashStrength = if (settings.graphicsQuality.dynamicLights && settings.dynamicShadows && frame.muzzleFlashTimer > 0f) {
            (frame.muzzleFlashTimer / 0.085f).coerceIn(0f, 1f)
        } else 0f
        GLES30.glUniform3f(
            shaders.uMuzzlePosLoc,
            frame.cameraPos.x + (sin(yr) * 1.1).toFloat(),
            frame.cameraPos.y - 0.1f,
            frame.cameraPos.z + (cos(yr) * 1.1).toFloat()
        )
        GLES30.glUniform1f(shaders.uMuzzleStrengthLoc, flashStrength)

        // 0. Atmospheric Sky Horizon Glow, Distant Skyline & Sun Halo
        GLES30.glActiveTexture(GLES30.GL_TEXTURE0)
        GLES30.glBindTexture(GLES30.GL_TEXTURE_2D, whiteTexture)
        GLES30.glUniform1i(shaders.uUnlitLoc, 1)
        GLES30.glDepthMask(false)
        drawBoxTransform(frame.cameraPos.x + 44f, frame.cameraPos.y + 46f, frame.cameraPos.z + 36f, 10f, 10f, 10f, 45f, 30f, 1.0f, 0.95f, 0.80f, 0.95f)
        drawBoxTransform(frame.cameraPos.x + 44f, frame.cameraPos.y + 46f, frame.cameraPos.z + 36f, 28f, 28f, 28f, 20f, 15f, 0.98f, 0.84f, 0.62f, 0.28f)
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
        GLES30.glUniformMatrix4fv(shaders.uModelLoc, 1, false, modelMatrix, 0)
        GLES30.glUniformMatrix4fv(shaders.uMvpLoc, 1, false, vpMatrix, 0)
        GLES30.glUniform4f(shaders.uColorLoc, 1f, 1f, 1f, 1f)
        GLES30.glUniform1i(shaders.uUnlitLoc, 0)
        GLES30.glUniform1i(shaders.uIsViewmodelLoc, 0)
        GLES30.glUniform1f(shaders.uSpecStrengthLoc, 0.24f)

        for ((mat, mesh) in mapMeshes) {
            val texId = materialTextures[mat] ?: whiteTexture
            GLES30.glActiveTexture(GLES30.GL_TEXTURE0)
            GLES30.glBindTexture(GLES30.GL_TEXTURE_2D, texId)
            Tactical3DDraw.drawMesh(mesh)
        }

        // 1b. Per-Map Ground Contact Shadows & Tactical Emergency Beacons
        GLES30.glActiveTexture(GLES30.GL_TEXTURE0)
        GLES30.glBindTexture(GLES30.GL_TEXTURE_2D, whiteTexture)
        GLES30.glUniform1i(shaders.uUnlitLoc, 1)
        for (sh in mapDef.shadows) {
            drawBoxTransform(sh.x, 0.015f, sh.z, sh.sx, 0.015f, sh.sz, 0f, 0f, 0.04f, 0.05f, 0.06f, sh.alpha)
        }
        val flicker = if ((sin(pulseTime * 2.7f) + sin(pulseTime * 6.3f)) > -0.6f) 1.0f else 0.28f
        for (b in mapDef.beacons) {
            val mult = if (b.flickers) flicker else 1.0f
            drawBoxTransform(b.x, b.y, b.z, b.sx, b.sy, b.sz, 0f, 0f, b.r * mult, b.g * mult, b.b * mult, 0.92f)
        }
        GLES30.glUniform1i(shaders.uUnlitLoc, 0)

        // 2. Draw Realistic Articulated 3D Combatants & Rigid-Body 3D Weapons (including local player in 3PP!)
        val isSniperScoped = frame.localWeapon.category == WeaponCategory.SNIPER && frame.adsBlend > 0.72f
        val showLocalInWorld = frame.cameraPerspective == CameraPerspective.THIRD_PERSON && !isSniperScoped
        GLES30.glUniform1f(shaders.uSpecStrengthLoc, 0.62f)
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
        GLES30.glUniform1i(shaders.uUnlitLoc, 1)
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

        // 4. Draw First-Person Weapon Viewmodel (FPP only, rigid parent-transformed assembly)
        if (frame.isAlive &&
            frame.cameraPerspective == CameraPerspective.FIRST_PERSON &&
            !isSniperScoped
        ) {
            GLES30.glClear(GLES30.GL_DEPTH_BUFFER_BIT)
            GLES30.glUniform1i(shaders.uUnlitLoc, 0)
            GLES30.glUniform1i(shaders.uIsViewmodelLoc, 1)
            GLES30.glUniform1f(shaders.uSpecStrengthLoc, 1.32f)
            Matrix.perspectiveM(vmProjMatrix, 0, settings.viewmodelFovDegrees.coerceIn(45f, 95f), aspect, 0.03f, 15f)
            drawFirstPersonViewmodel(frame)
            GLES30.glUniform1i(shaders.uIsViewmodelLoc, 0)
        }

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

        drawBoxTransform(
            ke.pos.x, ke.pos.y + pillarHeight * 0.5f, ke.pos.z,
            pillarWidth * 0.45f, pillarHeight, pillarWidth * 0.45f,
            progress * 180f, 0f,
            1.0f, 0.94f, 0.65f, fade * 0.92f,
            meshes.cylinder
        )
        drawBoxTransform(
            ke.pos.x, ke.pos.y + pillarHeight * 0.48f, ke.pos.z,
            pillarWidth * 1.15f, pillarHeight * 0.95f, pillarWidth * 1.15f,
            -progress * 120f, 0f,
            ke.colorR, ke.colorG, ke.colorB, fade * 0.48f,
            meshes.cylinder
        )
        val ringRadius = 0.55f + progress * 1.45f
        drawBoxTransform(
            ke.pos.x, ke.pos.y + 0.04f, ke.pos.z,
            ringRadius, 0.04f, ringRadius,
            progress * 90f, 0f,
            ke.colorR, ke.colorG, ke.colorB, fade * 0.78f,
            meshes.cylinder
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
                meshes.diamondCore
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
            if (weapon == WeaponType.KARAMBIT) {
                return weaponSkinTextures[gameEngine.settings.karambitSkin] ?: categoryWeaponTextures[weapon.category] ?: whiteTexture
            }
            if (weapon == WeaponType.STAR_SABER) {
                return weaponSkinTextures[gameEngine.settings.saberSkin] ?: categoryWeaponTextures[weapon.category] ?: whiteTexture
            }
        }
        return categoryWeaponTextures[weapon.category] ?: whiteTexture
    }

    private fun drawSoldier(c: CombatantSnapshot, appearance: ResolvedWeaponAppearance, opTier: OperatorTier) {
        Tactical3DDraw.drawArticulatedSoldier(
            c = c,
            appearance = appearance,
            opTier = opTier,
            vpMatrix = vpMatrix,
            shaders = shaders,
            meshes = meshes,
            soldierArmorTexture = soldierArmorTexture,
            skinTex = resolveWeaponTexId(appearance),
            whiteTexture = whiteTexture,
            pulseTime = pulseTime,
            worldBoxFn = { cx, cy, cz, sx, sy, sz, yawDeg, pitchDeg, r, g, b, a, mesh ->
                drawBoxTransform(cx, cy, cz, sx, sy, sz, yawDeg, pitchDeg, r, g, b, a, mesh)
            }
        )
    }

    private fun drawFirstPersonViewmodel(frame: GameEngine.RenderFrame) {
        val isMelee = frame.localWeapon.isMelee
        val isKarambit = frame.localWeapon == WeaponType.KARAMBIT
        val isSaber = frame.localWeapon == WeaponType.STAR_SABER
        val ads = if (isMelee) 0f else frame.adsBlend

        val bobX = cos(frame.walkPhase) * 0.011f * (1f - ads * 0.90f)
        val bobY = sin(frame.walkPhase * 2f) * 0.009f * (1f - ads * 0.90f)
        val kickBack = frame.viewmodelKick * 0.088f
        val kickTilt = frame.viewmodelKick * 7.8f
        val reloadDrop = if (frame.isReloading) -0.17f else 0f

        // Weapon swap holster dip & whip-up draw / Karambit 360° finger-ring spin / Star Saber ignition
        val swap = frame.swapProgress
        val swapDipY = -swap * swap * 0.24f
        val swapWhipRoll = if (isKarambit) swap * 360f else swap * -34f
        val swapWhipYaw = swap * 26f
        val swapWhipPitch = -swap * 24f

        // Melee diagonal slash arc (karambit quick carve / lightsaber sweeping strike)
        val sw = sin(frame.meleeSwingProgress * kotlin.math.PI).toFloat()
        val swingOffX = -sw * (if (isSaber) 0.28f else 0.22f)
        val swingOffY = -sw * 0.04f
        val swingOffZ = -sw * (if (isSaber) 0.24f else 0.18f)
        val swingYaw = sw * (if (isSaber) 58f else 48f)
        val swingRoll = sw * (if (isSaber) 74f else 62f)
        val swingPitch = sw * -46f

        val insp = frame.inspectProgress
        val skinYaw = (8.5f * (1f - ads)) + insp * 46f + swapWhipYaw + swingYaw
        val rollTilt = insp * -18f + swapWhipRoll + swingRoll + (if (isSaber) -14f else if (isKarambit) 10f else 0f)
        val pitchTilt = kickTilt + swapWhipPitch + swingPitch + (if (isSaber) 16f else if (isKarambit) 8f else 0f)

        val adsSightY = if (frame.localWeapon.category == WeaponCategory.LMG) -0.094f else -0.088f
        val meleeRestX = if (isSaber) 0.24f else if (isKarambit) 0.18f else 0.21f
        val meleeRestY = if (isSaber) -0.24f else if (isKarambit) -0.18f else -0.195f
        val meleeRestZ = if (isSaber) -0.46f else if (isKarambit) -0.34f else -0.44f

        val baseX = (meleeRestX * (1f - ads)) - insp * 0.14f + bobX + swingOffX
        val baseY = (meleeRestY * (1f - ads) + adsSightY * ads) + insp * 0.04f + bobY + reloadDrop + swapDipY + swingOffY
        val baseZ = (meleeRestZ * (1f - ads) - 0.36f * ads) + insp * 0.04f + kickBack + swingOffZ

        val cycleSin = if (frame.boltPumpProgress in 0.08f..0.78f) {
            sin(((frame.boltPumpProgress - 0.08f) / 0.70f) * kotlin.math.PI).toFloat()
        } else 0f
        val boltKickZ = (frame.viewmodelKick * 0.052f) + (cycleSin * 0.072f)
        val magDrop = if (frame.isReloading) -0.095f else 0f

        // Single rigid parent matrix for the entire weapon + gloved hands rig
        Matrix.setIdentityM(vmParentMatrix, 0)
        Matrix.translateM(vmParentMatrix, 0, baseX, baseY, baseZ)
        if (skinYaw != 0f) Matrix.rotateM(vmParentMatrix, 0, skinYaw, 0f, 1f, 0f)
        if (rollTilt != 0f) Matrix.rotateM(vmParentMatrix, 0, rollTilt, 0f, 0f, 1f)
        if (pitchTilt != 0f) Matrix.rotateM(vmParentMatrix, 0, pitchTilt, 1f, 0f, 0f)

        // Operator Gloved Hands & Forearms strictly parented in vmParentMatrix local space
        GLES30.glUniform1f(shaders.uSpecStrengthLoc, 0.36f)
        GLES30.glBindTexture(GLES30.GL_TEXTURE_2D, soldierArmorTexture)
        val rHandZ = if (isMelee) 0.04f else 0.086f
        drawViewmodelHandPart(0.088f, -0.155f, rHandZ + 0.194f, 0.078f, 0.082f, 0.30f, -10f, -12f, 0.24f, 0.26f, 0.28f, meshes.zTube)
        GLES30.glBindTexture(GLES30.GL_TEXTURE_2D, whiteTexture)
        drawViewmodelHandPart(0.036f, -0.105f, rHandZ + 0.059f, 0.068f, 0.070f, 0.036f, -16f, -6f, 0.14f, 0.15f, 0.18f, meshes.zTube)
        drawViewmodelHandPart(0.012f, -0.062f, rHandZ, 0.060f, 0.068f, 0.095f, -18f, 0f, 0.13f, 0.14f, 0.16f, meshes.chamferedBox)
        if (!isMelee) {
            drawViewmodelHandPart(-0.018f, -0.044f, 0.055f, 0.020f, 0.020f, 0.055f, -6f, 8f, 0.15f, 0.16f, 0.18f, meshes.zTube)
        }

        if (!isMelee) {
            val leftHandZ = if (frame.localWeapon.category == WeaponCategory.SHOTGUN) -0.26f + cycleSin * 0.10f else -0.26f
            val leftDrop = insp * 0.09f
            GLES30.glBindTexture(GLES30.GL_TEXTURE_2D, soldierArmorTexture)
            drawViewmodelHandPart(-0.145f, -0.135f - leftDrop, leftHandZ + 0.21f, 0.076f, 0.080f, 0.32f, 14f, 24f, 0.24f, 0.26f, 0.28f, meshes.zTube)
            GLES30.glBindTexture(GLES30.GL_TEXTURE_2D, whiteTexture)
            drawViewmodelHandPart(-0.068f, -0.078f - leftDrop, leftHandZ + 0.065f, 0.064f, 0.064f, 0.034f, 12f, 18f, 0.14f, 0.15f, 0.18f, meshes.zTube)
            drawViewmodelHandPart(-0.022f, -0.046f - leftDrop, leftHandZ, 0.058f, 0.056f, 0.096f, 10f, 14f, 0.13f, 0.14f, 0.16f, meshes.chamferedBox)
        }

        val bladeExtend = if (isSaber && swap > 0f) ((1f - swap) * 1.45f).coerceIn(0f, 1f) else 1f

        // Rigid-body weapon geometry (firearms + karambit + plasma lightsaber)
        Tactical3DDraw.drawRigidWeapon(
            parentMatrix = vmParentMatrix,
            vpMatrix = vmProjMatrix,
            shaders = shaders,
            meshes = meshes,
            appearance = frame.localAppearance,
            skinTex = resolveWeaponTexId(frame.localAppearance),
            whiteTexture = whiteTexture,
            boltKickZ = boltKickZ,
            cycleSin = cycleSin,
            magDrop = magDrop,
            muzzleFlashTimer = frame.muzzleFlashTimer,
            pulseTime = pulseTime,
            bladeExtend = bladeExtend
        )
    }

    private fun drawViewmodelHandPart(
        lx: Float, ly: Float, lz: Float,
        sx: Float, sy: Float, sz: Float,
        pitchDeg: Float, yawDeg: Float,
        r: Float, g: Float, b: Float,
        mesh: TacticalMesh
    ) {
        Matrix.setIdentityM(vmLocalMatrix, 0)
        Matrix.translateM(vmLocalMatrix, 0, lx, ly, lz)
        if (yawDeg != 0f) Matrix.rotateM(vmLocalMatrix, 0, yawDeg, 0f, 1f, 0f)
        if (pitchDeg != 0f) Matrix.rotateM(vmLocalMatrix, 0, pitchDeg, 1f, 0f, 0f)
        Matrix.scaleM(vmLocalMatrix, 0, sx, sy, sz)
        Matrix.multiplyMM(modelMatrix, 0, vmParentMatrix, 0, vmLocalMatrix, 0)
        Matrix.multiplyMM(mvpMatrix, 0, vmProjMatrix, 0, modelMatrix, 0)
        GLES30.glUniformMatrix4fv(shaders.uModelLoc, 1, false, modelMatrix, 0)
        GLES30.glUniformMatrix4fv(shaders.uMvpLoc, 1, false, mvpMatrix, 0)
        GLES30.glUniform4f(shaders.uColorLoc, r, g, b, 1f)
        Tactical3DDraw.drawMesh(mesh)
    }

    private fun drawBoxTransform(
        cx: Float, cy: Float, cz: Float,
        sx: Float, sy: Float, sz: Float,
        yawDeg: Float, pitchDeg: Float,
        r: Float, g: Float, b: Float, a: Float,
        mesh: TacticalMesh = meshes.unitCube
    ) {
        Matrix.setIdentityM(modelMatrix, 0)
        Matrix.translateM(modelMatrix, 0, cx, cy, cz)
        if (yawDeg != 0f) Matrix.rotateM(modelMatrix, 0, yawDeg, 0f, 1f, 0f)
        if (pitchDeg != 0f) Matrix.rotateM(modelMatrix, 0, pitchDeg, 1f, 0f, 0f)
        Matrix.scaleM(modelMatrix, 0, sx, sy, sz)
        Matrix.multiplyMM(mvpMatrix, 0, vpMatrix, 0, modelMatrix, 0)
        GLES30.glUniformMatrix4fv(shaders.uModelLoc, 1, false, modelMatrix, 0)
        GLES30.glUniformMatrix4fv(shaders.uMvpLoc, 1, false, mvpMatrix, 0)
        GLES30.glUniform4f(shaders.uColorLoc, r, g, b, a)
        Tactical3DDraw.drawMesh(mesh)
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

    private fun buildStaticMeshesForMap(mapDef: MapDefinition) {
        if (mapMeshes.isNotEmpty()) {
            val ids = mapMeshes.values.map { it.vboId }.toIntArray()
            GLES30.glDeleteBuffers(ids.size, ids, 0)
            mapMeshes.clear()
        }

        val grouped = HashMap<MapMaterial, ArrayList<Float>>()
        for (m in MapMaterial.entries) grouped[m] = ArrayList()

        for (box in mapDef.boxes) {
            Tactical3DDraw.appendBoxVertices(grouped.getValue(box.material), box)
        }
        for (ramp in mapDef.ramps) {
            appendRampVertices(grouped.getValue(ramp.material), ramp)
        }

        for ((mat, list) in grouped) {
            if (list.isEmpty()) continue
            val arr = list.toFloatArray()
            val vbo = Tactical3DDraw.uploadVbo(arr)
            mapMeshes[mat] = TacticalMesh(vbo, arr.size / 8)
        }
        builtMapId = mapDef.id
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
        Tactical3DDraw.pushQuad(out, x0, y01, z1, x1, y11, z1, x1, y10, z0, x0, y00, z0, 0f, 0.92f, 0.35f, (x1 - x0) * 0.4f, (z1 - z0) * 0.4f)
        Tactical3DDraw.pushQuad(out, x0, 0f, z1, x1, 0f, z1, x1, y11, z1, x0, y01, z1, 0f, 0f, 1f, 1f, 1f)
        Tactical3DDraw.pushQuad(out, x1, 0f, z0, x0, 0f, z0, x0, y00, z0, x1, y10, z0, 0f, 0f, -1f, 1f, 1f)
        Tactical3DDraw.pushQuad(out, x0, 0f, z0, x0, 0f, z1, x0, y01, z1, x0, y00, z0, -1f, 0f, 0f, 1f, 1f)
        Tactical3DDraw.pushQuad(out, x1, 0f, z1, x1, 0f, z0, x1, y10, z0, x1, y11, z1, 1f, 0f, 0f, 1f, 1f)
    }
}
