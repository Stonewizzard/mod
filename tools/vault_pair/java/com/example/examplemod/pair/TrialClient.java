package com.example.examplemod.pair;

import static net.minecraft.world.InteractionHand.MAIN_HAND;

import com.example.examplemod.ExampleMod;
import com.example.examplemod.VaultContent;
import com.example.examplemod.VaultSmith;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import net.minecraft.client.Minecraft;
import net.minecraft.commands.arguments.EntityAnchorArgument;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.protocol.game.ServerboundPunchPacket;
import net.minecraft.world.item.Items;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import org.lwjgl.sdl.SDLVideo;
import org.lwjgl.system.MemoryStack;

/** Each client uses its normal multiplayer interaction controller over its own TCP connection. */
@EventBusSubscriber(modid = ExampleMod.MODID, value = Dist.CLIENT)
public final class TrialClient {
  private static final int STAGE = Integer.getInteger("pair.stage", 0);
  private static final boolean RECORD = Boolean.getBoolean("pair.record");
  private static final BlockPos DOOR = new BlockPos(7, 100, 14);
  private static boolean joined, signaled, used;
  private static int grounded, lastAttack = -100;
  private static VaultSmith.Phase view;

  private static void checkWindow(long handle, int left) {
    try (var stack = MemoryStack.stackPush()) {
      var x = stack.mallocInt(1);
      var y = stack.mallocInt(1);
      if (!SDLVideo.SDL_GetWindowPosition(handle, x, y) || x.get(0) != left || y.get(0) != 180
          || !SDLVideo.SDL_GetWindowSizeInPixels(handle, x, y) || x.get(0) != 640 || y.get(0) != 360)
        throw new IllegalStateException("Expected a 640x360 Minecraft window at " + left + ",180");
    }
  }

  @SubscribeEvent
  public static void tick(ClientTickEvent.Post event) {
    if (STAGE == 0) return;
    var mc = Minecraft.getInstance();
    var p = mc.player;
    if (p == null || mc.level == null || mc.gameMode == null) {
      if (joined && mc.level == null) mc.stop();
      return;
    }
    boolean owner = p.getPlainTextName().equals("VaultOwner");
    int left = owner ? 0 : 640;
    if (!joined) {
      if (mc.isLocalServer() || mc.getSingleplayerServer() != null) throw new IllegalStateException("Expected multiplayer");
      if (RECORD && !SDLVideo.SDL_SetWindowPosition(mc.getWindow().handle(), left, 180))
        throw new IllegalStateException("Could not position the Minecraft window");
      joined = true;
      System.out.printf("PAIR_CONNECTED stage=%d user=%s uuid=%s%n", STAGE, p.getPlainTextName(), p.getUUID());
    }
    Path armed = Path.of(System.getProperty("pair.ready"));
    if (mc.gui.screen() != null || !Files.exists(armed)) return;
    var found = mc.level.getEntitiesOfClass(VaultSmith.class, new AABB(DOOR).inflate(16));
    if (found.size() != 1) return;
    var smith = found.getFirst();
    if (!used) {
      if (!p.getInventory().getItem(0).is(VaultContent.SEAL.get())
          || !mc.level.getBlockState(DOOR).is(VaultContent.PEDESTAL.get())
          || p.position().distanceToSqr(Vec3.atBottomCenterOf(DOOR.above())) > 5 || !p.onGround()) {
        grounded = 0;
        return;
      }
      if (++grounded < 8) return;
      Path signal = Path.of(armed + ".visitor");
      if (!signaled && (!owner || RECORD)) {
        if (RECORD) checkWindow(mc.getWindow().handle(), left);
        try {
          Files.createFile(owner ? Path.of(armed + ".owner") : signal);
        } catch (IOException e) {
          throw new IllegalStateException("Unable to signal client readiness", e);
        }
        signaled = true;
      }
      if (RECORD && !Files.exists(Path.of(armed + ".recording"))) return;
      if (owner ? !Files.exists(signal) : smith.phase() == VaultSmith.Phase.DORMANT) return;
      p.getInventory().setSelectedSlot(0);
      mc.gameMode.useItemOn(p, MAIN_HAND,
          new BlockHitResult(Vec3.atBottomCenterOf(DOOR.above()), Direction.UP, DOOR, false));
      p.swing(MAIN_HAND, p.getMainHandItem().getInteractAnimation(), false);
      used = true;
      grounded = 0;
      System.out.println("PAIR_USED_SEAL " + smith.phase());
      return;
    }
    if (RECORD) {
      // Watch the warning from the pedestal, both combatants from the flank, and the core up close.
      boolean far = p.getZ() - smith.getZ() > 7;
      boolean flank = !far && Math.abs(p.getX() - smith.getX()) > 1;
      p.lookAt(EntityAnchorArgument.Anchor.EYES, smith.position().add(0, far ? .8 : 2, flank ? 1.1 : 0));
      if (view != smith.phase()) {
        view = smith.phase();
        System.out.printf("PAIR_VIEW %s %d%n", view, System.currentTimeMillis());
      }
    }
    if (STAGE != 2) return;
    p.getInventory().setSelectedSlot(1);
    if (smith.phase() != VaultSmith.Phase.EXPOSED || !p.onGround()
        || p.position().distanceToSqr(smith.position().add(0, 0, 3)) >= .25) {
      grounded = 0;
      return;
    }
    if (++grounded >= 4 && p.getMainHandItem().is(Items.NETHERITE_SWORD)
        && p.tickCount - lastAttack >= 16 && p.getAttackStrengthScale(0) >= .99f) {
      mc.gameMode.attack(p, smith);
      p.swing(MAIN_HAND, p.getMainHandItem().getAttackAnimation(), false);
      p.connection.send(ServerboundPunchPacket.INSTANCE);
      lastAttack = p.tickCount;
      System.out.println("PAIR_SWING " + smith.getHealth());
    }
  }
}
