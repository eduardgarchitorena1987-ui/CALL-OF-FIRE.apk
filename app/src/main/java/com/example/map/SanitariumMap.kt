package com.example.map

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
    SANDBAG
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
    val alongZ: Boolean, // true = slopes from minZ (startY) to maxZ (endY); false = along X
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

data class RayHit(
    val distance: Float,
    val point: Vec3,
    val normal: Vec3
)

object SanitariumMap {

    const val ARENA_HALF = 31.5f

    val boxes: List<MapBox> = buildList {
        // 1. Ground Floor Slab
        add(MapBox(-34f, -0.5f, -34f, 34f, 0f, 34f, MapMaterial.ASPHALT_GROUND, 0.25f))
        // Inner Sanitarium Tiled Atrium & Ward Floor (slightly raised paper-thin visual slab)
        add(MapBox(-28f, -0.02f, -29f, 28f, 0.02f, 2f, MapMaterial.HOSPITAL_TILE, 0.5f, blocksMovement = false, blocksBullets = false))

        // 2. Outer Asylum Perimeter Walls
        add(MapBox(-32.5f, 0f, -32.5f, 32.5f, 6.8f, -31.2f, MapMaterial.CONCRETE_WALL, 0.25f)) // North
        add(MapBox(-32.5f, 0f, 31.2f, 32.5f, 6.8f, 32.5f, MapMaterial.CONCRETE_WALL, 0.25f))   // South
        add(MapBox(-32.5f, 0f, -31.5f, -31.2f, 6.8f, 31.5f, MapMaterial.CONCRETE_WALL, 0.25f)) // West
        add(MapBox(31.2f, 0f, -31.5f, 32.5f, 6.8f, 31.5f, MapMaterial.CONCRETE_WALL, 0.25f))   // East

        // 3. Main Sanitarium Facade (Z = -2, dividing Indoor North from Outdoor South Courtyard)
        // Left wall segment
        add(MapBox(-28f, 0f, -2.5f, -18f, 7.2f, -1.7f, MapMaterial.CONCRETE_WALL, 0.35f))
        // Left-center wall with doorway gap (-18..-14 open) and window cutout (-14..-6)
        add(MapBox(-14f, 0f, -2.5f, -6f, 1.15f, -1.7f, MapMaterial.HOSPITAL_TILE, 0.45f))
        add(MapBox(-14f, 3.2f, -2.5f, -6f, 7.2f, -1.7f, MapMaterial.CONCRETE_WALL, 0.35f))
        // Center main entrance archway (-6..6 open doorway, lintel above 3.2f)
        add(MapBox(-6f, 3.3f, -2.5f, 6f, 7.2f, -1.7f, MapMaterial.CONCRETE_WALL, 0.35f))
        // Right-center wall with window cutout (6..14)
        add(MapBox(6f, 0f, -2.5f, 14f, 1.15f, -1.7f, MapMaterial.HOSPITAL_TILE, 0.45f))
        add(MapBox(6f, 3.2f, -2.5f, 14f, 7.2f, -1.7f, MapMaterial.CONCRETE_WALL, 0.35f))
        // Right facade segment (gap at 14..18)
        add(MapBox(18f, 0f, -2.5f, 28f, 7.2f, -1.7f, MapMaterial.CONCRETE_WALL, 0.35f))

        // 4. Sanitarium North Back Wall (Z = -28)
        add(MapBox(-28f, 0f, -28.6f, 28f, 7.4f, -27.8f, MapMaterial.CONCRETE_WALL, 0.35f))
        // West & East Sanitarium Outer Building Walls (with side courtyard gaps)
        add(MapBox(-28.4f, 0f, -28f, -27.6f, 7.4f, -16f, MapMaterial.HOSPITAL_TILE, 0.4f))
        add(MapBox(-28.4f, 0f, -11f, -27.6f, 7.4f, -2f, MapMaterial.HOSPITAL_TILE, 0.4f))
        add(MapBox(27.6f, 0f, -28f, 28.4f, 7.4f, -16f, MapMaterial.HOSPITAL_TILE, 0.4f))
        add(MapBox(27.6f, 0f, -11f, 28.4f, 7.4f, -2f, MapMaterial.HOSPITAL_TILE, 0.4f))

        // 5. Roof Beams / Partial Asylum Ceiling (leaves dramatic skylight over central Atrium)
        add(MapBox(-28.4f, 7.1f, -28.4f, -10f, 7.6f, -1.7f, MapMaterial.DARK_ROOF, 0.25f))
        add(MapBox(10f, 7.1f, -28.4f, 28.4f, 7.6f, -1.7f, MapMaterial.DARK_ROOF, 0.25f))
        add(MapBox(-10f, 7.1f, -28.4f, 10f, 7.6f, -19f, MapMaterial.DARK_ROOF, 0.25f))
        add(MapBox(-10f, 7.1f, -8f, 10f, 7.6f, -1.7f, MapMaterial.DARK_ROOF, 0.25f))

        // 6. Second-Floor Observation Balcony / Sniper Catwalk (Y = 3.2f)
        // North overlook deck
        add(MapBox(-16f, 3.0f, -23f, 16f, 3.35f, -16.5f, MapMaterial.CONCRETE_WALL, 0.4f))
        // North balcony parapet railing (chest-high cover for snipers)
        add(MapBox(-14f, 3.35f, -17.0f, -3f, 4.35f, -16.55f, MapMaterial.RUSTED_METAL, 0.6f))
        add(MapBox(3f, 3.35f, -17.0f, 14f, 4.35f, -16.55f, MapMaterial.RUSTED_METAL, 0.6f))
        // West catwalk linking ramp to north balcony
        add(MapBox(-19f, 3.0f, -23f, -15.2f, 3.35f, -7f, MapMaterial.CONCRETE_WALL, 0.4f))
        // East catwalk linking ramp to north balcony
        add(MapBox(15.2f, 3.0f, -23f, 19f, 3.35f, -7f, MapMaterial.CONCRETE_WALL, 0.4f))

        // 7. Central Atrium Ground-Floor Pillars & Hospital Props
        val pillarCoords = listOf(-8.5f to -13.5f, 8.5f to -13.5f, -8.5f to -7.0f, 8.5f to -7.0f)
        for ((px, pz) in pillarCoords) {
            add(MapBox(px - 0.85f, 0f, pz - 0.85f, px + 0.85f, 7.1f, pz + 0.85f, MapMaterial.HOSPITAL_TILE, 0.45f))
        }
        // Reception Desk in Atrium Center
        add(MapBox(-3.6f, 0f, -11.4f, 3.6f, 1.15f, -9.8f, MapMaterial.HOSPITAL_TILE, 0.5f))
        // Overturned Medical Gurneys / Beds
        add(MapBox(-13.5f, 0f, -15.5f, -11.0f, 0.95f, -14.2f, MapMaterial.MEDICAL_BED, 0.7f))
        add(MapBox(11.0f, 0f, -15.5f, 13.5f, 0.95f, -14.2f, MapMaterial.MEDICAL_BED, 0.7f))
        add(MapBox(-24.5f, 0f, -21.0f, -22.2f, 0.95f, -19.6f, MapMaterial.MEDICAL_BED, 0.7f))
        add(MapBox(22.2f, 0f, -21.0f, 24.5f, 0.95f, -19.6f, MapMaterial.MEDICAL_BED, 0.7f))

        // 8. West & East Ward Partition Walls (Close-quarters shotgun lanes!)
        add(MapBox(-19.5f, 0f, -27.8f, -18.8f, 3.0f, -19f, MapMaterial.HOSPITAL_TILE, 0.45f))
        add(MapBox(-19.5f, 0f, -14f, -18.8f, 3.0f, -6f, MapMaterial.HOSPITAL_TILE, 0.45f))
        add(MapBox(18.8f, 0f, -27.8f, 19.5f, 3.0f, -19f, MapMaterial.HOSPITAL_TILE, 0.45f))
        add(MapBox(18.8f, 0f, -14f, 19.5f, 3.0f, -6f, MapMaterial.HOSPITAL_TILE, 0.45f))

        // Crate stacks inside wings
        add(MapBox(-24.5f, 0f, -9.5f, -22.5f, 1.55f, -7.5f, MapMaterial.WOOD_CRATE, 0.6f))
        add(MapBox(22.5f, 0f, -9.5f, 24.5f, 1.55f, -7.5f, MapMaterial.WOOD_CRATE, 0.6f))
        add(MapBox(-3.0f, 0f, -24.8f, 3.0f, 1.45f, -23.0f, MapMaterial.WOOD_CRATE, 0.6f))

        // 9. South Courtyard Tactical Cover (Fountain, Guard Platform, Military Crates, Ambulance Hulks)
        // Central Courtyard Broken Fountain / Monument
        add(MapBox(-2.8f, 0f, 10.5f, 2.8f, 1.15f, 16.0f, MapMaterial.CONCRETE_WALL, 0.4f))
        add(MapBox(-1.1f, 1.15f, 12.1f, 1.1f, 3.6f, 14.3f, MapMaterial.CONCRETE_WALL, 0.4f))

        // West & East Courtyard Rusted Ambulance / Armored Hulks
        add(MapBox(-18.5f, 0f, 10.0f, -13.5f, 2.25f, 13.0f, MapMaterial.RUSTED_METAL, 0.45f))
        add(MapBox(13.5f, 0f, 10.0f, 18.5f, 2.25f, 13.0f, MapMaterial.RUSTED_METAL, 0.45f))

        // Sandbag & Jersey Barriers in Courtyard Lanes
        add(MapBox(-10.5f, 0f, 4.2f, -5.5f, 1.12f, 5.2f, MapMaterial.SANDBAG, 0.6f))
        add(MapBox(5.5f, 0f, 4.2f, 10.5f, 1.12f, 5.2f, MapMaterial.SANDBAG, 0.6f))
        add(MapBox(-25.5f, 0f, 18.0f, -21.5f, 1.6f, 21.0f, MapMaterial.WOOD_CRATE, 0.55f))
        add(MapBox(21.5f, 0f, 18.0f, 25.5f, 1.6f, 21.0f, MapMaterial.WOOD_CRATE, 0.55f))

        // South Sniper Guard Platform (Y = 1.65f)
        add(MapBox(-7.5f, 0f, 22.5f, 7.5f, 1.65f, 28.5f, MapMaterial.CONCRETE_WALL, 0.35f))
        add(MapBox(-7.5f, 1.65f, 22.5f, -2.5f, 2.65f, 23.1f, MapMaterial.SANDBAG, 0.6f))
        add(MapBox(2.5f, 1.65f, 22.5f, 7.5f, 2.65f, 23.1f, MapMaterial.SANDBAG, 0.6f))
    }

