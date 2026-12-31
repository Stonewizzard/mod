package com.example.examplemod;

import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.ProblemReporter;
import net.minecraft.world.Containers;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.TagValueOutput;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.Vec3;

/** A structure has one inventory. Formation changes the rune in place, never consumes the frame. */
public final class WorkshopBlockEntity extends BlockEntity {
  private final WorkshopKind rune;
  private WorkshopPattern plan;
  private WorkshopProcess process;
  // The server inventory, save data and drops always use process, even during a Creative cycle.
  private WorkshopProcess demonstration;
  WorkshopProcess motion() { return demonstration == null ? process : demonstration; }
  private SpindleCocoon shell;
  private int design;
  // An old world may resume and repair its own retired layout until the controller is rebuilt.
  private boolean legacy;
  public int design() { return design; }
  public void setDesign(int style) {
    design = Math.clamp(style, 0, 2);
    reconcile = true;
    sync();
  }

  final WorkshopBounds.MovingParts movingParts = new WorkshopBounds.MovingParts();

  long lastBuildTick = -AnvilFoundation.INTERVAL;
  private boolean ambiguous;
  private boolean reconcile = true;

  public WorkshopBlockEntity(BlockPos pos, BlockState state) {
    super(WorkshopContent.ENTITY.get(), pos, state);
    rune = ((WorkshopBlock) state.getBlock()).kind;
    selectPlan(WorkshopPattern.forRune(rune, WorkshopPattern.current(rune).getFirst()));
    design = plan.buildDesign();
  }

  WorkshopPattern plan() { return plan; }
  public WorkshopKind kind() { return plan.kind; }
  public WorkshopProcess process() { return process; }
  public Direction front() { return getBlockState().getValue(WorkshopBlock.FACING); }
  public boolean formed() { return getBlockState().getValue(WorkshopBlock.FORMED); }
  public int layout() { return plan.layout; }

  // A transfer rune with seated parts, a pending job or an unclaimed result belongs
  // to that station until emptied. Even switching construction hints must respect it.
  private boolean canSelect(WorkshopPattern next) {
    return next.kind == kind() || emptyForRebuild();
  }

  private boolean emptyForRebuild() {
    return process.phase == WorkshopProcess.IDLE && process.ticks == 0
        && process.cast.isEmpty() && process.third.isEmpty() && process.lavaBuckets == 0 && !process.water
        && process.lavaAdditive.isEmpty() && process.waterAdditive.isEmpty()
        && process.target.isEmpty() && process.donor.isEmpty() && process.hot.isEmpty() && process.cold.isEmpty();
  }

  private void selectPlan(WorkshopPattern next) {
    if (plan == null || next.kind != plan.kind) process = new WorkshopProcess(next.kind);
    plan = next;
  }

  SpindleCocoon shell() { return shell; }

  void clearShell() {
    if (shell != null) shell.discard();
    shell = null;
  }

  void restoreShell(ServerLevel server) {
    if (process.cocoon && process.ticks == 0 && formed() && (shell == null || shell.isRemoved()))
      shell = SpindleCocoon.spawn(server, worldPosition);
  }

  static void ambience(Level level, BlockPos pos, BlockState state, WorkshopBlockEntity be) {
    if (!be.formed() || be.layout() != 1) return;
    var front = be.front();
    var right = front.getCounterClockWise();
    double x, y, z;
    boolean candle = be.kind() == WorkshopKind.UNVEILER && be.design == 1;
    if (candle) {
      x = UnveilingDesigns.WICK_X;
      y = UnveilingDesigns.WICK_Y;
      z = UnveilingDesigns.WICK_Z;
    } else if (be.kind() == WorkshopKind.BATH && be.design == 0) {
      if (level.getRandom().nextInt(be.process.phase == WorkshopProcess.IDLE ? 6 : 2) != 0) return;
      x = level.getRandom().nextInt(11) - 5;
      y = 35;
      z = 28;
    } else return;
    level.addParticle(candle ? ParticleTypes.SMALL_FLAME : ParticleTypes.SPLASH,
        pos.getX() + .5 + (right.getStepX()*x - front.getStepX()*z)/16,
        pos.getY() + y/16,
        pos.getZ() + .5 + (right.getStepZ()*x - front.getStepZ()*z)/16, 0, 0, 0);
  }

