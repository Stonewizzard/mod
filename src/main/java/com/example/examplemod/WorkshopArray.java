package com.example.examplemod;

import java.util.Comparator;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.ProblemReporter;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.ExperienceOrb;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.storage.TagValueOutput;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/** XP collection and tool repair. The control reads the bank on the user's rod.
 * The controller rechecks the physical layout immediately before dispatching each use. */
public final class WorkshopArray {
  private static final int MEND_LIMIT = 16;
  private static final int WEAR_PER_XP = 4;
  private static final int PULSE = 24;

  private WorkshopArray() {}

  public static String use(
      WorkshopBlockEntity be, ServerPlayer player, InteractionHand hand, WorkshopPort port) {
    if (!live(be, player) || hand != InteractionHand.MAIN_HAND)
      return "Use the complete array up close with your main hand";
    var p = be.process();
    if (p.ticks > 0) return "Wait for the runes to settle";
    var held = player.getItemInHand(hand);
    if (p.cocoon && (port == WorkshopPort.TARGET || !worn(p.target)))
      return cocoonHint(p.target);
    // Recovery stays possible if a player rearranged the array around a tool.
    if (port == WorkshopPort.TARGET && held.isEmpty() && !p.target.isEmpty()) {
      var tool = p.target;
      p.target = ItemStack.EMPTY;
      player.setItemInHand(hand, tool);
      return "Tool retrieved";
    }
    if (be.layout() % 2 == 1 && port == WorkshopPort.TARGET && worn(held)) {
      if (!p.target.isEmpty()) return "Take the current tool with an empty hand first";
      p.target = held.split(1);
      return quote(be, p.target);
    }
    if (be.layout() % 2 == 0 && !p.target.isEmpty())
      return "Clear the center with an empty hand before collecting XP";
    if (be.layout() % 2 == 1 && !worn(p.target))
      return p.target.isEmpty() ? WorkshopPattern.arrayName(be.layout()) + " • Place a worn drill, hammer or brush on the center"
          : "Tool fully repaired • Take it from the center with an empty hand";
    String hint = be.layout() % 2 == 0 ? WorkshopPattern.arrayName(be.layout())
        + (be.layout() == 2 && be.design() == 0 ? " • Use the linked rod on the gold-rimmed lantern to bank XP"
            : " • Pull with a linked rod to bank the nearest XP orb")
        : quote(be, p.target);
    if (port != WorkshopPort.PULL) return hint;
    if (!held.is(RunicContent.ROD.get()) || held.getCount() != 1) return hint;
    var link = RunicLink.read(held);
    if (!link.bound()) return "Use the Linking Rod on an Ancient Anvil first";
    if (!link.canBind(player, be.getBlockPos()))
      return "Select a loaded Ancient Anvil within 64 blocks";
    return be.layout() % 2 == 0 ? gather(be, player, link) : mend(be, player, link);
  }

  private static boolean live(WorkshopBlockEntity be, ServerPlayer player) {
    return be.getLevel() == player.level() && !be.isRemoved() && be.kind() == WorkshopKind.ARRAY
        && be.formed()
        && RunicLink.canTouch(player, be.getBlockPos())
        && player.level().getBlockEntity(be.getBlockPos()) == be;
  }

  private static boolean worn(ItemStack stack) {
    int role = ArchaeologyContent.role(stack);
    return stack.getCount() == 1 && role >= 1 && role <= 3 && stack.isDamaged();
  }

  private static int cost(int wear) {
    return (wear + WEAR_PER_XP - 1) / WEAR_PER_XP;
  }

  static String cocoonHint(ItemStack tool) {
    int remaining = tool.getDamageValue();
    return remaining == 0
        ? "Fully repaired • Hit the center cocoon to collect"
        : remaining + " wear left • Hit center to collect • Use rod on right to mend again";
  }

  private static String quote(WorkshopBlockEntity be, ItemStack tool) {
    int wear = Math.min(tool.getDamageValue(), MEND_LIMIT);
    String instruction = be.layout() == WorkshopPattern.SPINDLE
        ? "Use the linked rod on the right cocoon" : "Pull with a linked rod";
    return WorkshopPattern.arrayName(be.layout()) + " • " + instruction + " • +" + wear + " durability for " + cost(wear) + " XP";
  }

  private static String mend(WorkshopBlockEntity be, ServerPlayer player, RunicLink link) {
    var p = be.process();
    var tool = p.target;
    int before = tool.getDamageValue();
    int wear = Math.min(before, MEND_LIMIT);
    int price = cost(wear);
    var result = tool.copy();
    result.setDamageValue(before - wear);
    if (result.getDamageValue() != before - wear) return "This tool cannot be repaired";
    if (!link.debit(player, price, tx -> live(be, player) && be.layout() % 2 == 1
        && p.target == tool && worn(tool) && tool.getDamageValue() == before && p.ticks == 0))
      return "Need " + price + " XP • " + link.status(player);
    p.target = result;
    if (p.cocoon) be.clearShell();
    pulse(be, player.level(), p);
    String status = "Restored " + wear + " durability • Spent " + price + " XP";
    if (result.getDamageValue() == 0) status += " • Fully repaired";
    if (SpindlePose.appliesTo(be.kind(), be.layout(), be.design()))
      return status + " • Hit center when ready";
    return result.getDamageValue() == 0 ? status : status + " • Pull again or take the tool";
  }

