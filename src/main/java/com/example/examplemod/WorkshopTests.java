package com.example.examplemod;

import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Holder;
import net.minecraft.gametest.framework.*;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.resources.Identifier;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Rotation;
import net.neoforged.neoforge.event.RegisterGameTestsEvent;

public final class WorkshopTests extends GameTestInstance {
  private final String scenario;

  public static void register(RegisterGameTestsEvent event) {
    for (var name : new String[] {"workshop_shapes", "workshop_controls", "workshop_arrays"}) {
      var env = event.registerEnvironment(Identifier.parse("examplemod:" + name + "_env"));
      event.registerTest(Identifier.parse("examplemod:" + name), new WorkshopTests(
          new TestData<>(env, Level.OVERWORLD, Identifier.parse("examplemod:empty_drop_test"),
              150, 0, true, Rotation.NONE, false, 1, 1, false, 0), name));
    }
  }

  private WorkshopTests(TestData<Holder<TestEnvironmentDefinition<?>>> data, String scenario) {
    super(data);
    this.scenario = scenario;
  }

  @Override public MapCodec<? extends GameTestInstance> codec() { return MapCodec.unit(this); }
  @Override protected MutableComponent typeDescription() { return Component.literal(scenario); }

  @Override
  public void run(GameTestHelper h) {
    switch (scenario) {
      case "workshop_shapes" -> shapes(h);
      case "workshop_controls" -> WorkshopProcessTests.run(h);
      case "workshop_arrays" -> WorkshopArrayTests.run(h);
    }
    h.succeed();
  }

  private void shapes(GameTestHelper h) {
    var level = h.getLevel();
    var pos = h.absolutePos(new BlockPos(3, 2, 3));
    for (var pattern : WorkshopPattern.ALL) {
      for (var front : Direction.Plane.HORIZONTAL) {
        var be = WorkshopPattern.build(level, pos, front, pattern.kind, pattern.layout);
        String label = pattern.kind + " " + pattern.layout + " " + front;
        if (!be.formed() || be.layout() != pattern.layout) throw h.assertionException("Form " + label);
        var cell = pattern.cells.stream().filter(c -> c.symbol() == '#').findFirst().orElseThrow();
        var gap = cell.at(pos, front);
        level.removeBlock(gap, false);
        if (be.refresh(level) || be.formed()) throw h.assertionException("Missing stone " + label);
        level.setBlockAndUpdate(gap, cell.state(pattern.kind, front));
        if (!be.refresh(level)) throw h.assertionException("Repair " + label);
        for (var c : pattern.cells) if (c.symbol() != '_')
          level.setBlock(c.at(pos, front), net.minecraft.world.level.block.Blocks.AIR.defaultBlockState(), 2);
      }
    }
    // Remove a channel mid-infusion, save/load the paused operation, then mine the rune.
    var be = WorkshopPattern.build(level, pos, Direction.SOUTH, WorkshopKind.STILL, 0);
    var p = be.process();
    p.fluid = 3;
    p.target = StrengthViseTests.target();
    p.phase = WorkshopProcess.INFUSE;
    p.ticks = p.duration = 60;
    var channel = pos.east(2).above(4);
    var pipe = level.getBlockState(channel);
    level.removeBlock(channel, false);
    WorkshopBlockEntity.tick(level, pos, be.getBlockState(), be);
    if (be.formed() || p.ticks != 60) throw h.assertionException("No work through a broken pipe");
    var tag = be.getUpdateTag(level.registryAccess());
    be.loadAdditional(net.minecraft.world.level.storage.TagValueInput.create(
        net.minecraft.util.ProblemReporter.DISCARDING, level.registryAccess(), tag));
    level.setBlockAndUpdate(channel, pipe);
    WorkshopBlockEntity.tick(level, pos, be.getBlockState(), be);
    if (!be.formed() || p.ticks != 59 || p.fluid != 3 || p.target.isEmpty())
      throw h.assertionException("Repair and resume the original operation after load");
    level.destroyBlock(pos, true);
    var rune = WorkshopContent.RUNES.get(WorkshopKind.STILL).get();
    var drops = level.getEntitiesOfClass(net.minecraft.world.entity.item.ItemEntity.class,
        new net.minecraft.world.phys.AABB(pos).inflate(2), e -> e.getItem().is(rune.asItem()));
    if (drops.size() != 1) throw h.assertionException("One portable tank");
    var state = rune.defaultBlockState().setValue(WorkshopBlock.FACING, Direction.SOUTH);
    level.setBlockAndUpdate(pos, state);
    rune.setPlacedBy(level, pos, state, null, drops.getFirst().getItem());
    var replacement = (WorkshopBlockEntity) level.getBlockEntity(pos);
    if (replacement.process().fluid != 3 || !replacement.process().target.isEmpty()
        || replacement.process().ticks != 0) throw h.assertionException("Only banked fluid travels");
  }
}
