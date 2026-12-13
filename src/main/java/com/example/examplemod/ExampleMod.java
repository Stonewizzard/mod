package com.example.examplemod;

import org.slf4j.Logger;
import com.mojang.serialization.MapCodec;
import net.neoforged.neoforge.common.loot.IGlobalLootModifier;
import net.neoforged.neoforge.registries.NeoForgeRegistries;

import com.mojang.logging.LogUtils;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.SpawnEggItem;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.neoforged.neoforge.event.entity.EntityAttributeCreationEvent;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.gamerules.GameRules;
import net.neoforged.neoforge.event.entity.living.LivingDropsEvent;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.MapColor;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.config.ModConfig;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.event.lifecycle.FMLCommonSetupEvent;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.BuildCreativeModeTabContentsEvent;
import net.neoforged.neoforge.event.server.ServerStartingEvent;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;

// The value here should match an entry in the META-INF/neoforge.mods.toml file
@Mod(ExampleMod.MODID)
public class ExampleMod {
    // Define mod id in a common place for everything to reference
    public static final String MODID = "examplemod";
    // Directly reference a slf4j logger
    public static final Logger LOGGER = LogUtils.getLogger();
    // Create a Deferred Register to hold Blocks which will all be registered under the "examplemod" namespace
    public static final DeferredRegister.Blocks BLOCKS = DeferredRegister.createBlocks(MODID);
    // Create a Deferred Register to hold Items which will all be registered under the "examplemod" namespace
    public static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(MODID);
    // Create a Deferred Register to hold CreativeModeTabs which will all be registered under the "examplemod" namespace
    public static final DeferredRegister<CreativeModeTab> CREATIVE_MODE_TABS = DeferredRegister.create(Registries.CREATIVE_MODE_TAB, MODID);

    static final DeferredRegister<SoundEvent> SOUNDS = DeferredRegister.create(Registries.SOUND_EVENT, MODID);
    public static final DeferredHolder<SoundEvent, SoundEvent> CRUNCHER_BITE =
            SOUNDS.register("entity.cruncher.bite", id -> SoundEvent.createVariableRangeEvent(id));

    public static final DeferredRegister.Entities ENTITIES = DeferredRegister.createEntities(MODID);
    public static final DeferredHolder<EntityType<?>, EntityType<Cruncher>> CRUNCHER =
            ENTITIES.registerEntityType("cruncher", Cruncher::new, MobCategory.CREATURE,
                    builder -> builder.sized(1.9F, 1.75F).fireImmune().clientTrackingRange(10));
    public static final DeferredHolder<EntityType<?>, EntityType<SkulkParasite>> SKULK_PARASITE =
            ENTITIES.registerEntityType("skulk_parasite", SkulkParasite::new, MobCategory.MONSTER,
                    builder -> builder.sized(0.75F, 0.4F).clientTrackingRange(8));
    public static final DeferredHolder<EntityType<?>, EntityType<SkulkZombie>> SKULK_ZOMBIE =
            ENTITIES.registerEntityType("skulk_zombie", SkulkZombie::new, MobCategory.MONSTER,
                    builder -> builder.sized(0.6F, 1.95F).clientTrackingRange(8));
    public static final DeferredHolder<EntityType<?>, EntityType<SkulkCow>> SKULK_COW =
            ENTITIES.registerEntityType("skulk_cow", SkulkCow::new, MobCategory.MONSTER,
                    builder -> builder.sized(0.9F, 1.4F).clientTrackingRange(8));
    public static final DeferredItem<SpawnEggItem> SKULK_PARASITE_SPAWN_EGG = ITEMS.registerItem(
            "skulk_parasite_spawn_egg", p -> new SpawnEggItem(p.spawnEgg(SKULK_PARASITE.get())));

