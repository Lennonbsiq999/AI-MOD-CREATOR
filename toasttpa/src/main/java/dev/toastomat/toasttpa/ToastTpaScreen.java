package dev.toastomat.toasttpa;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gl.RenderPipelines;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.TextFieldWidget;
import net.minecraft.client.network.PlayerListEntry;
import net.minecraft.text.Text;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;

public final class ToastTpaScreen extends ToastTpaScreenBase {
    private static final int MUTED = 0xFF95A3B5;
    private TextFieldWidget playerNameField;
    private TextFieldWidget searchField;
    private int panelX, panelY, panelWidth, panelHeight, listTop, footerY, visibleRows, rowHeight, rowGap, page;
    private float uiScale = 1.0f;
    private String searchText = "";
    private boolean restoreSearchFocus;
    private long openedAt;

    public ToastTpaScreen() { super(Text.literal("ToastTPA")); }

    void restartEntrance() { openedAt = System.currentTimeMillis(); }

    @Override
    protected void init() {
        prepareLayout();
        if (openedAt == 0L) openedAt = System.currentTimeMillis();
        float preferred = ToastTpaTheme.getScale() / 100.0f;
        uiScale = Math.max(0.58f, Math.min(preferred,
                Math.min((layoutWidth - 16) / 560.0f, (layoutHeight - 16) / 360.0f)));
        panelWidth = Math.max(1, Math.min(layoutWidth - 16, Math.round(560 * uiScale)));
        panelHeight = Math.max(1, Math.min(layoutHeight - 16, Math.round(360 * uiScale)));
        uiScale = Math.min(panelWidth / 560.0f, panelHeight / 360.0f);
        panelX = (layoutWidth - panelWidth) / 2;
        panelY = (layoutHeight - panelHeight) / 2;

        int pad = s(18);
        int smallGap = s(6);
        int fieldHeight = Math.max(18, s(22));
        int addButtonWidth = Math.max(s(76), Math.min(s(96), panelWidth / 4));
        playerNameField = new TextFieldWidget(textRenderer, panelX + pad, panelY + s(96),
                Math.max(s(70), panelWidth - pad * 2 - addButtonWidth - smallGap), fieldHeight,
                Text.translatable("toasttpa.add_placeholder"));
        playerNameField.setMaxLength(16);
        playerNameField.setTextPredicate(value -> value.matches("[A-Za-z0-9_]{0,16}"));
        playerNameField.setPlaceholder(Text.translatable("toasttpa.add_placeholder"));
        playerNameField.setDrawsBackground(false);
        addDrawableChild(playerNameField);
        addDrawableChild(new ToastTpaButton(panelX + panelWidth - pad - addButtonWidth,
                panelY + s(96), addButtonWidth, fieldHeight, Text.translatable("toasttpa.add"), this::addFriend));

        int quickWidth = Math.max(s(86), Math.min(s(104), panelWidth / 4));
        addDrawableChild(new ToastTpaButton(panelX + panelWidth - pad - quickWidth, panelY + s(49),
                quickWidth, Math.max(19, s(24)), Text.translatable("toasttpa.quick_tpa"), this::sendSelectedFriend));

        searchField = new TextFieldWidget(textRenderer, panelX + panelWidth - pad - Math.max(s(128), panelWidth / 3),
                panelY + s(129), Math.max(s(128), panelWidth / 3), Math.max(17, s(20)),
                Text.translatable("toasttpa.search_placeholder"));
        searchField.setMaxLength(16);
        searchField.setPlaceholder(Text.translatable("toasttpa.search_placeholder"));
        searchField.setDrawsBackground(false);
        searchField.setText(searchText);
        searchField.setChangedListener(value -> {
            searchText = value;
            page = 0;
            refreshWidgets();
        });
        addDrawableChild(searchField);

        listTop = s(157);
        footerY = panelHeight - s(43);
        rowHeight = Math.max(17, s(ToastTpaTheme.isCompact() ? 18 : 22));
        rowGap = Math.max(2, s(ToastTpaTheme.isCompact() ? 2 : 4));
        visibleRows = Math.max(1, Math.min(8, (footerY - listTop - s(8)) / (rowHeight + rowGap)));
        page = Math.max(0, Math.min(page, maxPage()));
        rebuildFriendRows();

        int buttonY = panelY + footerY;
        addDrawableChild(new ToastTpaButton(panelX + pad, buttonY, Math.max(20, s(26)), Math.max(18, s(21)),
                Text.literal("‹"), () -> changePage(-1)));
        addDrawableChild(new ToastTpaButton(panelX + pad + s(31), buttonY, Math.max(20, s(26)), Math.max(18, s(21)),
                Text.literal("›"), () -> changePage(1)));
        int closeWidth = Math.max(s(72), Math.min(s(92), panelWidth / 4));
        int designWidth = Math.max(s(72), Math.min(s(90), panelWidth / 4));
        addDrawableChild(new ToastTpaButton(panelX + panelWidth - pad - closeWidth, buttonY,
                closeWidth, Math.max(18, s(21)), Text.translatable("toasttpa.close"), this::closeScreen));
        addDrawableChild(new ToastTpaButton(panelX + panelWidth - pad - closeWidth - s(6) - designWidth,
                buttonY, designWidth, Math.max(18, s(21)), Text.translatable("toasttpa.design.button"),
                () -> MinecraftClient.getInstance().setScreen(new ToastTpaSettingsScreen(this))));
    }

