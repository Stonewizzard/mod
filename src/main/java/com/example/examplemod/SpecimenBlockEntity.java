package com.example.examplemod;
import java.util.BitSet;

import static com.example.examplemod.SpecimenVolume.*;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.component.DataComponentMap;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.VoxelShape;
import net.neoforged.neoforge.event.EventHooks;

/** One physical study. The table's 28 by 12 records and its reward logic are independent. */
public final class SpecimenBlockEntity extends BlockEntity {
  static final String KEY = "examplemod:excavation_volume";
  private ItemStack sample = ItemStack.EMPTY;
  private SpecimenVolume volume = new SpecimenVolume();
  private VoxelShape[] shapes;
  private LegacyTipProjection legacyArt;

  /** Only the exposed surface of a relic can supply a color to the block renderer. */
  public int exposedArt(int cell, Direction face, double x, double y, double z) {
    if (!volume.material(cell).relic() || !volume.exposed(cell, face)) return -1;
    if (volume.physical != null) return volume.embeddedColor(cell, x, y, z);
    if (legacyArt == null) legacyArt = LegacyTipProjection.forSample(sample, volume.pose());
    return legacyArt.color(volume.pose(), face, x, y, z);
  }

  private int strokes;
  private boolean unreadable;
  private boolean initialized;

  /** A newly predicted block has no study yet. Its temporary default is never a render model. */
  public boolean hasStudyData() {
    return initialized;
  }

  public long findSeed(int index) {
    return volume.physical == null ? ArtifactProfile.read(sample).seed() : volume.physical.seed(index);
  }

  int strokes() {
    return strokes;
  }

  private String findName() {
    return volume.pose() == Pose.CORE ? "Resonant Core" : "Ancient Pickaxe Left Tip";
  }

  private String findNoun() {
    return volume.pose() == Pose.CORE ? "Core" : "Tip";
  }

  public SpecimenBlockEntity(BlockPos pos, BlockState state) {
    super(ExampleMod.SPECIMEN_ENTITY.get(), pos, state);
  }

  public SpecimenVolume volume() {
    return volume;
  }

  public int span() {
    return GeodeFootprint.of(getBlockState()).span;
  }

  public int blocksHigh() {
    return GeodeFootprint.of(getBlockState()).high;
  }

  BlockPos contact(Direction side) {
    int last = span() - 1;
    int x = side.getStepX(), z = side.getStepZ();
    return worldPosition.offset((x + 1) * last / 2, 0, (z + 1) * last / 2);
  }

  boolean accessible(ServerLevel server, Player player) {
    var size = GeodeFootprint.of(getBlockState());
    return size == GeodeFootprint.SINGLE ? player == null || server.mayInteract(player, worldPosition)
        : size.accessible(server, worldPosition, player);
  }

  public int target(BlockHitResult hit) {
    var size = GeodeFootprint.of(getBlockState());
    if (size.index(worldPosition, hit.getBlockPos()) < 0) return OUTSIDE;
    return SpecimenShape.target(volume, hit, worldPosition, size.span, size.high);
  }

  VoxelShape shape() {
    return shape(worldPosition);
  }

  VoxelShape shape(BlockPos pos) {
    var size = GeodeFootprint.of(getBlockState());
    int i = size.index(worldPosition, pos);
    if (shapes == null) shapes = new VoxelShape[size.span * size.span * size.high];
    if (shapes[i] == null) shapes[i] = new SpecimenShape(volume, size.span, size.high, i);
    return shapes[i];
  }

  public static ItemStack hardenedSample() {
    var stack = new ItemStack(ExampleMod.SPECIMEN_ITEM.get());
    write(stack, new SpecimenVolume(new byte[0], 0, true));
    return stack;
  }

  public static ItemStack badlandsSample() {
    var stack = new ItemStack(ExampleMod.SPECIMEN_ITEM.get());
    write(stack, new SpecimenVolume(new byte[0], 0, false, Crust.BADLANDS));
    return stack;
  }

