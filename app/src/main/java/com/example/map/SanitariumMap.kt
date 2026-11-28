package com.example.map

import com.example.model.GameMapId
import com.example.model.Vec3
import kotlin.math.max
import kotlin.math.min

enum class MapMaterial {
    CONCRETE_WALL,
    HOSPITAL_TILE,
    ASPHALT_GROUND,
    WOOD_CRATE,
    RUSTED_METAL,
    DARK_ROOF,
    MEDICAL_BED,
    SANDBAG,
    CONTAINER_BLUE,
    CONTAINER_RED,
    BRICK_WALL,
    DESERT_SAND,
    SCHOOL_BUS
}

data class MapBox(
    val minX: Float,
    val minY: Float,
    val minZ: Float,
    val maxX: Float,
    val maxY: Float,
    val maxZ: Float,
    val material: MapMaterial,
    val uvScale: Float = 0.35f,
    val blocksMovement: Boolean = true,
    val blocksBullets: Boolean = true
)

data class MapRamp(
    val minX: Float,
    val maxX: Float,
    val minZ: Float,
    val maxZ: Float,
    val startY: Float,
    val endY: Float,
    val alongZ: Boolean,
    val material: MapMaterial = MapMaterial.CONCRETE_WALL
) {
    fun heightAt(x: Float, z: Float): Float? {
        if (x < minX || x > maxX || z < minZ || z > maxZ) return null
        val t = if (alongZ) {
            ((z - minZ) / (maxZ - minZ)).coerceIn(0f, 1f)
        } else {
            ((x - minX) / (maxX - minX)).coerceIn(0f, 1f)
        }
        return startY + (endY - startY) * t
    }
}

data class MapBeacon(
    val x: Float,
    val y: Float,
    val z: Float,
    val sx: Float,
    val sy: Float,
    val sz: Float,
    val r: Float,
    val g: Float,
    val b: Float,
    val flickers: Boolean = false
)

data class MapShadow(
    val x: Float,
    val z: Float,
    val sx: Float,
    val sz: Float,
    val alpha: Float = 0.38f
)

data class RayHit(
    val distance: Float,
    val point: Vec3,
    val normal: Vec3
)

class MapDefinition(
    val id: GameMapId,
    val arenaHalf: Float,
    val boxes: List<MapBox>,
    val ramps: List<MapRamp>,
    val blueSpawns: List<Vec3>,
    val redSpawns: List<Vec3>,
    val waypoints: List<Vec3>,
    val beacons: List<MapBeacon> = emptyList(),
    val shadows: List<MapShadow> = emptyList()
) {
    fun supportFloorAt(x: Float, z: Float, currentY: Float): Float {
        var bestY = 0f
        for (r in ramps) {
            val ry = r.heightAt(x, z)
            if (ry != null && ry <= currentY + 1.05f && ry > bestY) {
                bestY = ry
            }
        }
        for (b in boxes) {
            if (!b.blocksMovement) continue
            if (x >= b.minX - 0.25f && x <= b.maxX + 0.25f && z >= b.minZ - 0.25f && z <= b.maxZ + 0.25f) {
                if (b.maxY <= currentY + 0.85f && b.maxY > bestY) {
                    bestY = b.maxY
                }
            }
        }
        return bestY
    }

    fun resolveHorizontal(x: Float, y: Float, z: Float, radius: Float, height: Float): Pair<Float, Float> {
        var nx = x.coerceIn(-arenaHalf, arenaHalf)
        var nz = z.coerceIn(-arenaHalf, arenaHalf)
        val feetStep = y + 0.52f
        val headTop = y + height

        for (pass in 0 until 2) {
            for (b in boxes) {
                if (!b.blocksMovement) continue
                if (b.maxY <= feetStep || b.minY >= headTop) continue

                val closestX = nx.coerceIn(b.minX, b.maxX)
                val closestZ = nz.coerceIn(b.minZ, b.maxZ)
                val dx = nx - closestX
                val dz = nz - closestZ
                val distSq = dx * dx + dz * dz
                if (distSq < radius * radius) {
                    if (distSq > 1e-6f) {
                        val dist = kotlin.math.sqrt(distSq)
                        val push = radius - dist
                        nx += (dx / dist) * push
                        nz += (dz / dist) * push
                    } else {
                        val penLeft = nx - b.minX
                        val penRight = b.maxX - nx
                        val penFront = nz - b.minZ
                        val penBack = b.maxZ - nz
                        val m = min(min(penLeft, penRight), min(penFront, penBack))
                        when (m) {
                            penLeft -> nx = b.minX - radius
                            penRight -> nx = b.maxX + radius
                            penFront -> nz = b.minZ - radius
                            else -> nz = b.maxZ + radius
                        }
                    }
                }
            }
        }
        return nx.coerceIn(-arenaHalf, arenaHalf) to nz.coerceIn(-arenaHalf, arenaHalf)
    }

    fun raycast(origin: Vec3, dir: Vec3, maxDist: Float): RayHit? {
        var closestDist = maxDist
        var hitNormal = Vec3(0f, 1f, 0f)
        var found = false

        val invX = if (kotlin.math.abs(dir.x) > 1e-6f) 1f / dir.x else 1e9f
        val invY = if (kotlin.math.abs(dir.y) > 1e-6f) 1f / dir.y else 1e9f
        val invZ = if (kotlin.math.abs(dir.z) > 1e-6f) 1f / dir.z else 1e9f

        for (b in boxes) {
            if (!b.blocksBullets) continue
            val t1 = (b.minX - origin.x) * invX
            val t2 = (b.maxX - origin.x) * invX
            val t3 = (b.minY - origin.y) * invY
            val t4 = (b.maxY - origin.y) * invY
            val t5 = (b.minZ - origin.z) * invZ
            val t6 = (b.maxZ - origin.z) * invZ

            val tminX = min(t1, t2)
            val tmaxX = max(t1, t2)
            val tminY = min(t3, t4)
            val tmaxY = max(t3, t4)
            val tminZ = min(t5, t6)
            val tmaxZ = max(t5, t6)

            val tEnter = max(tminX, max(tminY, tminZ))
            val tExit = min(tmaxX, min(tmaxY, tmaxZ))

            if (tExit >= max(0f, tEnter) && tEnter in 0f..closestDist) {
                closestDist = tEnter
                found = true
                hitNormal = when (tEnter) {
                    tminX -> Vec3(if (dir.x > 0f) -1f else 1f, 0f, 0f)
                    tminY -> Vec3(0f, if (dir.y > 0f) -1f else 1f, 0f)
                    else -> Vec3(0f, 0f, if (dir.z > 0f) -1f else 1f)
                }
            }
        }

        if (!found) return null
        return RayHit(
            distance = closestDist,
            point = origin + dir * closestDist,
            normal = hitNormal
        )
    }

    fun hasLineOfSight(a: Vec3, b: Vec3): Boolean {
        val diff = b - a
        val dist = diff.length()
        if (dist < 0.05f) return true
        val dir = diff * (1f / dist)
        val hit = raycast(a, dir, dist - 0.15f)
        return hit == null
    }
}

