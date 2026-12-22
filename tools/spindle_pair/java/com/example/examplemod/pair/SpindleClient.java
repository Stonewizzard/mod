package com.example.examplemod.pair;

import static com.example.examplemod.pair.Trip.*;
import static net.minecraft.world.InteractionHand.MAIN_HAND;

import com.example.examplemod.*;
import java.io.IOException;
import java.nio.file.Files;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.entity.state.ItemEntityRenderState;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.protocol.game.ServerboundPunchPacket;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientChatReceivedEvent;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.ExtractLevelRenderStateEvent;
import net.neoforged.neoforge.client.event.FlipFrameEvent;
import net.neoforged.neoforge.event.entity.EntityJoinLevelEvent;

@EventBusSubscriber(modid = ExampleMod.MODID, value = Dist.CLIENT)
public final class SpindleClient {
  private static final boolean RECORD = Boolean.getBoolean("pair.record");
  private static boolean joined;
  private static String last = "", waiting = "";
  private static int grounded;
  private static SpindleCocoon shell;

  // The add packet already supplied the UUID. The stack metadata follows later in the bundle.
  // Both clients saw the shell before either attack, even if the other punch wins first.
  @SubscribeEvent
  public static void arrival(EntityJoinLevelEvent e) {
    if (shell == null || !(e.getEntity() instanceof ItemEntity item)
        || e.getLevel() != Minecraft.getInstance().level) return;
    if (!(e.getLevel().getBlockEntity(BED) instanceof WorkshopBlockEntity bed)) {
      System.out.printf("PAIR_ARRIVAL drop=%s bed=missing%n", item.getUUID());
      return;
    }
    var p = bed.process();
    System.out.printf("PAIR_ARRIVAL drop=%s sealed=%b target=%b%n", item.getUUID(), p.cocoon, !p.target.isEmpty());
  }

  // One sample per extracted game frame. Xvfb can capture a single presentation many times.
  private static ItemStack marked;
  private static String pending;
  private static int frames;
  private static boolean pendingSeal;
  private static int presentedSeal, fence = -1;

  @SubscribeEvent
  public static void restored(ClientChatReceivedEvent.System e) {
    if (!VETO || !e.getMessage().getString().equals(marker(round))) return;
    e.setCanceled(true);
    var level = Minecraft.getInstance().level;
    if (fence != -1 || !(level.getBlockEntity(BED) instanceof WorkshopBlockEntity bed)
        || !bed.process().cocoon || !ItemStack.matches(bed.process().target, marked))
      throw new IllegalStateException("Missing rollback at ordered marker");
    fence = frames;
  }

  @SubscribeEvent
  public static void extract(ExtractLevelRenderStateEvent e) {
    if (OBSERVE_LOAD) LoadingView.extract(e);
    var player = Minecraft.getInstance().player;
    if (marked == null || player == null) return;
    var level = e.getLevel();
    if (!(level.getBlockEntity(BED) instanceof WorkshopBlockEntity bed)) return;
    long now = System.currentTimeMillis();
    var shells = level.getEntitiesOfClass(SpindleCocoon.class, AREA);
    var drops = level.getEntitiesOfClass(ItemEntity.class, AREA, d -> d.getItem().is(marked.getItem()));
    var drop = drops.size() == 1 ? drops.getFirst() : null;
    var state = e.getRenderState();
    boolean visible = bed.formed() && state.blockEntityRenderStates.stream().anyMatch(s -> BED.equals(s.blockPos));
    boolean binding = visible && bed.process().cocoon;
    // ItemEntityRenderer copies this instance's bob offset into its extracted item state.
    boolean item = drop != null && state.entityRenderStates.stream().anyMatch(s ->
        s instanceof ItemEntityRenderState i && i.bobOffset == drop.bobOffs && AREA.contains(i.x, i.y, i.z)
            && !i.isInvisible && i.count == 1 && !i.item.isEmpty());
    var inv = player.getInventory();
    pendingSeal = VETO && binding && ItemStack.matches(bed.process().target, marked)
        && shells.size() == 1 && shells.getFirst() == shell && drops.isEmpty() && inv.countItem(marked.getItem()) == 0;
    pending = "PAIR_FRAME n=" + ++frames + " extractMs=" + now + " tick=" + player.tickCount
        + (REPEAT ? " round=" + round : "")
        + " cue=" + last + " sealed=" + bed.process().cocoon + " target=" + ItemStack.matches(bed.process().target, marked)
        + " shells=" + shells.size() + " drops=" + drops.size() + " dropId=" + (drop == null ? "-" : drop.getUUID())
        + " marked=" + (drop != null && ItemStack.matches(drop.getItem(), marked))
        + " inventory=" + inv.countItem(marked.getItem()) + " slot=" + inv.findSlotMatchingItem(marked)
        + " hand=" + ItemStack.matches(player.getMainHandItem(), marked)
        + (VETO ? " visible=" + visible + " empty=" + bed.process().target.isEmpty() : "")
        + " binding=" + binding + " item=" + item + " overlap=" + (binding && item);
  }

