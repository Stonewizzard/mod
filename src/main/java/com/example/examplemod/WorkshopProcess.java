package com.example.examplemod;

import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

/** The structure owns the staged materials. A paused or interrupted pour has no hidden inventory. */
public final class WorkshopProcess {
  public static final int IDLE = 0, MELT = 1, QUENCH = 2, DISTILL = 3, INFUSE = 4, TREAT = 5;
  public static final int CAPACITY = 12;
  public static final int BELL_TICKS = 168;
  private final WorkshopKind kind;
  public ItemStack target = ItemStack.EMPTY;
  public ItemStack donor = ItemStack.EMPTY;
  public ItemStack hot = ItemStack.EMPTY;
  public ItemStack cold = ItemStack.EMPTY;
  public ItemStack cast = ItemStack.EMPTY, third = ItemStack.EMPTY;
  public ItemStack lavaAdditive = ItemStack.EMPTY, waterAdditive = ItemStack.EMPTY;
  public static final int LAVA_CAPACITY = 10;
  public int lavaBuckets;
  public boolean water, cooled;
  public int fluid, ticks, duration, phase, choice;
  // A completed Spindle repair stays sealed even during subsequent paid passes.
  public boolean cocoon;

  // Deliberately not saved. Only the same player may approve that exact preview for 15 seconds.
  private record Preview(int player, long expires, WorkshopPort port, int choice, int units,
                         ItemStack target, ItemStack donor) {}
  private Preview preview;

  public WorkshopProcess(WorkshopKind kind) {
    this.kind = kind;
  }

  // Display stacks live only in the temporary cycle sent to renderers.
  static WorkshopProcess demonstration(WorkshopBlockEntity be, ServerLevel level, WorkshopPort port) {
    var p = new WorkshopProcess(be.kind());
    if (be.kind() == WorkshopKind.ARRAY) {
      if (be.layout() % 2 == 1) p.target = new ItemStack(ExampleMod.ARCHAEOLOGY_DRILL.get());
      p.cocoon = be.plan().spindle() && port == WorkshopPort.PULL;
      WorkshopArray.pulse(be, level, p);
    } else if (be.kind() == WorkshopKind.FOUNDRY) {
      p.target = new ItemStack(AncientAnvilContent.INGOT.get());
      p.donor = new ItemStack(Items.COPPER_INGOT);
      p.lavaBuckets = LAVA_CAPACITY;
      p.water = true;
      p.cast = new ItemStack(FoundryCasts.CONNECTOR.get());
      p.start(MELT, 100);
    } else if (be.kind() == WorkshopKind.STILL && port == WorkshopPort.DONOR) {
      p.donor = CreativeAncientParts.sample(ArtifactProfile.Find.PICKAXE_BRIDGE);
      p.start(DISTILL, 80);
    } else {
      boolean bridge = be.kind() == WorkshopKind.BELL && port == WorkshopPort.PULL
          || be.kind() == WorkshopKind.INFLUENCE && port == WorkshopPort.RIGHT;
      p.target = CreativeAncientParts.sample(bridge ? ArtifactProfile.Find.PICKAXE_BRIDGE
          : ArtifactProfile.Find.PICKAXE_LEFT);
      if (be.kind() == WorkshopKind.STILL) {
        p.resetSelection();
        p.fluid = CAPACITY;
        p.start(INFUSE, 60);
      } else {
        if (be.kind() == WorkshopKind.GRAFTING || be.kind() == WorkshopKind.TRANSFER)
          p.donor = CreativeAncientParts.sample(ArtifactProfile.Find.PICKAXE_BRIDGE);
        // The temple paints the moving stain only on an already corrupted offering.
        if (be.kind() == WorkshopKind.SCULK)
          ComponentWork.apply(ComponentStationKind.CORRUPTOR, p.target, 0, RandomSource.create(0L));
        p.choice = switch (be.kind()) {
          case GRAFTING -> 8;
          case BELL -> 16;
          case UNVEILER -> port == WorkshopPort.SELECT ? 9 : 0;
          case INFLUENCE -> port == WorkshopPort.RIGHT ? 1 : 0;
          default -> 0;
        };
        p.start(TREAT, be.kind() == WorkshopKind.BELL ? BELL_TICKS : 50);
      }
    }
    return p;
  }

  public static String offeringHint(boolean creative) {
    return creative ? "Place to corrupt permanently" : "Place to corrupt permanently • 100 XP points";
  }