object TacticalMaps {

    private val maps: Map<GameMapId, MapDefinition> by lazy {
        mapOf(
            GameMapId.SANITARIUM to buildSanitarium(),
            GameMapId.SHIPMENT to buildShipment(),
            GameMapId.NUKETOWN to buildNuketown(),
            GameMapId.FIRING_RANGE to buildFiringRange(),
            GameMapId.CROSSFIRE to buildCrossfire()
        )
    }

    fun get(id: GameMapId): MapDefinition = maps.getValue(id)

    private fun buildSanitarium(): MapDefinition {
        val boxes = buildList {
            add(MapBox(-34f, -0.5f, -34f, 34f, 0f, 34f, MapMaterial.ASPHALT_GROUND, 0.25f))
            add(MapBox(-28f, -0.02f, -29f, 28f, 0.02f, 2f, MapMaterial.HOSPITAL_TILE, 0.5f, blocksMovement = false, blocksBullets = false))

            // Outer Perimeter
            add(MapBox(-32.5f, 0f, -32.5f, 32.5f, 6.8f, -31.2f, MapMaterial.CONCRETE_WALL, 0.25f))
            add(MapBox(-32.5f, 0f, 31.2f, 32.5f, 6.8f, 32.5f, MapMaterial.CONCRETE_WALL, 0.25f))
            add(MapBox(-32.5f, 0f, -31.5f, -31.2f, 6.8f, 31.5f, MapMaterial.CONCRETE_WALL, 0.25f))
            add(MapBox(31.2f, 0f, -31.5f, 32.5f, 6.8f, 31.5f, MapMaterial.CONCRETE_WALL, 0.25f))

            // Main Facade
            add(MapBox(-28f, 0f, -2.5f, -18f, 7.2f, -1.7f, MapMaterial.CONCRETE_WALL, 0.35f))
            add(MapBox(-14f, 0f, -2.5f, -6f, 1.15f, -1.7f, MapMaterial.HOSPITAL_TILE, 0.45f))
            add(MapBox(-14f, 3.2f, -2.5f, -6f, 7.2f, -1.7f, MapMaterial.CONCRETE_WALL, 0.35f))
            add(MapBox(-6f, 3.3f, -2.5f, 6f, 7.2f, -1.7f, MapMaterial.CONCRETE_WALL, 0.35f))
            add(MapBox(6f, 0f, -2.5f, 14f, 1.15f, -1.7f, MapMaterial.HOSPITAL_TILE, 0.45f))
            add(MapBox(6f, 3.2f, -2.5f, 14f, 7.2f, -1.7f, MapMaterial.CONCRETE_WALL, 0.35f))
            add(MapBox(18f, 0f, -2.5f, 28f, 7.2f, -1.7f, MapMaterial.CONCRETE_WALL, 0.35f))

            // North & Side Building Walls
            add(MapBox(-28f, 0f, -28.6f, 28f, 7.4f, -27.8f, MapMaterial.CONCRETE_WALL, 0.35f))
            add(MapBox(-28.4f, 0f, -28f, -27.6f, 7.4f, -16f, MapMaterial.HOSPITAL_TILE, 0.4f))
            add(MapBox(-28.4f, 0f, -11f, -27.6f, 7.4f, -2f, MapMaterial.HOSPITAL_TILE, 0.4f))
            add(MapBox(27.6f, 0f, -28f, 28.4f, 7.4f, -16f, MapMaterial.HOSPITAL_TILE, 0.4f))
            add(MapBox(27.6f, 0f, -11f, 28.4f, 7.4f, -2f, MapMaterial.HOSPITAL_TILE, 0.4f))

            // Skylight Roof Beams
            add(MapBox(-28.4f, 7.1f, -28.4f, -10f, 7.6f, -1.7f, MapMaterial.DARK_ROOF, 0.25f))
            add(MapBox(10f, 7.1f, -28.4f, 28.4f, 7.6f, -1.7f, MapMaterial.DARK_ROOF, 0.25f))
            add(MapBox(-10f, 7.1f, -28.4f, 10f, 7.6f, -19f, MapMaterial.DARK_ROOF, 0.25f))
            add(MapBox(-10f, 7.1f, -8f, 10f, 7.6f, -1.7f, MapMaterial.DARK_ROOF, 0.25f))

            // 2F Balcony & Catwalks
            add(MapBox(-16f, 3.0f, -23f, 16f, 3.35f, -16.5f, MapMaterial.CONCRETE_WALL, 0.4f))
            add(MapBox(-14f, 3.35f, -17.0f, -3f, 4.35f, -16.55f, MapMaterial.RUSTED_METAL, 0.6f))
            add(MapBox(3f, 3.35f, -17.0f, 14f, 4.35f, -16.55f, MapMaterial.RUSTED_METAL, 0.6f))
            add(MapBox(-19f, 3.0f, -23f, -15.2f, 3.35f, -7f, MapMaterial.CONCRETE_WALL, 0.4f))
            add(MapBox(15.2f, 3.0f, -23f, 19f, 3.35f, -7f, MapMaterial.CONCRETE_WALL, 0.4f))

            // Atrium Pillars & Props
            for ((px, pz) in listOf(-8.5f to -13.5f, 8.5f to -13.5f, -8.5f to -7.0f, 8.5f to -7.0f)) {
                add(MapBox(px - 0.85f, 0f, pz - 0.85f, px + 0.85f, 7.1f, pz + 0.85f, MapMaterial.HOSPITAL_TILE, 0.45f))
            }
            add(MapBox(-3.6f, 0f, -11.4f, 3.6f, 1.15f, -9.8f, MapMaterial.HOSPITAL_TILE, 0.5f))
            add(MapBox(-13.5f, 0f, -15.5f, -11.0f, 0.95f, -14.2f, MapMaterial.MEDICAL_BED, 0.7f))
            add(MapBox(11.0f, 0f, -15.5f, 13.5f, 0.95f, -14.2f, MapMaterial.MEDICAL_BED, 0.7f))
            add(MapBox(-24.5f, 0f, -21.0f, -22.2f, 0.95f, -19.6f, MapMaterial.MEDICAL_BED, 0.7f))
            add(MapBox(22.2f, 0f, -21.0f, 24.5f, 0.95f, -19.6f, MapMaterial.MEDICAL_BED, 0.7f))

            // Ward Partition Walls
            add(MapBox(-19.5f, 0f, -27.8f, -18.8f, 3.0f, -19f, MapMaterial.HOSPITAL_TILE, 0.45f))
            add(MapBox(-19.5f, 0f, -14f, -18.8f, 3.0f, -6f, MapMaterial.HOSPITAL_TILE, 0.45f))
            add(MapBox(18.8f, 0f, -27.8f, 19.5f, 3.0f, -19f, MapMaterial.HOSPITAL_TILE, 0.45f))
            add(MapBox(18.8f, 0f, -14f, 19.5f, 3.0f, -6f, MapMaterial.HOSPITAL_TILE, 0.45f))

            add(MapBox(-24.5f, 0f, -9.5f, -22.5f, 1.55f, -7.5f, MapMaterial.WOOD_CRATE, 0.6f))
            add(MapBox(22.5f, 0f, -9.5f, 24.5f, 1.55f, -7.5f, MapMaterial.WOOD_CRATE, 0.6f))
            add(MapBox(-3.0f, 0f, -24.8f, 3.0f, 1.45f, -23.0f, MapMaterial.WOOD_CRATE, 0.6f))

            // South Courtyard
            add(MapBox(-2.8f, 0f, 10.5f, 2.8f, 1.15f, 16.0f, MapMaterial.CONCRETE_WALL, 0.4f))
            add(MapBox(-1.1f, 1.15f, 12.1f, 1.1f, 3.6f, 14.3f, MapMaterial.CONCRETE_WALL, 0.4f))
            add(MapBox(-18.5f, 0f, 10.0f, -13.5f, 2.25f, 13.0f, MapMaterial.RUSTED_METAL, 0.45f))
            add(MapBox(13.5f, 0f, 10.0f, 18.5f, 2.25f, 13.0f, MapMaterial.RUSTED_METAL, 0.45f))
            add(MapBox(-10.5f, 0f, 4.2f, -5.5f, 1.12f, 5.2f, MapMaterial.SANDBAG, 0.6f))
            add(MapBox(5.5f, 0f, 4.2f, 10.5f, 1.12f, 5.2f, MapMaterial.SANDBAG, 0.6f))
            add(MapBox(-25.5f, 0f, 18.0f, -21.5f, 1.6f, 21.0f, MapMaterial.WOOD_CRATE, 0.55f))
            add(MapBox(21.5f, 0f, 18.0f, 25.5f, 1.6f, 21.0f, MapMaterial.WOOD_CRATE, 0.55f))
            add(MapBox(-7.5f, 0f, 22.5f, 7.5f, 1.65f, 28.5f, MapMaterial.CONCRETE_WALL, 0.35f))
            add(MapBox(-7.5f, 1.65f, 22.5f, -2.5f, 2.65f, 23.1f, MapMaterial.SANDBAG, 0.6f))
            add(MapBox(2.5f, 1.65f, 22.5f, 7.5f, 2.65f, 23.1f, MapMaterial.SANDBAG, 0.6f))
        }
        val ramps = listOf(
            MapRamp(-19.0f, -15.2f, -7.0f, 2.5f, 3.35f, 0f, alongZ = true),
            MapRamp(15.2f, 19.0f, -7.0f, 2.5f, 3.35f, 0f, alongZ = true),
            MapRamp(-12.0f, -7.5f, 23.5f, 27.5f, 0f, 1.65f, alongZ = false),
            MapRamp(7.5f, 12.0f, 23.5f, 27.5f, 1.65f, 0f, alongZ = false)
        )
        val blueSpawns = listOf(
            Vec3(-12f, 0.05f, -25.8f), Vec3(-5f, 0.05f, -25.8f), Vec3(0f, 0.05f, -26.0f),
            Vec3(6f, 0.05f, -25.8f), Vec3(13f, 0.05f, -25.8f)
        )
        val redSpawns = listOf(
            Vec3(-16f, 0.05f, 27.5f), Vec3(-9f, 0.05f, 29.2f), Vec3(0f, 1.70f, 26.2f),
            Vec3(9f, 0.05f, 29.2f), Vec3(16f, 0.05f, 27.5f)
        )
        val waypoints = listOf(
            Vec3(0f, 0.05f, -22f), Vec3(-12f, 0.05f, -18f), Vec3(12f, 0.05f, -18f),
            Vec3(0f, 0.05f, -14f), Vec3(-5.5f, 0.05f, -5.5f), Vec3(5.5f, 0.05f, -5.5f),
            Vec3(0f, 0.05f, 1.5f), Vec3(-16f, 0.05f, 3.5f), Vec3(16f, 0.05f, 3.5f),
            Vec3(-24f, 0.05f, -14f), Vec3(24f, 0.05f, -14f), Vec3(-9f, 0.05f, 10f),
            Vec3(9f, 0.05f, 10f), Vec3(0f, 0.05f, 18.5f), Vec3(-16f, 0.05f, 17f),
            Vec3(16f, 0.05f, 17f), Vec3(0f, 1.70f, 25.5f), Vec3(-17f, 3.40f, -14f),
            Vec3(17f, 3.40f, -14f), Vec3(-7f, 3.40f, -18.5f), Vec3(7f, 3.40f, -18.5f)
        )
        val beacons = listOf(
            MapBeacon(-8.5f, 6.85f, -13.5f, 1.4f, 0.12f, 0.35f, 0.55f, 0.85f, 1.0f),
            MapBeacon(8.5f, 6.85f, -13.5f, 1.4f, 0.12f, 0.35f, 0.55f, 0.85f, 1.0f),
            MapBeacon(-23.5f, 6.85f, -14.0f, 0.35f, 0.14f, 1.2f, 1.0f, 0.14f, 0.12f, flickers = true),
            MapBeacon(23.5f, 6.85f, -14.0f, 0.35f, 0.14f, 1.2f, 1.0f, 0.14f, 0.12f, flickers = true),
            MapBeacon(0f, 3.25f, -1.9f, 2.6f, 0.14f, 0.18f, 1.0f, 0.42f, 0.12f)
        )
        val shadows = listOf(
            MapShadow(-16.0f, 11.5f, 5.8f, 3.8f, 0.42f),
            MapShadow(16.0f, 11.5f, 5.8f, 3.8f, 0.42f),
            MapShadow(0f, 13.2f, 6.8f, 6.8f, 0.38f)
        )
        return MapDefinition(GameMapId.SANITARIUM, 31.5f, boxes, ramps, blueSpawns, redSpawns, waypoints, beacons, shadows)
    }

