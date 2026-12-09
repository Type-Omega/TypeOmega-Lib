package com.typeomega.lib.preview;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.VoxelShape;

import org.jetbrains.annotations.Nullable;

import java.util.Collection;
import java.util.Set;

/**
 * Sparse 3D DDA raycaster over a multiblock preview's occupied block positions.
 */
public final class PreviewRaycaster {

    private static final double EPSILON = 1e-6;

    private PreviewRaycaster() {}

    /** Computes the enclosing integer-aligned AABB of all positions in {@code core}, or {@code null} if empty. */
    public static @Nullable AABB boundsOf(Collection<BlockPos> core) {
        if (core.isEmpty()) return null;
        int minX = Integer.MAX_VALUE;
        int minY = Integer.MAX_VALUE;
        int minZ = Integer.MAX_VALUE;
        int maxX = Integer.MIN_VALUE;
        int maxY = Integer.MIN_VALUE;
        int maxZ = Integer.MIN_VALUE;
        for (BlockPos pos : core) {
            int x = pos.getX();
            int y = pos.getY();
            int z = pos.getZ();
            if (x < minX) minX = x;
            if (y < minY) minY = y;
            if (z < minZ) minZ = z;
            if (x > maxX) maxX = x;
            if (y > maxY) maxY = y;
            if (z > maxZ) maxZ = z;
        }
        return new AABB(minX, minY, minZ, maxX + 1.0, maxY + 1.0, maxZ + 1.0);
    }

    /**
     * Traces the segment {@code [start, end]} against only the voxels present in {@code core}, using Amanatides-Woo
     * 3D DDA clipped to {@code bounds} so empty space around sparse megastructures is skipped in O(1) / O(distance).
     */
    public static @Nullable BlockHitResult trace(BlockGetter world, Set<BlockPos> core, @Nullable AABB bounds,
                                                 Vec3 start, Vec3 end) {
        if (core.isEmpty() || bounds == null) return null;

        // EN: Clip the ray segment to the structure's AABB so misses outside the box exit immediately.
        // PT: Recorta o segmento de raio contra a AABB da estrutura para que erros fora da caixa saiam na hora.
        // ZH: 将射线裁剪到结构的包围盒内，盒外未命中可立即返回。
        double tEnter = 0.0;
        double tExit = 1.0;
        double dx = end.x - start.x;
        double dy = end.y - start.y;
        double dz = end.z - start.z;

        double[] range = clipAxis(start.x, dx, bounds.minX, bounds.maxX, tEnter, tExit);
        if (range == null) return null;
        range = clipAxis(start.y, dy, bounds.minY, bounds.maxY, range[0], range[1]);
        if (range == null) return null;
        range = clipAxis(start.z, dz, bounds.minZ, bounds.maxZ, range[0], range[1]);
        if (range == null) return null;

        tEnter = Math.max(0.0, range[0] - EPSILON);
        tExit = Math.min(1.0, range[1] + EPSILON);
        if (tEnter > tExit) return null;

        double curX = start.x + dx * tEnter;
        double curY = start.y + dy * tEnter;
        double curZ = start.z + dz * tEnter;

        int vx = (int) Math.floor(curX);
        int vy = (int) Math.floor(curY);
        int vz = (int) Math.floor(curZ);

        int stepX = dx > 0 ? 1 : (dx < 0 ? -1 : 0);
        int stepY = dy > 0 ? 1 : (dy < 0 ? -1 : 0);
        int stepZ = dz > 0 ? 1 : (dz < 0 ? -1 : 0);

        double tDeltaX = stepX == 0 ? Double.POSITIVE_INFINITY : Math.abs(1.0 / dx);
        double tDeltaY = stepY == 0 ? Double.POSITIVE_INFINITY : Math.abs(1.0 / dy);
        double tDeltaZ = stepZ == 0 ? Double.POSITIVE_INFINITY : Math.abs(1.0 / dz);

        double tMaxX = stepX == 0 ? Double.POSITIVE_INFINITY :
                tEnter + ((stepX > 0 ? (vx + 1.0 - curX) : (curX - vx)) / Math.abs(dx));
        double tMaxY = stepY == 0 ? Double.POSITIVE_INFINITY :
                tEnter + ((stepY > 0 ? (vy + 1.0 - curY) : (curY - vy)) / Math.abs(dy));
        double tMaxZ = stepZ == 0 ? Double.POSITIVE_INFINITY :
                tEnter + ((stepZ > 0 ? (vz + 1.0 - curZ) : (curZ - vz)) / Math.abs(dz));

        BlockPos.MutableBlockPos cursor = new BlockPos.MutableBlockPos();
        BlockHitResult bestHit = null;
        double bestDistSq = Double.MAX_VALUE;
        double rayLenSq = dx * dx + dy * dy + dz * dz;

        int maxSteps = (int) (Math.ceil(bounds.getXsize()) + Math.ceil(bounds.getYsize()) +
                Math.ceil(bounds.getZsize())) + 8;

        for (int step = 0; step < maxSteps; step++) {
            cursor.set(vx, vy, vz);
            if (core.contains(cursor)) {
                BlockState state = world.getBlockState(cursor);
                if (!state.isAir()) {
                    VoxelShape shape = state.getShape(world, cursor);
                    BlockHitResult hit = world.clipWithInteractionOverride(start, end, cursor.immutable(), shape,
                            state);
                    if (hit != null && hit.getType() != HitResult.Type.MISS) {
                        double distSq = hit.getLocation().distanceToSqr(start);
                        if (distSq < bestDistSq) {
                            bestDistSq = distSq;
                            bestHit = hit;
                        }
                    }
                }
            }

            double tNext = Math.min(tMaxX, Math.min(tMaxY, tMaxZ));
            if (tNext > tExit) break;
            if (bestHit != null && tNext * tNext * rayLenSq > bestDistSq + EPSILON) break;

            if (tMaxX <= tMaxY && tMaxX <= tMaxZ) {
                vx += stepX;
                tMaxX += tDeltaX;
            } else if (tMaxY <= tMaxZ) {
                vy += stepY;
                tMaxY += tDeltaY;
            } else {
                vz += stepZ;
                tMaxZ += tDeltaZ;
            }
        }
        return bestHit;
    }

    private static double @Nullable [] clipAxis(double origin, double dir, double minB, double maxB, double t0,
                                                double t1) {
        if (Math.abs(dir) < 1e-12) {
            return (origin >= minB && origin <= maxB) ? new double[] { t0, t1 } : null;
        }
        double inv = 1.0 / dir;
        double a = (minB - origin) * inv;
        double b = (maxB - origin) * inv;
        if (a > b) {
            double tmp = a;
            a = b;
            b = tmp;
        }
        double n0 = Math.max(t0, a);
        double n1 = Math.min(t1, b);
        return n0 <= n1 ? new double[] { n0, n1 } : null;
    }
}
