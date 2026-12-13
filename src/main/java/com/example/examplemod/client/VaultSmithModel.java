package com.example.examplemod.client;

import com.example.examplemod.ExampleMod;
import com.example.examplemod.VaultSmith;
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

/** A stationary foundry construct. The two stamping faces meet the hot strip side by side. */
public final class VaultSmithModel extends EntityModel<VaultSmithModel.State> {
  public static final ModelLayerLocation LAYER = new ModelLayerLocation(
      Identifier.fromNamespaceAndPath(ExampleMod.MODID, "vault_smith"), "main");

  public static final class State extends LivingEntityRenderState {
    VaultSmith.Phase phase;
    float time, progress;
    boolean vented;
  }

  private final ModelPart chest, helm;
  private final ModelPart[] doors = new ModelPart[2], bellows = new ModelPart[2],
      upper = new ModelPart[2], elbow = new ModelPart[2], piston = new ModelPart[2],
      fist = new ModelPart[2];

  public VaultSmithModel(ModelPart root) {
    super(root);
    chest = root.getChild("chest");
    helm = chest.getChild("helm");
    for (int i = 0; i < 2; i++) {
      doors[i] = chest.getChild("door" + i);
      bellows[i] = chest.getChild("bellows" + i);
      upper[i] = root.getChild("upper" + i);
      elbow[i] = root.getChild("elbow" + i);
      piston[i] = root.getChild("piston" + i);
      fist[i] = root.getChild("fist" + i);
    }
  }

  public static LayerDefinition createBodyLayer() {
    var mesh = new MeshDefinition();
    var root = mesh.getRoot();
    var legs = CubeListBuilder.create()
        .texOffs(0, 125).addBox(-14, -28, -8.5F, 28, 6, 17)
        .texOffs(0, 39).addBox(-10, -43, -7, 20, 15, 14);
    var torso = CubeListBuilder.create()
        .texOffs(0, 0).addBox(-14, -9, -10, 28, 18, 20)
        .texOffs(83, 98).addBox(-19, -14, -10, 38, 5, 20);
    var helmet = CubeListBuilder.create()
        .texOffs(0, 69).addBox(-8.5F, -13, -7.5F, 17, 13, 15)
        .texOffs(91, 125).addBox(-14.5F, -17, -9, 29, 4, 18)
        .texOffs(174, 149).addBox(-1.5F, -9, -10.5F, 3, 7, 3);
    for (int side : new int[] {-1, 1}) {
      legs.texOffs(122, 39).addBox(side * 8 - 7, -7, -13, 14, 7, 21)
          .texOffs(193, 39).addBox(side * 8 - 5.5F, -22, -6, 11, 15, 13)
          .texOffs(186, 125).addBox(side * 8 - 6.5F, -10, -8, 13, 3, 16)
          .texOffs(140, 149).addBox(side * 8 - 2.5F, -20, -9, 5, 9, 3);
      helmet.texOffs(61, 149).addBox(side * 17 - 2.5F, -17, -6, 5, 3, 12);
      torso.texOffs(96, 149).addBox(side * 14 - 2.5F, -22, 4, 5, 8, 5)
          .texOffs(187, 149).addBox(side * 14 - 3.5F, -25, 3, 7, 3, 7)
          .texOffs(0, 149).addBox(side * 19 - 7, -9, 10, 14, 3, 16);
    }
    root.addOrReplaceChild("base", legs, PartPose.offset(0, 24, 0));
    var chest = root.addOrReplaceChild("chest", torso, PartPose.ZERO);
    chest.addOrReplaceChild("helm", helmet, PartPose.offset(0, -14, -3));
    for (int i = 0; i < 2; i++) {
      int side = i == 0 ? -1 : 1;
      chest.addOrReplaceChild("door" + i, CubeListBuilder.create()
          .texOffs(117, 149).addBox(-4.5F, -5, -2, 9, 10, 2)
          .texOffs(216, 149).addBox(-1.5F, -1.5F, -4, 3, 3, 2),
          PartPose.offset(4.5F * side, 0, -10));
      chest.addOrReplaceChild("bellows" + i, CubeListBuilder.create()
          .texOffs(69, 39).addBox(-6, 0, -7, 12, 15, 14)
          .texOffs(0, 149).addBox(-7, 15, -8, 14, 3, 16),
          PartPose.offset(side * 19, -6, 18));
      root.addOrReplaceChild("upper" + i, CubeListBuilder.create()
          .texOffs(150, 69).addBox(-4.5F, -4.5F, -18, 9, 9, 18), PartPose.ZERO);
      root.addOrReplaceChild("elbow" + i, CubeListBuilder.create()
          .texOffs(200, 98).addBox(-6, -6, -6, 12, 12, 12)
          .texOffs(216, 149).addBox(-1.5F, -1.5F, -8, 3, 3, 2), PartPose.ZERO);
      root.addOrReplaceChild("piston" + i, CubeListBuilder.create()
          .texOffs(178, 0).addBox(-5, -5, -20, 10, 10, 20), PartPose.ZERO);
      var mitt = CubeListBuilder.create()
          .texOffs(97, 0).addBox(-9, -8, -11, 18, 15, 22)
          .texOffs(0, 98).addBox(-9, 7, -11.5F, 18, 3, 23)
          .texOffs(65, 69).addBox(-9, -12, -12, 18, 4, 24);
      for (int digit = 0; digit < 3; digit++)
        mitt.texOffs(157, 149).addBox(-7 + digit * 5, -2, -15, 4, 7, 4);
      root.addOrReplaceChild("fist" + i, mitt, PartPose.ZERO);
    }
    return LayerDefinition.create(mesh, 256, 256);
  }

