package dev.toastomat.toasttpa;

import net.minecraft.client.gui.Click;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.text.Text;

/** Keeps the interface usable at high Minecraft GUI scales. */
abstract class ToastTpaScreenBase extends Screen {
    protected int layoutWidth, layoutHeight;
    private float displayScale = 1.0f;

    protected ToastTpaScreenBase(Text title) { super(title); }

    protected void prepareLayout() {
        displayScale = Math.max(0.01f, Math.min(1.0f, Math.min(width / 570.0f, height / 460.0f)));
        layoutWidth = Math.round(width / displayScale);
        layoutHeight = Math.round(height / displayScale);
    }

    private int logical(double value) { return (int) Math.floor(value / displayScale); }
    private Click logical(Click click) {
        return new Click(click.x() / displayScale, click.y() / displayScale, click.buttonInfo());
    }

    @Override
    public final void render(DrawContext context, int mouseX, int mouseY, float delta) {
        context.getMatrices().pushMatrix();
        context.getMatrices().scale(displayScale, displayScale);
        try {
            renderContents(context, logical(mouseX), logical(mouseY), delta);
        } finally {
            context.getMatrices().popMatrix();
        }
    }

    protected abstract void renderContents(DrawContext context, int mouseX, int mouseY, float delta);
    protected void renderWidgets(DrawContext context, int mouseX, int mouseY, float delta) {
        super.render(context, mouseX, mouseY, delta);
    }

    @Override public void renderBackground(DrawContext context, int mouseX, int mouseY, float delta) {}

    @Override public boolean mouseClicked(Click click, boolean doubled) { return super.mouseClicked(logical(click), doubled); }
    @Override public boolean mouseReleased(Click click) { return super.mouseReleased(logical(click)); }
    @Override public boolean mouseDragged(Click click, double dx, double dy) {
        return super.mouseDragged(logical(click), dx / displayScale, dy / displayScale);
    }
    @Override public boolean mouseScrolled(double x, double y, double horizontal, double vertical) {
        return super.mouseScrolled(x / displayScale, y / displayScale, horizontal, vertical);
    }
    @Override public void mouseMoved(double x, double y) { super.mouseMoved(x / displayScale, y / displayScale); }
}
