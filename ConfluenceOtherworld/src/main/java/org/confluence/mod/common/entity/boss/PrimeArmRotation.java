package org.confluence.mod.common.entity.boss;

import org.joml.Quaternionf;

/// 三段的绝对旋转。服务端每刻求解，客户端只对相邻样本做最短弧插值。
record PrimeArmRotation(Quaternionf upper, Quaternionf lower, Quaternionf hand) {
    private static final float SCALE = 511 * (float) Math.sqrt(2);

    PrimeArmRotation interpolate(PrimeArmRotation next, float partialTick) {
        if (this == next || partialTick >= 1) return next;
        return new PrimeArmRotation(upper.slerp(next.upper, partialTick, new Quaternionf()),
                lower.slerp(next.lower, partialTick, new Quaternionf()), hand.slerp(next.hand, partialTick, new Quaternionf()));
    }

    // 最大分量取正并由单位长度还原。其余三项各占 10 位，保留锯片绕腕轴的滚转角。
    static int pack(Quaternionf q) {
        int largest = 0;
        for (int i = 1; i < 4; i++) {
            if (Math.abs(component(q, i)) > Math.abs(component(q, largest))) largest = i;
        }
        float scale = component(q, largest) < 0 ? -SCALE : SCALE;
        int bits = largest;
        for (int i = 1; i <= 3; i++) {
            bits = (bits << 10) | (Math.round(component(q, (largest + i) & 3) * scale) + 511);
        }
        return bits;
    }

    static Quaternionf unpack(int bits) {
        float a = ((bits >>> 20 & 1023) - 511) / SCALE;
        float b = ((bits >>> 10 & 1023) - 511) / SCALE;
        float c = ((bits & 1023) - 511) / SCALE;
        float d = (float) Math.sqrt(Math.max(0, 1 - a * a - b * b - c * c));
        return switch (bits >>> 30) {
            case 0 -> new Quaternionf(d, a, b, c);
            case 1 -> new Quaternionf(c, d, a, b);
            case 2 -> new Quaternionf(b, c, d, a);
            default -> new Quaternionf(a, b, c, d);
        };
    }

    private static float component(Quaternionf q, int i) {
        return switch (i) {
            case 0 -> q.x;
            case 1 -> q.y;
            case 2 -> q.z;
            default -> q.w;
        };
    }
}
