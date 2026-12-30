package com.example.examplemod.client;

import com.example.examplemod.Cindercoil;
import com.example.examplemod.ExampleMod;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.resources.Identifier;

public final class CindercoilRenderer
    extends MobRenderer<Cindercoil, CindercoilModel.State, CindercoilModel> {
  private static final Identifier SKIN =
      Identifier.fromNamespaceAndPath(ExampleMod.MODID, "textures/entity/cindercoil.png");

  public CindercoilRenderer(EntityRendererProvider.Context context) {
    super(context, new CindercoilModel(context.bakeLayer(CindercoilModel.LAYER)), .42F);
  }

  @Override public CindercoilModel.State createRenderState() {
    return new CindercoilModel.State();
  }

  @Override public Identifier getTextureLocation(CindercoilModel.State state) {
    return SKIN;
  }

  @Override
  public void extractRenderState(Cindercoil mob, CindercoilModel.State state, float partial) {
    super.extractRenderState(mob, state, partial);
    String phase = mob.slidePhase();
    boolean holding = phase.equals("CONTACT");
    boolean returning = phase.equals("RETURN");
    state.sliding = phase.equals("APPROACH") || returning;
    float contact = holding ? mob.contactTicks() - 1 + partial : 0;
    float release = returning ? Math.clamp((mob.returnTicks() + partial - 1) / 4, 0F, 1F) : 1;
    state.hook = holding ? Math.min(contact / 8, 1) : 1 - release;
    state.squeeze = holding ? Math.clamp((contact - 12) / (mob.holdTicks() - 18), 0F, 1F)
        : (1 - release) * (1 - release);
    state.reach = holding ? 1 : returning ? 1 - release : state.sliding ? .75F : 0;
    // Lip centre is cell 11.5 on a 16-cell axis. Feet stand on the floor of that block.
    state.lipY = 24 - (11.5F * mob.broodSpan()) % 16;
  }
}