    private fun buildShipment(): MapDefinition {
        val boxes = buildList {
            add(MapBox(-25f, -0.5f, -25f, 25f, 0f, 25f, MapMaterial.ASPHALT_GROUND, 0.3f))
            // Harbor Perimeter Concrete Walls
            add(MapBox(-24f, 0f, -24f, 24f, 5.6f, -22.8f, MapMaterial.CONCRETE_WALL, 0.3f))
            add(MapBox(-24f, 0f, 22.8f, 24f, 5.6f, 24f, MapMaterial.CONCRETE_WALL, 0.3f))
            add(MapBox(-24f, 0f, -23f, -22.8f, 5.6f, 23f, MapMaterial.CONCRETE_WALL, 0.3f))
            add(MapBox(22.8f, 0f, -23f, 24f, 5.6f, 23f, MapMaterial.CONCRETE_WALL, 0.3f))

            // Four Double-Stacked Cargo Container Quadrants
            // NW Quadrant
            add(MapBox(-13.5f, 0f, -13.5f, -6.0f, 2.8f, -7.2f, MapMaterial.CONTAINER_BLUE, 0.35f))
            add(MapBox(-13.2f, 2.8f, -13.2f, -6.3f, 5.5f, -7.5f, MapMaterial.CONTAINER_RED, 0.35f))
            // NE Quadrant
            add(MapBox(6.0f, 0f, -13.5f, 13.5f, 2.8f, -7.2f, MapMaterial.CONTAINER_RED, 0.35f))
            add(MapBox(6.3f, 2.8f, -13.2f, 13.2f, 5.5f, -7.5f, MapMaterial.RUSTED_METAL, 0.35f))
            // SW Quadrant
            add(MapBox(-13.5f, 0f, 7.2f, -6.0f, 2.8f, 13.5f, MapMaterial.CONTAINER_RED, 0.35f))
            add(MapBox(-13.2f, 2.8f, 7.5f, -6.3f, 5.5f, 13.2f, MapMaterial.CONTAINER_BLUE, 0.35f))
            // SE Quadrant
            add(MapBox(6.0f, 0f, 7.2f, 13.5f, 2.8f, 13.5f, MapMaterial.CONTAINER_BLUE, 0.35f))
            add(MapBox(6.3f, 2.8f, 7.5f, 13.2f, 5.5f, 13.2f, MapMaterial.CONTAINER_RED, 0.35f))

            // Central Forklift & Crate Clusters (tight peek angles!)
            add(MapBox(-2.2f, 0f, -2.2f, 2.2f, 1.55f, 2.2f, MapMaterial.WOOD_CRATE, 0.55f))
            add(MapBox(-1.2f, 1.55f, -1.2f, 1.2f, 2.65f, 1.2f, MapMaterial.WOOD_CRATE, 0.6f))

            // Side Yard Barriers & Barrels/Crates
            add(MapBox(-19.5f, 0f, -3.2f, -15.5f, 2.6f, 3.2f, MapMaterial.RUSTED_METAL, 0.4f))
            add(MapBox(15.5f, 0f, -3.2f, 19.5f, 2.6f, 3.2f, MapMaterial.RUSTED_METAL, 0.4f))
            add(MapBox(-3.5f, 0f, -17.5f, 3.5f, 1.35f, -15.5f, MapMaterial.SANDBAG, 0.6f))
            add(MapBox(-3.5f, 0f, 15.5f, 3.5f, 1.35f, 17.5f, MapMaterial.SANDBAG, 0.6f))

            // Corner Forklift / Crate Ramps
            add(MapBox(-19.5f, 0f, -19.5f, -16.5f, 1.5f, -16.5f, MapMaterial.WOOD_CRATE, 0.55f))
            add(MapBox(16.5f, 0f, 16.5f, 19.5f, 1.5f, 19.5f, MapMaterial.WOOD_CRATE, 0.55f))
        }
        val ramps = emptyList<MapRamp>()
        val blueSpawns = listOf(
            Vec3(-14f, 0.05f, -19.5f), Vec3(-7f, 0.05f, -19.8f), Vec3(0f, 0.05f, -20.2f),
            Vec3(7f, 0.05f, -19.8f), Vec3(14f, 0.05f, -19.5f)
        )
        val redSpawns = listOf(
            Vec3(-14f, 0.05f, 19.5f), Vec3(-7f, 0.05f, 19.8f), Vec3(0f, 0.05f, 20.2f),
            Vec3(7f, 0.05f, 19.8f), Vec3(14f, 0.05f, 19.5f)
        )
        val waypoints = listOf(
            Vec3(0f, 0.05f, -12f), Vec3(0f, 0.05f, 12f),
            Vec3(-4.2f, 0.05f, -4.2f), Vec3(4.2f, 0.05f, -4.2f),
            Vec3(-4.2f, 0.05f, 4.2f), Vec3(4.2f, 0.05f, 4.2f),
            Vec3(-14f, 0.05f, 0f), Vec3(14f, 0.05f, 0f),
            Vec3(-20.5f, 0.05f, -9f), Vec3(20.5f, 0.05f, 9f),
            Vec3(-20.5f, 0.05f, 9f), Vec3(20.5f, 0.05f, -9f)
        )
        val beacons = listOf(
            MapBeacon(-9.8f, 5.55f, -10.3f, 1.6f, 0.14f, 0.3f, 1.0f, 0.58f, 0.14f),
            MapBeacon(9.8f, 5.55f, 10.3f, 1.6f, 0.14f, 0.3f, 1.0f, 0.58f, 0.14f)
        )
        val shadows = listOf(
            MapShadow(-9.75f, -10.35f, 8.2f, 6.8f, 0.42f),
            MapShadow(9.75f, -10.35f, 8.2f, 6.8f, 0.42f),
            MapShadow(-9.75f, 10.35f, 8.2f, 6.8f, 0.42f),
            MapShadow(9.75f, 10.35f, 8.2f, 6.8f, 0.42f)
        )
        return MapDefinition(GameMapId.SHIPMENT, 22.5f, boxes, ramps, blueSpawns, redSpawns, waypoints, beacons, shadows)
    }

