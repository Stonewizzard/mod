package com.example.examplemod.client;

import com.example.examplemod.*;
import com.google.gson.Gson;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.function.Consumer;
import net.minecraft.commands.arguments.EntityAnchorArgument;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameType;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;

/** Disposable Survival fixture. After setup only the player's viewing direction is controlled here. */
final class RealmStanceQa implements Consumer<ServerTickEvent.Pre> {
  private static RealmStanceQa active;
  private final ServerPlayer player;
  private final WorkshopBlockEntity altar;
  private final Vec3 base, stance;
  private final ItemStack input = StrengthViseTests.target();
  private final ItemStack[] outputs = new ItemStack[2];
  private final int[] ticks = new int[2];
  private final List<Hit> hits = new ArrayList<>();
  private final Consumer<PlayerInteractEvent.RightClickBlock> recorder = this::click;
  private boolean monitoring;
  private int sampled, published;
  private String error = "";

  private record Hit(String realm, String action, String cell, String face, String control,
                     boolean crouched, double distance, int xp, long gameTime) {}
  private record Report(List<Hit> hits, int[] ticks, int sampled, List<String> inventory, String error) {}

  static BlockPos mark(ServerPlayer player, BlockPos origin, String mark) {
    if (mark.equals("setup")) {
      active = new RealmStanceQa(player,origin);
      return null;
    }
    return active.aim(mark);
  }

  private RealmStanceQa(ServerPlayer player, BlockPos origin) {
    this.player = player;
    var level = player.level();
    altar = WorkshopPattern.build(level,origin,Direction.SOUTH,WorkshopKind.INFLUENCE,0);
    base = Vec3.atBottomCenterOf(origin);
    stance = base.add(0,0,4.375);
    player.setGameMode(GameType.SURVIVAL);
    player.getInventory().clearContent();
    for (int i=0; i<2; i++) player.getInventory().setItem(i,input.copy());
    player.inventoryMenu.broadcastChanges();
    if (!player.teleportTo(level,stance.x,stance.y,stance.z,Set.of(),180,-4,true))
      throw new IllegalStateException("Could not establish the initial altar stance");
  }

  private BlockPos aim(String mark) {
    if (!monitoring) {
      monitoring = true;
      NeoForge.EVENT_BUS.addListener(ServerTickEvent.Pre.class,this);
      NeoForge.EVENT_BUS.addListener(PlayerInteractEvent.RightClickBlock.class,recorder);
    }
    int side = switch (mark) {
      case "target", "collect" -> 0;
      case "nether" -> -1;
      case "end" -> 1;
      default -> throw new IllegalArgumentException(mark);
    };
    // Face centers of the seal and the two recessed luminous buttons, in model sixteenths.
    var point = side == 0 ? base.add(0,14.5/16,8./16) : base.add(side*15./16,9./16,7./16);
    player.lookAt(EntityAnchorArgument.Anchor.EYES,point);
    return altar.getBlockPos().offset(side,0,0);
  }

  private void check(boolean ok, String cause) {
    if (!ok && error.isEmpty()) error = cause + " after " + hits.size() + " clicks";
  }

  // Observe actual main-hand use packets on the integrated server. Never synthesize a hit.
  private void click(PlayerInteractEvent.RightClickBlock event) {
    if (event.getEntity() != player || event.getHand() != InteractionHand.MAIN_HAND) return;
    int n = hits.size(), choice = n/5, step = n%5;
    if (choice >= 2) {
      check(false,"Unexpected extra use");
      return;
    }
    var hit = event.getHitVec();
    var cell = hit.getBlockPos().subtract(altar.getBlockPos());
    var control = WorkshopTests.aimedControl(altar,hit);
    double distance = player.getEyePosition().distanceTo(hit.getLocation());
    int side = step == 0 || step == 4 ? 0 : (choice == 0 ? -1 : 1)*(step == 2 ? -1 : 1);
    check(cell.equals(new BlockPos(side,0,0)) && control == (side == 0 ? WorkshopPort.FRAME
        : side < 0 ? WorkshopPort.LEFT : WorkshopPort.RIGHT),"Wrong control or cell");
    check(distance <= 4.5 && distance <= player.blockInteractionRange(),"Hit outside Survival reach");
    check(player.isShiftKeyDown() == (step == 2 || step == 3),"Wrong stance on use");
    check(player.getMainHandItem().isEmpty() == (step != 0),"Wrong item on use");
    var p = altar.process();
    check(p.phase == WorkshopProcess.IDLE && p.ticks == 0,"Clicked while busy");
    if (step == 4) check(ticks[choice] == 50 && ItemStack.matches(outputs[choice],p.target),"Premature collection");
    else if (step != 0) check(ItemStack.matches(input,p.target) && (step == 1 || p.choice == choice),
        "Changed stack or preview before confirmation");
    hits.add(new Hit(ModifierInfluence.choice(choice).name(),
        List.of("load","preview","wrong","confirm","collect").get(step),cell.toShortString(),
        hit.getDirection().name(),control.name(),player.isShiftKeyDown(),distance,
        AnvilExperience.available(player),player.level().getGameTime()));
  }

