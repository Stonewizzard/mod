package com.example.examplemod;

import static com.example.examplemod.SpecimenVolume.*;

import com.google.gson.JsonObject;
import java.util.BitSet;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.component.DataComponents;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

/** Native QA only. Supplies a disposable floor, a copy of a live Creative stack and camera
 * positions. Only native item use places the study or modifies its cuts. */
public final class GeodeGalleryFixture {
  private GeodeGalleryFixture() {}

  private record View(long id, Vec3 eye, Vec3 target, boolean flying, PhysicalGeodeRoute route,
                      BitSet preview, BitSet expected, String error) {}
  private static volatile View view;
  private static BlockPos at;
  private static ItemStack template;
  private static Cruncher helper;

  public static void command(ServerPlayer player, JsonObject command, ItemStack creative) {
    long id = command.get("id").getAsLong();
    String step = command.get("step").getAsString();
    int n = command.get("span").getAsInt();
    if (step.equals("floor")) {
      if (helper!=null) { helper.discard(); helper=null; }
      if (at == null) {
        at = player.blockPosition().above(6);
        for (int x = -10; x <= 12; x++)
          for (int z = -10; z <= 12; z++)
            player.level().setBlockAndUpdate(at.offset(x, -1, z), Blocks.STONE_BRICKS.defaultBlockState());
      } else if (player.level().getBlockEntity(at) instanceof SpecimenBlockEntity)
        player.level().removeBlock(at, false);
      player.setGameMode(GameType.SURVIVAL);
      template = GeodeItem.sized(creative, n);
      var inv = player.getInventory();
      inv.clearContent();
      inv.setItem(0, template.copy());
      inv.setItem(1, new ItemStack(ExampleMod.ARCHAEOLOGY_DRILL.get()));
      inv.setItem(2, new ItemStack(Items.BRUSH));
      inv.setItem(3, new ItemStack(ExampleMod.ARCHAEOLOGY_HAMMER.get()));
      player.inventoryMenu.broadcastChanges();
    }
    var origin = Vec3.atLowerCornerOf(at);
    var center = origin.add(.5 * n, .46 * n, .5 * n);
    double height = player.getEyeHeight();
    var eye = origin.add(.28 * n, height, -.92 * n);
    boolean flying = false;
    PhysicalGeodeRoute aim = null;
    BitSet preview = null, expected = null;
    if (step.equals("floor")) {
      eye = origin.add(.5, height, -1.8);
      center = origin.add(.5, 0, .5);
    } else if (step.equals("crunch")) {
      if (helper==null) {
        helper=ExampleMod.CRUNCHER.get().create(player.level(),net.minecraft.world.entity.EntitySpawnReason.COMMAND);
        helper.snapTo(at.getX()-4.5,at.getY(),at.getZ()+.5);
        player.level().addFreshEntity(helper);
      }
      eye=origin.add(-1.6,2.7,-4.8);
      center=origin.add(-1.1,.7,.5);
      flying=true;
    } else if (step.equals("crown")) {
      eye = origin.add(.24 * n, 2.18 * n, -.38 * n);
      flying = true;
    } else if (step.equals("aim")) {
      var study = SpecimenBlock.study(player.level(), at);
      if (study == null || study.volume().physical == null) {
        view = new View(id, eye, center, false, null, null, null, "No live physical study");
        return;
      }
      var v = study.volume();
      // Prefer a live linked release. The top-down camera makes the paired preview readable.
      if (v.physical.layout.bed instanceof StratifiedFormation bed && v.layerActive()) {
        for (int i = bed.junctions.nextSetBit(0); i >= 0; i = bed.junctions.nextSetBit(i + 1)) {
          if (!v.visibleFrom(i, Direction.UP)) continue;
          var tool = PhysicalGeodeRoute.reefTool(v, i, Direction.UP);
          if (tool == Tool.NONE) continue;
          aim = new PhysicalGeodeRoute(i, Direction.UP, tool);
          flying = true;
          break;
        }
      }
      if (aim == null && v.deposit() == SpecimenVolume.Deposit.ORBIT && !v.layerActive()) {
        aim = PhysicalGeodeRoute.moonstone(v);
        flying = aim != null;
      }
      if (aim == null && !v.layerActive()) {
        aim = mineralContact(v);
        flying = aim != null;
      }
      if (aim == null) aim = fromFloor(player, study, eye);
      if (aim == null) {
        // An axis-aligned approach can reach a high contact hidden from the north.
        aim = PhysicalGeodeRoute.next(v, 0, false);
        flying = true;
      }
      if (aim == null) {
        view = new View(id, eye, center, false, null, null, null, "No assisted opening contact");
        return;
      }
      center = faceCenter(aim.cell(), aim.side());
      if (flying) {
        var d = aim.side();
        eye = center.add(4.1 * d.getStepX(), 4.1 * d.getStepY(), 4.1 * d.getStepZ());
      }
      preview = v.preview(aim.cell(), aim.side(), aim.tool()).cells();
      expected = BitSet.valueOf(v.cuts());
      expected.or(preview);
    } else if (!step.equals("eye")) throw new IllegalArgumentException(step);
    player.getAbilities().mayfly = player.getAbilities().flying = flying;
    player.onUpdateAbilities();
    player.setDeltaMovement(Vec3.ZERO);
    var ray = center.subtract(eye);
    player.connection.teleport(eye.x, eye.y - height, eye.z,
        (float) Math.toDegrees(Math.atan2(-ray.x, ray.z)),
        (float) -Math.toDegrees(Math.atan2(ray.y, Math.hypot(ray.x, ray.z))));
    view = new View(id, eye, center, flying, aim, preview, expected, "");
  }