  // Native orbs can merge. getValue() names one member. Reject an unreadable count
  // or a stack that cannot be transferred intact, so vanilla pickup remains possible.
  private static int worth(ExperienceOrb orb) {
    var tag = TagValueOutput.createWithContext(ProblemReporter.DISCARDING, orb.level().registryAccess());
    orb.saveWithoutId(tag);
    int count = tag.buildResult().getIntOr("Count", 0);
    long total = (long) count * orb.getValue();
    return count > 0 && total > 0 && total <= Integer.MAX_VALUE ? (int) total : 0;
  }

  private static boolean eligible(ServerPlayer player, ExperienceOrb orb, AABB field) {
    var level = player.level();
    var at = orb.blockPosition();
    return orb.isAlive() && orb.level() == level && field.contains(orb.position())
        && level.isInWorldBounds(at) && level.getWorldBorder().isWithinBounds(at)
        && level.hasChunkAt(at) && level.mayInteract(player, at);
  }

  private static String gather(WorkshopBlockEntity be, ServerPlayer player, RunicLink link) {
    var level = player.level();
    var center = Vec3.atCenterOf(be.getBlockPos());
    var field = new AABB(be.getBlockPos()).inflate(2, 0, 2).expandTowards(0, 1, 0);
    var orb = level.getEntitiesOfClass(ExperienceOrb.class, field, e -> eligible(player, e, field))
        .stream().min(Comparator.comparingDouble(e -> e.distanceToSqr(center))).orElse(null);
    if (orb == null) return WorkshopPattern.arrayName(be.layout()) + " • Bring loose XP orbs over the array";
    int amount = worth(orb);
    if (amount == 0) return "Leave this orb for normal pickup";
    if (!link.credit(player, amount, tx -> live(be, player) && be.layout() % 2 == 0
        && be.process().ticks == 0 && eligible(player, orb, field) && worth(orb) == amount))
      return "Cannot bank all " + amount + " XP • " + link.status(player);
    // The transfer and disposal share one server call. No queued action can replay this orb.
    var from = orb.position();
    orb.discard();
    for (int i = 0; i < 8; i++) {
      var point = from.lerp(center.add(0, .7, 0), i / 8.0);
      level.sendParticles(ParticleTypes.HAPPY_VILLAGER, point.x, point.y, point.z, 1, .03, .03, .03, 0);
    }
    pulse(be, level, be.process());
    return "Banked " + amount + " XP • " + link.status(player);
  }

  private static int action(int layout) {
    return layout % 2 + 1; // Even layouts deposit XP, odd layouts repair a tool.
  }

  /** A rebuilt rune keeps its cooldown. Only the matching array performs the motion. */
  public static int visiblePhase(int layout, int phase) {
    return phase == action(layout) ? phase : WorkshopProcess.IDLE;
  }

  /** A paid loom repair can migrate with only its original 24 ticks left.
   * Play the matching tail of the Hollow's motion without changing the saved deadline. */
  public static int motionDuration(WorkshopBlockEntity be) {
    var p = be.motion();
    if (p.duration == PULSE && p.phase == 2 && SpindlePose.appliesTo(be.kind(), be.layout(), be.design()))
      return SpindlePose.DURATION;
    return p.duration;
  }

  static void pulse(WorkshopBlockEntity be, ServerLevel level, WorkshopProcess p) {
    p.phase = action(be.layout());
    p.duration = p.ticks = SpindlePose.appliesTo(be.kind(), be.layout(), be.design())
        ? SpindlePose.DURATION : PULSE;
    level.playSound(null, be.getBlockPos(), SoundEvents.AMETHYST_BLOCK_CHIME,
        SoundSource.BLOCKS, .8F, be.layout() % 2 == 0 ? .8F : 1.4F);
  }

  /** Payment and effect already settled at activation. Only the pulse and cooldown remain. */
  public static boolean tick(WorkshopBlockEntity be, ServerLevel level) {
    var p = be.motion();
    if (p.ticks <= 0) return false;
    if (--p.ticks == 0) {
      // Only a real repair leaves a collectible cocoon.
      if (p == be.process() && p.phase == 2 && !p.target.isEmpty()
          && SpindlePose.appliesTo(be.kind(), be.layout(), be.design())) {
        p.cocoon = true;
        be.restoreShell(level);
      }
      p.phase = p.duration = 0;
    }
    return true;
  }
}
