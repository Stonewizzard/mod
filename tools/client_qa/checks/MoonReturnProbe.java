package com.example.examplemod.client;

import com.example.examplemod.WorkshopBlockEntity;
import com.example.examplemod.WorkshopKind;
import com.example.examplemod.WorkshopProcess;
import java.util.function.Consumer;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.tick.ServerTickEvent;

/** Pause the disposable window for pictures. Never set the countdown, phase, cost or rolls. */
final class MoonReturnProbe implements Consumer<ServerTickEvent.Post> {
    private record Stop(int tank, int remaining) {}

    // The first idle is out of view. At 22 remaining the server has played the first
    // two-measure landing sound. Let the rest of that infusion run through to idle.
    private static final Stop[] STOPS = {
        new Stop(5, 24), new Stop(2, 0), new Stop(2, 24), new Stop(2, 22), new Stop(0, 0)
    };
    private final ServerPlayer observer;
    private final WorkshopBlockEntity controller;
    private int next;

    MoonReturnProbe(ServerPlayer observer, BlockPos at) {
        if (!(observer.level().getBlockEntity(at) instanceof WorkshopBlockEntity be)
                || be.kind() != WorkshopKind.STILL || be.layout() != 1 || be.design() != 2)
            throw new IllegalStateException("Expected Moonfall");
        this.observer = observer;
        this.controller = be;
        NeoForge.EVENT_BUS.addListener(ServerTickEvent.Post.class, this);
    }

    @Override public void accept(ServerTickEvent.Post event) {
        var level = observer.level();
        if (level.tickRateManager().isFrozen()) return;
        if (level.getBlockEntity(controller.getBlockPos()) != controller || !controller.formed())
            throw new IllegalStateException("Lost Moonfall controller");
        var p = controller.process();
        var stop = STOPS[next];
        if (p.ticks != stop.remaining || p.fluid != stop.tank) return;
        if (p.ticks == 0 ? p.phase != WorkshopProcess.IDLE
                : p.phase != WorkshopProcess.INFUSE || p.duration != 60 || p.infusionCost() != (p.fluid == 5 ? 3 : 2))
            throw new IllegalStateException("Unexpected Moonfall process");
        level.tickRateManager().setFrozen(true);
        // The ordinary two-tick sync may have last reported 25. Transmit the actual
        // block entity on this tick as well, then verify the received count in the driver.
        observer.connection.send(controller.getUpdatePacket());
        System.out.printf("MOON_MATCH hold=%d time=%d tank=%d remaining=%d choice=%d%n",
                next, level.getGameTime(), p.fluid, p.ticks, p.choice);
        if (++next == STOPS.length) NeoForge.EVENT_BUS.unregister(this);
    }
}