  @Override public void setupAnim(State state) {
    super.setupAnim(state);
    float t = state.time, p = state.progress;
    float wake = 1, lift = 0, slam = 0, open = 0, air = 0;
    switch (state.phase) {
      case DORMANT, DEFEATED -> wake = 0;
      case WAKE -> wake = ease(p);
      case BRACE -> {
        // The intake expands for two seconds. Hold high until the last six ticks.
        air = ease(t / 38) * (1 - ease((t - 44) / 6));
        slam = ease((t - 44) / 6);
        lift = ease(t / 32) * (1 - slam);
      }
      case SLAM -> {
        slam = 1;
        open = ease(p);
      }
      case EXPOSED -> {
        open = 1;
        slam = 1 - ease(t / 15);
      }
      case RESET -> open = 1 - ease(p);
    }
    if (state.vented) air *= .38F;
    float height = 34 + 6 * wake + lift - 4 * slam - 2 * open;
    float forward = 4 * (1 - wake) + 3 * open + 5 * slam;
    // Spent vaults stay bowed, with both hammers resting on the floor.
    boolean spent = state.phase == VaultSmith.Phase.DEFEATED;
    if (spent) {
      height -= 4;
      forward += 3;
    }
    position(chest, 0, height, forward);
    helm.xRot = .57F * (1 - wake) + .1F * wake + .18F * slam + .19F * open;
    if (spent) helm.xRot = 1.16F;
    float breathe = .03F * Mth.sin(state.ageInTicks * .15F) * wake;
    for (int i = 0; i < 2; i++) {
      int side = i == 0 ? -1 : 1;
      doors[i].x = side * (4.5F + 8.5F * open);
      bellows[i].yScale = .4F + .74F * air + breathe;
      bellows[i].xScale = 1 + .35F * air;
      bellows[i].x = side * (19 + 7 * air);

      float jointX = side * (23 + 7 * lift + 3 * open);
      float jointY = height - 6 + 17 * lift;
      float jointF = 2 + 9 * lift + 14 * slam;
      // Pull the two fists out to the sides before dropping them into the marked lane.
      float x = side * (24 + 3 * open - (14.5F + 3 * open) * slam);
      float y = 13 + 8 * wake + 34 * lift - 8.8F * slam - 6 * open * (1 - slam);
      float z = 11 + 9 * wake + 13 * lift + 22 * slam;
      if (spent) {
        x = side * 15;
        y = 10;
        z = 28;
      }
      position(elbow[i], jointX, jointY, jointF);
      position(fist[i], x, y, z);
      link(upper[i], side * 16, height + 11, forward + 4, jointX, jointY, jointF, 18);
      link(piston[i], jointX, jointY, jointF, x, y + 7, z - 5, 20);
    }
  }

  private static float ease(float t) {
    t = Math.clamp(t, 0F, 1F);
    return t * t * (3 - 2 * t);
  }

  private static void position(ModelPart part, float x, float height, float forward) {
    part.x = x;
    part.y = 24 - height;
    part.z = -forward;
  }

  // Telescoping pistons track rigid elbow pins and knuckles. Only the shaft length changes.
  private static void link(ModelPart part, float x, float h, float f,
      float endX, float endH, float endF, float length) {
    position(part, x, h, f);
    double horizontal = Math.hypot(endX - x, endF - f);
    part.yRot = (float) Math.atan2(x - endX, endF - f);
    part.xRot = (float) Math.atan2(h - endH, horizontal);
    part.zScale = (float) Math.hypot(horizontal, h - endH) / length;
  }
}