    private fun buildNuketown(): MapDefinition {
        val boxes = buildList {
            // Desert Backyard Sand + Central Cul-De-Sac Asphalt Street
            add(MapBox(-32f, -0.5f, -32f, 32f, 0f, 32f, MapMaterial.DESERT_SAND, 0.28f))
            add(MapBox(-29f, -0.02f, -11.5f, 29f, 0.02f, 11.5f, MapMaterial.ASPHALT_GROUND, 0.25f, blocksMovement = false, blocksBullets = false))

            // Outer Perimeter Fence / Desert Walls
            add(MapBox(-30.8f, 0f, -30.8f, 30.8f, 4.8f, -29.6f, MapMaterial.CONCRETE_WALL, 0.3f))
            add(MapBox(-30.8f, 0f, 29.6f, 30.8f, 4.8f, 30.8f, MapMaterial.CONCRETE_WALL, 0.3f))
            add(MapBox(-30.8f, 0f, -30f, -29.6f, 4.8f, 30f, MapMaterial.WOOD_CRATE, 0.35f))
            add(MapBox(29.6f, 0f, -30f, 30.8f, 4.8f, 30f, MapMaterial.WOOD_CRATE, 0.35f))

            // BLUE HOUSE (North, z = -23..-12)
            // Front Wall (left + doorway gap -3.5..3.5 + right)
            add(MapBox(-11f, 0f, -12.6f, -3.5f, 3.2f, -11.8f, MapMaterial.BRICK_WALL, 0.4f))
            add(MapBox(3.5f, 0f, -12.6f, 11f, 3.2f, -11.8f, MapMaterial.BRICK_WALL, 0.4f))
            add(MapBox(-3.5f, 2.7f, -12.6f, 3.5f, 6.2f, -11.8f, MapMaterial.BRICK_WALL, 0.4f))
            // Back Wall & Side Walls
            add(MapBox(-11f, 0f, -23.4f, -4f, 6.2f, -22.6f, MapMaterial.BRICK_WALL, 0.4f))
            add(MapBox(4f, 0f, -23.4f, 11f, 6.2f, -22.6f, MapMaterial.BRICK_WALL, 0.4f))
            add(MapBox(-11.4f, 0f, -23f, -10.6f, 6.2f, -12f, MapMaterial.BRICK_WALL, 0.4f))
            add(MapBox(10.6f, 0f, -23f, 11.4f, 6.2f, -12f, MapMaterial.BRICK_WALL, 0.4f))
            // 2nd Floor Sniper Balcony & Parapet
            add(MapBox(-10.8f, 2.95f, -17.5f, 7.2f, 3.3f, -11.2f, MapMaterial.CONCRETE_WALL, 0.4f))
            add(MapBox(-10.8f, 2.95f, -23f, 7.2f, 3.3f, -17.5f, MapMaterial.CONCRETE_WALL, 0.4f))
            add(MapBox(-10.8f, 3.3f, -11.5f, -2.5f, 4.35f, -11.1f, MapMaterial.WOOD_CRATE, 0.55f))
            add(MapBox(2.5f, 3.3f, -11.5f, 10.8f, 4.35f, -11.1f, MapMaterial.WOOD_CRATE, 0.55f))
            add(MapBox(-11.4f, 6.0f, -23.4f, 11.4f, 6.5f, -11.8f, MapMaterial.DARK_ROOF, 0.3f))

            // RED HOUSE (South, z = 12..23)
            add(MapBox(-11f, 0f, 11.8f, -3.5f, 3.2f, 12.6f, MapMaterial.HOSPITAL_TILE, 0.4f))
            add(MapBox(3.5f, 0f, 11.8f, 11f, 3.2f, 12.6f, MapMaterial.HOSPITAL_TILE, 0.4f))
            add(MapBox(-3.5f, 2.7f, 11.8f, 3.5f, 6.2f, 12.6f, MapMaterial.HOSPITAL_TILE, 0.4f))
            add(MapBox(-11f, 0f, 22.6f, -4f, 6.2f, 23.4f, MapMaterial.HOSPITAL_TILE, 0.4f))
            add(MapBox(4f, 0f, 22.6f, 11f, 6.2f, 23.4f, MapMaterial.HOSPITAL_TILE, 0.4f))
            add(MapBox(-11.4f, 0f, 12f, -10.6f, 6.2f, 23f, MapMaterial.HOSPITAL_TILE, 0.4f))
            add(MapBox(10.6f, 0f, 12f, 11.4f, 6.2f, 23f, MapMaterial.HOSPITAL_TILE, 0.4f))
            add(MapBox(-7.2f, 2.95f, 11.2f, 10.8f, 3.3f, 17.5f, MapMaterial.CONCRETE_WALL, 0.4f))
            add(MapBox(-7.2f, 2.95f, 17.5f, 10.8f, 3.3f, 23f, MapMaterial.CONCRETE_WALL, 0.4f))
            add(MapBox(-10.8f, 3.3f, 11.1f, -2.5f, 4.35f, 11.5f, MapMaterial.WOOD_CRATE, 0.55f))
            add(MapBox(2.5f, 3.3f, 11.1f, 10.8f, 4.35f, 11.5f, MapMaterial.WOOD_CRATE, 0.55f))
            add(MapBox(-11.4f, 6.0f, 11.8f, 11.4f, 6.5f, 23.4f, MapMaterial.DARK_ROOF, 0.3f))

            // CENTRAL STREET: Iconic School Bus & Armored Truck + Cars/Sandbags
            add(MapBox(-8.5f, 0f, -2.2f, 1.5f, 2.65f, 1.6f, MapMaterial.SCHOOL_BUS, 0.45f))
            add(MapBox(5.5f, 0f, -1.8f, 12.2f, 2.55f, 3.8f, MapMaterial.RUSTED_METAL, 0.45f))
            add(MapBox(-19.5f, 0f, -2.0f, -14.5f, 1.45f, 2.2f, MapMaterial.CONTAINER_BLUE, 0.45f))
            add(MapBox(17.5f, 0f, -5.5f, 22.0f, 1.45f, -2.5f, MapMaterial.WOOD_CRATE, 0.55f))
            add(MapBox(-22.0f, 0f, 4.0f, -17.0f, 1.15f, 5.2f, MapMaterial.SANDBAG, 0.6f))
            add(MapBox(16.0f, 0f, 6.0f, 21.0f, 1.15f, 7.2f, MapMaterial.SANDBAG, 0.6f))
        }
        val ramps = listOf(
            // Blue House Stair Ramp (East interior x: 7.2..10.5, z: -22..-14, Y: 0 -> 3.3)
            MapRamp(7.2f, 10.5f, -22.0f, -14.0f, 0f, 3.3f, alongZ = true, material = MapMaterial.WOOD_CRATE),
            // Red House Stair Ramp (West interior x: -10.5..-7.2, z: 14..22, Y: 3.3 -> 0)
            MapRamp(-10.5f, -7.2f, 14.0f, 22.0f, 3.3f, 0f, alongZ = true, material = MapMaterial.WOOD_CRATE)
        )
        val blueSpawns = listOf(
            Vec3(-16f, 0.05f, -26.5f), Vec3(-6f, 0.05f, -26.5f), Vec3(0f, 0.05f, -26.8f),
            Vec3(6f, 0.05f, -26.5f), Vec3(16f, 0.05f, -26.5f)
        )
        val redSpawns = listOf(
            Vec3(-16f, 0.05f, 26.5f), Vec3(-6f, 0.05f, 26.5f), Vec3(0f, 0.05f, 26.8f),
            Vec3(6f, 0.05f, 26.5f), Vec3(16f, 0.05f, 26.5f)
        )
        val waypoints = listOf(
            Vec3(0f, 0.05f, -18f), Vec3(0f, 0.05f, 18f),
            Vec3(0f, 3.35f, -13.5f), Vec3(0f, 3.35f, 13.5f),
            Vec3(3.5f, 0.05f, -5.5f), Vec3(-3.5f, 0.05f, 5.5f),
            Vec3(-13f, 0.05f, -6f), Vec3(15f, 0.05f, -6f),
            Vec3(-13f, 0.05f, 6f), Vec3(15f, 0.05f, 6f),
            Vec3(-24f, 0.05f, 0f), Vec3(24f, 0.05f, 0f)
        )
        val shadows = listOf(
            MapShadow(-3.5f, -0.3f, 10.8f, 4.4f, 0.44f),
            MapShadow(8.8f, 1.0f, 7.2f, 6.2f, 0.40f)
        )
        return MapDefinition(GameMapId.NUKETOWN, 29.5f, boxes, ramps, blueSpawns, redSpawns, waypoints, emptyList(), shadows)
    }

