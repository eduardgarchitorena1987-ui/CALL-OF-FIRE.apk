package com.example.renderer

import android.opengl.GLES30
import android.opengl.GLSurfaceView
import android.opengl.Matrix
import com.example.map.MapMaterial
import com.example.model.CombatantSnapshot
import com.example.model.GameSettings
import com.example.model.OperatorSkin
import com.example.model.OperatorTier
import com.example.model.ResolvedWeaponAppearance
import com.example.model.Stance
import com.example.model.Team
import com.example.model.WeaponCategory
import com.example.model.WeaponFinishTier
import com.example.model.WeaponSkin
import com.example.model.WeaponType
import javax.microedition.khronos.egl.EGLConfig
import javax.microedition.khronos.opengles.GL10
import kotlin.math.max
import kotlin.math.sin

class LobbyPreviewRenderer(
    private val mode: PreviewMode
) : GLSurfaceView.Renderer {

    enum class PreviewMode {
        OPERATOR_AND_WEAPON,
        WEAPON_ONLY
    }

    @Volatile var operatorSkin: OperatorSkin = OperatorSkin.GHOST_ETERNAL
    @Volatile var operatorTier: OperatorTier = OperatorTier.MYTHIC
    @Volatile var team: Team = Team.BLUE
    @Volatile var appearance: ResolvedWeaponAppearance = GameSettings().resolveWeaponAppearance(WeaponType.M4)
    @Volatile var sniperSkin: WeaponSkin = WeaponSkin.SNIPER_LOTUS_FLAMES
    @Volatile var shotgunSkin: WeaponSkin = WeaponSkin.SHOTGUN_GLORIOUS_BLAZE
    @Volatile var karambitSkin: WeaponSkin = WeaponSkin.KARAMBIT_CRIMSON_CLAW
    @Volatile var saberSkin: WeaponSkin = WeaponSkin.SABER_KYBER_CYAN
    @Volatile var userYawDeg: Float = 0f
    @Volatile var userPitchDeg: Float = 0f

    private var program = 0
    private lateinit var shaders: TacticalShaderBindings
    private lateinit var meshes: TacticalMeshBank

    private var materialTextures: Map<MapMaterial, Int> = emptyMap()
    private var weaponSkinTextures: Map<WeaponSkin, Int> = emptyMap()
    private var categoryWeaponTextures: Map<WeaponCategory, Int> = emptyMap()
    private var soldierArmorTexture = 0
    private var whiteTexture = 0

    private val projMatrix = FloatArray(16)
    private val viewMatrix = FloatArray(16)
    private val vpMatrix = FloatArray(16)
    private val modelMatrix = FloatArray(16)
    private val mvpMatrix = FloatArray(16)
    private val weaponParentMatrix = FloatArray(16)

    private var surfaceWidth = 1280
    private var surfaceHeight = 720
    private var lastNs = System.nanoTime()
    private var animTime = 0f

    override fun onSurfaceCreated(gl: GL10?, config: EGLConfig?) {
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
        lastNs = System.nanoTime()
    }

    override fun onSurfaceChanged(gl: GL10?, width: Int, height: Int) {
        surfaceWidth = max(1, width)
        surfaceHeight = max(1, height)
        GLES30.glViewport(0, 0, surfaceWidth, surfaceHeight)
    }

    override fun onDrawFrame(gl: GL10?) {
        if (program == 0 || !::meshes.isInitialized || !::shaders.isInitialized) return
        val nowNs = System.nanoTime()
        val dt = ((nowNs - lastNs) * 1e-9f).coerceIn(0.001f, 0.06f)
        lastNs = nowNs
        animTime += dt

        val aspect = surfaceWidth.toFloat() / surfaceHeight.toFloat()
        GLES30.glViewport(0, 0, surfaceWidth, surfaceHeight)

        if (mode == PreviewMode.OPERATOR_AND_WEAPON) {
            drawOperatorLobbyScene(aspect)
        } else {
            drawWeaponShowcaseScene(aspect)
        }
    }

    private fun drawOperatorLobbyScene(aspect: Float) {
        val op = operatorSkin
        val (glR, glG, glB) = op.glowRgb
        val app = appearance

        GLES30.glClearColor(0.055f, 0.072f, 0.105f, 1.0f)
        GLES30.glClear(GLES30.GL_COLOR_BUFFER_BIT or GLES30.GL_DEPTH_BUFFER_BIT)
        GLES30.glUseProgram(program)

        val camX = 0f
        val camY = 1.24f
        val camZ = 3.08f
        Matrix.perspectiveM(projMatrix, 0, 42f, aspect, 0.1f, 65f)
        Matrix.setLookAtM(viewMatrix, 0, camX, camY, camZ, 0f, 1.00f, 0f, 0f, 1f, 0f)
        Matrix.multiplyMM(vpMatrix, 0, projMatrix, 0, viewMatrix, 0)

        GLES30.glUniform3f(shaders.uCamPosLoc, camX, camY, camZ)
        GLES30.glUniform1i(shaders.uFogEnabledLoc, 1)
        GLES30.glUniform3f(shaders.uFogColorLoc, 0.055f, 0.072f, 0.105f)
        GLES30.glUniform1f(shaders.uMuzzleStrengthLoc, 0f)
        GLES30.glUniform1i(shaders.uIsViewmodelLoc, 0)
        GLES30.glUniform1i(shaders.uTexLoc, 0)

        // 1. Warzone Concrete Floor & Hangar Backdrop Blocks
        val floorTex = materialTextures[MapMaterial.ASPHALT_GROUND] ?: whiteTexture
        val wallTex = materialTextures[MapMaterial.CONCRETE_WALL] ?: whiteTexture
        val crateTex = materialTextures[MapMaterial.CONTAINER_BLUE] ?: whiteTexture
        GLES30.glUniform1f(shaders.uSpecStrengthLoc, 0.25f)
        GLES30.glUniform1i(shaders.uUnlitLoc, 0)

        GLES30.glBindTexture(GLES30.GL_TEXTURE_2D, floorTex)
        drawWorldBox(0f, -0.05f, -2f, 24f, 0.10f, 24f, 0f, 0f, 0.42f, 0.46f, 0.52f, 1f, meshes.unitCube)

        GLES30.glBindTexture(GLES30.GL_TEXTURE_2D, wallTex)
        drawWorldBox(-4.8f, 1.4f, -6.2f, 3.8f, 3.0f, 1.2f, 14f, 0f, 0.34f, 0.38f, 0.44f, 1f, meshes.unitCube)
        drawWorldBox(4.8f, 1.6f, -6.6f, 4.2f, 3.4f, 1.2f, -16f, 0f, 0.32f, 0.36f, 0.42f, 1f, meshes.unitCube)
        drawWorldBox(0f, 2.2f, -11f, 16f, 5.2f, 1.4f, 0f, 0f, 0.24f, 0.28f, 0.36f, 1f, meshes.unitCube)

        GLES30.glBindTexture(GLES30.GL_TEXTURE_2D, crateTex)
        drawWorldBox(-2.9f, 0.55f, -3.5f, 1.3f, 1.1f, 1.3f, 22f, 0f, 0.46f, 0.50f, 0.56f, 1f, meshes.chamferedBox)
        drawWorldBox(3.1f, 0.42f, -3.1f, 1.1f, 0.85f, 1.1f, -26f, 0f, 0.48f, 0.44f, 0.38f, 1f, meshes.chamferedBox)

        // 2. Tactical Pedestal Platform + Glowing Operator Ring
        GLES30.glBindTexture(GLES30.GL_TEXTURE_2D, whiteTexture)
        drawWorldBox(0f, 0.03f, 0f, 1.26f, 0.06f, 1.26f, animTime * 8f, 0f, 0.12f, 0.14f, 0.18f, 1f, meshes.cylinder)
        GLES30.glUniform1i(shaders.uUnlitLoc, 1)
        val ringPulse = 0.72f + 0.28f * sin(animTime * 2.8f)
        drawWorldBox(0f, 0.062f, 0f, 1.32f, 0.015f, 1.32f, 0f, 0f, glR * ringPulse, glG * ringPulse, glB * ringPulse, 0.90f, meshes.cylinder)
        drawWorldBox(0f, 0.064f, 0f, 1.16f, 0.016f, 1.16f, 0f, 0f, 0.06f, 0.08f, 0.12f, 1f, meshes.cylinder)
        GLES30.glUniform1i(shaders.uUnlitLoc, 0)

        // 3. Articulated 3D Operator Holding Equipped 3D Firearm
        val idleYaw = sin(animTime * 0.9f) * 4.5f
        val snap = CombatantSnapshot(
            id = 0,
            name = "",
            team = team,
            isBot = false,
            isLocalPlayer = true,
            x = 0f,
            y = 0.07f,
            z = 0f,
            yawDeg = 16f + userYawDeg + idleYaw,
            pitchDeg = userPitchDeg.coerceIn(-12f, 12f),
            stance = Stance.STANDING,
            weapon = app.weapon,
            hp = 100,
            maxHp = 100,
            alive = true,
            kills = 0,
            deaths = 0,
            assists = 0,
            headshots = 0,
            walkPhase = 0f,
            muzzleFlashTimer = 0f,
            isAds = false,
            operatorSkin = op
        )

        GLES30.glUniform1f(shaders.uSpecStrengthLoc, 0.78f)
        Tactical3DDraw.drawArticulatedSoldier(
            c = snap,
            appearance = app,
            opTier = operatorTier,
            vpMatrix = vpMatrix,
            shaders = shaders,
            meshes = meshes,
            soldierArmorTexture = soldierArmorTexture,
            skinTex = resolveWeaponTexId(app),
            whiteTexture = whiteTexture,
            pulseTime = animTime * 3.8f,
            worldBoxFn = { cx, cy, cz, sx, sy, sz, yawDeg, pitchDeg, r, g, b, a, mesh ->
                drawWorldBox(cx, cy, cz, sx, sy, sz, yawDeg, pitchDeg, r, g, b, a, mesh)
            }
        )
    }

    private fun drawWeaponShowcaseScene(aspect: Float) {
        val app = appearance
        val (glR, glG, glB) = app.glowRgb

        GLES30.glClearColor(0.042f, 0.055f, 0.082f, 1.0f)
        GLES30.glClear(GLES30.GL_COLOR_BUFFER_BIT or GLES30.GL_DEPTH_BUFFER_BIT)
        GLES30.glUseProgram(program)

        val camX = 0f
        val camY = 0.14f
        val camZ = 0.92f
        Matrix.perspectiveM(projMatrix, 0, 40f, aspect, 0.05f, 25f)
        Matrix.setLookAtM(viewMatrix, 0, camX, camY, camZ, 0f, 0.01f, 0f, 0f, 1f, 0f)
        Matrix.multiplyMM(vpMatrix, 0, projMatrix, 0, viewMatrix, 0)

        GLES30.glUniform3f(shaders.uCamPosLoc, camX, camY, camZ)
        GLES30.glUniform1i(shaders.uFogEnabledLoc, 0)
        GLES30.glUniform1f(shaders.uMuzzleStrengthLoc, 0f)
        GLES30.glUniform1i(shaders.uIsViewmodelLoc, 0)
        GLES30.glUniform1i(shaders.uTexLoc, 0)

        // Subtle glowing vault disc under floating 3D firearm
        GLES30.glBindTexture(GLES30.GL_TEXTURE_2D, whiteTexture)
        GLES30.glUniform1i(shaders.uUnlitLoc, 1)
        val pulse = 0.72f + 0.28f * sin(animTime * 2.8f)
        drawWorldBox(0f, -0.22f, 0f, 0.78f, 0.010f, 0.78f, 0f, 0f, glR * 0.45f * pulse, glG * 0.45f * pulse, glB * 0.45f * pulse, 0.75f, meshes.cylinder)
        drawWorldBox(0f, -0.215f, 0f, 0.68f, 0.011f, 0.68f, 0f, 0f, 0.05f, 0.06f, 0.09f, 1f, meshes.cylinder)
        GLES30.glUniform1i(shaders.uUnlitLoc, 0)

        // Center weapon at its midpoint so 360° drag spin orbits smoothly around center of mass
        val centerOffsetZ = when (app.weapon.category) {
            WeaponCategory.SNIPER -> 0.30f
            WeaponCategory.LMG, WeaponCategory.MARKSMAN -> 0.26f
            WeaponCategory.MELEE -> if (app.weapon == WeaponType.KARAMBIT) 0.04f else 0.34f
            else -> 0.22f
        }
        val showcaseScale = when (app.weapon.category) {
            WeaponCategory.SNIPER -> 0.66f
            WeaponCategory.LMG, WeaponCategory.MARKSMAN -> 0.75f
            WeaponCategory.MELEE -> if (app.weapon == WeaponType.KARAMBIT) 1.55f else 0.72f
            else -> 0.88f
        }
        val turntableDeg = animTime * 16f

        Matrix.setIdentityM(weaponParentMatrix, 0)
        Matrix.rotateM(weaponParentMatrix, 0, 74f + userYawDeg + turntableDeg, 0f, 1f, 0f)
        Matrix.rotateM(weaponParentMatrix, 0, userPitchDeg.coerceIn(-45f, 45f) + 6f, 1f, 0f, 0f)
        Matrix.scaleM(weaponParentMatrix, 0, showcaseScale, showcaseScale, showcaseScale)
        Matrix.translateM(weaponParentMatrix, 0, 0f, 0.01f, centerOffsetZ)

        Tactical3DDraw.drawRigidWeapon(
            parentMatrix = weaponParentMatrix,
            vpMatrix = vpMatrix,
            shaders = shaders,
            meshes = meshes,
            appearance = app,
            skinTex = resolveWeaponTexId(app),
            whiteTexture = whiteTexture,
            pulseTime = animTime * 3.8f,
            isShowcase = true
        )
    }

    private fun resolveWeaponTexId(app: ResolvedWeaponAppearance): Int {
        val weapon = app.weapon
        if (app.tier == WeaponFinishTier.MYTHIC) {
            if (weapon == WeaponType.DL_Q33) {
                return weaponSkinTextures[sniperSkin] ?: categoryWeaponTextures[weapon.category] ?: whiteTexture
            }
            if (weapon == WeaponType.KRM_262) {
                return weaponSkinTextures[shotgunSkin] ?: categoryWeaponTextures[weapon.category] ?: whiteTexture
            }
            if (weapon == WeaponType.KARAMBIT) {
                return weaponSkinTextures[karambitSkin] ?: categoryWeaponTextures[weapon.category] ?: whiteTexture
            }
            if (weapon == WeaponType.STAR_SABER) {
                return weaponSkinTextures[saberSkin] ?: categoryWeaponTextures[weapon.category] ?: whiteTexture
            }
        }
        return categoryWeaponTextures[weapon.category] ?: whiteTexture
    }

    private fun drawWorldBox(
        cx: Float, cy: Float, cz: Float,
        sx: Float, sy: Float, sz: Float,
        yawDeg: Float, pitchDeg: Float,
        r: Float, g: Float, b: Float, a: Float,
        mesh: TacticalMesh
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
}