    // This creative spawn egg creates a Cruncher immediately; the block egg still hatches.
    public static final DeferredItem<SpawnEggItem> CRUNCHER_SPAWN_EGG = ITEMS.registerItem(
            "cruncher_spawn_egg", p -> new SpawnEggItem(p.spawnEgg(CRUNCHER.get())));
    public static final DeferredBlock<CruncherEggBlock> CRUNCHER_EGG = BLOCKS.registerBlock(
            "cruncher_egg", CruncherEggBlock::new, p -> p.strength(0.5F).noOcclusion());
    public static final DeferredItem<BlockItem> CRUNCHER_EGG_ITEM = ITEMS.registerSimpleBlockItem("cruncher_egg", CRUNCHER_EGG);
    public static final DeferredBlock<AncientGeodeBlock> ANCIENT_GEODE = BLOCKS.registerBlock(
            "ancient_geode", AncientGeodeBlock::new, p -> p.strength(3.0F, 9.0F).noOcclusion());
    public static final DeferredItem<BlockItem> ANCIENT_GEODE_ITEM = ITEMS.registerSimpleBlockItem("ancient_geode", ANCIENT_GEODE);
    public static final DeferredItem<Item> RARE_ANCIENT_ARTIFACT = ITEMS.registerSimpleItem("rare_ancient_artifact",p->p.stacksTo(1).rarity(net.minecraft.world.item.Rarity.RARE));

    // Register the codec used by our sniffer death-loot JSON.
    public static final DeferredRegister<MapCodec<? extends IGlobalLootModifier>> LOOT_MODIFIERS =
            DeferredRegister.create(NeoForgeRegistries.Keys.GLOBAL_LOOT_MODIFIER_SERIALIZERS, MODID);
    public static final DeferredHolder<MapCodec<? extends IGlobalLootModifier>, MapCodec<SnifferHeadLootModifier>> SNIFFER_HEAD_LOOT =
            LOOT_MODIFIERS.register("sniffer_head", () -> SnifferHeadLootModifier.CODEC);

    public static final DeferredHolder<MapCodec<? extends IGlobalLootModifier>, MapCodec<SnifferDebrisLootModifier>> SNIFFER_DEBRIS_LOOT =
            LOOT_MODIFIERS.register("sniffer_debris", () -> SnifferDebrisLootModifier.CODEC);

    public static final DeferredHolder<MapCodec<? extends IGlobalLootModifier>, MapCodec<SpecimenCacheLootModifier>> SPECIMEN_CACHE_LOOT =
            LOOT_MODIFIERS.register("specimen_cache", () -> SpecimenCacheLootModifier.CODEC);

    public static final DeferredHolder<MapCodec<? extends IGlobalLootModifier>, MapCodec<OminousGeodeLootModifier>> OMINOUS_GEODE_LOOT =
            LOOT_MODIFIERS.register("ominous_geode", () -> OminousGeodeLootModifier.CODEC);

    // Placeholder reward; future artifact components can be selected by the debris loot modifier.
    public static final DeferredItem<Item> ANCIENT_ARTIFACT = ITEMS.registerSimpleItem("ancient_artifact",p->p.stacksTo(1));

    public static final DeferredBlock<SpecimenBlock> SPECIMEN = BLOCKS.registerBlock(
            "excavation_specimen", SpecimenBlock::new, p -> p.strength(0.8F).noOcclusion().dynamicShape()
                    .pushReaction(net.minecraft.world.level.block.Blocks.OBSIDIAN.defaultBlockState().getPistonPushReaction()));
    public static final DeferredItem<BlockItem> SPECIMEN_ITEM = ITEMS.registerSimpleBlockItem(
            "excavation_specimen", SPECIMEN, p -> p.stacksTo(1));

    public static final DeferredBlock<SurveyStandBlock> SURVEY_STAND = BLOCKS.registerBlock(
            "survey_stand", SurveyStandBlock::new, p -> p.strength(2.0F).noOcclusion());
    public static final DeferredItem<BlockItem> SURVEY_ITEM = ITEMS.registerSimpleBlockItem("survey_stand", SURVEY_STAND);

