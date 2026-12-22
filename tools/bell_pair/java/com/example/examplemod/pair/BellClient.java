package com.example.examplemod.pair;

import static com.example.examplemod.pair.BellTrip.*;
import static net.minecraft.world.InteractionHand.MAIN_HAND;

import com.example.examplemod.*;
import java.io.IOException;
import java.nio.file.Files;
import java.util.Locale;
import net.minecraft.client.Minecraft;
import net.minecraft.core.Direction;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameType;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.ExtractLevelRenderStateEvent;
import net.neoforged.neoforge.client.event.FlipFrameEvent;

/** Two Survival clients. Every use is the current Minecraft crosshair hit. */
@EventBusSubscriber(modid = ExampleMod.MODID, value = Dist.CLIENT)
public final class BellClient {
  private static boolean joined, running, loaded, settled, empty;
  private static String cue = "", sent = "";
  private static int age, frames, hold;
  private static ItemStack input, result;

  private static void require(boolean ok, String message) {
    if (!ok) throw new IllegalStateException("BELL_CLIENT_FAIL " + cue + ": " + message);
  }

  // Sample the synchronized process at extraction, then count the frame only when presented.
  private record Frame(int phase, int remaining, ItemStack target) {}
  private static Frame pending;

  @SubscribeEvent
  public static void extract(ExtractLevelRenderStateEvent e) {
    if (!running) return;
    var bell = e.getLevel().getBlockEntity(BED) instanceof WorkshopBlockEntity be ? be : null;
    if (LATE && !BellArrival.observe(e, bell) || bell == null) return;
    var p = bell.process();
    if (p.phase == WorkshopProcess.TREAT)
      require(e.getRenderState().blockEntityRenderStates.stream().anyMatch(s -> BED.equals(s.blockPos)),
          "Bell absent from the active render state");
    pending = new Frame(p.phase, p.ticks, p.target.copy());
  }

  @SubscribeEvent
  public static void flip(FlipFrameEvent e) throws IOException {
    if (LATE && running) BellArrival.presented(frames + 1);
    var frame = pending;
    if (frame == null) return;
    pending = null;
    var target = frame.target;
    var rolls = ArtifactModifiers.read(target);
    System.out.printf("BELL_FRAME %d %d %d %d %d%n", ++frames, System.currentTimeMillis(),
        frame.phase, frame.remaining, rolls.size());
    if (frame.phase == WorkshopProcess.TREAT) {
      require(loaded && !settled && frame.remaining > 0 && rolls.size() == 1, "Unexpected active frame");
      if (result == null) {
        require(target.is(input.getItem()) && ArtifactModifiers.read(input).contains(rolls.getFirst())
            && ComponentWork.state(target).getIntOr("Actions", 0) == 1
            && ComponentWork.recovered(input).equals(ComponentWork.recovered(target)), "Wrong annulment");
        result = target;
      }
      require(ItemStack.matches(result, target), "Result changed during the ring");
    } else {
      require(frame.phase == WorkshopProcess.IDLE && frame.remaining == 0, "Wrong idle phase");
      if (target.isEmpty()) {
        if (settled) empty = true;
      } else if (result == null) {
        require(ItemStack.matches(input, target), "Wrong loaded tip");
        loaded = true;
      } else {
        require(ItemStack.matches(result, target), "Wrong settled tip");
        settled = true;
      }
    }
  }

  private static void ack(String name) throws IOException {
    System.out.printf("BELL_ACK %s %s%n", cue, name);
    Files.createFile(flag("." + cue + "." + name));
    sent = cue;
  }

