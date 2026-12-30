package com.example.examplemod;

import static com.example.examplemod.SpecimenVolume.*;
import static net.minecraft.core.Direction.UP;
import static net.minecraft.world.InteractionHand.MAIN_HAND;

import java.util.BitSet;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.component.DataComponents;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

/**
 * Server checks for new fixed sequences. The fixture assists the aim and knows the sand map.
 * Opening contact, first excavation stroke, packing and claims use a Survival player's rays.
 * Intervening strokes use the same volume code directly, without waiting for tool cooldowns.
 */
final class CatalogGeodeTests {
  private final GameTestHelper h;
  private final LayeredGeode kind;
  private Deposit regional;
  private final ServerPlayer player;

  static void checkRegional(GameTestHelper h, Deposit deposit) {
    var test = new CatalogGeodeTests(h, null);
    test.regional = deposit;
    for (int span = 1; span <= 3; span++) test.run(span);
  }
  private final BlockPos origin;
  private int span;
  private long seed;
  private boolean rolled;

  static void checkRolls(GameTestHelper h) {
    var t=new CatalogGeodeTests(h,null);
    t.rolled=true;
    for (int size=1;size<=3;size++) {
      t.span=size;
      var recipes=new java.util.HashSet<String>();
      for (int r=0;r<10;r++) {
        String requested=switch (r) {
          case 0 -> "ORBIT/SALT";
          case 1 -> "HONEYCOMB/MICA/WHISPERING";
          case 2 -> "TUFA/REEDED/SHALE/FROSTBOUND";
          default -> "";
        };
        var item=GeodeItem.sized(GeodeShell.unopenedLayered(),size);
        if (!requested.isEmpty()) {
          var data=item.get(DataComponents.CUSTOM_DATA).copyTag();
          data.putString("examplemod:layers",requested);
          item.set(DataComponents.CUSTOM_DATA,net.minecraft.world.item.component.CustomData.of(data));
        }
        t.check(GeodeShell.freshPhysical(item),"excluded Layered template");
        var rolled=GeodeShell.placed(item,net.minecraft.util.RandomSource.create(2123L+r));
        var v=PhysicalStudy.fresh(rolled);
        t.check(v!=null && v.physical.layout.bed instanceof RolledFormation,"wrong Layered study "+requested);
        t.seed=v.physical.seed(0);
        String recipe=String.join("/",v.shells().stream().map(Enum::name).toList())+"/"+v.deposit().name();
        if (requested.isEmpty()) {
          var original=SpecimenBlockEntity.read(RegionalStudies.layered(t.seed,""));
          t.check(original.shells().equals(v.shells()) && original.deposit()==v.deposit()
              && RolledFormation.eligible(v.deposit()) && v.shells().stream().distinct().count()==v.shells().size(),
              "changed seed or repeated shell");
          recipes.add(recipe);
        } else t.check(recipe.equals(requested),"changed explicit stack");
        for (int step=0;v.layerActive();step++) {
          t.check(step<64,"unbounded "+recipe);
          var action=PhysicalGeodeRoute.next(v,0,false);
          t.check(action!=null,"no contact for "+recipe+" at "+v.activeShell());
          v=t.step(v,action);
          if (step==0) v=SpecimenBlockEntity.read(t.save(rolled,v));
        }
        t.save(rolled,v);
      }
      t.check(recipes.size()>=3,"too few unique recipes");
      t.run(size);
    }
  }

  static void checkCores(GameTestHelper h) {
    var t = new CatalogGeodeTests(h,null);
    for (boolean hard : new boolean[]{false,true})
      for (int size=1;size<=3;size++) t.core(hard,size);
  }

  private void core(boolean hard,int size) {
    span=size;
    var stack=GeodeItem.sized(GeodeShell.core(hard),size);
    var be=place(stack);
    var v=be.volume();
    seed=be.findSeed(0);
    check(v.physical!=null && v.pose()==Pose.CORE && v.findCount()==1 && v.hardened()==hard,
        "wrong core or gate");
    PhysicalGeodeTests.creativePick(h,be,stack);
    PhysicalGeodeTests.connected(h,v);
    if (hard) {
      int i=v.physical.layout.bed.parts[1].nextSetBit(0);
      while (i>=0 && !v.visibleFrom(i,UP)) i=v.physical.layout.bed.parts[1].nextSetBit(i+1);
      check(i>=0 && !v.preview(i,UP,Tool.HAMMER).changes(),"missing shell");
      var hammer=new ItemStack(ExampleMod.ARCHAEOLOGY_HAMMER.get());
      player.setItemInHand(MAIN_HAND,hammer);
      be.interact(player,MAIN_HAND,aim(be,new PhysicalGeodeRoute(i,UP,Tool.HAMMER)));
      check(hammer.getDamageValue()==0 && be.strokes()==0 && be.volume().hardened(),"gate bypass");
      player.setItemInHand(MAIN_HAND,ItemStack.EMPTY);
      be.place(save(be.packed(),v));
      be.crack();
      v=be.volume();
      check(!v.hardened() && be.findSeed(0)==seed && be.strokes()==0,"Cruncher changed core");
    }
    be=pack(be,v,0);
    var free=dig(be,be.volume(),0,hard);
    be.place(save(be.packed(),free));
    var hit=aim(be,PhysicalGeodeRoute.next(be.volume(),0,false));
    be.interact(player,MAIN_HAND,hit);
    check(ItemStack.matches(player.getMainHandItem(),new ItemStack(ArchaeologyContent.CORE.get())),
        "one unmodified Resonant Core required");
    player.setItemInHand(MAIN_HAND,ItemStack.EMPTY);
    be.interact(player,MAIN_HAND,hit);
    check(player.getMainHandItem().isEmpty(),"duplicate core");
    empty();
  }