  @Override public void accept(ServerTickEvent.Pre event) {
    var clock = event.getServer().tickRateManager();
    check(player.onGround() && player.position().distanceToSqr(stance) < .000001
        && player.gameMode.getGameModeForPlayer() == GameType.SURVIVAL && altar.formed()
        && !clock.isFrozen() && clock.tickrate() == 20,"Lost stance, altar, Survival mode or live clock");
    check(AnvilExperience.available(player) == 25,"XP changed");
    sampled++;
    int n = hits.size(), choice = n/5, step = n%5;
    var p = altar.process();
    if (step == 4) {
      if (p.phase == WorkshopProcess.TREAT) {
        if (ticks[choice] == 0) {
          // Frame both kingdoms from the same feet on the first active tick.
          player.lookAt(EntityAnchorArgument.Anchor.EYES,new Vec3(base.x,player.getEyeY()+.34,base.z));
          outputs[choice] = p.target.copy();
          check(p.target.is(input.getItem()) && p.target.getCount() == 1
              && ComponentWork.recovered(input).equals(ComponentWork.recovered(p.target))
              && ComponentInfluences.current(p.target) == ModifierInfluence.choice(choice)
              && ComponentWork.state(p.target).getIntOr("Actions",0) == 1
              && !ComponentInfluences.can(p.target,ModifierInfluence.NETHER)
              && !ComponentInfluences.can(p.target,ModifierInfluence.END),"Expected one permanent influence");
        }
        check(p.choice == choice && p.duration == 50 && p.ticks == 50-ticks[choice],"Wrong countdown");
        ticks[choice]++;
      } else check(p.phase == WorkshopProcess.IDLE && p.ticks == 0 && ticks[choice] == 50,"Incomplete animation");
      check(outputs[choice] != null && ItemStack.matches(outputs[choice],p.target),"Changed output");
    } else {
      check(p.phase == WorkshopProcess.IDLE && p.ticks == 0,"Unexpected action");
      check(step == 0 ? p.target.isEmpty() : ItemStack.matches(input,p.target),"Unexpected altar stack");
      check(step < 2 || p.choice == choice,"Wrong button changed the preview");
    }
    var inv = player.getInventory();
    for (int slot=0; slot<inv.getContainerSize(); slot++) {
      var want = slot >= 2 ? ItemStack.EMPTY : n <= 5*slot ? input : n >= 5*(slot+1) ? outputs[slot] : ItemStack.EMPTY;
      check(want != null && ItemStack.matches(want,inv.getItem(slot)),"Unexpected inventory");
    }
    if (n != published || !error.isEmpty()) publish();
    if (n == 10 || !error.isEmpty()) {
      NeoForge.EVENT_BUS.unregister(recorder);
      NeoForge.EVENT_BUS.unregister(this);
    }
  }

  private void publish() {
    published = hits.size();
    var inventory = new ArrayList<String>();
    for (int i=0; i<2; i++) {
      var stack = player.getInventory().getItem(i);
      inventory.add(stack.isEmpty() ? "EMPTY" : ComponentInfluences.current(stack).name());
    }
    var report = new Report(hits,ticks,sampled,inventory,error);
    var dir = Path.of(System.getProperty("examplemod.clientQaDirectory","build/client-qa"));
    try {
      var file = Files.writeString(dir.resolve("realm-stance.tmp"),new Gson().toJson(report));
      Files.move(file,dir.resolve("realm-stance.json"),StandardCopyOption.REPLACE_EXISTING,StandardCopyOption.ATOMIC_MOVE);
    } catch (IOException e) {
      throw new UncheckedIOException(e);
    }
  }
}