    private fun buildFiringRange(): MapDefinition {
        val boxes = buildList {
            add(MapBox(-34f, -0.5f, -34f, 34f, 0f, 34f, MapMaterial.DESERT_SAND, 0.25f))
            // Perimeter Compound Walls
            add(MapBox(-32.5f, 0f, -32.5f, 32.5f, 5.2f, -31.2f, MapMaterial.CONCRETE_WALL, 0.28f))
            add(MapBox(-32.5f, 0f, 31.2f, 32.5f, 5.2f, 32.5f, MapMaterial.CONCRETE_WALL, 0.28f))
            add(MapBox(-32.5f, 0f, -31.5f, -31.2f, 5.2f, 31.5f, MapMaterial.CONCRETE_WALL, 0.28f))
            add(MapBox(31.2f, 0f, -31.5f, 32.5f, 5.2f, 31.5f, MapMaterial.CONCRETE_WALL, 0.28f))

            // Central Elevated Sniper Watchtower (Y = 3.2f)
            add(MapBox(-3.6f, 3.0f, -3.6f, 3.6f, 3.35f, 3.6f, MapMaterial.WOOD_CRATE, 0.45f))
            // 4 Tower Support Pillars
            for ((px, pz) in listOf(-3.2f to -3.2f, 3.2f to -3.2f, -3.2f to 3.2f, 3.2f to 3.2f)) {
                add(MapBox(px - 0.35f, 0f, pz - 0.35f, px + 0.35f, 3.0f, pz + 0.35f, MapMaterial.RUSTED_METAL, 0.5f))
            }
            // Watchtower Sandbag Parapets + Roof Canopy
            add(MapBox(-3.6f, 3.35f, -3.6f, 3.6f, 4.3f, -3.15f, MapMaterial.SANDBAG, 0.6f))
            add(MapBox(-3.6f, 3.35f, 3.15f, 3.6f, 4.3f, 3.6f, MapMaterial.SANDBAG, 0.6f))
            add(MapBox(-3.6f, 3.35f, -3.1f, -3.15f, 4.3f, 3.1f, MapMaterial.SANDBAG, 0.6f))
            add(MapBox(-3.8f, 6.1f, -3.8f, 3.8f, 6.45f, 3.8f, MapMaterial.DARK_ROOF, 0.3f))

            // West CQB Wooden Shoot-House Maze
            add(MapBox(-24f, 0f, -12f, -12f, 3.1f, -11.2f, MapMaterial.BRICK_WALL, 0.4f))
            add(MapBox(-24f, 0f, 11.2f, -12f, 3.1f, 12f, MapMaterial.BRICK_WALL, 0.4f))
            add(MapBox(-24.4f, 0f, -12f, -23.6f, 3.1f, -3f, MapMaterial.WOOD_CRATE, 0.45f))
            add(MapBox(-24.4f, 0f, 3f, -23.6f, 3.1f, 12f, MapMaterial.WOOD_CRATE, 0.45f))
            add(MapBox(-12.4f, 0f, -12f, -11.6f, 3.1f, -3.5f, MapMaterial.WOOD_CRATE, 0.45f))
            add(MapBox(-12.4f, 0f, 3.5f, -11.6f, 3.1f, 12f, MapMaterial.WOOD_CRATE, 0.45f))
            add(MapBox(-19f, 0f, -1.2f, -17f, 1.55f, 1.2f, MapMaterial.WOOD_CRATE, 0.6f))

            // East Trailer, Range Target Berms & Trenches
            add(MapBox(14f, 0f, -12f, 22f, 2.75f, -8.5f, MapMaterial.CONTAINER_RED, 0.4f))
            add(MapBox(14f, 0f, 8.5f, 22f, 2.75f, 12f, MapMaterial.CONTAINER_BLUE, 0.4f))
            add(MapBox(12f, 0f, -2.5f, 17f, 1.25f, 2.5f, MapMaterial.SANDBAG, 0.55f))
            add(MapBox(24f, 0f, -4.5f, 26f, 2.3f, 4.5f, MapMaterial.RUSTED_METAL, 0.5f))

            // North & South Firing Line Sandbag Bunkers
            add(MapBox(-10f, 0f, -21f, -3f, 1.2f, -19.5f, MapMaterial.SANDBAG, 0.6f))
            add(MapBox(3f, 0f, -21f, 10f, 1.2f, -19.5f, MapMaterial.SANDBAG, 0.6f))
            add(MapBox(-10f, 0f, 19.5f, -3f, 1.2f, 21f, MapMaterial.SANDBAG, 0.6f))
            add(MapBox(3f, 0f, 19.5f, 10f, 1.2f, 21f, MapMaterial.SANDBAG, 0.6f))
        }
        val ramps = listOf(
            // Metal stairs up to Watchtower East side (x: 3.6..9.5, z: -1.6..1.6)
            MapRamp(3.6f, 9.5f, -1.6f, 1.6f, 3.35f, 0f, alongZ = false, material = MapMaterial.RUSTED_METAL)
        )
        val blueSpawns = listOf(
            Vec3(-14f, 0.05f, -26.5f), Vec3(-6f, 0.05f, -26.5f), Vec3(0f, 0.05f, -27.0f),
            Vec3(6f, 0.05f, -26.5f), Vec3(14f, 0.05f, -26.5f)
        )
        val redSpawns = listOf(
            Vec3(-14f, 0.05f, 26.5f), Vec3(-6f, 0.05f, 26.5f), Vec3(0f, 0.05f, 27.0f),
            Vec3(6f, 0.05f, 26.5f), Vec3(14f, 0.05f, 26.5f)
        )
        val waypoints = listOf(
            Vec3(0f, 3.40f, 0f), Vec3(10.5f, 0.05f, 0f),
            Vec3(-18f, 0.05f, -6f), Vec3(-18f, 0.05f, 6f),
            Vec3(-28f, 0.05f, 0f), Vec3(18f, 0.05f, -5f),
            Vec3(18f, 0.05f, 5f), Vec3(-6f, 0.05f, -15f),
            Vec3(6f, 0.05f, -15f), Vec3(-6f, 0.05f, 15f),
            Vec3(6f, 0.05f, 15f)
        )
        val shadows = listOf(
            MapShadow(0f, 0f, 8.2f, 8.2f, 0.44f),
            MapShadow(18f, -10.25f, 8.6f, 4.2f, 0.38f),
            MapShadow(18f, 10.25f, 8.6f, 4.2f, 0.38f)
        )
        return MapDefinition(GameMapId.FIRING_RANGE, 31.5f, boxes, ramps, blueSpawns, redSpawns, waypoints, emptyList(), shadows)
    }

