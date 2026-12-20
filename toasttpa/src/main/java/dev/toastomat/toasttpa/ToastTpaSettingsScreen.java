package dev.toastomat.toasttpa;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.TextFieldWidget;
import net.minecraft.text.Text;

import java.util.Locale;

public final class ToastTpaSettingsScreen extends ToastTpaScreenBase {
    private final Screen parent;
    private int panelX, panelY, panelWidth, panelHeight;
    private float uiScale = 1.0f;
    private TextFieldWidget accentField;
    private TextFieldWidget backgroundField;
    private TextFieldWidget textField;
    private boolean invalidHex;
    private long openedAt;

    public ToastTpaSettingsScreen(Screen parent) {
        super(Text.translatable("toasttpa.design.title"));
        this.parent = parent;
    }

    @Override
    protected void init() {
        prepareLayout();
        if (openedAt == 0L) openedAt = System.currentTimeMillis();
        uiScale = Math.max(0.56f, Math.min(ToastTpaTheme.getScale() / 100.0f,
                Math.min((layoutWidth - 16) / 570.0f, (layoutHeight - 16) / 460.0f)));
        panelWidth = Math.max(1, Math.min(layoutWidth - 16, Math.round(570 * uiScale)));
        panelHeight = Math.max(1, Math.min(layoutHeight - 16, Math.round(460 * uiScale)));
        uiScale = Math.min(panelWidth / 570.0f, panelHeight / 460.0f);
        panelX = (layoutWidth - panelWidth) / 2;
        panelY = (layoutHeight - panelHeight) / 2;

        int pad = s(18);
        int columns = panelWidth >= s(510) ? 5 : panelWidth >= s(390) ? 4 : 2;
        int gap = Math.max(3, s(5));
        int buttonWidth = Math.max(1, (panelWidth - pad * 2 - gap * (columns - 1)) / columns);
        for (ToastTpaTheme.Preset preset : ToastTpaTheme.Preset.values()) {
            int index = preset.ordinal();
            int column = index % columns;
            int row = index / columns;
            String label = Text.translatable(preset.translationKey()).getString();
            if (ToastTpaTheme.getPreset() == preset) label = "✓ " + label;
            addDrawableChild(new ToastTpaButton(panelX + pad + column * (buttonWidth + gap),
                    panelY + s(64) + row * s(27), buttonWidth, Math.max(18, s(23)), Text.literal(label), () -> {
                ToastTpaTheme.setPreset(preset);
                invalidHex = false;
                refreshWidgets();
            }));
        }

        int fieldLabelWidth = s(64);
        int fieldWidth = Math.max(s(76), Math.min(s(160), panelWidth / 3));
        int colorTop = panelY + s(148);
        accentField = createHexField(panelX + pad + fieldLabelWidth, colorTop, fieldWidth, ToastTpaTheme.getAccentHex());
        backgroundField = createHexField(panelX + pad + fieldLabelWidth, colorTop + s(26), fieldWidth, ToastTpaTheme.getBackgroundHex());
        textField = createHexField(panelX + pad + fieldLabelWidth, colorTop + s(52), fieldWidth, ToastTpaTheme.getTextHex());
        addDrawableChild(accentField);
        addDrawableChild(backgroundField);
        addDrawableChild(textField);

        int applyWidth = Math.max(s(82), Math.min(s(126), fieldWidth));
        addDrawableChild(new ToastTpaButton(panelX + pad + fieldLabelWidth, colorTop + s(80), applyWidth,
                Math.max(18, s(22)), Text.translatable("toasttpa.design.apply"), this::applyColors));

        int optionsY = panelY + s(260);
        int optionWidth = (panelWidth - pad * 2 - gap * 2) / 3;
        addDrawableChild(new ToastTpaButton(panelX + pad, optionsY, optionWidth, Math.max(18, s(23)), opacityLabel(), () -> {
            ToastTpaTheme.cycleOpacity(); refreshWidgets();
        }));
        addDrawableChild(new ToastTpaButton(panelX + pad + optionWidth + gap, optionsY, optionWidth,
                Math.max(18, s(23)), compactLabel(), () -> { ToastTpaTheme.toggleCompact(); refreshWidgets(); }));
        addDrawableChild(new ToastTpaButton(panelX + pad + (optionWidth + gap) * 2, optionsY, optionWidth,
                Math.max(18, s(23)), Text.translatable("toasttpa.design.scale", ToastTpaTheme.getScale() + "%"), () -> {
                    ToastTpaTheme.cycleScale(); refreshWidgets();
                }));
        addDrawableChild(new ToastTpaButton(panelX + pad, optionsY + s(28), optionWidth, Math.max(18, s(23)),
                Text.translatable("toasttpa.design.gradient", toggleLabel(ToastTpaTheme.isGradient())), () -> {
                    ToastTpaTheme.toggleGradient(); refreshWidgets();
                }));
        addDrawableChild(new ToastTpaButton(panelX + pad + optionWidth + gap, optionsY + s(28), optionWidth,
                Math.max(18, s(23)), Text.translatable("toasttpa.design.rgb", toggleLabel(ToastTpaTheme.isRgb())), () -> {
                    ToastTpaTheme.toggleRgb(); refreshWidgets();
                }));
        addDrawableChild(new ToastTpaButton(panelX + pad + (optionWidth + gap) * 2, optionsY + s(28), optionWidth,
                Math.max(18, s(23)), Text.translatable("toasttpa.design.preset_colors"), () -> {
                    ToastTpaTheme.resetColorsToPreset(); refreshWidgets();
                }));

        addDrawableChild(new ToastTpaButton(panelX + pad, optionsY + s(56), optionWidth, Math.max(18, s(23)),
                Text.translatable("toasttpa.design.heads", toggleLabel(ToastTpaTheme.remoteHeadsEnabled())), () -> {
                    ToastTpaTheme.toggleRemoteHeads(); refreshWidgets();
                }));
        addDrawableChild(new ToastTpaButton(panelX + pad + optionWidth + gap, optionsY + s(56), optionWidth,
                Math.max(18, s(23)), Text.translatable("toasttpa.design.motion", toggleLabel(ToastTpaTheme.motionEnabled())), () -> {
                    ToastTpaTheme.toggleMotion(); refreshWidgets();
                }));

        int shareY = panelY + s(346);
        int shareWidth = (panelWidth - pad * 2 - gap * 3) / 4;
        addDrawableChild(new ToastTpaButton(panelX + pad, shareY, shareWidth, Math.max(18, s(23)),
                Text.translatable("toasttpa.design.profiles"), () ->
                    MinecraftClient.getInstance().setScreen(new ToastTpaProfilesScreen(this))));
        addDrawableChild(new ToastTpaButton(panelX + pad + (shareWidth + gap), shareY, shareWidth * 2 + gap,
                Math.max(18, s(23)), Text.translatable("toasttpa.design.export"), () -> {
                    MinecraftClient.getInstance().keyboard.setClipboard(ToastTpaTheme.exportCode());
                    ToastTpaClient.notifyPlayer(Text.translatable("toasttpa.design.exported"));
                }));
        addDrawableChild(new ToastTpaButton(panelX + pad + (shareWidth + gap) * 3, shareY, shareWidth,
                Math.max(18, s(23)), Text.translatable("toasttpa.design.import"), () -> importClipboard()));

        int footerY = panelY + panelHeight - s(34);
        addDrawableChild(new ToastTpaButton(panelX + pad, footerY, Math.max(s(74), s(104)), Math.max(18, s(21)),
                Text.translatable("toasttpa.design.reset"), () -> {
                    ToastTpaTheme.reset(); invalidHex = false; refreshWidgets();
                }));
        addDrawableChild(new ToastTpaButton(panelX + panelWidth - pad - Math.max(s(74), s(104)), footerY,
                Math.max(s(74), s(104)), Math.max(18, s(21)), Text.translatable("toasttpa.design.back"),
                this::returnToParent));
    }

