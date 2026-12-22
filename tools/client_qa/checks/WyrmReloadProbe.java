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
