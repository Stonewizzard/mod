package com.example.examplemod;

import net.minecraft.client.Minecraft;
import com.example.examplemod.client.RootsnoutModel;
import com.example.examplemod.client.SapwingModel;
import com.example.examplemod.client.SapwingRenderer;
import com.example.examplemod.client.CindercoilModel;
import com.example.examplemod.client.CindercoilRenderer;
import com.example.examplemod.client.RootsnoutRenderer;
import com.example.examplemod.client.CruncherModel;
import com.example.examplemod.client.VaultSmithRenderer;
import com.example.examplemod.client.VaultSmithModel;
import com.example.examplemod.client.CruncherRenderer;
import com.example.examplemod.client.SkulkParasiteModel;
import com.example.examplemod.client.SkulkAttachmentModel;
import com.example.examplemod.client.SkulkParasiteRenderer;
import com.example.examplemod.client.SkulkZombieRenderer;
import com.example.examplemod.client.SkulkCowRenderer;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.event.lifecycle.FMLClientSetupEvent;
import net.neoforged.neoforge.client.gui.ConfigurationScreen;
import net.neoforged.neoforge.client.gui.IConfigScreenFactory;

// This class will not load on dedicated servers. Accessing client side code from here is safe.
@Mod(value = ExampleMod.MODID, dist = Dist.CLIENT)
// You can use EventBusSubscriber to automatically register all static methods in the class annotated with @SubscribeEvent
@EventBusSubscriber(modid = ExampleMod.MODID, value = Dist.CLIENT)
public class ExampleModClient {
    public ExampleModClient(ModContainer container) {
        if(Boolean.getBoolean("examplemod.clientVisualQa")){
            net.neoforged.neoforge.common.NeoForge.EVENT_BUS.addListener(com.example.examplemod.client.ClientVisualQa::tick);
            net.neoforged.neoforge.common.NeoForge.EVENT_BUS.addListener(com.example.examplemod.client.ClientVisualQa::regionalFrame);
            net.neoforged.neoforge.common.NeoForge.EVENT_BUS.addListener(com.example.examplemod.client.ClientVisualQa::rendered);
        }
        net.neoforged.neoforge.common.NeoForge.EVENT_BUS.addListener(com.example.examplemod.client.InfluenceNameAnimation::tooltip);
        net.neoforged.neoforge.common.NeoForge.EVENT_BUS.addListener(com.example.examplemod.client.FieldGuideClient::open);
        net.neoforged.neoforge.common.NeoForge.EVENT_BUS.addListener(com.example.examplemod.client.MicroscopeScreen::open);
        net.neoforged.neoforge.common.NeoForge.EVENT_BUS.addListener(com.example.examplemod.client.LabLabels::tooltip);
        net.neoforged.neoforge.common.NeoForge.EVENT_BUS.addListener(com.example.examplemod.client.ForgePreview::click);
        net.neoforged.neoforge.common.NeoForge.EVENT_BUS.addListener(com.example.examplemod.client.ForgePreview::tick);
        net.neoforged.neoforge.common.NeoForge.EVENT_BUS.addListener(com.example.examplemod.client.WyrmValves::tick);
        net.neoforged.neoforge.common.NeoForge.EVENT_BUS.addListener(com.example.examplemod.client.SculkOffering::hint);
        net.neoforged.neoforge.common.NeoForge.EVENT_BUS.addListener(com.example.examplemod.client.AncientAnvilPreview::click);
        net.neoforged.neoforge.common.NeoForge.EVENT_BUS.addListener(com.example.examplemod.client.AncientAnvilPreview::tick);
        net.neoforged.neoforge.common.NeoForge.EVENT_BUS.addListener(com.example.examplemod.client.AncientAnvilOutline::extract);
        net.neoforged.neoforge.common.NeoForge.EVENT_BUS.addListener(com.example.examplemod.client.SpecimenRenderer::outline);
        net.neoforged.neoforge.common.NeoForge.EVENT_BUS.addListener(com.example.examplemod.client.AnvilHammerClient::click);
        net.neoforged.neoforge.common.NeoForge.EVENT_BUS.addListener(com.example.examplemod.client.ModifierTooltipPaging::tooltip);
        net.neoforged.neoforge.common.NeoForge.EVENT_BUS.addListener(com.example.examplemod.client.ModifierTooltipPaging::scroll);
        // Allows NeoForge to create a config screen for this mod's configs.
        // The config screen is accessed by going to the Mods screen > clicking on your mod > clicking on config.
        // Do not forget to add translations for your config options to the en_us.json file.
        container.registerExtensionPoint(IConfigScreenFactory.class, ConfigurationScreen::new);
    }