    private TextFieldWidget createHexField(int x, int y, int fieldWidth, String value) {
        TextFieldWidget field = new TextFieldWidget(textRenderer, x, y, fieldWidth, Math.max(17, s(21)),
                Text.translatable("toasttpa.design.hex_placeholder"));
        field.setMaxLength(7);
        field.setTextPredicate(input -> input.matches("#?[0-9A-Fa-f]{0,6}"));
        field.setPlaceholder(Text.translatable("toasttpa.design.hex_placeholder"));
        field.setDrawsBackground(false);
        field.setText(value);
        return field;
    }

    private String accentFieldValue() {
        return accentField == null ? ToastTpaTheme.getAccentHex() : accentField.getText().replace("#", "");
    }

    private String toggleLabel(boolean active) {
        return Text.translatable(active ? "toasttpa.design.on" : "toasttpa.design.off").getString();
    }

    private Text opacityLabel() {
        return Text.translatable("toasttpa.design.opacity",
                Text.translatable("toasttpa.design.opacity." + ToastTpaTheme.getOpacity()));
    }

    private Text compactLabel() {
        return Text.translatable("toasttpa.design.compact",
                Text.translatable(ToastTpaTheme.isCompact() ? "toasttpa.design.compact.on" : "toasttpa.design.compact.off"));
    }

