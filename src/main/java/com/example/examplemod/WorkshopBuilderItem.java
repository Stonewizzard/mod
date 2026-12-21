package com.example.examplemod;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.shapes.Shapes;
import net.neoforged.neoforge.common.util.BlockSnapshot;

/** Creative construction shortcut. The real frame replaces the placement, with no extra controller. */
final class WorkshopBuilderItem extends BlockItem {
  private static final String KEY = "examplemod:workshop_plan";

  // Explicit selection order, independent of the append-only frame indices in world saves.
  enum Design {
    GUARDIAN(WorkshopKind.FOUNDRY, 1, WorkshopKind.FOUNDRY.title),
    PRESS(WorkshopKind.STILL, 1, WorkshopKind.STILL.title),
    BATH(WorkshopKind.BATH), UNVEILER(WorkshopKind.UNVEILER), TRANSFER(WorkshopKind.TRANSFER),
    INFLUENCE(WorkshopKind.INFLUENCE),
    TEMPLE(WorkshopKind.SCULK, 1, "Sculk Temple"),
    CIRCLE(WorkshopKind.ARRAY, 2, "Soul Willow"),
    CROSS(WorkshopKind.ARRAY, WorkshopPattern.SPINDLE, "Spindle Hollow");

    final String title;
    private final Footprint footprint;

    Design(WorkshopKind kind) { this(kind, WorkshopPattern.current(kind).getFirst(), kind.title); }

    Design(WorkshopKind kind, int layout, String title) {
      this.title = title;
      footprint = new Footprint(WorkshopPattern.of(kind, layout), title);
    }

    Footprint footprint() { return footprint; }
  }

  static final class Footprint {
    final WorkshopPattern pattern;
    final String title;
    final int minX, maxX, minZ, maxZ, bottom, top;

    Footprint(WorkshopPattern pattern, String title) {
      this.pattern = pattern;
      this.title = title;
      var x = pattern.cells.stream().mapToInt(WorkshopPattern.Cell::x).summaryStatistics();
      var z = pattern.cells.stream().mapToInt(WorkshopPattern.Cell::z).summaryStatistics();
      minX = x.getMin();
      maxX = x.getMax();
      minZ = z.getMin();
      maxZ = z.getMax();
      var y = pattern.cells.stream().mapToInt(WorkshopPattern.Cell::y).summaryStatistics();
      bottom = y.getMin();
      top = y.getMax();
    }

    String label() {
      return title + " • " + (maxX-minX+1) + "×" + (maxZ-minZ+1) + "×" + (top-bottom+1);
    }

    BlockPos origin(BlockPos center, Direction front) {
      return center.above(-bottom).relative(front, minZ).relative(front.getClockWise(), (minX+maxX)/2);
    }
  }

  WorkshopBuilderItem(Block block, Properties properties) {
    super(block, properties);
  }

  // The temporary Creative item places its own controller, outside the Builder's saved cycle.
  static final class Bell extends BlockItem {
    private final Footprint footprint = new Footprint(WorkshopPattern.of(WorkshopKind.BELL, 0),
        WorkshopKind.BELL.title);

    Bell(WorkshopBlock block, Properties properties) {
      super(block, properties);
    }

    @Override
    public InteractionResult place(BlockPlaceContext context) {
      if (!allowed(context.getPlayer())) return InteractionResult.FAIL;
      return placeWorkshop(context, footprint, footprint.label());
    }
  }

  static Design selected(ItemStack stack) {
    var data = stack.getOrDefault(DataComponents.CUSTOM_DATA, CustomData.EMPTY).copyTag();
    var id = data.getStringOr(KEY, "");
    for (var design : Design.values()) if (design.name().equals(id)) return design;
    if (id.equals("SCULK")) return Design.TEMPLE;
    return id.equals("STILL") ? Design.PRESS : Design.GUARDIAN;
  }

  static int style(ItemStack stack) {
    return selected(stack).footprint().pattern.buildDesign();
  }

  private static String label(ItemStack stack) {
    return selected(stack).footprint().label() + " • " + designName(stack);
  }

  private static String designName(ItemStack stack) {
    var selection = selected(stack);
    int style = style(stack);
    String name = switch (selection) {
      case GUARDIAN -> "Basalt Wyrm";
      case PRESS -> "Moonfall";
      case BATH -> "Bluefall Weir";
      case UNVEILER -> "Cartographer’s Archive";
      case TRANSFER -> "Cinderstamp";
      case INFLUENCE -> "Far Kingdoms";
      case TEMPLE -> "First Scream";
      case CIRCLE -> "Lanternheart";
      case CROSS -> "";
    };
    return String.format(java.util.Locale.ROOT, "%02d%c", selection.ordinal() + 1, 'A' + style)
        + (name.isEmpty() ? "" : " " + name);
  }

