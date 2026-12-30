package com.example.examplemod;

import java.util.List;
import java.util.Locale;
import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.item.component.ItemLore;

/** Per-part excavation quality and provenance survive reconstruction. */
public final class ArtifactQuality {
    public static final String RECOVERED="examplemod:recovered",ASSEMBLY="examplemod:reconstruction";
    public static int score(ItemStack stack){
        var root=stack.getOrDefault(DataComponents.CUSTOM_DATA,CustomData.EMPTY).copyTag();var tag=root.getCompoundOrEmpty(RECOVERED);
        return tag.contains("Quality")?Math.clamp(root.getCompoundOrEmpty(ComponentWork.KEY).getIntOr("Quality",tag.getIntOr("Quality",0)),0,ComponentWork.MAX_QUALITY):-1;
    }
    public static void showRecoveredScore(ItemStack stack){
        int score=score(stack);if(score<0)return;
        stack.set(DataComponents.LORE,new ItemLore(PickaxeModifiers.pieceLore(stack)));
    }
    public static double average(List<ItemStack> pieces){return pieces.isEmpty()?0:pieces.stream().mapToInt(s->Math.max(0,score(s))).sum()/(double)pieces.size();}
    public static double assemblyScore(ItemStack stack){
        var tag=stack.getOrDefault(DataComponents.CUSTOM_DATA,CustomData.EMPTY).copyTag().getCompoundOrEmpty(ASSEMBLY);
        return tag.getIntOr("Version",0)==1?Math.clamp(tag.getDoubleOr("Score",0),0,ComponentWork.MAX_QUALITY):-1;
    }
    public static String formatted(double score){return String.format(Locale.ROOT,"%.1f",score);}
    public static ItemStack assemble(List<ItemStack> pieces){
        return assemble(ReconstructionPattern.PICKAXE,pieces);
    }
    public static ItemStack assemble(ReconstructionPattern pattern,List<ItemStack> pieces){
        if(pieces.size()!=pattern.parts.size())throw new IllegalArgumentException("Wrong part count for "+pattern.key());
        for(int i=0;i<pieces.size();i++)if(!pieces.get(i).is(pattern.part(pattern.slots.get(i))))throw new IllegalArgumentException("Wrong reconstruction part");
        var result=new ItemStack(pattern.output());
        var record=assemblyRecord(pattern,pieces);
        var root=new CompoundTag();root.put(ASSEMBLY,record);result.set(DataComponents.CUSTOM_DATA,CustomData.of(root));
        result.set(DataComponents.LORE,new ItemLore(List.of(Component.literal("Assembly score: "+formatted(record.getDoubleOr("Score",0))+"/100").withStyle(net.minecraft.ChatFormatting.GRAY))));
        if (pattern == ReconstructionPattern.PICKAXE) PickaxeFinishes.assemble(result, record);
        PickaxeModifiers.applyToAssembly(result);
        return result;
    }
    /** Both assembly stations validate their own input types before recording the same provenance. */
    static CompoundTag assemblyRecord(ReconstructionPattern pattern,List<ItemStack> pieces){
        var record=new CompoundTag();var parts=new CompoundTag();int total=0;
        for(int i=0;i<pieces.size();i++){
            var stack=pieces.get(i);var data=stack.getOrDefault(DataComponents.CUSTOM_DATA,CustomData.EMPTY).copyTag().getCompoundOrEmpty(RECOVERED).copy();
            int score=score(stack);total+=Math.max(0,score);data.putInt("Score",Math.max(0,score));data.putBoolean("Scored",score>=0);
            data.putString("Item",net.minecraft.core.registries.BuiltInRegistries.ITEM.getKey(stack.getItem()).toString());
            var modifiers=stack.getOrDefault(DataComponents.CUSTOM_DATA,CustomData.EMPTY).copyTag().getCompoundOrEmpty(ArtifactModifiers.KEY);
            if(!modifiers.isEmpty())data.put("Modifiers",modifiers.copy());
            var customization=ComponentWork.state(stack);if(!customization.isEmpty())data.put("Customization",customization.copy());
            parts.put(pattern.parts.get(i),data);
        }
        record.putInt("Version",1);record.putInt("PartCount",pieces.size());record.putString("Pattern",pattern.key());record.putInt("ScoreTotal",total);record.putDouble("Score",total/(double)pieces.size());record.put("Parts",parts);
        return record;
    }
}