  static void checkFixed(GameTestHelper h, LayeredGeode kind) {
    var test = new CatalogGeodeTests(h, kind);
    if (kind == LayeredGeode.METEORITE) {
      var sample = RegionalStudies.layered(8719118198545022750L, kind.recipe);
      test.check(PhysicalStudy.fresh(sample) != null, "compact impact bed rejected the complete blade");
    }
    for (int span = 1; span <= 3; span++) test.run(span);
  }

  static void fairyring(GameTestHelper h) {
    var test = new CatalogGeodeTests(h, LayeredGeode.FAIRYRING);
    test.seed = 42;
    for (test.span = 1; test.span <= 3; test.span++) {
      var item = GeodeItem.sized(RegionalStudies.layered(test.seed, test.kind.recipe), test.span);
      var initial = PhysicalStudy.fresh(item);
      test.check(initial != null, "missing fixed-seed Fairyring");
      test.ring(initial, item, false);
      test.ring(initial, item, true);
    }
  }

  private CatalogGeodeTests(GameTestHelper h, LayeredGeode kind) {
    this.h = h;
    this.kind = kind;
    origin = h.absolutePos(new BlockPos(2, 2, 2));
    player = h.makeMockServerPlayerInLevel();
    player.setGameMode(GameType.SURVIVAL);
  }

  private void checkDischarge(SpecimenVolume study) {
    // Buried tips and their sand can interrupt either face. Choose a continuous
    // four-cell branch by material alone, before asking for the hammer preview.
    for (var face : new Direction[] {Direction.NORTH, Direction.SOUTH}) {
      int row = face == Direction.NORTH ? 0 : study.width() - 1;
      for (int sign : new int[] {-1, 1}) {
        var branch = new BitSet();
        for (int y = 3; y >= 0; y--) {
          int x = study.width() / 2 + (sign < 0 ? -1 : 0) + sign * (3 - y);
          int i = study.at(x, y, row);
          if (study.material(i) == Material.ROCK) branch.set(i);
        }
        if (branch.cardinality() != 4) continue;
        int hit = study.at(study.width() / 2 + (sign < 0 ? -1 : 0), 3, row);
        var full = study.preview(hit, face, Tool.HAMMER).cells();
        check(branch.stream().allMatch(full::get), "flash missed connected glass");
        check(full.stream().allMatch(i -> z(i) == row && y(i) <= 3), "discharge crossed veins");
        var gap = new BitSet();
        for (int x = 0; x < study.width(); x++) {
          int i = study.at(x, 2, row);
          if (study.material(i) == Material.ROCK) gap.set(i);
        }
        var broken = new SpecimenVolume(study.physical, gap);
        var stopped = broken.preview(hit, face, Tool.HAMMER).cells();
        check(stopped.get(hit) && stopped.stream().allMatch(i -> y(i) == 3), "flash jumped a gap");
        return;
      }
    }
    check(false, "missing intact lightning branch");
  }

