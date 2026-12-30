package com.example.examplemod;

import com.example.examplemod.SpecimenVolume.Crust;
import com.example.examplemod.SpecimenVolume.Deposit;
import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.CustomData;

/** The visible shell describes the rock. The buried shape and reward are private to the study. */
public enum GeodeShell {
  SANDSTONE("excavation_specimen", "block.examplemod.excavation_specimen"),
  HARDENED("hardened_geode", "item.examplemod.hardened_specimen"),
  BANDED("banded_geode", "item.examplemod.badlands_specimen"),
  SPIRED("spired_geode", "item.examplemod.spired_geode"),
  RIPPLED("rippled_geode", "item.examplemod.rippled_geode"),
  MOSSY("mossy_geode", "item.examplemod.mossy_geode"),
  SALT("salt_geode", "item.examplemod.salt_geode"),
  SHALE("shale_geode", "item.examplemod.shale_geode"),
  MICA("mica_geode", "item.examplemod.mica_geode"),
  FAULTED("faulted_geode", "item.examplemod.faulted_geode"),
  FROSTBOUND("frostbound_geode", "item.examplemod.frostbound_geode"),
  RIVERBED("riverbed_geode", "item.examplemod.riverbed_geode"),
  AMBER("amber_geode", "item.examplemod.amber_geode"),
  BASALT("basalt_geode", "item.examplemod.basalt_geode"),
  CINDER("cinder_geode", "item.examplemod.cinder_geode"),
  WHISPERING("whispering_geode", "item.examplemod.whispering_geode"),
  BROOD("brood_geode", "item.examplemod.brood_geode"),
  MIRROR("mirror_geode", "item.examplemod.mirror_geode"),
  ORBIT("orbit_geode", "item.examplemod.orbit_geode"),
  VOID("void_geode", "item.examplemod.void_geode"),
  STARFALL("starfall_geode", "item.examplemod.starfall_geode"),
  REEDED("reeded_geode", "item.examplemod.reeded_geode"),
  CORAL("coral_geode", "item.examplemod.coral_geode"),
  HONEYCOMB("honeycomb_geode", "item.examplemod.honeycomb_geode"),
  TUFA("tufa_geode", "item.examplemod.tufa_geode"),
  DRIPSTONE("dripstone_geode", "item.examplemod.dripstone_geode"),
  BOG("bog_geode", "item.examplemod.bog_geode"),
  PETRIFIED("petrified_geode", "item.examplemod.petrified_geode"),
  FULGURITE("fulgurite_geode", "item.examplemod.fulgurite_geode"),
  LODESTONE("lodestone_geode", "item.examplemod.lodestone_geode"),
  MYCELIAL("mycelial_geode", "item.examplemod.mycelial_geode"),
  LAYERED("layered_geode", "item.examplemod.layered_geode");

  static final String UNOPENED = "examplemod:unopened_geode";
  private final Identifier model;
  private final String label;

  GeodeShell(String model, String label) {
    this.model = Identifier.fromNamespaceAndPath(ExampleMod.MODID, model);
    this.label = label;
  }

  static GeodeShell of(SpecimenVolume volume) {
    if (!volume.shells().isEmpty()) return LAYERED;
    if (volume.hardened()) return HARDENED;
    return volume.crust() == Crust.STANDARD ? SANDSTONE : regional(volume.deposit());
  }

  static GeodeShell regional(Deposit deposit) {
    return switch (deposit) {
      case PLAIN -> BANDED;
      case ERODED -> SPIRED;
      case DESERT -> RIPPLED;
      case WOODED -> MOSSY;
      case SALT -> SALT;
      case SHALE -> SHALE;
      case MICA -> MICA;
      case FAULTED -> FAULTED;
      case FROSTBOUND -> FROSTBOUND;
      case RIVERBED -> RIVERBED;
      case AMBER -> AMBER;
      case BASALT -> BASALT;
      case CINDER -> CINDER;
      case WHISPERING -> WHISPERING;
      case BROOD -> BROOD;
      case MIRROR -> MIRROR;
      case ORBIT -> ORBIT;
      case VOID -> VOID;
      case STARFALL -> STARFALL;
      case REEDED -> REEDED;
      case CORAL -> CORAL;
      case HONEYCOMB -> HONEYCOMB;
      case TUFA -> TUFA;
      case DRIPSTONE -> DRIPSTONE;
      case BOG -> BOG;
      case PETRIFIED -> PETRIFIED;
      case FULGURITE -> FULGURITE;
      case LODESTONE -> LODESTONE;
      case MYCELIAL -> MYCELIAL;
    };
  }

  int bandColor(int tone) {
    return switch (this) {
      case SANDSTONE -> shade(tone, 0xb47759, 0xc58b66, 0xf4c778, 0xffdf98);
      case HARDENED -> shade(tone, 0x392f31, 0x69555d, 0x846979, 0xd8b491);
      case BANDED -> shade(tone, 0x883e36, 0xb54631, 0xd96139, 0xe48740);
      case SPIRED -> shade(tone, 0x883e36, 0xd96139, 0xecd5b9, 0xfff6e2);
      case RIPPLED -> shade(tone, 0xa56c47, 0xd89e65, 0xffda90, 0xffecae);
      case MOSSY -> shade(tone, 0x51372c, 0x644230, 0x718540, 0xa7ac54);
      default -> RegionalChallenge.valueOf(name()).bandColor(tone);
    };
  }