  private static Vec3 faceCenter(int i, Direction d) {
    return Vec3.atLowerCornerOf(at).add((x(i) + .5 + d.getStepX() * .5) / SIZE,
        (y(i) + .5 + d.getStepY() * .5) / SIZE, (z(i) + .5 + d.getStepZ() * .5) / SIZE);
  }

  // Show a characteristic cut where an ordinary safe recovery route would skip it.
  private static PhysicalGeodeRoute mineralContact(SpecimenVolume v) {
    if (!(v.physical.layout.bed instanceof TerrainFormation || v.physical.layout.bed instanceof MineralFormation))
      return null;
    var side = switch (v.deposit()) {
      case MIRROR, FULGURITE, PETRIFIED -> Direction.NORTH;
      case VOID, REEDED, HONEYCOMB, TUFA, LODESTONE -> Direction.UP;
      default -> null;
    };
    if (side==null) return null;
    var tool = switch (v.deposit()) {
      case FULGURITE -> Tool.HAMMER;
      case VOID, HONEYCOMB -> Tool.BRUSH;
      default -> Tool.DRILL;
    };
    int best=0,chosen=-1;
    for (int i=0;i<v.limit();i++) {
      if (v.material(i)!=Material.ROCK || !v.visibleFrom(i,side)) continue;
      if (tool==Tool.BRUSH && !v.brushTarget(i,side)) continue;
      if (tool==Tool.HAMMER && v.physical.layout.bed.tint[i]!=0xfffc7d) continue;
      if (v.deposit()==Deposit.REEDED && !PhysicalFormation.reed(x(i),z(i))) continue;
      if (v.deposit()==Deposit.TUFA && !PhysicalFormation.pore(i)) continue;
      var shot=v.preview(i,side,tool);
      int count=shot.cells().cardinality();
      if (shot.damage()!=0 || count<=best || tool==Tool.DRILL && shot.equals(v.ordinary(i,side,tool))) continue;
      chosen=i;
      best=count;
    }
    return chosen<0 ? null : new PhysicalGeodeRoute(chosen,side,tool);
  }

  private static PhysicalGeodeRoute fromFloor(ServerPlayer player, SpecimenBlockEntity study, Vec3 eye) {
    var v = study.volume();
    var keys = v.physical.layout.bed.keys;
    for (var d : new Direction[]{Direction.NORTH, Direction.UP})
      for (int i = keys.nextSetBit(0); i >= 0; i = keys.nextSetBit(i + 1)) {
        if (!v.exposed(i, d)) continue;
        var target = faceCenter(i, d);
        if (eye.distanceTo(target) > player.blockInteractionRange()) continue;
        var tool = PhysicalGeodeRoute.reefTool(v, i, d);
        if (tool == Tool.NONE || v.preview(i, d, tool).damage() != 0) continue;
        var hit = player.level().clip(new ClipContext(eye, target.lerp(eye, -.001),
            ClipContext.Block.OUTLINE, ClipContext.Fluid.NONE, player));
        if (hit.getType() == HitResult.Type.BLOCK && hit.getDirection() == d && study.target(hit) == i)
          return new PhysicalGeodeRoute(i, d, tool);
      }
    return null;
  }