    public static final DeferredBlock<ArchaeologyTableBlock> ARCHAEOLOGY_TABLE=BLOCKS.registerBlock(
            "archaeology_table",ArchaeologyTableBlock::new,p->p.strength(2.0F).sound(net.minecraft.world.level.block.SoundType.WOOD).noOcclusion());
    public static final DeferredItem<BlockItem> ARCHAEOLOGY_TABLE_ITEM=ITEMS.registerSimpleBlockItem("archaeology_table",ARCHAEOLOGY_TABLE);
    public static final DeferredItem<Item> ARCHAEOLOGY_DRILL=ITEMS.registerSimpleItem("archaeology_drill",p->p.durability(256).enchantable(8).repairable(net.minecraft.world.item.Items.IRON_INGOT));
    public static final DeferredItem<Item> ARCHAEOLOGY_HAMMER=ITEMS.registerSimpleItem("archaeology_hammer",p->p.durability(192).enchantable(8).repairable(net.minecraft.world.item.Items.IRON_INGOT));
    public static final DeferredItem<Item> MAGNIFYING_GLASS=ITEMS.registerSimpleItem("magnifying_glass",p->p.stacksTo(1));
    public static final DeferredRegister<net.minecraft.world.level.block.entity.BlockEntityType<?>> BLOCK_ENTITIES=DeferredRegister.create(Registries.BLOCK_ENTITY_TYPE,MODID);
    public static final DeferredHolder<net.minecraft.world.level.block.entity.BlockEntityType<?>,
            net.minecraft.world.level.block.entity.BlockEntityType<SpecimenBlockEntity>> SPECIMEN_ENTITY =
            BLOCK_ENTITIES.register("excavation_specimen", () -> new net.minecraft.world.level.block.entity.BlockEntityType<>(
                    SpecimenBlockEntity::new, SPECIMEN.get()));
    public static final DeferredHolder<net.minecraft.world.level.block.entity.BlockEntityType<?>,net.minecraft.world.level.block.entity.BlockEntityType<ArchaeologyTableBlockEntity>> ARCHAEOLOGY_TABLE_ENTITY=
            BLOCK_ENTITIES.register("archaeology_table",()->new net.minecraft.world.level.block.entity.BlockEntityType<>(ArchaeologyTableBlockEntity::new,ARCHAEOLOGY_TABLE.get()));
    public static final DeferredHolder<net.minecraft.world.level.block.entity.BlockEntityType<?>,
            net.minecraft.world.level.block.entity.BlockEntityType<SurveyStandBlockEntity>> SURVEY_ENTITY =
            BLOCK_ENTITIES.register("survey_stand", () -> new net.minecraft.world.level.block.entity.BlockEntityType<>(
                    SurveyStandBlockEntity::new, SURVEY_STAND.get()));
    public static final DeferredRegister<net.minecraft.world.inventory.MenuType<?>> MENUS=DeferredRegister.create(Registries.MENU,MODID);
    public static final DeferredHolder<net.minecraft.world.inventory.MenuType<?>,net.minecraft.world.inventory.MenuType<ArchaeologyTableMenu>> ARCHAEOLOGY_TABLE_MENU=
            MENUS.register("archaeology_table",()->new net.minecraft.world.inventory.MenuType<>(ArchaeologyTableMenu::new,net.minecraft.world.flag.FeatureFlags.DEFAULT_FLAGS));

    // Keep the original saved ID so existing Example Blocks become Sniffer Heads.
    public static final DeferredBlock<SnifferSkullBlock> SNIFFER_SKULL = BLOCKS.registerBlock(
            "example_block", SnifferSkullBlock::new,
            p -> p.mapColor(MapColor.COLOR_RED).strength(1.5f, 6.0f).noOcclusion());
    // Creates a new BlockItem with the id "examplemod:example_block", combining the namespace and path
    public static final DeferredItem<BlockItem> SNIFFER_SKULL_ITEM = ITEMS.registerSimpleBlockItem("example_block", SNIFFER_SKULL);

    // Creates a new food item with the id "examplemod:example_id", nutrition 1 and saturation 2
    public static final DeferredItem<Item> EXAMPLE_ITEM = ITEMS.registerSimpleItem("example_item", p -> p.food(new FoodProperties.Builder()
            .alwaysEdible().nutrition(1).saturationModifier(2f).build()));