  void crack() {
    if (!volume.hardened()) return;
    if (volume.physical!=null && volume.physical.layout.bed instanceof CoreFormation bed) {
      update(new SpecimenVolume(volume.physical,(BitSet)bed.parts[1].clone()));
      return;
    }
    update(new SpecimenVolume(volume.cuts(), 100 - volume.condition(), false, volume.crust(),
        volume.pose(), volume.deposit(), !volume.braided()));
  }

  /** Called at the Rootsnout's actual pull, after its reach and world checks. */
  public boolean loosenBraid() {
    return loosenBraid(Direction.NORTH);
  }

  boolean loosenBraid(Direction side) {
    if (!(level instanceof ServerLevel server) || isRemoved() || !server.hasChunkAt(worldPosition)
        || server.getBlockEntity(worldPosition) != this || !volume.pullReady()) return false;
    update(volume.loosen(side));
    return true;
  }

  /** One temporary invitation. The helper keeps this only until completion or cancellation. */
  static final class SapwingLanding {
    private final Mob helper;
    private final SapwingPull pull = new SapwingPull();

    private final ServerPlayer caller;
    private final InteractionHand hand;

    SapwingLanding(Mob helper, ServerPlayer caller, InteractionHand hand) {
      this.helper = helper;
      this.caller = caller;
      this.hand = hand;
    }

    int contactTicks() {
      return pull.ticks;
    }

    void cancel() {
      pull.cancel();
    }

    boolean tick(SpecimenBlockEntity study) {
      var offer = caller.getItemInHand(hand);
      if (!(helper.level() instanceof ServerLevel server) || study.level != server
          || !helper.isAlive() || helper.isPassenger() || !helper.onGround()
          || caller.level() != server || !caller.isAlive() || caller.isSpectator()
          || !caller.getAbilities().mayBuild || !offer.is(Items.HONEYCOMB)
          || caller.distanceToSqr(helper) > 64 || !EventHooks.canEntityGrief(server, helper)) {
        cancel();
        return false;
      }
      var body = helper.getBoundingBox();
      var feet = new Vec3((body.minX + body.maxX) / 2, body.minY, (body.minZ + body.maxZ) / 2);
      if (!study.canPullAmber(feet) || !study.accessible(server, caller)
          || !clearDescent(server, study, body)) {
        cancel();
        return false;
      }
      if (!pull.advance(study, server.getGameTime())) return false;
      if (!caller.getAbilities().instabuild) offer.shrink(1);
      return true;
    }

    private boolean clearDescent(ServerLevel server, SpecimenBlockEntity study, AABB body) {
      // Sweep from just above the footprint down to the exposed resin, including peeled caps.
      double rise = study.getBlockPos().getY() + study.blocksHigh() - body.minY;
      var path = body.expandTowards(0, rise, 0);
      for (var pos : BlockPos.betweenClosed(BlockPos.containing(path.minX, path.minY, path.minZ),
          BlockPos.containing(Math.nextDown(path.maxX), Math.nextDown(path.maxY), Math.nextDown(path.maxZ))))
        if (!server.isInWorldBounds(pos) || !server.hasChunkAt(pos)
            || !server.getWorldBorder().isWithinBounds(pos)) return false;
      return server.noCollision(helper, path) && !server.noCollision(helper, body.move(0, -1.0e-5, 0));
    }
  }

  /** One transient attempt per Sapwing. Only a successful tick may trigger payment. */
  static final class SapwingPull {
    static final int HOLD = 10;
    private SpecimenBlockEntity target;
    private SpecimenVolume prepared;
    private long lastTick;
    private int ticks;

    void cancel() {
      target = null;
      prepared = null;
      ticks = 0;
    }

    boolean tick(SpecimenBlockEntity study, Vec3 feet, long gameTime) {
      if (!study.canPullAmber(feet)) {
        cancel();
        return false;
      }
      return advance(study, gameTime);
    }

    private boolean advance(SpecimenBlockEntity study, long gameTime) {
      if (target != study || prepared != study.volume || gameTime != lastTick + 1) {
        if (target == study && prepared == study.volume && gameTime == lastTick) return false;
        target = study;
        prepared = study.volume;
        ticks = 0;
      }
      lastTick = gameTime;
      if (++ticks < HOLD) return false;
      var opened = prepared.physical != null && prepared.physical.layout.bed instanceof MineralFormation bed
          ? bed.release(prepared) : RegionalChallenge.AMBER.release(prepared);
      cancel();
      if (opened == study.volume) return false;
      study.update(opened);
      return true;
    }
  }

