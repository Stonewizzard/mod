package com.example.examplemod.client;

import com.example.examplemod.ExampleMod;
import com.example.examplemod.Rootsnout;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.resources.Identifier;

public final class RootsnoutRenderer
    extends MobRenderer<Rootsnout, RootsnoutModel.State, RootsnoutModel> {
  static final Identifier SKIN =
      Identifier.fromNamespaceAndPath(ExampleMod.MODID, "textures/entity/rootsnout.png");

  public RootsnoutRenderer(EntityRendererProvider.Context context) {
    super(context, new RootsnoutModel(context.bakeLayer(RootsnoutModel.LAYER)), .65F);
  }

  @Override public RootsnoutModel.State createRenderState() {
    return new RootsnoutModel.State();
  }

  @Override public Identifier getTextureLocation(RootsnoutModel.State state) {
    return SKIN;
  }

  @Override
  public void extractRenderState(Rootsnout mob, RootsnoutModel.State state, float partial) {
    super.extractRenderState(mob, state, partial);
    int tick = mob.pullTicks();
    state.time = tick > 0 ? tick + partial : 0;
    state.raised = mob.raisedPull();
    state.travel = mob.stride(partial);
    state.weight = mob.weight(partial);
  }
}