    private void rebuildFriendRows() {
        List<String> friends = displayFriends();
        int start = page * visibleRows;
        int end = Math.min(start + visibleRows, friends.size());
        for (int index = start; index < end; index++) {
            String friend = friends.get(index);
            int y = panelY + listTop + (index - start) * (rowHeight + rowGap);
            int right = panelX + panelWidth - s(18);
            int removeWidth = Math.max(20, s(24));
            int tpaWidth = Math.max(34, s(44));
            int selectWidth = Math.max(52, s(72));
            int favoriteWidth = Math.max(19, s(23));
            int gap = Math.max(2, s(4));
            int removeX = right - removeWidth;
            int tpaX = removeX - gap - tpaWidth;
            int selectX = tpaX - gap - selectWidth;
            int favoriteX = selectX - gap - favoriteWidth;
            addDrawableChild(new ToastTpaButton(favoriteX, y, favoriteWidth, rowHeight,
                    Text.literal(ToastTpaConfig.isFavorite(friend) ? "★" : "☆"), () -> {
                ToastTpaConfig.toggleFavorite(friend);
                refreshWidgets();
            }));
            addDrawableChild(new ToastTpaButton(selectX, y, selectWidth, rowHeight,
                    Text.translatable(friend.equalsIgnoreCase(ToastTpaConfig.getSelectedFriend())
                            ? "toasttpa.active" : "toasttpa.select"), () -> {
                ToastTpaConfig.selectFriend(friend);
                refreshWidgets();
            }));
            addDrawableChild(new ToastTpaButton(tpaX, y, tpaWidth, rowHeight, Text.translatable("toasttpa.tpa"), () -> {
                ToastTpaConfig.selectFriend(friend);
                ToastTpaClient.sendTpa(MinecraftClient.getInstance(), friend);
            }));
            addDrawableChild(new ToastTpaButton(removeX, y, removeWidth, rowHeight, Text.literal("×"), () -> {
                ToastTpaConfig.removeFriend(friend);
                page = Math.min(page, maxPage());
                refreshWidgets();
            }));
        }
    }

    private List<String> displayFriends() {
        String query = searchText.toLowerCase(Locale.ROOT).trim();
        List<String> matches = new ArrayList<>();
        for (String friend : ToastTpaConfig.getFriends()) {
            if (friend.toLowerCase(Locale.ROOT).contains(query)) matches.add(friend);
        }
        matches.sort(Comparator.comparing((String name) -> !ToastTpaConfig.isFavorite(name)));
        return matches;
    }

    private void addFriend() {
        String name = playerNameField.getText().trim();
        if (ToastTpaConfig.addFriend(name)) {
            page = maxPage();
            ToastTpaClient.notifyPlayer(Text.translatable("toasttpa.message.saved", name));
            refreshWidgets();
        } else {
            ToastTpaClient.notifyPlayer(Text.translatable("toasttpa.message.invalid"));
        }
    }

    private void sendSelectedFriend() {
        String selected = ToastTpaConfig.getSelectedFriend();
        if (selected == null || selected.isBlank()) {
            ToastTpaClient.notifyPlayer(Text.translatable("toasttpa.message.no_friend"));
            return;
        }
        ToastTpaClient.sendTpa(MinecraftClient.getInstance(), selected);
    }

