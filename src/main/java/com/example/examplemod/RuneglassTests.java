package com.example.examplemod;

import com.mojang.serialization.MapCodec;
import java.util.*;
import net.minecraft.core.*;
import net.minecraft.gametest.framework.*;
import net.minecraft.network.chat.*;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.*;
import net.minecraft.world.item.crafting.*;
import net.minecraft.world.level.*;
import net.minecraft.world.level.block.*;

/** Real crafting manager resolution, recoloring, recovery and dedicated lens identity. */
public final class RuneglassTests {
  public static void register(net.neoforged.neoforge.event.RegisterGameTestsEvent e) {
    var id = Identifier.parse("examplemod:runeglass");
    var env = e.registerEnvironment(id);
    e.registerTest(
        id,
        new Test(
            new TestData<>(
                env,
                Level.OVERWORLD,
                Identifier.parse("examplemod:empty_drop_test"),
                100,
                0,
                true,
                Rotation.NONE,
                false,
                1,
                1,
                false,
                0)));
  }

  static final class Test extends GameTestInstance {
    Test(TestData<Holder<TestEnvironmentDefinition<?>>> d) {
      super(d);
    }

    public MapCodec<? extends GameTestInstance> codec() {
      return MapCodec.unit(this);
    }

    protected MutableComponent typeDescription() {
      return Component.literal("Runeglass actual recipes and lens materials");
    }

    public void run(GameTestHelper h) {
      var clear = RuneglassContent.get("clear");
      craft(
          h,
          List.of(
              Items.GLASS,
              Items.GLASS,
              Items.GLASS,
              Items.GLASS,
              AncientAnvilContent.RUNESTONE_ITEM.get(),
              Items.GLASS,
              Items.GLASS,
              Items.GLASS,
              Items.GLASS),
          clear.asItem(),
          8);
      for (var color : DyeColor.values()) {
        var key = color.name().toLowerCase(Locale.ROOT);
        var block = RuneglassContent.get(key);
        var dye =
            net.minecraft.core.registries.BuiltInRegistries.ITEM.getValue(
                Identifier.withDefaultNamespace(key + "_dye"));
        // Recoloring accepts existing dyed Runeglass, preserving the lens material investment.
        var old = RuneglassContent.get("blue").asItem();
        craft(h, List.of(old, old, old, old, dye, old, old, old, old), block.asItem(), 8);
        check(
            h,
            block.defaultBlockState().is(AnvilTierSix.GLASS)
                && AnvilTierSix.glassKey(block).equals(key),
            "Dyed Runeglass identity/tag: " + key);
      }
      craft(
          h,
          List.of(
              Items.AIR,
              Items.AMETHYST_SHARD,
              Items.AIR,
              Items.AMETHYST_SHARD,
              clear.asItem(),
              Items.AMETHYST_SHARD,
              Items.AIR,
              Items.AMETHYST_SHARD,
              Items.AIR),
          RuneglassContent.get("tinted").asItem(),
          2);
      var pos = h.absolutePos(new BlockPos(3, 2, 3));
      for (var entry : RuneglassContent.BLOCKS.entrySet()) {
        var block = entry.getValue().get();
        var state = block.defaultBlockState();
        h.getLevel().setBlock(pos, state, 3);
        var drops = Block.getDrops(state, h.getLevel(), pos, null);
        check(
            h,
            drops.size() == 1
                && drops.getFirst().is(block.asItem())
                && drops.getFirst().getCount() == 1,
            "Runeglass recovery retains variant: " + entry.getKey());
      }
      check(
          h,
          AnvilTierSix.glassKey(Blocks.GLASS) == null
              && AnvilTierSix.glassKey(
                      net.minecraft.core.registries.BuiltInRegistries.BLOCK.getValue(
                          Identifier.withDefaultNamespace("blue_stained_glass")))
                  == null,
          "Vanilla glass cannot satisfy the new dedicated lens");
      check(
          h,
          new ItemStack(AncientAnvilContent.CANOPY_KEYSTONE_ITEM.get())
              .getHoverName()
              .getString()
              .equals("Runestone of the Sky"),
          "Sky display rename retains existing registered block");
      System.out.println(
          "RUNEGLASS_CHECK: PASS: clear recipe, sixteen dyes/recoloring, tinted recipe, eighteen"
              + " recoverable blocks and dedicated lens identity");
      h.succeed();
    }
  }

  static void craft(GameTestHelper h, List<Item> items, Item out, int count) {
    var input =
        CraftingInput.of(
            3,
            3,
            items.stream().map(i -> i == Items.AIR ? ItemStack.EMPTY : new ItemStack(i)).toList());
    var recipe =
        h.getLevel()
            .getServer()
            .getRecipeManager()
            .getRecipeFor(RecipeType.CRAFTING, input, h.getLevel());
    check(
        h,
        recipe.isPresent()
            && recipe.get().value().assemble(input).is(out)
            && recipe.get().value().assemble(input).getCount() == count,
        "Runeglass recipe resolves exact reviewed cost/output: " + out);
  }

  static void check(GameTestHelper h, boolean value, String why) {
    ForgeRuneTests.check(h, value, why);
  }
}
