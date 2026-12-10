package dev.yns.hud;

import com.google.gson.Gson;
import com.google.gson.JsonObject;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.item.Items;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.WebSocket;
import java.time.Duration;
import java.util.*;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CompletionStage;
import java.util.concurrent.ConcurrentHashMap;

/** Shares your position with teammates through the YNS team relay, and keeps theirs. */
public final class TeamClient {
    public static final class Member {
        public String id, name, dim;
        public int x, y, z, totems;
        public float hp;
        public long seen;
    }

    private static final Gson GSON = new Gson();
    private static final Map<String, Member> MEMBERS = new ConcurrentHashMap<>();
    private static volatile WebSocket socket;
    private static volatile boolean connecting;
    private static volatile String status = "Off";
    private static CompletableFuture<WebSocket> pendingSend = CompletableFuture.completedFuture(null);
    private static String connectedKey = "";
    private static long lastSend, lastAttempt;

    private TeamClient() {}

    public static String status() { return status; }

    public static List<Member> members() {
        List<Member> list = new ArrayList<>(MEMBERS.values());
        list.sort(Comparator.comparing(m -> m.name.toLowerCase(Locale.ROOT)));
        return list;
    }

    /** Called every frame from the render thread. */
    public static void tick(MinecraftClient mc) {
        HudConfig cfg = HudConfig.get();
        if (!cfg.teamEnabled || cfg.teamCode.isBlank() || cfg.teamServer.isBlank() || mc.player == null) {
            disconnect(cfg.teamEnabled ? "Enter a server and team code" : "Off");
            return;
        }
        String key = cfg.teamServer + "|" + cfg.teamCode;
        if (!key.equals(connectedKey)) {
            disconnect("Connecting...");
            connectedKey = key;
            lastAttempt = 0;
        }
        long now = System.currentTimeMillis();
        if (socket == null) {
            if (!connecting && now - lastAttempt > 5000) {
                lastAttempt = now;
                connect(cfg, mc);
            }
            return;
        }
        if (now - lastSend >= 500 && pendingSend.isDone()) {
            lastSend = now;
            sendState(mc);
        }
        MEMBERS.values().removeIf(m -> now - m.seen > 15000);
    }

    public static void reconnect() {
        connectedKey = "";
    }

    private static void connect(HudConfig cfg, MinecraftClient mc) {
        String url = cfg.teamServer.trim();
        if (!url.startsWith("ws://") && !url.startsWith("wss://")) url = "wss://" + url.replaceFirst("^https?://", "");
        final String code = cfg.teamCode.trim();
        final String name = mc.getSession().getUsername();
        final String uuid = mc.player.getUuidAsString();
        connecting = true;
        status = "Connecting...";
        try {
            HttpClient.newHttpClient().newWebSocketBuilder()
                .connectTimeout(Duration.ofSeconds(60)) // free hosts can take a while to wake up
                .buildAsync(URI.create(url), new Listener())
                .whenComplete((ws, err) -> {
                    connecting = false;
                    if (err != null) {
                        status = "Can't reach server";
                        return;
                    }
                    JsonObject hello = new JsonObject();
                    hello.addProperty("type", "hello");
                    hello.addProperty("team", code);
                    hello.addProperty("name", name);
                    hello.addProperty("uuid", uuid);
                    pendingSend = ws.sendText(GSON.toJson(hello), true);
                    socket = ws;
                    status = "Connected";
                });
        } catch (Exception e) {
            connecting = false;
            status = "Invalid server address";
        }
    }

    private static void sendState(MinecraftClient mc) {
        ClientPlayerEntity p = mc.player;
        WebSocket ws = socket;
        if (p == null || mc.world == null || ws == null) return;
        JsonObject s = new JsonObject();
        s.addProperty("type", "state");
        s.addProperty("x", p.getBlockX());
        s.addProperty("y", p.getBlockY());
        s.addProperty("z", p.getBlockZ());
        s.addProperty("dim", mc.world.getRegistryKey().getValue().getPath());
        s.addProperty("hp", Math.round((p.getHealth() + p.getAbsorptionAmount()) * 10f) / 10f);
        s.addProperty("totems", p.getInventory().count(Items.TOTEM_OF_UNDYING));
        pendingSend = ws.sendText(GSON.toJson(s), true).exceptionally(e -> null);
    }

    private static void disconnect(String newStatus) {
        WebSocket ws = socket;
        socket = null;
        if (ws != null) ws.abort();
        MEMBERS.clear();
        connectedKey = "";
        status = newStatus;
    }

    private static final class Listener implements WebSocket.Listener {
        private final StringBuilder buffer = new StringBuilder();

        @Override
        public CompletionStage<?> onText(WebSocket ws, CharSequence data, boolean last) {
            buffer.append(data);
            if (last) {
                handle(buffer.toString());
                buffer.setLength(0);
            }
            ws.request(1);
            return null;
        }

        private void handle(String text) {
            try {
                JsonObject o = GSON.fromJson(text, JsonObject.class);
                String type = o.get("type").getAsString();
                String id = o.get("id").getAsString();
                if (type.equals("leave")) {
                    MEMBERS.remove(id);
                } else if (type.equals("state")) {
                    Member m = MEMBERS.computeIfAbsent(id, k -> new Member());
                    m.id = id;
                    m.name = o.get("name").getAsString();
                    m.x = o.get("x").getAsInt();
                    m.y = o.get("y").getAsInt();
                    m.z = o.get("z").getAsInt();
                    m.dim = o.get("dim").getAsString();
                    m.hp = o.get("hp").getAsFloat();
                    m.totems = o.get("totems").getAsInt();
                    m.seen = System.currentTimeMillis();
                }
            } catch (Exception ignored) {}
        }

        @Override
        public CompletionStage<?> onClose(WebSocket ws, int code, String reason) {
            lost(ws, "Disconnected" + (reason == null || reason.isEmpty() ? "" : ": " + reason));
            return null;
        }

        @Override
        public void onError(WebSocket ws, Throwable error) {
            lost(ws, "Connection lost");
        }

        private void lost(WebSocket ws, String why) {
            if (socket == ws) {
                socket = null;
                MEMBERS.clear();
                status = why + " (retrying)";
            }
        }
    }
}
