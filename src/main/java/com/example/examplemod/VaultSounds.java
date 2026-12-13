package com.example.examplemod;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.neoforged.neoforge.registries.DeferredHolder;

/** One positional cue per vault transition. Only the server broadcasts these short clips. */
public final class VaultSounds {
  public static final DeferredHolder<SoundEvent, SoundEvent> WAKE = sound("wake");
  public static final DeferredHolder<SoundEvent, SoundEvent> VENT = sound("vent");
  public static final DeferredHolder<SoundEvent, SoundEvent> VICTORY = sound("victory");
  public static final DeferredHolder<SoundEvent, SoundEvent> INTAKE = sound("intake");
  public static final DeferredHolder<SoundEvent, SoundEvent> GROAN = sound("groan");
  public static final DeferredHolder<SoundEvent, SoundEvent> IMPACT = sound("impact");
  public static final DeferredHolder<SoundEvent, SoundEvent> RELEASE = sound("release");

  private VaultSounds() {}

  private static DeferredHolder<SoundEvent, SoundEvent> sound(String cue) {
    return ExampleMod.SOUNDS.register("entity.vault." + cue, SoundEvent::createVariableRangeEvent);
  }

  public static void register() {}

  public static void intake(ServerLevel level, BlockPos pos) {
    level.playSound(null, pos, INTAKE.get(), SoundSource.HOSTILE, .9F, 1F);
  }

  public static void groan(ServerLevel level, BlockPos pos) {
    level.playSound(null, pos, GROAN.get(), SoundSource.HOSTILE, .94F, 1F);
  }

  public static void impact(ServerLevel level, BlockPos pos) {
    level.playSound(null, pos, IMPACT.get(), SoundSource.HOSTILE, 1F, 1F);
  }

  public static void release(ServerLevel level, BlockPos pos) {
    level.playSound(null, pos, RELEASE.get(), SoundSource.HOSTILE, .8F, 1F);
  }
}