  static int shade(int tone, int shadow, int stone, int ridge, int signal) {
    return tone == 0 ? shadow : tone == 1 ? stone : tone == 2 ? ridge : signal;
  }

  public static ItemStack unopenedLayered() {
    var stack = new ItemStack(ExampleMod.SPECIMEN_ITEM.get());
    var data = new CompoundTag();
    data.putString(UNOPENED, LAYERED.name());
    stack.set(DataComponents.CUSTOM_DATA, CustomData.of(data));
    LAYERED.display(stack);
    return stack;
  }

  void display(ItemStack stack) {
    stack.set(DataComponents.ITEM_MODEL, model);
    stack.set(DataComponents.ITEM_NAME, Component.translatable(label));
  }

  /** Creative supplies a reusable template. Each placed copy receives its own sealed discovery. */
  public static ItemStack unopened(Deposit deposit) {
    var stack = new ItemStack(ExampleMod.SPECIMEN_ITEM.get());
    var data = new CompoundTag();
    data.putString(UNOPENED, deposit.name());
    stack.set(DataComponents.CUSTOM_DATA, CustomData.of(data));
    regional(deposit).display(stack);
    return stack;
  }

  static ItemStack core(boolean hard) {
    var stack = new ItemStack(ExampleMod.SPECIMEN_ITEM.get());
    var data = new CompoundTag();
    var shell = hard ? HARDENED : SANDSTONE;
    data.putString(UNOPENED,shell.name());
    stack.set(DataComponents.CUSTOM_DATA,CustomData.of(data));
    shell.display(stack);
    return stack;
  }

  static boolean freshPhysical(ItemStack source) {
    var data = source.getOrDefault(DataComponents.CUSTOM_DATA, CustomData.EMPTY).copyTag();
    String recipe = data.getStringOr("examplemod:layers", "");
    return !data.contains(ArtifactProfile.KEY) && !data.contains(SpecimenBlockEntity.KEY)
        && (SANDSTONE.name().equals(data.getStringOr(UNOPENED,""))
            || HARDENED.name().equals(data.getStringOr(UNOPENED,""))
            || OutcropFormation.enabled(data.getStringOr(UNOPENED, ""))
            || LAYERED.name().equals(data.getStringOr(UNOPENED, ""))
        && (rollable(recipe) || LayeredGeode.sculpted(recipe) != null
            || LayeredGeode.REEF.recipe.equals(recipe) || LayeredGeode.MOONSTONE.recipe.equals(recipe)
            || GeodeItem.tall(data)));
  }

  private static boolean rollable(String recipe) {
    if (recipe.isEmpty()) return true;
    int slash=recipe.lastIndexOf('/');
    if (slash<=0 || recipe.length()>80 || RegionalStudies.parseLayers(recipe.substring(0,slash)).isEmpty()
        || LayeredGeode.sculpted(recipe)!=null || LayeredGeode.REEF.recipe.equals(recipe)
        || LayeredGeode.MOONSTONE.recipe.equals(recipe)) return false;
    var bed=OutcropFormation.ofDeposit(recipe.substring(slash+1),1);
    return bed!=null && RolledFormation.eligible(bed.deposit);
  }

  static ItemStack placed(ItemStack source, RandomSource random) {
    var stack = source.copyWithCount(1);
    var data = stack.getOrDefault(DataComponents.CUSTOM_DATA, CustomData.EMPTY).copyTag();
    // Only explicit, fresh templates can roll. Old saves and loot keep their existing seals.
    if (!data.contains(UNOPENED) || data.contains(ArtifactProfile.KEY)
        || data.contains(SpecimenBlockEntity.KEY)) return stack;
    String name = data.getStringOr(UNOPENED, "");
    if (name.equals(SANDSTONE.name()) || name.equals(HARDENED.name())) {
      data.remove(UNOPENED);
      stack.set(DataComponents.CUSTOM_DATA,CustomData.of(data));
      SpecimenBlockEntity.write(stack,new SpecimenVolume(new byte[0],0,name.equals(HARDENED.name())));
      new ArtifactProfile(random.nextLong(),1,ArtifactProfile.Matrix.SANDSTONE,
          ArtifactProfile.Find.RESONANT_CORE).write(stack);
      return stack;
    }
    if (name.equals(LAYERED.name())) {
      String recipe = data.getStringOr("examplemod:layers", "");
      var study = RegionalStudies.layered(random.nextLong(), recipe);
      if (study.isEmpty()) return stack;
      data.remove(UNOPENED);
      data.remove("examplemod:layers");
      if (rollable(recipe) && !GeodeItem.tall(data)) data.putBoolean(RolledFormation.MARKER,true);
      data.merge(study.get(DataComponents.CUSTOM_DATA).copyTag());
      stack.set(DataComponents.CUSTOM_DATA, CustomData.of(data));
      LayeredGeode.display(stack, SpecimenBlockEntity.read(study));
      return stack;
    }
    for (var deposit : Deposit.values()) {
      if (!deposit.name().equals(name)) continue;
      var study = RegionalStudies.sample(random.nextLong(), deposit);
      data.remove(UNOPENED);
      data.merge(study.get(DataComponents.CUSTOM_DATA).copyTag());
      stack.set(DataComponents.CUSTOM_DATA, CustomData.of(data));
      regional(deposit).display(stack);
      break;
    }
    return stack;
  }
}
