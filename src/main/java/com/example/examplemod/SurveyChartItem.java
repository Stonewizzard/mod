package com.example.examplemod;

import java.util.function.BooleanSupplier;
import java.util.function.Supplier;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.TagKey;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.levelgen.structure.Structure;

/** One regional fix per chart. Only a deliberate use of a blank chart may run vanilla locate. */
public final class SurveyChartItem extends Item {
  static final TagKey<Structure> STATIONS =
      TagKey.create(Registries.STRUCTURE, Identifier.parse("examplemod:survey_station"));
  static final String FIX = "examplemod:survey_fix";
  private static final String MISS = "examplemod:survey_miss";
  private static final int RETRY = 30 * 20;
  private static final String[] BEARINGS = {"S", "SW", "W", "NW", "N", "NE", "E", "SE"};

  public SurveyChartItem(Properties properties) {
    super(properties);
  }

  @Override
  public Component getName(ItemStack stack) {
    var name = super.getName(stack);
    return destination(stack) == null ? name : name.copy().append(" • Survey Station");
  }

  private static CompoundTag data(ItemStack stack) {
    return stack.getOrDefault(DataComponents.CUSTOM_DATA, CustomData.EMPTY).copyTag();
  }

  /** Native locate returns a position in the start chunk, not the cache or its marker. */
  public static BlockPos destination(ItemStack stack) {
    if (!(stack.getItem() instanceof SurveyChartItem)) return null;
    var fix = data(stack).getCompoundOrEmpty(FIX);
    if (!Level.OVERWORLD.identifier().toString().equals(fix.getStringOr("Dimension", ""))) return null;
    var pos = new BlockPos(fix.getIntOr("X", Integer.MIN_VALUE),
        fix.getIntOr("Y", Integer.MIN_VALUE), fix.getIntOr("Z", Integer.MIN_VALUE));
    return valid(pos) ? pos : null;
  }

  private static boolean valid(BlockPos pos) {
    return pos != null && Math.abs((long) pos.getX()) < 30_000_000
        && Math.abs((long) pos.getZ()) < 30_000_000 && Math.abs((long) pos.getY()) < 2048;
  }

  public static boolean bind(ItemStack stack, BlockPos station) {
    if (!(stack.getItem() instanceof SurveyChartItem) || stack.getCount() != 1 || !valid(station))
      return false;
    var root = data(stack);
    if (root.contains(FIX)) return false;
    var fix = new CompoundTag();
    fix.putString("Dimension", Level.OVERWORLD.identifier().toString());
    fix.putInt("X", station.getX());
    fix.putInt("Y", station.getY());
    fix.putInt("Z", station.getZ());
    root.put(FIX, fix);
    root.remove(MISS);
    stack.set(DataComponents.CUSTOM_DATA, CustomData.of(root));
    return true;
  }

  @Override
  public InteractionResult use(Level level, Player user, InteractionHand hand) {
    if (!(user instanceof ServerPlayer player)) return InteractionResult.SUCCESS;
    var chart = player.getItemInHand(hand);
    if (!player.isAlive() || player.isSpectator() || chart.getCount() != 1
        || player.getCooldowns().isOnCooldown(chart)) return InteractionResult.FAIL;

    var world = player.level();
    var origin = player.blockPosition();
    player.getCooldowns().addCooldown(chart, 12);
    var failure = resolve(chart, player.getPersistentData(), world.dimension(), world.getGameTime(),
        () -> available(world), () -> {
          // Never consume the structure's exploration reference.
          var candidate = world.findNearestMapStructure(STATIONS, origin, 4, false);
          return candidate != null && world.getWorldBorder().isWithinBounds(candidate) ? candidate : null;
        });
    if (failure != null) {
      AnvilWork.message(player, failure);
    } else {
      var region = destination(chart);
      if (!world.getWorldBorder().isWithinBounds(region)) {
        AnvilWork.message(player, "Survey station outside the world border");
      } else {
        var signal = read(world, origin, player.getYRot(), region);
        AnvilWork.message(player, signal.text());
        world.playSound(null, origin, SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.PLAYERS,
            .2F + .08F * signal.strength(), .55F + .21F * signal.strength());
      }
    }
    player.containerMenu.broadcastChanges();
    return InteractionResult.SUCCESS;
  }

  /** Read generator metadata only. Placed stations remain usable through already marked charts. */
  static boolean available(ServerLevel world) {
    if (!world.getServer().getWorldGenSettings().options().generateStructures()) return false;
    var stations = world.registryAccess().lookupOrThrow(Registries.STRUCTURE).get(STATIONS);
    if (stations.isEmpty()) return false;
    var source = world.getChunkSource();
    var possible = source.getGenerator().getBiomeSource().possibleBiomes();
    for (var station : stations.get()) {
      if (possible.stream().anyMatch(station.value().biomes()::contains)
          && !source.getGeneratorState().getPlacementsForStructure(station).isEmpty()) return true;
    }
    return false;
  }

