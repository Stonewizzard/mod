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

/** The structure owns the four real stacks. A paused or interrupted pour has no hidden inventory. */
public final class WorkshopProcess {
  public static final int IDLE = 0, MELT = 1, QUENCH = 2, DISTILL = 3, INFUSE = 4, TREAT = 5;
  public static final int CAPACITY = 12;
  public static final int BELL_TICKS = 168;
  private final WorkshopKind kind;
  public ItemStack target = ItemStack.EMPTY;
  public ItemStack donor = ItemStack.EMPTY;
  public ItemStack hot = ItemStack.EMPTY;
  public ItemStack cold = ItemStack.EMPTY;
  public int heat, chill, fluid, ticks, duration, phase, choice;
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
      p.hot = new ItemStack(Items.LAVA_BUCKET);
      p.cold = new ItemStack(Items.WATER_BUCKET);
      p.heat = p.chill = 1;
      p.beginMelt();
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
    var held = player.getItemInHand(hand);
    if (port == WorkshopPort.LEFT || port == WorkshopPort.RIGHT) {
      if (!held.isEmpty()) return "Pull with an empty hand";
      int step = player.isShiftKeyDown() ? 3 : 1;
      if (port == WorkshopPort.LEFT) heat = (heat + step) % 4;
      else chill = (chill + step) % 4;
      beginMelt();
      return "Heat " + heat + "/3 • Quench " + chill + "/3 • " + foundryHint();
    }
    if (phase != IDLE) return foundryHint();
    if (port == WorkshopPort.HOT || port == WorkshopPort.COLD) {
      boolean left = port == WorkshopPort.HOT;
      var slot = left ? hot : cold;
      if (!slot.isEmpty()) {
        if (!held.isEmpty()) return "Empty hand to lift the bucket first";
        player.setItemInHand(hand, slot);
        if (left) hot = ItemStack.EMPTY;
        else cold = ItemStack.EMPTY;
      } else {
        if (!held.is(left ? Items.LAVA_BUCKET : Items.WATER_BUCKET))
          return left ? "Load a lava bucket" : "Load a water bucket";
        if (left) hot = held.split(1);
        else cold = held.split(1);
      }
    } else if (port == WorkshopPort.TARGET) {
      if (held.isEmpty()) {
        if (!donor.isEmpty()) {
          player.setItemInHand(hand, donor);
          donor = ItemStack.EMPTY;
        } else if (!target.isEmpty()) {
          player.setItemInHand(hand, target);
          target = ItemStack.EMPTY;
        }
      } else if (target.isEmpty() && held.is(AncientAnvilContent.INGOT.get())) target = held.split(1);
      else if (!target.is(ForgedFittings.item(3)) && donor.isEmpty() && held.is(Items.COPPER_INGOT))
        donor = held.split(1);
    }
    beginMelt();
    return foundryHint();
  }

  public boolean finished() {
    return kind == WorkshopKind.FOUNDRY && phase == IDLE && target.is(ForgedFittings.item(3));
  }

  private boolean loaded() {
    return target.is(AncientAnvilContent.INGOT.get()) && donor.is(Items.COPPER_INGOT)
        && hot.is(Items.LAVA_BUCKET) && cold.is(Items.WATER_BUCKET);
  }

  private void beginMelt() {
    if (phase == IDLE && heat > 0 && loaded()) start(MELT, 100);
  }

  private String foundryHint() {
    if (phase == MELT) return heat > 0 ? "Melting" : "Open the hot chain";
    if (phase == QUENCH) return chill > 0 ? "Quenching" : "Open the cold chain";
    if (target.is(ForgedFittings.item(3))) return "Lift the cooled connector";
    if (cold.is(Items.BUCKET)) return "Take the empty bucket";
    if (hot.isEmpty()) return "Load a lava bucket on the left";
    if (cold.isEmpty()) return "Load a water bucket on the right";
    if (target.isEmpty()) return "Add an Ancient Ingot";
    if (donor.isEmpty()) return "Add a Copper Ingot";
    return "Pull the hot chain to melt";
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
    int rate = phase == MELT ? heat : phase == QUENCH ? chill : 1;
    if (rate <= 0) return false;
    ticks = Math.max(0, ticks - rate);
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
    if (kind == WorkshopKind.FOUNDRY && loaded()) {
      if (phase == MELT) {
        start(QUENCH, 80);
        // The Wyrm has a moving ladle. Its block entity times the pour to the stream.
        if (!wyrm) level.playSound(null, pos, SoundEvents.BUCKET_EMPTY_LAVA, SoundSource.BLOCKS, .65F, 1.1F);
        return true;
      }
      if (phase == QUENCH) {
        target = new ItemStack(ForgedFittings.item(3));
        donor = ItemStack.EMPTY;
        cold = new ItemStack(Items.BUCKET);
        heat = chill = 0;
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