  public static boolean offeringEligible(ItemStack stack) {
    return WorkshopTreatments.valid(stack, false);
  }

  /** Summit only. The old chamber keeps its two-step control, including on old saves.
   * Commit the result and the cost together before the first visible tick. */
  String offer(ServerPlayer player, InteractionHand hand, WorkshopPort port) {
    if (kind != WorkshopKind.SCULK || !player.isAlive() || player.isSpectator()
        || !player.getAbilities().mayBuild || hand != InteractionHand.MAIN_HAND)
      return "Use your main hand at the summit";
    if (phase != IDLE) return "The sculk is feeding • Wait for the chime";
    var held = player.getItemInHand(hand);
    if (port != WorkshopPort.TARGET || held.isEmpty() && target.isEmpty())
      return offeringHint(player.getAbilities().instabuild) + " • Stats may worsen";
    // A component left unconfirmed by an older build can be lifted safely.
    if (held.isEmpty()) return seat(player, hand, false, false);
    if (!target.isEmpty()) return "Take the previous offering with an empty hand";
    if (!offeringEligible(held)) return "Use one recovered, uncorrupted component";
    if (!player.getAbilities().instabuild && AnvilExperience.available(player) < 100)
      return "Need 100 XP points to corrupt";
    var result = held.copy();
    if (!ComponentWork.apply(ComponentStationKind.CORRUPTOR, result, 0, player.getRandom()))
      return "The sculk rejected this component";
    if (!AnvilExperience.spend(player, 100)) return "Need 100 XP points to corrupt";
    preview = null;
    player.setItemInHand(hand, ItemStack.EMPTY);
    target = result;
    choice = 0;
    start(TREAT, 50);
    return "The sculk has claimed the component • Corruption is permanent";
  }

  public String use(ServerPlayer player, InteractionHand hand, WorkshopPort port) {
    return use(player, hand, port, false);
  }

  String use(ServerPlayer player, InteractionHand hand, WorkshopPort port, boolean builderControls) {
    if (!player.isAlive() || player.isSpectator() || !player.getAbilities().mayBuild)
      return "Cannot operate this workshop";
    if (kind == WorkshopKind.FOUNDRY) return foundry(player, hand, port);
    if (phase != IDLE) return kind == WorkshopKind.BELL
        ? "Wait for the bell to settle" : "Working • Wait for the chime";
    var held = player.getItemInHand(hand);
    if (port == WorkshopPort.TARGET) return seat(player, hand, false, builderControls);
    if (port == WorkshopPort.DONOR && (kind == WorkshopKind.STILL || kind == WorkshopKind.TRANSFER
        || kind == WorkshopKind.GRAFTING)) {
      if (kind == WorkshopKind.STILL && !donor.isEmpty() && held.isEmpty())
        return distill(player, hand);
      return seat(player, hand, true, builderControls);
    }
    if (kind == WorkshopKind.STILL && port == WorkshopPort.FRAME)
      return "Runic Distillate • " + fluid + "/" + CAPACITY + " measures";
    if (kind == WorkshopKind.BELL) {
      if (target.isEmpty()) return "Place a recovered component on the stump";
      if (port != WorkshopPort.PULL) return describe(builderControls);
    }
    if (target.isEmpty()) return describe(builderControls);
    boolean realm = kind == WorkshopKind.INFLUENCE && (port == WorkshopPort.LEFT || port == WorkshopPort.RIGHT);
    if (!realm && port != WorkshopPort.SELECT && port != WorkshopPort.PULL) return describe(builderControls);
    if (!player.getMainHandItem().isEmpty() || !player.getOffhandItem().isEmpty())
      return "Use empty hands to operate the controls";
    var options = WorkshopTreatments.options(kind, target, donor);
    if (options.isEmpty()) return describe(builderControls);
    if (port == WorkshopPort.SELECT) {
      preview = null;
      int current = -1;
      for (int i = 0; i < options.size(); i++)
        if (options.get(i).code() == choice) current = i;
      choice = options.get((current + 1) % options.size()).code();
      return describe(builderControls);
    }
    if (realm) {
      int requested = port == WorkshopPort.LEFT ? 0 : 1;
      if (WorkshopTreatments.selected(options, requested) == null)
        return "This influence is unavailable";
      if (!player.isShiftKeyDown()) choice = requested;
      else if (choice != requested) return "Tap this realm first to review its influence";
    }
    var action = WorkshopTreatments.selected(options, choice);
    if (action == null) {
      choice = options.getFirst().code();
      preview = null;
      return describe(builderControls);
    }
    if (kind == WorkshopKind.STILL && fluid < infusionCost())
      return "Need " + infusionCost() + " Runic Distillate • Stored " + fluid;
    if (!player.isShiftKeyDown()) {
      arm(player, port);
      if (realm) return action.hint() + " • Sneak + tap this button to confirm";
      return selection(options, action, builderControls) + (kind == WorkshopKind.SCULK || kind == WorkshopKind.BATH || kind.standalone()
          || builderControls && (kind == WorkshopKind.TRANSFER || kind == WorkshopKind.UNVEILER)
          ? " • Sneak + use to confirm" : " • Sneak + pull to confirm");
    }
    if (!approved(player, port)) {
      if (kind == WorkshopKind.BELL) return "Stand and tap the Witness Stone to review first";
      if (kind == WorkshopKind.GRAFTING) return "Stand and tap the right key to review first";
      if (realm || builderControls && (kind == WorkshopKind.UNVEILER || kind == WorkshopKind.TRANSFER))
        return "Use this control standing to review before confirming";
      return kind == WorkshopKind.SCULK || kind == WorkshopKind.BATH
          ? "Stand and tap the right control to review" : "Pull standing to review before confirming";
    }
    preview = null;
    // Charge XP and apply irreversible legacy actions together. A broken structure returns
    // the processed target. Two-input pours instead commit both slots at the final tick.
    if (kind == WorkshopKind.STILL) {
      start(INFUSE, 60);
      return "Pressurizing • " + action.hint();
    }
    if (action.station() != null) {
      if (kind == WorkshopKind.SCULK && !AnvilExperience.spend(player, 100))
        return "Need 100 XP points to corrupt";
      ComponentWork.apply(action.station(), target, action.code() % 8, player.getRandom());
    }
    start(TREAT, kind == WorkshopKind.BELL ? BELL_TICKS : 50);
    if (kind == WorkshopKind.GRAFTING)
      return WorkshopTreatments.label(ArtifactModifiers.read(donor).get(choice - 8));
    return action.hint();
  }