    private void changePage(int amount) {
        page = Math.max(0, Math.min(maxPage(), page + amount));
        refreshWidgets();
    }

    private int maxPage() { return Math.max(0, (displayFriends().size() - 1) / Math.max(1, visibleRows)); }
    private void refreshWidgets() {
        if (searchField != null) searchText = searchField.getText();
        restoreSearchFocus = searchField != null && searchField.isFocused();
        clearAndInit();
        restoreSearchFocus = false;
    }

    @Override
    protected void setInitialFocus() {
        if (restoreSearchFocus && searchField != null) setInitialFocus(searchField);
        else super.setInitialFocus();
    }
    private int s(int value) { return Math.max(1, Math.round(value * uiScale)); }
    private void closeScreen() { MinecraftClient.getInstance().setScreen(null); }

    @Override
    public void renderBackground(DrawContext context, int mouseX, int mouseY, float delta) {
        // Keep vanilla blur disabled: 1.21.11 can crash if a second screen blur runs in a frame.
    }

    @Override
    protected void renderContents(DrawContext context, int mouseX, int mouseY, float delta) {
        long now = System.currentTimeMillis();
        int accent = ToastTpaTheme.getAnimatedAccent(now);
        int accentEnd = ToastTpaTheme.getGradientEnd(now);
        int x = panelX, y = panelY, right = x + panelWidth, bottom = y + panelHeight;
        ToastTpaMotion.begin(context, openedAt, now, uiScale, layoutWidth, layoutHeight);
        ToastTpaTheme.drawRounded(context, x + s(3), y + s(4), panelWidth, panelHeight, s(14), 0x55000000);
        ToastTpaTheme.drawRounded(context, x - 1, y - 1, panelWidth + 2, panelHeight + 2, s(14), 0x55465365);
        ToastTpaTheme.drawRounded(context, x, y, panelWidth, panelHeight, s(13), ToastTpaTheme.getPanelColor());
        ToastTpaTheme.drawRounded(context, x + 1, y + 1, panelWidth - 2, s(40), s(12), ToastTpaTheme.getHeaderColor());
        drawGradientLine(context, x + s(12), y, panelWidth - s(24), s(3), accent, accentEnd);
        ToastTpaTheme.drawRounded(context, x + s(13), y + s(44), panelWidth - s(26), s(38), s(9), ToastTpaTheme.getSurfaceColor());
        ToastTpaTheme.drawRounded(context, x + s(13), y + s(88), panelWidth - s(26), s(34), s(9), ToastTpaTheme.getSurfaceColor());
        ToastTpaTheme.drawRounded(context, x + s(13), y + s(124), panelWidth - s(26),
                Math.max(s(30), footerY - s(130)), s(9), ToastTpaTheme.getSurfaceColor());

        List<String> friends = displayFriends();
        int start = page * visibleRows;
        int end = Math.min(start + visibleRows, friends.size());
        for (int index = start; index < end; index++) {
            String friend = friends.get(index);
            int rowY = y + listTop + (index - start) * (rowHeight + rowGap);
            boolean active = friend.equalsIgnoreCase(ToastTpaConfig.getSelectedFriend());
            int rowColor = active ? ToastTpaTheme.getActiveRowColor() : ToastTpaTheme.getRowColor();
            ToastTpaTheme.drawRounded(context, x + s(17), rowY, panelWidth - s(34), rowHeight,
                    Math.max(3, rowHeight / 2), rowColor);
            int avatarX = x + s(22), avatarY = rowY + Math.max(1, (rowHeight - s(16)) / 2), avatarSize = Math.max(12, s(16));
            ToastTpaTheme.drawRounded(context, avatarX - 1, avatarY - 1, avatarSize + 2, avatarSize + 2,
                    Math.max(3, avatarSize / 2), active ? accent : 0x884D5C70);
            drawFriendHead(context, friend, avatarX, avatarY, avatarSize);
        }

        renderWidgets(context, mouseX, mouseY, delta);

        int text = ToastTpaTheme.getTextColor();
        context.drawTextWithShadow(textRenderer, Text.literal("ToastTPA"), x + s(18), y + s(10), accent);
        context.drawTextWithShadow(textRenderer, Text.translatable("toasttpa.subtitle"), x + s(18), y + s(25), ToastTpaTheme.getMutedColor());
        context.drawTextWithShadow(textRenderer, Text.translatable("toasttpa.target"), x + s(22), y + s(50), ToastTpaTheme.getMutedColor());
        String selected = ToastTpaConfig.getSelectedFriend();
        String selectedName = selected == null || selected.isBlank()
                ? textRenderer.trimToWidth(Text.translatable("toasttpa.no_target"), panelWidth - s(150)).getString()
                : selected;
        context.drawTextWithShadow(textRenderer, Text.literal(selectedName), x + s(22), y + s(64), text);
        context.drawTextWithShadow(textRenderer, Text.translatable("toasttpa.add_section"), x + s(18), y + s(84), ToastTpaTheme.getMutedColor());
        context.drawTextWithShadow(textRenderer, Text.translatable("toasttpa.friends"), x + s(18), y + s(131), accent);
        context.drawTextWithShadow(textRenderer, Text.literal(displayFriends().size() + " / " + ToastTpaConfig.MAX_FRIENDS),
                x + s(18), y + s(143), ToastTpaTheme.getMutedColor());

        for (int index = start; index < end; index++) {
            String friend = friends.get(index);
            int rowY = y + listTop + (index - start) * (rowHeight + rowGap);
            int labelX = x + s(44);
            int rowRight = x + panelWidth - s(18);
            int buttonsWidth = Math.max(20, s(24)) + Math.max(34, s(44)) + Math.max(52, s(72))
                    + Math.max(19, s(23)) + s(12);
            int maxWidth = Math.max(12, rowRight - buttonsWidth - labelX - s(7));
            context.drawTextWithShadow(textRenderer, Text.literal(textRenderer.trimToWidth(friend, maxWidth)),
                    labelX, rowY + Math.max(3, (rowHeight - 9) / 2), text);
        }

        if (friends.isEmpty()) {
            Text empty = searchText.isBlank() ? Text.translatable("toasttpa.empty") : Text.translatable("toasttpa.search_empty");
            context.drawCenteredTextWithShadow(textRenderer, empty,
                    x + panelWidth / 2, y + listTop + s(8), ToastTpaTheme.getMutedColor());
        }
        context.drawTextWithShadow(textRenderer, Text.translatable("toasttpa.page", page + 1, maxPage() + 1),
                x + s(88), y + footerY + s(7), ToastTpaTheme.getMutedColor());
        context.drawTextWithShadow(textRenderer, Text.translatable("toasttpa.hotkeys"), x + s(18), bottom - s(13),
                ToastTpaTheme.getMutedColor());
        ToastTpaMotion.end(context);
    }