    // Creates a creative tab with the id "examplemod:example_tab" for the example item, that is placed after the combat tab
    public static final DeferredHolder<CreativeModeTab, CreativeModeTab> EXAMPLE_TAB = CREATIVE_MODE_TABS.register("example_tab", () -> CreativeModeTab.builder()
            .title(Component.translatable("itemGroup.examplemod")) //The language key for the title of your CreativeModeTab
            .withTabsBefore(CreativeModeTabs.COMBAT)
            .icon(() -> SNIFFER_SKULL_ITEM.get().getDefaultInstance())
            .displayItems((parameters, output) -> {
                FieldGuideContent.finalists().forEach(book->output.accept(book.get()));
                output.accept(SNIFFER_SKULL_ITEM.get()); // Our placeable block also appears in this mod tab.
                ArchaeologyContent.artifacts().forEach(output::accept);
                output.accept(SurveyContent.CHART.get());
                output.accept(SPECIMEN_ITEM.get());
                output.accept(SpecimenBlockEntity.hardenedSample());
                output.accept(SpecimenBlockEntity.badlandsSample());
                for (var deposit : SpecimenVolume.Deposit.values())
                    if (deposit != SpecimenVolume.Deposit.PLAIN
                            && (deposit != SpecimenVolume.Deposit.WOODED
                            || net.minecraft.core.registries.BuiltInRegistries.ENTITY_TYPE.containsKey(
                                    net.minecraft.resources.Identifier.parse("examplemod:rootsnout"))))
                        output.accept(RegionalStudies.sample(0x7ea4L, deposit));
                for (var pose : SpecimenVolume.Pose.values()) {
                    if (pose == SpecimenVolume.Pose.CORE) continue;
                    for (var crust : SpecimenVolume.Crust.values())
                        output.accept(SpecimenTip.sample(0x51deL, 2, crust, pose));
                }
                output.accept(CRUNCHER_EGG_ITEM.get());
                output.accept(RootsnoutContent.FOSSIL.get());
                output.accept(RootsnoutContent.EGG.get());
                output.accept(CRUNCHER_SPAWN_EGG.get());
                output.accept(SculkCollarContent.ITEM.get());
                output.accept(SKULK_PARASITE_SPAWN_EGG.get());
                output.accept(VaultContent.SEAL.get());
                output.accept(ANCIENT_GEODE_ITEM.get());
                output.accept(ARCHAEOLOGY_TABLE_ITEM.get());
                output.accept(ARCHAEOLOGY_DRILL.get());
                output.accept(ARCHAEOLOGY_HAMMER.get());
                output.accept(MAGNIFYING_GLASS.get());
                output.accept(SURVEY_ITEM.get());
                output.accept(ReconstructionContent.TABLE_ITEM.get());
                for (int i = 0; i < 5; i++) output.accept(ForgedFittings.item(i));
                output.accept(AncientForgeContent.CORE_ITEM.get());
                output.accept(AncientForgeContent.BRICKS_ITEM.get());
                output.accept(CastingBenchContent.ITEM.get());
                output.accept(AncientAnvilContent.ANVIL_ITEM.get());
                output.accept(AncientAnvilContent.IRON_FORGE_HAMMER.get());
                output.accept(AncientAnvilContent.RUNESTONE_ITEM.get());
                output.accept(AncientAnvilContent.CANOPY_KEYSTONE_ITEM.get());
                ForgeRunes.ITEMS.values().forEach(i->output.accept(i.get()));
                RuneglassContent.ITEMS.values().forEach(i->output.accept(i.get()));
                output.accept(RunicContent.ROD.get());
                output.accept(ThreadContent.SPOOL.get());
                output.accept(RunicContent.MILL_ITEM.get());
                output.accept(RunicContent.STONE_ITEM.get());
                output.accept(ForgeRunes.CORE.get());output.accept(ForgeRunes.SEAL.get());
                output.accept(DispatchContent.STYLUS.get());
                output.accept(AncientAnvilContent.SCRAP_ITEM.get());
                output.accept(AncientAnvilContent.INGOT.get());
                output.accept(AncientAnvilContent.CRYSTAL.get());
                output.accept(AncientAnvilContent.ENERGIZED_CRYSTAL.get());
                output.accept(WindwellContent.CENTER_ITEM.get());
                output.accept(WindwellContent.VENT_ITEM.get());
                output.accept(AncientAnvilContent.CRYSTAL_BLOCK_ITEM.get());
                output.accept(AncientAnvilContent.ENERGIZED_CRYSTAL_BLOCK_ITEM.get());
                output.accept(AncientAnvilContent.METAL_ITEM.get());
                output.accept(StrengthViseContent.ITEM.get());
                output.accept(AscenderContent.ITEM.get());
                ComponentStationContent.STATIONS.forEach(station->output.accept(station.item().get()));
                ReconstructionContent.pieces().forEach(output::accept);
                ArchaeologyContent.materials().forEach(output::accept);
                ArchaeologyContent.tools().forEach(output::accept);
                output.accept(ArchaeologyContent.SWORD.get());
                output.accept(ArchaeologyContent.MACE.get());
                output.accept(ArchaeologyContent.SPEAR.get());
                CreativePickaxeParts.variants().forEach(output::accept);
                CreativeGrowthTools.variants().forEach(output::accept);
                CreativeAncientParts.variants().forEach(output::accept);
            }).build());

