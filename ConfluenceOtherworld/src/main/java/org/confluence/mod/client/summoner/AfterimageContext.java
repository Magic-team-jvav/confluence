package org.confluence.mod.client.summoner;

import software.bernie.geckolib.core.object.Color;

/// 召唤物与实体共用的残影外观。默认线性淡出，尺寸从本体的 97% 缩小到 95%。
public class AfterimageContext {

    /** 叠乘模型原有颜色。 */
    public Color color = Color.WHITE;
    public float alpha = 0.35f;
    public int lifetime = 10;
    public Fade fade = Fade.LINEAR_SHRINK;

    public enum Fade {
        LINEAR_SHRINK,
        QUADRATIC
    }

    /// @param fade 淡出方式，平方淡出保持采样时的尺寸
    public AfterimageContext fade(Fade fade) {
        this.fade = fade;
        return this;
    }

    public AfterimageContext color(Color color) {
        this.color = color;
        return this;
    }

    public AfterimageContext alpha(float alpha) {
        this.alpha = alpha;
        return this;
    }

    /** 存在时间，单位为 tick。 */
    public AfterimageContext lifetime(int lifetime) {
        this.lifetime = lifetime;
        return this;
    }
}