  private void run(int span) {
    this.span = span;
    var template = GeodeItem.sized(rolled ? GeodeShell.unopenedLayered() : kind == null ? GeodeShell.unopened(regional) : kind.template(), span);
    check(GeodeShell.freshPhysical(template), "fresh template excluded");
    var be = place(template);
    var initial = be.volume();
    seed = be.findSeed(0);
    check(initial.physical != null && initial.width() == SIZE * span && initial.height() == SIZE * span
        && initial.findCount() == (span == 3 ? 2 : 1) && (regional != null || initial.layerActive())
        && !ArtifactProfile.sealed(template), "wrong study or mutated template");
    var recipe = String.join("/", initial.shells().stream().map(Enum::name).toList())
        + "/" + initial.deposit().name();
    check(rolled ? initial.physical.layout.bed instanceof RolledFormation : regional != null ? recipe.equals("/" + regional.name()) : kind.recipe.equals(recipe), "changed recipe " + recipe);
    PhysicalGeodeTests.creativePick(h, be, template);
    PhysicalGeodeTests.connected(h, initial);
    if (regional == Deposit.MYCELIAL) {
      var bed = initial.physical.layout.bed;
      int nick = bed.parts[5].nextSetBit(0);
      var cut = step(initial,new PhysicalGeodeRoute(nick,Direction.NORTH,Tool.DRILL));
      var broken = SpecimenBlockEntity.read(save(be.packed(),cut));
      int root = bed.parts[1].nextSetBit(0);
      var pulled = step(broken,new PhysicalGeodeRoute(root,Direction.NORTH,Tool.BRUSH));
      check(pulled.material(bed.parts[9].nextSetBit(0)) == Material.ROCK,"brush crossed broken runner");
      var crown = (BitSet)bed.parts[9].clone();
      crown.and(bed.keys);
      step(pulled,new PhysicalGeodeRoute(crown.nextSetBit(0),UP,Tool.BRUSH));
    }
    if (regional == Deposit.VOID || regional == Deposit.HONEYCOMB) {
      boolean found = false;
      for (int i=0;i<initial.limit();i++) {
        if (!initial.visibleFrom(i,UP) || !initial.brushTarget(i,UP)) continue;
        check(!initial.preview(i,UP,Tool.DRILL).changes(),"drill crossed a brush pocket");
        var sweep = initial.preview(i,UP,Tool.BRUSH).cells();
        for (int j=sweep.nextSetBit(0);j>=0;j=sweep.nextSetBit(j+1))
          check(regional==Deposit.VOID ? x(i)/4==x(j)/4 && y(i)/4==y(j)/4 && z(i)/4==z(j)/4 :
              y(j)/3<=y(i)/3 && z(i)/6==z(j)/6 && (x(i)+3*(z(i)/6%2))/6==(x(j)+3*(z(j)/6%2))/6,
              "sweep left pocket");
        found |= !sweep.isEmpty();
        if (found) break;
      }
      check(found,"no reachable pocket");
    }
    if (regional==Deposit.FULGURITE) {
      checkDischarge(initial);
      if (span == 1) {
        // A pocket of sand interrupts the north vein in this study.
        checkDischarge(PhysicalStudy.fresh(RegionalStudies.sample(-5519554847883626714L, regional)));
      }
    }
    var packed = be.packed();
    check(data(packed).getIntOr("Version", 0) == 2 && ArtifactModifiers.read(packed).isEmpty(),
        "expected a v2 study with no payable wrapper");
    if (initial.physical.layout.bed instanceof FaultBasin) {
      faults(initial, packed, true);
      faults(initial, packed, false);
    }
    if (kind == LayeredGeode.BRINE || kind == LayeredGeode.LAGOON) {
      for (boolean fast : new boolean[]{false, true}) {
        var bars = group(initial, 1, Tool.BRUSH, false, 0);
        int start = kind == LayeredGeode.LAGOON ? 3 : 2;
        if (start == 3) bars = group(bars, 2, Tool.BRUSH, false, 0);
        for (int g = start; g < start + 4; g += fast ? 2 : 1) {
          bars = group(bars, g, Tool.BRUSH, fast, fast ? g + 1 : 0);
          if (g == start) bars = SpecimenBlockEntity.read(save(packed, bars));
        }
        check(!bars.layerActive(), "river still capped");
      }
    }
    if (kind == LayeredGeode.EVAPORITE || kind == LayeredGeode.SNOWFIELD) {
      boolean snow = kind == LayeredGeode.SNOWFIELD;
      var sand = initial;
      int firstSand = snow ? 5 : 2;
      for (int g = 1; g < firstSand; g++)
        sand = group(sand, g, snow ? Tool.DRILL : Tool.BRUSH, false, 0);
      var single = sand;
      for (int g = firstSand; g < firstSand + 4; g++)
        single = group(single, g, Tool.BRUSH, false, 0);
      var pair = group(sand, firstSand, Tool.BRUSH, true, firstSand + 1);
      pair = group(SpecimenBlockEntity.read(save(packed, pair)), firstSand + 2, Tool.BRUSH, true, firstSand + 3);
      check(java.util.Arrays.equals(pair.cuts(), single.cuts()), "wind channel changed base");
    }
    if (kind == LayeredGeode.SUNSTONE || kind == LayeredGeode.COPAL || kind == LayeredGeode.SUNDEW) {
      var bed = (StratifiedFormation) initial.physical.layout.bed;
      var open = group(group(initial, 2, Tool.BRUSH, false, 0), 1, Tool.BRUSH, false, 0);
      if (kind == LayeredGeode.SUNSTONE) {
        for (int i = bed.keys.nextSetBit(0); i >= 0; i = bed.keys.nextSetBit(i + 1))
          if (bed.group(i) > 3) check(!open.preview(i, UP, Tool.BRUSH).changes(), "inner petal released early");
        for (int g = 3; g <= 6; g++) open = group(open, g, Tool.BRUSH, false, 0);
      } else if (kind == LayeredGeode.COPAL) {
        for (int g = 4; g <= 14; g += 2) open = group(open, g, Tool.BRUSH, false, g - 1);
      } else {
        var forks = group(group(open, 3, Tool.BRUSH, false, 0), 4, Tool.BRUSH, false, 0);
        var both = group(group(forks, 5, Tool.DRILL, true, 6), 7, Tool.DRILL, true, 8);
        for (int g = 5; g <= 8; g++) forks = group(forks, g, Tool.DRILL, false, 0);
        check(both.activeShell() == GeodeShell.BOG && java.util.Arrays.equals(forks.cuts(), both.cuts()),
            "fork damaged the drain");
      }
    }
    if (regional == Deposit.BASALT) {
      var batch = initial;
      for (int g = 1; g <= 8; g++)
        batch = group(batch,g,g <= 4 ? Tool.DRILL : Tool.HAMMER,false,0);
      check(!batch.layerActive(), "basalt batch");
    }
    if (regional == Deposit.CINDER) {
      var fast = group(initial,1,Tool.HAMMER,false,0);
      fast = group(fast,3,Tool.DRILL,false,0);
      fast = group(fast,2,Tool.HAMMER,false,4);
      check(!fast.layerActive(), "cooled rim");
    }
    if (regional == Deposit.AMBER)
      check(group(group(initial,2,Tool.BRUSH,false,0),1,Tool.BRUSH,false,0).layerActive(), "early resin");
    if (regional == Deposit.MICA || regional == Deposit.RIVERBED || regional == Deposit.FAULTED) {
      boolean plates = regional == Deposit.FAULTED;
      var tool = plates ? Tool.HAMMER : Tool.BRUSH;
      var singles = initial;
      for (int g = 1; g <= 4; g++) {
        singles = group(singles, g, tool, false, 0);
        if (g == 2) singles = SpecimenBlockEntity.read(save(packed, singles));
      }
      if (regional != Deposit.MICA) {
        var linked = group(initial, 1, tool, true, 2);
        linked = group(SpecimenBlockEntity.read(save(packed,linked)),3,tool,true,4);
        check(java.util.Arrays.equals(singles.cuts(),linked.cuts()), "linked plate changed the bed");
      }
    }
    if (kind == LayeredGeode.LICHEN) {
      var single = initial;
      for (int g = 1; g <= 4; g++) single = group(single, g, Tool.BRUSH, false, 0);
      var pairs = group(group(single, 5, Tool.BRUSH, true, 6), 7, Tool.BRUSH, true, 8);
      for (int g = 5; g <= 8; g++) single = group(single, g, Tool.BRUSH, false, 0);
      check(java.util.Arrays.equals(single.cuts(), pairs.cuts()), "root pair crossed shale");
    }
    if (kind == LayeredGeode.AFTERSHOCK) {
      var ribs = group(initial, 1, Tool.HAMMER, false, 0);
      var direct = group(ribs, 3, Tool.DRILL, true, 4);
      direct = group(group(direct, 2, Tool.DRILL, false, 0), 5, Tool.DRILL, false, 0);
      for (int g = 2; g <= 5; g++) ribs = group(ribs, g, Tool.DRILL, false, 0);
      check(java.util.Arrays.equals(ribs.cuts(), direct.cuts()), "missing crossing");
      for (int g = 6; g <= 8; g += 2) direct = group(direct, g, Tool.HAMMER, true, g + 1);
      check(!direct.layerActive(), "locked faults");
    }
    if (kind == LayeredGeode.TEMPEST) {
      var v = group(initial, 1, Tool.HAMMER, false, 0);
      var bed = initial.physical.layout.bed;
      for (int g = 2; g <= 12; g++) {
        var tool = g < 6 ? Tool.DRILL : g < 10 ? Tool.BRUSH : Tool.HAMMER;
        if (g >= 6 && g != 9 && g != 12) {
          var keys = (BitSet) bed.parts[g + 1].clone();
          keys.and(bed.keys);
          int i = keys.nextSetBit(0);
          check(v.signalPhase(i) < 0 && !v.preview(i, UP, tool).changes(), "skipped bank or note");
        }
        v = group(v, g, tool, false, 0);
        if (g == 10) v = SpecimenBlockEntity.read(save(packed, v));
      }
      check(!v.layerActive(), "locked notes");
    }
    if (kind == LayeredGeode.KILN) {
      var v = group(group(initial, 1, Tool.HAMMER, false, 0), 2, Tool.HAMMER, false, 0);
      var bed = v.physical.layout.bed;
      for (int g = 3; g <= 5; g += 2) v = group(v, g, Tool.HAMMER, true, g + 1);
      for (int g = 7; g <= 10; g++) {
        for (int i = bed.keys.nextSetBit(0); i >= 0; i = bed.keys.nextSetBit(i + 1))
          if (bed.group(i) == g || bed.group(i) == g + 4)
            check(!v.preview(i, UP, Tool.HAMMER).changes()
                && !v.preview(i, Direction.NORTH, Tool.DRILL).changes(), "early collar or side release");
        v = group(v, g, Tool.DRILL, false, 0);
        if (g == 7) v = SpecimenBlockEntity.read(save(packed, v));
        v = group(v, g + 4, Tool.HAMMER, false, 0);
      }
      check(!v.layerActive(), "kiln stayed locked");
    }
    var first = PhysicalGeodeRoute.next(initial, 0, false);
    check(first != null, "no opening contact");
    var v = strike(be, initial, first);
    if (regional == Deposit.ERODED || regional == Deposit.PLAIN) {
      boolean soft = false, hard = false;
      for (int i = 0; i < initial.limit(); i++) {
        if (initial.material(i) != Material.ROCK) continue;
        if (initial.compacted(i)) hard = true;
        else soft = true;
        if (regional == Deposit.ERODED)
          check(initial.compacted(i) != RegionalCover.lane(x(i)/span,z(i)/span), "lane changed sides");
      }
      check(soft && hard, "no drill contrast");
    }
    if (regional == Deposit.WOODED) {
      check(v.pullReady() && v.braided() && PhysicalGeodeRoute.next(v,0,false) == null, "bypassed braid");
      be.place(save(be.packed(),v));
      check(be.loosenBraid() && !be.volume().braided() && !be.loosenBraid(), "helper release");
      v = be.volume();
    }
    be = pack(be, v, 0);
    v = be.volume();
    for (int count = 1; v.layerActive(); count++) {
      check(count < 128, "unbounded opening");
      if (v.physical.layout.bed instanceof MineralFormation mineral && mineral.ready(v)) {
        be.place(save(be.packed(), v));
        var side = regional == Deposit.BROOD ? Direction.WEST : UP;
        int key = -1;
        for (int i = 0; i < v.limit(); i++)
          if (v.visibleFrom(i,side) && (regional != Deposit.BROOD || mineral.lip(v,i,side))) {
            key = i;
            break;
          }
        check(key >= 0, "helper cannot reach the opening");
        var aim = aim(be,new PhysicalGeodeRoute(key,side,Tool.NONE));
        player.setItemInHand(MAIN_HAND,ItemStack.EMPTY);
        be.interact(player, MAIN_HAND, aim);
        check(be.volume().layerActive(), "empty-hand Survival bypass");
        player.setGameMode(GameType.CREATIVE);
        be.interact(player, MAIN_HAND, aim);
        player.setGameMode(GameType.SURVIVAL);
        v = be.volume();
        check(!v.layerActive(), "Creative helper stand-in");
        break;
      }
      var next = PhysicalGeodeRoute.next(v, 0, false);
      if (kind == LayeredGeode.AURORA && count == 9) {
        var bed = v.physical.layout.bed;
        for (int i = bed.keys.nextSetBit(0); i >= 0; i = bed.keys.nextSetBit(i + 1)) {
          if (bed.group(i) < 10 || !v.visibleFrom(i, UP)) continue;
          var miss = new PhysicalGeodeRoute(i, UP, Tool.DRILL);
          var drill = new ItemStack(ExampleMod.ARCHAEOLOGY_DRILL.get());
          player.setItemInHand(MAIN_HAND, drill);
          be.place(save(be.packed(), v));
          int previous = be.strokes();
          for (int t = 0; t < 20; t++) player.getCooldowns().tick();
          be.interact(player, MAIN_HAND, aim(be, miss));
          check(be.strokes() == previous && drill.getDamageValue() == 0, "top drill paid for side vent");
          break;
        }
      }
      if (regional == Deposit.FROSTBOUND || kind == LayeredGeode.AURORA && count == 9 || kind == LayeredGeode.SALTMARSH && count == 5 || kind == LayeredGeode.RIME && count == 4) {
        check(next != null && next.side().getAxis() != Direction.Axis.Y, "expected lateral approach");
        for (int i = 0; i < v.limit(); i++)
          if (v.visibleFrom(i, UP))
            check(!v.preview(i, UP, next.tool()).changes(), "unexpected release from above");
      }
      v = step(v, next);
    }
    if (regional == Deposit.REEDED || kind == LayeredGeode.MOREL) {
      boolean deep = false, local = false;
      for (int i = 0; i < v.limit() && !(deep && local); i++) {
        if (v.material(i) != Material.ROCK || !v.visibleFrom(i, UP)) continue;
        int count = v.preview(i, UP, Tool.DRILL).cells().cardinality();
        local |= count == v.ordinary(i, UP, Tool.DRILL).cells().cardinality();
        deep |= count > 18;
      }
      check(local && deep, "missing reed bore");
    }
    if (kind == LayeredGeode.ATOLL) {
      var side = Direction.NORTH;
      var expected = new BitSet();
      for (int i = 0; i < v.limit(); i++)
        if (v.material(i) == Material.ROCK && v.visibleFrom(i, side) && v.brushTarget(i, side))
          expected.set(i);
      check(!expected.isEmpty() && v.preview(expected.nextSetBit(0), side, Tool.BRUSH).cells().equals(expected),
          "salt crossed a hidden face");
    }
    if (regional == Deposit.LODESTONE || kind == LayeredGeode.THUNDERHEAD) {
      boolean straight = false, bent = false;
      for (int i = 0; i < v.limit(); i++) {
        if (v.material(i) != Material.ROCK) continue;
        if (v.visibleFrom(i, Direction.WEST)) {
          straight = true;
          check(v.preview(i, Direction.WEST, Tool.DRILL).equals(v.ordinary(i, Direction.WEST, Tool.DRILL)),
              "end drill bent");
        }
        if (!bent && v.visibleFrom(i, UP))
          bent = !v.preview(i, UP, Tool.DRILL).equals(v.ordinary(i, UP, Tool.DRILL));
      }
      check(straight && bent, "missing pole drill direction");
    }
    if (kind == LayeredGeode.HALITE || kind == LayeredGeode.LICHEN) {
      boolean split = false;
      for (int i = 0; i < v.limit() && !split; i++) {
        if (!v.visibleFrom(i, UP) || v.material(i) != Material.ROCK || (y(i) + x(i) / 3) % 3 != 0) continue;
        var strike = v.preview(i, UP, Tool.HAMMER);
        int plane = y(i) + x(i) / 3;
        for (int j = 0; j < v.limit(); j++)
          check(strike.cells().get(j) == (v.material(j) == Material.ROCK && y(j) + x(j) / 3 == plane),
              "shale seam crossed layers");
        split = strike.cells().cardinality() > 1;
      }
      check(split, "no reachable shale seam");
    }
    if (regional == Deposit.MIRROR || regional == Deposit.TUFA || kind == LayeredGeode.OBSIDIAN || kind == LayeredGeode.NACRE || kind == LayeredGeode.SCORIA) {
      var face = Direction.NORTH;
      boolean extended = false;
      for (int i = 0; i < v.limit(); i++) {
        if (!v.visibleFrom(i, face) || v.material(i) != Material.ROCK) continue;
        var expected = v.ordinary(i, face, Tool.DRILL).cells();
        var actual = v.preview(i, face, Tool.DRILL).cells();
        extended |= !actual.equals(expected);
        if (regional == Deposit.MIRROR || kind == LayeredGeode.OBSIDIAN || kind == LayeredGeode.NACRE) {
          int far = v.at(x(i), y(i), v.width() - 1 - z(i));
          if (v.material(far) == Material.ROCK && v.visibleFrom(far, Direction.SOUTH))
            expected.or(v.ordinary(far, Direction.SOUTH, Tool.DRILL).cells());
          check(actual.equals(expected), "mirror crossed an unavailable face");
        }
        for (int j = actual.nextSetBit(0); j >= 0; j = actual.nextSetBit(j + 1))
          check(v.material(j) == Material.ROCK, "channel struck protective sand");
      }
      check(extended, "missing lateral drill effect");
    }
    if (regional == Deposit.ORBIT) orbit(v);
    var opened = save(be.packed(), v);
    // Both orders use exactly the same seals, transforms, opened bed and initial condition.
    for (int order = 0; order < initial.findCount(); order++) {
      if (order == 1) be = place(opened);
      else be.place(opened);
      for (int turn = 0; turn < initial.findCount(); turn++) {
        int n = turn ^ order;
        var before = be.volume();
        int untouched = turn == 0 && span == 3 ? before.grains(1 - n) : 0;
        var free = dig(be, before, n, span == 3 && n == 0);
        if (untouched > 0)
          check(free.grains(1 - n) == untouched && free.score(1 - n) == 100,
              "first excavation disturbed the second site");
        be.place(save(be.packed(), free));
        var action = PhysicalGeodeRoute.next(be.volume(), n, false);
        check(action != null && action.tool() == Tool.NONE && be.volume().findAt(action.cell()) == n,
            "no visible claim after reload");
        var hit = aim(be, action);
        player.setItemInHand(MAIN_HAND, ItemStack.EMPTY);
        be.interact(player, MAIN_HAND, hit);
        var reward = player.getMainHandItem();
        var record = ComponentWork.recovered(reward);
        check(reward.getCount() == 1
            && reward.is(n == 0 ? ReconstructionContent.LEFT.get() : ReconstructionContent.RIGHT.get())
            && ArtifactQuality.score(reward) == free.score(n)
            && record.getLongOr("Seed", 0) == initial.physical.seed(n)
            && record.getIntOr("FindIndex", -1) == n && record.getIntOr("Span", 0) == span
            && record.getStringOr("Geode", "").equals(initial.physical.layout.bed.kind)
            && record.getCompoundOrEmpty("Transform").equals(initial.physical.layout.transform(n).save()),
            "wrong or missing receipt for site " + n);
        player.setItemInHand(MAIN_HAND, ItemStack.EMPTY);
        be.interact(player, MAIN_HAND, hit);
        check(player.getMainHandItem().isEmpty(), "stale ray paid twice");
        if (untouched > 0) {
          be = pack(be, be.volume(), 1 - n);
          var after = be.packed();
          check(be.volume().claimed(n) && be.volume().physical.reward(n, after).isEmpty()
              && !seal(after, n).contains(ArtifactModifiers.KEY)
              && seal(packed, 1 - n).equals(seal(after, 1 - n)), "paid claim or second seal changed");
        }
      }
      empty();
    }
    player.snapTo(Vec3.atLowerCornerOf(origin).add(-1, 0, -1));
  }