    val ramps: List<MapRamp> = listOf(
        // West Wing Ramp leading up to 2nd Floor West Catwalk (Z: 2.5 -> -7.0, Y: 0 -> 3.35)
        MapRamp(minX = -19.0f, maxX = -15.2f, minZ = -7.0f, maxZ = 2.5f, startY = 3.35f, endY = 0f, alongZ = true),
        // East Wing Ramp leading up to 2nd Floor East Catwalk (Z: 2.5 -> -7.0, Y: 0 -> 3.35)
        MapRamp(minX = 15.2f, maxX = 19.0f, minZ = -7.0f, maxZ = 2.5f, startY = 3.35f, endY = 0f, alongZ = true),
        // South Guardhouse West Ramp (X: -12.0 -> -7.5, Y: 0 -> 1.65)
        MapRamp(minX = -12.0f, maxX = -7.5f, minZ = 23.5f, maxZ = 27.5f, startY = 0f, endY = 1.65f, alongZ = false),
        // South Guardhouse East Ramp (X: 7.5 -> 12.0, Y: 1.65 -> 0)
        MapRamp(minX = 7.5f, maxX = 12.0f, minZ = 23.5f, maxZ = 27.5f, startY = 1.65f, endY = 0f, alongZ = false)
    )

    val blueSpawns: List<Vec3> = listOf(
        Vec3(-12f, 0.05f, -25.8f),
        Vec3(-5f, 0.05f, -25.8f),
        Vec3(0f, 0.05f, -26.0f),
        Vec3(6f, 0.05f, -25.8f),
        Vec3(13f, 0.05f, -25.8f)
    )

