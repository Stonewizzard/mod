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
  }
}