  public static void observe(Player player, HitResult result, JsonObject state) {
    var camera = view;
    if (camera == null || player == null) return;
    var s = new JsonObject();
    state.add("gallery", s);
    s.addProperty("id", camera.id());
    s.addProperty("error", camera.error());
    s.addProperty("aligned", player.getEyePosition().distanceToSqr(camera.eye()) < .0001
        && player.getLookAngle().normalize().dot(camera.target().subtract(camera.eye()).normalize()) > .99999);
    s.addProperty("flight", player.getAbilities().flying);
    s.addProperty("ground", player.onGround());
    s.addProperty("survival", !player.isCreative() && !player.isSpectator());
    var held = player.getMainHandItem();
    s.addProperty("template", ItemStack.matches(held, template));
    s.addProperty("empty", held.isEmpty());
    s.addProperty("floor", result instanceof BlockHitResult hit && hit.getBlockPos().equals(at.below())
        && hit.getDirection() == Direction.UP);
    var be = SpecimenBlock.study(player.level(), at);
    s.addProperty("live", be != null && be.hasStudyData());
    if (be == null || !be.hasStudyData()) return;
    var v = be.volume();
    s.addProperty("locked",v.hardened());
    s.addProperty("biting",helper!=null && helper.isCrunching());
    if (helper!=null && camera.route()==null && camera.flying()) s.addProperty("flightRequired",true);
    s.addProperty("span", be.span());
    s.addProperty("width", v.width());
    s.addProperty("height", v.height());
    s.addProperty("physical", v.physical != null);
    if (v.physical == null) return;
    s.addProperty("kind", v.physical.layout.bed.kind);
    s.addProperty("capsActive",v.physical.layout.bed instanceof RolledFormation bed && bed.capped(BitSet.valueOf(v.cuts())));
    s.addProperty("shells", String.join("/", v.shells().stream().map(Enum::name).toList()));
    s.addProperty("deposit", v.deposit().name());
    s.addProperty("active", v.layerActive() && v.activeShell() != null ? v.activeShell().name() : "");
    var data = template.getOrDefault(DataComponents.CUSTOM_DATA, CustomData.EMPTY).copyTag();
    s.addProperty("recipe", data.getStringOr("examplemod:layers", ""));
    s.addProperty("source", data.getStringOr(GeodeShell.UNOPENED, ""));
    s.addProperty("finds", v.findCount());
    s.addProperty("seed", Long.toString(be.findSeed(0)));
    s.addProperty("condition", v.condition());
    s.addProperty("cleared", v.cleared());
    var route = camera.route();
    if (route == null) return;
    s.addProperty("flightRequired", camera.flying());
    s.addProperty("slot", switch (route.tool()) {
      case DRILL -> 2;
      case BRUSH -> 3;
      case HAMMER -> 4;
      default -> -1;
    });
    s.addProperty("tool", route.tool().name());
    s.addProperty("wear", held.getDamageValue());
    s.addProperty("correctTool", Tool.of(ArchaeologyContent.role(held)) == route.tool());
    s.addProperty("ready", !player.getCooldowns().isOnCooldown(held));
    s.addProperty("cell", route.cell());
    s.addProperty("side", route.side().name());
    s.addProperty("matches", BitSet.valueOf(v.cuts()).equals(camera.expected()));
    if (result instanceof BlockHitResult hit && hit.getType() == HitResult.Type.BLOCK
        && be.target(hit) == route.cell() && hit.getDirection() == route.side()) {
      var stroke = v.preview(route.cell(), route.side(), route.tool());
      s.addProperty("distance", player.getEyePosition().distanceTo(hit.getLocation()));
      s.addProperty("safe", stroke.damage() == 0 && stroke.cells().equals(camera.preview()));
      s.addProperty("preview", stroke.cells().cardinality());
      s.addProperty("pulse", v.signalPhase(route.cell()) >= 0);
    }
  }
}
