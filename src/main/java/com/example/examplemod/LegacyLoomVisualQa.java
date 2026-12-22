package com.example.examplemod;

import java.util.function.Consumer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.ProblemReporter;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.storage.TagValueInput;
import net.minecraft.world.phys.AABB;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.tick.ServerTickEvent;

/** Disposable integrated QA. Only the old frame, its inventory and the funded rod are fixtures. */
public final class LegacyLoomVisualQa implements Consumer<ServerTickEvent.Post> {
  private final ServerPlayer player;
  private final ServerLevel level;
  private final BlockPos at;
  private final int design, saveAt;
  private final WorkshopBlockEntity bed;
  private final AncientAnvilBlockEntity bank;
  private final ItemStack repaired;
  private int remaining = 24;
  private long time;
  private volatile String trace = "";
  private volatile boolean loaded;

  public LegacyLoomVisualQa(ServerPlayer player, BlockPos at, BlockPos core, int design) {
    this.player = player;
    level = player.level();
    this.at = at;
    this.design = design;
    saveAt = design == 0 ? 24 : 18;
    level.tickRateManager().setTickRate(20);
    level.tickRateManager().setFrozen(true);
    bank = WorkshopArrayTests.bank(level, core);
    var rod = new ItemStack(RunicContent.ROD.get());
    RunicLink.select(player, core).write(rod);
    if (!RunicLink.read(rod).bound() || bank.insertExperience(6, false) != 6)
      throw new IllegalStateException("Could not fund the loom's linked bank");
    player.getInventory().clearContent();
    player.getInventory().setItem(0, rod);
    player.inventoryMenu.broadcastChanges();

    // Reproduce the retired two-rail assembly from WorkshopTests.shapes.
    var front = Direction.NORTH;
    var kind = WorkshopKind.ARRAY;
    bed = WorkshopPattern.build(level, at, front, kind, 7);
    WorkshopPattern.of(kind, bed.layout()).assemble(level, at, front, false);
    var tool = new ItemStack(ArchaeologyTableMenu.tool(1));
    tool.set(DataComponents.CUSTOM_NAME, Component.literal("Flint"));
    tool.setDamageValue(21);
    repaired = tool.copy();
    repaired.setDamageValue(5);
    bed.process().target = tool;
    var tag = bed.getUpdateTag(level.registryAccess());
    tag.putInt("Layout", 7);
    tag.putInt("Design", design);
    bed.loadAdditional(TagValueInput.create(ProblemReporter.DISCARDING, level.registryAccess(), tag));
    WorkshopPattern.of(kind, 7).assemble(level, at, front, true);
    if (!bed.refresh(level) || bed.layout() != 7 || bed.design() != design)
      throw new IllegalStateException("Missing old loom");
    bed.sync();
  }

  public String ticks() { return trace; }
  public boolean loaded() { return loaded; }
  public boolean front() { return design == 0; }

  // Start only after the player's ordinary pull. Allow C six live ticks before its save.
  public void start() {
    if (!level.tickRateManager().isFrozen() || !trace.isEmpty()) throw new IllegalStateException("Bad start");
    check(false);
    trace = "24";
    time = level.getGameTime();
    NeoForge.EVENT_BUS.addListener(ServerTickEvent.Post.class, this);
    if (saveAt == remaining) reload();
    else level.tickRateManager().setFrozen(false);
  }

  private void reload() {
    level.tickRateManager().setFrozen(true);
    var tag = bed.getUpdateTag(level.registryAccess());
    bed.loadAdditional(TagValueInput.create(ProblemReporter.DISCARDING, level.registryAccess(), tag));
    if (!bed.refresh(level)) throw new IllegalStateException("Lost old loom on reload");
    check(false);
    bed.sync();
    loaded = true;
  }

  public void migrated() {
    if (!loaded || !level.tickRateManager().isFrozen() || remaining != saveAt || !level.isEmptyBlock(at.north(2))
        || !level.getBlockState(at.north()).is(AncientAnvilContent.RUNESTONE.get()))
      throw new IllegalStateException("Expected only the outer glass rail to be mined");
    check(true);
  }

  @Override public void accept(ServerTickEvent.Post event) {
    if (level.getGameTime() == time) return; // Frozen for the native break and camera.
    if (level.getGameTime() != ++time) throw new IllegalStateException("Missed server tick");
    remaining--;
    check(loaded);
    trace += "," + remaining;
    if (!loaded && remaining == saveAt) reload();
    if (remaining == 0) NeoForge.EVENT_BUS.unregister(this);
  }

  private void check(boolean migrated) {
    var p = bed.process();
    var area = new AABB(at).inflate(2);
    var shells = level.getEntitiesOfClass(SpindleCocoon.class, area);
    boolean sealed = remaining == 0;
    if (level.getBlockEntity(at) != bed || !bed.formed() || bed.layout() != (migrated ? 11 : 7)
        || bed.design() != (migrated ? 1 : design) || p.phase != (sealed ? 0 : 2)
        || p.duration != (sealed ? 0 : 24) || p.ticks != remaining || !ItemStack.matches(p.target, repaired)
        || bank.storedExperience() != 2 || AnvilExperience.available(player) != 0
        || player.getInventory().countItem(repaired.getItem()) != 0
        || !level.getEntitiesOfClass(ItemEntity.class, area, d -> d.getItem().is(repaired.getItem())).isEmpty()
        || p.cocoon != sealed || shells.size() != (sealed ? 1 : 0)
        || (sealed ? shells.getFirst() != bed.shell() || !bed.shell().isPickable() : bed.shell() != null))
      throw new IllegalStateException("Invalid legacy repair at " + remaining + " ticks left");
    System.out.printf("LEGACY_LOOM savedDesign=%d layout=%d ticks=%d wear=%d bank=2 shells=%d%n",
        design, bed.layout(), remaining, p.target.getDamageValue(), shells.size());
  }
}
