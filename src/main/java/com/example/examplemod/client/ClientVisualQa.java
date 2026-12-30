package com.example.examplemod.client;

import com.example.examplemod.FieldGuideNavigation;
import com.example.examplemod.GuideDesign;
import com.example.examplemod.ExampleMod;
import com.example.examplemod.GeodeGalleryFixture;
import com.google.gson.*;
import java.nio.file.*;
import java.nio.charset.StandardCharsets;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.components.events.ContainerEventHandler;
import net.minecraft.client.gui.components.events.GuiEventListener;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.ScreenEvent;

/** Development-only observation/control bridge. Input and screenshots come from the OS. */
public final class ClientVisualQa {
    private static final Gson JSON=new GsonBuilder().setPrettyPrinting().create();
    private static final Path DIRECTORY=Path.of(System.getProperty("examplemod.clientQaDirectory","build/client-qa"));
    private static FieldGuideNavigation navigation;
    private static boolean opened;
    private static volatile net.minecraft.core.BlockPos forgePosition;
    private static net.minecraft.core.BlockPos generatedForgePosition;private static boolean probeForgeWorldgen;
    private static volatile net.minecraft.core.BlockPos anvilPosition;
    private static volatile int feedCruncherId=-1;
    private static volatile net.minecraft.core.BlockPos assetsAnvil;
    private static long sequence,frames,lastWrite;
    private static long commandId=-1;

    public static void regionalFrame(net.neoforged.neoforge.event.tick.ServerTickEvent.Post event) {
        RegionalVisualQa.regionalFrame(event.getServer());
    }

