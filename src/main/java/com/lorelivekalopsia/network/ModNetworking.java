package com.lorelivekalopsia.network;

import com.lorelivekalopsia.LoreLivekalopsia;
import com.lorelivekalopsia.data.PlayerLoreData;
import com.lorelivekalopsia.data.PlayerLoreManager;
import net.fabricmc.fabric.api.networking.v1.PacketByteBufs;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.network.PacketByteBuf;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;
import net.minecraft.util.Identifier;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

public class ModNetworking {
    public static final Identifier TOGGLE_LORE_C2S = new Identifier(LoreLivekalopsia.MOD_ID, "toggle_lore_c2s");
    public static final Identifier SYNC_LORE_S2C = new Identifier(LoreLivekalopsia.MOD_ID, "sync_lore_s2c");

    private static final int TOGGLE_COOLDOWN_TICKS = 10; // 0.5 seconds
    private static final Map<UUID, Integer> LAST_TOGGLE_TICK = new HashMap<>();

    public static void registerServerReceivers() {
        ServerPlayNetworking.registerGlobalReceiver(TOGGLE_LORE_C2S, (server, player, handler, buf, responseSender) -> {
            server.execute(() -> {
                int now = server.getTicks();
                Integer last = LAST_TOGGLE_TICK.get(player.getUuid());
                if (last != null && now - last < TOGGLE_COOLDOWN_TICKS) {
                    // The keybind component shows whatever key this player bound, resolved on their client.
                    player.sendMessage(Text.literal("Clicking ").formatted(Formatting.RED)
                            .append(Text.keybind("key.lorelivekalopsia.toggle_lore").formatted(Formatting.YELLOW))
                            .append(Text.literal(" too much!").formatted(Formatting.RED)), true);
                    return;
                }
                LAST_TOGGLE_TICK.put(player.getUuid(), now);
                PlayerLoreManager.toggleLoreMode(player);
            });
        });
        ServerPlayConnectionEvents.DISCONNECT.register((handler, server) -> LAST_TOGGLE_TICK.remove(handler.getPlayer().getUuid()));
    }

    public static void syncToClient(ServerPlayerEntity player) {
        PlayerLoreData data = PlayerLoreManager.getPlayerData(player);
        PacketByteBuf buf = PacketByteBufs.create();
        buf.writeBoolean(data.isLoreMode());
        buf.writeInt(data.getCanonLives());
        buf.writeInt(com.lorelivekalopsia.config.ModConfig.get().maxLives);
        ServerPlayNetworking.send(player, SYNC_LORE_S2C, buf);
    }
}