    // The constructor for the mod class is the first code that is run when your mod is loaded.
    // FML will recognize some parameter types like IEventBus or ModContainer and pass them in automatically.
    public ExampleMod(IEventBus modEventBus, ModContainer modContainer) {
        modEventBus.addListener((EntityAttributeCreationEvent event) -> {
            event.put(RootsnoutContent.ROOTSNOUT.get(), Rootsnout.createAttributes().build());
            event.put(CRUNCHER.get(), Cruncher.createAttributes().build());
            event.put(VaultContent.SMITH.get(), VaultSmith.createAttributes().build());
            event.put(ForgeRunes.FORGEMASTER.get(),Forgemaster.attributes().build());
            event.put(SKULK_PARASITE.get(), SkulkParasite.createAttributes().build());
            event.put(SKULK_ZOMBIE.get(), SkulkZombie.createAttributes().build());
            event.put(SKULK_COW.get(), SkulkCow.createAttributes().build());
        });
        modEventBus.addListener((net.neoforged.neoforge.event.entity.RegisterSpawnPlacementsEvent event) ->
                event.register(SKULK_PARASITE.get(), net.minecraft.world.entity.SpawnPlacementTypes.ON_GROUND,
                        net.minecraft.world.level.levelgen.Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
                        SkulkParasite::checkSpawnRules,
                        net.neoforged.neoforge.event.entity.RegisterSpawnPlacementsEvent.Operation.REPLACE));
        ForgeRuneAutomation.FLUIDS.register(modEventBus);ForgeRuneAutomation.TYPES.register(modEventBus);
        RootsnoutContent.register();
        NeoForge.EVENT_BUS.addListener(net.neoforged.bus.api.EventPriority.LOWEST, Rootsnout::offer);
        ENTITIES.register(modEventBus);
        VaultContent.register();
        SOUNDS.register(modEventBus);
        SculkCollarContent.register(modEventBus);
        SkulkStatus.register(modEventBus);
        PickaxeEvents.register();
        NeoForge.EVENT_BUS.addListener(ForgeRunes::interact);
        modEventBus.addListener(ExcavationPayload::register);
        modEventBus.addListener(ComponentStationPayload::register);
        modEventBus.addListener(AnvilStrikePayload::register);
        modEventBus.addListener(ForgeRuneAutomation::register);
        modEventBus.addListener(AnvilFoundationPayload::register);
        modEventBus.addListener(ThreadTrailPayload::register);
        modEventBus.addListener(AnvilGuidePayload::register);
        net.neoforged.neoforge.common.NeoForge.EVENT_BUS.addListener(AnvilRecipes::register);
        net.neoforged.neoforge.common.NeoForge.EVENT_BUS.addListener(AnvilStages::register);
        net.neoforged.neoforge.common.NeoForge.EVENT_BUS.addListener(AnvilGuidePayload::sync);

        // Register the commonSetup method for modloading
        modEventBus.addListener(this::commonSetup);
        if (Boolean.getBoolean("examplemod.dropRegressionTests")) {
            modEventBus.addListener(SnifferHeadDropTests::register);
            modEventBus.addListener(SurveyStationTests::register);
            modEventBus.addListener(SurveyChartTests::register);
            modEventBus.addListener(QuarryCacheTests::register);
            modEventBus.addListener(SnifferDebrisTests::register);
            modEventBus.addListener(RootsnoutTests::register);
            modEventBus.addListener(RootsnoutFossilTests::register);
            modEventBus.addListener(CruncherTests::register);
            modEventBus.addListener(SkulkParasiteTests::register);
            modEventBus.addListener(DispatchTests::register);
            modEventBus.addListener(ArchaeologyTableTests::register);
            modEventBus.addListener(ExcavationTests::register);
            modEventBus.addListener(RegionalTests::register);
            modEventBus.addListener(SpecimenTests::register);
            modEventBus.addListener(SurveyStandTests::register);
            modEventBus.addListener(ReconstructionTests::register);
            modEventBus.addListener(CastingBenchTests::register);
            modEventBus.addListener(AncientForgeTests::register);
            modEventBus.addListener(AncientAnvilTests::register);
            modEventBus.addListener(AnvilFoundationTests::register);
            modEventBus.addListener(SculkCollarTests::register);
            modEventBus.addListener(AnvilBasinTests::register);
            modEventBus.addListener(AnvilStageTests::register);
            modEventBus.addListener(WindwellTests::register);
            modEventBus.addListener(AnvilGuideTests::register);
            modEventBus.addListener(AnvilCanopyTests::register);
            modEventBus.addListener(AnvilTierSixTests::register);
            modEventBus.addListener(AnvilSidePlacementTests::register);
            modEventBus.addListener(FittingTests::register);
            modEventBus.addListener(AnvilSmithingTests::register);
            modEventBus.addListener(ForgeRuneTests::register);
            modEventBus.addListener(RunicLinkTests::register);
            modEventBus.addListener(OrbCollectionTests::register);
            modEventBus.addListener(LapisMillTests::register);
            modEventBus.addListener(ForgeRuneAuditTests::register);
            modEventBus.addListener(VaultTests::register);
            modEventBus.addListener(FieldRouteTests::register);
            modEventBus.addListener(WorkshopJourneyTests::register);
            modEventBus.addListener(RuneglassTests::register);
            modEventBus.addListener(GrandPatternSafetyTests::register);
            modEventBus.addListener(ForgeRuneIntegrationTests::register);
            modEventBus.addListener(LargeAnvilTests::register);
            modEventBus.addListener(AncientScrapTests::register);
            modEventBus.addListener(FireboxProcessTests::register);
            modEventBus.addListener(AncientCrystalTests::register);
            modEventBus.addListener(PickaxeModifierTests::register);
            modEventBus.addListener(ModifierTierTests::register);
            modEventBus.addListener(InfluenceTests::register);
            modEventBus.addListener(ModifierExpansionTests::register);
            modEventBus.addListener(ModifierRewardTests::register);
            modEventBus.addListener(PickaxeAscensionTests::register);
            modEventBus.addListener(ThreadSpoolTests::register);
            modEventBus.addListener(PickaxeGrowthTests::register);
            modEventBus.addListener(PickaxeLevelSoundTests::register);
            modEventBus.addListener(ComponentWorkTests::register);
            modEventBus.addListener(StrengthViseTests::register);
            modEventBus.addListener(ComponentStationTests::register);
        }

        // Register the Deferred Register to the mod event bus so blocks get registered
        ArchaeologyContent.register();
        DispatchContent.register(modEventBus);
        ReconstructionContent.register();
        CastingBenchContent.register();
        AncientForgeContent.register();
        AncientAnvilContent.register();
        ForgedFittings.register();
        ForgeRunes.register();
        WindwellContent.register();
        RuneglassContent.register();
        AscenderContent.register();
        StrengthViseContent.register();
        ComponentStationContent.register();
        ThreadContent.register();
        NeoForge.EVENT_BUS.addListener(ThreadSpoolItem::tick);
        FieldGuideContent.register();
        RunicContent.register();
        BLOCKS.register(modEventBus);
        // Register the Deferred Register to the mod event bus so items get registered
        ITEMS.register(modEventBus);
        BLOCK_ENTITIES.register(modEventBus);
        MENUS.register(modEventBus);
        // Register the Deferred Register to the mod event bus so tabs get registered
        CREATIVE_MODE_TABS.register(modEventBus);
        SurveyContent.register();
        LOOT_MODIFIERS.register(modEventBus);

        // Register ourselves for server and other game events we are interested in.
        // Note that this is necessary if and only if we want *this* class (ExampleMod) to respond directly to events.
        // Do not add this line if there are no @SubscribeEvent-annotated functions in this class, like onServerStarting() below.
        NeoForge.EVENT_BUS.register(this);

        // Register the item to a creative tab
        modEventBus.addListener(this::addCreative);

        // Register our mod's ModConfigSpec so that FML can create and load the config file for us
        modContainer.registerConfig(ModConfig.Type.LOCAL, Config.SPEC);
    }