  static void tick(Level level, BlockPos pos, BlockState state, WorkshopBlockEntity be) {
    if (!(level instanceof ServerLevel server)) return;
    // Stagger idle frames. Every operating tick must see a complete, loaded structure.
    if (be.motion().ticks == 0 && (server.getGameTime() + pos.asLong()) % 10 != 0
        && !(be.process.cocoon && be.formed() && (be.shell == null || be.shell.isRemoved()))) return;
    if (!be.refresh(server) || be.motion().ticks == 0) return;
    var p = be.motion();
    int prior = p.phase;
    boolean wyrm = be.kind() == WorkshopKind.FOUNDRY && be.layout() == 1;
    boolean changed = be.kind() == WorkshopKind.ARRAY
        ? WorkshopArray.tick(be, server) : p.tick(server, pos, wyrm);
    if (changed) {
      if (wyrm) {
        var front = be.front().getCounterClockWise();
        if (prior == WorkshopProcess.MELT && p.ticks == 76)
          server.playSound(null, pos.relative(front,-3).above(2), SoundEvents.BUCKET_EMPTY_LAVA,
              SoundSource.BLOCKS, .75F, .72F);
        // The first falling metal appears ten ticks into the quench.
        if (prior == WorkshopProcess.QUENCH && p.ticks == 70)
          server.playSound(null, pos, SoundEvents.BUCKET_EMPTY_LAVA, SoundSource.BLOCKS, .65F, 1.1F);
        // The hot cast reaches water 36 ticks into the 80-tick quench.
        if (prior == WorkshopProcess.QUENCH && p.ticks == 44)
          server.playSound(null, pos.relative(front,3).above(), SoundEvents.FIRE_EXTINGUISH,
              SoundSource.BLOCKS, .75F, 1.3F);
      }
      if (be.kind() == WorkshopKind.GRAFTING && p.phase == WorkshopProcess.TREAT)
        be.graftingCue(server, p.duration - p.ticks);
      if (be.layout() == 1 && p.phase == WorkshopProcess.TREAT && p.duration == 50
          && !p.target.isEmpty() && p.donor.isEmpty())
        be.treatmentContact(server, p);
      // Only the two donor strokes of Cinderstamp. The saved countdown advances
      // once per valid server tick, including when a paused treatment resumes.
      if (be.kind() == WorkshopKind.TRANSFER && be.layout() == 1 && be.design == 0
          && p.phase == WorkshopProcess.TREAT && p.duration == 50 && p.choice >= 0 && p.choice < 16
          && !p.target.isEmpty() && !p.donor.isEmpty()) {
        int elapsed = p.duration - p.ticks;
        boolean first = elapsed == CinderstampMotion.FIRST;
        if (first || elapsed == CinderstampMotion.SECOND) {
          var pose = CinderstampMotion.sample((float)elapsed / p.duration, p.choice);
          var point = Vec3.atBottomCenterOf(pos).relative(be.front().getOpposite(), pose.targetZ()/16);
          server.playSeededSound(null, point.x, point.y + pose.dieY()/16, point.z,
              SoundEvents.HEAVY_CORE_PLACE, SoundSource.BLOCKS, first ? .14F : .17F,
              first ? 1.10F : .96F, first ? 4096L : 6144L);
        }
      }
      if (be.kind() == WorkshopKind.STILL && be.layout() == 1 && prior == WorkshopProcess.DISTILL) {
        var hearth = pos.relative(be.front().getCounterClockWise(), 4).above(2);
        if (p.ticks == 61 || p.ticks == 30)
          server.playSound(null, hearth, SoundEvents.CHAIN_HIT, SoundSource.BLOCKS, .65F, .72F);
        if (p.ticks == 55)
          server.playSound(null, hearth, SoundEvents.ANVIL_LAND, SoundSource.BLOCKS, .32F, .65F);
      }
      if (be.kind() == WorkshopKind.STILL && be.layout() == 1 && be.design == 2
          && prior == WorkshopProcess.INFUSE && p.phase == WorkshopProcess.INFUSE)
        be.moonDrop(server, p);
      if (be.kind() == WorkshopKind.SCULK && be.layout() == 1 && p.ticks == 20)
        server.playSound(null, pos, SoundEvents.SCULK_BLOCK_SPREAD, SoundSource.BLOCKS, .9F, 1.4F);
      if (p.ticks == 0) be.demonstration = null;
      if (p == be.process) be.setChanged();
      if (p.phase != prior || (server.getGameTime() & 1) == 0) be.sync();
    }
  }