  @Override
  public Component getName(ItemStack stack) {
    return Component.translatable("block.examplemod.workshop_builder")
        .append(" • " + selected(stack).footprint().title + " • " + designName(stack));
  }

  private static boolean allowed(Player player) {
    return player != null && player.isCreative() && player.isAlive()
        && !player.isSpectator() && player.getAbilities().mayBuild;
  }

  private InteractionResult cycle(Player player, ItemStack stack) {
    if (player instanceof ServerPlayer server) {
      var designs = Design.values();
      var next = designs[(selected(stack).ordinal() + 1) % designs.length];
      var data = stack.getOrDefault(DataComponents.CUSTOM_DATA, CustomData.EMPTY).copyTag();
      data.putString(KEY, next.name());
      data.remove("examplemod:workshop_design");
      stack.set(DataComponents.CUSTOM_DATA, CustomData.of(data));
      AnvilWork.message(server, label(stack));
      server.getCooldowns().addCooldown(stack, 4);
    }
    return InteractionResult.SUCCESS;
  }

  @Override
  public InteractionResult use(Level level, Player player, InteractionHand hand) {
    if (!allowed(player)) return InteractionResult.FAIL;
    var stack = player.getItemInHand(hand);
    if (player.isShiftKeyDown()) return cycle(player, stack);
    if (player instanceof ServerPlayer server) {
      AnvilWork.message(server, label(stack));
      server.getCooldowns().addCooldown(stack, 4);
    }
    return InteractionResult.SUCCESS;
  }

  @Override
  public InteractionResult place(BlockPlaceContext context) {
    var player = context.getPlayer();
    if (!allowed(player)) return InteractionResult.FAIL;
    var stack = context.getItemInHand();
    if (player.isShiftKeyDown()) return cycle(player, stack);
    return placeWorkshop(context, selected(stack).footprint(), label(stack));
  }

  private static InteractionResult placeWorkshop(BlockPlaceContext context, Footprint design, String label) {
    if (!(context.getLevel() instanceof ServerLevel level)) return InteractionResult.SUCCESS;
    if (!(context.getPlayer() instanceof ServerPlayer server)) return InteractionResult.FAIL;
    var stack = context.getItemInHand();
    var front = context.getHorizontalDirection().getOpposite();
    var origin = design.origin(context.getClickedPos(), front);
    var right = front.getCounterClockWise();
    var a = origin.above(design.bottom).relative(right, design.minX).relative(front, -design.minZ);
    var b = origin.relative(right, design.maxX).relative(front, -design.maxZ).above(design.top);
    for (var at : BlockPos.betweenClosed(a, b)) {
      if (!level.isInWorldBounds(at) || !level.hasChunkAt(at)
          || !level.getWorldBorder().isWithinBounds(at) || !level.mayInteract(server, at)
          || !server.mayUseItemAt(at, context.getClickedFace(), stack)
          || !level.getBlockState(at).isAir()) {
        AnvilWork.message(server, design.label() + " • Blocked at " + at.toShortString());
        return InteractionResult.FAIL;
      }
    }
    if (!level.isUnobstructed(null, Shapes.create(new AABB(a).minmax(new AABB(b))))) {
      AnvilWork.message(server, "Stand clear of the workshop footprint");
      return InteractionResult.FAIL;
    }
    if (!assemble(level, server, design.pattern, origin, front)) {
      AnvilWork.message(server, "Could not place the workshop here");
      return InteractionResult.FAIL;
    }
    if (level.getBlockEntity(origin) instanceof WorkshopBlockEntity be) be.setDesign(design.pattern.buildDesign());
    AnvilWork.message(server, label);
    return InteractionResult.SUCCESS;
  }

  private static boolean assemble(ServerLevel level, ServerPlayer player, WorkshopPattern plan,
      BlockPos origin, Direction front) {
    // Enclose the bath before adding water. Leave normal rune formation to the next server check,
    // after NeoForge's item placement event has accepted the entire group.
    var blocks = plan.cells.stream().filter(cell -> cell.symbol() != '_')
        .sorted(Comparator.comparingInt(cell -> switch (cell.symbol()) {
          case '@' -> 2;
          case 'w' -> 1;
          default -> 0;
        })).toList();
    List<BlockSnapshot> placed = new ArrayList<>();
    boolean complete = false;
    try {
      for (var cell : blocks) {
        var at = cell.at(origin, front);
        if (!level.getBlockState(at).isAir()) return false;
        placed.add(BlockSnapshot.create(level.dimension(), level, at));
        if (!level.setBlock(at, cell.state(plan.kind, front), Block.UPDATE_CLIENTS)) return false;
      }
      complete = level.getBlockEntity(origin) instanceof WorkshopBlockEntity
          && plan.missing(level, origin, front, player) == null;
      return complete;
    } finally {
      if (!complete) for (var snapshot : placed.reversed()) snapshot.restore(Block.UPDATE_CLIENTS);
    }
  }
}