  private String seat(ServerPlayer player, InteractionHand hand, boolean secondary, boolean builderControls) {
    var held = player.getItemInHand(hand);
    var slot = secondary ? donor : target;
    if (held.isEmpty()) {
      if (slot.isEmpty()) return secondary ? "Place a revealed, unlocked donor" : "Place a recovered component";
      player.setItemInHand(hand, slot);
      if (secondary) donor = ItemStack.EMPTY;
      else target = ItemStack.EMPTY;
    } else {
      if (!slot.isEmpty()) return "Empty hand to retrieve the current piece";
      if (!WorkshopTreatments.valid(held, secondary))
        return secondary ? "Need a recovered donor without locks or hidden rolls"
            : "Use one recovered, uncorrupted component";
      if (secondary) donor = held;
      else target = held;
      player.setItemInHand(hand, ItemStack.EMPTY);
    }
    preview = null;
    resetSelection();
    if (held.isEmpty()) return "Piece released";
    if (secondary && kind == WorkshopKind.STILL)
      return "Empty hand on the distiller to preview • " + fluid + "/" + CAPACITY + " stored";
    return describe(builderControls);
  }

  private void resetSelection() {
    var options = WorkshopTreatments.options(kind, target, donor);
    choice = options.isEmpty() ? 0 : options.getFirst().code();
  }

  void restoreChoice(int saved) {
    // A 6.2.1 Forge can finish a confirmed extraction, but cannot offer one again.
    if (kind == WorkshopKind.TRANSFER && phase == IDLE && saved >= 8 && saved < 16) resetSelection();
    else choice = saved;
  }

  // Saved codes identify source slots, including ineligible gaps. Count only
  // available choices, keeping the Archive's reveals and locks separate.
  private String selection(List<WorkshopTreatments.Action> options, WorkshopTreatments.Action selected,
                           boolean builderControls) {
    if (kind != WorkshopKind.GRAFTING && !(kind == WorkshopKind.UNVEILER && builderControls))
      return selected.hint();
    int position = 0, count = 0;
    for (var option : options) {
      if (option.station() != selected.station()) continue;
      count++;
      if (option.code() == selected.code()) position = count;
    }
    return count > 1 ? position + "/" + count + "  " + selected.hint() : selected.hint();
  }