  private SpecimenBlockEntity place(ItemStack item) {
    var level = h.getLevel();
    empty();
    level.setBlockAndUpdate(origin, ExampleMod.SPECIMEN.get().defaultBlockState()
        .setValue(GeodeFootprint.SECTION, GeodeFootprint.start(span)));
    GeodeFootprint.fill(level, origin, span);
    var be = SpecimenBlock.study(level, origin);
    check(be != null && be.accessible(level, player), "incomplete footprint");
    be.applyComponentsFromItemStack(item);
    be.place(item);
    return be;
  }

  private void empty() {
    for (var pos : BlockPos.betweenClosed(origin, origin.offset(span - 1, span - 1, span - 1)))
      check(h.getLevel().getBlockState(pos).isAir(), "occupied section " + pos);
  }

  private static CompoundTag data(ItemStack item) {
    return item.get(DataComponents.CUSTOM_DATA).copyTag().getCompoundOrEmpty(SpecimenBlockEntity.KEY);
  }

  private static CompoundTag seal(ItemStack item, int n) {
    return data(item).getListOrEmpty("Finds").getCompoundOrEmpty(n).getCompoundOrEmpty("Seal");
  }

  private ItemStack save(ItemStack source, SpecimenVolume v) {
    var item = source.copy();
    SpecimenBlockEntity.write(item, v);
    var copy = SpecimenBlockEntity.read(item);
    check(copy.physical != null && copy.physical.layout.bed.kind.equals(v.physical.layout.bed.kind)
        && copy.activeShell() == v.activeShell() && copy.physical.layout.cover.equals(v.physical.layout.cover)
        && copy.physical.save(copy.cuts()).equals(data(item)), "partial reload changed study");
    return item;
  }

