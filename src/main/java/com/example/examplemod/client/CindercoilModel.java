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

/** A plated burrower. The tail loops around the left flank and braces above its snout. */
public final class CindercoilModel extends EntityModel<CindercoilModel.State> {
  public static final ModelLayerLocation LAYER = new ModelLayerLocation(
      Identifier.fromNamespaceAndPath(ExampleMod.MODID, "cindercoil"), "main");

  public static final class State extends LivingEntityRenderState {
    float reach, hook, squeeze, lipY;
    boolean sliding;
  }

  private static final int RINGS = 7;
  private final ModelPart body, head, barb;
  private final ModelPart[] feet = new ModelPart[4];
  private final ModelPart[] tail = new ModelPart[RINGS];

  public CindercoilModel(ModelPart root) {
    super(root);
    body = root.getChild("body");
    head = root.getChild("head");
    barb = root.getChild("barb");
    for (int i = 0; i < feet.length; i++) feet[i] = root.getChild("foot" + i);
    for (int i = 0; i < tail.length; i++) tail[i] = root.getChild("ring" + i);
  }

  public static LayerDefinition createBodyLayer() {
    var mesh = new MeshDefinition();
    var root = mesh.getRoot();
    var body = root.addOrReplaceChild("body", CubeListBuilder.create()
        .texOffs(0, 0).addBox(-3, -3, -4, 6, 6, 8), PartPose.offset(-1.7F, 19, .5F));
    for (int i = 0; i < 3; i++) {
      body.addOrReplaceChild("plate" + i, CubeListBuilder.create()
          .texOffs(50, 10).addBox(-2, -1, -1, 4, 1, 2),
          PartPose.offsetAndRotation(0, -2.8F, -1 + 2 * i, .28F, 0, 0));
    }
    var head = root.addOrReplaceChild("head", CubeListBuilder.create()
        .texOffs(30, 0).addBox(-2.5F, -2.5F, -2, 5, 5, 4)
        .texOffs(50, 0).addBox(-2, .2F, -3.8F, 4, 2, 2),
        PartPose.offset(-3.1F, 17.5F, -3));
    for (int i = 0; i < 2; i++) {
      head.addOrReplaceChild("horn" + i, CubeListBuilder.create()
          .texOffs(50, 5).addBox(-.5F, -2, 0, 1, 2, 3),
          PartPose.offsetAndRotation(i == 0 ? 1.7F : -1.7F, -1.7F, -.7F, .38F, 0, 0));
    }
    for (int i = 0; i < 4; i++) {
      root.addOrReplaceChild("foot" + i, CubeListBuilder.create()
          .texOffs(30, 10).addBox(-1, -3, -1.5F, 2, 3, 3)
          .texOffs(40, 10).addBox(-1, -1, -3, 2, 1, 2),
          PartPose.offset(-1.7F + (i % 2 == 0 ? 2.7F : -2.7F), 24, i < 2 ? -1.5F : 3));
    }
    for (int i = 0; i < RINGS; i++) {
      root.addOrReplaceChild("ring" + i, CubeListBuilder.create()
          .texOffs(i < 5 ? 0 : 14, 16).addBox(-1.5F, -1.5F, -.3F, 3, 3, 3),
          PartPose.ZERO);
    }
    root.addOrReplaceChild("barb", CubeListBuilder.create()
        .texOffs(28, 16).addBox(-1, -1, -1, 2, 2, 2)
        .texOffs(36, 16).addBox(-.5F, -2.5F, -.95F, 1, 2, 1), PartPose.ZERO);
    return LayerDefinition.create(mesh, 64, 32);
  }

  @Override
  public void setupAnim(State state) {
    super.setupAnim(state);
    float reach = state.reach;
    float hook = state.hook;
    float squeeze = state.squeeze;
    float breath = Mth.sin(state.ageInTicks * .15F) * (1 - hook);
    float step = state.sliding ? Mth.sin(state.ageInTicks * .8F) : 0;
    body.y += .15F * breath + .95F * squeeze;
    body.z -= .7F * squeeze;
    body.xScale = 1 + .14F * squeeze;
    body.yScale = 1 - .18F * squeeze;
    head.y += .22F * breath + 2.2F * squeeze;
    head.xRot = .05F * breath + .19F * squeeze;
    head.yRot = (1 - reach) * Math.clamp(state.yRot * Mth.DEG_TO_RAD, -.22F, .22F);
    for (int i = 0; i < feet.length; i++) {
      float stride = (i == 0 || i == 3) ? step : -step;
      feet[i].z += .7F * stride;
      feet[i].y -= .5F * Math.max(0, stride);
      feet[i].x += (i % 2 == 0 ? 1 : -1) * .65F * squeeze;
    }

    // Keep the tip planted at the 1/64-block working gap while the loop tightens behind it.
    barb.x = 2.7F * (1 - reach);
    barb.y = Mth.lerp(reach, 15.5F + .5F * breath, state.lipY);
    barb.z = Mth.lerp(reach, -3.8F, -6.45F);
    float arch = 2.4F * hook - (1.6F + .3F * Mth.sin(state.ageInTicks * .45F)) * squeeze;
    float bend = 1.7F * squeeze;
    float low = Math.max(0, barb.y - 13);
    tail[0].setPos(body.x, body.y, body.z + 3);
    tail[1].setPos(.8F, 19.5F, 5.1F - squeeze);
    tail[2].setPos(3.8F, 19, 4.5F - squeeze);
    tail[3].setPos(5.1F - bend * .4F, 16.3F - arch * .5F, 2.5F - squeeze);
    tail[4].setPos(5.2F - bend, 13.5F - arch + low * .3F, .1F);
    tail[5].setPos(4.5F - bend, 13 - arch * .45F + low * .65F, -2 - reach);
    tail[6].setPos(3.6F - 1.95F * reach, barb.y - 1, -2.7F - 2.2F * reach);
    for (int i = 0; i < tail.length; i++) {
      var ring = tail[i];
      var next = i + 1 < tail.length ? tail[i + 1] : barb;
      float dx = next.x - ring.x, dy = next.y - ring.y, dz = next.z - ring.z;
      double horizontal = Math.hypot(dx, dz);
      ring.xRot = (float) Math.atan2(-dy, horizontal);
      ring.yRot = (float) Math.atan2(dx, dz);
      ring.xScale = ring.yScale = 1.18F - i * .11F;
      ring.zScale = (float) Math.hypot(horizontal, dy) / 2.4F;
    }
  }
}
