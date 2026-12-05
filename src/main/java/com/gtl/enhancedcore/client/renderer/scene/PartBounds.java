package com.gtl.enhancedcore.client.renderer.scene;

import net.minecraft.world.phys.AABB;

import java.util.ArrayList;
import java.util.List;

/** Conservative world-space bounds made of convex pieces; used for frustum culling only. */
public final class PartBounds {

    private sealed interface Piece {
        void extend(double[] box);
    }

    private record Box(double minX, double minY, double minZ, double maxX, double maxY, double maxZ) implements Piece {
        @Override
        public void extend(double[] box) {
            box[0] = Math.min(box[0], minX);
            box[1] = Math.min(box[1], minY);
            box[2] = Math.min(box[2], minZ);
            box[3] = Math.max(box[3], maxX);
            box[4] = Math.max(box[4], maxY);
            box[5] = Math.max(box[5], maxZ);
        }
    }

    private record Sphere(double x, double y, double z, double radius) implements Piece {
        @Override
        public void extend(double[] box) {
            box[0] = Math.min(box[0], x - radius);
            box[1] = Math.min(box[1], y - radius);
            box[2] = Math.min(box[2], z - radius);
            box[3] = Math.max(box[3], x + radius);
            box[4] = Math.max(box[4], y + radius);
            box[5] = Math.max(box[5], z + radius);
        }
    }

    private final List<Piece> pieces;

    private PartBounds(List<Piece> pieces) {
        this.pieces = pieces;
    }

    public static PartBounds box(double minX, double minY, double minZ, double maxX, double maxY, double maxZ) {
        return new PartBounds(List.of(new Box(Math.min(minX, maxX), Math.min(minY, maxY), Math.min(minZ, maxZ),
                Math.max(minX, maxX), Math.max(minY, maxY), Math.max(minZ, maxZ))));
    }

    public static PartBounds box(AABB box) {
        return box(box.minX, box.minY, box.minZ, box.maxX, box.maxY, box.maxZ);
    }

    public static PartBounds sphere(double x, double y, double z, double radius) {
        return new PartBounds(List.of(new Sphere(x, y, z, radius)));
    }

    public static PartBounds union(PartBounds... bounds) {
        List<Piece> all = new ArrayList<>();
        for (PartBounds bound : bounds) {
            all.addAll(bound.pieces);
        }
        return new PartBounds(List.copyOf(all));
    }

    /** False when a piece is not finite or a sphere radius is negative; such parts are never drawn. */
    public boolean valid() {
        if (pieces.isEmpty()) {
            return false;
        }
        for (Piece piece : pieces) {
            if (piece instanceof Box box) {
                if (!finite(box.minX, box.minY, box.minZ, box.maxX, box.maxY, box.maxZ)) {
                    return false;
                }
            } else if (piece instanceof Sphere sphere) {
                if (!finite(sphere.x, sphere.y, sphere.z, sphere.radius) || sphere.radius < 0) {
                    return false;
                }
            }
        }
        return true;
    }

    /** World-space AABB enclosing every piece. */
    public AABB enclosing() {
        double[] box = {Double.MAX_VALUE, Double.MAX_VALUE, Double.MAX_VALUE,
                -Double.MAX_VALUE, -Double.MAX_VALUE, -Double.MAX_VALUE};
        for (Piece piece : pieces) {
            piece.extend(box);
        }
        return new AABB(box[0], box[1], box[2], box[3], box[4], box[5]);
    }

    private static boolean finite(double... values) {
        for (double value : values) {
            if (!Double.isFinite(value)) {
                return false;
            }
        }
        return true;
    }
}