  private String describe(boolean builderControls) {
    var options = WorkshopTreatments.options(kind, target, donor);
    var option = WorkshopTreatments.selected(options, choice);
    if (option != null) return selection(options, option, builderControls) + switch (kind) {
      case GRAFTING -> options.size() > 1 ? " • Left cycles, right reviews" : " • Right key reviews";
      case BELL -> " • Review at the Witness Stone";
      case BATH -> builderControls ? " • Tap the right copper button to review" : " • Tap the right bank to review";
      case INFLUENCE -> builderControls ? " • Choose Nether or End below" : " • Pull to review";
      case TRANSFER -> builderControls ? " • Tap the center key to review" : " • Pull to review";
      case UNVEILER -> builderControls ? " • Tap stamp to review" : " • Pull to review";
      case SCULK -> " • Use right control to review";
      default -> " • Pull to review";
    };
    if (target.isEmpty()) return kind == WorkshopKind.GRAFTING
        ? "Place the recipient on the right rails" : "Place a recovered component on the work surface";
    return switch (kind) {
      case GRAFTING -> donor.isEmpty() ? "Place a revealed, unlocked donor on the left rails"
          : "No compatible modifier or free slot";
      case BELL -> "No unlocked roll to annul";
      case BATH -> "Already at maximum quality";
      case UNVEILER -> "No eligible ancient choice or unlocked modifier";
      case TRANSFER -> donor.isEmpty() ? "Add a donor to upgrade a shared roll"
          : "Need a stronger shared roll • Use the Grafting Engine for extraction";
      case STILL -> "Need a revealed, unlocked modifier below S";
      case INFLUENCE -> "Cannot apply a new influence to this piece";
      default -> "No eligible operation";
    };
  }

  void disarm() { preview = null; }

  private void arm(ServerPlayer player, WorkshopPort port) {
    preview = new Preview(player.getId(), player.level().getGameTime() + 300, port, choice, fluid,
        target.copy(), donor.copy());
  }

  private boolean approved(ServerPlayer player, WorkshopPort port) {
    return preview != null && preview.player == player.getId() && preview.port == port
        && preview.expires >= player.level().getGameTime() && preview.choice == choice
        && preview.units == fluid && ItemStack.matches(preview.target, target)
        && ItemStack.matches(preview.donor, donor);
  }

  public int yieldUnits() {
    return ArtifactModifiers.read(donor).stream()
        .filter(r -> PickaxeTrait.byId(r.id()) != null)
        .mapToInt(r -> 1 + r.scaling().ordinal() / 2).max().orElse(0);
  }

  public int infusionCost() {
    var rolls = ArtifactModifiers.read(target);
    if (choice < 0 || choice >= rolls.size()) return 0;
    return 1 + rolls.get(choice).scaling().ordinal() / 2;
  }

  private String distill(ServerPlayer player, InteractionHand hand) {
    if (!player.getMainHandItem().isEmpty() || !player.getOffhandItem().isEmpty()) return "Use empty hands to operate the distiller";
    boolean reviewed = approved(player, WorkshopPort.DONOR);
    if (!player.isShiftKeyDown()) {
      if (reviewed) return seat(player, hand, true, false);
      arm(player, WorkshopPort.DONOR);
      if (fluid + yieldUnits() > CAPACITY) return "Tank full • Tap again to retrieve donor";
      return "Destroy donor for " + yieldUnits() + " measures • Sneak + tap to melt, tap to retrieve";
    }
    if (!reviewed) return "Tap standing to review the donor first";
    if (fluid + yieldUnits() > CAPACITY) return "Make room in the still first";
    preview = null;
    start(DISTILL, 80);
    return "Distilling " + yieldUnits() + " measures";
  }