  private boolean canPullAmber(Vec3 feet) {
    if (!(level instanceof ServerLevel server) || isRemoved() || !server.hasChunkAt(worldPosition)
        || server.getBlockEntity(worldPosition) != this || volume.deposit() != Deposit.AMBER
        || !(volume.physical != null && volume.physical.layout.bed instanceof MineralFormation bed
            ? bed.ready(volume) : RegionalChallenge.AMBER.ready(volume)))
      return false;
    int n = span();
    double x = (feet.x - worldPosition.getX()) * SIZE / n;
    double z = (feet.z - worldPosition.getZ()) * SIZE / n;
    double surface = worldPosition.getY() + 14.0 * n / (volume.physical == null ? volume.height() : SIZE);
    if (!(x >= 6 && x < 10 && z >= 6 && z < 10 && Math.abs(feet.y - surface) <= 1.0 / 64))
      return false;
    int low = 6 * n / SIZE, high = (10 * n - 1) / SIZE;
    for (var pos : BlockPos.betweenClosed(worldPosition.offset(low, n, low),
        worldPosition.offset(high, n, high)))
      if (!server.isInWorldBounds(pos) || !server.hasChunkAt(pos)
          || !server.getWorldBorder().isWithinBounds(pos) || !server.getBlockState(pos).isAir())
        return false;
    return accessible(server, null);
  }

  static SpecimenVolume read(ItemStack stack) {
    var data =
        stack
            .getOrDefault(DataComponents.CUSTOM_DATA, CustomData.EMPTY)
            .copyTag()
            .getCompoundOrEmpty(KEY);
    if (data.getIntOr("Version", 0) == 2) {
      var restored = PhysicalStudy.read(stack, data);
      return restored == null ? new SpecimenVolume() : restored;
    }
    if (data.getIntOr("Version", 0) != 1) return new SpecimenVolume();
    Pose pose = switch (data.getStringOr("Pose", "")) {
      case "FLAT" -> Pose.FLAT;
      case "UPRIGHT" -> Pose.UPRIGHT;
      case "DIAGONAL" -> Pose.DIAGONAL;
      default -> Pose.CORE;
    };
    var deposit = Deposit.fromName(data.getStringOr("Deposit", ""));
    return new SpecimenVolume(
        data.getByteArray("Removed").orElseGet(() -> new byte[0]),
        data.getIntOr("Damage", 0),
        data.getBooleanOr("Hardened", false),
        "badlands".equals(data.getStringOr("Crust", "")) ? Crust.BADLANDS : Crust.STANDARD, pose,
        deposit, data.getBooleanOr("BraidReleased", false),
        RegionalStudies.parseLayers(data.getStringOr("Layers", "")));
  }

  static void write(ItemStack stack, SpecimenVolume volume) {
    write(stack, volume, 0);
  }

  static void write(ItemStack stack, SpecimenVolume volume, int strokes) {
    var root = stack.getOrDefault(DataComponents.CUSTOM_DATA, CustomData.EMPTY).copyTag();
    if (volume.physical != null) {
      // The wrapper identifies the study, but only unclaimed nested seals carry payable rolls.
      root.remove(ArtifactModifiers.KEY);
      root.put(KEY, volume.physical.save(volume.cuts()));
      stack.set(DataComponents.CUSTOM_DATA, CustomData.of(root));
      LayeredGeode.display(stack, volume);
      return;
    }
    var data = new CompoundTag();
    data.putInt("Version", 1);
    data.putByteArray("Removed", volume.cuts());
    if (!volume.shells().isEmpty())
      data.putString("Layers", String.join("/", volume.shells().stream().map(Enum::name).toList()));
    data.putInt("Damage", 100 - volume.condition());
    data.putBoolean("Hardened", volume.hardened());
    if (volume.crust() == Crust.BADLANDS) data.putString("Crust", "badlands");
    if (volume.deposit() != Deposit.PLAIN) data.putString("Deposit", volume.deposit().name());
    if (volume.deposit() == Deposit.WOODED && !volume.braided()) data.putBoolean("BraidReleased", true);
    if (volume.pose() != Pose.CORE) {
      data.putString("Pose", volume.pose().name());
      data.putInt("Strokes", strokes);
    }
    root.put(KEY, data);
    stack.set(DataComponents.CUSTOM_DATA, CustomData.of(root));
    LayeredGeode.display(stack, volume);
  }