  private SpecimenBlockEntity pack(SpecimenBlockEntity be, SpecimenVolume v, int n) {
    var access = h.getLevel().registryAccess();
    var expected = save(be.packed(), v);
    var copy = (SpecimenBlockEntity) BlockEntity.loadStatic(origin, be.getBlockState(),
        be.saveWithFullMetadata(access), access);
    check(copy != null && ItemStack.matches(expected, copy.packed()), "block reload");
    var next = PhysicalGeodeRoute.next(v, n, false);
    check(next != null, "no ray for packing");
    player.setShiftKeyDown(true);
    player.setItemInHand(MAIN_HAND, ItemStack.EMPTY);
    be.interact(player, MAIN_HAND, aim(be, next));
    player.setShiftKeyDown(false);
    check(ItemStack.matches(player.getMainHandItem(), expected), "packed the wrong study");
    var moved = place(player.getMainHandItem());
    player.setItemInHand(MAIN_HAND, ItemStack.EMPTY);
    check(ItemStack.matches(expected, moved.packed()), "replacement changed the packed study");
    return moved;
  }

  private BlockHitResult aim(SpecimenBlockEntity be, PhysicalGeodeRoute action) {
    int i = action.cell();
    var d = action.side();
    var target = Vec3.atLowerCornerOf(origin).add((x(i) + .5) / SIZE, (y(i) + .5) / SIZE, (z(i) + .5) / SIZE);
    // Keep the ray origin inside the GameTest walls, even on the one-block bed.
    double distance = switch (d) {
      case NORTH -> target.z - origin.getZ() + .8;
      case WEST -> target.x - origin.getX() + .8;
      case SOUTH -> origin.getZ() + span - target.z + .8;
      case EAST -> origin.getX() + span - target.x + .8;
      case UP -> origin.getY() + span - target.y + .8;
      case DOWN -> throw new IllegalArgumentException("No underside approach");
    };
    var eye = target.add(distance * d.getStepX(), distance * d.getStepY(), distance * d.getStepZ());
    player.snapTo(eye.x, eye.y - player.getEyeHeight(), eye.z);
    var hit = h.getLevel().clip(new ClipContext(player.getEyePosition(), target,
        ClipContext.Block.OUTLINE, ClipContext.Fluid.NONE, player));
    check(be.target(hit) == i && hit.getDirection() == d && player.getEyePosition()
        .distanceTo(hit.getLocation()) <= player.blockInteractionRange(), "ray failed " + action + " hit " + hit.getBlockPos().subtract(origin) + " " + hit.getDirection() + " cell " + be.target(hit));
    return hit;
  }

