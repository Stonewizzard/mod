package com.example.examplemod;

import com.mojang.serialization.MapCodec;
import java.util.function.BooleanSupplier;
import java.util.function.Supplier;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.*;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtOps;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.resources.Identifier;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.Rotation;
import net.neoforged.neoforge.event.RegisterGameTestsEvent;

public final class SurveyChartTests extends GameTestInstance {
  public static void register(RegisterGameTestsEvent event) {
    var env = event.registerEnvironment(Identifier.parse("examplemod:survey_chart_environment"));
    event.registerTest(Identifier.parse("examplemod:survey_chart"),
        new SurveyChartTests(new TestData<>(env, Level.OVERWORLD,
            Identifier.parse("examplemod:empty_drop_test"), 100, 0, true,
            Rotation.NONE, false, 1, 1, false, 0)));
  }

  private SurveyChartTests(TestData<Holder<TestEnvironmentDefinition<?>>> data) {
    super(data);
  }

  @Override public MapCodec<? extends GameTestInstance> codec() { return MapCodec.unit(this); }

  @Override protected MutableComponent typeDescription() {
    return Component.literal("Survey Chart persistence, one-shot search, retries and loaded markers");
  }

  private static ItemStack reload(GameTestHelper h, ItemStack stack) {
    var ops = h.getLevel().registryAccess().createSerializationContext(NbtOps.INSTANCE);
    return ItemStack.CODEC.parse(ops, ItemStack.CODEC.encodeStart(ops, stack).getOrThrow()).getOrThrow();
  }