  // World saves always keep the display geometry, even after the final brush stroke.
  ItemStack pickup() {
    if (unreadable || volume.physical != null || !volume.complete()) return packed();
    if (volume.pose() == Pose.CORE && ArtifactProfile.read(sample).find() == ArtifactProfile.Find.RESONANT_CORE)
      return new ItemStack(ArchaeologyContent.CORE.get());
    var result = SpecimenTip.reward(sample, volume, strokes);
    return result.isEmpty() ? packed() : result;
  }

  ItemStack packed() {
    var result =
        sample.isEmpty() ? new ItemStack(ExampleMod.SPECIMEN_ITEM.get()) : sample.copyWithCount(1);
    if (!unreadable) write(result, volume, strokes);
    return result;
  }

  void place(ItemStack stack) {
    sample = GeodeShell.placed(stack, level.getRandom());
    if (GeodeShell.freshPhysical(stack)) {
      var physical = PhysicalStudy.fresh(sample);
      if (physical != null) write(sample, physical, 0);
    }
    if (!ArtifactProfile.sealed(sample)
        && sample.getOrDefault(DataComponents.CUSTOM_DATA, CustomData.EMPTY).copyTag()
            .getCompoundOrEmpty(KEY).getIntOr("Version", 0) < 2)
      new ArtifactProfile(
              level.getRandom().nextLong(),
              1,
              ArtifactProfile.Matrix.SANDSTONE,
              ArtifactProfile.Find.RESONANT_CORE)
          .write(sample);
    readStudy();
    discardPlacedStudy();
    update(volume);
  }

  private void readStudy() {
    volume = read(sample);
    legacyArt = null;
    shapes = null;
    var data = sample.getOrDefault(DataComponents.CUSTOM_DATA, CustomData.EMPTY).copyTag();
    var saved = data.getCompoundOrEmpty(KEY);
    unreadable = (saved.getIntOr("Version", 0) >= 2 || blocksHigh() != span())
        && (volume.physical == null || volume.width() != span() * SIZE
            || volume.height() != blocksHigh() * SIZE);
    if (unreadable) volume = new SpecimenVolume();
    strokes = saved.getIntOr("Strokes", 0);
    initialized = true;
  }