  // Follow the saved extraction clock and the two rail positions in every facing.
  private void graftingCue(ServerLevel server, int tick) {
    var sound = switch (tick) {
      case 6, 36 -> SoundEvents.LEVER_CLICK;
      case 9 -> SoundEvents.PISTON_EXTEND;
      case 20 -> SoundEvents.AMETHYST_BLOCK_CHIME;
      case 30 -> SoundEvents.ANVIL_LAND;
      case 39 -> SoundEvents.PISTON_CONTRACT;
      default -> null;
    };
    if (sound == null) return;
    var point = Vec3.atBottomCenterOf(worldPosition).relative(front(), .65)
        .relative(front().getCounterClockWise(), (GraftingModel.CENTER_X + Integer.compare(tick, 20) * 31)/16.);
    server.playSeededSound(null, point.x, point.y + 1.6, point.z, sound, SoundSource.BLOCKS,
        tick == 30 ? .09F : .32F, tick == 6 ? .85F : tick == 30 ? 1.59F : 1.16F, 1600L + tick);
  }

  // The saved choice still identifies the stroke after confirmation consumes the offer.
  private void treatmentContact(ServerLevel server, WorkshopProcess p) {
    int tick = p.duration - p.ticks;
    int choice = p.choice;
    if (kind() == WorkshopKind.BATH && design == 0 && choice == 0 && tick == 20) {
      var bowl = Vec3.atBottomCenterOf(worldPosition);
      server.playSeededSound(null, bowl.x, bowl.y + 17/16., bowl.z,
          SoundEvents.BUCKET_EMPTY, SoundSource.BLOCKS, .038F, 1.16F, 4096L);
    } else if (kind() == WorkshopKind.UNVEILER && design == 1 && choice >= 0 && choice < 16
        && tick == (choice < 8 ? 22 : 29)) {
      // For either stroke the die touches the wax at y=19.072, one tick before the full press.
      var seal = Vec3.atBottomCenterOf(worldPosition).relative(front().getCounterClockWise(), 1);
      server.playSeededSound(null, seal.x, seal.y + 19.072F/16, seal.z,
          SoundEvents.CHISELED_BOOKSHELF_INSERT, SoundSource.BLOCKS, .046F, 1.08F, 0L);
    }
  }

  private static final long[] MOON_DRIPS = {0L, 13L, 3L};

  // Only an advancing server tick can reach a new landing. Loading a saved
  // countdown or holding it on a broken frame must never repeat a drop.
  private void moonDrop(ServerLevel server, WorkshopProcess p) {
    if (p.duration != 60 || p.fluid < 1 || p.fluid > WorkshopProcess.CAPACITY) return;
    int tick = p.duration - p.ticks;
    // Decode the selected roll only on possible contacts for the three legal costs.
    for (int units = 1; units <= Math.min(p.fluid, MOON_DRIPS.length); units++) {
      int i = MoonfallMotion.landingIndex(tick, units);
      if (i < 0 || p.infusionCost() != units) continue;
      var options = WorkshopTreatments.options(kind(), p.target, p.donor);
      if (WorkshopTreatments.selected(options, p.choice) == null) return;
      var pose = MoonfallMotion.sample(p.phase, tick / (float)p.duration, p.fluid, units);
      var point = Vec3.atBottomCenterOf(worldPosition).relative(front().getOpposite(), pose.targetZ() / 16);
      server.playSeededSound(null, point.x, point.y + pose.targetY() / 16, point.z,
          SoundEvents.POINTED_DRIPSTONE_DRIP_WATER, SoundSource.BLOCKS, .45F, 1.2F, MOON_DRIPS[i]);
      return;
    }
  }