    private void drawFriendHead(DrawContext context, String name, int x, int y, int size) {
        MinecraftClient client = MinecraftClient.getInstance();
        PlayerListEntry entry = client.getNetworkHandler() == null ? null : client.getNetworkHandler().getPlayerListEntry(name);
        var skin = entry != null ? java.util.Optional.of(entry.getSkinTextures()) : ToastTpaHeads.get(name);
        if (skin.isPresent()) {
            var texture = skin.get().body().texturePath();
            context.drawTexture(RenderPipelines.GUI_TEXTURED, texture, x, y, 8.0f, 8.0f, size, size, 64, 64);
            context.drawTexture(RenderPipelines.GUI_TEXTURED, texture, x, y, 40.0f, 8.0f, size, size, 64, 64);
        } else {
            int color = 0xFF000000 | (0x00505050 | (name.hashCode() & 0x007F7F7F));
            ToastTpaTheme.drawRounded(context, x, y, size, size, size / 2, color);
            context.drawCenteredTextWithShadow(textRenderer, Text.literal(name.substring(0, 1).toUpperCase(Locale.ROOT)),
                    x + size / 2, y + (size - 9) / 2, ToastTpaTheme.getTextColor());
        }
    }

    private void drawGradientLine(DrawContext context, int x, int y, int width, int height, int startColor, int endColor) {
        int steps = Math.max(1, Math.min(48, width));
        for (int step = 0; step < steps; step++) {
            int left = x + width * step / steps;
            int right = x + width * (step + 1) / steps;
            float t = steps == 1 ? 0.0f : step / (float) (steps - 1);
            context.fill(left, y, right, y + height, ToastTpaTheme.blend(startColor, endColor, t));
        }
    }
}
