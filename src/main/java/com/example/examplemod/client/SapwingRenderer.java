package com.example.examplemod.client;

import com.example.examplemod.ExampleMod;
import com.example.examplemod.Sapwing;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.resources.Identifier;

public final class SapwingRenderer
    extends MobRenderer<Sapwing, SapwingModel.State, SapwingModel> {
  static final Identifier SKIN =
      Identifier.fromNamespaceAndPath(ExampleMod.MODID, "textures/entity/sapwing.png");

  public SapwingRenderer(EntityRendererProvider.Context context) {
    super(context, new SapwingModel(context.bakeLayer(SapwingModel.LAYER)), .28F);
  }

  @Override public SapwingModel.State createRenderState() {
    return new SapwingModel.State();
  }

  @Override public Identifier getTextureLocation(SapwingModel.State state) {
    return SKIN;
  }

  @Override
  public void extractRenderState(Sapwing mob, SapwingModel.State state, float partial) {
    super.extractRenderState(mob, state, partial);
    int tick = mob.pullTicks();
    state.pull = tick > 0 ? tick - 1 + partial : -1;
    state.amberSpan = mob.amberSpan();
    state.flying = tick == 0 && mob.flying();
  }
}