  /** Null means a valid destination. Neither passing the chart nor swapping charts skips a miss. */
  static String resolve(ItemStack chart, CompoundTag player, ResourceKey<Level> dimension,
      long now, BooleanSupplier available, Supplier<BlockPos> search) {
    if (!(chart.getItem() instanceof SurveyChartItem) || chart.getCount() != 1) return "Use one survey chart";
    if (!dimension.equals(Level.OVERWORLD)) return "Return to the Overworld to survey";
    var root = data(chart);
    if (root.contains(FIX)) return destination(chart) == null ? "Damaged chart • Cannot read region" : null;

    if (!available.getAsBoolean()) return "This world has no survey stations";
    long remaining = Math.max(waitTime(root, now), waitTime(player, now));
    if (remaining > 0) return "Survey resting • Try again in " + ((remaining + 19) / 20) + "s";
    var region = search.get();
    if (bind(chart, region)) return null;
    root.putLong(MISS, now);
    player.putLong(MISS, now);
    chart.set(DataComponents.CUSTOM_DATA, CustomData.of(root));
    return "No station found • Try another region in 30s";
  }

  private static long waitTime(CompoundTag tag, long now) {
    long last = tag.getLongOr(MISS, -1);
    return last < 0 || last > now ? 0 : RETRY - (now - last);
  }

  public record Signal(int strength, String text) {}

  public static Signal read(ServerLevel level, BlockPos from, float yaw, BlockPos region) {
    double distance = horizontal(from, region);
    if (distance <= 64) {
      var marker = marker(level, region);
      if (marker != null) {
        double range = horizontal(from, marker);
        if (range <= 4) return new Signal(5, "Teal band • Follow the steps by the striped wall");
        return new Signal(range <= 24 ? 4 : 3, bearing(from, yaw, marker)
            + (range <= 24 ? " • Strong" : " • Clear") + " • Teal band");
      }
      if (distance <= 32) return new Signal(2, "Search here • Look for teal below carved red stone");
    }
    String heading = bearing(from, yaw, region);
    if (distance <= 96) return new Signal(2, heading + " • Near the station");
    long rounded = Math.round(distance / 100) * 100;
    return new Signal(1, heading + " • About " + rounded + " blocks");
  }

  private static double horizontal(BlockPos a, BlockPos b) {
    return Math.hypot(b.getX() - a.getX(), b.getZ() - a.getZ());
  }

  static String bearing(BlockPos from, float yaw, BlockPos to) {
    double angle = Math.toDegrees(Math.atan2(from.getX() - to.getX(), to.getZ() - from.getZ()));
    var face = BEARINGS[Math.floorMod((int) Math.round(angle / 45), 8)];
    double delta = Math.IEEEremainder(angle - yaw, 360);
    return face + " • " + (Math.abs(delta) < 15 ? "Straight ahead"
        : Math.abs(delta) > 155 ? "Turn around" : delta > 0 ? "Turn right" : "Turn left");
  }

  /** Five by five chunks at most. Skip unloaded chunks and sections without the carved cap. */
  public static BlockPos marker(ServerLevel level, BlockPos region) {
    var cap = BuiltInRegistries.BLOCK.getValue(Identifier.withDefaultNamespace("chiseled_red_sandstone"));
    var band = BuiltInRegistries.BLOCK.getValue(Identifier.withDefaultNamespace("waxed_oxidized_cut_copper"));
    if (cap == Blocks.AIR || band == Blocks.AIR) return null;
    BlockPos nearest = null;
    int cx = region.getX() >> 4, cz = region.getZ() >> 4;
    for (int x = cx - 2; x <= cx + 2; x++) {
      for (int z = cz - 2; z <= cz + 2; z++) {
        var chunk = level.getChunkSource().getChunkNow(x, z);
        if (chunk == null) continue;
        var sections = chunk.getSections();
        for (int i = 0; i < sections.length; i++) {
          var section = sections[i];
          if (section.hasOnlyAir() || !section.maybeHas(state -> state.is(cap))) continue;
          for (int j = 0; j < 4096; j++) {
            int dx = j & 15, dz = (j >> 4) & 15, dy = j >> 8;
            if (!section.getBlockState(dx, dy, dz).is(cap)) continue;
            var at = new BlockPos(x * 16 + dx, level.getMinY() + i * 16 + dy, z * 16 + dz);
            double distance = horizontal(region, at);
            if (distance <= 32 && (nearest == null || distance < horizontal(region, nearest))
                && level.getWorldBorder().isWithinBounds(at)
                && chunk.getBlockState(at.below()).is(band)) nearest = at;
          }
        }
      }
    }
    return nearest;
  }
}