  private SpecimenVolume strike(SpecimenBlockEntity be, SpecimenVolume v, PhysicalGeodeRoute action) {
    var expected = step(v, action);
    var held = switch (action.tool()) {
      case BRUSH -> new ItemStack(Items.BRUSH);
      case DRILL -> new ItemStack(ExampleMod.ARCHAEOLOGY_DRILL.get());
      case HAMMER -> new ItemStack(ExampleMod.ARCHAEOLOGY_HAMMER.get());
      default -> throw h.assertionException(kind + " invalid tool " + action);
    };
    for (int tick = 0; tick < 20; tick++) player.getCooldowns().tick();
    player.setItemInHand(MAIN_HAND, held);
    var hit = aim(be, action);
    int strokes = be.strokes();
    be.interact(player, MAIN_HAND, hit);
    be.interact(player, MAIN_HAND, hit);
    check(be.strokes() == strokes + 1 && held.getDamageValue() == 1
        && data(be.packed()).equals(expected.physical.save(expected.cuts())), "wear or cuts " + action);
    player.setItemInHand(MAIN_HAND, ItemStack.EMPTY);
    return be.volume();
  }

  private SpecimenVolume step(SpecimenVolume v, PhysicalGeodeRoute a) {
    check(a != null && a.tool() != Tool.NONE, "no legal dig for " + v.activeShell());
    var preview = v.preview(a.cell(), a.side(), a.tool());
    var next = v.work(a.cell(), a.side(), a.tool());
    var changed = BitSet.valueOf(next.cuts());
    changed.andNot(BitSet.valueOf(v.cuts()));
    check(v.visibleFrom(a.cell(), a.side()) && preview.changes() && changed.equals(preview.cells())
        && next.cleared() == v.cleared() + changed.cardinality()
        && (a.tool() != Tool.BRUSH || v.brushTarget(a.cell(), a.side())), "preview mismatch " + a);
    for (int n = 0; n < v.findCount(); n++)
      check(next.score(n) == v.score(n) - (((1 << n) & preview.riskMask()) != 0 ? preview.damage() : 0),
          "risk mismatch " + a);
    return next;
  }

