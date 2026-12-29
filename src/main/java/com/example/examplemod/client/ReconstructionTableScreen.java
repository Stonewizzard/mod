package com.example.examplemod.client;

import com.example.examplemod.*;
import com.mojang.blaze3d.platform.InputConstants;
import java.util.List;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ServerboundContainerButtonClickPacket;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.item.component.CustomModelData;

public final class ReconstructionTableScreen extends AbstractContainerScreen<ReconstructionTableMenu> {
    private final CustomData[] observed = new CustomData[ReconstructionPattern.PICKAXE.slots.size()];
    private ItemStack preview = ItemStack.EMPTY;

    // This icon never enters a slot. Only the actual Assemble packet creates an output.
    private ItemStack previewIcon() {
        var pattern = ReconstructionPattern.PICKAXE;
        boolean changed = preview.isEmpty();
        for (int slot : pattern.slots) {
            var input = menu.getSlot(slot).getItem().get(DataComponents.CUSTOM_DATA);
            if (observed[slot] == input) continue;
            observed[slot] = input;
            changed = true;
        }
        if (changed) {
            var finishes = pattern.slots.stream().map(i -> PickaxeFinishes.of(menu.getSlot(i).getItem())).toList();
            preview = new ItemStack(pattern.output());
            preview.set(DataComponents.CUSTOM_MODEL_DATA,
                    new CustomModelData(List.of(), List.of(), finishes, List.of()));
        }
        return preview;
    }

    public ReconstructionTableScreen(ReconstructionTableMenu menu,Inventory inventory,Component title){super(menu,inventory,title,320,242);}
    @Override public void extractBackground(GuiGraphicsExtractor g,int mouseX,int mouseY,float partialTick){
        boolean[] inserted=new boolean[5];int[] scores=new int[5];for(int i=0;i<5;i++){inserted[i]=ReconstructionTableMenu.accepts(menu.pattern(),i,menu.getSlot(i).getItem());scores[i]=ArtifactQuality.score(menu.getSlot(i).getItem());}
        var state=new ReconstructionScreenView.State(menu.pattern(),inserted,scores,!menu.getSlot(5).getItem().isEmpty(),menu.previewScore(),menu.hasSpareParts());
        var output = ReconstructionTableMenu.POSITIONS[5];
        ReconstructionScreenView.draw(new ExcavationScreenView.Canvas(){
            @Override public void fill(int x,int y,int w,int h,int color){g.fill(leftPos+x,topPos+y,leftPos+x+w,topPos+y+h,color);}
            @Override public void texture(Identifier id,int x,int y,int w,int h,float u,float v,int sw,int sh,int tw,int th,int color){g.blit(RenderPipelines.GUI_TEXTURED,id,leftPos+x,topPos+y,u,v,w,h,sw,sh,tw,th,color);}
            @Override public void text(String text,int x,int y,int color){g.text(font,text,leftPos+x,topPos+y,color,false);}
            @Override public int textWidth(String text){return font.width(text);}
        }, state, () -> g.item(previewIcon(), leftPos + output[0], topPos + output[1]));
    }
    @Override protected void extractLabels(GuiGraphicsExtractor g,int mouseX,int mouseY){}
    @Override public boolean mouseClicked(MouseButtonEvent event,boolean doubleClick){
        int button=ReconstructionScreenView.buttonAt(event.x()-leftPos,event.y()-topPos);
        if(button>=0){if(event.button()==InputConstants.MOUSE_BUTTON_LEFT&&minecraft.getConnection()!=null)minecraft.getConnection().send(new ServerboundContainerButtonClickPacket(menu.containerId,button));return true;}
        return super.mouseClicked(event,doubleClick);
    }
}

