package com.example.examplemod;
import java.util.BitSet;

import static com.example.examplemod.SpecimenVolume.*;

import java.lang.ref.WeakReference;
import java.util.WeakHashMap;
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
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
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
import net.minecraft.world.phys.shapes.CollisionContext;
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
  // Transient approach or contact only. The pull has no reference to the mob or its caller.
  private SapwingPull landingOwner;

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

  // Keep the owner and the exact study shown at invitation time. Never persist this handle.
  static final class StarfallInvitation {
    private final SpecimenBlockEntity study;
    private final SpecimenVolume invited;

    StarfallInvitation(SpecimenBlockEntity study) {
      this.study = study;
      invited = study.volume;
    }

    private ServerLevel liveLevel() {
      if (!(study.level instanceof ServerLevel server) || study.isRemoved()
          || !server.hasChunkAt(study.worldPosition) || server.getBlockEntity(study.worldPosition) != study
          || !study.accessible(server, null)) return null;
      return server;
    }

    boolean redirect(Direction side) {
      return liveLevel() != null && study.volume == invited && apply(invited.redirectStarfall(side));
    }

    StarfallArc approach(ServerLevel server) {
      if (liveLevel() != server || study.volume != invited || invited.arrival() == null
          || !RegionalChallenge.STARFALL.ready(invited)) return null;
      return StarfallArc.from(study.worldPosition, study.span(), invited.arrival());
    }

    boolean confirm() {
      var server = liveLevel();
      return server != null && apply(StarfallArc.confirm(server, study.worldPosition, study.span(),
          study.volume, invited));
    }

    private boolean apply(SpecimenVolume next) {
      if (next == study.volume) return false;
      study.update(next);
      return true;
    }
  }

  Vec3 amberHover() {
    int n = span();
    return Vec3.atLowerCornerOf(worldPosition).add(n * .5, n + .125, n * .5);
  }

  /** One temporary invitation. The helper keeps this only until completion or cancellation. */
  static final class SapwingLanding {
    // Server thread only. Neither an unloaded study nor an abandoned actor is kept alive here.
    private static final WeakHashMap<Entity, WeakReference<SapwingPull>> invitations = new WeakHashMap<>();
    private static final String REST_UNTIL = "examplemod:sapwing_rest_until";
    static final int REST = 20 * 20;
    private final Mob helper;
    private ItemStack invitedStack;
    private boolean requiresPerch;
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
      invitedStack = null;
      if (pull.target != null && pull.target.landingOwner == pull) pull.target.landingOwner = null;
      pull.cancel();
    }

    static boolean resting(Mob helper, long now) {
      return helper.getPersistentData().getLongOr(REST_UNTIL, 0L) > now;
    }

    private boolean invited(ServerLevel server, SpecimenBlockEntity study) {
      return helper.level() == server && helper.isAlive() && !helper.isBaby() && !helper.isPassenger()
          && !resting(helper, server.getGameTime())
          && (pull.target == null || caller.getItemInHand(hand) == invitedStack)
          && caller.level() == server && caller.isAlive() && !caller.isSpectator()
          && caller.getAbilities().mayBuild && caller.getItemInHand(hand).is(Items.HONEYCOMB)
          && caller.distanceToSqr(helper) <= 64 && EventHooks.canEntityGrief(server, helper)
          && study.accessible(server, caller);
    }

    private boolean busy(Entity actor, long now) {
      var ref = invitations.get(actor);
      var owner = ref == null ? null : ref.get();
      return owner != null && owner != pull && owner.current(now);
    }

    private boolean claim(SpecimenBlockEntity study, long now) {
      if (pull.target != study || !pull.current(now)) cancel();
      if (busy(helper, now) || busy(caller, now)) {
        cancel();
        return false;
      }
      var owner = study.landingOwner;
      if (owner != null && owner != pull) {
        // Give the incumbent the whole next tick, even when a rival ticks first.
        if (owner.current(now)) {
          cancel();
          return false;
        }
        owner.cancel();
      }
      if (pull.target == null) {
        invitedStack = caller.getItemInHand(hand);
        var ref = new WeakReference<>(pull);
        invitations.put(caller, ref);
        invitations.put(helper, ref);
      }
      study.landingOwner = pull;
      return true;
    }

    // The helper supplies its actual perch on departure. Renew each airborne tick,
    // without counting flight time toward either pull.
    boolean approach(SpecimenBlockEntity study, BlockPos perch) {
      requiresPerch = true;
      if (!(study.level instanceof ServerLevel server) || !invited(server, study)
          || !clearApproach(server, study, perch)) {
        cancel();
        return false;
      }
      long now = server.getGameTime();
      boolean atPerch = helper.onGround() && helper.blockPosition().below().equals(perch)
          && Math.abs(helper.getBoundingBox().minY - perch.getY() - 1) <= 1.0e-5;
      if (pull.target == null) {
        if (!atPerch || !claim(study, now)) return false;
        pull.target = study;
        pull.prepared = study.volume;
        pull.perch = perch.immutable();
      } else if (pull.target != study || pull.prepared != study.volume || !perch.equals(pull.perch)
          || (helper.onGround() && !atPerch) || pull.ticks != 0
          || (now != pull.lastTick && now != pull.lastTick + 1)) {
        cancel();
        return false;
      }
      if (!clearMovement(server)) {
        cancel();
        return false;
      }
      pull.lastPosition = helper.position();
      pull.lastTick = now;
      return true;
    }

    // The planned route can stay clear while the helper strays through a block.
    private boolean clearMovement(ServerLevel server) {
      if (pull.lastPosition == null || pull.lastPosition.equals(helper.position())) return true;
      var travel = helper.position().subtract(pull.lastPosition);
      return clearFlight(server, helper.getBoundingBox().move(travel.scale(-1)), travel);
    }

    private boolean clearApproach(ServerLevel server, SpecimenBlockEntity study, BlockPos perch) {
      int n = study.span();
      var origin = study.getBlockPos();
      var patch = new Vec3(origin.getX() + n * .5, origin.getY() + 14.0 * n / study.volume.height(),
          origin.getZ() + n * .5);
      var start = Vec3.atBottomCenterOf(perch.above());
      if (start.distanceToSqr(patch) > 36 || helper.position().distanceToSqr(patch) > 36
          || !study.canPullAmber(patch)
          || !server.isInWorldBounds(perch) || !server.hasChunkAt(perch)
          || !server.getWorldBorder().isWithinBounds(perch)
          || !server.getBlockState(perch).is(BlockTags.LOGS)) return false;
      var body = helper.getBoundingBox().move(start.subtract(helper.position()));
      var hover = study.amberHover();
      // Both the body and the sight line must clear the route from the log to the rim.
      if (!clearSpace(server, helper.getBoundingBox())
          || !clearFlight(server, body, hover.subtract(start))) return false;
      var eye = start.add(0, helper.getEyeHeight(), 0);
      for (var p : BlockPos.betweenClosed(BlockPos.containing(eye), BlockPos.containing(hover)))
        if (!server.hasChunkAt(p)) return false;
      return server.clip(new ClipContext(eye, hover, ClipContext.Block.COLLIDER,
          ClipContext.Fluid.NONE, helper)).getType() == HitResult.Type.MISS;
    }

    boolean tick(SpecimenBlockEntity study) {
      if (!(study.level instanceof ServerLevel server) || !invited(server, study) || !helper.onGround()
          || (requiresPerch && (pull.perch == null || pull.target != study || pull.prepared != study.volume
              || server.getGameTime() - pull.lastTick > 1
              || !clearApproach(server, study, pull.perch) || !clearMovement(server)))) {
        cancel();
        return false;
      }
      var offer = caller.getItemInHand(hand);
      var body = helper.getBoundingBox();
      var feet = new Vec3((body.minX + body.maxX) / 2, body.minY, (body.minZ + body.maxZ) / 2);
      if (!study.canPullAmber(feet)
          || !clearDescent(server, study, body)) {
        cancel();
        return false;
      }
      long now = server.getGameTime();
      if (!claim(study, now)) return false;
      if (requiresPerch) pull.lastPosition = helper.position();
      boolean opened = pull.advance(study, now);
      if (pull.target == null && study.landingOwner == pull) study.landingOwner = null;
      if (!opened) return false;
      helper.getPersistentData().putLong(REST_UNTIL, now + REST);
      invitedStack = null;
      if (!caller.getAbilities().instabuild) offer.shrink(1);
      return true;
    }

    private boolean clearDescent(ServerLevel server, SpecimenBlockEntity study, AABB body) {
      // Sweep from just above the footprint down to the exposed resin, including peeled caps.
      double rise = study.getBlockPos().getY() + study.blocksHigh() - body.minY;
      var path = body.expandTowards(0, rise, 0);
      return clearSpace(server, path) && !server.noCollision(helper, body.move(0, -1.0e-5, 0));
    }

    private boolean clearFlight(ServerLevel server, AABB body, Vec3 travel) {
      var path = body.expandTowards(travel);
      if (!insideWorld(server, path) || !server.noCollision(helper, body)
          || !server.noCollision(helper, body.move(travel))) return false;
      // The enclosing box includes unused corners. Sweep the center against each
      // collision box expanded by the helper's half extents instead.
      var from = body.getCenter();
      var to = from.add(travel);
      // Ignore flush contact, as in the server's collision tests.
      var half = new Vec3(body.maxX, body.maxY, body.maxZ).subtract(from).add(-1e-7, -1e-7, -1e-7);
      for (var shape : server.getCollisions(helper, path)) {
        for (var box : shape.toAabbs()) {
          if (box.inflate(half.x, half.y, half.z)
              .clip(from, to).isPresent()) return false;
        }
      }
      return true;
    }

    private boolean clearSpace(ServerLevel server, AABB path) {
      return insideWorld(server, path) && server.noCollision(helper, path);
    }
  }

  /** One transient attempt per Sapwing. Only a successful tick may trigger payment. */
  static final class SapwingPull {
    static final int HOLD = 10;
    private SpecimenBlockEntity target;
    private SpecimenVolume prepared;
    private BlockPos perch;
    private Vec3 lastPosition;
    private long lastTick;
    private int ticks;

    private boolean current(long now) {
      return target != null && !target.isRemoved() && target.landingOwner == this
          && prepared == target.volume && (now == lastTick || now == lastTick + 1);
    }

    void cancel() {
      target = null;
      prepared = null;
      perch = null;
      lastPosition = null;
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
        RegionalStudies.parseLayers(data.getStringOr("Layers", "")),
        switch (data.getStringOr("StarfallArrival", "")) {
          case "north" -> Direction.NORTH;
          case "west" -> Direction.WEST;
          case "east" -> Direction.EAST;
          default -> null;
        });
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
    if (volume.arrival() != null) data.putString("StarfallArrival", volume.arrival().getSerializedName());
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

  private static boolean insideWorld(ServerLevel server, AABB path) {
    return safeBounds(server, path, false);
  }

  static boolean safeBounds(ServerLevel server, AABB path, boolean rejectLava) {
    for (var pos : BlockPos.betweenClosed(BlockPos.containing(path.minX, path.minY, path.minZ),
        BlockPos.containing(Math.nextDown(path.maxX), Math.nextDown(path.maxY), Math.nextDown(path.maxZ))))
      if (!server.isInWorldBounds(pos) || !server.hasChunkAt(pos)
          || !server.getWorldBorder().isWithinBounds(pos)
          || (rejectLava && server.getFluidState(pos).is(FluidTags.LAVA))) return false;
    return true;
  }

  private WeakReference<CindercoilContact> coilOwner = new WeakReference<>(null);

  boolean coilReserved(long now) {
    var owner = coilOwner.get();
    return owner != null && owner.current(now);
  }

  /** Held by the helper for one invitation, including the paid trip back. */
  static final class CindercoilSlide {
    enum Phase { APPROACH, CONTACT, RETURN, DONE, CANCELLED }

    private static final double STEP = 0.125;
    private static final WeakHashMap<Mob, WeakReference<CindercoilSlide>> returningHome = new WeakHashMap<>();
    private CindercoilContact attempt;
    private final Mob mob;
    private final net.minecraft.world.level.Level level;
    private final int sign;
    private final Vec3 start;
    private Vec3 expected;
    private long last;
    private boolean started;
    private Phase phase = Phase.APPROACH;

    CindercoilSlide(CindercoilContact attempt) {
      this.attempt = attempt;
      mob = attempt.helper;
      level = mob.level();
      sign = attempt.side.getStepX();
      start = expected = mob.position();
    }

    static boolean returning(Mob mob) {
      var ref = returningHome.get(mob);
      return ref != null && ref.get() != null;
    }

    Phase tick(long now) {
      if (phase == Phase.DONE || phase == Phase.CANCELLED || started && now == last) return phase;
      boolean returning = phase == Phase.RETURN;
      if (!mob.isAlive() || mob.isPassenger() || mob.level() != level
          || mob.position().distanceToSqr(expected) > 1e-12
          || started && !returning && now != last + 1) return stop();
      started = true;
      last = now;
      if (returning) {
        double remaining = (start.x - mob.getX()) * sign;
        if (remaining <= 1e-6) return finish();
        double dx = sign * Math.min(STEP, remaining);
        // Payment is final. Wait for a safe step without consulting the caller or nest.
        if (!CindercoilContact.clearSlide(mob, dx)) return phase;
        if (!move(dx)) return stop();
        if (remaining <= STEP + 1e-6) return finish();
      } else {
        var box = mob.getBoundingBox();
        double gap = sign < 0 ? attempt.study.worldPosition.getX() - box.maxX
            : box.minX - (attempt.study.worldPosition.getX() + attempt.study.span());
        if (phase == Phase.APPROACH && gap > 1.0 / 32) {
          double dx = -sign * Math.min(STEP, gap - 1.0 / 64);
          if (!attempt.approach(now, dx) || !move(dx)) return stop();
        } else {
          phase = Phase.CONTACT;
          if (attempt.tick(now)) {
            attempt = null; // A blocked return must not retain the caller or the study.
            returningHome.put(mob, new WeakReference<>(this));
            phase = Phase.RETURN;
          } else if (attempt.curl.finished) return stop();
        }
      }
      return phase;
    }

    private boolean move(double dx) {
      expected = mob.position().add(dx, 0, 0);
      mob.move(net.minecraft.world.entity.MoverType.SELF, new Vec3(dx, 0, 0));
      return mob.position().distanceToSqr(expected) <= 1e-12;
    }

    private Phase finish() {
      returningHome.remove(mob);
      return phase = Phase.DONE;
    }

    int contactTicks() {
      return attempt == null ? 0 : attempt.contactTicks();
    }

    void cancel() {
      if (phase != Phase.DONE && phase != Phase.CANCELLED) stop();
    }

    private Phase stop() {
      if (attempt != null) attempt.cancel();
      else returningHome.remove(mob);
      return phase = Phase.CANCELLED;
    }
  }

  static final class CindercoilContact {
    static final int REST = 20 * 20;
    private static final String REST_UNTIL = "examplemod:cindercoil_rest_until";
    private final SpecimenBlockEntity study;
    private final Direction side;
    private final Mob helper;
    private final ServerPlayer caller;
    private final InteractionHand hand;
    private final ItemStack offer;
    private final CindercoilCurl curl;
    private static final WeakHashMap<Entity, WeakReference<CindercoilContact>> invitations = new WeakHashMap<>();
    private long renewed;
    private boolean claimed;

    CindercoilContact(SpecimenBlockEntity study, Direction side, Mob helper,
        ServerPlayer caller, InteractionHand hand) {
      this.study = study;
      this.side = side;
      this.helper = helper;
      this.caller = caller;
      this.hand = hand;
      this.offer = caller.getItemInHand(hand);
      this.curl = new CindercoilCurl(study, side);
    }

    // Only pass local Cindercoils here. Use the same selection path for test stand-ins.
    static CindercoilContact invite(SpecimenBlockEntity study, Direction side, int hit,
        ServerPlayer caller, InteractionHand hand, java.util.List<? extends Mob> candidates, long now) {
      if (!RegionalChallenge.broodLip(hit, side) || !RegionalChallenge.BROOD.ready(study.volume, side)
          || study.coilReserved(now)) return null;
      double face = study.worldPosition.getX() + (side == Direction.WEST ? 0 : study.span());
      var ordered = new java.util.ArrayList<Mob>(candidates);
      ordered.sort(java.util.Comparator.comparingDouble((Mob mob) -> side == Direction.WEST
          ? face - mob.getBoundingBox().maxX : mob.getBoundingBox().minX - face)
          .thenComparingInt(Mob::getId));
      for (var mob : ordered) {
        var body = mob.getBoundingBox();
        double gap = side == Direction.WEST ? face - body.maxX : body.minX - face;
        if (gap < 0 || gap > 8) continue;
        double y = study.worldPosition.getY() + 11.5 * study.span() / study.volume.height();
        var point = new Vec3(face, y, body.getCenter().z);
        if (y < body.minY || y >= body.maxY || !study.canVentBrood(side, point)) continue;
        var attempt = new CindercoilContact(study, side, mob, caller, hand);
        // Reserve without moving or earning a tick. Check the whole lane before departure.
        if (gap > 1.0 / 32) {
          if (attempt.approach(now, -side.getStepX() * (gap - 1.0 / 64))) return attempt;
        } else if (attempt.reserve(now, 0)) return attempt;
      }
      return null;
    }

    Mob helper() {
      return helper;
    }

    static boolean resting(Mob helper, long now) {
      return helper.getPersistentData().getLongOr(REST_UNTIL, 0L) > now;
    }

    // The last approach and the uncurl travel straight along the lip normal.
    // Check every occupied cell between the two poses, even after payment.
    boolean clearSlide(double dx) {
      return helper.level() == study.level && clearSlide(helper, dx);
    }

    private static boolean clearSlide(Mob helper, double dx) {
      if (!(helper.level() instanceof ServerLevel server) || !Double.isFinite(dx) || Math.abs(dx) > 8) return false;
      var path = helper.getBoundingBox().expandTowards(dx, 0, 0);
      if (!safeBounds(server, path, true) || !server.noCollision(helper, path)) return false;
      // This crawl is level. Require a full top face under every part of the
      // swept belly, including a flank that only just crosses a block edge.
      double feet = Math.rint(path.minY);
      if (Math.abs(feet - path.minY) > 1.0e-6) return false;
      var context = CollisionContext.of(helper);
      for (var floor : BlockPos.betweenClosed(BlockPos.containing(path.minX, feet - 1, path.minZ),
          BlockPos.containing(Math.nextDown(path.maxX), feet - 1, Math.nextDown(path.maxZ)))) {
        if (!server.isInWorldBounds(floor) || !server.hasChunkAt(floor)
            || server.getFluidState(floor).is(FluidTags.LAVA)) return false;
        // Placement support can be taller than the surface an animal stands on (soul sand).
        var shape = server.getBlockState(floor).getCollisionShape(server, floor, context);
        if (!Block.isFaceFull(shape, Direction.UP)) return false;
      }
      return true;
    }

    int contactTicks() {
      return curl.contacts;
    }

    void cancel() {
      curl.cancel();
      var ref = invitations.get(helper);
      if (ref != null && ref.get() == this) invitations.remove(helper);
      var playerRef = invitations.get(caller);
      if (playerRef != null && playerRef.get() == this) invitations.remove(caller);
      if (study.coilOwner.get() == this) study.coilOwner.clear();
    }

    private boolean current(long now) {
      return !curl.finished && study.coilOwner.get() == this && !study.isRemoved()
          && study.volume == curl.prepared && (now == renewed || now == renewed + 1);
    }

    // Renew before each approach step. Once contact starts only tick can renew.
    boolean approach(long now, double dx) {
      var body = helper.getBoundingBox();
      int span = study.span();
      var pos = study.worldPosition;
      double face = pos.getX() + (side == Direction.WEST ? 0 : span);
      double flank = side == Direction.WEST ? body.maxX : body.minX;
      double gap = (flank - face) * side.getStepX();
      double advance = -dx * side.getStepX();
      double y = pos.getY() + 11.5 * span / study.volume.height();
      double z = (body.getCenter().z - pos.getZ()) * SIZE / span;
      if (contactTicks() != 0 || advance <= 0 || advance > gap || gap > 8
          || y < body.minY || y >= body.maxY || z < 6 || z >= 10) {
        cancel();
        return false;
      }
      return reserve(now, dx);
    }

    private boolean reserve(long now, double dx) {
      if (curl.finished) return false;
      var ref = invitations.get(helper);
      var other = ref == null ? null : ref.get();
      var playerRef = invitations.get(caller);
      var active = playerRef == null ? null : playerRef.get();
      if (claimed ? !current(now) || other != this || active != this
          : study.coilReserved(now) || other != null && other.current(now)
              || active != null && active.current(now)) {
        cancel();
        return false;
      }
      if (!(study.level instanceof ServerLevel server) || study.isRemoved()
          || !server.hasChunkAt(study.worldPosition) || helper.level() != server
          || !helper.isAlive() || helper.isBaby() || helper.isPassenger() || helper.isVehicle() || CindercoilSlide.returning(helper) || resting(helper, now)
          || caller.level() != server || !caller.isAlive() || caller.isSpectator()
          || !caller.getAbilities().mayBuild || caller.distanceToSqr(helper) > 64
          || caller.getItemInHand(hand) != offer || !offer.is(Items.CRIMSON_FUNGUS)
          || !study.accessible(server, caller) || !EventHooks.canEntityGrief(server, helper)
          || server.getBlockEntity(study.worldPosition) != study || study.volume != curl.prepared
          || !RegionalChallenge.BROOD.ready(study.volume, side)
          || !study.clearBroodApproach(server, side, true) || !clearSlide(dx) || helper.isInLava()) {
        // Only the active adult can replace its own hold prompt. Rejected candidates stay silent.
        if (claimed && helper instanceof Cindercoil && caller.isAlive() && caller.level() == study.level
            && (caller.getItemInHand(hand) != offer || !offer.is(Items.CRIMSON_FUNGUS)))
          AnvilWork.message(caller, "Cindercoil stopped • Offer fungus at the gold lip again");
        cancel();
        return false;
      }
      if (!claimed) {
        study.coilOwner = new WeakReference<>(this);
        invitations.put(helper, study.coilOwner);
        invitations.put(caller, study.coilOwner);
        claimed = true;
      }
      renewed = now;
      return true;
    }

    boolean tick(long now) {
      if (!reserve(now, 0)) return false;
      // The near flank must reach the lip without pushing the body into the nest.
      var body = helper.getBoundingBox();
      double y = study.worldPosition.getY() + 11.5 * study.span() / study.volume.height();
      if (y < body.minY || y >= body.maxY) {
        cancel();
        return false;
      }
      var contact = new Vec3(side == Direction.WEST ? body.maxX : body.minX, y, body.getCenter().z);
      boolean vented = curl.tick(contact, now);
      if (curl.finished) cancel();
      if (!vented) return false;
      helper.getPersistentData().putLong(REST_UNTIL, now + REST);
      if (!caller.getAbilities().instabuild) offer.shrink(1);
      return true;
    }
  }

  /** One attempt from first contact. Only a true result authorizes spending the offering and charge. */
  static final class CindercoilCurl {
    static final int HOLD = 44;
    private final SpecimenBlockEntity study;
    private final SpecimenVolume prepared;
    private final Direction side;
    private int contacts;
    private long lastTick;
    private boolean finished;

    CindercoilCurl(SpecimenBlockEntity study, Direction side) {
      this.study = study;
      this.prepared = study.volume;
      this.side = side;
    }

    void cancel() {
      finished = true;
    }

    boolean tick(Vec3 contact, long now) {
      if (finished) return false;
      if (study.volume != prepared || !study.canVentBrood(side, contact)
          || contacts > 0 && now != lastTick && now != lastTick + 1) {
        cancel();
        return false;
      }
      if (contacts > 0 && now == lastTick) return false;
      lastTick = now;
      if (++contacts < HOLD) return false;
      cancel();
      var opened = RegionalChallenge.BROOD.release(prepared);
      if (opened == prepared) return false;
      study.update(opened);
      return true;
    }
  }

  private boolean canVentBrood(Direction side, Vec3 contact) {
    if (!(level instanceof ServerLevel server) || isRemoved() || !server.hasChunkAt(worldPosition)
        || server.getBlockEntity(worldPosition) != this || !RegionalChallenge.BROOD.ready(volume, side)
        || !clearBroodApproach(server, side, true) || !accessible(server, null)) return false;
    // The contact point on the animal must touch the outer face of the bright lip.
    int n = span();
    double face = worldPosition.getX() + (side == Direction.WEST ? 0 : n);
    double gap = (contact.x - face) * side.getStepX();
    double y = (contact.y - worldPosition.getY()) * volume.height() / n;
    double z = (contact.z - worldPosition.getZ()) * SIZE / n;
    return gap >= 0 && gap <= 1.0 / 32 && y >= 11 && y < 12 && z >= 6 && z < 10
        && volume.material(cell(side == Direction.WEST ? 0 : 15, 11, (int) z)) == Material.ROCK;
  }

  // Leave a two-block-high approach immediately outside the entire gold lip.
  // A large study can straddle two columns even when the clicked pixel is clear.
  private boolean clearBroodApproach(ServerLevel server, Direction side, boolean animal) {
    int n = span();
    int x = side == Direction.WEST ? -1 : n;
    int y = (volume.physical == null ? 11 * n / volume.height() : (12 * n - 1) / SIZE);
    var from = worldPosition.offset(x, y, 6 * n / SIZE);
    var to = worldPosition.offset(x, y + 1, (10 * n - 1) / SIZE);
    for (var pos : BlockPos.betweenClosed(from, to)) {
      if (!server.isInWorldBounds(pos) || !server.hasChunkAt(pos)
          || !server.getWorldBorder().isWithinBounds(pos) || !server.getBlockState(pos).isAir())
        return false;
      // A curl wraps the full lip. Check the footing even under its far edge.
      if (animal && pos.getY() == from.getY() && (!server.isInWorldBounds(pos.below())
          || server.getFluidState(pos.below()).is(FluidTags.LAVA)))
        return false;
    }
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
          || (eye.x-hit.getLocation().x)*side.getStepX() <= 0 || !clearBroodApproach(server, side, false))) {
        AnvilWork.message(p,"Clear two blocks beside an open gold lip");
        return;
      }
      update(bed.release(volume));
      server.playSound(null,worldPosition,SoundEvents.AMETHYST_BLOCK_CHIME,SoundSource.BLOCKS,1F,.65F);
      AnvilWork.message(p,hint());
      return;
    }
    if (held.is(Items.HONEYCOMB) && RegionalChallenge.AMBER.ready(volume)) {
      AnvilWork.message(p, Sapwing.invite(p, hand, this)
          ? "Keep holding the honeycomb through both pulls"
          : "A rested Sapwing needs a nearby log and a clear flight to the resin");
      return;
    }
    if (held.is(Items.CRIMSON_FUNGUS) && challenge == RegionalChallenge.BROOD) {
      var side = hit.getDirection();
      if (!challenge.ready(volume)) {
        AnvilWork.message(p, hint());
      } else if (!challenge.ready(volume, side) || !RegionalChallenge.broodLip(i, side)
          || first.getDirection() != side || target(first) != i
          || (eye.x - hit.getLocation().x) * side.getStepX() <= 0) {
        boolean west = challenge.ready(volume, Direction.WEST);
        boolean east = challenge.ready(volume, Direction.EAST);
        AnvilWork.message(p, "Offer fungus at " + (west && east ? "either gold lip"
            : west ? "the west gold lip" : "the east gold lip"));
      } else {
        AnvilWork.message(p, Cindercoil.invite(p, hand, this, side, i)
            ? "Keep holding the fungus until the Cindercoil vents the nest"
            : "No Cindercoil available • You keep the fungus");
      }
      return;
    }
    if (challenge == RegionalChallenge.STARFALL && challenge.ready(volume)
        && player.getMainHandItem().isEmpty() && player.getOffhandItem().isEmpty()) {
      if (eye.distanceTo(first.getLocation()) > player.blockInteractionRange()
          || first.getDirection() != Direction.UP || hit.getDirection() != Direction.UP
          || target(first) != i) return;
      var socket = RegionalChallenge.starSocket(i);
      var invitation = new StarfallInvitation(this);
      if (socket != null) {
        invitation.redirect(socket);
        AnvilWork.message(p, hint());
      } else if (!RegionalChallenge.starPad(i) || volume.arrival() == null) {
        AnvilWork.message(p, hint());
      } else if (!player.getAbilities().instabuild) {
        AnvilWork.message(p, "Orbit ray needed • Choose another socket to redirect");
      } else if (!invitation.confirm()) {
        AnvilWork.message(p, "Flight blocked • Clear the dotted path or choose another socket");
      } else {
        server.playSound(null, worldPosition, SoundEvents.AMETHYST_BLOCK_CHIME,
            SoundSource.BLOCKS, 1F, .65F);
        AnvilWork.message(p, hint());
      }
      return;
    }
    // Keep the Creative shortcut available for puzzle testing.
    if (challenge != null && challenge != RegionalChallenge.STARFALL
        && player.getAbilities().instabuild && held.isEmpty()
        && player.getOffhandItem().isEmpty() && challenge.ready(volume, hit.getDirection())) {
      if (challenge == RegionalChallenge.AMBER && landingOwner != null
          && landingOwner.current(server.getGameTime())) return;
      if (challenge == RegionalChallenge.BROOD) {
        if (coilReserved(server.getGameTime())) return;
        var side = hit.getDirection();
        if (!player.getMainHandItem().isEmpty() || !RegionalChallenge.broodLip(i, side)
            || first.getDirection() != side || target(first) != i
            || (eye.x - hit.getLocation().x) * side.getStepX() <= 0) {
          AnvilWork.message(p, hint());
          return;
        }
        if (!clearBroodApproach(server, side, false)) {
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