    private void applyColors() {
        String accent = cleanHex(accentField.getText());
        String background = cleanHex(backgroundField.getText());
        String foreground = cleanHex(textField.getText());
        if (accent == null || background == null || foreground == null) {
            invalidHex = true;
            return;
        }
        ToastTpaTheme.setCustomColors(Integer.parseInt(accent, 16), Integer.parseInt(background, 16),
                Integer.parseInt(foreground, 16));
        invalidHex = false;
        refreshWidgets();
    }

    private String cleanHex(String value) {
        String cleaned = value == null ? "" : value.trim().replace("#", "");
        return cleaned.matches("[0-9A-Fa-f]{6}") ? cleaned : null;
    }

    private int previewColor(TextFieldWidget field, int fallback) {
        String value = cleanHex(field == null ? null : field.getText());
        return value == null ? fallback : 0xFF000000 | Integer.parseInt(value, 16);
    }

    private void importClipboard() {
        String clipboard = MinecraftClient.getInstance().keyboard.getClipboard().trim();
        if (ToastTpaTheme.importCode(clipboard)) {
            invalidHex = false;
            ToastTpaClient.notifyPlayer(Text.translatable("toasttpa.design.imported"));
            refreshWidgets();
        } else {
            ToastTpaClient.notifyPlayer(Text.translatable("toasttpa.design.import_invalid"));
        }
    }

    private void refreshWidgets() { clearAndInit(); }
    void resumeFromProfiles() {
        openedAt = System.currentTimeMillis();
        MinecraftClient.getInstance().setScreen(this);
    }
    private void returnToParent() {
        if (parent instanceof ToastTpaScreen screen) screen.restartEntrance();
        MinecraftClient.getInstance().setScreen(parent);
    }

    @Override
    public void close() { returnToParent(); }
    private int s(int value) { return Math.max(1, Math.round(value * uiScale)); }

    @Override
    public void renderBackground(DrawContext context, int mouseX, int mouseY, float delta) {
        // Keep vanilla blur disabled to avoid the 1.21.11 double-blur crash.
    }