  void reconcileNextTick() { reconcile = true; }

  boolean refresh(ServerLevel server) {
    if (isRemoved() || !server.hasChunkAt(worldPosition) || server.getBlockEntity(worldPosition) != this)
      return false;
    int match = -1;
    ambiguous = false;
    for (int i : WorkshopPattern.current(rune)) {
      var candidate = WorkshopPattern.forRune(rune, i);
      if (!canSelect(candidate) || !candidate.validate(server, this)) continue;
      if (match >= 0) {
        ambiguous = true;
        break;
      }
      match = i;
    }
    if (legacy && kind() == WorkshopKind.ARRAY && layout() == 7 && match == WorkshopPattern.SPINDLE) {
      // The compact footprint is a subset of the old loom. Keep saved A/C
      // machines intact. For B, unframe the two spare pieces before switching.
      if (!server.hasChunkAt(worldPosition.relative(front()))
          || !server.hasChunkAt(worldPosition.relative(front(), 2))) return false;
      if (design != 1 && plan.missing(server, worldPosition, front(), null) == null)
        match = layout();
    }
    if (match < 0 && legacy && plan.missing(server, worldPosition, front(), null) == null)
      match = layout();
    boolean valid = match >= 0 && !ambiguous;
    boolean changed = valid && layout() != match;
    if (!valid || changed) demonstration = null;
    if (formed() && (!valid || changed))
      plan.assemble(server, worldPosition, front(), false);
    if (valid) {
      selectPlan(WorkshopPattern.forRune(rune, match));
      if (!plan.retired()) legacy = false;
      if (plan.singleDesign()) design = plan.fixedDesign();
      else if (changed && !plan.retired()) design = plan.buildDesign();
    }
    if (valid && (!formed() || changed || reconcile)) {
      plan.assemble(server, worldPosition, front(), true);
      reconcile = false;
    }
    boolean inset = valid && plan.hasInset();
    if (formed() != valid || getBlockState().getValue(WorkshopBlock.INSET) != inset) {
      server.setBlock(worldPosition, getBlockState().setValue(WorkshopBlock.FORMED, valid)
          .setValue(WorkshopBlock.INSET, inset), Block.UPDATE_ALL);
      if (valid) {
        server.playSound(null, worldPosition, SoundEvents.AMETHYST_BLOCK_CHIME,
            SoundSource.BLOCKS, .65F, 1.15F);
        for (var cell : plan.cells) {
          if (cell.port() == WorkshopPort.FRAME) continue;
          var at = cell.at(worldPosition, front());
          server.sendParticles(ParticleTypes.END_ROD, at.getX() + .5, at.getY() + 1,
              at.getZ() + .5, 5, .15, .15, .15, .015);
        }
      } else process.disarm();
      changed = true;
    }
    // A rune rebuilt as another array still allows normal recovery of its tool.
    if (process.cocoon && (process.target.isEmpty() || valid && !SpindlePose.appliesTo(kind(), layout(), design))) {
      process.cocoon = false;
      changed = true;
    }
    if (valid && process.cocoon && process.ticks == 0) restoreShell(server);
    else if (shell != null) clearShell();
    if (changed) sync();
    return valid;
  }

  void useRune(ServerLevel server, ServerPlayer player, InteractionHand hand, WorkshopPort port) {
    use(server, player, hand, port, true);
  }

