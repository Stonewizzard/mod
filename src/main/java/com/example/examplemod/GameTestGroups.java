package com.example.examplemod;

import java.util.EnumSet;
import java.util.Locale;
import net.neoforged.bus.api.IEventBus;

/** Only called by the dedicated regression run. The default includes every group. */
enum GameTestGroups {
  FIELD, WORKSHOP, EQUIPMENT, RUNES, SCULK, VAULT;

  static EnumSet<GameTestGroups> select(String request) {
    if (request == null || request.isBlank() || request.trim().equalsIgnoreCase("all"))
      return EnumSet.allOf(GameTestGroups.class);
    var groups = EnumSet.noneOf(GameTestGroups.class);
    for (String name : request.split(",", -1)) {
      // A typo must fail the run instead of silently dropping a requested group.
      groups.add(valueOf(name.trim().toUpperCase(Locale.ROOT)));
    }
    return groups;
  }

  static void register(IEventBus bus) {
    var groups = select(System.getenv("ANCIENT_GAME_TESTS"));
    if (groups.contains(FIELD)) {
      bus.addListener(WorkshopJourneyTests::register);
      bus.addListener(SnifferHeadDropTests::register);
      bus.addListener(SurveyStationTests::register);
      bus.addListener(SurveyChartTests::register);
      bus.addListener(QuarryCacheTests::register);
      bus.addListener(SnifferDebrisTests::register);
      bus.addListener(RootsnoutTests::register);
      bus.addListener(RootsnoutFossilTests::register);
      bus.addListener(CruncherTests::register);
      bus.addListener(ArchaeologyTableTests::register);
      bus.addListener(ExcavationTests::register);
      bus.addListener(RegionalTests::register);
      bus.addListener(SpecimenTests::register);
      bus.addListener(SurveyStandTests::register);
      bus.addListener(StrataImagerTests::register);
      bus.addListener(MicroscopeTests::register);
      bus.addListener(SurfaceLocatorTests::register);
    }
    if (groups.contains(WORKSHOP)) {
      bus.addListener(AncientForgeTests::register);
      bus.addListener(AncientAnvilTests::register);
      bus.addListener(AnvilFoundationTests::register);
      bus.addListener(AnvilBasinTests::register);
      bus.addListener(AnvilStageTests::register);
      bus.addListener(AnvilGuideTests::register);
      bus.addListener(AnvilCanopyTests::register);
      bus.addListener(AnvilTierSixTests::register);
      bus.addListener(AnvilSidePlacementTests::register);
      bus.addListener(AnvilSmithingTests::register);
      bus.addListener(LargeAnvilTests::register);
      bus.addListener(AncientScrapTests::register);
      bus.addListener(FireboxProcessTests::register);
      bus.addListener(AncientCrystalTests::register);
      bus.addListener(WorkshopTests::register);
      bus.addListener(CastingBenchTests::register);
    }
    if (groups.contains(EQUIPMENT)) {
      bus.addListener(ReconstructionTests::register);
      bus.addListener(FittingTests::register);
      bus.addListener(PickaxeModifierTests::register);
      bus.addListener(ModifierTierTests::register);
      bus.addListener(InfluenceTests::register);
      bus.addListener(ModifierExpansionTests::register);
      bus.addListener(ModifierRewardTests::register);
      bus.addListener(PickaxeAscensionTests::register);
      bus.addListener(PickaxeGrowthTests::register);
      bus.addListener(PickaxeLevelSoundTests::register);
      bus.addListener(ComponentWorkTests::register);
      bus.addListener(StrengthViseTests::register);
      bus.addListener(ComponentStationTests::register);
    }
    if (groups.contains(RUNES)) {
      bus.addListener(DispatchTests::register);
      bus.addListener(WindwellTests::register);
      bus.addListener(ForgeRuneTests::register);
      bus.addListener(RunicLinkTests::register);
      bus.addListener(OrbCollectionTests::register);
      bus.addListener(LapisMillTests::register);
      bus.addListener(ForgeRuneAuditTests::register);
      bus.addListener(RuneglassTests::register);
      bus.addListener(GrandPatternSafetyTests::register);
      bus.addListener(ForgeRuneIntegrationTests::register);
      bus.addListener(ThreadSpoolTests::register);
    }
    if (groups.contains(SCULK)) {
      bus.addListener(SkulkParasiteTests::register);
      bus.addListener(SculkCollarTests::register);
    }
    if (groups.contains(VAULT)) {
      bus.addListener(VaultTests::register);
    }
  }
}