    private fun buildCrossfire(): MapDefinition {
        val boxes = buildList {
            // War-Torn Urban Main Boulevard (Asphalt street + sandy curbs)
            add(MapBox(-36f, -0.5f, -36f, 36f, 0f, 36f, MapMaterial.ASPHALT_GROUND, 0.25f))
            add(MapBox(-35f, -0.02f, -35f, -9.5f, 0.02f, 35f, MapMaterial.DESERT_SAND, 0.3f, blocksMovement = false, blocksBullets = false))
            add(MapBox(9.5f, -0.02f, -35f, 35f, 0.02f, 35f, MapMaterial.DESERT_SAND, 0.3f, blocksMovement = false, blocksBullets = false))

            // Outer City Ruin Perimeter
            add(MapBox(-34.8f, 0f, -34.8f, 34.8f, 6.2f, -33.5f, MapMaterial.CONCRETE_WALL, 0.25f))
            add(MapBox(-34.8f, 0f, 33.5f, 34.8f, 6.2f, 34.8f, MapMaterial.CONCRETE_WALL, 0.25f))
            add(MapBox(-34.8f, 0f, -34f, -33.5f, 6.2f, 34f, MapMaterial.BRICK_WALL, 0.25f))
            add(MapBox(33.5f, 0f, -34f, 34.8f, 6.2f, 34f, MapMaterial.BRICK_WALL, 0.25f))

            // WEST RUINED SHOPS & 2F SNIPER HOTEL (x = -26..-10)
            add(MapBox(-10.8f, 0f, -20f, -10.0f, 3.2f, -12f, MapMaterial.BRICK_WALL, 0.38f))
            add(MapBox(-10.8f, 0f, -6f, -10.0f, 3.2f, 5f, MapMaterial.BRICK_WALL, 0.38f))
            add(MapBox(-10.8f, 0f, 11f, -10.0f, 3.2f, 20f, MapMaterial.BRICK_WALL, 0.38f))
            // 2F Balcony Floor & Window Cover overlooking street
            add(MapBox(-22f, 3.0f, -16f, -10.2f, 3.35f, 12f, MapMaterial.CONCRETE_WALL, 0.4f))
            add(MapBox(-10.8f, 3.35f, -14f, -10.1f, 4.35f, -4f, MapMaterial.SANDBAG, 0.6f))
            add(MapBox(-10.8f, 3.35f, 2f, -10.1f, 4.35f, 10f, MapMaterial.SANDBAG, 0.6f))
            add(MapBox(-22.5f, 0f, -16f, -21.7f, 6.5f, 12f, MapMaterial.CONCRETE_WALL, 0.35f))

            // EAST RUINED CAFE & 2F APARTMENTS (x = 10..26)
            add(MapBox(10.0f, 0f, -20f, 10.8f, 3.2f, -11f, MapMaterial.CONCRETE_WALL, 0.38f))
            add(MapBox(10.0f, 0f, -5f, 10.8f, 3.2f, 6f, MapMaterial.CONCRETE_WALL, 0.38f))
            add(MapBox(10.0f, 0f, 12f, 10.8f, 3.2f, 20f, MapMaterial.CONCRETE_WALL, 0.38f))
            add(MapBox(10.2f, 3.0f, -12f, 22f, 3.35f, 16f, MapMaterial.CONCRETE_WALL, 0.4f))
            add(MapBox(10.1f, 3.35f, -10f, 10.8f, 4.35f, -2f, MapMaterial.SANDBAG, 0.6f))
            add(MapBox(10.1f, 3.35f, 4f, 10.8f, 4.35f, 14f, MapMaterial.SANDBAG, 0.6f))
            add(MapBox(21.7f, 0f, -12f, 22.5f, 6.5f, 16f, MapMaterial.BRICK_WALL, 0.35f))

            // CENTRAL STREET WARZONE COVER (Wrecked Buses, Concrete Jersey Barriers & Crates)
            add(MapBox(-6.2f, 0f, -11.5f, 0.5f, 2.65f, -6.5f, MapMaterial.SCHOOL_BUS, 0.45f))
            add(MapBox(-0.5f, 0f, 6.5f, 6.2f, 2.55f, 11.5f, MapMaterial.RUSTED_METAL, 0.45f))
            add(MapBox(-4.5f, 0f, -0.8f, 4.5f, 1.15f, 0.8f, MapMaterial.SANDBAG, 0.6f))
            add(MapBox(-6.8f, 0f, -22.0f, -2.2f, 1.25f, -20.5f, MapMaterial.CONCRETE_WALL, 0.45f))
            add(MapBox(2.2f, 0f, 20.5f, 6.8f, 1.25f, 22.0f, MapMaterial.CONCRETE_WALL, 0.45f))
            add(MapBox(-29f, 0f, -2f, -25.5f, 1.7f, 2f, MapMaterial.WOOD_CRATE, 0.55f))
            add(MapBox(25.5f, 0f, -2f, 29f, 1.7f, 2f, MapMaterial.WOOD_CRATE, 0.55f))
        }
        val ramps = listOf(
            // West Building Ramp (z: -21..-16, x: -21..-16, Y: 0 -> 3.35)
            MapRamp(-21.0f, -16.0f, -21.5f, -16.0f, 0f, 3.35f, alongZ = true),
            // East Building Ramp (z: 16..21.5, x: 16..21, Y: 3.35 -> 0)
            MapRamp(16.0f, 21.0f, 16.0f, 21.5f, 3.35f, 0f, alongZ = true)
        )
        val blueSpawns = listOf(
            Vec3(-14f, 0.05f, -28.5f), Vec3(-6f, 0.05f, -29.0f), Vec3(0f, 0.05f, -29.5f),
            Vec3(6f, 0.05f, -29.0f), Vec3(14f, 0.05f, -28.5f)
        )
        val redSpawns = listOf(
            Vec3(-14f, 0.05f, 28.5f), Vec3(-6f, 0.05f, 29.0f), Vec3(0f, 0.05f, 29.5f),
            Vec3(6f, 0.05f, 29.0f), Vec3(14f, 0.05f, 28.5f)
        )
        val waypoints = listOf(
            Vec3(0f, 0.05f, -18f), Vec3(0f, 0.05f, 18f),
            Vec3(4.5f, 0.05f, -8f), Vec3(-4.5f, 0.05f, 8f),
            Vec3(-15f, 0.05f, -9f), Vec3(-15f, 0.05f, 8f),
            Vec3(15f, 0.05f, -9f), Vec3(15f, 0.05f, 8f),
            Vec3(-14f, 3.40f, -6f), Vec3(14f, 3.40f, 6f),
            Vec3(-28f, 0.05f, 0f), Vec3(28f, 0.05f, 0f)
        )
        val beacons = listOf(
            MapBeacon(-3.0f, 2.75f, -9.0f, 1.2f, 0.14f, 0.4f, 1.0f, 0.42f, 0.12f, flickers = true),
            MapBeacon(3.0f, 2.65f, 9.0f, 1.2f, 0.14f, 0.4f, 1.0f, 0.42f, 0.12f, flickers = true)
        )
        val shadows = listOf(
            MapShadow(-2.85f, -9.0f, 7.6f, 5.8f, 0.44f),
            MapShadow(2.85f, 9.0f, 7.6f, 5.8f, 0.44f)
        )
        return MapDefinition(GameMapId.CROSSFIRE, 33.5f, boxes, ramps, blueSpawns, redSpawns, waypoints, beacons, shadows)
    }
}

// Preserved facade for Sanitarium default compatibility & existing unit tests
object SanitariumMap {
    private val def: MapDefinition get() = TacticalMaps.get(GameMapId.SANITARIUM)
    val ARENA_HALF: Float get() = def.arenaHalf
    val boxes: List<MapBox> get() = def.boxes
    val ramps: List<MapRamp> get() = def.ramps
    val blueSpawns: List<Vec3> get() = def.blueSpawns
    val redSpawns: List<Vec3> get() = def.redSpawns
    val waypoints: List<Vec3> get() = def.waypoints

    fun supportFloorAt(x: Float, z: Float, currentY: Float): Float = def.supportFloorAt(x, z, currentY)
    fun resolveHorizontal(x: Float, y: Float, z: Float, radius: Float, height: Float): Pair<Float, Float> =
        def.resolveHorizontal(x, y, z, radius, height)
    fun raycast(origin: Vec3, dir: Vec3, maxDist: Float): RayHit? = def.raycast(origin, dir, maxDist)
    fun hasLineOfSight(a: Vec3, b: Vec3): Boolean = def.hasLineOfSight(a, b)
}