  private SpecimenVolume dig(SpecimenBlockEntity be, SpecimenVolume v, int n, boolean chip) {
    int half = v.grains(n) / 2;
    boolean saved = false;
    for (int count = 0; count < 800; count++) {
      var a = PhysicalGeodeRoute.next(v, n, chip);
      check(a != null, "inaccessible site " + n + " with " + v.grains(n) + " grains");
      if (a.tool() == Tool.NONE) {
        check(saved && v.ready(n) && v.score(n) == (chip ? 96 : 100), "wrong condition " + n);
        return v;
      }
      v = count == 0 ? strike(be, v, a) : step(v, a);
      if (!saved && v.grains(n) <= half) {
        v = SpecimenBlockEntity.read(save(be.packed(), v));
        saved = true;
      }
    }
    throw h.assertionException((regional == null ? kind : regional) + " remaining " + v.grains(n) + " unbounded dig at " + span + " seed " + seed);
  }

  private void faults(SpecimenVolume initial, ItemStack item, boolean pairs) {
    var v = initial;
    var bed = (StratifiedFormation) v.physical.layout.bed;
    boolean impact = kind == LayeredGeode.METEORITE;
    int first = impact ? 4 : 7;
    for (int g = 1; g < first; g++) {
      var tool = !impact && g > 2 ? Tool.DRILL : Tool.HAMMER;
      v = group(v, g, tool, false, 0);
    }
    check(v.activeShell() == GeodeShell.FAULTED, "missing faults");
    for (int g = first; g < first + 4; g += pairs ? 2 : 1) {
      v = group(v, g, Tool.HAMMER, pairs, pairs ? g + 1 : 0);
      if (g == first) v = SpecimenBlockEntity.read(save(item, v));
    }
    if (impact) {
      check(v.activeShell() == GeodeShell.CINDER, "missing cinder rim");
      v = group(v, 8, Tool.HAMMER, false, 0);
      if (pairs) {
        v = group(v, 10, Tool.DRILL, false, 0);
        v = SpecimenBlockEntity.read(save(item, v));
        v = group(v, 9, Tool.HAMMER, false, 11);
      } else {
        v = group(v, 9, Tool.HAMMER, false, 0);
        v = group(v, 11, Tool.DRILL, false, 0);
        v = group(v, 10, Tool.DRILL, false, 0);
      }
    } else {
      int soft = 0, hard = 0;
      for (int i = bed.rock.nextSetBit(0); i >= 0; i = bed.rock.nextSetBit(i + 1)) {
        if (v.material(i) != Material.ROCK || !v.visibleFrom(i, UP)) continue;
        boolean lane = RegionalCover.lane(x(i) / span, z(i) / span);
        check(lane != v.compacted(i), "lost soft drilling lane");
        if (lane) soft++; else hard++;
      }
      check(soft > 0 && hard > 0, "missing rock contrast");
    }
    check(!v.layerActive() && v.condition() == 100, "incomplete opening");
  }