    @Override
    protected void renderContents(DrawContext context, int mouseX, int mouseY, float delta) {
        long now = System.currentTimeMillis();
        int accent = ToastTpaTheme.getAnimatedAccent(now);
        int endAccent = ToastTpaTheme.getGradientEnd(now);
        int x = panelX, y = panelY, right = x + panelWidth, bottom = y + panelHeight;
        ToastTpaMotion.begin(context, openedAt, now, uiScale, layoutWidth, layoutHeight);
        ToastTpaTheme.drawRounded(context, x + s(3), y + s(4), panelWidth, panelHeight, s(14), 0x55000000);
        ToastTpaTheme.drawRounded(context, x - 1, y - 1, panelWidth + 2, panelHeight + 2, s(14), 0x55465365);
        ToastTpaTheme.drawRounded(context, x, y, panelWidth, panelHeight, s(13), ToastTpaTheme.getPanelColor());
        ToastTpaTheme.drawRounded(context, x + 1, y + 1, panelWidth - 2, s(42), s(12), ToastTpaTheme.getHeaderColor());
        drawGradientLine(context, x + s(12), y, panelWidth - s(24), s(3), accent, endAccent);

        int pad = s(18);
        int columns = panelWidth >= s(510) ? 5 : panelWidth >= s(390) ? 4 : 2;
        int rows = (ToastTpaTheme.Preset.values().length + columns - 1) / columns;
        int presetsHeight = rows * s(27) + s(15);
        int surfaceTop = s(46);
        ToastTpaTheme.drawRounded(context, x + s(13), y + surfaceTop, panelWidth - s(26), presetsHeight,
                s(9), ToastTpaTheme.getSurfaceColor());
        ToastTpaTheme.drawRounded(context, x + s(13), y + s(140), panelWidth - s(26), s(115), s(9), ToastTpaTheme.getSurfaceColor());
        int optionsY = s(260);
        ToastTpaTheme.drawRounded(context, x + s(13), y + optionsY, panelWidth - s(26), s(83), s(9), ToastTpaTheme.getSurfaceColor());
        ToastTpaTheme.drawRounded(context, x + s(13), y + s(343), panelWidth - s(26), s(33), s(9), ToastTpaTheme.getSurfaceColor());

        int fieldLabelWidth = s(64);
        int labelX = x + pad;
        int colorTop = y + s(148);
        int labelColor = ToastTpaTheme.getMutedColor();
        context.drawTextWithShadow(textRenderer, Text.translatable("toasttpa.design.accent"), labelX, colorTop + s(5), labelColor);
        context.drawTextWithShadow(textRenderer, Text.translatable("toasttpa.design.background"), labelX, colorTop + s(31), labelColor);
        context.drawTextWithShadow(textRenderer, Text.translatable("toasttpa.design.text_color"), labelX, colorTop + s(57), labelColor);

        int previewWidth = Math.max(s(116), Math.min(s(176), panelWidth / 3));
        int previewX = right - pad - previewWidth;
        int previewY = colorTop;
        drawPreview(context, previewX, previewY, previewWidth, s(88), now);

        context.drawTextWithShadow(textRenderer, Text.translatable("toasttpa.design.title"), x + pad, y + s(12), accent);
        context.drawTextWithShadow(textRenderer, Text.translatable("toasttpa.design.subtitle"), x + pad, y + s(27), ToastTpaTheme.getMutedColor());
        context.drawTextWithShadow(textRenderer, Text.translatable("toasttpa.design.presets"), x + pad, y + s(48), labelColor);
        context.drawTextWithShadow(textRenderer, Text.translatable("toasttpa.design.preview_label"), previewX + s(8), previewY - s(13), labelColor);
        context.drawTextWithShadow(textRenderer, Text.literal("#" + accentFieldValue()), previewX + s(8), previewY + s(6),
                previewColor(accentField, ToastTpaTheme.getAccent()));
        Text hint = Text.translatable(invalidHex ? "toasttpa.design.invalid_hex" : "toasttpa.design.hex_hint");
        context.drawTextWithShadow(textRenderer, textRenderer.trimToWidth(hint, previewWidth - s(8)).getString(),
                previewX + s(4), colorTop + s(92), invalidHex ? 0xFFFF7777 : labelColor);
        context.drawTextWithShadow(textRenderer, textRenderer.trimToWidth(Text.translatable("toasttpa.design.heads_hint"), panelWidth - pad * 2).getString(), x + pad,
                y + s(382), labelColor);
        context.drawTextWithShadow(textRenderer, Text.translatable("toasttpa.design.share_hint"), x + pad,
                y + s(397), labelColor);
        renderWidgets(context, mouseX, mouseY, delta);
        ToastTpaMotion.end(context);
    }

    private void drawPreview(DrawContext context, int x, int y, int width, int height, long now) {
        int accent = previewColor(accentField, ToastTpaTheme.getAnimatedAccent(now));
        int background = previewColor(backgroundField, ToastTpaTheme.getBackgroundRgb());
        int foreground = previewColor(textField, ToastTpaTheme.getTextColor());
        ToastTpaTheme.drawRounded(context, x, y, width, height, s(9), 0xAA000000);
        ToastTpaTheme.drawRounded(context, x + s(3), y + s(3), width - s(6), height - s(6), s(7),
                (0xE8 << 24) | (background & 0x00FFFFFF));
        drawGradientLine(context, x + s(7), y + s(7), width - s(14), s(2), accent,
                ToastTpaTheme.getGradientEnd(now));
        ToastTpaTheme.drawRounded(context, x + s(9), y + s(18), width - s(18), s(20), s(6),
                ToastTpaTheme.blend(background, foreground, 0.1f));
        ToastTpaTheme.drawRounded(context, x + s(9), y + s(43), width - s(18), s(16), s(6),
                ToastTpaTheme.blend(background, accent, 0.3f));
        context.drawTextWithShadow(textRenderer, Text.literal("ToastTPA"), x + s(13), y + s(24), accent);
        context.drawTextWithShadow(textRenderer, Text.translatable("toasttpa.design.live"), x + s(14), y + s(47), foreground);
    }

    private void drawGradientLine(DrawContext context, int x, int y, int width, int height, int start, int end) {
        int steps = Math.max(1, Math.min(40, width));
        for (int step = 0; step < steps; step++) {
            int left = x + width * step / steps;
            int right = x + width * (step + 1) / steps;
            context.fill(left, y, right, y + height,
                    ToastTpaTheme.blend(start, end, steps == 1 ? 0 : step / (float) (steps - 1)));
        }
    }
}
