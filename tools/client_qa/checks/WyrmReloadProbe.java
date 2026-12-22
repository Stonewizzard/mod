package com.example.examplemod.client;

import com.example.examplemod.WorkshopBlockEntity;
import com.example.examplemod.WorkshopProcess;
import java.util.function.Consumer;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.tick.ServerTickEvent;

/** Only compiled into the instrumented window. Never write the process or its controller. */
final class WyrmReloadProbe implements Consumer<ServerTickEvent.Post> {
    static volatile int advanced;

    // Only in the disposable world. Keep the server ticking while the recording
    // client has no Wyrm chunk. Removing the ticket leaves the on-site player.
    static void anchor(ServerPlayer player, BlockPos at, boolean hold) {
        var chunk = new net.minecraft.world.level.ChunkPos(at.getX() >> 4, at.getZ() >> 4);
        if (!player.level().setChunkForced(chunk.x(), chunk.z(), hold))
            throw new IllegalStateException("Failed to change the test chunk ticket");
        advanced = 0;
    }

    static void step(ServerPlayer player, BlockPos at) {
        var level = player.level();
        var be = (WorkshopBlockEntity) level.getBlockEntity(at);
        int start = be.process().ticks;
        long now = level.getGameTime();
        NeoForge.EVENT_BUS.addListener(ServerTickEvent.Post.class, new Consumer<ServerTickEvent.Post>() {
            @Override public void accept(ServerTickEvent.Post event) {
                long elapsed = level.getGameTime() - now;
                if (elapsed < 6) return;
                var p = be.process();
                if (elapsed != 6 || level.getBlockEntity(at) != be || start - p.ticks != 6
                        || p.phase != WorkshopProcess.QUENCH || p.chill != 1 || !be.formed())
                    throw new IllegalStateException("Quench did not advance by six real ticks");
                System.out.printf("WYRM_RELOAD stepped %d start=%d remaining=%d%n", now, start, p.ticks);
                advanced = 6;
                NeoForge.EVENT_BUS.unregister(this);
            }
        });
        if (!player.level().getServer().tickRateManager().stepGameIfPaused(6))
            throw new IllegalStateException("Could not step the paused server");
    }

    private final ServerPlayer observer;
    private final BlockPos core;
    private final String test;
    private long heldAt = -1;

    WyrmReloadProbe(ServerPlayer player, BlockPos at, String test) {
        this.observer = player;
        this.core = at;
        this.test = test;
        NeoForge.EVENT_BUS.addListener(ServerTickEvent.Post.class, this);
    }

    @Override public void accept(ServerTickEvent.Post event) {
        var level = observer.level();
        if (level.tickRateManager().isFrozen()) return;
        if (!(level.getBlockEntity(core) instanceof WorkshopBlockEntity be) || !be.formed())
            throw new IllegalStateException("Wyrm lost before snapshot");
        var p = be.process();
        if (p.phase != WorkshopProcess.QUENCH) return;
        long tick = level.getGameTime();
        if (test.equals("reload_wet")) {
            if (heldAt < 0 && p.ticks == 43) {
                WorkshopVisualQa.wyrm(observer, "brake");
                heldAt = tick;
                if (p.chill != 0) throw new IllegalStateException("Failed to stop");
                System.out.println("WYRM_RELOAD brake " + tick + " remaining=" + p.ticks);
            }
            if (p.chill == 0) {
                if (tick - heldAt < 40) return;
                if (p.ticks != 43) throw new IllegalStateException("Cold valve leaked");
                WorkshopVisualQa.wyrm(observer, "turn");
                if (p.chill != 1) throw new IllegalStateException("Failed to reopen");
                System.out.println("WYRM_RELOAD restart " + tick + " remaining=" + p.ticks);
            }
        }
        // Use the regular even-tick synchronization packet for both pictures.
        if ((tick & 1) != 0 || p.ticks > (test.equals("reload_dry") ? 51 : 42)) return;
        if (test.equals("reload_wet") && heldAt < 0) throw new IllegalStateException("No pause");
        level.tickRateManager().setFrozen(true);
        NeoForge.EVENT_BUS.unregister(this);
        System.out.printf("WYRM_RELOAD %s snapshot %d remaining=%d rate=%d%n", test, tick, p.ticks, p.chill);
    }
}
