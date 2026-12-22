package com.example.examplemod.pair;

import static com.example.examplemod.pair.Trip.*;

import com.example.examplemod.WorkshopBlockEntity;
import java.io.IOException;
import java.nio.file.Files;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.client.event.ExtractLevelRenderStateEvent;

/** Compare the selected stack with the submitted hand model before and after placement. */
final class LoadingView {
  private static String viewer, pending;
  private static ItemStack drill;
  private static int frames, stable;
  private static boolean equipped, inHand, onBed;

  static void begin(String name) {
    viewer = name;
    drill = Trip.drill(23);
    frames = stable = 0;
    equipped = false;
  }

  static void extract(ExtractLevelRenderStateEvent e) {
    if (drill == null) return;
    var level = e.getLevel();
    var state = e.getRenderState();
    var owner = level.players().stream().filter(p -> p.getPlainTextName().equals(A)).findFirst().orElseThrow();
    var bed = (WorkshopBlockEntity) level.getBlockEntity(BED);
    boolean bedVisible = bed != null && bed.formed()
        && state.blockEntityRenderStates.stream().anyMatch(s -> BED.equals(s.blockPos));
    boolean target = bed != null && ItemStack.matches(bed.process().target, drill);
    boolean held = ItemStack.matches(owner.getMainHandItem(), drill);
    boolean visible, shown;
    String height = "";
    if (viewer.equals(A)) {
      var hands = state.playerRenderState.firstPersonHandsAndItems;
      visible = state.playerRenderState.hasPlayer && hands.handRenderSelection.renderMainHand;
      shown = ItemStack.matches(hands.mainHandItem, drill) && !hands.mainHandRenderState.isEmpty();
      height = " height=" + hands.mainHandHeight + " oldHeight=" + hands.oldMainHandHeight;
    } else {
      var avatar = state.entityRenderStates.stream().filter(s -> s instanceof AvatarRenderState a && a.id == owner.getId())
          .map(AvatarRenderState.class::cast).findFirst().orElse(null);
      visible = avatar != null && !avatar.isInvisible;
      shown = visible && ItemStack.matches(avatar.getMainHandItemStack(), drill) && !avatar.getMainHandItemState().isEmpty();
    }
    inHand = visible && bedVisible && held && shown && bed.process().target.isEmpty();
    onBed = visible && bedVisible && owner.getMainHandItem().isEmpty() && !shown && target;
    pending = "PAIR_LOAD_FRAME round=" + round + " n=" + ++frames + " tick=" + owner.tickCount
        + " extractMs=" + System.currentTimeMillis() + " handVisible=" + visible + " bedVisible=" + bedVisible
        + " held=" + held + " shown=" + shown + " target=" + target + height;
  }

  static void flip() throws IOException {
    if (pending == null) return;
    System.out.println(pending + " flipMs=" + System.currentTimeMillis());
    pending = null;
    // Only arm placement after both perspectives show the real marked drill.
    // Finish the trace after the hand has lowered and the seated view has settled.
    stable = (equipped ? onBed : inHand) ? stable + 1 : 0;
    if (stable < 4) return;
    Files.createFile(flag((equipped ? ".LOAD." : ".EQUIP.") + viewer));
    if (equipped) drill = null;
    equipped = true;
    stable = 0;
  }
}
