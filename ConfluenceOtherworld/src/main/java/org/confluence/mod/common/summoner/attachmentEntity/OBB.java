package org.confluence.mod.common.summoner.attachmentEntity;

import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.joml.Quaternionf;
import org.joml.Vector3f;

public class OBB {
    public final Vector3f center, extents, axisX, axisY, axisZ;

    public OBB(Vec3 centerPos, Vec3 size, float yaw, float pitch, float roll) {
        this(centerPos.toVector3f(), size.toVector3f().mul(0.5f), new Quaternionf()
                .rotateY((float) Math.toRadians(-yaw))
                .rotateX((float) Math.toRadians(pitch))
                .rotateZ((float) Math.toRadians(roll)));
    }

    OBB(Vector3f center, Vector3f extents, Quaternionf rotation) {
        this.center = center;
        this.extents = extents;
        this.axisX = new Vector3f(1, 0, 0).rotate(rotation);
        this.axisY = new Vector3f(0, 1, 0).rotate(rotation);
        this.axisZ = new Vector3f(0, 0, 1).rotate(rotation);
    }

    OBB(Vector3f center, OBB original) {
        this.center = center;
        this.extents = original.extents;
        this.axisX = original.axisX;
        this.axisY = original.axisY;
        this.axisZ = original.axisZ;
    }

    public AABB getBoundingBox() {
        float dx = Math.abs(axisX.x * extents.x) + Math.abs(axisY.x * extents.y) + Math.abs(axisZ.x * extents.z);
        float dy = Math.abs(axisX.y * extents.x) + Math.abs(axisY.y * extents.y) + Math.abs(axisZ.y * extents.z);
        float dz = Math.abs(axisX.z * extents.x) + Math.abs(axisY.z * extents.y) + Math.abs(axisZ.z * extents.z);
        return new AABB(center.x - dx, center.y - dy, center.z - dz, center.x + dx, center.y + dy, center.z + dz);
    }

    public boolean intersects(AABB aabb) {
        Vec3 boxCenter = aabb.getCenter();
        float dx = center.x - (float) boxCenter.x;
        float dy = center.y - (float) boxCenter.y;
        float dz = center.z - (float) boxCenter.z;
        float halfX = (float) (aabb.getXsize() * 0.5);
        float halfY = (float) (aabb.getYsize() * 0.5);
        float halfZ = (float) (aabb.getZsize() * 0.5);
        float absXX = Math.abs(axisX.x) + 1e-5f;
        float absXY = Math.abs(axisX.y) + 1e-5f;
        float absXZ = Math.abs(axisX.z) + 1e-5f;
        float absYX = Math.abs(axisY.x) + 1e-5f;
        float absYY = Math.abs(axisY.y) + 1e-5f;
        float absYZ = Math.abs(axisY.z) + 1e-5f;
        float absZX = Math.abs(axisZ.x) + 1e-5f;
        float absZY = Math.abs(axisZ.y) + 1e-5f;
        float absZZ = Math.abs(axisZ.z) + 1e-5f;

        if (Math.abs(dx) > halfX + extents.x * absXX + extents.y * absYX + extents.z * absZX
                || Math.abs(dy) > halfY + extents.x * absXY + extents.y * absYY + extents.z * absZY
                || Math.abs(dz) > halfZ + extents.x * absXZ + extents.y * absYZ + extents.z * absZZ) {
            return false;
        }
        if (Math.abs(dx * axisX.x + dy * axisX.y + dz * axisX.z) > halfX * absXX + halfY * absXY + halfZ * absXZ + extents.x
                || Math.abs(dx * axisY.x + dy * axisY.y + dz * axisY.z) > halfX * absYX + halfY * absYY + halfZ * absYZ + extents.y
                || Math.abs(dx * axisZ.x + dy * axisZ.y + dz * axisZ.z) > halfX * absZX + halfY * absZY + halfZ * absZZ + extents.z) {
            return false;
        }

        if (Math.abs(dz * axisX.y - dy * axisX.z) > halfY * absXZ + halfZ * absXY + extents.y * absZX + extents.z * absYX
                || Math.abs(dz * axisY.y - dy * axisY.z) > halfY * absYZ + halfZ * absYY + extents.x * absZX + extents.z * absXX
                || Math.abs(dz * axisZ.y - dy * axisZ.z) > halfY * absZZ + halfZ * absZY + extents.x * absYX + extents.y * absXX) {
            return false;
        }
        if (Math.abs(dx * axisX.z - dz * axisX.x) > halfX * absXZ + halfZ * absXX + extents.y * absZY + extents.z * absYY
                || Math.abs(dx * axisY.z - dz * axisY.x) > halfX * absYZ + halfZ * absYX + extents.x * absZY + extents.z * absXY
                || Math.abs(dx * axisZ.z - dz * axisZ.x) > halfX * absZZ + halfZ * absZX + extents.x * absYY + extents.y * absXY) {
            return false;
        }
        if (Math.abs(dy * axisX.x - dx * axisX.y) > halfX * absXY + halfY * absXX + extents.y * absZZ + extents.z * absYZ
                || Math.abs(dy * axisY.x - dx * axisY.y) > halfX * absYY + halfY * absYX + extents.x * absZZ + extents.z * absXZ
                || Math.abs(dy * axisZ.x - dx * axisZ.y) > halfX * absZY + halfY * absZX + extents.x * absYZ + extents.y * absXZ) {
            return false;
        }
        return true;
    }
}