  @SubscribeEvent
  public static void tick(ClientTickEvent.Post event) throws IOException {
    if (STAGE != 1) return;
    var mc = Minecraft.getInstance();
    var p = mc.player;
    if (p == null || mc.level == null || mc.gameMode == null) {
      if (joined && mc.level == null) mc.stop();
      return;
    }
    String name = p.getPlainTextName();
    boolean first = name.equals(A);
    if (!joined) {
      require((first || name.equals(B)) && !mc.isLocalServer() && mc.getSingleplayerServer() == null,
          "Expected a paired multiplayer client");
      if (RECORD) BellView.position(mc);
      joined = true;
      System.out.printf("PAIR_CONNECTED stage=%d user=%s uuid=%s%n", STAGE, name, p.getUUID());
    }
    if (mc.gui.screen() != null || !Files.exists(flag(""))) return;
    String step = Files.readString(flag(""));
    if (!step.equals(cue)) {
      cue = step;
      age = 0;
    }
    require(++age <= 900 || !running, "Timed out waiting for synchronized state or input");
    if (!(mc.level.getBlockEntity(BED) instanceof WorkshopBlockEntity bell)
        || !bell.formed() || bell.kind() != WorkshopKind.BELL || bell.front() != Direction.SOUTH
        || mc.gameMode.getPlayerMode() != GameType.SURVIVAL || !p.onGround()
        || p.position().distanceToSqr(stand(name)) > .000001) {
      if (LATE && !first && sent.equals("BUSY") && !BellArrival.home()) return;
      require(!running, "Lost the grounded stance or formed Bell");
      return;
    }
    var work = bell.process();
    boolean acted = sent.equals(step);
    boolean sneak = !acted && (first ? step.equals("CONFIRM") : step.equals("REFUSE"));
    // KeyboardInput and LocalPlayer.sendChanges handle both the press and release.
    mc.options.keyShift.setDown(sneak);
    String view = switch (step) {
      case "LOAD" -> first ? step : "WATCH";
      case "PREVIEW" -> first ? step : "WATCH";
      case "REFUSE" -> step;
      case "CONFIRM" -> sneak ? step : "WATCH";
      case "BUSY" -> !first && !acted && work.phase == WorkshopProcess.TREAT
          && work.ticks <= WorkshopProcess.BELL_TICKS - 8 ? step : "WATCH";
      case "WATCH" -> settled && ++hold >= 8 ? "RACE" : "WATCH";
      case "RACE", "DONE" -> step;
      default -> throw new IllegalArgumentException(step);
    };
    if (!BellView.look(mc, view, !first && step.equals("REFUSE")) || acted
        || p.isShiftKeyDown() != sneak || p.isCrouching() != sneak) return;
    if (!running) {
      if (!BellView.recording(mc)) return;
      input = tip();
      running = true;
      age = 0;
    }
    if (AnvilExperience.available(p) != (first ? 27 : 11) || !p.getOffhandItem().isEmpty()) return;
    var hand = p.getMainHandItem();
    int count = p.getInventory().countItem(input.getItem());
    if (step.equals("DONE")) {
      boolean mine = Files.exists(flag(".winner." + name));
      if (!empty || !work.target.isEmpty() || count != (mine ? 1 : 0)
          || !ItemStack.matches(mine ? result : ItemStack.EMPTY, hand)
          || !mc.level.getEntitiesOfClass(ItemEntity.class, AREA, d -> d.getItem().is(input.getItem())).isEmpty()) return;
      ack(name);
      return;
    }
    if (step.equals("LOAD")) {
      if (!first || age < 12 || !ItemStack.matches(input, hand) || !work.target.isEmpty()) return;
    } else {
      if (!hand.isEmpty() || count != 0) return;
      switch (step) {
        case "PREVIEW", "REFUSE", "CONFIRM" -> {
          if (first == step.equals("REFUSE") || !loaded || !ItemStack.matches(input, work.target)) return;
        }
        case "BUSY" -> { if (!view.equals(step) || result == null) return; }
        case "WATCH" -> { if (!view.equals("RACE") || !ItemStack.matches(result, work.target)) return; }
        // The other client's retrieval may already have reached this client. Send both uses.
        case "RACE" -> require(sent.equals("WATCH") && work.phase == WorkshopProcess.IDLE, "Early race");
      }
    }
    var port = switch (step) {
      case "PREVIEW", "REFUSE", "CONFIRM" -> WorkshopPort.PULL;
      default -> WorkshopPort.TARGET;
    };
    if (!(mc.hitResult instanceof BlockHitResult hit) || hit.getType() != HitResult.Type.BLOCK
        || WorkshopTests.aimedControl(bell, hit) != port) return;
    double distance = hit.getLocation().distanceTo(p.getEyePosition());
    require(distance <= 4.5 && distance <= p.blockInteractionRange(), "Control outside Survival reach");
    if (step.equals("WATCH")) {
      // Both players must have presented the settled result and aimed at the stump before release.
      ack(name);
      return;
    }
    System.out.printf(Locale.ROOT, "BELL_HIT %s %s %s %.5f %b%n", step, name, port, distance, sneak);
    require(mc.gameMode.useItemOn(p, MAIN_HAND, hit).consumesAction(), "Crosshair hit rejected locally");
    p.swing(MAIN_HAND, hand.getInteractAnimation(), false);
    mc.options.keyShift.setDown(false);
    sent = step;
    System.out.printf("BELL_USE %s %s%n", step, name);
  }
}
