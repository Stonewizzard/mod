package com.example.examplemod;

import java.util.Locale;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.CustomData;

/** Named, repeatable challenges. Only the geology is fixed, never the buried find. */
enum LayeredGeode {
  BRINE("SALT/RIVERBED"),
  HALITE("SALT/SHALE"),
  SALTMARSH("SALT/REEDED/BOG"),
  EVAPORITE("SALT/RIPPLED/TUFA/DESERT"),
  RIME("FROSTBOUND/DRIPSTONE"),
  ICEBERG("FROSTBOUND/CORAL"),
  SNOWFIELD("FROSTBOUND/SANDSTONE/PLAIN"),
  PERMAFROST("FROSTBOUND/MOSSY/BOG/PETRIFIED"),
  SUNSTONE("AMBER/MICA"),
  COPAL("AMBER/HONEYCOMB"),
  ROSIN("AMBER/MYCELIAL/PETRIFIED"),
  SUNDEW("AMBER/CORAL/REEDED/BOG"),
  OBSIDIAN("CINDER/MIRROR"),
  SCORIA("CINDER/TUFA"),
  KILN("CINDER/HARDENED/BASALT"),
  CALDERA("CINDER/BASALT/FAULTED/ERODED"),
  THUNDERHEAD("FULGURITE/LODESTONE"),
  STORMGLASS("FULGURITE/DESERT"),
  AFTERSHOCK("FULGURITE/SPIRED/FAULTED"),
  TEMPEST("FULGURITE/FROSTBOUND/RIVERBED/WHISPERING"),
  MOONSTONE("STARFALL/ORBIT"),
  ECLIPSE("STARFALL/VOID"),
  METEORITE("STARFALL/FAULTED/CINDER"),
  AURORA("STARFALL/MICA/LODESTONE/FROSTBOUND"),
  MOREL("MYCELIAL/REEDED"),
  TRUFFLE("MYCELIAL/BOG"),
  LICHEN("MYCELIAL/MOSSY/SHALE"),
  FAIRYRING("MYCELIAL/HONEYCOMB/AMBER/ORBIT"),
  ATOLL("CORAL/SALT"),
  LAGOON("CORAL/RIVERBED"),
  NACRE("CORAL/MICA/MIRROR"),
  REEF("CORAL/SALT/DRIPSTONE/BASALT");

  final String recipe;
  private final String id;

  LayeredGeode(String recipe) {
    this.recipe = recipe;
    id = name().toLowerCase(Locale.ROOT) + "_geode";
  }

  // One explicit opt-in list serves placement, v2 loading and Creative pick.
  // A generated Layered template has no recipe until after the eligibility check.
  private static final java.util.Map<LayeredGeode, java.util.function.IntFunction<PhysicalFormation>> BEDS =
      java.util.Map.ofEntries(
          java.util.Map.entry(BRINE, BrineFormation::size),
          java.util.Map.entry(HALITE, HaliteFormation::size),
          java.util.Map.entry(SALTMARSH, MarshFormation::size),
          java.util.Map.entry(EVAPORITE, EvaporiteFormation::size),
          java.util.Map.entry(RIME, IceFormation.Rime::size),
          java.util.Map.entry(ICEBERG, IceFormation.Iceberg::size),
          java.util.Map.entry(SNOWFIELD, IceFormation.Snowfield::size),
          java.util.Map.entry(PERMAFROST, IceFormation.Permafrost::size),
          java.util.Map.entry(SUNSTONE, AmberFormation.Sunstone::size),
          java.util.Map.entry(COPAL, AmberFormation.Copal::size),
          java.util.Map.entry(ROSIN, AmberFormation.Rosin::size),
          java.util.Map.entry(SUNDEW, AmberFormation.Sundew::size),
          java.util.Map.entry(OBSIDIAN, CinderFormation.Obsidian::size),
          java.util.Map.entry(SCORIA, CinderFormation.Scoria::size),
          java.util.Map.entry(KILN, CinderFormation.Kiln::size),
          java.util.Map.entry(CALDERA, CalderaFormation::size),
          java.util.Map.entry(THUNDERHEAD, LightningFormation.Thunderhead::size),
          java.util.Map.entry(STORMGLASS, LightningFormation.Stormglass::size),
          java.util.Map.entry(AFTERSHOCK, LightningFormation.Aftershock::size),
          java.util.Map.entry(TEMPEST, LightningFormation.Tempest::size),
          java.util.Map.entry(METEORITE, MeteoriteFormation::size),
          java.util.Map.entry(ECLIPSE, SkyFormation.Eclipse::size),
          java.util.Map.entry(AURORA, SkyFormation.Aurora::size),
          java.util.Map.entry(MOREL, GroveFormation.Morel::size),
          java.util.Map.entry(TRUFFLE, GroveFormation.Truffle::size),
          java.util.Map.entry(LICHEN, GroveFormation.Lichen::size),
          java.util.Map.entry(ATOLL, ReefEdgeFormation.Atoll::size),
          java.util.Map.entry(LAGOON, ReefEdgeFormation.Lagoon::size),
          java.util.Map.entry(NACRE, ReefEdgeFormation.Nacre::size),
          java.util.Map.entry(FAIRYRING, FairyringFormation::size));

  static LayeredGeode sculpted(String recipe) {
    for (var kind : BEDS.keySet()) if (kind.recipe.equals(recipe)) return kind;
    return null;
  }

  static LayeredGeode namedBed(String name) {
    if ("stormglass".equals(name)) return null;
    if ("stormglass_regular".equals(name)) return STORMGLASS;
    for (var kind : BEDS.keySet()) if (kind.name().toLowerCase(Locale.ROOT).equals(name)) return kind;
    return null;
  }

  PhysicalFormation bed(int span) {
    return BEDS.get(this).apply(span);
  }

  ItemStack template() {
    var stack = GeodeShell.unopenedLayered();
    var data = stack.get(DataComponents.CUSTOM_DATA).copyTag();
    data.putString("examplemod:layers", recipe);
    stack.set(DataComponents.CUSTOM_DATA, CustomData.of(data));
    display(stack);
    return stack;
  }

  private void display(ItemStack stack) {
    stack.set(DataComponents.ITEM_MODEL, Identifier.fromNamespaceAndPath(ExampleMod.MODID, id));
    stack.set(DataComponents.ITEM_NAME, Component.translatable("item.examplemod." + id));
  }

  static void display(ItemStack stack, SpecimenVolume volume) {
    if (volume.physical!=null && volume.physical.layout.bed instanceof RolledFormation) {
      GeodeShell.LAYERED.display(stack);
      return;
    }
    if (!volume.shells().isEmpty()) {
      var recipe = String.join("/", volume.shells().stream().map(Enum::name).toList())
          + "/" + volume.deposit().name();
      for (var geode : values()) {
        if (geode.recipe.equals(recipe)) {
          geode.display(stack);
          return;
        }
      }
    }
    GeodeShell.of(volume).display(stack);
  }
}