  @SubscribeEvent
  public static void flip(FlipFrameEvent e) throws IOException {
    if (OBSERVE_LOAD) LoadingView.flip();
    if (pending == null) return;
    System.out.println(pending + " flipMs=" + System.currentTimeMillis());
    if (pendingSeal) presentedSeal = frames;
    pending = null;
  }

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
    if (REPEAT) {
      var cue = step.split(":");
      step = cue[0];
      int index = Integer.parseInt(cue[1]);
      if (index != round) marked = null;
      round = index;
      if (step.equals("SEALED") && marked == null) marked = drill(7);
    }
    if ((RECORD || VETO) && STAGE == 3 && marked == null) marked = drill(7);
    if (RECORD && !SpindleView.frame(mc, step, step.equals(last))) return;
    var inv = p.getInventory();
    if (step.equals(last) || !inv.getItem(0).is(RunicContent.ROD.get())
        || !(mc.level.getBlockEntity(BANK) instanceof AncientAnvilBlockEntity bank)
        || !(mc.level.getBlockEntity(BED) instanceof WorkshopBlockEntity bed)) return;
    // A teleport acknowledgement must precede the corresponding use packet.
    if (!step.equals("PAUSED") && !step.equals("PICKED") && !step.equals("ATTACK")
        && !step.equals("VETO") && !step.equals("RESTORED")) {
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
      case "EQUIP" -> {
        if (first) inv.setSelectedSlot(round);
        LoadingView.begin(name);
      }
      case "LOAD" -> {
        if (!first || !inv.getItem(round).is(ExampleMod.ARCHAEOLOGY_DRILL.get())) return;
        if (OBSERVE_LOAD) System.out.printf("PAIR_PLACE round=%d ms=%d%n", round, System.currentTimeMillis());
        use(mc, BED, center, round);
      }
      case "LOOSE" -> use(mc, LAMP, aim(step), 0);
      case "MEND" -> use(mc, BUTTON, aim(step), 0);
      case "PAUSED", "SEALED", "RESTORED", "PICKED" -> {
        if (bank.storedExperience() != 3 * round || AnvilExperience.available(p) != (first ? 27 : 11)
            || !RunicLink.read(inv.getItem(0)).pos().equals(BANK)) return;
        int carried = REPEAT ? (inv.findSlotMatchingItem(marked) >= 0 ? 1 : 0)
            : inv.countItem(ExampleMod.ARCHAEOLOGY_DRILL.get());
        var found = mc.level.getEntitiesOfClass(SpindleCocoon.class, AREA);
        if (step.equals("PICKED")) {
          var mine = Files.exists(flag(".winner." + name));
          if (carried != (mine ? 1 : 0)) return;
          if (!found.isEmpty() || tool.cocoon || !tool.target.isEmpty()
              || !mc.level.getEntitiesOfClass(net.minecraft.world.entity.item.ItemEntity.class, AREA,
                  e -> e.getItem().is(ExampleMod.ARCHAEOLOGY_DRILL.get())).isEmpty()) return;
        } else {
          if (tool.target.getDamageValue() != 7 || carried != 0) return;
          if (step.equals("PAUSED")) {
            if (tool.ticks != 120 || bed.formed() || !found.isEmpty()) return;
          } else {
            if (!tool.cocoon || tool.ticks != 0 || found.size() != 1) return;
            inv.setSelectedSlot(EMPTY_SLOT);
            if (VETO && shell != null && shell != found.getFirst())
              throw new IllegalStateException("Changed shell during veto");
            shell = found.getFirst();
            if (VETO && (presentedSeal == 0 || !ItemStack.matches(tool.target, marked)
                || step.equals("RESTORED") && (fence < 0 || presentedSeal <= fence))) return;
            if (!p.getMainHandItem().isEmpty() || !p.isWithinAttackRange(ItemStack.EMPTY, shell.getBoundingBox(), 0)) return;
          }
        }
        System.out.printf("PAIR_OBSERVED %s shell=%s drills=%d%s%n", step,
            found.isEmpty() ? "-" : found.getFirst().getUUID(), carried,
            VETO && !step.equals("PICKED") ? " frame=" + presentedSeal : "");
        Files.createFile(flag("." + step + "." + name));
      }
      case "VETO", "ATTACK" -> {
        if (VETO && first != step.equals("VETO")) break;
        // Both clients have already seen the same in-range shell. The losing client still
        // sends its original attack if the first opening's removal arrived in the meantime.
        mc.gameMode.attack(p, shell);
        p.swing(MAIN_HAND, p.getMainHandItem().getAttackAnimation(), false);
        p.connection.send(ServerboundPunchPacket.INSTANCE);
        System.out.printf("PAIR_SENT shell=%s id=%d%n", shell.getUUID(), shell.getId());
        // Using the bed would send an extra block update and could mask a failed rollback.
        if (step.equals("ATTACK")) use(mc, BED, center, EMPTY_SLOT);
      }
      default -> { return; }
    }
    last = step;
    System.out.println("PAIR_ACTION " + step);
  }
}