  void use(ServerLevel server, ServerPlayer player, InteractionHand hand, WorkshopPort port) {
    use(server, player, hand, port, false);
  }

  private void use(ServerLevel server, ServerPlayer player, InteractionHand hand, WorkshopPort port, boolean runeClick) {
    if (!server.mayInteract(player, worldPosition) || !server.hasChunkAt(worldPosition)
        || isRemoved() || server.getBlockEntity(worldPosition) != this) return;
    var clickedKind = kind();
    if (!refresh(server)) {
      if (ambiguous) {
        AnvilWork.message(player, "Two patterns overlap • Complete only one workshop");
        return;
      }
      var options = WorkshopPattern.current(rune);
      var name = kind() == WorkshopKind.ARRAY ? WorkshopPattern.arrayName(layout())
          : plan.temple() ? "Sculk Temple" : kind().title;
      boolean buildControl = runeClick && !rune.standalone() && hand == InteractionHand.MAIN_HAND
          && player.getMainHandItem().isEmpty() && player.getOffhandItem().isEmpty();
      if (buildControl && player.isShiftKeyDown()) {
        if (server.getGameTime() - lastBuildTick < AnvilFoundation.INTERVAL) return;
        lastBuildTick = server.getGameTime();
        String status = WorkshopConstruction.placeNext(server, this, player);
        AnvilWork.message(player, name + " • " + status);
        return;
      }
      if (buildControl && !legacy && options.size() > 1) {
        var next = WorkshopPattern.forRune(rune, options.get((options.indexOf(layout()) + 1) % options.size()));
        if (canSelect(next)) {
          selectPlan(next);
          name = kind() == WorkshopKind.ARRAY ? WorkshopPattern.arrayName(layout()) : kind().title;
          design = plan.buildDesign();
          sync();
        }
      }
      var missing = plan.missing(server, worldPosition, front(), null);
      if (missing == null) return;
      var at = missing.at(worldPosition, front());
      String expected = switch (missing.symbol()) {
        case '_' -> "Clear space";
        case 'w' -> "Water source";
        default -> new ItemStack(missing.state(rune, front()).getBlock()).getHoverName().getString();
      };
      var hint = name + " • " + expected + " at " + at.toShortString();
      if (!rune.standalone()) hint += " • Sneak-use to build";
      if (options.size() > 1 && !legacy && emptyForRebuild()) hint += " • Tap to switch";
      AnvilWork.message(player, hint);
      if (server.hasChunkAt(at))
        server.sendParticles(ParticleTypes.END_ROD, at.getX() + .5, at.getY() + .5,
            at.getZ() + .5, 16, .2, .2, .2, .01);
      return;
    }
    // The last block may have just been placed. A click on the old rune or fitting
    // may form the new station, but its port belongs to the previous plan.
    if (kind() != clickedKind || plan.missing(server, worldPosition, front(), player) != null) return;
    boolean temple = kind() == WorkshopKind.SCULK && layout() == 1;
    if (temple) {
      double height = player.getY() - worldPosition.getY();
      if (!player.onGround() || height < -.01 || height > 1.01
          || Math.abs(player.getX() - worldPosition.getX() - .5) > 2.5
          || Math.abs(player.getZ() - worldPosition.getZ() - .5) > 2.5) {
        AnvilWork.message(player, "Climb the steps to offer a component at the summit");
        return;
      }
    }
    if (demonstration != null) return;
    if (player.getItemInHand(hand).is(WorkshopContent.TEST_COMPONENT.get())) {
      if (hand != InteractionHand.MAIN_HAND || !player.isCreative() || !player.getAbilities().mayBuild) return;
      if (!emptyForRebuild() || process.cocoon) {
        AnvilWork.message(player, "Empty the workshop before testing");
        return;
      }
      demonstration = WorkshopProcess.demonstration(this, server, port);
      sync();
      return;
    }
    boolean vacant = process.target.isEmpty();
    String hint = kind() == WorkshopKind.ARRAY ? WorkshopArray.use(this, player, hand, port)
        : temple ? process.offer(player, hand, port)
        : process.use(player, hand, port, !plan.retired() && design == plan.buildDesign());
    if (hint != null) AnvilWork.message(player, hint);
    if (temple) {
      if (vacant && !process.target.isEmpty())
        server.playSound(null, worldPosition, SoundEvents.SCULK_BLOCK_SPREAD, SoundSource.BLOCKS, .8F, .65F);
    } else if (kind() != WorkshopKind.BELL && kind() != WorkshopKind.FOUNDRY
        && (port == WorkshopPort.LEFT || port == WorkshopPort.RIGHT || port == WorkshopPort.PULL))
      server.playSound(null, worldPosition, SoundEvents.CHAIN_HIT, SoundSource.BLOCKS,
          .85F, .72F);
    player.containerMenu.broadcastChanges();
    sync();
  }

