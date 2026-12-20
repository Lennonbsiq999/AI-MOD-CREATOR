package dev.toastomat.toasttpa;

import net.minecraft.client.gui.DrawContext;

final class ToastTpaMotion {
    private ToastTpaMotion() {}

    static void begin(DrawContext context, long openedAt, long now, float scale, int width, int height) {
        float progress = Math.max(0.0f, Math.min(1.0f, (now - openedAt) / 220.0f));
        float eased = ToastTpaTheme.motionEnabled() ? 1.0f - (float) Math.pow(1.0f - progress, 3) : 1.0f;
        context.fill(0, 0, width, height, Math.round(0x88 * eased) << 24);
        context.getMatrices().pushMatrix();
        context.getMatrices().translate(0.0f, (1.0f - eased) * 9.0f * scale);
    }

    static void end(DrawContext context) {
        context.getMatrices().popMatrix();
    }
}
