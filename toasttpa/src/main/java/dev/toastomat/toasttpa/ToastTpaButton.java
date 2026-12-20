package dev.toastomat.toasttpa;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.Click;
import net.minecraft.client.gui.screen.narration.NarrationMessageBuilder;
import net.minecraft.client.gui.widget.ClickableWidget;
import net.minecraft.text.Text;

final class ToastTpaButton extends ClickableWidget {
    private final Runnable action;
    private float hover;
    private long lastFrame;

    ToastTpaButton(int x, int y, int width, int height, Text label, Runnable action) {
        super(x, y, width, height, label);
        this.action = action;
    }

    @Override
    protected void renderWidget(DrawContext context, int mouseX, int mouseY, float deltaTicks) {
        long now = System.currentTimeMillis();
        int x = getX();
        int y = getY();
        int width = getWidth();
        int height = getHeight();
        int radius = Math.max(3, Math.min(8, height / 2));
        int accent = ToastTpaTheme.getAnimatedAccent(now);
        int end = ToastTpaTheme.getGradientEnd(now);
        long frame = System.nanoTime();
        float target = isHovered() || isFocused() ? 1.0f : 0.0f;
        float step = lastFrame == 0 ? 1.0f : Math.min(1.0f, (frame - lastFrame) / 120_000_000.0f);
        hover = ToastTpaTheme.motionEnabled() ? hover + (target - hover) * step : target;
        lastFrame = frame;
        if (hover > 0.015f) {
            int border = (Math.round(255 * hover) << 24) | (accent & 0xFFFFFF);
            ToastTpaTheme.drawRounded(context, x - 1, y - 1, width + 2, height + 2, radius + 1, border);
            ToastTpaTheme.drawRounded(context, x, y, width, height, radius, ToastTpaTheme.getSurfaceColor());
            int tint = (Math.round(65 * hover) << 24) | (ToastTpaTheme.blend(accent, end, 0.5f) & 0xFFFFFF);
            context.fill(x + radius, y + 1, x + width - radius, y + height - 1, tint);
        } else {
            ToastTpaTheme.drawRounded(context, x, y, width, height, radius, ToastTpaTheme.getSurfaceColor());
        }
        int textColor = ToastTpaTheme.getTextColor();
        var renderer = MinecraftClient.getInstance().textRenderer;
        Text label = Text.literal(renderer.trimToWidth(getMessage(), Math.max(1, width - 6)).getString());
        context.drawCenteredTextWithShadow(renderer, label,
                x + width / 2, y + (height - 9) / 2, textColor);
    }

    @Override
    public void onClick(Click click, boolean doubled) {
        action.run();
    }

    @Override
    protected void appendClickableNarrations(NarrationMessageBuilder builder) {
        appendDefaultNarrations(builder);
    }
}
