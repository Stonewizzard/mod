package com.example.examplemod.pair;

import static com.example.examplemod.pair.Trip.*;
import static net.minecraft.world.InteractionHand.MAIN_HAND;

import com.example.examplemod.*;
import java.io.IOException;
import java.nio.file.Files;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.protocol.game.ServerboundPunchPacket;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;

@EventBusSubscriber(modid = ExampleMod.MODID, value = Dist.CLIENT)
public final class SpindleClient {
  private static final boolean RECORD = Boolean.getBoolean("pair.record");
  private static boolean joined;
  private static String last = "", waiting = "";
  private static int grounded;
  private static SpindleCocoon shell;

  private static void use(Minecraft mc, BlockPos pos, Vec3 hit, int slot) {
    var p = mc.player;
    p.getInventory().setSelectedSlot(slot);
    var face = pos.equals(BANK) ? Direction.NORTH : pos.equals(BED) ? Direction.UP : Direction.SOUTH;
    mc.gameMode.useItemOn(p, MAIN_HAND, new BlockHitResult(hit, face, pos, false));
    p.swing(MAIN_HAND, p.getMainHandItem().getInteractAnimation(), false);
  }

  @SubscribeEvent
  public static void tick(ClientTickEvent.Post event) throws IOException {
    if (STAGE == 0) return;
    var mc = Minecraft.getInstance();
    var p = mc.player;
    if (p == null || mc.level == null || mc.gameMode == null) {
      if (joined && mc.level == null) mc.stop();
      return;
    }
    var name = p.getPlainTextName();
    if (!joined) {
      if (mc.isLocalServer() || mc.getSingleplayerServer() != null) throw new IllegalStateException("Expected multiplayer");
      if (RECORD) SpindleView.position(mc);
      joined = true;
      System.out.printf("PAIR_CONNECTED stage=%d user=%s uuid=%s%n", STAGE, name, p.getUUID());
    }
    if (mc.gui.screen() != null || !Files.exists(flag(""))) return;
    String step = Files.readString(flag(""));
    if (RECORD && !SpindleView.frame(mc, step, step.equals(last))) return;
    var inv = p.getInventory();
    if (step.equals(last) || !inv.getItem(0).is(RunicContent.ROD.get())
        || !(mc.level.getBlockEntity(BANK) instanceof AncientAnvilBlockEntity bank)
        || !(mc.level.getBlockEntity(BED) instanceof WorkshopBlockEntity bed)) return;
    // A teleport acknowledgement must precede the corresponding use packet.
    if (!step.equals("PAUSED") && !step.equals("PICKED") && !step.equals("ATTACK")) {
      if (!step.equals(waiting) || !p.onGround() || p.position().distanceToSqr(stand(step, name)) > .04) {
        grounded = 0;
        waiting = step;
        return;
      }
      if (++grounded < 8) return;
    }
    boolean first = name.equals(A);
    var tool = bed.process();
    var center = aim("LOAD");
    switch (step) {
      case "LINK" -> use(mc, BANK, aim(step), 0);
      case "LOAD" -> {
        if (!first || !inv.getItem(1).is(ExampleMod.ARCHAEOLOGY_DRILL.get())) return;
        use(mc, BED, center, 1);
      }
      case "LOOSE" -> use(mc, LAMP, aim(step), 0);
      case "MEND" -> use(mc, BUTTON, aim(step), 0);
      case "PAUSED", "SEALED", "PICKED" -> {
        if (bank.storedExperience() != 3 || AnvilExperience.available(p) != (first ? 27 : 11)
            || !RunicLink.read(inv.getItem(0)).pos().equals(BANK)) return;
        var found = mc.level.getEntitiesOfClass(SpindleCocoon.class, AREA);
        if (step.equals("PICKED")) {
          var mine = Files.exists(flag(".winner." + name));
          if (inv.countItem(ExampleMod.ARCHAEOLOGY_DRILL.get()) != (mine ? 1 : 0)) return;
          if (!found.isEmpty() || tool.cocoon || !tool.target.isEmpty()
              || !mc.level.getEntitiesOfClass(net.minecraft.world.entity.item.ItemEntity.class, AREA,
                  e -> e.getItem().is(ExampleMod.ARCHAEOLOGY_DRILL.get())).isEmpty()) return;
        } else {
          if (tool.target.getDamageValue() != 7 || inv.countItem(ExampleMod.ARCHAEOLOGY_DRILL.get()) != 0) return;
          if (step.equals("PAUSED")) {
            if (tool.ticks != 120 || bed.formed() || !found.isEmpty()) return;
          } else {
            if (!tool.cocoon || tool.ticks != 0 || found.size() != 1) return;
            inv.setSelectedSlot(2);
            shell = found.getFirst();
            if (!p.getMainHandItem().isEmpty() || !p.isWithinAttackRange(ItemStack.EMPTY, shell.getBoundingBox(), 0)) return;
          }
        }
        System.out.printf("PAIR_OBSERVED %s shell=%s drills=%d%n", step,
            found.isEmpty() ? "-" : found.getFirst().getUUID(), inv.countItem(ExampleMod.ARCHAEOLOGY_DRILL.get()));
        Files.createFile(flag("." + step + "." + name));
      }
      case "ATTACK" -> {
        // Both clients have already seen the same in-range shell. The losing client still
        // sends its original attack if the first opening's removal arrived in the meantime.
        mc.gameMode.attack(p, shell);
        p.swing(MAIN_HAND, p.getMainHandItem().getAttackAnimation(), false);
        p.connection.send(ServerboundPunchPacket.INSTANCE);
        System.out.printf("PAIR_SENT shell=%s id=%d%n", shell.getUUID(), shell.getId());
        use(mc, BED, center, 2); // Ordered after the attack on the same TCP connection.
      }
      default -> { return; }
    }
    last = step;
    System.out.println("PAIR_ACTION " + step);
  }
}
