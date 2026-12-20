package dev.toastomat.toasttpa;

import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.widget.TextFieldWidget;
import net.minecraft.text.Text;
import net.minecraft.client.MinecraftClient;

import java.util.List;

final class ToastTpaProfilesScreen extends ToastTpaScreenBase {
    private static final int PAGE_SIZE = 5;
    private final ToastTpaSettingsScreen parent;
    private int x, y, page;
    private String draft = "";
    private String pendingDelete = "";
    private long deleteUntil, openedAt;
    private Text status = Text.empty();
    private TextFieldWidget nameField;
    private ToastTpaButton saveButton;

    ToastTpaProfilesScreen(ToastTpaSettingsScreen parent) {
        super(Text.translatable("toasttpa.profiles.title"));
        this.parent = parent;
    }

    @Override protected void init() {
        prepareLayout();
        if (openedAt == 0) openedAt = System.currentTimeMillis();
        x = (layoutWidth - 520) / 2;
        y = (layoutHeight - 320) / 2;
        nameField = new TextFieldWidget(textRenderer, x + 20, y + 48, 350, 22,
                Text.translatable("toasttpa.profiles.name"));
        nameField.setDrawsBackground(false);
        nameField.setMaxLength(24);
        nameField.setTextPredicate(value -> value.matches("[\\p{L}\\p{N} _-]{0,24}"));
        nameField.setPlaceholder(Text.translatable("toasttpa.profiles.name"));
        nameField.setText(draft);
        addDrawableChild(nameField);
        saveButton = new ToastTpaButton(x + 380, y + 48, 120, 22, saveLabel(), this::save);
        addDrawableChild(saveButton);
        nameField.setChangedListener(value -> {
            draft = value;
            saveButton.setMessage(saveLabel());
        });

        List<String> names = ToastTpaTheme.profileNames();
        page = Math.max(0, Math.min(page, maxPage()));
        for (int i = page * PAGE_SIZE; i < Math.min(names.size(), (page + 1) * PAGE_SIZE); i++) {
            String name = names.get(i);
            int rowY = y + 91 + (i % PAGE_SIZE) * 32;
            addDrawableChild(new ToastTpaButton(x + 324, rowY, 82, 23,
                    Text.translatable("toasttpa.profiles.load"), () -> {
                if (ToastTpaTheme.loadProfile(name)) {
                    ToastTpaClient.notifyPlayer(Text.translatable("toasttpa.profiles.loaded", name));
                    parent.resumeFromProfiles();
                }
            }));
            boolean confirming = name.equals(pendingDelete) && System.currentTimeMillis() < deleteUntil;
            addDrawableChild(new ToastTpaButton(x + 412, rowY, 88, 23,
                    Text.translatable(confirming ? "toasttpa.profiles.confirm" : "toasttpa.profiles.delete"), () -> {
                if (name.equals(pendingDelete) && System.currentTimeMillis() < deleteUntil) {
                    ToastTpaTheme.deleteProfile(name);
                    pendingDelete = "";
                    status = Text.translatable("toasttpa.profiles.deleted", name);
                } else {
                    pendingDelete = name;
                    deleteUntil = System.currentTimeMillis() + 5000;
                    status = Text.translatable("toasttpa.profiles.delete_hint");
                }
                clearAndInit();
            }));
        }
        addDrawableChild(new ToastTpaButton(x + 20, y + 284, 28, 22, Text.literal("‹"), () -> changePage(-1)));
        addDrawableChild(new ToastTpaButton(x + 54, y + 284, 28, 22, Text.literal("›"), () -> changePage(1)));
        addDrawableChild(new ToastTpaButton(x + 402, y + 284, 98, 22,
                Text.translatable("toasttpa.design.back"), this::close));
    }

    private Text saveLabel() {
        return Text.translatable(ToastTpaTheme.hasProfile(draft.trim())
                ? "toasttpa.profiles.overwrite" : "toasttpa.profiles.save");
    }

    private void save() {
        String name = draft.trim();
        if (ToastTpaTheme.saveProfile(name)) {
            status = Text.translatable("toasttpa.profiles.saved", name);
            List<String> names = ToastTpaTheme.profileNames();
            for (int i = 0; i < names.size(); i++) {
                if (names.get(i).equalsIgnoreCase(name)) { page = i / PAGE_SIZE; break; }
            }
            draft = "";
        } else {
            status = Text.translatable("toasttpa.profiles.invalid");
        }
        pendingDelete = "";
        clearAndInit();
    }

    private int maxPage() { return Math.max(0, (ToastTpaTheme.profileNames().size() - 1) / PAGE_SIZE); }
    private void changePage(int amount) {
        page = Math.max(0, Math.min(maxPage(), page + amount));
        pendingDelete = "";
        clearAndInit();
    }

    @Override public void close() { parent.resumeFromProfiles(); }

    @Override protected void renderContents(DrawContext context, int mouseX, int mouseY, float delta) {
        long now = System.currentTimeMillis();
        ToastTpaMotion.begin(context, openedAt, now, 1, layoutWidth, layoutHeight);
        ToastTpaTheme.drawRounded(context, x + 3, y + 4, 520, 320, 14, 0x55000000);
        ToastTpaTheme.drawRounded(context, x, y, 520, 320, 14, ToastTpaTheme.getPanelColor());
        ToastTpaTheme.drawRounded(context, x + 1, y + 1, 518, 34, 12, ToastTpaTheme.getHeaderColor());
        ToastTpaTheme.drawRounded(context, x + 14, y + 42, 492, 34, 8, ToastTpaTheme.getSurfaceColor());
        ToastTpaTheme.drawRounded(context, x + 14, y + 82, 492, 170, 8, ToastTpaTheme.getSurfaceColor());
        context.fill(x + 12, y, x + 508, y + 2, ToastTpaTheme.getAnimatedAccent(now));
        context.drawTextWithShadow(textRenderer, Text.translatable("toasttpa.profiles.title"), x + 20, y + 13,
                ToastTpaTheme.getAnimatedAccent(now));
        List<String> names = ToastTpaTheme.profileNames();
        for (int i = page * PAGE_SIZE; i < Math.min(names.size(), (page + 1) * PAGE_SIZE); i++) {
            int rowY = y + 91 + (i % PAGE_SIZE) * 32;
            ToastTpaTheme.drawRounded(context, x + 20, rowY, 484, 25, 8, ToastTpaTheme.getRowColor());
            context.drawTextWithShadow(textRenderer, textRenderer.trimToWidth(names.get(i), 290), x + 28, rowY + 8,
                    ToastTpaTheme.getTextColor());
        }
        if (names.isEmpty()) context.drawCenteredTextWithShadow(textRenderer,
                Text.translatable("toasttpa.profiles.empty"), x + 260, y + 152, ToastTpaTheme.getMutedColor());
        context.drawTextWithShadow(textRenderer, textRenderer.trimToWidth(status, 480).getString(), x + 20, y + 263,
                ToastTpaTheme.getMutedColor());
        context.drawTextWithShadow(textRenderer, Text.translatable("toasttpa.page", page + 1, maxPage() + 1),
                x + 92, y + 291, ToastTpaTheme.getMutedColor());
        renderWidgets(context, mouseX, mouseY, delta);
        ToastTpaMotion.end(context);
    }
}
