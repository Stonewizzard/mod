package com.example.examplemod.client;

import com.example.examplemod.ExampleMod;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeDeformation;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Mth;

/** A fern-backed grazer. Pose lengths are in pixels from the center of its planted feet. */
public final class RootsnoutModel extends EntityModel<RootsnoutModel.State> {
  public static final ModelLayerLocation LAYER = new ModelLayerLocation(
      Identifier.fromNamespaceAndPath(ExampleMod.MODID, "rootsnout"), "main");

  public static final class State extends LivingEntityRenderState {
    float time, travel, weight;
    boolean raised;
  }

  private final ModelPart body, tail, tailTip, neck, head, trunk, wrist, fork;
  private final ModelPart[] fronds = new ModelPart[6];
  private final ModelPart[] ears = new ModelPart[2], lips = new ModelPart[2];
  private final ModelPart[] thigh = new ModelPart[4], shin = new ModelPart[4], foot = new ModelPart[4];

  public RootsnoutModel(ModelPart root) {
    super(root);
    body = root.getChild("body");
    tail = body.getChild("tail");
    tailTip = tail.getChild("tip");
    neck = root.getChild("neck");
    head = root.getChild("head");
    trunk = root.getChild("trunk");
    wrist = root.getChild("wrist");
    fork = root.getChild("fork");
    for (int i = 0; i < 6; i++) fronds[i] = body.getChild("frond" + i);
    for (int i = 0; i < 2; i++) {
      ears[i] = head.getChild("ear" + i);
      lips[i] = fork.getChild("lip" + i);
    }
    for (int i = 0; i < 4; i++) {
      thigh[i] = root.getChild("thigh" + i);
      shin[i] = root.getChild("shin" + i);
      foot[i] = root.getChild("foot" + i);
    }
  }

  public static LayerDefinition createBodyLayer() {
    var mesh = new MeshDefinition();
    var root = mesh.getRoot();
    var body = root.addOrReplaceChild("body", CubeListBuilder.create()
        .texOffs(0, 0).addBox(-6, -5, -9, 12, 11, 18)
        .texOffs(0, 30).addBox(-6, -6, -8, 12, 3, 16, new CubeDeformation(.2F)), PartPose.ZERO);
    for (int i = 0; i < 6; i++) {
      var leaf = CubeListBuilder.create().texOffs(64, 54).addBox(-.5F, -8, -.5F, 1, 8, 1)
          .texOffs(79, 54).addBox(-.5F, -10, -1, 1, 3, 2, new CubeDeformation(.04F));
      for (int tier = 0; tier < 2; tier++) {
        leaf.texOffs(69, 54).addBox(-.5F, -4 - tier * 3, -3.5F, 1, 2, 3)
            .texOffs(69, 54).addBox(-.5F, -4 - tier * 3, .5F, 1, 2, 3);
      }
      body.addOrReplaceChild("frond" + i, leaf,
          PartPose.offset(i % 2 == 0 ? -2 : 2, -5, -5 + (i / 2) * 5));
    }
    var tail = body.addOrReplaceChild("tail", CubeListBuilder.create()
        .texOffs(62, 38).addBox(-3, -3, 0, 6, 6, 7), PartPose.offset(0, -1, 7));
    tail.addOrReplaceChild("tip", CubeListBuilder.create()
        .texOffs(90, 38).addBox(-2, -2, -.25F, 4, 4, 5)
        .texOffs(110, 38).addBox(-1.5F, -1.5F, 4.75F, 3, 3, 4), PartPose.offset(0, 0, 7));
    root.addOrReplaceChild("neck", CubeListBuilder.create()
        .texOffs(62, 0).addBox(-3.5F, -3.5F, -7, 7, 7, 7), PartPose.ZERO);
    var head = root.addOrReplaceChild("head", CubeListBuilder.create()
        .texOffs(0, 50).addBox(-5, -4, -4, 10, 8, 8), PartPose.ZERO);
    root.addOrReplaceChild("trunk", CubeListBuilder.create()
        .texOffs(62, 16).addBox(-2.5F, -2.5F, -6, 5, 5, 6), PartPose.ZERO);
    root.addOrReplaceChild("wrist", CubeListBuilder.create()
        .texOffs(86, 16).addBox(-2, -2, -6, 4, 4, 6), PartPose.ZERO);
    var fork = root.addOrReplaceChild("fork", CubeListBuilder.create(), PartPose.ZERO);
    for (int i = 0; i < 2; i++) {
      int side = i == 0 ? -1 : 1;
      head.addOrReplaceChild("ear" + i, CubeListBuilder.create()
          .texOffs(38, 50).addBox(-.5F, -4, -1.5F, 1, 5, 3),
          PartPose.offset(side * 4.8F, -2, 1.5F));
      fork.addOrReplaceChild("lip" + i, CubeListBuilder.create()
          .texOffs(62, 29).addBox(-1.5F, i == 0 ? -2 : 0, -3.5F, 3, 2, 4,
              new CubeDeformation(-.08F))
          .texOffs(78, 29).addBox(-1, i == 0 ? -1 : 0, -5.2F, 2, 1, 2,
              new CubeDeformation(-.2F)), PartPose.ZERO);
    }
    for (int i = 0; i < 4; i++) {
      root.addOrReplaceChild("thigh" + i, CubeListBuilder.create()
          .texOffs(0, 68).addBox(-2.5F, -.5F, -2.5F, 5, 9, 5), PartPose.ZERO);
      root.addOrReplaceChild("shin" + i, CubeListBuilder.create()
          .texOffs(22, 68).addBox(-1.5F, -.5F, -1.5F, 3, 7, 3), PartPose.ZERO);
      var toes = CubeListBuilder.create().texOffs(36, 68).addBox(-2.5F, -2, -2, 5, 2, 4);
      for (int j = -1; j <= 1; j++)
        toes.texOffs(56, 68).addBox(j * 1.75F - .5F, -1, j == 0 ? -4 : -3.5F, 1, 1, j == 0 ? 2 : 1.5F);
      root.addOrReplaceChild("foot" + i, toes, PartPose.ZERO);
    }
    return LayerDefinition.create(mesh, 128, 128);
  }