  private String foundry(ServerPlayer player, InteractionHand hand, WorkshopPort port) {
    if (phase != IDLE) return foundryHint();
    var held = player.getItemInHand(hand);
    if (port == WorkshopPort.COLD && held.isEmpty() && finished()) {
      player.setItemInHand(hand, target);
      target = ItemStack.EMPTY;
      cooled = false;
      return foundryHint();
    }
    if (finished()) return "Collect the casting from the right-hand mould";
    if (port == WorkshopPort.COLD && FoundryCasts.accepts(held)) {
      if (!cast.isEmpty()) return "Empty hand to remove the current cast";
      cast = held.copyWithCount(1);
      if (!FoundryRecipe.compatible(this)) {
        cast = ItemStack.EMPTY;
        return "That cast doesn't fit the loaded ingredients";
      }
      held.shrink(1);
    } else if (port == WorkshopPort.HOT || port == WorkshopPort.COLD) {
      return bath(player, hand, port == WorkshopPort.HOT);
    } else if (port == WorkshopPort.TARGET) {
      if (player.isShiftKeyDown()) {
        if (FoundryRecipe.ready(this) != null) start(MELT, 100);
      } else if (held.isEmpty()) {
        if (!third.isEmpty()) {
          player.setItemInHand(hand, third);
          third = ItemStack.EMPTY;
        } else if (!donor.isEmpty()) {
          player.setItemInHand(hand, donor);
          donor = ItemStack.EMPTY;
        } else if (!target.isEmpty()) {
          player.setItemInHand(hand, target);
          target = ItemStack.EMPTY;
        }
      } else {
        String name = held.getHoverName().getString();
        int count = insertMetal(held);
        if (count == 0) return "Check the cast, materials and quantities";
        return count + " × " + name + " • " + foundryHint();
      }
    }
    return foundryHint();
  }

  private int insertMetal(ItemStack held) {
    for (var stack : List.of(target, donor, third)) {
      if (!ItemStack.isSameItemSameComponents(stack, held)) continue;
      stack.grow(1);
      if (FoundryRecipe.compatible(this)) {
        held.shrink(1);
        return stack.getCount();
      }
      stack.shrink(1);
      return 0;
    }
    var one = held.copyWithCount(1);
    if (target.isEmpty()) target = one;
    else if (donor.isEmpty()) donor = one;
    else if (third.isEmpty()) third = one;
    else return 0;
    if (FoundryRecipe.compatible(this)) {
      held.shrink(1);
      return 1;
    }
    if (target == one) target = ItemStack.EMPTY;
    if (donor == one) donor = ItemStack.EMPTY;
    if (third == one) third = ItemStack.EMPTY;
    return 0;
  }

  private String bath(ServerPlayer player, InteractionHand hand, boolean left) {
    var held = player.getItemInHand(hand);
    var bucket = left ? Items.LAVA_BUCKET : Items.WATER_BUCKET;
    int amount = left ? lavaBuckets : water ? 1 : 0;
    int capacity = left ? LAVA_CAPACITY : 1;
    boolean draining = held.is(Items.BUCKET);
    var additive = left ? lavaAdditive : waterAdditive;
    // Old saves retained physical buckets. Return them once, even after a legacy pour.
    var legacy = left ? hot : cold;
    if (held.isEmpty() && !legacy.isEmpty()) {
      player.setItemInHand(hand, legacy);
      if (left) hot = ItemStack.EMPTY;
      else cold = ItemStack.EMPTY;
    } else if (held.isEmpty() && !additive.isEmpty()) {
      player.setItemInHand(hand, additive);
      if (left) lavaAdditive = ItemStack.EMPTY;
      else waterAdditive = ItemStack.EMPTY;
    } else if (!left && held.isEmpty() && !cast.isEmpty()) {
      player.setItemInHand(hand, cast);
      cast = ItemStack.EMPTY;
    } else if (held.is(bucket) || draining) {
      if (!draining && amount >= capacity) return left ? "Lava full • " + lavaLevel() : "Water basin full";
      if (draining && amount == 0) return left ? "No lava in the furnace" : "Water basin empty";
      if (draining && !additive.isEmpty()) return "Remove the additive with an empty hand first";
      if (!player.getAbilities().instabuild) {
        var returned = new ItemStack(draining ? bucket : Items.BUCKET);
        held.shrink(1);
        if (held.isEmpty()) player.setItemInHand(hand, returned);
        else if (!player.addItem(returned)) player.level().addFreshEntity(new net.minecraft.world.entity.item.ItemEntity(
            player.level(), player.getX(), player.getY(), player.getZ(), returned));
      }
      if (left) lavaBuckets += draining ? -1 : 1;
      else water = !draining;
      var sound = draining ? (left ? SoundEvents.BUCKET_FILL_LAVA : SoundEvents.BUCKET_FILL)
          : (left ? SoundEvents.BUCKET_EMPTY_LAVA : SoundEvents.BUCKET_EMPTY);
      player.level().playSound(null, player.blockPosition(), sound, SoundSource.BLOCKS, 1, 1);
    } else if (amount > 0 && !held.isEmpty() && additive.isEmpty()) {
      if (left) lavaAdditive = held.copyWithCount(1);
      else waterAdditive = held.copyWithCount(1);
      if (!FoundryRecipe.compatible(this)) {
        if (left) lavaAdditive = ItemStack.EMPTY;
        else waterAdditive = ItemStack.EMPTY;
        return "No matching recipe for this additive";
      }
      held.shrink(1);
    }
    return left ? lavaLevel() + " • " + foundryHint() : foundryHint();
  }