  void sync() {
    setChanged();
    level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), Block.UPDATE_CLIENTS);
  }

  @Override
  protected void saveAdditional(ValueOutput out) {
    super.saveAdditional(out);
    writeProcess(out, process);
  }

  private void writeProcess(ValueOutput out, WorkshopProcess p) {
    if (!p.target.isEmpty()) out.store("Target", ItemStack.CODEC, p.target);
    if (p.cocoon) out.putBoolean("Cocoon", true);
    if (!p.donor.isEmpty()) out.store("Donor", ItemStack.CODEC, p.donor);
    if (!p.hot.isEmpty()) out.store("Hot", ItemStack.CODEC, p.hot);
    if (!p.cold.isEmpty()) out.store("Cold", ItemStack.CODEC, p.cold);
    if (kind() == WorkshopKind.FOUNDRY) {
      out.putInt("LavaBuckets", p.lavaBuckets);
      out.putBoolean("Water", p.water);
      out.putBoolean("Cooled", p.cooled);
      if (!p.cast.isEmpty()) out.store("Cast", ItemStack.CODEC, p.cast);
      if (!p.third.isEmpty()) out.store("Third", ItemStack.CODEC, p.third);
      if (!p.lavaAdditive.isEmpty()) out.store("LavaAdditive", ItemStack.CODEC, p.lavaAdditive);
      if (!p.waterAdditive.isEmpty()) out.store("WaterAdditive", ItemStack.CODEC, p.waterAdditive);
    }
    out.putInt("Distillate", p.fluid);
    out.putInt("Ticks", p.ticks);
    out.putInt("Duration", p.duration);
    out.putInt("Phase", p.phase);
    out.putInt("Choice", p.choice);
    out.putInt("Layout", layout());
    out.putInt("Design", design);
    out.putBoolean("LegacyFrame", legacy);
  }

  @Override
  protected void loadAdditional(ValueInput in) {
    super.loadAdditional(in);
    demonstration = null;
    int saved = in.getIntOr("Layout", 0);
    var fallback = WorkshopPattern.forRune(rune, WorkshopPattern.current(rune).getFirst());
    var restored = WorkshopPattern.ALL.stream().filter(a -> a.rune() == rune && a.layout == saved)
        .findFirst().orElse(fallback);
    legacy = restored.retired() && (rune != WorkshopKind.FOUNDRY && rune != WorkshopKind.STILL
        || in.getBooleanOr("LegacyFrame", true));
    selectPlan(!legacy && restored.retired() ? fallback : restored);
    design = plan.singleDesign() ? plan.fixedDesign() : Math.clamp(in.getIntOr("Design", 0), 0, 2);
    var p = process;
    reconcile = true;
    p.disarm();
    clearShell();
    p.target = in.read("Target", ItemStack.CODEC).orElse(ItemStack.EMPTY);
    p.cocoon = kind() == WorkshopKind.ARRAY && !p.target.isEmpty() && in.getBooleanOr("Cocoon", false);
    p.donor = in.read("Donor", ItemStack.CODEC).orElse(ItemStack.EMPTY);
    p.hot = in.read("Hot", ItemStack.CODEC).orElse(ItemStack.EMPTY);
    p.cold = in.read("Cold", ItemStack.CODEC).orElse(ItemStack.EMPTY);
    p.lavaBuckets = Math.clamp(in.getIntOr("LavaBuckets", in.getBooleanOr("Lava", false) ? 1 : 0),
        0, WorkshopProcess.LAVA_CAPACITY);
    p.water = in.getBooleanOr("Water", false);
    p.cooled = in.getBooleanOr("Cooled", false);
    p.cast = in.read("Cast", ItemStack.CODEC).orElse(ItemStack.EMPTY);
    p.third = in.read("Third", ItemStack.CODEC).orElse(ItemStack.EMPTY);
    p.lavaAdditive = in.read("LavaAdditive", ItemStack.CODEC).orElse(ItemStack.EMPTY);
    p.waterAdditive = in.read("WaterAdditive", ItemStack.CODEC).orElse(ItemStack.EMPTY);
    p.fluid = Math.clamp(in.getIntOr("Distillate", 0), 0, WorkshopProcess.CAPACITY);
    p.duration = Math.clamp(in.getIntOr("Duration", 0), 0, 200);
    p.ticks = Math.clamp(in.getIntOr("Ticks", 0), 0, p.duration);
    p.phase = p.ticks == 0 ? 0 : in.getIntOr("Phase", 0);
    if (kind() == WorkshopKind.FOUNDRY && in.getIntOr("Heat", -1) >= 0) {
      // Split buckets retained by pre-cast worlds into fluid and a claimable empty bucket.
      if (p.hot.is(Items.LAVA_BUCKET)) {
        p.lavaBuckets = 1;
        p.hot = new ItemStack(Items.BUCKET);
      }
      if (p.cold.is(Items.WATER_BUCKET)) {
        p.water = true;
        p.cold = new ItemStack(Items.BUCKET);
      }
      p.cooled = p.target.is(ForgedFittings.item(3));
      if (p.phase == WorkshopProcess.MELT || p.phase == WorkshopProcess.QUENCH)
        p.cast = new ItemStack(FoundryCasts.CONNECTOR.get());
    }
    // A foreign foundry phase would wait forever for valves the Engine doesn't have.
    // Discard only the invalid countdown so the original parts can still be withdrawn.
    if (kind() == WorkshopKind.GRAFTING && p.ticks > 0 && p.phase != WorkshopProcess.TREAT) {
      p.phase = WorkshopProcess.IDLE;
      p.ticks = p.duration = 0;
    }
    p.restoreChoice(in.getIntOr("Choice", 0));
  }

  @Override
  public CompoundTag getUpdateTag(HolderLookup.Provider registries) {
    if (demonstration == null) return saveCustomOnly(registries);
    var out = TagValueOutput.createWithContext(ProblemReporter.DISCARDING, registries);
    writeProcess(out, demonstration);
    return out.buildResult();
  }

  @Override
  public ClientboundBlockEntityDataPacket getUpdatePacket() {
    return ClientboundBlockEntityDataPacket.create(this);
  }

  @Override
  public void preRemoveSideEffects(BlockPos pos, BlockState state) {
    if (level instanceof ServerLevel server) {
      clearShell();
      if (formed()) plan.dismantle(server, pos, front());
      var p = process;
      var inventory = List.of(p.target, p.donor, p.hot, p.cold, p.third, p.cast,
          p.lavaAdditive, p.waterAdditive);
      p.third = p.cast = p.lavaAdditive = p.waterAdditive = ItemStack.EMPTY;
      p.lavaBuckets = 0;
      p.water = p.cooled = false;
      p.cocoon = false;
      p.target = p.donor = p.hot = p.cold = ItemStack.EMPTY;
      for (var stack : inventory) if (!stack.isEmpty())
        Containers.dropItemStack(server, pos.getX() + .5, pos.getY() + .5, pos.getZ() + .5, stack);
    }
    super.preRemoveSideEffects(pos, state);
  }
}