  @Override
  public void run(GameTestHelper h) {
    var level = h.getLevel();
    check(h, level.registryAccess().lookupOrThrow(Registries.STRUCTURE).get(SurveyChartItem.STATIONS)
        .filter(tag -> tag.size() == 1).isPresent(), "The station must be in its own locator tag");
    var region = h.absolutePos(new BlockPos(2, 1, 2));
    var blank = new ItemStack(SurveyContent.CHART.get());
    var player = new CompoundTag();
    var chart = blank.copy();
    chart.set(DataComponents.CUSTOM_NAME, Component.literal("Juniper"));
    var data = new CompoundTag();
    data.putString("Other", "keep");
    chart.set(DataComponents.CUSTOM_DATA, CustomData.of(data));
    Supplier<BlockPos> forbidden = () -> { throw h.assertionException("Unexpected structure search"); };
    BooleanSupplier skipPreflight = () -> { throw h.assertionException("Unexpected worldgen preflight"); };
    check(h, SurveyChartItem.resolve(chart, player, Level.NETHER, 10, skipPreflight, forbidden) != null,
        "Neither activate nor search in another dimension");
    var original = chart.copy();
    var unavailable = SurveyChartItem.resolve(chart, player, Level.OVERWORLD, 10, () -> false, forbidden);
    check(h, "This world has no survey stations".equals(unavailable)
        && ItemStack.matches(original, chart) && player.isEmpty(),
        "Disabled structures or incompatible biomes do not start a retry timer or consume a chart");
    var miss = SurveyChartItem.resolve(chart, player, Level.OVERWORLD, 10, () -> true, () -> null);
    check(h, miss != null && SurveyChartItem.destination(chart) == null && chart.getCount() == 1,
        "A missing station keeps the unspent chart");
    chart = reload(h, chart);
    var blocked = SurveyChartItem.resolve(chart, new CompoundTag(), Level.OVERWORLD, 609, () -> true, forbidden);
    check(h, blocked != null && !blocked.equals(miss)
        && SurveyChartItem.resolve(blank, player, Level.OVERWORLD, 609, () -> true, forbidden) != null,
        "The cooldown follows both the chart and the player with distinct feedback");
    int[] searches = {0};
    check(h, SurveyChartItem.resolve(chart, player, Level.OVERWORLD, 610, () -> true, () -> {
      searches[0]++;
      return region;
    }) == null && searches[0] == 1, "Search once when the cooldown expires");
    chart = reload(h, chart);
    check(h, SurveyChartItem.resolve(chart, player, Level.NETHER, 700, skipPreflight, forbidden) != null
        && SurveyChartItem.resolve(chart, player, Level.OVERWORLD, 5000, skipPreflight, forbidden) == null
        && !SurveyChartItem.bind(chart, region.east(10))
        && region.equals(SurveyChartItem.destination(chart))
        && chart.getHoverName().getString().equals("Juniper")
        && chart.get(DataComponents.CUSTOM_DATA).copyTag().getStringOr("Other", "").equals("keep"),
        "A saved chart keeps its original destination, name and unrelated data");
    var broken = blank.copy();
    data.putString(SurveyChartItem.FIX, "broken");
    broken.set(DataComponents.CUSTOM_DATA, CustomData.of(data));
    check(h, SurveyChartItem.resolve(broken, player, Level.OVERWORLD, 5000, skipPreflight, forbidden) != null
        && SurveyChartItem.destination(broken) == null, "A broken seal does not grant a fresh search");

    var cap = region.above(3);
    level.setBlockAndUpdate(cap, BuiltInRegistries.BLOCK
        .getValue(Identifier.withDefaultNamespace("chiseled_red_sandstone")).defaultBlockState());
    check(h, !cap.equals(SurveyChartItem.marker(level, region)), "A carved cap alone is not a beacon");
    var band = BuiltInRegistries.BLOCK.getValue(Identifier.withDefaultNamespace("waxed_oxidized_cut_copper"));
    check(h, band != Blocks.AIR, "The teal band must resolve to a registered block");
    level.setBlockAndUpdate(cap.below(), band.defaultBlockState());
    check(h, cap.equals(SurveyChartItem.marker(level, region)), "Match the band's two blocks");
    check(h, SurveyChartItem.read(level, cap.east(900), 0, region).strength() == 1
        && SurveyChartItem.read(level, cap.east(80), 0, region).strength() == 2
        && SurveyChartItem.read(level, cap.east(40), 0, region).strength() == 3
        && SurveyChartItem.read(level, cap.east(12), 0, region).strength() == 4
        && SurveyChartItem.read(level, cap, 0, region).strength() == 5,
        "The signal gets stronger on approach");
    check(h, SurveyChartItem.bearing(cap.west(), 0, cap).equals("E • Turn left")
        && SurveyChartItem.bearing(cap.east(), 0, cap).equals("W • Turn right")
        && SurveyChartItem.bearing(cap.south(), -180, cap).equals("N • Straight ahead")
        && SurveyChartItem.bearing(cap.north(), 180, cap).equals("S • Turn around"),
        "Compass and relative turns agree from opposite sides");
    var user = h.makeMockServerPlayerInLevel();
    user.setGameMode(GameType.SURVIVAL);
    user.snapTo(cap.getX() + .5, cap.getY(), cap.getZ() + 2.5);
    user.setItemInHand(InteractionHand.MAIN_HAND, chart);
    chart.getItem().use(level, user, InteractionHand.MAIN_HAND);
    check(h, user.getCooldowns().isOnCooldown(chart)
        && region.equals(SurveyChartItem.destination(user.getMainHandItem())),
        "The native air use reports a reading without consuming the item");
    level.setBlockAndUpdate(cap, Blocks.AIR.defaultBlockState());
    check(h, !cap.equals(SurveyChartItem.marker(level, region)), "A damaged marker stops responding");
    var distant = region.east(100000);
    check(h, !level.hasChunkAt(distant)
        && SurveyChartItem.read(level, distant, 0, distant).strength() == 2
        && !level.hasChunkAt(distant), "Unloaded markers yield only the region without generating chunks");
    h.succeed();
  }

  private static void check(GameTestHelper h, boolean success, String message) {
    if (!success) throw h.assertionException(message);
  }
}