    private void commonSetup(FMLCommonSetupEvent event) {
        // Some common setup code
        LOGGER.info("HELLO FROM COMMON SETUP");

        if (Config.LOG_DIRT_BLOCK.getAsBoolean()) {
            LOGGER.info("DIRT BLOCK >> {}", BuiltInRegistries.BLOCK.getKey(Blocks.DIRT));
        }

        LOGGER.info("{}{}", Config.MAGIC_NUMBER_INTRODUCTION.get(), Config.MAGIC_NUMBER.getAsInt());

        Config.ITEM_STRINGS.get().forEach((item) -> LOGGER.info("ITEM >> {}", item));
    }

    // Add the Sniffer Head item to the building blocks tab
    private void addCreative(BuildCreativeModeTabContentsEvent event) {
        if(event.getTabKey()==CreativeModeTabs.COMBAT){event.accept(ArchaeologyContent.SWORD);event.accept(ArchaeologyContent.MACE);event.accept(ArchaeologyContent.SPEAR);}
        else if (event.getTabKey() == CreativeModeTabs.BUILDING_BLOCKS) {
            event.accept(AncientForgeContent.BRICKS_ITEM);
            event.accept(AncientAnvilContent.METAL_ITEM);
            event.accept(AncientAnvilContent.CRYSTAL_BLOCK_ITEM);
            event.accept(AncientAnvilContent.ENERGIZED_CRYSTAL_BLOCK_ITEM);
            event.accept(SNIFFER_SKULL_ITEM);
        } else if (event.getTabKey() == CreativeModeTabs.INGREDIENTS) {
            event.accept(AncientAnvilContent.SCRAP_ITEM);
            event.accept(AncientAnvilContent.INGOT);
            event.accept(AncientAnvilContent.CRYSTAL);
            event.accept(AncientAnvilContent.ENERGIZED_CRYSTAL);
            ArchaeologyContent.artifacts().forEach(event::accept);
            ArchaeologyContent.materials().forEach(event::accept);
            ReconstructionContent.pieces().forEach(event::accept);
        } else if (event.getTabKey() == CreativeModeTabs.SPAWN_EGGS) {
            event.accept(CRUNCHER_SPAWN_EGG);
            event.accept(SKULK_PARASITE_SPAWN_EGG);
        } else if (event.getTabKey() == CreativeModeTabs.NATURAL_BLOCKS) {
            event.accept(CRUNCHER_EGG_ITEM);
            event.accept(ANCIENT_GEODE_ITEM);
        } else if (event.getTabKey() == CreativeModeTabs.FUNCTIONAL_BLOCKS) {
            event.accept(ARCHAEOLOGY_TABLE_ITEM);
            event.accept(ReconstructionContent.TABLE_ITEM);
            event.accept(AncientForgeContent.CORE_ITEM);
            event.accept(AncientAnvilContent.ANVIL_ITEM);
            event.accept(AncientAnvilContent.RUNESTONE_ITEM);
            event.accept(AncientAnvilContent.CANOPY_KEYSTONE_ITEM);
            event.accept(AscenderContent.ITEM);
            ComponentStationContent.STATIONS.forEach(station->event.accept(station.item()));
            FieldGuideContent.finalists().forEach(event::accept);
        } else if (event.getTabKey() == CreativeModeTabs.TOOLS_AND_UTILITIES) {
            event.accept(ARCHAEOLOGY_DRILL);
            event.accept(ARCHAEOLOGY_HAMMER);
            event.accept(MAGNIFYING_GLASS);
            ArchaeologyContent.tools().forEach(event::accept);
        }
    }


    // Vanilla skips normal death-loot generation for baby mobs.
    @SubscribeEvent
    public void onBabySnifferDrops(LivingDropsEvent event) {
        var entity = event.getEntity();
        if (entity.getType() != EntityTypes.SNIFFER || !entity.isBaby()
                || !(entity.level() instanceof ServerLevel level)
                || !level.getGameRules().get(GameRules.MOB_DROPS)) {
            return;
        }
        // Avoid duplicates if another mod enables normal loot for this baby.
        if (event.getDrops().stream().anyMatch(drop -> drop.getItem().is(SNIFFER_SKULL_ITEM.get()))) {
            return;
        }
        event.getDrops().add(new ItemEntity(level, entity.getX(), entity.getY(), entity.getZ(),
                new ItemStack(SNIFFER_SKULL_ITEM.get())));
    }

    // You can use SubscribeEvent and let the Event Bus discover methods to call
    @SubscribeEvent
    public void onServerStarting(ServerStartingEvent event) {
        // Do something when the server starts
        LOGGER.info("HELLO from server starting");
    }
}
