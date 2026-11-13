package dev.toastomat.toasttpa;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.client.gui.widget.TextFieldWidget;
import net.minecraft.text.Text;

public final class ToastTpaSettingsScreen extends Screen {
    private static final int MUTED = 0xFF95A3B5;
    private static final int TEXT = 0xFFF1F4F8;
    private int panelX, panelY, panelWidth, panelHeight;
    private TextFieldWidget hexField;
    private boolean invalidHex;

    public ToastTpaSettingsScreen() { super(Text.translatable("toasttpa.design.title")); }

    @Override
    protected void init() {
        panelWidth = Math.max(320, Math.min(470, width - 16));
        panelHeight = Math.min(270, height - 12);
        panelX = (width - panelWidth) / 2;
        panelY = (height - panelHeight) / 2;

        int gap = 6;
        int buttonWidth = (panelWidth - 36 - gap * 2) / 3;
        int presetsY = panelY + 66;
        for (ToastTpaTheme.Preset preset : ToastTpaTheme.Preset.values()) {
            int index = preset.ordinal();
            int column = index % 3;
            int row = index / 3;
            String label = Text.translatable(preset.translationKey()).getString();
            if (ToastTpaTheme.getPreset() == preset && !isCustomAccent()) label = "✓ " + label;
            addDrawableChild(ButtonWidget.builder(Text.literal(label), button -> {
                ToastTpaTheme.setPreset(preset);
                invalidHex = false;
                refreshWidgets();
            }).dimensions(panelX + 18 + column * (buttonWidth + gap),
                    presetsY + row * 28, buttonWidth, 24).build());
        }

        hexField = new TextFieldWidget(textRenderer, panelX + 18, panelY + 143,
                panelWidth - 150, 20, Text.translatable("toasttpa.design.hex_placeholder"));
        hexField.setMaxLength(7);
        hexField.setTextPredicate(value -> value.matches("#?[0-9A-Fa-f]{0,6}"));
        hexField.setPlaceholder(Text.translatable("toasttpa.design.hex_placeholder"));
        hexField.setDrawsBackground(false);
        hexField.setText(ToastTpaTheme.getAccentHex());
        addDrawableChild(hexField);

        addDrawableChild(ButtonWidget.builder(Text.translatable("toasttpa.design.apply"), button -> applyHex())
                .dimensions(panelX + panelWidth - 118, panelY + 142, 100, 22).build());
        addDrawableChild(ButtonWidget.builder(opacityLabel(), button -> {
            ToastTpaTheme.cycleOpacity();
            refreshWidgets();
        }).dimensions(panelX + 18, panelY + 181, (panelWidth - 42) / 2, 24).build());
        addDrawableChild(ButtonWidget.builder(compactLabel(), button -> {
            ToastTpaTheme.toggleCompact();
            refreshWidgets();
        }).dimensions(panelX + 24 + (panelWidth - 42) / 2, panelY + 181,
                (panelWidth - 42) / 2, 24).build());
        addDrawableChild(ButtonWidget.builder(Text.translatable("toasttpa.design.reset"), button -> {
            ToastTpaTheme.reset();
            invalidHex = false;
            refreshWidgets();
        }).dimensions(panelX + 18, panelY + panelHeight - 34, 112, 20).build());
        addDrawableChild(ButtonWidget.builder(Text.translatable("toasttpa.design.back"), button ->
                        MinecraftClient.getInstance().setScreen(new ToastTpaScreen()))
                .dimensions(panelX + panelWidth - 108, panelY + panelHeight - 34, 90, 20).build());
    }

    private boolean isCustomAccent() {
        return !ToastTpaTheme.getAccentHex().equalsIgnoreCase(
                String.format("%06X", ToastTpaTheme.getPreset().color() & 0xFFFFFF));
    }

    private Text opacityLabel() {
        return Text.translatable("toasttpa.design.opacity",
                Text.translatable("toasttpa.design.opacity." + ToastTpaTheme.getOpacity()));
    }

    private Text compactLabel() {
        return Text.translatable("toasttpa.design.compact",
                Text.translatable(ToastTpaTheme.isCompact()
                        ? "toasttpa.design.compact.on" : "toasttpa.design.compact.off"));
    }

    private void applyHex() {
        String value = hexField.getText().trim().replace("#", "");
        if (!value.matches("[0-9A-Fa-f]{6}")) {
            invalidHex = true;
            return;
        }
        ToastTpaTheme.setCustomAccent(Integer.parseInt(value, 16));
        invalidHex = false;
        refreshWidgets();
    }

    private void refreshWidgets() { clearAndInit(); }

    @Override
    public void renderBackground(DrawContext context, int mouseX, int mouseY, float delta) {
        // Skip vanilla blur to avoid the 1.21.11 double-blur crash.
    }

    @Override
    public void render(DrawContext context, int mouseX, int mouseY, float delta) {
        int x = panelX, y = panelY, right = x + panelWidth, bottom = y + panelHeight;
        int accent = ToastTpaTheme.getAccent();
        context.fill(0, 0, width, height, 0x99070A10);
        context.fill(x + 3, y + 4, right + 3, bottom + 4, 0x55000000);
        context.fill(x - 1, y - 1, right + 1, bottom + 1, 0x553A4658);
        context.fill(x, y, right, bottom, ToastTpaTheme.getPanelColor());
        context.fill(x + 1, y + 1, right - 1, y + 42, ToastTpaTheme.getHeaderColor());
        context.fill(x, y, right, y + 2, accent);
        context.fill(x + 14, y + 58, right - 14, y + 126, ToastTpaTheme.getSurfaceColor());
        context.fill(x + 14, y + 135, right - 14, y + 169, ToastTpaTheme.getSurfaceColor());
        context.fill(x + 14, y + 176, right - 14, y + 211, ToastTpaTheme.getSurfaceColor());
        super.render(context, mouseX, mouseY, delta);

        context.drawTextWithShadow(textRenderer, Text.translatable("toasttpa.design.title"), x + 18, y + 12, accent);
        context.drawTextWithShadow(textRenderer, Text.translatable("toasttpa.design.subtitle"), x + 18, y + 26, MUTED);
        context.drawTextWithShadow(textRenderer, Text.translatable("toasttpa.design.presets"), x + 18, y + 48, MUTED);
        context.drawTextWithShadow(textRenderer, Text.translatable("toasttpa.design.custom_color"), x + 18, y + 130, MUTED);
        context.fill(x + panelWidth - 38, y + 12, x + panelWidth - 20, y + 30, accent);
        context.drawTextWithShadow(textRenderer, Text.literal("#" + ToastTpaTheme.getAccentHex()),
                x + panelWidth - 112, y + 16, TEXT);

        if (invalidHex) {
            context.drawTextWithShadow(textRenderer, Text.translatable("toasttpa.design.invalid_hex"),
                    x + 18, y + 165, 0xFFFF7777);
        } else {
            context.drawTextWithShadow(textRenderer, Text.translatable("toasttpa.design.hex_hint"),
                    x + 18, y + 165, MUTED);
        }
    }
}