  @Override
  public void setupAnim(State s) {
    super.setupAnim(s);
    float t = s.time;
    float brace = ease(t / 16) * (1 - ease((t - 50) / 10));
    float reach = ease((t - 16) / 12) * (1 - ease((t - 40) / 8));
    float strain = ease((t - 28) / 11) * (1 - ease((t - 40) / 5));
    float recoil = ease((t - 40) / 6) * (1 - ease((t - 48) / 12));
    float shake = strain * Mth.sin(t * 1.6F);
    float breath = Mth.sin(s.ageInTicks * .09F);
    float speed = t == 0 ? s.weight : 0;
    float cycle = s.travel / 1.25F;
    float gait = cycle * 2 * Mth.PI;
    float weight = .24F * breath + .55F * speed * Mth.sin(gait * 2);
    float forward = 1.25F * reach - strain * 2 - 2.3F * recoil;
    float high = 20 + weight - 2.4F * brace + 1.8F * recoil + .18F * shake;
    position(body, forward, high);
    body.xRot = .13F * brace - .20F * recoil + .036F * speed * Mth.sin(2 * gait);
    body.zRot = .055F * speed * Mth.cos(gait);
    tail.xRot = .20F + .1F * breath + .32F * strain;
    tail.yRot = .14F * Mth.sin(s.ageInTicks * .15F) + speed * .1F * Mth.sin(gait);
    tailTip.xRot = -.26F + .23F * Mth.sin(s.ageInTicks * .15F - 1);
    tailTip.yRot = tail.yRot * .75F;
    for (int i = 0; i < 6; i++) {
      int pair = i / 2;
      var frond = fronds[i];
      frond.xRot = -.26F - .23F * pair - .38F * brace + .28F * recoil
          + .1F * Mth.sin(s.ageInTicks * .16F - pair * .6F);
      frond.zRot = (i % 2 == 0 ? -1 : 1) * (.4F + .09F * pair + .06F * shake);
      frond.yScale = .95F - pair * .11F;
    }
    for (int i = 0; i < 4; i++) {
      boolean front = i < 2;
      int side = i % 2 == 0 ? -1 : 1;
      // A stride covers 20 model pixels. Keep the sole fixed in world space for 60%
      // of it, then pick up the toes and swing forward. The hind pair follows a beat later.
      float phase = cycle + (i == 0 || i == 3 ? 0 : .5F) + (front ? 0 : .12F);
      phase -= (float) Math.floor(phase);
      float swing = Math.max(0, (phase - .6F) / .4F);
      float hip = front ? 5.2F : -5.2F;
      float footF = hip + speed * (6 - 20 * phase + 20 * ease(swing))
          + (front ? .65F : -.9F) * brace;
      float lift = speed * 3.7F * Mth.sin(Mth.PI * swing);
      foot[i].xRot = -.26F * speed * Mth.sin(2 * Mth.PI * swing);
      float step = ease((t - 40 - i) / 4) * (1 - ease((t - 51 - i) / 6));
      footF -= 1.4F * step;
      lift += step * (1 - step) * 4;
      float knee = hip - 1.25F + (front ? .7F : -.45F) * lift + (front ? -2 : 2) * brace + .24F * (footF - hip);
      float x = side * (front ? 4.55F : 4);
      thigh[i].x = shin[i].x = foot[i].x = x;
      leg(thigh[i], hip + forward, high - .5F, knee, 8.3F + lift, 8);
      leg(shin[i], knee, 8.3F + lift, footF, 2 + lift, 6);
      position(foot[i], footF, lift);
      foot[i].yRot = -side * (front ? .24F + .12F * brace : .09F);
    }

    // The neck bears the height difference. A second elbow uncoils from between the knees.
    float idle = 1 - brace;
    float target = s.raised ? 26 : 10;
    float skullF = 11 + forward + reach;
    float skullH = (22 + weight) * idle + (s.raised ? 28 : 17) * brace + 2 * recoil;
    position(head, skullF, skullH);
    head.yRot = idle * Math.clamp(s.yRot * Mth.DEG_TO_RAD, -.22F, .22F);
    head.xRot = .08F + idle * Math.clamp(s.xRot * Mth.DEG_TO_RAD, -.1F, .1F)
        + brace * (s.raised ? -.15F : .24F);
    for (int i = 0; i < 2; i++)
      ears[i].zRot = (i == 0 ? -1 : 1) * (.7F + strain * .65F + .18F * breath);
    link(neck, forward + 4, high, skullF - 1, skullH, 7);

    float palmF = 13 + 3 * brace + 4 * reach - 2 * recoil;
    float palmH = (10 + breath) * idle + target * brace + 1.3F * recoil * ease((t - 43) / 3);
    float bendF = 16.7F + .7F * reach - 1.5F * recoil + .14F * shake;
    float bendH = 14.6F * idle + (s.raised ? 22.6F : 11.8F) * brace + .7F * reach;
    link(trunk, skullF + 2, skullH - 1, bendF, bendH, 6);
    link(wrist, bendF, bendH, palmF, palmH, 6);

    // Grip only after the two narrow lips have closed. Between ticks 28 and 40 their
    // front faces sit at exactly 25px forward and 10px (or 26px) high. The broad jaw ends
    // at 23.42px, outside the crust. Only the narrow tips enter the brushed 2x2 recess.
    position(fork, palmF, palmH);
    fork.xRot = idle * (2.25F + .15F * breath);
    float open = .14F * idle + .36F * ease((t - 12) / 7) * (1 - ease((t - 19) / 5));
    lips[0].xRot = -open;
    lips[1].xRot = open;
  }

  private static float ease(float t) {
    t = Math.clamp(t, 0F, 1F);
    return t * t * (3 - 2 * t);
  }

  private static void position(ModelPart part, float forward, float height) {
    part.y = 24 - height;
    part.z = -forward;
  }

  private static void link(ModelPart part, float f, float h, float endF, float endH, float length) {
    position(part, f, h);
    part.xRot = (float) Math.atan2(h - endH, endF - f);
    part.zScale = (float) Math.hypot(endF - f, endH - h) / length;
  }

  private static void leg(ModelPart part, float f, float h, float endF, float endH, float length) {
    position(part, f, h);
    part.xRot = (float) Math.atan2(f - endF, h - endH);
    part.yScale = (float) Math.hypot(endF - f, endH - h) / length;
  }
}
