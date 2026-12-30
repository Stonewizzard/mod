package com.example.examplemod.client;

import com.example.examplemod.ExampleMod;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Mth;

/** A resin lacewing. Four feet brace on the crown while the front pair work the threads. */
public final class SapwingModel extends EntityModel<SapwingModel.State> {
  public static final ModelLayerLocation LAYER = new ModelLayerLocation(
      Identifier.fromNamespaceAndPath(ExampleMod.MODID, "sapwing"), "main");

  public static final class State extends LivingEntityRenderState {
    float pull = -1;
    int amberSpan = 1;
    boolean flying;
  }

  private final ModelPart body, head, abdomen;
  private final ModelPart[] fan = new ModelPart[2], shell = new ModelPart[2], wing = new ModelPart[2];
  private final ModelPart[] arm = new ModelPart[2], claw = new ModelPart[2], thread = new ModelPart[2];
  private final ModelPart[] feet = new ModelPart[4];

  public SapwingModel(ModelPart root) {
    super(root);
    body = root.getChild("body");
    head = body.getChild("head");
    abdomen = body.getChild("abdomen");
    for (int i = 0; i < 2; i++) {
      fan[i] = head.getChild("fan" + i);
      shell[i] = body.getChild("shell" + i);
      wing[i] = body.getChild("wing" + i);
      arm[i] = root.getChild("arm" + i);
      claw[i] = root.getChild("claw" + i);
      thread[i] = root.getChild("thread" + i);
    }
    for (int i = 0; i < 4; i++) feet[i] = root.getChild("foot" + i);
  }

  public static LayerDefinition createBodyLayer() {
    var mesh = new MeshDefinition();
    var root = mesh.getRoot();
    var body = root.addOrReplaceChild("body", CubeListBuilder.create()
        .texOffs(0, 0).addBox(-2.5F, -2, -2, 5, 4, 5), PartPose.offset(0, 19.5F, 0));
    var head = body.addOrReplaceChild("head", CubeListBuilder.create()
        .texOffs(22, 0).addBox(-3, -2, -2, 6, 4, 3), PartPose.offset(0, -.35F, -2.7F));
    body.addOrReplaceChild("abdomen", CubeListBuilder.create()
        .texOffs(42, 0).addBox(-2, -1.5F, 0, 4, 3, 4)
        .texOffs(42, 8).addBox(-1, -1, 4, 2, 2, 2), PartPose.offset(0, 0, 2.5F));
    for (int i = 0; i < 2; i++) {
      int side = i == 0 ? 1 : -1;
      head.addOrReplaceChild("eye" + i, CubeListBuilder.create()
          .texOffs(44, 23).addBox(-1, -1, -1, 2, 2, 2),
          PartPose.offset(2.4F * side, 0, -1.45F));
      head.addOrReplaceChild("fan" + i, CubeListBuilder.create()
          .texOffs(12, 23).addBox(-.5F, -3, -.5F, 1, 3, 1)
          .texOffs(18, 23).addBox(-.5F, -3.95F, -.5F, 3, 1, 1)
          .texOffs(18, 23).addBox(.5F, -2.25F, -.5F, 3, 1, 1),
          PartPose.offset(1.25F * side, -1.75F, -.85F));
      body.addOrReplaceChild("shell" + i, CubeListBuilder.create().mirror(i != 0)
          .texOffs(0, 11).addBox(i == 0 ? 0 : -5, -1, 0, 5, 1, 9),
          PartPose.offset(.1F * side, -2, -1.2F));
      body.addOrReplaceChild("wing" + i, CubeListBuilder.create().mirror(i != 0)
          .texOffs(30, 12).addBox(i == 0 ? 0 : -4, -1, 0, 4, 1, 7),
          PartPose.offset(1.25F * side, -.9F, .55F));
      root.addOrReplaceChild("arm" + i, CubeListBuilder.create()
          .texOffs(0, 23).addBox(-.5F, 0, -.5F, 1, 4, 1), PartPose.ZERO);
      root.addOrReplaceChild("claw" + i, CubeListBuilder.create()
          .texOffs(28, 23).addBox(-1, -1, -1, 2, 1, 2), PartPose.ZERO);
      root.addOrReplaceChild("thread" + i, CubeListBuilder.create()
          .texOffs(38, 23).addBox(-.5F, 0, -.5F, 1, 4, 1), PartPose.ZERO);
    }
    for (int i = 0; i < 4; i++) {
      int side = i % 2 == 0 ? 1 : -1;
      root.addOrReplaceChild("foot" + i, CubeListBuilder.create()
          .texOffs(0, 23).addBox(-.5F, -.5F, -.5F, 1, 4, 1)
          .texOffs(5, 23).addBox(-.5F, 2.75F, -1, 1, 1, 2),
          PartPose.offset(2 * side, 20.25F, i < 2 ? 0 : 2.5F));
    }
    return LayerDefinition.create(mesh, 64, 32);
  }