  private SpecimenVolume group(SpecimenVolume v, int g, Tool tool, boolean link, int also) {
    var bed = (StratifiedFormation) v.physical.layout.bed;
    var expected = (BitSet) bed.parts[g].clone();
    if (also != 0) expected.or(bed.parts[also]);
    for (int i = bed.parts[g].nextSetBit(0); i >= 0; i = bed.parts[g].nextSetBit(i + 1)) {
      if (!bed.keys.get(i) || bed.junctions.get(i) != link || !v.visibleFrom(i, UP)) continue;
      check(v.preview(i, UP, tool).cells().equals(expected), "wrong release " + g);
      return step(v, new PhysicalGeodeRoute(i, UP, tool));
    }
    throw h.assertionException(kind + " span " + span + " missing group " + g);
  }

  private void ring(SpecimenVolume v, ItemStack item, boolean pairs) {
    // Brush the back pockets first on the reverse route. A later inlet must then release
    // only its own front pocket, even across a save. The faster route joins three pairs.
    int[] groups = pairs ? new int[]{1, 2, 3, 4, 5, 6, 7, 11, 12}
        : new int[]{4, 3, 2, 1, 10, 9, 8, 7, 6, 5, 12, 11};
    var bed = v.physical.layout.bed;
    for (int k = 0; k < groups.length; k++) {
      int g = groups[k];
      check(v.activeShell() == (g <= 4 ? GeodeShell.MYCELIAL : g <= 10 ? GeodeShell.HONEYCOMB
          : GeodeShell.AMBER), "wrong shell for group " + g);
      var expected = (BitSet) bed.parts[g].clone();
      if (pairs && g >= 5 && g <= 7) expected.or(bed.parts[g + 3]);
      var keys = (BitSet) bed.parts[g].clone();
      keys.and(bed.keys);
      if (g >= 5 && g <= 7) keys.and(((StratifiedFormation) bed).junctions);
      var contact = brush(v, keys);
      check(contact != null, "unreachable group " + g);
      int i = contact.cell();
      var side = contact.side();
      check(v.signalPhase(i) >= 0 && v.preview(i, side, Tool.BRUSH).cells().equals(expected)
          && !v.preview(i, side, Tool.DRILL).changes() && !v.preview(i, side, Tool.HAMMER).changes(),
          "wrong inlet, cap or crescent " + g);
      v = step(v, contact);
      if (k == 0 || k == 5) v = SpecimenBlockEntity.read(save(item, v));
    }
    check(!v.layerActive() && v.condition() == 100 && v.deposit() == Deposit.ORBIT,
        "expected Orbit after " + groups.length + " brush strokes");
    if (pairs) orbit(v);
  }

  private static PhysicalGeodeRoute brush(SpecimenVolume v, BitSet keys) {
    for (int i = keys.nextSetBit(0); i >= 0; i = keys.nextSetBit(i + 1))
      for (var side : Direction.values())
        if (side != Direction.DOWN && v.visibleFrom(i, side) && v.brushTarget(i, side))
          return new PhysicalGeodeRoute(i, side, Tool.BRUSH);
    return null;
  }

  private void orbit(SpecimenVolume v) {
    boolean local = false, repeated = false;
    for (int i = 0; i < v.limit() && !(local && repeated); i++) {
      if (v.material(i) != Material.ROCK) continue;
      if (!local && v.visibleFrom(i, Direction.NORTH)) {
        var cut = v.ordinary(i, Direction.NORTH, Tool.HAMMER);
        check(cut.changes() && cut.equals(v.preview(i, Direction.NORTH, Tool.HAMMER)),
            "side hammer must stay local");
        local = true;
      }
      if (repeated || v.signalPhase(i) < 0 || !v.visibleFrom(i, UP)) continue;
      var expected = new BitSet();
      int risk = 0, near = i;
      for (int q = 0; q < 4; q++) {
        check(v.visibleFrom(near, UP) && v.material(near) == Material.ROCK,
            "Orbit partner hidden");
        var hit = v.ordinary(near, UP, Tool.HAMMER);
        expected.or(hit.cells());
        risk |= hit.riskMask();
        near = v.at(v.width() - 1 - z(near), y(near), x(near));
      }
      if (expected.equals(v.ordinary(i, UP, Tool.HAMMER).cells())) continue;
      var strike = v.preview(i, UP, Tool.HAMMER);
      check(expected.equals(strike.cells()) && risk == strike.riskMask(), "incomplete orbit");
      step(v, new PhysicalGeodeRoute(i, UP, Tool.HAMMER));
      repeated = true;
    }
    check(local && repeated, "missing side or four-way hammer route");
  }

  private void check(boolean ok, String reason) {
    if (!ok) throw h.assertionException((regional == null ? kind : regional) + " span " + span + " seed " + seed + ": " + reason);
  }
}