    @SubscribeEvent
    static void registerLayers(EntityRenderersEvent.RegisterLayerDefinitions event) {
        event.registerLayerDefinition(SapwingModel.LAYER, SapwingModel::createBodyLayer);
        event.registerLayerDefinition(CindercoilModel.LAYER, CindercoilModel::createBodyLayer);
        event.registerLayerDefinition(RootsnoutModel.LAYER, RootsnoutModel::createBodyLayer);
        event.registerLayerDefinition(CruncherModel.LAYER, CruncherModel::createBodyLayer);
        event.registerLayerDefinition(VaultSmithModel.LAYER, VaultSmithModel::createBodyLayer);
        event.registerLayerDefinition(SkulkParasiteModel.LAYER, SkulkParasiteModel::createBodyLayer);
        event.registerLayerDefinition(SkulkAttachmentModel.ZOMBIE_LAYER, () -> SkulkAttachmentModel.createLayer(false));
        event.registerLayerDefinition(SkulkAttachmentModel.COW_LAYER, () -> SkulkAttachmentModel.createLayer(true));
    }

    @SubscribeEvent
    static void registerRenderers(EntityRenderersEvent.RegisterRenderers event) {
        event.registerBlockEntityRenderer(RootsnoutContent.BED_ENTITY.get(),com.example.examplemod.client.RootsnoutBedRenderer::new);
        event.registerBlockEntityRenderer(ExampleMod.SURVEY_ENTITY.get(),com.example.examplemod.client.SurveyStandRenderer::new);
        event.registerBlockEntityRenderer(LabContent.IMAGER_ENTITY.get(),com.example.examplemod.client.StrataImagerRenderer::new);
        event.registerBlockEntityRenderer(LabContent.SCOPE_ENTITY.get(),com.example.examplemod.client.MicroscopeRenderer::new);
        event.registerBlockEntityRenderer(LabContent.LOCATOR_ENTITY.get(),com.example.examplemod.client.SurfaceLocatorRenderer::new);
        event.registerBlockEntityRenderer(ExampleMod.SPECIMEN_ENTITY.get(),com.example.examplemod.client.SpecimenRenderer::new);
        event.registerBlockEntityRenderer(SculkCollarContent.ENTITY.get(), com.example.examplemod.client.SculkCollarRenderer::new);
        event.registerBlockEntityRenderer(ExampleMod.ARCHAEOLOGY_TABLE_ENTITY.get(),com.example.examplemod.client.ArchaeologyTableRenderer::new);
        event.registerBlockEntityRenderer(CastingBenchContent.ENTITY.get(),com.example.examplemod.client.CastingBenchRenderer::new);
        event.registerBlockEntityRenderer(ReconstructionContent.ENTITY.get(),com.example.examplemod.client.AncientForgeRenderer::new);
        event.registerBlockEntityRenderer(AncientAnvilContent.ENTITY.get(),com.example.examplemod.client.AncientAnvilRenderer::new);
        event.registerBlockEntityRenderer(WorkshopContent.ENTITY.get(),com.example.examplemod.client.WorkshopRenderer::new);
        event.registerBlockEntityRenderer(StrengthViseContent.ENTITY.get(),com.example.examplemod.client.StrengthViseRenderer::new);
        event.registerBlockEntityRenderer(ForgeRunes.ENTITY.get(),com.example.examplemod.client.ForgeRuneRenderer::new);
        event.registerEntityRenderer(SapwingContent.SAPWING.get(), SapwingRenderer::new);
        event.registerEntityRenderer(CindercoilContent.CINDERCOIL.get(), CindercoilRenderer::new);
        event.registerEntityRenderer(RootsnoutContent.ROOTSNOUT.get(), RootsnoutRenderer::new);
        // WorkshopRenderer draws the same silk continuously through the handoff.
        event.registerEntityRenderer(WorkshopContent.COCOON.get(), net.minecraft.client.renderer.entity.NoopRenderer::new);
        event.registerEntityRenderer(ExampleMod.CRUNCHER.get(), CruncherRenderer::new);
        event.registerEntityRenderer(VaultContent.SMITH.get(), VaultSmithRenderer::new);
        event.registerEntityRenderer(ForgeRunes.FORGEMASTER.get(),net.minecraft.client.renderer.entity.IronGolemRenderer::new);
        event.registerEntityRenderer(ExampleMod.SKULK_PARASITE.get(), SkulkParasiteRenderer::new);
        event.registerEntityRenderer(ExampleMod.SKULK_ZOMBIE.get(), SkulkZombieRenderer::new);
        event.registerBlockEntityRenderer(WindwellContent.ENTITY.get(),com.example.examplemod.client.WindwellRenderer::new);
        event.registerBlockEntityRenderer(RunicContent.MILL_ENTITY.get(),com.example.examplemod.client.LapisMillRenderer::new);
        event.registerEntityRenderer(ExampleMod.SKULK_COW.get(), SkulkCowRenderer::new);
    }