    val redSpawns: List<Vec3> = listOf(
        Vec3(-16f, 0.05f, 27.5f),
        Vec3(-9f, 0.05f, 29.2f),
        Vec3(0f, 1.70f, 26.2f),
        Vec3(9f, 0.05f, 29.2f),
        Vec3(16f, 0.05f, 27.5f)
    )

    // Tactical navigation waypoints across the Sanitarium
    val waypoints: List<Vec3> = listOf(
        Vec3(0f, 0.05f, -22f),     // 0: North Atrium Back
        Vec3(-12f, 0.05f, -18f),   // 1: NW Atrium
        Vec3(12f, 0.05f, -18f),    // 2: NE Atrium
        Vec3(0f, 0.05f, -14f),     // 3: Atrium Center North
        Vec3(-5.5f, 0.05f, -5.5f), // 4: Atrium South-West
        Vec3(5.5f, 0.05f, -5.5f),  // 5: Atrium South-East
        Vec3(0f, 0.05f, 1.5f),     // 6: Main Door Threshold
        Vec3(-16f, 0.05f, 3.5f),   // 7: West Facade Door
        Vec3(16f, 0.05f, 3.5f),    // 8: East Facade Door
        Vec3(-24f, 0.05f, -14f),   // 9: West Isolation Ward
        Vec3(24f, 0.05f, -14f),    // 10: East Lab Ward
        Vec3(-9f, 0.05f, 10f),     // 11: Courtyard NW
        Vec3(9f, 0.05f, 10f),      // 12: Courtyard NE
        Vec3(0f, 0.05f, 18.5f),    // 13: Courtyard South Center
        Vec3(-16f, 0.05f, 17f),    // 14: Courtyard West Ambulance
        Vec3(16f, 0.05f, 17f),     // 15: Courtyard East Ambulance
        Vec3(0f, 1.70f, 25.5f),    // 16: South Sniper Platform
        Vec3(-17f, 3.40f, -14f),   // 17: 2F West Catwalk
        Vec3(17f, 3.40f, -14f),    // 18: 2F East Catwalk
        Vec3(-7f, 3.40f, -18.5f),  // 19: 2F North Balcony West
        Vec3(7f, 3.40f, -18.5f)    // 20: 2F North Balcony East
    )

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
        var nx = x.coerceIn(-ARENA_HALF, ARENA_HALF)
        var nz = z.coerceIn(-ARENA_HALF, ARENA_HALF)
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
        return nx.coerceIn(-ARENA_HALF, ARENA_HALF) to nz.coerceIn(-ARENA_HALF, ARENA_HALF)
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
