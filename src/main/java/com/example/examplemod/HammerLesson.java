package com.example.examplemod;

import static com.example.examplemod.SpecimenVolume.*;

import net.minecraft.core.Direction;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.GameType;

/** The workshop spread starts with a single reproducible cut in an ordinary core specimen. */
public final class HammerLesson {
  public static final int START = cell(8, 5, 0);
  public static final int EDGE = cell(5, 8, 2);
  public static final SpecimenVolume EXAMPLE =
      new SpecimenVolume().work(START, Direction.NORTH, Tool.HAMMER);

  private static final Identifier ID = Identifier.fromNamespaceAndPath(ExampleMod.MODID, "read_the_edge");

  public static boolean earned(ServerPlayer player) {
    var entry = player.level().getServer().getAdvancements().get(ID);
    return entry != null && player.getAdvancements().getOrStartProgress(entry).isDone();
  }

  /** Called only after the server commits a stroke. No tutorial flag or specific layout required. */
  static boolean award(ServerPlayer player, SpecimenVolume before, SpecimenVolume after,
      int target, Direction face, Tool tool) {
    if (tool != Tool.HAMMER || player.isSpectator()
        || player.gameMode.getGameModeForPlayer() == GameType.SPECTATOR
        || before.material(target) != Material.ROCK || after.material(target) != Material.AIR
        || before.condition() != after.condition() || earned(player)) return false;
    boolean risk = false;
    for (var other : Direction.values()) {
      if (other != face && before.exposed(target, other)
          && before.preview(target, other, Tool.HAMMER).damage() > 0) {
        risk = true;
        break;
      }
    }
    // At zero condition even a risky strike leaves condition unchanged.
    if (!risk || before.preview(target, face, Tool.HAMMER).damage() != 0) return false;
    var entry = player.level().getServer().getAdvancements().get(ID);
    return entry != null && player.getAdvancements().award(entry, "safe_edge");
  }

  private HammerLesson() {}
}