  private String lavaLevel() {
    return "Lava " + lavaBuckets + "/" + LAVA_CAPACITY;
  }

  public boolean finished() {
    return kind == WorkshopKind.FOUNDRY && phase == IDLE && cooled && !target.isEmpty();
  }

  private String foundryHint() {
    if (phase == MELT) return "Melting";
    if (phase == QUENCH) return "Quenching";
    if (finished()) return "Lift the casting on the right";
    if (lavaBuckets == 0) return "Pour lava into the guardian’s mouth";
    if (!water) return "Pour water on the right";
    if (cast.isEmpty()) return "Place a cast on the right-hand mould";
    if (FoundryRecipe.ready(this) == null) return "Add the recipe ingredients";
    return "Sneak-use the crucible with an empty hand to start";
  }

  private void start(int next, int length) {
    phase = next;
    ticks = duration = length;
  }

  /** Called only on the server while the full structure is loaded and valid. */
  public boolean tick(ServerLevel level, BlockPos pos) {
    return tick(level, pos, false);
  }

  boolean tick(ServerLevel level, BlockPos pos, boolean wyrm) {
    if (phase == IDLE) return false;
    ticks = Math.max(0, ticks - 1);
    // The annulment was committed once on confirmation. Strikes only follow the saved motion.
    if (kind == WorkshopKind.BELL && phase == TREAT) {
      float volume = switch (duration - ticks) {
        case 61 -> .90F;
        // The vanilla bell samples multiply gain by 12 before the client clamps it.
        // Keep the first impact strong and let the smaller return swings ring more quietly.
        case 78 -> .070F;
        case 95 -> .040F;
        default -> 0F;
      };
      if (volume > 0)
        level.playSound(null, pos.above(2), SoundEvents.BELL_BLOCK, SoundSource.BLOCKS, volume, .772F);
    }
    if (ticks > 0) return true;
    if (kind == WorkshopKind.FOUNDRY) {
      var recipe = FoundryRecipe.ready(this);
      if (recipe == null) {
        start(IDLE, 0);
        return true;
      }
      if (phase == MELT) {
        start(QUENCH, 80);
        // The Wyrm has a moving ladle. Its block entity times the pour to the stream.
        if (!wyrm) level.playSound(null, pos, SoundEvents.BUCKET_EMPTY_LAVA, SoundSource.BLOCKS, .65F, 1.1F);
        return true;
      }
      if (phase == QUENCH) {
        target = new ItemStack(recipe.result(), recipe.count());
        donor = third = lavaAdditive = waterAdditive = ItemStack.EMPTY;
        // Charge only when the result is committed, including after a paused or reloaded pour.
        lavaBuckets--;
        water = false;
        cooled = true;
        level.playSound(null, pos, SoundEvents.FIRE_EXTINGUISH, SoundSource.BLOCKS, .65F, 1.1F);
      }
    } else if (kind == WorkshopKind.STILL && phase == DISTILL
        && WorkshopTreatments.valid(donor, true) && fluid + yieldUnits() <= CAPACITY) {
      fluid += yieldUnits();
      donor = ItemStack.EMPTY;
    } else if (kind == WorkshopKind.STILL && phase == INFUSE) {
      int cost = infusionCost();
      if (cost <= fluid && WorkshopTreatments.infuse(target, choice)) fluid -= cost;
    } else if (phase == TREAT && !donor.isEmpty() && (kind == WorkshopKind.TRANSFER
        || kind == WorkshopKind.GRAFTING && choice >= 8 && choice < 16)) {
      // Saved Forge jobs still own their original 8–15 extraction codes.
      if (WorkshopTreatments.transfer(target, donor, choice)) donor = ItemStack.EMPTY;
    }
    start(IDLE, 0);
    resetSelection();
    if (kind != WorkshopKind.BELL)
      level.playSound(null, pos, SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.BLOCKS, .8F, 1.15F);
    return true;
  }
}
