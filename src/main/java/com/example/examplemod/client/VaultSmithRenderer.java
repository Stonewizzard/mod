package com.example.examplemod.client;

import com.example.examplemod.ExampleMod;
import com.example.examplemod.VaultSmith;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.Identifier;

public final class VaultSmithRenderer
    extends MobRenderer<VaultSmith, VaultSmithModel.State, VaultSmithModel> {
  private static final Identifier SKIN =
      Identifier.fromNamespaceAndPath(ExampleMod.MODID, "textures/entity/vault_smith.png");
  private static final Identifier EMBERS =
      Identifier.fromNamespaceAndPath(ExampleMod.MODID, "textures/entity/vault_smith_embers.png");

  public VaultSmithRenderer(EntityRendererProvider.Context context) {
    super(context, new VaultSmithModel(context.bakeLayer(VaultSmithModel.LAYER)), 1.5F);
    addLayer(new Embers(this));
  }

  @Override public VaultSmithModel.State createRenderState() {
    return new VaultSmithModel.State();
  }

  @Override public Identifier getTextureLocation(VaultSmithModel.State state) {
    return SKIN;
  }

  @Override
  public void extractRenderState(VaultSmith mob, VaultSmithModel.State state, float partial) {
    super.extractRenderState(mob, state, partial);
    state.phase = mob.phase();
    state.time = mob.ticks() + partial;
    state.progress = mob.progress(partial);
    state.vented = mob.vented();
  }

  private static final class Embers extends RenderLayer<VaultSmithModel.State, VaultSmithModel> {
    Embers(VaultSmithRenderer parent) {
      super(parent);
    }

    @Override
    public void submit(PoseStack poses, SubmitNodeCollector collector, int light,
        VaultSmithModel.State state, float yaw, float pitch) {
      if (state.isInvisible || state.phase == VaultSmith.Phase.DORMANT
          || state.phase == VaultSmith.Phase.DEFEATED) return;
      int tint = switch (state.phase) {
        case WAKE -> state.progress < .35F ? 0xff9b452d : 0xffffc776;
        case BRACE -> state.progress < .65F ? 0xffffae54 : 0xffffffff;
        case SLAM -> 0xffffffff;
        default -> 0xffffdc97;
      };
      collector.order(1).submitModel(getParentModel(), state, poses,
          RenderTypes.entityCutoutZOffset(EMBERS), 0xf000f0, OverlayTexture.NO_OVERLAY,
          tint, null, state.outlineColor);
    }
  }
}