  @Override
  public void setupAnim(State state) {
    super.setupAnim(state);
    float age = state.ageInTicks;
    boolean flying = state.flying;
    boolean pulling = state.pull >= 0;
    float breath = Mth.sin(age * .16F);
    float beat = Mth.sin(age * 1.45F);
    float phase = state.pull % 5;
    float lift = pulling ? Mth.sin(Mth.PI * phase / 5) : 0;
    // The renderer flips model X, so positive X faces west when looking north.
    float lean = (state.pull < 5 ? 1 : -1) * lift;
    body.y += flying ? .23F * beat : .12F * breath - .55F * lift;
    body.zRot = -.14F * lean;
    abdomen.xRot = -.12F + .08F * breath - .18F * lift;
    head.yRot = pulling ? -.35F * lean : Math.clamp(state.yRot * Mth.DEG_TO_RAD, -.4F, .4F);
    // Keep the jaw clear of both filaments, including the one held during the second draw.
    float brace = pulling ? Math.min(1, state.pull) : 0;
    head.y -= .95F * brace;
    head.z += .4F * brace;
    head.xRot = pulling ? .28F - .4F * lift : .08F * breath;
    for (int i = 0; i < 4; i++) {
      feet[i].xRot = flying ? .95F : 0;
      feet[i].zRot = (i % 2 == 0 ? -1 : 1) * .32F;
      // The low outside toe corner stays at y=24.
      if (!flying) feet[i].y = 24 - 3.75F * Mth.cos(.32F) - .5F * Mth.sin(.32F);
    }
    for (int i = 0; i < 2; i++) {
      int side = i == 0 ? 1 : -1;
      fan[i].yRot = i == 0 ? 0 : Mth.PI;
      fan[i].xRot = side * (.52F + .18F * Mth.sin(age * .22F + i) + .36F * lift);
      fan[i].zRot = side * (.46F + .15F * breath);
      shell[i].yRot = side * (flying ? 1.05F : .06F);
      shell[i].xRot = flying ? .2F + .36F * beat : -.11F + .08F * lift;
      wing[i].yRot = side * (flying ? .78F : .05F);
      wing[i].xRot = flying ? .48F * Mth.sin(age * 1.45F - .65F) : -.15F;

      // Each claw draws for just over three ticks and holds tension through release.
      float draw = Math.clamp(state.pull - i * 5, 0F, 5F);
      float tug = Mth.sin(Mth.PI * draw / 6.5F);
      var tip = claw[i];
      tip.x = side * (3.5F + 3.25F * tug);
      tip.y = flying ? 21.5F : 24 - 4.3F * tug;
      tip.z = flying ? -.8F : -2.8F - tug;
      link(arm[i], side * 2, body.y + .5F, -1.35F, tip, -.5F);
      thread[i].visible = tug > .01F;
      if (thread[i].visible) {
        // The bends are in cells (5, 7) and (10, 7). Only the surface anchors scale.
        link(thread[i], side * 2.5F * state.amberSpan, 24, -.5F * state.amberSpan, tip, -.2F);
        thread[i].xScale = thread[i].zScale = .72F;
      }
    }
  }

  private static void link(ModelPart part, float x, float y, float z, ModelPart tip, float offset) {
    part.x = x;
    part.y = y;
    part.z = z;
    float dx = tip.x - x;
    float dy = tip.y + offset - y;
    float dz = tip.z - z;
    double span = Math.hypot(dx, dy);
    part.xRot = (float) Math.atan2(dz, span);
    part.zRot = (float) Math.atan2(-dx, dy);
    part.yScale = (float) Math.hypot(span, dz) / 4;
  }
}