  private void update(SpecimenVolume next) {
    volume = next;
    shapes = null;
    setChanged();
    level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), Block.UPDATE_CLIENTS);
  }

  String hint() {
    if (unreadable) return "Unreadable specimen • Sneak with empty hands to pack it safely";
    if (volume.layerActive()) return volume.layerHint();
    if (volume.physical != null) {
      for (int n = 0; n < volume.findCount(); n++)
        if (volume.ready(n)) return volume.pose()==Pose.CORE ? "Lift the Resonant Core with empty hands" : "Find " + (n + 1) + " free • Use empty hands on the tip to collect";
      return volume.physical.remaining() + " buried • " + volume.layerHint();
    }
    if (volume.hardened()) return "Hardened • Leave space beside it for a nearby adult Cruncher";
    if (volume.complete()) return findName() + " exposed • Sneak + use with empty hands to collect";
    if (volume.deposit().challenge != null) return volume.deposit().challenge.hint(volume);
    if (volume.braided()) return volume.pullReady()
        ? "Use a brush or empty hand to call a nearby Rootsnout"
        : "Brush any roots to prepare a Rootsnout pull";
    if (volume.deposit() == Deposit.DESERT) return "Brush the ripples • Drill the stone ribs";
    if (volume.deposit() == Deposit.ERODED) return "Drill the pale lanes • Hammer the clay spires";
    if (volume.crust() == Crust.BADLANDS)
      return "Hammer dense clay • Avoid red highlights • Brush pale sand";
    return "Hammer broad areas • Drill near the find • Brush pale sand";
  }

  static String grainHint(int count, int marked) {
    String brush = "Brush " + marked + (marked == 1 ? " pink grain" : " pink grains");
    return marked == count ? brush : count + " left • " + brush;
  }

  private String inspect(int i, BlockHitResult hit, boolean lens) {
    if (unreadable || volume.hardened() || volume.layerActive()) return hint();
    if (volume.physical != null) {
      int n = volume.findAt(i);
      if (n >= 0) {
        String find = "Find " + (n + 1) + " • " + volume.score(n) + "% condition • ";
        if (volume.ready(n)) return find + "Lift with empty hands";
        var sand = volume.finishingSand(i, hit.getDirection());
        int count = volume.grains(n);
        String left = count == 1 ? "1 grain" : count + " grains";
        if (sand == null) return find + left + " to brush";
        if (!lens) return find + left + " • Inspect the find with a lens";
        if (sand.isEmpty()) return find + left + " • Check another side";
        return find + grainHint(count, sand.cardinality());
      }
      int depth = volume.depth(i, hit.getDirection());
      return (depth < 0 ? "No trace here" : "Find depth: " + depth + " px")
          + " • " + volume.physical.remaining() + " left in the " + volume.physical.layout.bed.kind;
    }
    if (volume.complete()) return findName() + " • " + volume.condition() + "% condition";
    if (volume.finishing())
      return volume.remaining() + " px left • Check the highlighted stone and sand on every side";
    int depth = volume.depth(i, hit.getDirection());
    String clue =
        depth < 0 ? "No trace here" : depth == 0 ? findNoun() + " exposed" : "Find depth: " + depth + " px";
    return clue + " • " + volume.percent() + "% cleared • " + volume.condition() + "% condition";
  }

  // Leave a two-block-high approach immediately outside the entire gold lip.
  // A large study can straddle two columns even when the clicked pixel is clear.
  private boolean clearBroodApproach(ServerLevel server, Direction side) {
    int n = span();
    int x = side == Direction.WEST ? -1 : n;
    int y = (volume.physical == null ? 11 * n / volume.height() : (12 * n - 1) / SIZE);
    var from = worldPosition.offset(x, y, 6 * n / SIZE);
    var to = worldPosition.offset(x, y + 1, (10 * n - 1) / SIZE);
    for (var pos : BlockPos.betweenClosed(from, to))
      if (!server.isInWorldBounds(pos) || !server.hasChunkAt(pos)
          || !server.getWorldBorder().isWithinBounds(pos) || !server.getBlockState(pos).isAir())
        return false;
    return true;
  }

  void interact(Player player, InteractionHand hand, BlockHitResult hit) {
    if (!(level instanceof ServerLevel server)
        || !(player instanceof ServerPlayer p)
        || isRemoved()
        || server.getBlockEntity(worldPosition) != this
        || !player.isAlive()
        || player.isSpectator()) return;
    boolean incomplete = !accessible(server, player);
    if (incomplete && (volume.physical == null
        || !GeodeFootprint.of(getBlockState()).canPackIncomplete(server, worldPosition, player))) return;
    var held = player.getItemInHand(hand);
    var tool = Tool.of(ArchaeologyContent.role(held));
    int i = target(hit);
    if (i == OUTSIDE || incomplete && SpecimenBlock.study(server, hit.getBlockPos()) != this) return;
    // The native use packet carries a hit, never a set of pixels. Recheck sight against
    // current geometry in case another player just removed the selected ledge.
    var eye = player.getEyePosition();
    var into = hit.getLocation().lerp(eye, -.001);
    var first =
        server.clip(
            new ClipContext(eye, into, ClipContext.Block.OUTLINE, ClipContext.Fluid.NONE, player));
    if (first.getType() != HitResult.Type.BLOCK
        || !first.getBlockPos().equals(hit.getBlockPos())
        || first.getLocation().distanceToSqr(hit.getLocation()) > 1e-6) return;
    if (volume.physical != null && (first.getDirection() != hit.getDirection() || target(first) != i))
      return;
    if (incomplete && (!player.isShiftKeyDown() || !player.getMainHandItem().isEmpty()
        || !player.getOffhandItem().isEmpty())) {
      AnvilWork.message(p, "Missing section • Sneak and use with both hands empty to pack");
      return;
    }
    if (tool == Tool.LENS) {
      AnvilWork.message(p, inspect(i, hit, true));
      return;
    }
    if (!player.getAbilities().mayBuild) return;
    if (held.isEmpty() && player.isShiftKeyDown() && player.getOffhandItem().isEmpty()) {
      var saved = pickup();
      if (server.removeBlock(worldPosition, false)) player.setItemInHand(hand, saved);
      return;
    }
    if (unreadable) {
      AnvilWork.message(p, hint());
      return;
    }
    if (volume.physical != null && held.isEmpty() && player.getOffhandItem().isEmpty()
        && player.getMainHandItem().isEmpty() && volume.findAt(i) >= 0) {
      int n = volume.findAt(i);
      if (!volume.ready(n)) {
        AnvilWork.message(p, inspect(i, hit, false));
        return;
      }
      var tip = volume.physical.reward(n, sample);
      if (tip.isEmpty()) {
        AnvilWork.message(p, "Damaged seal • Pack the study with both hands empty while sneaking");
        return;
      }
      // Single-threaded commit. Retire the hit geometry BEFORE giving out the sealed reward.
      // A stale second click must see either no controller or empty space.
      if (volume.physical.remaining() == 1) {
        if (!server.removeBlock(worldPosition, false)) return;
      } else update(volume.claim(n));
      player.setItemInHand(hand, tip);
      server.playSound(null, hit.getBlockPos(), SoundEvents.AMETHYST_BLOCK_CHIME,
          SoundSource.BLOCKS, 1F, 1.35F);
      AnvilWork.message(p, "Find " + (n + 1) + " recovered • " + volume.score(n) + "% condition");
      return;
    }
    var challenge = volume.physical == null ? volume.deposit().challenge : null;
    if (volume.physical != null && volume.physical.layout.bed instanceof MineralFormation bed
        && player.getAbilities().instabuild && held.isEmpty() && player.getOffhandItem().isEmpty()
        && player.getMainHandItem().isEmpty() && bed.ready(volume)) {
      var side = hit.getDirection();
      if (volume.deposit() == Deposit.BROOD && (!bed.lip(volume,i,side)
          || (eye.x-hit.getLocation().x)*side.getStepX() <= 0 || !clearBroodApproach(server,side))) {
        AnvilWork.message(p,"Clear two blocks beside an open gold lip");
        return;
      }
      update(bed.release(volume));
      server.playSound(null,worldPosition,SoundEvents.AMETHYST_BLOCK_CHIME,SoundSource.BLOCKS,1F,.65F);
      AnvilWork.message(p,hint());
      return;
    }
    // Until the creatures land, Creative can stand in for one prepared animal interaction.
    if (challenge != null && player.getAbilities().instabuild && held.isEmpty()
        && player.getOffhandItem().isEmpty() && challenge.ready(volume, hit.getDirection())) {
      if (challenge == RegionalChallenge.BROOD) {
        var side = hit.getDirection();
        if (!player.getMainHandItem().isEmpty() || !RegionalChallenge.broodLip(i, side)
            || first.getDirection() != side || target(first) != i
            || (eye.x - hit.getLocation().x) * side.getStepX() <= 0) {
          AnvilWork.message(p, hint());
          return;
        }
        if (!clearBroodApproach(server, side)) {
          AnvilWork.message(p, "Clear two blocks high beside the opening or drill the other side");
          return;
        }
      }
      update(challenge.release(volume));
      server.playSound(null, worldPosition, SoundEvents.AMETHYST_BLOCK_CHIME,
          SoundSource.BLOCKS, 1F, .65F);
      AnvilWork.message(p, hint());
      return;
    }
    if (volume.hardened() || volume.complete() || tool == Tool.NONE) {
      AnvilWork.message(p, hint());
      return;
    }
    if (player.getCooldowns().isOnCooldown(held)) return;
    if (challenge == RegionalChallenge.BROOD && !volume.layerActive() && tool == Tool.DRILL
        && first.getDirection() != hit.getDirection()) return;
    var previous = volume;
    var next = previous.work(i, hit.getDirection(), tool);
    if (next == volume) {
      if (volume.layerActive()) {
        AnvilWork.message(p, hint());
        return;
      }
      if (challenge == RegionalChallenge.DRIPSTONE && tool == Tool.HAMMER
          && hit.getDirection() == Direction.UP && y(i) >= 14) {
        AnvilWork.message(p, "Step back • Hammer the pale neck sideways under the lip");
        return;
      }
      AnvilWork.message(
          p,
          switch (volume.material(i)) {
            case ROOT -> "Loose roots • Brush the mat away";
            case BRAID -> hint();
            case DRIFT -> "Ripple sand • Brush to reach the sandstone ribs";
            case ROCK -> challenge != null ? hint() : "Stone • Use the drill if the hammer preview turns red";
            case DUST -> "Loose sand • Brush to protect the find";
            default -> findNoun() + " exposed here • Clear the remaining stone and sand";
          });
      return;
    }

    int removed = next.cleared() - volume.cleared();
    boolean damage = next.condition() < volume.condition();
    String chipped = "";
    if (volume.physical != null)
      for (int n = 0; n < next.findCount(); n++)
        if (next.score(n) < volume.score(n))
          chipped += (chipped.isEmpty() ? "" : " • ") + "Find " + (n + 1) + " chipped to " + next.score(n) + "%";
    boolean compacted = volume.compacted(i);
    boolean exposedKnot = next.pullReady() && !volume.pullReady();
    var debris = volume.material(i) == Material.ROOT ? Blocks.DIRT
        : volume.material(i) != Material.ROCK ? Blocks.SAND
        : compacted ? BuiltInRegistries.BLOCK.getValue(Identifier.withDefaultNamespace("red_terracotta"))
        : Blocks.SANDSTONE;
    if (volume.physical!=null || volume.pose() != Pose.CORE) strokes++;
    update(next);
    HammerLesson.award(p, previous, next, i, hit.getDirection(), tool);
    player
        .getCooldowns()
        .addCooldown(
            held,
            ArchaeologyContent.cooldown(
                ArchaeologyContent.role(held), ArchaeologyContent.tier(held)));
    if (!player.getAbilities().instabuild) held.hurtAndBreak(1, server, p, unused -> {});
    var at = hit.getLocation();
    server.sendParticles(
        new BlockParticleOption(ParticleTypes.BLOCK, debris.defaultBlockState()),
        at.x,
        at.y,
        at.z,
        tool == Tool.HAMMER ? 9 : 4,
        .04,
        .04,
        .04,
        .025);
    server.playSound(
        null,
        hit.getBlockPos(),
        switch (tool) {
          case BRUSH -> SoundEvents.SAND_HIT;
          case DRILL -> SoundEvents.STONE_HIT;
          default -> SoundEvents.STONE_BREAK;
        },
        SoundSource.BLOCKS,
        .65F,
        tool == Tool.DRILL ? 1.5F : .95F);
    if (previous.activeShell() == GeodeShell.WHISPERING)
      server.playSound(null, worldPosition, SoundEvents.AMETHYST_BLOCK_CHIME,
          SoundSource.BLOCKS, 1F, .75F + .35F * (previous.physical == null ? (x(i) + 1) / 6
              : Math.round(3 * previous.signalPhase(i))));
    else if (!previous.layerActive() && challenge == RegionalChallenge.WHISPERING && y(i) >= 13)
      server.playSound(null, worldPosition, SoundEvents.AMETHYST_BLOCK_CHIME,
          SoundSource.BLOCKS, 1F, switch ((x(i) - 2) / 4) {
            case 0 -> .75F;
            case 1 -> 1F;
            default -> 1.5F;
          });
    if (!chipped.isEmpty()) AnvilWork.message(p, chipped + " • Brush the pale sand");
    else if (next.physical != null && !previous.layerActive()) {
      int n = previous.physical.layout.owner(i);
      if (n >= 0 && next.ready(n)) {
        server.playSound(null, hit.getBlockPos(), SoundEvents.AMETHYST_BLOCK_CHIME,
            SoundSource.BLOCKS, 1F, 1.2F);
        AnvilWork.message(p, hint());
      } else if (n >= 0)
        AnvilWork.message(p, "Find " + (n + 1) + " • " + next.grains(n) + " grains to brush");
      else AnvilWork.message(p, removed + " px removed • " + next.percent() + "% of the "
          + next.physical.layout.bed.kind + " cleared");
    } else if (next.complete()) {
      server.playSound(
          null, worldPosition, SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.BLOCKS, 1F, 1.2F);
      AnvilWork.message(p, hint());
    } else if (previous.layerActive()) {
      if (!previous.layerHint().equals(hint()))
        server.playSound(null, worldPosition, SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.BLOCKS, .8F, 1.2F);
      AnvilWork.message(p, hint());
    } else if (challenge != null && !challenge.hint(previous).equals(hint()))
      AnvilWork.message(p, hint());
    else if (exposedKnot) AnvilWork.message(p, hint());
    else if (damage)
      AnvilWork.message(
          p,
          "Find chipped • "
              + next.condition()
              + "% condition • Drill stone near the find, brush sand");
    else if (compacted && tool == Tool.DRILL && !next.finishing())
      AnvilWork.message(p, "Dense clay • Try a hammer on safe faces • " + removed + " px removed");
    else if (next.finishing())
      AnvilWork.message(
          p, next.remaining() + " px left • Use the magnifying glass to highlight them");
    else {
      String percent = next.percent() == 0 ? "<1" : Integer.toString(next.percent());
      AnvilWork.message(p, removed + " px removed • " + percent + "% cleared");
    }
  }

  // BlockItem copies custom data into the block entity before setPlacedBy. That snapshot
  // predates every stroke and claim. Keep the study in the live Specimen stack only.
  private void discardPlacedStudy() {
    if (volume.physical == null) return;
    var placed = components().get(DataComponents.CUSTOM_DATA);
    if (placed == null || !placed.contains(KEY) && !placed.contains(GeodeShell.UNOPENED)) return;
    var extra = placed.update(SpecimenBlockEntity::removeStudy);
    setComponents(DataComponentMap.builder().addAll(components())
        .set(DataComponents.CUSTOM_DATA, extra.isEmpty() ? null : extra).build());
  }

  private static void removeStudy(CompoundTag data) {
    data.remove(KEY);
    data.remove(ArtifactModifiers.KEY);
    data.remove(GeodeShell.UNOPENED);
    data.remove("examplemod:layers");
  }

  @Override
  public void onLoad() {
    super.onLoad();
    // loadWithComponents installs the map after loadAdditional.
    discardPlacedStudy();
  }

  @Override
  protected void collectImplicitComponents(DataComponentMap.Builder builder) {
    super.collectImplicitComponents(builder);
    if (volume.physical == null) return;
    var data = components().getOrDefault(DataComponents.CUSTOM_DATA, CustomData.EMPTY).copyTag();
    removeStudy(data);
    data.merge(packed().get(DataComponents.CUSTOM_DATA).copyTag());
    builder.set(DataComponents.CUSTOM_DATA, CustomData.of(data));
  }

  @Override
  public void removeComponentsFromTag(ValueOutput out) {
    super.removeComponentsFromTag(out);
    if (volume.physical != null) out.discard("Specimen");
  }

  @Override
  protected void saveAdditional(ValueOutput out) {
    super.saveAdditional(out);
    out.store("Specimen", ItemStack.CODEC, packed());
  }

  @Override
  protected void loadAdditional(ValueInput in) {
    super.loadAdditional(in);
    sample =
        in.read("Specimen", ItemStack.CODEC)
            .filter(s -> s.is(ExampleMod.SPECIMEN_ITEM.get()))
            .orElse(ItemStack.EMPTY);
    readStudy();
  }

  @Override
  public CompoundTag getUpdateTag(HolderLookup.Provider registries) {
    return saveCustomOnly(registries);
  }

  @Override
  public ClientboundBlockEntityDataPacket getUpdatePacket() {
    return ClientboundBlockEntityDataPacket.create(this);
  }
}