    @SubscribeEvent
    static void addInfectionLayers(EntityRenderersEvent.AddLayers event) {
        com.example.examplemod.client.AdaptiveSculkLayer.addLayers(event);
    }

    @SubscribeEvent
    static void infectionRenderState(net.neoforged.neoforge.client.renderstate.RegisterRenderStateModifiersEvent event) {
        com.example.examplemod.client.AdaptiveSculkLayer.modifiers(event);
    }

    @SubscribeEvent
    static void checkSculkRendering(net.neoforged.neoforge.data.event.GatherDataEvent.Client event) {
        if (Boolean.getBoolean("examplemod.sculkRenderCheck")) {
            try {
                com.example.examplemod.client.FieldGuideVisualRegression.run(event.getResourceManager(net.minecraft.server.packs.PackType.CLIENT_RESOURCES));
                com.example.examplemod.client.ComponentStationVisualRegression.run(event.getResourceManager(net.minecraft.server.packs.PackType.CLIENT_RESOURCES));
                com.example.examplemod.client.PickaxeTooltipRegression.run(event.getResourceManager(net.minecraft.server.packs.PackType.CLIENT_RESOURCES));
                com.example.examplemod.client.AscenderVisualRegression.run(event.getResourceManager(net.minecraft.server.packs.PackType.CLIENT_RESOURCES));
                com.example.examplemod.client.AncientAnvilVisualRegression.run(event.getResourceManager(net.minecraft.server.packs.PackType.CLIENT_RESOURCES));
                com.example.examplemod.client.AncientForgeVisualRegression.run(event.getResourceManager(net.minecraft.server.packs.PackType.CLIENT_RESOURCES));
                com.example.examplemod.client.ReconstructionVisualRegression.run(event.getResourceManager(net.minecraft.server.packs.PackType.CLIENT_RESOURCES));
                com.example.examplemod.client.ExcavationVisualRegression.run(
                        event.getResourceManager(net.minecraft.server.packs.PackType.CLIENT_RESOURCES));
                com.example.examplemod.client.ArchaeologyTableVisualRegression.run(
                        event.getResourceManager(net.minecraft.server.packs.PackType.CLIENT_RESOURCES));
            } catch(Exception failure){throw new IllegalStateException("Archaeology table visual check failed",failure);}
            com.example.examplemod.client.SculkRenderRegression.run(
                    event.getResourceManager(net.minecraft.server.packs.PackType.CLIENT_RESOURCES));
        }
    }

    @SubscribeEvent
    static void onClientSetup(FMLClientSetupEvent event) {
        // Some client setup code
        ExampleMod.LOGGER.info("HELLO FROM CLIENT SETUP");
        ExampleMod.LOGGER.info("MINECRAFT NAME >> {}", Minecraft.getInstance().getUser().getName());
    }

    @SubscribeEvent
    static void registerTableScreen(net.neoforged.neoforge.client.event.RegisterMenuScreensEvent event){
        event.register(ExampleMod.ARCHAEOLOGY_TABLE_MENU.get(),com.example.examplemod.client.ArchaeologyTableScreen::new);
        event.register(ReconstructionContent.MENU.get(),com.example.examplemod.client.ReconstructionTableScreen::new);
        event.register(AscenderContent.MENU.get(),com.example.examplemod.client.AscenderScreen::new);
        event.register(ComponentStationContent.MENU.get(),com.example.examplemod.client.ComponentStationScreen::new);
    }
}