    public static void tick(ClientTickEvent.Post event){
        if(!Boolean.getBoolean("examplemod.clientVisualQa"))return;
        var minecraft=Minecraft.getInstance();
        try{
            // 26.3 item components are world-bound: do not render item icons at the title screen.
            if(!opened&&minecraft.level!=null&&minecraft.player!=null&&minecraft.gui.screen()==null){open(minecraft);opened=true;}
            if(minecraft.gui.screen()==null)writeState(minecraft,null);
            Path commands=DIRECTORY.resolve("command.json");
            if(Files.isRegularFile(commands)){
                var command=JsonParser.parseString(Files.readString(commands)).getAsJsonObject();long id=command.get("id").getAsLong();
                if(id!=commandId){
                    commandId=id;
                    switch(command.get("action").getAsString()){
                        case "operator_items" -> minecraft.options.operatorItemsTab().set(command.get("enabled").getAsBoolean());
                        case "lab_fixture","lab_panel","lab_key","lab_place","lab_detail","lab_rail","lab_overview","lab_brush","lab_pickup","lab_shade",
                             "lab_scope","lab_mixed","lab_left","lab_right","lab_pair","lab_room","lab_take","lab_take_right",
                             "lab_locator","lab_install","lab_switch","lab_sight","lab_angle","lab_cover","lab_uncover","lab_bench" -> {
                            var action=command.get("action").getAsString();
                            var server=minecraft.getSingleplayerServer();
                            var uuid=minecraft.player.getUUID();
                            server.execute(()->LabVisualQa.command(server.getPlayerList().getPlayer(uuid),action));
                        }
                        case "survey_fixture","survey_top","survey_north","survey_east","survey_drill","survey_pickup","survey_overview","survey_shade"->{
                            var action=command.get("action").getAsString();
                            var server=minecraft.getSingleplayerServer();
                            var uuid=minecraft.player.getUUID();
                            server.execute(()->SurveyStandVisualQa.command(server.getPlayerList().getPlayer(uuid),action));
                        }
                        case "specimen_fixture","specimen_face","specimen_next","specimen_detail","specimen_pickup","specimen_floor","specimen_cruncher","specimen_ground"->{
                            SpecimenVisualQa.dispatch(minecraft,command.get("action").getAsString());
                        }
                        case "regional_fixture","regional_desert","regional_eroded","regional_wooded","regional_place","regional_face","regional_view","regional_gallery","regional_tower","regional_fork","regional_lip","regional_ground","regional_stand","regional_batch","regional_trio","regional_left","regional_center","regional_right","regional_top","regional_brood_stripe","regional_brood_mouth","regional_brood_mouth_east","regional_brood_reset","regional_offer_west","regional_offer_east","regional_offer_clear","regional_brood_west","regional_brood_east","regional_fault_north","regional_fault_south",
                             "regional_river_west","regional_river_east","regional_river_next_west","regional_river_next_east",
                             "regional_rosin","regional_amber_reset","regional_sapwing","regional_sapwing_aim","regional_continuous","regional_close","regional_threads","regional_wide","regional_resume","regional_done","regional_resin_w","regional_resin_e","regional_rosin_high","regional_rosin_low","regional_rosin_view",
                             "regional_coil","regional_coil_aim","regional_coil_wide","regional_coil_close","regional_coil_done",
                             "regional_arc_north","regional_arc_west","regional_arc_east","regional_star_legacy","regional_star_block","regional_star_clear",
                             "regional_star_reset","regional_star_north","regional_star_west","regional_star_east",
                             "regional_bog","regional_saltmarsh","regional_sundew",
                             "regional_fan_n","regional_fan_s",
                             "regional_truffle","regional_truffle_roof","regional_truffle_north","regional_truffle_south",
                             "regional_truffle_east","regional_truffle_west","regional_truffle_rear_high",
                             "regional_truffle_drain","regional_truffle_drain_high",
                             "regional_lichen_nw","regional_lichen_ne","regional_lichen_sw","regional_lichen_se",
                             "regional_lichen_west","regional_lichen_east","regional_spores","regional_nick_north","regional_nick_east","regional_clipped","regional_stump","regional_cinder_rim","regional_cinder_floor","regional_cinder_cooled","regional_stalk"->{
                            var action=command.get("action").getAsString();
                            var server=minecraft.getSingleplayerServer();
                            var uuid=minecraft.player.getUUID();
                            server.execute(()->RegionalVisualQa.command(server.getPlayerList().getPlayer(uuid),action));
                        }
                        case "geode_gallery" -> {
                            var server = minecraft.getSingleplayerServer();
                            var uuid = minecraft.player.getUUID();
                            int entry = command.get("entry").getAsInt();
                            var template = ExampleMod.GEODES_TAB.get().getDisplayItems().stream()
                                .skip(entry - 1L).findFirst().orElseThrow().copy();
                            server.execute(() -> GeodeGalleryFixture.command(
                                server.getPlayerList().getPlayer(uuid), command, template));
                        }
                        case "sizes_stormglass", "sizes_moonstone", "sizes_moon_recover", "sizes_moon_contact",
                             "sizes_legacy","sizes_legacy_bronze","sizes_legacy_eye","sizes_legacy_rows",
                             "sizes_legacy_1","sizes_legacy_2","sizes_legacy_3",
                             "sizes_legacy_4","sizes_legacy_5","sizes_legacy_6",
                             "sizes_grounded", "sizes_jump", "sizes_contact",
                             "sizes_recover","sizes_next0","sizes_next1","sizes_rest",
                             "sizes_reef","sizes_eye","sizes_side","sizes_back","sizes_crown","sizes_fan",
                             "sizes_setup","sizes_small","sizes_big","sizes_massive","sizes_face","sizes_gallery",
                             "specimen_flat","specimen_upright","specimen_diagonal","tip_detail","tip_oblique","tip_pickup","specimen_rim" ->
                            SpecimenVisualQa.dispatch(minecraft,command.get("action").getAsString());
                        case "runeglass_gallery","runeglass_lens","runeglass_pulse","rune_xp_fixture","pattern_fixture","pattern_lava_fixture","pattern_overview","rune_gallery","rune_detail","rune_workshop","rune_overview","rune_batch_fixture"->{var action=command.get("action").getAsString();var server=minecraft.getSingleplayerServer();var uuid=minecraft.player.getUUID();server.execute(()->ForgeRuneVisualQa.command(server.getPlayerList().getPlayer(uuid),action));}
                        case "open_book"->{navigation=new FieldGuideNavigation();minecraft.gui.setScreen(new FieldGuideScreen(navigation,command.has("design")?GuideDesign.valueOf(command.get("design").getAsString()):GuideDesign.MANUAL));}
                        case "seed_books"->{
                            var server=minecraft.getSingleplayerServer();var uuid=minecraft.player.getUUID();
                            server.execute(()->{var player=server.getPlayerList().getPlayer(uuid);int slot=0;for(var design:GuideDesign.values())player.getInventory().setItem(slot++,new net.minecraft.world.item.ItemStack(com.example.examplemod.FieldGuideContent.book(design).get()));player.inventoryMenu.broadcastChanges();});
                        }
                        case "forge_fixture"->{
                            var server=minecraft.getSingleplayerServer();var uuid=minecraft.player.getUUID();
                            server.execute(()->{var player=server.getPlayerList().getPlayer(uuid);var level=player.level();
                                forgePosition=new net.minecraft.core.BlockPos(12,player.blockPosition().getY(),14);
                                for(int x=-3;x<=3;x++)for(int z=-5;z<=3;z++)for(int y=0;y<=4;y++)level.setBlock(forgePosition.offset(x,y,z),net.minecraft.world.level.block.Blocks.AIR.defaultBlockState(),3);
                                level.setBlock(forgePosition,com.example.examplemod.AncientForgeContent.CORE.get().defaultBlockState(),3);
                                for(var part:com.example.examplemod.RuinedForgeStructure.PARTS)level.setBlock(part.at(forgePosition,net.minecraft.core.Direction.NORTH),com.example.examplemod.AncientForgeContent.BRICKS.get().defaultBlockState(),3);
                                var forge=(com.example.examplemod.ReconstructionTableBlockEntity)level.getBlockEntity(forgePosition);forge.pattern(1);
                                var finds=new com.example.examplemod.ArtifactProfile.Find[]{com.example.examplemod.ArtifactProfile.Find.PICKAXE_LEFT,com.example.examplemod.ArtifactProfile.Find.PICKAXE_BRIDGE,com.example.examplemod.ArtifactProfile.Find.PICKAXE_RIGHT,com.example.examplemod.ArtifactProfile.Find.TOOL_CONNECTOR,com.example.examplemod.ArtifactProfile.Find.TOOL_HANDLE};
                                var legacy=new java.util.ArrayList<net.minecraft.world.item.ItemStack>();for(int i=0;i<5;i++){var item=com.example.examplemod.ArchaeologyContent.reward(new com.example.examplemod.ExcavationStudy(new com.example.examplemod.ArtifactProfile(771+i,1,com.example.examplemod.ArtifactProfile.Matrix.SHALE,finds[i])));forge.setItem(i,item);legacy.add(item.copy());}
                                // Saved inventory from before forge assembly was removed; no assembly action is invoked.
                                forge.setItem(5,com.example.examplemod.ArtifactQuality.assemble(com.example.examplemod.ReconstructionPattern.PICKAXE,legacy));
                                player.getInventory().clearContent();player.setGameMode(net.minecraft.world.level.GameType.SURVIVAL);player.getAbilities().invulnerable=true;player.inventoryMenu.broadcastChanges();
                                player.connection.teleport(12.5,forgePosition.getY(),6,0,5);
                            });
                        }
                        case "windwell_fixture","windwell_face","windwell_board","windwell_tilt"->{
                            var action=command.get("action").getAsString();
                            var server=minecraft.getSingleplayerServer();
                            var uuid=minecraft.player.getUUID();
                            server.execute(()->WindwellVisualQa.command(server.getPlayerList().getPlayer(uuid),action));
                        }
                        case "forge_view","forge_damage","forge_repair","forge_obstruct","forge_strip_frame","forge_part_view"->{
                            var server=minecraft.getSingleplayerServer();var uuid=minecraft.player.getUUID();var action=command.get("action").getAsString();boolean close=command.has("close")&&command.get("close").getAsBoolean();
                            server.execute(()->{var player=server.getPlayerList().getPlayer(uuid);var level=player.level();
                                if(action.equals("forge_damage"))level.setBlock(com.example.examplemod.RuinedForgeStructure.PARTS.getLast().at(forgePosition,net.minecraft.core.Direction.NORTH),net.minecraft.world.level.block.Blocks.AIR.defaultBlockState(),3);
                                if(action.equals("forge_strip_frame"))for(var part:com.example.examplemod.RuinedForgeStructure.PARTS)level.setBlock(part.at(forgePosition,net.minecraft.core.Direction.NORTH),net.minecraft.world.level.block.Blocks.AIR.defaultBlockState(),3);
                                if(action.equals("forge_obstruct"))level.setBlock(com.example.examplemod.RuinedForgeStructure.PARTS.getLast().at(forgePosition,net.minecraft.core.Direction.NORTH),net.minecraft.world.level.block.Blocks.DIRT.defaultBlockState(),3);
                                if(action.equals("forge_part_view"))player.connection.teleport(11.5,forgePosition.getY(),10,0,14.5F);
                                if(action.equals("forge_repair"))for(var part:com.example.examplemod.RuinedForgeStructure.PARTS)level.setBlock(part.at(forgePosition,net.minecraft.core.Direction.NORTH),com.example.examplemod.AncientForgeContent.BRICKS.get().defaultBlockState(),3);
                                if(action.equals("forge_view")){if(close)player.connection.teleport(12.5,forgePosition.getY(),11.5,0,25);else player.connection.teleport(9.5,forgePosition.getY(),8,-29,0);}
                            });
                        }
                        case "melt_inventory"->{var server=minecraft.getSingleplayerServer();var uuid=minecraft.player.getUUID();server.execute(()->{var p=server.getPlayerList().getPlayer(uuid);p.getInventory().setItem(9,p.getInventory().getItem(0));p.getInventory().setItem(0,com.example.examplemod.ArchaeologyContent.specimen(445566,2));p.containerMenu.broadcastChanges();});}
                        case "feed_fixture"->{var server=minecraft.getSingleplayerServer();var uuid=minecraft.player.getUUID();server.execute(()->{var player=server.getPlayerList().getPlayer(uuid);var l=player.level();var p=forgePosition.offset(12,0,0);
                            for(int x=-3;x<=3;x++)for(int z=-3;z<=3;z++){l.setBlock(p.offset(x,-1,z),net.minecraft.world.level.block.Blocks.STONE.defaultBlockState(),3);for(int y=0;y<=3;y++)l.setBlock(p.offset(x,y,z),net.minecraft.world.level.block.Blocks.AIR.defaultBlockState(),3);}
                            var mob=com.example.examplemod.ExampleMod.CRUNCHER.get().create(l,net.minecraft.world.entity.EntitySpawnReason.COMMAND);mob.snapTo(p.getX()+.5,p.getY(),p.getZ()+.5,180,0);mob.setNoAi(true);l.addFreshEntity(mob);feedCruncherId=mob.getId();
                            player.setGameMode(net.minecraft.world.level.GameType.SURVIVAL);player.getAbilities().invulnerable=true;player.getInventory().setItem(12,player.getInventory().getItem(0));player.getInventory().setItem(0,com.example.examplemod.ArchaeologyContent.specimen(778899,0));player.inventoryMenu.broadcastChanges();player.connection.teleport(p.getX()+.5,p.getY(),p.getZ()-3,0,8);
                        });}
                        case "dispatch_fixture","dispatch_north","dispatch_south","dispatch_east","dispatch_west","dispatch_up","dispatch_down","dispatch_front","dispatch_back","dispatch_place","dispatch_pair","dispatch_rim","dispatch_receiver","dispatch_audit"->{
                            var action=command.get("action").getAsString();
                            var server=minecraft.getSingleplayerServer();
                            var uuid=minecraft.player.getUUID();
                            server.execute(()->DispatchVisualQa.command(server.getPlayerList().getPlayer(uuid),action));
                        }
                        case "mill_fixture","mill_bank","mill_face","mill_near","mill_far","mill_filled","mill_second","mill_angle"->{
                            var action=command.get("action").getAsString();
                            var server=minecraft.getSingleplayerServer();
                            var uuid=minecraft.player.getUUID();
                            server.execute(()->RunicScene.command(server.getPlayerList().getPlayer(uuid),action));
                        }
                        case "crystal_fixture","crystal_art","crystal_offhand","crystal_energized_offhand","crystal_drop_view"->{
                            var server=minecraft.getSingleplayerServer();var uuid=minecraft.player.getUUID();var action=command.get("action").getAsString();
                            server.execute(()->{var player=server.getPlayerList().getPlayer(uuid);var l=player.level();
                                if(action.equals("crystal_fixture")){
                                    var forge=(com.example.examplemod.ReconstructionTableBlockEntity)l.getBlockEntity(forgePosition);forge.clearContent();com.example.examplemod.ForgeAssembly.form(l,forgePosition);
                                    player.setGameMode(net.minecraft.world.level.GameType.SURVIVAL);player.getAbilities().invulnerable=true;player.getInventory().clearContent();
                                    player.getInventory().setItem(0,new net.minecraft.world.item.ItemStack(com.example.examplemod.AncientAnvilContent.CRYSTAL.get(),13));
                                    player.getInventory().setItem(1,new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.DIAMOND_BLOCK));
                                    player.getInventory().setItem(2,new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.IRON_INGOT));
                                    player.getInventory().setItem(3,new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.FLINT_AND_STEEL));
                                }else{
                                    var p=forgePosition.offset(10,0,0);
                                    if(action.equals("crystal_art")){
                                        for(int x=-3;x<=7;x++)for(int z=-7;z<=2;z++)for(int y=-1;y<=3;y++)l.setBlock(p.offset(x,y,z),(y==-1?net.minecraft.world.level.block.Blocks.STONE:net.minecraft.world.level.block.Blocks.AIR).defaultBlockState(),3);
                                        for(int x=0;x<2;x++)for(int y=0;y<2;y++){l.setBlock(p.offset(x,y,0),com.example.examplemod.AncientAnvilContent.CRYSTAL_BLOCK.get().defaultBlockState(),3);l.setBlock(p.offset(x+3,y,0),com.example.examplemod.AncientAnvilContent.ENERGIZED_CRYSTAL_BLOCK.get().defaultBlockState(),3);}
                                        for(int y=0;y<2;y++){l.setBlock(p.offset(-2,y,0),net.minecraft.world.level.block.Blocks.STONE_BRICKS.defaultBlockState(),3);l.setBlock(p.offset(6,y,0),net.minecraft.world.level.block.Blocks.AMETHYST_BLOCK.defaultBlockState(),3);}
                                        player.getInventory().setItem(0,new net.minecraft.world.item.ItemStack(com.example.examplemod.AncientAnvilContent.CRYSTAL.get(),2));
                                        player.getInventory().setItem(1,new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.IRON_INGOT));
                                        player.getInventory().setItem(2,new net.minecraft.world.item.ItemStack(com.example.examplemod.AncientAnvilContent.CRYSTAL_BLOCK_ITEM.get()));
                                        player.getInventory().setItem(4,new net.minecraft.world.item.ItemStack(com.example.examplemod.AncientAnvilContent.ENERGIZED_CRYSTAL_BLOCK_ITEM.get()));
                                        player.getInventory().setItem(5,new net.minecraft.world.item.ItemStack(com.example.examplemod.AncientAnvilContent.ENERGIZED_CRYSTAL.get(),2));
                                        player.setItemInHand(net.minecraft.world.InteractionHand.OFF_HAND,new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.IRON_INGOT));
                                    }else if(action.equals("crystal_energized_offhand")){
                                        player.setItemInHand(net.minecraft.world.InteractionHand.OFF_HAND,new net.minecraft.world.item.ItemStack(com.example.examplemod.AncientAnvilContent.ENERGIZED_CRYSTAL.get()));
                                    }else if(action.equals("crystal_offhand")){
                                        player.setItemInHand(net.minecraft.world.InteractionHand.OFF_HAND,new net.minecraft.world.item.ItemStack(com.example.examplemod.AncientAnvilContent.CRYSTAL.get()));
                                    }
                                    player.connection.teleport(p.getX()+2.5,p.getY(),p.getZ()-6.5,0,action.equals("crystal_drop_view")?32:5);
                                }
                                player.inventoryMenu.broadcastChanges();
                            });
                        }
                        case "casting_fixture","casting_close","casting_lip","casting_angle","casting_wide","casting_water","casting_hand"->{
                            var action=command.get("action").getAsString();
                            var server=minecraft.getSingleplayerServer();
                            var uuid=minecraft.player.getUUID();
                            server.execute(()->CastingVisualQa.command(server.getPlayerList().getPlayer(uuid),action));
                        }
                        case "alloy_inventory"->{var server=minecraft.getSingleplayerServer();var uuid=minecraft.player.getUUID();server.execute(()->{var player=server.getPlayerList().getPlayer(uuid);player.getInventory().clearContent();player.getInventory().setItem(0,new net.minecraft.world.item.ItemStack(com.example.examplemod.AncientAnvilContent.SCRAP_ITEM.get()));player.getInventory().setItem(1,new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.GOLD_INGOT));player.getInventory().setItem(2,new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.IRON_INGOT,2));player.getInventory().setItem(3,new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.FLINT_AND_STEEL));player.inventoryMenu.broadcastChanges();});}
                        case "thread_fixture","thread_bank","thread_air","thread_start","thread_face","thread_fund"->{
                            var action=command.get("action").getAsString();
                            var server=minecraft.getSingleplayerServer();
                            var uuid=minecraft.player.getUUID();
                            server.execute(()->ThreadVisualQa.command(server.getPlayerList().getPlayer(uuid),action));
                        }
                        case "tier6_preview_prongs","tier6_preview_collars","tier6_preview_entrances","tier6_preview_reset","tier6_preview_detail"->{
                            var server=minecraft.getSingleplayerServer();var uuid=minecraft.player.getUUID();var action=command.get("action").getAsString();
                            server.execute(()->{var player=server.getPlayerList().getPlayer(uuid);var l=player.level();
                                if(action.equals("tier6_preview_reset"))TierSixPreviewScene.reset(l);
                                else if(!action.equals("tier6_preview_detail"))TierSixPreviewScene.apply(l,anvilPosition,action.substring("tier6_preview_".length()));
                                player.setGameMode(net.minecraft.world.level.GameType.CREATIVE);player.getAbilities().flying=true;player.onUpdateAbilities();
                                if(action.equals("tier6_preview_detail")){
                                    switch(TierSixPreviewScene.current()){
                                        case "prongs"->player.connection.teleport(anvilPosition.getX()-13,anvilPosition.getY()+10,anvilPosition.getZ()-17,-38,-16);
                                        case "collars"->player.connection.teleport(anvilPosition.getX()+9,anvilPosition.getY()+4,anvilPosition.getZ()-7,-45,8);
                                        default->player.connection.teleport(anvilPosition.getX()-12,anvilPosition.getY()+5,anvilPosition.getZ()-20,-32,18);
                                    }
                                }else player.connection.teleport(anvilPosition.getX()-28,anvilPosition.getY()+18,anvilPosition.getZ()-34,-40,5);
                                com.example.examplemod.AncientAnvilBlockEntity.refresh(l,anvilPosition,l.getBlockState(anvilPosition));
                            });
                        }
                        case "runestone_wall","runestone_held","runestone_overview","runestone_canopy"->{
                            var server=minecraft.getSingleplayerServer();var uuid=minecraft.player.getUUID();var action=command.get("action").getAsString();
                            server.execute(()->{var player=server.getPlayerList().getPlayer(uuid);var l=player.level();player.setGameMode(net.minecraft.world.level.GameType.CREATIVE);player.getAbilities().flying=true;player.onUpdateAbilities();
                                if(action.equals("runestone_wall")||action.equals("runestone_held")){
                                    var base=anvilPosition.offset(26,0,0);var samples=java.util.List.of(com.example.examplemod.AncientAnvilContent.RUNESTONE.get(),net.minecraft.world.level.block.Blocks.POLISHED_DEEPSLATE,net.minecraft.world.level.block.Blocks.STONE_BRICKS);
                                    for(int x=-2;x<=13;x++)for(int z=-12;z<=3;z++)for(int y=-2;y<=5;y++)l.setBlock(base.offset(x,y,z),(y==-2?net.minecraft.world.level.block.Blocks.STONE:net.minecraft.world.level.block.Blocks.AIR).defaultBlockState(),3);
                                    for(int i=0;i<samples.size();i++)for(int x=0;x<3;x++)for(int y=-1;y<=1;y++)l.setBlock(base.offset(i*4+x,y,0),samples.get(i).defaultBlockState(),3);
                                    player.getInventory().clearContent();player.getInventory().setItem(0,new net.minecraft.world.item.ItemStack(com.example.examplemod.AncientAnvilContent.RUNESTONE_ITEM.get()));player.getInventory().setItem(1,new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.POLISHED_DEEPSLATE));player.getInventory().setItem(2,new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.IRON_INGOT));player.inventoryMenu.broadcastChanges();player.connection.teleport(base.getX()+5.5,base.getY()+.5,base.getZ()-6,0,14);
                                }else if(action.equals("runestone_canopy"))player.connection.teleport(anvilPosition.getX()-12,anvilPosition.getY()+13,anvilPosition.getZ()-20,-32,-5);
                                else player.connection.teleport(anvilPosition.getX()-23,anvilPosition.getY()+12,anvilPosition.getZ()-26,-42,8);
                            });
                        }
                        case "rootsnout_rise","rootsnout_sprout","rootsnout_walk","rootsnout_fixture","rootsnout_ground","rootsnout_pedestal","rootsnout_face","rootsnout_moss","rootsnout_helper","rootsnout_offer","rootsnout_side","rootsnout_overhead","rootsnout_open"->{
                            var action=command.get("action").getAsString();
                            var server=minecraft.getSingleplayerServer();
                            var uuid=minecraft.player.getUUID();
                            server.execute(()->RootsnoutVisualQa.command(server.getPlayerList().getPlayer(uuid),action));
                        }
                        case "tier6_fixture","tier6_clear_caps","tier6_view","tier6_crystal_view","tier6_recipe","tier6_blast_view","tier6_lens_red","tier6_lens_mixed","tier6_break_crystal","tier6_break_canopy","tier6_ready_fixture","tier6_break_outer_cap","tier6_break_foundation"->{
                            var server=minecraft.getSingleplayerServer();var uuid=minecraft.player.getUUID();var action=command.get("action").getAsString();int index=command.has("index")?command.get("index").getAsInt():0;
                            server.execute(()->{var player=server.getPlayerList().getPlayer(uuid);var l=player.level();var front=net.minecraft.core.Direction.NORTH;
                                if(action.equals("tier6_fixture")){
                                    anvilPosition=forgePosition.offset(40,8,0);
                                    for(int x=-19;x<=19;x++)for(int z=-19;z<=19;z++)for(int y=-5;y<=19;y++)l.setBlock(anvilPosition.offset(x,y,z),(y==-5?net.minecraft.world.level.block.Blocks.STONE:net.minecraft.world.level.block.Blocks.AIR).defaultBlockState(),3);
                                    for(int x=-7;x<=7;x++)for(int z=-7;z<=7;z++)l.setBlock(anvilPosition.offset(x,-2,z),net.minecraft.world.level.block.Blocks.STONE.defaultBlockState(),3);
                                    com.example.examplemod.AnvilCanopyTests.prepare(l,anvilPosition,front);com.example.examplemod.AnvilStageTests.fill(l,anvilPosition,front,com.example.examplemod.AnvilStages.all().get(2));
                                    player.setGameMode(net.minecraft.world.level.GameType.SURVIVAL);player.getAbilities().invulnerable=true;player.getInventory().clearContent();
                                    player.getInventory().setItem(0,new net.minecraft.world.item.ItemStack(com.example.examplemod.AncientAnvilContent.IRON_FORGE_HAMMER.get()));
                                    player.getInventory().setItem(1,new net.minecraft.world.item.ItemStack(com.example.examplemod.AncientAnvilContent.ENERGIZED_CRYSTAL_BLOCK_ITEM.get(),16));
                                    player.getInventory().setItem(2,new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.OBSIDIAN,4));player.getInventory().setItem(3,new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.END_CRYSTAL,4));
                                    player.getInventory().setItem(4,new net.minecraft.world.item.ItemStack(com.example.examplemod.AnvilTierSix.stainedGlass("light_blue").asItem(),25));player.getInventory().setItem(5,new net.minecraft.world.item.ItemStack(com.example.examplemod.AnvilTierSix.stainedGlass("red").asItem(),5));player.getInventory().setItem(6,new net.minecraft.world.item.ItemStack(com.example.examplemod.AncientAnvilContent.RUNESTONE_ITEM.get(),32));player.getInventory().setItem(7,new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.IRON_BLOCK,16));player.getInventory().setItem(8,new net.minecraft.world.item.ItemStack(com.example.examplemod.AnvilTierSix.collarSlab().asItem(),16));player.inventoryMenu.broadcastChanges();
                                }else if(action.equals("tier6_clear_caps")){
                                    for(var req:com.example.examplemod.AnvilStages.all().getLast().blocks())if(req.tag().equals(com.example.examplemod.AnvilTierSix.ENERGIZED)||req.tag().equals(com.example.examplemod.AnvilTierSix.OBSIDIAN))l.setBlock(req.at(anvilPosition,front),net.minecraft.world.level.block.Blocks.AIR.defaultBlockState(),3);
                                }else if(action.equals("tier6_ready_fixture")){
                                    com.example.examplemod.AnvilTierSixTests.prepare(l,anvilPosition,front,com.example.examplemod.AnvilTierSix.stainedGlass("light_blue"),true);player.getInventory().clearContent();player.getInventory().setItem(0,new net.minecraft.world.item.ItemStack(com.example.examplemod.AncientAnvilContent.IRON_FORGE_HAMMER.get()));player.inventoryMenu.broadcastChanges();
                                }else if(action.equals("tier6_break_outer_cap")){
                                    var at=com.example.examplemod.AnvilTierSix.requirements(com.example.examplemod.AnvilStages.all(),com.example.examplemod.AnvilTierSix.OBSIDIAN).getFirst().at(anvilPosition,front);l.destroyBlock(at,false);player.getInventory().setItem(2,new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.OBSIDIAN));player.inventoryMenu.broadcastChanges();
                                }else if(action.equals("tier6_break_foundation")){
                                    var at=com.example.examplemod.AncientAnvilStructure.foundation(anvilPosition,front).iterator().next();l.destroyBlock(at,false);player.getInventory().setItem(6,new net.minecraft.world.item.ItemStack(com.example.examplemod.AncientAnvilContent.RUNESTONE_ITEM.get()));player.inventoryMenu.broadcastChanges();
                                }else if(action.equals("tier6_break_canopy")){
                                    var req=com.example.examplemod.AnvilStages.all().stream().filter(s->s.tier()==5).findFirst().orElseThrow().blocks().stream().filter(q->!q.tag().equals(com.example.examplemod.AnvilStages.KEYSTONES)).findFirst().orElseThrow();l.destroyBlock(req.at(anvilPosition,front),false);player.getInventory().setItem(6,new net.minecraft.world.item.ItemStack(com.example.examplemod.AncientAnvilContent.RUNESTONE_ITEM.get()));player.inventoryMenu.broadcastChanges();
                                }else if(action.equals("tier6_crystal_view")){
                                    var req=com.example.examplemod.AnvilTierSix.requirements(com.example.examplemod.AnvilStages.all(),com.example.examplemod.AnvilTierSix.OBSIDIAN).get(index);var cap=req.at(anvilPosition,front);
                                    player.setGameMode(net.minecraft.world.level.GameType.SURVIVAL);player.getAbilities().mayfly=true;player.getAbilities().flying=true;player.getAbilities().invulnerable=true;player.onUpdateAbilities();player.connection.teleport(cap.getX()+.5,cap.getY()+1,cap.getZ()-2.5,0,28.4F);
                                }else if(action.equals("tier6_recipe")){
                                    var be=(com.example.examplemod.AncientAnvilBlockEntity)l.getBlockEntity(anvilPosition);be.takeOutput();com.example.examplemod.AnvilTierSixTests.recipe(be);
                                }else if(action.equals("tier6_lens_red")||action.equals("tier6_lens_mixed")){
                                    var reqs=com.example.examplemod.AnvilTierSix.requirements(com.example.examplemod.AnvilStages.all(),com.example.examplemod.AnvilTierSix.GLASS);
                                    if(action.equals("tier6_lens_mixed"))l.setBlock(reqs.getFirst().at(anvilPosition,front),com.example.examplemod.AnvilTierSix.stainedGlass("blue").defaultBlockState(),3);
                                    else for(var req:reqs)l.setBlock(req.at(anvilPosition,front),com.example.examplemod.AnvilTierSix.stainedGlass("red").defaultBlockState(),3);
                                }else if(action.equals("tier6_break_crystal")){
                                    var req=com.example.examplemod.AnvilTierSix.requirements(com.example.examplemod.AnvilStages.all(),com.example.examplemod.AnvilTierSix.OBSIDIAN).getFirst();var crystal=com.example.examplemod.AnvilTierSix.crystal(l,req.at(anvilPosition,front));if(crystal!=null)crystal.discard();
                                }else{
                                    player.setGameMode(net.minecraft.world.level.GameType.CREATIVE);player.getAbilities().flying=true;player.onUpdateAbilities();
                                    if(action.equals("tier6_blast_view"))player.connection.teleport(anvilPosition.getX()-26,anvilPosition.getY()+10,anvilPosition.getZ()-30,-41,-10);
                                    else player.connection.teleport(anvilPosition.getX()-28,anvilPosition.getY()+18,anvilPosition.getZ()-34,-40,5);
                                }
                                com.example.examplemod.AncientAnvilBlockEntity.refresh(l,anvilPosition,l.getBlockState(anvilPosition));
                            });
                        }
                        case "vault_fixture","vault_portrait","vault_seal","vault_front","vault_flank","vault_vent","vault_center","vault_close","vault_far","vault_retreat","vault_side"->{
                            var action=command.get("action").getAsString();
                            var server=minecraft.getSingleplayerServer();
                            var uuid=minecraft.player.getUUID();
                            server.execute(()->VaultVisualQa.command(server.getPlayerList().getPlayer(uuid),action));
                        }
                        case "canopy_fixture","canopy_overview","canopy_oblique","canopy_night","canopy_break_node"->{
                            var server=minecraft.getSingleplayerServer();var uuid=minecraft.player.getUUID();var action=command.get("action").getAsString();
                            server.execute(()->{var player=server.getPlayerList().getPlayer(uuid);var l=player.level();var front=net.minecraft.core.Direction.NORTH;
                                if(action.equals("canopy_fixture")){
                                    anvilPosition=forgePosition.offset(40,8,0);
                                    for(int x=-18;x<=18;x++)for(int z=-18;z<=18;z++)for(int y=-5;y<=20;y++)l.setBlock(anvilPosition.offset(x,y,z),(y==-5?net.minecraft.world.level.block.Blocks.STONE:net.minecraft.world.level.block.Blocks.AIR).defaultBlockState(),3);
                                    for(int x=-7;x<=7;x++)for(int z=-7;z<=7;z++)l.setBlock(anvilPosition.offset(x,-2,z),net.minecraft.world.level.block.Blocks.STONE.defaultBlockState(),3);
                                    com.example.examplemod.AnvilCanopyTests.prepare(l,anvilPosition,front);
                                    player.setGameMode(net.minecraft.world.level.GameType.SURVIVAL);player.getAbilities().invulnerable=true;player.getInventory().clearContent();
                                    player.getInventory().setItem(0,new net.minecraft.world.item.ItemStack(com.example.examplemod.AncientAnvilContent.IRON_FORGE_HAMMER.get()));
                                    for(int i=1;i<=3;i++)player.getInventory().setItem(i,new net.minecraft.world.item.ItemStack(com.example.examplemod.AncientAnvilContent.RUNESTONE_ITEM.get(),i==3?28:64));
                                    player.getInventory().setItem(7,new net.minecraft.world.item.ItemStack(com.example.examplemod.AncientAnvilContent.CANOPY_KEYSTONE_ITEM.get(),16));
                                    player.getInventory().setItem(8,new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.WATER_BUCKET));player.getInventory().setItem(9,new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.LAVA_BUCKET));player.inventoryMenu.broadcastChanges();
                                }else if(action.equals("canopy_break_node")){
                                    var req=com.example.examplemod.AnvilStages.all().get(2).blocks().stream().filter(r->r.tag().equals(com.example.examplemod.AnvilStages.KEYSTONES)).findFirst().orElseThrow();l.setBlock(req.at(anvilPosition,front),net.minecraft.world.level.block.Blocks.AIR.defaultBlockState(),3);com.example.examplemod.AncientAnvilBlockEntity.refresh(l,anvilPosition,l.getBlockState(anvilPosition));
                                }else if(action.equals("canopy_night"))server.getCommands().performPrefixedCommand(server.createCommandSourceStack(),"time set midnight");
                                else{
                                    player.setGameMode(net.minecraft.world.level.GameType.CREATIVE);player.getAbilities().flying=true;player.onUpdateAbilities();
                                    if(action.equals("canopy_overview"))player.connection.teleport(anvilPosition.getX()+.5,anvilPosition.getY()+42,anvilPosition.getZ()+.5,0,90);
                                    else player.connection.teleport(anvilPosition.getX()-28,anvilPosition.getY()+12,anvilPosition.getZ()-28,-45,0);
                                }
                            });
                        }
                        case "collar_fixture","collar_chest","collar_rune","collar_face","collar_near","collar_wide","collar_queue","collar_fund","collar_audit"->{
                            var action=command.get("action").getAsString();
                            var server=minecraft.getSingleplayerServer();
                            var uuid=minecraft.player.getUUID();
                            server.execute(()->CollarVisualQa.command(server.getPlayerList().getPlayer(uuid),action));
                        }
                        case "anvil_auto_fixture","anvil_manual_fluids","anvil_auto_overview","anvil_auto_close","anvil_lowered_height_view"->{
                            var server=minecraft.getSingleplayerServer();var uuid=minecraft.player.getUUID();var action=command.get("action").getAsString();
                            server.execute(()->{var player=server.getPlayerList().getPlayer(uuid);var l=player.level();var front=net.minecraft.core.Direction.NORTH;
                                if(action.equals("anvil_auto_fixture")){
                                    for(int x=-18;x<=18;x++)for(int z=-18;z<=18;z++)if(Math.max(Math.abs(x),Math.abs(z))>7)for(int y=-5;y<=6;y++)l.setBlock(anvilPosition.offset(x,y,z),(y==-5?net.minecraft.world.level.block.Blocks.STONE:net.minecraft.world.level.block.Blocks.AIR).defaultBlockState(),3);
                                    for(var at:com.example.examplemod.AnvilBasins.frame(anvilPosition,front))l.setBlock(at,net.minecraft.world.level.block.Blocks.AIR.defaultBlockState(),3);
                                    for(var side:com.example.examplemod.AnvilBasins.Side.values())for(var at:com.example.examplemod.AnvilBasins.pool(anvilPosition,front,side))l.setBlock(at,net.minecraft.world.level.block.Blocks.AIR.defaultBlockState(),3);
                                    l.setBlock(anvilPosition.east(2),net.minecraft.world.level.block.Blocks.AIR.defaultBlockState(),3);l.setBlock(anvilPosition.east(2).above(),net.minecraft.world.level.block.Blocks.AIR.defaultBlockState(),3);
                                    player.setGameMode(net.minecraft.world.level.GameType.SURVIVAL);player.getAbilities().invulnerable=true;player.getInventory().clearContent();
                                    player.getInventory().setItem(0,new net.minecraft.world.item.ItemStack(com.example.examplemod.AncientAnvilContent.IRON_FORGE_HAMMER.get()));
                                    for(int i=1;i<=6;i++)player.getInventory().setItem(i,new net.minecraft.world.item.ItemStack(com.example.examplemod.AncientAnvilContent.RUNESTONE_ITEM.get(),i==6?19:64));
                                    player.getInventory().setItem(7,new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.DIAMOND_BLOCK,20));
                                    player.getInventory().setItem(8,new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.WATER_BUCKET));player.getInventory().setItem(9,new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.LAVA_BUCKET));player.inventoryMenu.broadcastChanges();
                                }else if(action.equals("anvil_manual_fluids")){
                                    for(var side:com.example.examplemod.AnvilBasins.Side.values())for(var at:com.example.examplemod.AnvilBasins.pool(anvilPosition,front,side))l.setBlock(at,net.minecraft.world.level.block.Blocks.WATER.defaultBlockState(),3);
                                }else if(action.equals("anvil_lowered_height_view")){player.setGameMode(net.minecraft.world.level.GameType.CREATIVE);player.connection.teleport(anvilPosition.getX()-18,anvilPosition.getY()+7,anvilPosition.getZ()-19,-43,18);}
                                else if(action.equals("anvil_auto_close")){player.setGameMode(net.minecraft.world.level.GameType.SURVIVAL);player.getAbilities().invulnerable=true;player.connection.teleport(anvilPosition.getX()+.5,anvilPosition.getY()+2.5,anvilPosition.getZ()+.5,0,90);}
                                else{player.setGameMode(net.minecraft.world.level.GameType.CREATIVE);int height=l.getBlockState(anvilPosition).getValue(com.example.examplemod.AncientAnvilBlock.TIER)>=3?32:22;player.connection.teleport(anvilPosition.getX()+.5,anvilPosition.getY()+height,anvilPosition.getZ()-10,0,70);}
                                com.example.examplemod.AncientAnvilBlockEntity.refresh(l,anvilPosition,l.getBlockState(anvilPosition));
                            });
                        }
                        case "anvil_tier3","anvil_tier4","anvil_outer_pillar_break"->{
                            var server=minecraft.getSingleplayerServer();var uuid=minecraft.player.getUUID();var action=command.get("action").getAsString();
                            server.execute(()->{var player=server.getPlayerList().getPlayer(uuid);var l=player.level();
                                if(action.equals("anvil_outer_pillar_break"))l.setBlock(anvilPosition.offset(16,3,0),net.minecraft.world.level.block.Blocks.AIR.defaultBlockState(),3);
                                else {
                                    int target=action.equals("anvil_tier4")?4:3;
                                    if(target==3)for(int x=-18;x<=18;x++)for(int z=-18;z<=18;z++)if(Math.max(Math.abs(x),Math.abs(z))>7)for(int y=-5;y<=6;y++)l.setBlock(anvilPosition.offset(x,y,z),(y==-5?net.minecraft.world.level.block.Blocks.STONE:net.minecraft.world.level.block.Blocks.AIR).defaultBlockState(),3);
                                    for(var stage:com.example.examplemod.AnvilStages.all())if(stage.tier()<=target)for(var req:stage.blocks())l.setBlock(req.at(anvilPosition,net.minecraft.core.Direction.NORTH),(req.tag().equals(com.example.examplemod.AnvilStages.KEYSTONES)?com.example.examplemod.AncientAnvilContent.CANOPY_KEYSTONE.get():req.tag().equals(com.example.examplemod.AnvilStages.CAPS)?net.minecraft.world.level.block.Blocks.IRON_BLOCK:com.example.examplemod.AncientAnvilContent.RUNESTONE.get()).defaultBlockState(),3);
                                    player.connection.teleport(anvilPosition.getX()+.5,anvilPosition.getY()+(target==4?32:20),anvilPosition.getZ()-(target==4?12:8),0,70);
                                }
                                com.example.examplemod.AncientAnvilBlockEntity.refresh(l,anvilPosition,l.getBlockState(anvilPosition));
                            });
                        }
                        case "anvil_tier2_fixture","anvil_tier2_drain"->{
                            var server=minecraft.getSingleplayerServer();var uuid=minecraft.player.getUUID();var action=command.get("action").getAsString();
                            server.execute(()->{var player=server.getPlayerList().getPlayer(uuid);var l=player.level();
                                if(action.equals("anvil_tier2_fixture")){
                                    anvilPosition=forgePosition.offset(18,0,0);
                                    for(int x=-7;x<=7;x++)for(int z=-7;z<=7;z++)for(int y=-2;y<=4;y++)l.setBlock(anvilPosition.offset(x,y,z),(y==-2?net.minecraft.world.level.block.Blocks.STONE:net.minecraft.world.level.block.Blocks.AIR).defaultBlockState(),3);
                                    var front=net.minecraft.core.Direction.NORTH;
                                    for(var at:com.example.examplemod.AncientAnvilStructure.foundation(anvilPosition,front))l.setBlock(at,com.example.examplemod.AncientAnvilContent.RUNESTONE.get().defaultBlockState(),3);
                                    for(var at:com.example.examplemod.AnvilBasins.frame(anvilPosition,front))l.setBlock(at,com.example.examplemod.AncientAnvilContent.RUNESTONE.get().defaultBlockState(),3);
                                    for(var side:com.example.examplemod.AnvilBasins.Side.values())for(var at:com.example.examplemod.AnvilBasins.pool(anvilPosition,front,side))l.setBlock(at,(side==com.example.examplemod.AnvilBasins.Side.FRONT||side==com.example.examplemod.AnvilBasins.Side.LEFT?net.minecraft.world.level.block.Blocks.WATER:net.minecraft.world.level.block.Blocks.LAVA).defaultBlockState(),3);
                                    l.setBlock(anvilPosition,com.example.examplemod.AncientAnvilContent.ANVIL.get().defaultBlockState(),3);
                                    com.example.examplemod.AncientAnvilBlockEntity.refresh(l,anvilPosition,l.getBlockState(anvilPosition));
                                    // Place blocks in the formerly invisible, empty edge cells.
                                    l.setBlock(anvilPosition.east(2),com.example.examplemod.AncientAnvilContent.RUNESTONE.get().defaultBlockState(),3);
                                    l.setBlock(anvilPosition.east(2).above(),com.example.examplemod.AncientAnvilContent.RUNESTONE.get().defaultBlockState(),3);
                                    player.connection.teleport(anvilPosition.getX()+.5,anvilPosition.getY()+12,anvilPosition.getZ()-6,0,65);
                                }else{
                                    var at=com.example.examplemod.AnvilBasins.pool(anvilPosition,net.minecraft.core.Direction.NORTH,com.example.examplemod.AnvilBasins.Side.FRONT).getFirst();
                                    l.setBlock(at,net.minecraft.world.level.block.Blocks.STONE.defaultBlockState(),3);
                                    com.example.examplemod.AncientAnvilBlockEntity.refresh(l,anvilPosition,l.getBlockState(anvilPosition));
                                }
                            });
                        }
                        case "shop_bell" -> {
                            var server=minecraft.getSingleplayerServer();
                            var uuid=minecraft.player.getUUID();
                            String mark=command.get("mark").getAsString();
                            server.execute(()->WorkshopVisualQa.bell(server.getPlayerList().getPlayer(uuid),mark));
                          }
                        case "shop_treatment" -> {
                            var server=minecraft.getSingleplayerServer();
                            var uuid=minecraft.player.getUUID();
                            String mark=command.get("mark").getAsString();
                            server.execute(()->WorkshopVisualQa.treatment(server.getPlayerList().getPlayer(uuid),mark));
                        }
                        case "shop_realms_willow" -> {
                            var server=minecraft.getSingleplayerServer();
                            var uuid=minecraft.player.getUUID();
                            String mark=command.get("mark").getAsString();
                            server.execute(()->WorkshopVisualQa.realmsWillow(server.getPlayerList().getPlayer(uuid),mark));
                        }
                        case "shop_bank_trip" -> {
                            var server=minecraft.getSingleplayerServer();
                            var uuid=minecraft.player.getUUID();
                            String mark=command.get("mark").getAsString();
                            server.execute(()->BankTripVisualQa.command(server.getPlayerList().getPlayer(uuid),mark));
                        }
                        case "shop_wyrm" -> {
                            var server=minecraft.getSingleplayerServer();
                            var uuid=minecraft.player.getUUID();
                            String mark=command.get("mark").getAsString();
                            server.execute(()->WorkshopVisualQa.wyrm(server.getPlayerList().getPlayer(uuid),mark));
                        }
                        case "shop_gallery" -> {
                            var server=minecraft.getSingleplayerServer();
                            var uuid=minecraft.player.getUUID();
                            int index=command.get("index").getAsInt();
                            boolean second=command.get("second").getAsBoolean();
                            server.execute(()->WorkshopVisualQa.gallery(server.getPlayerList().getPlayer(uuid),index,second));
                        }
                        case "shop_press","shop_press_view","shop_press_gap","shop_press_donor","shop_press_target","shop_press_dial","shop_guardian","shop_casting","shop_crucible","shop_result","shop_gap","shop_cup","shop_spill","shop_setup","shop_hot","shop_cold","shop_left","shop_right","shop_target","shop_wide",
                             "shop_still","shop_column","shop_nozzle","shop_pull","shop_donor","shop_bath","shop_unveil",
                             "shop_moon_back","shop_moon_arc","shop_moon_lights","shop_moonfall","shop_crescent","shop_optics","shop_lens_top",
                             "shop_moon_away","shop_moon_slow","shop_moon_confirm","shop_moon_tray","shop_moon_pool",
                             "shop_moon_contact","shop_moon_full","shop_moon_lens","shop_moon_drop",
                             "shop_yoke","shop_quench","shop_trough","shop_ice","shop_atlas","shop_lens","shop_stamp","shop_key","shop_nether","shop_end",
                             "shop_suspension","shop_clearance","shop_basin","shop_waterfall","shop_candle","shop_lantern","shop_spindle",
                             "shop_spindle_view","shop_spindle_front","shop_spindle_side","shop_spindle_drill","shop_spindle_brush","shop_spindle_hammer","shop_spindle_mend",
                             "shop_spindle_break","shop_spindle_clear","shop_spindle_collect","shop_spindle_low","shop_spindle_profile",
                             "shop_sanctuary","shop_gallery_cycle","shop_spindle_walk","shop_roof","shop_axle","shop_realms","shop_river","shop_reference","shop_temple","shop_temple_side","shop_stairs",
                             "shop_temple_scream","shop_temple_fault","shop_temple_sun",
                             "shop_cinder","shop_cinder_view","shop_cinder_oblique","shop_cinder_side","shop_cinder_confirm",
                             "shop_temple_target","shop_temple_pull","shop_temple_view","shop_temple_pulse","shop_transfer_pull","shop_transfer","shop_brassworks","shop_wraith","shop_influence","shop_sculk","shop_ring","shop_cross" -> {
                            var action=command.get("action").getAsString();
                            var server=minecraft.getSingleplayerServer();
                            var uuid=minecraft.player.getUUID();
                            server.execute(()->WorkshopVisualQa.command(server.getPlayerList().getPlayer(uuid),action));
                        }
                        case "vise_fixture","vise_target","vise_cup","vise_collar","vise_near","vise_far"->{
                            var action=command.get("action").getAsString();
                            var server=minecraft.getSingleplayerServer();
                            var uuid=minecraft.player.getUUID();
                            server.execute(()->ViseVisualQa.command(server.getPlayerList().getPlayer(uuid),action));
                        }
                        case "anvil_guide_build_fixture","anvil_clear_obstruction","anvil_metal_foundation","anvil_fixture","anvil_view","anvil_foundation","anvil_expose","anvil_damage"->{
                            var server=minecraft.getSingleplayerServer();var uuid=minecraft.player.getUUID();var action=command.get("action").getAsString();boolean close=command.has("close")&&command.get("close").getAsBoolean();
                            server.execute(()->{var player=server.getPlayerList().getPlayer(uuid);var l=player.level();if(action.equals("anvil_fixture")){
                                anvilPosition=forgePosition.offset(7,0,0);
                                for(int x=-2;x<=2;x++)for(int z=-3;z<=3;z++)for(int y=0;y<=3;y++)l.setBlock(anvilPosition.offset(x,y,z),net.minecraft.world.level.block.Blocks.AIR.defaultBlockState(),3);
                                for(var at:com.example.examplemod.AncientAnvilStructure.foundation(anvilPosition,net.minecraft.core.Direction.NORTH))l.setBlock(at,net.minecraft.world.level.block.Blocks.STONE.defaultBlockState(),3);
                                player.getInventory().setItem(12,player.getInventory().getItem(1));player.getInventory().setItem(1,new net.minecraft.world.item.ItemStack(com.example.examplemod.AncientAnvilContent.ANVIL_ITEM.get()));player.inventoryMenu.broadcastChanges();
                                player.connection.teleport(anvilPosition.getX()+.5,anvilPosition.getY(),anvilPosition.getZ()-3,0,25);
                            }
                            if(action.equals("anvil_expose"))for(var at:com.example.examplemod.AncientAnvilStructure.foundation(anvilPosition,net.minecraft.core.Direction.NORTH))if(!at.equals(anvilPosition.below()))l.setBlock(at,net.minecraft.world.level.block.Blocks.AIR.defaultBlockState(),3);
                            if(action.equals("anvil_foundation")||action.equals("anvil_metal_foundation"))for(var at:com.example.examplemod.AncientAnvilStructure.foundation(anvilPosition,net.minecraft.core.Direction.NORTH))l.setBlock(at,(action.equals("anvil_foundation")?com.example.examplemod.AncientAnvilContent.RUNESTONE.get():net.minecraft.world.level.block.Blocks.IRON_BLOCK).defaultBlockState(),3);
                            if(action.equals("anvil_guide_build_fixture")){
                                for(var at:com.example.examplemod.AncientAnvilStructure.foundation(anvilPosition,net.minecraft.core.Direction.NORTH))l.setBlock(at,net.minecraft.world.level.block.Blocks.AIR.defaultBlockState(),3);
                                l.setBlock(anvilPosition.offset(2,-1,2),net.minecraft.world.level.block.Blocks.STONE.defaultBlockState(),3);
                                player.getInventory().clearContent();player.getInventory().setItem(0,new net.minecraft.world.item.ItemStack(com.example.examplemod.AncientAnvilContent.RUNESTONE_ITEM.get(),25));player.getInventory().setItem(2,new net.minecraft.world.item.ItemStack(com.example.examplemod.AncientAnvilContent.IRON_FORGE_HAMMER.get()));player.inventoryMenu.broadcastChanges();
                                var be=(com.example.examplemod.AncientAnvilBlockEntity)l.getBlockEntity(anvilPosition);be.placeInput(com.example.examplemod.AnvilSlot.CENTER,new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.GOLD_INGOT));
                            }
                            if(action.equals("anvil_clear_obstruction"))l.setBlock(anvilPosition.offset(2,-1,2),net.minecraft.world.level.block.Blocks.AIR.defaultBlockState(),3);
                            if(action.equals("anvil_damage"))l.setBlock(anvilPosition.offset(1,-1,1),net.minecraft.world.level.block.Blocks.AIR.defaultBlockState(),3);
                            if(action.equals("anvil_view")){if(close)player.connection.teleport(anvilPosition.getX()+.5,anvilPosition.getY(),anvilPosition.getZ()-2.5,0,17);else player.connection.teleport(anvilPosition.getX()-1.5,anvilPosition.getY(),anvilPosition.getZ()-2.5,-34,16);}
                            });
                        }
                        case "fitting_fixture","fitting_hand","fitting_aim","fitting_gallery"->{
                            var action=command.get("action").getAsString();
                            if(action.equals("fitting_gallery"))FittingVisualQa.watchHand();
                            var server=minecraft.getSingleplayerServer();
                            var uuid=minecraft.player.getUUID();
                            var slot=command.has("slot")?com.example.examplemod.AnvilSlot.byId(command.get("slot").getAsString()):com.example.examplemod.AnvilSlot.CENTER;
                            var finish=command.has("finish")?command.get("finish").getAsString():"";
                            boolean cave=command.has("cave")&&command.get("cave").getAsBoolean();
                            server.execute(()->FittingVisualQa.command(server.getPlayerList().getPlayer(uuid),action,slot,finish,cave));
                        }
                        case "smithing_fixture","smithing_aim","smithing_overview","smithing_storage_aim"->{
                            var server=minecraft.getSingleplayerServer();var uuid=minecraft.player.getUUID();var action=command.get("action").getAsString();var slot=command.has("slot")?com.example.examplemod.AnvilSlot.byId(command.get("slot").getAsString()):com.example.examplemod.AnvilSlot.CENTER;
                            server.execute(()->{var player=server.getPlayerList().getPlayer(uuid);var l=player.level();
                                if(action.equals("smithing_fixture")){
                                    player.setGameMode(net.minecraft.world.level.GameType.SURVIVAL);player.getInventory().clearContent();player.setItemInHand(net.minecraft.world.InteractionHand.OFF_HAND,net.minecraft.world.item.ItemStack.EMPTY);
                                    player.getInventory().setItem(0,new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.DEEPSLATE,8));player.getInventory().setItem(1,new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.GOLD_INGOT,2));player.getInventory().setItem(2,new net.minecraft.world.item.ItemStack(com.example.examplemod.AncientAnvilContent.IRON_FORGE_HAMMER.get()));player.getInventory().setItem(3,new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.COBBLED_DEEPSLATE,8));
                                    for(var at:com.example.examplemod.AncientAnvilStructure.foundation(anvilPosition,net.minecraft.core.Direction.NORTH))l.setBlock(at,net.minecraft.world.level.block.Blocks.STONE.defaultBlockState(),3);com.example.examplemod.AncientAnvilBlockEntity.refresh(l,anvilPosition,l.getBlockState(anvilPosition));
                                    l.setBlock(anvilPosition.offset(-2,0,0),net.minecraft.world.level.block.Blocks.STONE.defaultBlockState(),3);player.inventoryMenu.broadcastChanges();
                                }
                                double x=anvilPosition.getX()-1.5,y=anvilPosition.getY()+1,z=anvilPosition.getZ()+.8;
                                var target=slot.world(anvilPosition,net.minecraft.core.Direction.NORTH);if(action.equals("smithing_storage_aim")){x=anvilPosition.getX()+2.5;y=anvilPosition.getY();z=anvilPosition.getZ()+.5;l.setBlock(net.minecraft.core.BlockPos.containing(x,y-1,z),net.minecraft.world.level.block.Blocks.STONE.defaultBlockState(),3);target=new net.minecraft.world.phys.Vec3(anvilPosition.getX()+1.45,anvilPosition.getY()+.5,z);}double dx=target.x-x,dy=target.y-(y+player.getEyeHeight()),dz=target.z-z;
                                float yaw=(float)Math.toDegrees(Math.atan2(-dx,dz)),pitch=(float)-Math.toDegrees(Math.atan2(dy,Math.sqrt(dx*dx+dz*dz)));
                                if(action.equals("smithing_overview")){
                                    player.setGameMode(net.minecraft.world.level.GameType.CREATIVE);player.getAbilities().flying=true;player.onUpdateAbilities();
                                    x=anvilPosition.getX()+.5;y=anvilPosition.getY()+3.5;z=anvilPosition.getZ()+.5;yaw=180;pitch=90;
                                }
                                player.connection.teleport(x,y,z,yaw,pitch);
                            });
                        }
                        case "station_fixture","station_region","station_probe","station_vista","station_foot","station_side","station_approach","station_stairs","station_cache","station_home","station_exhibit","station_pack","station_bench","station_leave","station_return","station_probe_load","station_verify_restore","station_verify_pickup"->{
                            var action=command.get("action").getAsString();
                            var server=minecraft.getSingleplayerServer();
                            var uuid=minecraft.player.getUUID();
                            server.execute(()->StationVisualQa.command(server.getPlayerList().getPlayer(uuid),action));
                        }
                        case "anvil_sample_item"->{
                            var server=minecraft.getSingleplayerServer();var uuid=minecraft.player.getUUID();var design=com.example.examplemod.AncientAnvilDesign.valueOf(command.get("design").getAsString().toUpperCase(java.util.Locale.ROOT));
                            server.execute(()->{var player=server.getPlayerList().getPlayer(uuid);var l=player.level();
                                l.destroyBlock(assetsAnvil,false);
                                for(int x=-1;x<=2;x++)for(int z=-2;z<=1;z++){
                                    l.setBlock(assetsAnvil.offset(x,-1,z),net.minecraft.world.level.block.Blocks.STONE.defaultBlockState(),3);
                                    for(int y=0;y<=3;y++)l.setBlock(assetsAnvil.offset(x,y,z),net.minecraft.world.level.block.Blocks.AIR.defaultBlockState(),3);
                                }
                                for(var mob:l.getEntitiesOfClass(net.minecraft.world.entity.Mob.class,new net.minecraft.world.phys.AABB(assetsAnvil).inflate(8)))mob.discard();
                                player.getInventory().clearContent();player.getInventory().setItem(0,new net.minecraft.world.item.ItemStack(com.example.examplemod.AncientAnvilContent.item(design)));
                                player.setItemInHand(net.minecraft.world.InteractionHand.OFF_HAND,net.minecraft.world.item.ItemStack.EMPTY);player.inventoryMenu.broadcastChanges();
                                player.connection.teleport(assetsAnvil.getX()+.5,assetsAnvil.getY(),assetsAnvil.getZ()-3,0,25);
                            });
                        }
                        case "assets_anvil_centered","assets_anvil_heel","assets_anvil_under","assets_scene","assets_anvil_view","assets_anvil_detail","assets_anvil_profile","assets_anvil_rear","assets_offhand","assets_right_hand","assets_drop_view"->{
                            var server=minecraft.getSingleplayerServer();var uuid=minecraft.player.getUUID();var action=command.get("action").getAsString();var facing=command.has("facing")?net.minecraft.core.Direction.valueOf(command.get("facing").getAsString()):net.minecraft.core.Direction.NORTH;
                            server.execute(()->{var player=server.getPlayerList().getPlayer(uuid);var l=player.level();
                                if(action.equals("assets_scene")){
                                    assetsAnvil=new net.minecraft.core.BlockPos(40,forgePosition.getY(),12);player.connection.teleport(40.5,assetsAnvil.getY(),5,0,0);
                                    for(int x=-7;x<=7;x++)for(int z=-6;z<=5;z++){l.setBlock(assetsAnvil.offset(x,-1,z),net.minecraft.world.level.block.Blocks.STONE.defaultBlockState(),3);for(int y=0;y<=4;y++)l.setBlock(assetsAnvil.offset(x,y,z),net.minecraft.world.level.block.Blocks.AIR.defaultBlockState(),3);}
                                    for(var mob:l.getEntitiesOfClass(net.minecraft.world.entity.Mob.class,new net.minecraft.world.phys.AABB(assetsAnvil).inflate(12)))mob.discard();
                                    l.setBlock(assetsAnvil.west(4),net.minecraft.world.level.block.Blocks.ANVIL.defaultBlockState(),3);
                                    var wall=new net.minecraft.world.level.block.Block[]{net.minecraft.world.level.block.Blocks.STONE_BRICKS,net.minecraft.world.level.block.Blocks.DEEPSLATE_BRICKS,com.example.examplemod.AncientForgeContent.BRICKS.get(),com.example.examplemod.AncientAnvilContent.METAL.get()};
                                    for(int x=0;x<4;x++)for(int y=0;y<2;y++)l.setBlock(assetsAnvil.offset(x+3,y,1),wall[x].defaultBlockState(),3);
                                    player.getInventory().clearContent();player.getInventory().setItem(0,new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.IRON_INGOT));player.getInventory().setItem(1,new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.GOLD_INGOT));player.getInventory().setItem(2,new net.minecraft.world.item.ItemStack(com.example.examplemod.AncientAnvilContent.INGOT.get()));player.getInventory().setItem(3,new net.minecraft.world.item.ItemStack(com.example.examplemod.AncientAnvilContent.SCRAP_ITEM.get()));player.getInventory().setItem(4,com.example.examplemod.ArchaeologyContent.specimen(7788,0));player.getInventory().setItem(5,new net.minecraft.world.item.ItemStack(com.example.examplemod.FieldGuideContent.book(com.example.examplemod.GuideDesign.MANUAL).get()));player.getInventory().setItem(6,new net.minecraft.world.item.ItemStack(com.example.examplemod.AncientAnvilContent.ANVIL_ITEM.get()));player.getInventory().setItem(7,new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.ANVIL));
                                    player.setItemInHand(net.minecraft.world.InteractionHand.OFF_HAND,new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.IRON_INGOT));
                                }
                                if(action.equals("assets_scene")||action.equals("assets_anvil_view")){
                                    l.setBlock(assetsAnvil,net.minecraft.world.level.block.Blocks.AIR.defaultBlockState(),3);l.setBlock(assetsAnvil,com.example.examplemod.AncientAnvilContent.ANVIL.get().defaultBlockState().setValue(com.example.examplemod.AncientAnvilBlock.FACING,facing),3);com.example.examplemod.AncientAnvilBlockEntity.refresh(l,assetsAnvil,l.getBlockState(assetsAnvil));
                                    var view=assetsAnvil.relative(facing,5).relative(facing.getCounterClockWise(),3);float yaw=(float)Math.toDegrees(Math.atan2(view.getX()-assetsAnvil.getX(),assetsAnvil.getZ()-view.getZ()));player.connection.teleport(view.getX()+.5,assetsAnvil.getY(),view.getZ()+.5,yaw,0);
                                }
                                if(action.equals("assets_anvil_centered")){
                                    for(var at:com.example.examplemod.AncientAnvilStructure.foundation(assetsAnvil,net.minecraft.core.Direction.NORTH))l.setBlock(at,com.example.examplemod.AncientAnvilContent.RUNESTONE.get().defaultBlockState(),3);
                                    com.example.examplemod.AncientAnvilBlockEntity.refresh(l,assetsAnvil,l.getBlockState(assetsAnvil));player.setGameMode(net.minecraft.world.level.GameType.CREATIVE);player.getAbilities().flying=true;player.onUpdateAbilities();player.connection.teleport(assetsAnvil.getX()+.5,assetsAnvil.getY()+6,assetsAnvil.getZ()+.5,180,90);
                                }
                                if(action.equals("assets_anvil_heel")){
                                    l.setBlock(assetsAnvil.offset(1,0,4),net.minecraft.world.level.block.Blocks.STONE.defaultBlockState(),3);player.connection.teleport(assetsAnvil.getX()+.6,assetsAnvil.getY()+1,assetsAnvil.getZ()+4.5,180,14);
                                }
                                if(action.equals("assets_anvil_under")){
                                    var view=assetsAnvil.north(3);for(var at:java.util.List.of(view,view.east())){l.setBlock(at.below(),net.minecraft.world.level.block.Blocks.AIR.defaultBlockState(),3);l.setBlock(at.below(2),net.minecraft.world.level.block.Blocks.STONE.defaultBlockState(),3);}
                                    player.connection.teleport(assetsAnvil.getX()+.5,assetsAnvil.getY()-1,assetsAnvil.getZ()-2.5,0,-38);
                                }
                                if(action.equals("assets_anvil_detail")){
                                    var front=l.getBlockState(assetsAnvil).getValue(com.example.examplemod.AncientAnvilBlock.FACING);
                                    var view=assetsAnvil.relative(front,3).relative(front.getCounterClockWise(),2);
                                    l.setBlock(view,net.minecraft.world.level.block.Blocks.STONE.defaultBlockState(),3);
                                    float yaw=(float)Math.toDegrees(Math.atan2(view.getX()-assetsAnvil.getX(),assetsAnvil.getZ()-view.getZ()));
                                    player.connection.teleport(view.getX()+.5,assetsAnvil.getY()+1,view.getZ()+.5,yaw,19);
                                }
                                if(action.equals("assets_anvil_profile")||action.equals("assets_anvil_rear")){
                                    var front=l.getBlockState(assetsAnvil).getValue(com.example.examplemod.AncientAnvilBlock.FACING);
                                    boolean rear=action.equals("assets_anvil_rear");
                                    var view=rear?assetsAnvil.relative(front.getOpposite(),4).relative(front.getClockWise(),3):assetsAnvil.relative(front,1).relative(front.getClockWise(),5);
                                    if(rear)l.setBlock(view,net.minecraft.world.level.block.Blocks.STONE.defaultBlockState(),3);
                                    float yaw=(float)Math.toDegrees(Math.atan2(view.getX()-assetsAnvil.getX(),assetsAnvil.getZ()-view.getZ()));
                                    player.connection.teleport(view.getX()+.5,assetsAnvil.getY()+(rear?1:0),view.getZ()+.5,yaw,rear?16:5);
                                }
                                if(action.equals("assets_offhand")){player.setItemInHand(net.minecraft.world.InteractionHand.OFF_HAND,new net.minecraft.world.item.ItemStack(com.example.examplemod.AncientAnvilContent.INGOT.get()));}
                                if(action.equals("assets_right_hand")){player.setItemInHand(net.minecraft.world.InteractionHand.OFF_HAND,new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.IRON_INGOT));player.getInventory().setItem(2,new net.minecraft.world.item.ItemStack(com.example.examplemod.AncientAnvilContent.INGOT.get()));}
                                if(action.equals("assets_drop_view")){var drops=l.getEntitiesOfClass(net.minecraft.world.entity.item.ItemEntity.class,new net.minecraft.world.phys.AABB(player.blockPosition()).inflate(8));for(var item:drops)if(item.getItem().is(com.example.examplemod.AncientAnvilContent.INGOT.get())){player.connection.teleport(item.getX(),assetsAnvil.getY(),item.getZ()-2.2,0,40);break;}}
                                player.inventoryMenu.broadcastChanges();
                            });
                        }
                        case "forge_probe_worldgen"->probeForgeWorldgen=true;
                        case "forge_generated_view"->{var server=minecraft.getSingleplayerServer();var uuid=minecraft.player.getUUID();var found=generatedForgePosition;server.execute(()->{var player=server.getPlayerList().getPlayer(uuid);var front=player.level().getBlockState(found).getValue(com.example.examplemod.RuinedAncientForgeBlock.FACING);var viewer=found.relative(front,6).relative(front.getCounterClockWise(),4);float yaw=(float)Math.toDegrees(Math.atan2(viewer.getX()-found.getX(),found.getZ()-viewer.getZ()));player.connection.teleport(viewer.getX()+.5,forgePosition.getY(),viewer.getZ()+.5,yaw,-6);});}
                        case "edge_start","edge_front","edge_side","edge_check" ->
                            SpecimenVisualQa.edge(minecraft, command.get("action").getAsString());
                        case "gui_scale"->{minecraft.options.guiScale().set(command.get("value").getAsInt());minecraft.resizeGui();}
                        case "quit"->minecraft.stop();
                        default->throw new IllegalArgumentException("Unknown visual-QA command");
                    }
                }
            }
        }catch(Exception failure){throw new IllegalStateException("Client visual-QA bridge failed",failure);}
    }
    private static void open(Minecraft minecraft){navigation=new FieldGuideNavigation();minecraft.gui.setScreen(new FieldGuideScreen(navigation));}
    public static void rendered(ScreenEvent.Render.Post event){
        if(!Boolean.getBoolean("examplemod.clientVisualQa"))return;
        var minecraft=Minecraft.getInstance();
        if(minecraft.gui.screen()==event.getScreen()){frames++;writeState(minecraft,event.getScreen());}
    }
    private static boolean worldSetup;
    private static void writeState(Minecraft minecraft,Screen screen){
        worldSetup=screen!=null && "CreateWorldScreen".equals(screen.getClass().getSimpleName());
        if(System.currentTimeMillis()-lastWrite<150)return;lastWrite=System.currentTimeMillis();
        try{
            Files.createDirectories(DIRECTORY);var state=new JsonObject();var window=minecraft.getWindow();
            FittingVisualQa.observe(minecraft,state);
            SpecimenVisualQa.observe(minecraft,state);
            GeodeGalleryFixture.observe(minecraft.player, minecraft.hitResult, state);
            SurveyStandVisualQa.observe(minecraft,state);
            LabVisualQa.observe(minecraft,state);
            if(ForgeRuneVisualQa.patternCore!=null&&minecraft.level!=null&&minecraft.player!=null){
                var restored=minecraft.level.getBlockEntity(ForgeRuneVisualQa.patternCore);
                state.addProperty("patternPlayerClear",minecraft.level.noCollision(minecraft.player,minecraft.player.getBoundingBox()));
                state.addProperty("patternPlayerDry",minecraft.level.getFluidState(minecraft.player.blockPosition()).isEmpty()&&minecraft.level.getFluidState(minecraft.player.blockPosition().below()).isEmpty());
                state.addProperty("patternHealth",minecraft.player.getHealth());
                state.addProperty("patternMoved",ForgeRuneVisualQa.patternStart!=null&&minecraft.player.position().distanceToSqr(ForgeRuneVisualQa.patternStart)>.1);
                state.addProperty("patternPacked",minecraft.player.getMainHandItem().is(com.example.examplemod.ForgeRunes.PATTERN.get()));
                state.addProperty("patternRestored",restored instanceof com.example.examplemod.AncientAnvilBlockEntity be&&be.getBlockState().getValue(com.example.examplemod.AncientAnvilBlock.TIER)==6);
                if(restored instanceof com.example.examplemod.AncientAnvilBlockEntity be){state.addProperty("patternXp",be.storedExperience());state.addProperty("patternDiamond",be.input(com.example.examplemod.AnvilSlot.CENTER).is(net.minecraft.world.item.Items.DIAMOND));}
            }
            WindwellVisualQa.observe(minecraft,state);
            if(ForgeRuneVisualQa.batchPos!=null&&minecraft.level!=null&&minecraft.level.getBlockEntity(ForgeRuneVisualQa.batchPos) instanceof com.example.examplemod.ForgeRuneBlockEntity rune){state.addProperty("runeSneaking",minecraft.player.isShiftKeyDown());state.addProperty("runeTemplate",rune.recipeId);int n=0;for(int i=0;i<rune.getContainerSize();i++)n+=rune.getItem(i).getCount();state.addProperty("runeBuffer",n);}
            CastingVisualQa.observe(minecraft,state);
            state.addProperty("sequence",++sequence);state.addProperty("frames",frames);state.addProperty("commandId",commandId);
            StationVisualQa.observe(minecraft,state);
            RegionalVisualQa.observe(minecraft,state);
            RootsnoutVisualQa.observe(minecraft,state);
            state.addProperty("screen",screen==null?"InGame":screen.getClass().getSimpleName());state.addProperty("windowWidth",window.getScreenWidth());state.addProperty("windowHeight",window.getScreenHeight());
            DispatchVisualQa.observe(minecraft,state);
            RunicScene.observe(minecraft,state);
            ThreadVisualQa.observe(minecraft,state);
            state.addProperty("guiWidth",window.getGuiScaledWidth());state.addProperty("guiHeight",window.getGuiScaledHeight());state.addProperty("guiScale",window.getGuiScale());state.addProperty("inWorld",minecraft.level!=null);

            WorkshopVisualQa.observe(minecraft,state);
            BankTripVisualQa.observe(minecraft,state);
            if (screen instanceof net.minecraft.client.gui.screens.inventory.CreativeModeInventoryScreen creative)
                CreativeVisualQa.observe(creative, state);
            ViseVisualQa.observe(minecraft,state);
            var widgets=new JsonArray();if(screen!=null)for(var child:screen.children())widgets(child,widgets);state.add("widgets",widgets);
            VaultVisualQa.observe(minecraft,state);
            if(screen instanceof FieldGuideScreen book){
                state.addProperty("focus",book.getFocused() instanceof GuideBookButton button?button.control.id():book.getFocused() instanceof net.minecraft.client.gui.components.EditBox?"search":"");
                navigation=book.navigation();state.addProperty("design",book.design().name());state.addProperty("section",navigation.section());state.addProperty("related",book.related());
                state.addProperty("page",navigation.page().name());state.addProperty("query",navigation.query());state.addProperty("articlePage",navigation.articlePage());state.addProperty("listPage",navigation.listPage());
                state.addProperty("selected",navigation.selected()==null?"":navigation.selected().id());state.addProperty("results",navigation.results().size());
                state.addProperty("category",navigation.category()==null?"":navigation.category().name());state.addProperty("group",navigation.group().name());
                var controls=new JsonArray();
                for(var c:book.liveControls()){
                    var b=new JsonObject();b.addProperty("id",c.id());b.addProperty("label",c.label());b.addProperty("enabled",c.enabled());
                    b.addProperty("x",c.x());b.addProperty("y",c.y());b.addProperty("width",c.w());b.addProperty("height",c.h());controls.add(b);
                }
                state.add("controls",controls);state.addProperty("searchX",book.searchX());state.addProperty("searchY",book.searchY());
            }
            CollarVisualQa.observe(minecraft,state);
            if(forgePosition!=null&&minecraft.level!=null){
                state.addProperty("forgeY",forgePosition.getY());
                state.addProperty("forgeDisplayOutput",minecraft.level.getBlockEntity(forgePosition) instanceof com.example.examplemod.ReconstructionTableBlockEntity forge&&!forge.getItem(5).isEmpty());
                if(probeForgeWorldgen&&generatedForgePosition==null){
                    outer:for(int x=8;x<=40;x++)for(int z=24;z<=56;z++)for(int y=forgePosition.getY()-2;y<=forgePosition.getY()+7;y++){
                        var at=new net.minecraft.core.BlockPos(x,y,z);if(minecraft.level.hasChunkAt(at)&&minecraft.level.getBlockState(at).is(com.example.examplemod.AncientForgeContent.CORE.get())){generatedForgePosition=at;break outer;}
                    }
                }
                state.addProperty("generatedForge",generatedForgePosition!=null);
                state.addProperty("forgeFormed",com.example.examplemod.ForgeAssembly.formed(minecraft.level.getBlockState(forgePosition)));
                state.addProperty("forgeGhost",ForgePreview.active(minecraft.level,forgePosition));
                if(minecraft.level.getBlockState(forgePosition).is(com.example.examplemod.AncientForgeContent.CORE.get())){
                    var status=com.example.examplemod.RuinedForgeStructure.inspect(minecraft.level,forgePosition,net.minecraft.core.Direction.NORTH);state.addProperty("forgeMissing",status.missing().size());
                    state.addProperty("forgeOccupied",status.missing().stream().filter(p->!minecraft.level.getBlockState(p.at(forgePosition,net.minecraft.core.Direction.NORTH)).isAir()).count());
                }
                state.addProperty("forgeReady",com.example.examplemod.RuinedForgeStructure.inspect(minecraft.level,forgePosition,net.minecraft.core.Direction.NORTH).complete());
                state.addProperty("aimedAtForge",minecraft.hitResult instanceof net.minecraft.world.phys.BlockHitResult hit&&(hit.getBlockPos().equals(forgePosition)||minecraft.level.getBlockState(hit.getBlockPos()).is(com.example.examplemod.AncientForgeContent.PART.get())&&com.example.examplemod.FormedForgePartBlock.core(hit.getBlockPos(),minecraft.level.getBlockState(hit.getBlockPos())).equals(forgePosition)));
            }
            if(forgePosition!=null&&minecraft.level!=null&&minecraft.level.getBlockEntity(forgePosition) instanceof com.example.examplemod.ReconstructionTableBlockEntity forge){
                state.addProperty("legacyTool",forge.getItem(5).is(com.example.examplemod.ArchaeologyContent.PICKAXE.get()));state.addProperty("storedCount",java.util.stream.IntStream.range(0,6).map(i->forge.getItem(i).isEmpty()?0:1).sum());
                state.addProperty("energizedCrystalInventory",minecraft.player.getInventory().countItem(com.example.examplemod.AncientAnvilContent.ENERGIZED_CRYSTAL.get()));state.addProperty("holdingEnergizedCrystal",minecraft.player.getMainHandItem().is(com.example.examplemod.AncientAnvilContent.ENERGIZED_CRYSTAL.get()));
                state.addProperty("energizedInventory",minecraft.player.getInventory().countItem(com.example.examplemod.AncientAnvilContent.ENERGIZED_CRYSTAL_BLOCK_ITEM.get()));state.addProperty("holdingEnergized",minecraft.player.getMainHandItem().is(com.example.examplemod.AncientAnvilContent.ENERGIZED_CRYSTAL_BLOCK_ITEM.get()));
                state.addProperty("crystalResult",forge.getItem(5).is(com.example.examplemod.AncientAnvilContent.CRYSTAL_BLOCK_ITEM.get())?forge.getItem(5).getCount():0);
                state.addProperty("crystalInventory",minecraft.player.getInventory().countItem(com.example.examplemod.AncientAnvilContent.CRYSTAL.get()));state.addProperty("crystalBlockInventory",minecraft.player.getInventory().countItem(com.example.examplemod.AncientAnvilContent.CRYSTAL_BLOCK_ITEM.get()));
                state.addProperty("alloyReady",forge.process.ready());state.addProperty("alloyCount",forge.getItem(5).is(com.example.examplemod.AncientAnvilContent.INGOT.get())?forge.getItem(5).getCount():0);
                state.addProperty("alloyScrap",forge.getItem(0).getCount());state.addProperty("alloyGold",forge.getItem(1).getCount());state.addProperty("alloyIron",forge.getItem(2).getCount());state.addProperty("melting",com.example.examplemod.AncientAlloy.melting(forge));state.addProperty("meltCount",forge.getItem(5).is(com.example.examplemod.AncientAnvilContent.SCRAP_ITEM.get())?forge.getItem(5).getCount():0);
                state.addProperty("forgeHeating",forge.process.heating());state.addProperty("forgeFinished",forge.process.finished());state.addProperty("forgeRemaining",forge.process.remaining());
                state.addProperty("frontTableAbsent",minecraft.level.getBlockState(forgePosition.north(2)).isAir());
                if(minecraft.player!=null){int ingots=0,recovered=0;for(int i=0;i<36;i++){var item=minecraft.player.getInventory().getItem(i);if(item.is(com.example.examplemod.AncientAnvilContent.INGOT.get()))ingots+=item.getCount();if(item.is(com.example.examplemod.ArchaeologyContent.PICKAXE.get())||com.example.examplemod.ReconstructionContent.pieces().contains(item.getItem()))recovered+=item.getCount();}state.addProperty("ingotInventory",ingots);state.addProperty("recoveredLegacyItems",recovered);state.addProperty("flintDamage",minecraft.player.getInventory().getItem(3).getDamageValue());}
            }
            if(anvilPosition!=null&&minecraft.level!=null){var a=minecraft.level.getBlockState(anvilPosition);boolean placed=a.is(com.example.examplemod.AncientAnvilContent.ANVIL.get());state.addProperty("anvilPlaced",placed);state.addProperty("anvilLarge",placed&&a.getValue(com.example.examplemod.AncientAnvilBlock.LARGE));state.addProperty("anvilTier",placed?a.getValue(com.example.examplemod.AncientAnvilBlock.TIER):-1);state.addProperty("anvilMissing",com.example.examplemod.AncientAnvilBlockEntity.missing(minecraft.level,anvilPosition).size());state.addProperty("anvilFreeEdge",minecraft.level.getBlockState(anvilPosition.east(2)).is(com.example.examplemod.AncientAnvilContent.RUNESTONE.get()));state.addProperty("anvilGuide",AncientAnvilPreview.active(minecraft.level,anvilPosition));var plan=com.example.examplemod.AnvilGuide.next(minecraft.level,anvilPosition);state.addProperty("guideTier",plan.tier());state.addProperty("guideMissing",plan.missing(minecraft.level).size());state.addProperty("aimedAtAnvil",minecraft.hitResult instanceof net.minecraft.world.phys.BlockHitResult hit&&(hit.getBlockPos().equals(anvilPosition)||minecraft.level.getBlockState(hit.getBlockPos()).is(com.example.examplemod.AncientAnvilContent.PART.get())&&com.example.examplemod.AncientAnvilPartBlock.core(hit.getBlockPos(),minecraft.level.getBlockState(hit.getBlockPos())).equals(anvilPosition)));}
            if(minecraft.player!=null){int count=0;for(int i=0;i<36;i++)if(minecraft.player.getInventory().getItem(i).is(com.example.examplemod.AncientAnvilContent.SCRAP_ITEM.get()))count+=minecraft.player.getInventory().getItem(i).getCount();state.addProperty("scrapInventory",count);state.addProperty("holdingArtifact",minecraft.player.getMainHandItem().is(com.example.examplemod.ArchaeologyTableMenu.ARTIFACTS));}
            if(feedCruncherId>=0&&minecraft.level!=null){state.addProperty("aimedAtCruncher",minecraft.hitResult instanceof net.minecraft.world.phys.EntityHitResult hit&&hit.getEntity().getId()==feedCruncherId);state.addProperty("cruncherChewing",minecraft.level.getEntity(feedCruncherId) instanceof com.example.examplemod.Cruncher c&&c.isCrunching());}
            if(anvilPosition!=null&&minecraft.level!=null&&minecraft.level.getBlockEntity(anvilPosition) instanceof com.example.examplemod.AncientAnvilBlockEntity energy){
                var front=energy.getBlockState().getValue(com.example.examplemod.AncientAnvilBlock.FACING);var stages=com.example.examplemod.AnvilGuide.stages(minecraft.level);var status=com.example.examplemod.AnvilTierSix.inspect(minecraft.level,anvilPosition,front,stages);
                state.addProperty("tier6PreviewBlocks",TierSixPreviewScene.count());state.addProperty("tier6Preview",TierSixPreviewScene.current());state.addProperty("tier6Crystals",status.crystals());state.addProperty("tier6Color",status.color());state.addProperty("energyColor",energy.energyColor);state.addProperty("energyActive",energy.energyUntil>minecraft.level.getGameTime());state.addProperty("energyBeams",AnvilEnergyRenderer.extract(energy,0).size());
                state.addProperty("tier6CollarRunes",minecraft.player.getInventory().countItem(com.example.examplemod.AncientAnvilContent.RUNESTONE_ITEM.get()));state.addProperty("tier6CollarMetals",minecraft.player.getInventory().countItem(net.minecraft.world.item.Items.IRON_BLOCK));state.addProperty("tier6CollarSlabs",minecraft.player.getInventory().countItem(com.example.examplemod.AnvilTierSix.collarSlab().asItem()));
                state.addProperty("tier6CrystalItems",minecraft.player.getInventory().countItem(net.minecraft.world.item.Items.END_CRYSTAL));state.addProperty("tier6GlassItems",minecraft.player.getInventory().countItem(com.example.examplemod.AnvilTierSix.stainedGlass("light_blue").asItem()));state.addProperty("tier6ObsidianItems",minecraft.player.getInventory().countItem(net.minecraft.world.item.Items.OBSIDIAN));state.addProperty("tier6CapItems",minecraft.player.getInventory().countItem(com.example.examplemod.AncientAnvilContent.ENERGIZED_CRYSTAL_BLOCK_ITEM.get()));
                state.addProperty("aimedAtCrystalCap",minecraft.hitResult instanceof net.minecraft.world.phys.BlockHitResult hit&&minecraft.level.getBlockState(hit.getBlockPos()).is(net.minecraft.world.level.block.Blocks.OBSIDIAN));
            }
            if(anvilPosition!=null&&minecraft.level!=null&&minecraft.level.getBlockEntity(anvilPosition) instanceof com.example.examplemod.AncientAnvilBlockEntity be){
                state.addProperty("foundationRunestone",com.example.examplemod.AncientAnvilStructure.foundation(anvilPosition,be.getBlockState().getValue(com.example.examplemod.AncientAnvilBlock.FACING)).stream().filter(p->minecraft.level.getBlockState(p).is(com.example.examplemod.AncientAnvilContent.RUNESTONE.get())).count());
                state.addProperty("foundationObstruction",minecraft.level.getBlockState(anvilPosition.offset(2,-1,2)).is(net.minecraft.world.level.block.Blocks.STONE));
                state.addProperty("guideSneaking",minecraft.player.isShiftKeyDown());state.addProperty("holdingForgeHammer",minecraft.player.getMainHandItem().is(com.example.examplemod.AncientAnvilContent.IRON_FORGE_HAMMER.get()));
                state.addProperty("smithStoredXp",be.storedExperience());state.addProperty("smithXpCapacity",be.experienceCapacity());state.addProperty("smithXp",com.example.examplemod.AnvilExperience.available(minecraft.player));state.addProperty("smithOutputCount",be.output().getCount());state.addProperty("smithStones",minecraft.player.getInventory().countItem(net.minecraft.world.item.Items.DEEPSLATE)+minecraft.player.getInventory().countItem(net.minecraft.world.item.Items.COBBLED_DEEPSLATE));state.addProperty("smithGold",minecraft.player.getInventory().countItem(net.minecraft.world.item.Items.GOLD_INGOT));state.addProperty("smithInputs",be.inputCount());state.addProperty("smithWork",be.work());state.addProperty("smithOutput",be.output().is(com.example.examplemod.AncientAnvilContent.RUNESTONE_ITEM.get()));
                var hit=minecraft.hitResult;var slot=hit instanceof net.minecraft.world.phys.BlockHitResult block?com.example.examplemod.AnvilSlot.nearest(anvilPosition,be.getBlockState().getValue(com.example.examplemod.AncientAnvilBlock.FACING),block.getLocation()):null;state.addProperty("smithAim",slot==null?"":slot.id);
                int runes=0,hammerDamage=0;for(int i=0;i<minecraft.player.getInventory().getContainerSize();i++){var stack=minecraft.player.getInventory().getItem(i);if(stack.is(com.example.examplemod.AncientAnvilContent.RUNESTONE_ITEM.get()))runes+=stack.getCount();if(stack.is(com.example.examplemod.AncientAnvilContent.IRON_FORGE_HAMMER.get()))hammerDamage=stack.getDamageValue();}state.addProperty("smithRunes",runes);state.addProperty("guideKeystones",minecraft.player.getInventory().countItem(com.example.examplemod.AncientAnvilContent.CANOPY_KEYSTONE_ITEM.get()));state.addProperty("guideCaps",minecraft.player.getInventory().countItem(net.minecraft.world.item.Items.DIAMOND_BLOCK));state.addProperty("guideBuckets",minecraft.player.getInventory().countItem(net.minecraft.world.item.Items.WATER_BUCKET)+minecraft.player.getInventory().countItem(net.minecraft.world.item.Items.LAVA_BUCKET));state.addProperty("smithHammerDamage",hammerDamage);
            }
            if(ForgeRuneVisualQa.core!=null&&minecraft.level!=null&&minecraft.level.getBlockEntity(ForgeRuneVisualQa.core) instanceof com.example.examplemod.AncientAnvilBlockEntity runeCore){
                state.addProperty("runeBank",runeCore.storedExperience());state.addProperty("runePulseActive",runeCore.energyUntil>minecraft.level.getGameTime());state.addProperty("runePulseColor",runeCore.energyColor);state.addProperty("runePlayerXp",com.example.examplemod.AnvilExperience.available(minecraft.player));state.addProperty("runeTier",runeCore.getBlockState().getValue(com.example.examplemod.AncientAnvilBlock.TIER));
                var lens=com.example.examplemod.AnvilTierSix.inspect(minecraft.level,ForgeRuneVisualQa.core,net.minecraft.core.Direction.NORTH,com.example.examplemod.AnvilGuide.stages(minecraft.level));state.addProperty("runeglassLens",lens.complete());state.addProperty("runeglassColor",lens.color());
            }
            if(assetsAnvil!=null&&minecraft.level!=null){var s=minecraft.level.getBlockState(assetsAnvil);boolean anvil=s.is(com.example.examplemod.AncientAnvilContent.ANVIL.get());state.addProperty("assetsLarge",anvil&&s.getValue(com.example.examplemod.AncientAnvilBlock.LARGE));if(anvil){var facing=s.getValue(com.example.examplemod.AncientAnvilBlock.FACING);state.addProperty("assetsFacing",facing.name());state.addProperty("assetsDesign",s.getValue(com.example.examplemod.AncientAnvilBlock.DESIGN).name());state.addProperty("sampleInventory",minecraft.player.getInventory().getItem(0).getCount());
                // Empty geometry keeps its stable index, but must not own a world cell.
                boolean exact = s.getValue(com.example.examplemod.AncientAnvilBlock.EXPANDED);
                int count = 1;
                for (var cell : com.example.examplemod.AncientAnvilStructure.CELLS) {
                    if (cell.index() == 0) continue;
                    var pos = cell.at(assetsAnvil, facing);
                    boolean expected = !com.example.examplemod.ExpandedAncientAnvilGeometry.cell(
                            cell.index(), facing).isEmpty();
                    boolean present = com.example.examplemod.AncientAnvilStructure.belongs(
                            minecraft.level, pos, assetsAnvil, facing, cell.index());
                    if (present) count++;
                    if (expected != present) exact = false;
                }
                state.addProperty("assetsCells", count);
                state.addProperty("assetsFootprint", exact && count > 1);
            }state.addProperty("assetsIngotDropped",!minecraft.level.getEntitiesOfClass(net.minecraft.world.entity.item.ItemEntity.class,new net.minecraft.world.phys.AABB(minecraft.player.blockPosition()).inflate(8),e->e.getItem().is(com.example.examplemod.AncientAnvilContent.INGOT.get())).isEmpty());}
            Path temporary=DIRECTORY.resolve("state.tmp");Files.writeString(temporary,JSON.toJson(state),StandardCharsets.UTF_8);
            Files.move(temporary,DIRECTORY.resolve("state.json"),StandardCopyOption.REPLACE_EXISTING,StandardCopyOption.ATOMIC_MOVE);
            if(sequence==1)ExampleMod.LOGGER.info("CLIENT_VISUAL_QA_READY: actual Minecraft client renderer running");
        }catch(Exception failure){throw new IllegalStateException("Cannot write live visual-QA observations",failure);}
    }
    private static void widgets(GuiEventListener child,JsonArray output){
        if(child instanceof AbstractWidget widget){
            var b=new JsonObject();b.addProperty("label",widget.getMessage().getString());b.addProperty("enabled",widget.active&&widget.visible);
            if (child instanceof net.minecraft.client.gui.components.EditBox edit
                    && worldSetup)
                b.addProperty("editValue",edit.getValue());
            b.addProperty("x",widget.getX());b.addProperty("y",widget.getY());b.addProperty("width",widget.getWidth());b.addProperty("height",widget.getHeight());output.add(b);
        }
        if(child instanceof ContainerEventHandler container)for(var nested:container.children())widgets(nested,output);
    }
    private record Measure(Minecraft minecraft) implements ExcavationScreenView.Canvas {
        @Override public int textWidth(String text){return minecraft.font.width(text);}
        @Override public void fill(int x,int y,int w,int h,int color){throw new UnsupportedOperationException();}
        @Override public void texture(net.minecraft.resources.Identifier id,int x,int y,int w,int h,float u,float v,int sw,int sh,int tw,int th,int color){throw new UnsupportedOperationException();}
        @Override public void text(String text,int x,int y,int color){throw new UnsupportedOperationException();}
    }
    private ClientVisualQa(){}
}
