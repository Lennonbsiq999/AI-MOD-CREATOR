package dev.toastomat.toasttpa;

import net.minecraft.client.MinecraftClient;
import net.minecraft.entity.player.SkinTextures;

import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Optional;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/** Optional profile lookups use Minecraft's own profile and skin services. */
final class ToastTpaHeads {
    private record Entry(long created, CompletableFuture<Optional<SkinTextures>> result) {}

    private static final ExecutorService LOOKUPS = Executors.newFixedThreadPool(2, task -> {
        Thread thread = new Thread(task, "ToastTPA profile lookup");
        thread.setDaemon(true);
        return thread;
    });
    private static final LinkedHashMap<String, Entry> CACHE = new LinkedHashMap<>(32, 0.75f, true);
    private static volatile int generation;

    private ToastTpaHeads() {}

    static void clear() {
        generation++;
        CACHE.clear();
    }

    // Called on the client thread. Rendering never waits for a lookup.
    static Optional<SkinTextures> get(String name) {
        if (!ToastTpaTheme.remoteHeadsEnabled() || !ToastTpaConfig.isValidPlayerName(name)) return Optional.empty();
        String key = name.toLowerCase(Locale.ROOT);
        long now = System.currentTimeMillis();
        Entry entry = CACHE.get(key);
        if (entry == null || (entry.result().isDone() && now - entry.created() > 300_000L)) {
            MinecraftClient client = MinecraftClient.getInstance();
            var resolver = client.getApiServices().profileResolver();
            var skins = client.getSkinProvider();
            int currentGeneration = generation;
            CompletableFuture<Optional<SkinTextures>> result = CompletableFuture
                    .supplyAsync(() -> currentGeneration == generation && ToastTpaTheme.remoteHeadsEnabled()
                            ? resolver.getProfileByName(name) : Optional.<com.mojang.authlib.GameProfile>empty(), LOOKUPS)
                    .thenCompose(profile -> currentGeneration == generation && ToastTpaTheme.remoteHeadsEnabled() && profile.isPresent()
                            ? skins.fetchSkinTextures(profile.get())
                            : CompletableFuture.completedFuture(Optional.<SkinTextures>empty()))
                    .exceptionally(error -> Optional.empty());
            entry = new Entry(now, result);
            CACHE.put(key, entry);
            if (CACHE.size() > 64) CACHE.remove(CACHE.keySet().iterator().next());
        }
        return entry.result().getNow(Optional.empty());
    }
}
