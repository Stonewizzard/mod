package com.example.examplemod;

import java.util.List;
import java.util.function.Consumer;

/** Shared Still geometry. Coordinates are in sixteenths from the rune, measured from the
 * front looking in. The client transforms the moving groups. The server reserves their sweep. */
public final class IronPressModel {
  private IronPressModel() {}

  public enum Part { FIXED, PULL, HOOD, RATCHET }
  public record Layer(Part part, String texture, Consumer<WorkshopGeometry> draw) {}

  public static final List<Layer> LAYERS = List.of(
      new Layer(Part.FIXED, "mossy_stone_bricks", g -> {
        g.box(0xb4c1ad, -29, 0, -22, 29, 9, 24);
        g.box(0xb4c1ad, 42, 0, -15, 84, 6, 21);
      }),
      new Layer(Part.FIXED, "stripped_dark_oak_log", g -> {
        g.box(0xe3cec3, -30, 9, -22, 30, 12, 24);
        g.box(0xe3cec3, -24.5F, 21, -1, -15.5F, 82, 9);
        g.beam(0xe3cec3, -20, 57, 5, -8, 78, 5, 6);
        g.box(0xe3cec3, 15.5F, 21, -1, 24.5F, 82, 9);
        g.beam(0xe3cec3, 20, 57, 5, 8, 78, 5, 6);
        g.box(0xe3cec3, -30, 76, -3.5F, 30, 84, 11.5F);
        g.beam(0xe3cec3, -19, 72, -3, -29, 72, -10, 4);
        g.box(0xe3cec3, -29, 57, -11, -27, 72, -9);
        g.box(0xe3cec3, -31.5F, 47, -13.5F, -30.5F, 54, -12.5F);
        g.box(0xe3cec3, -31.5F, 47, -7.5F, -30.5F, 54, -6.5F);
        g.box(0xe3cec3, -25.5F, 47, -13.5F, -24.5F, 54, -12.5F);
        g.box(0xe3cec3, -25.5F, 47, -7.5F, -24.5F, 54, -6.5F);
        g.box(0xe3cec3, -11.5F, 28, -9.5F, 11.5F, 33, 9.5F);
        g.box(0xe3cec3, -11.5F, 72, -3, 11.5F, 76, 9);
        g.box(0xe3cec3, -2.5F, 64, 0, 72.5F, 71, 8);
        g.box(0xe3cec3, 39, 25, 0.5F, 47, 69, 11.5F);
        g.beam(0xe3cec3, 43, 35, 10, 43, 17, 18, 5);
        g.box(0xe3cec3, 79, 25, 0.5F, 87, 69, 11.5F);
        g.beam(0xe3cec3, 83, 35, 10, 83, 17, 18, 5);
        g.box(0xe3cec3, 36.5F, 66, 0, 89.5F, 75, 12);
        g.wheel(0xe3cec3, 51, 65, -13, -11, 2);
        g.wheel(0xe3cec3, 75, 65, -13, -11, 2);
      }),
      new Layer(Part.FIXED, "polished_blackstone", g -> {
        g.box(0xb2aba7, -9.5F, 12, -9.5F, 9.5F, 12.6F, 9.5F);
        g.box(0xb2aba7, -25, 23, -1.5F, -15, 26, 9.5F);
        g.box(0xb2aba7, 15, 23, -1.5F, 25, 26, 9.5F);
        g.box(0xb2aba7, -23, 76, -4.5F, -17, 87, 12.5F);
        g.box(0xb2aba7, 17, 76, -4.5F, 23, 87, 12.5F);
        g.box(0xb2aba7, -32.5F, 45, -14.5F, -23.5F, 47, -5.5F);
        g.box(0xb2aba7, -32, 54, -14, -24, 56, -6);
        g.box(0xb2aba7, -9, 31, 4.5F, 9, 70, 7.5F);
        g.box(0xb2aba7, 6, 34, -11, 10, 38, -9);
        g.box(0xb2aba7, 6, 57, -11, 10, 61, -9);
        g.box(0xb2aba7, 44.5F, 10, -13.5F, 81.5F, 19, 15.5F);
        g.box(0xb2aba7, 53, 10, -17, 55, 18, -15);
        g.box(0xb2aba7, 59, 10, -17, 61, 18, -15);
        g.box(0xb2aba7, 65, 10, -17, 67, 18, -15);
        g.box(0xb2aba7, 71, 10, -17, 73, 18, -15);
        g.box(0xb2aba7, 47.5F, 22, -12, 78.5F, 24, 12);
        g.box(0xb2aba7, 57, 69, -5.5F, 69, 71, 5.5F);
        g.box(0xb2aba7, 38, 26, -1, 48, 32, 13);
        g.box(0xb2aba7, 38, 60, -1, 48, 65, 13);
        g.box(0xb2aba7, 78, 26, -1, 88, 32, 13);
        g.box(0xb2aba7, 78, 60, -1, 88, 65, 13);
        g.box(0xb2aba7, 40.5F, 65, -3, 45.5F, 77, 13);
        g.box(0xb2aba7, 80.5F, 65, -3, 85.5F, 77, 13);
        g.wheel(0xb2aba7, -20, 26, -8, -2, 6);
        g.wheel(0xb2aba7, 51, 65, -11, -5, 5);
        g.box(0xb2aba7, 50.25F, 34, -8.5F, 51.75F, 38, -5.5F);
        g.box(0xb2aba7, 49.5F, 38, -7.75F, 52.5F, 42, -6.25F);
        g.box(0xb2aba7, 50.25F, 42, -8.5F, 51.75F, 46, -5.5F);
        g.box(0xb2aba7, 49.5F, 46, -7.75F, 52.5F, 50, -6.25F);
        g.box(0xb2aba7, 50.25F, 50, -8.5F, 51.75F, 54, -5.5F);
        g.box(0xb2aba7, 49.5F, 54, -7.75F, 52.5F, 58, -6.25F);
        g.box(0xb2aba7, 50.25F, 58, -8.5F, 51.75F, 62, -5.5F);
        g.box(0xb2aba7, 49.5F, 62, -7.75F, 52.5F, 66, -6.25F);
        g.wheel(0xb2aba7, 75, 65, -11, -5, 5);
        g.box(0xb2aba7, 74.25F, 34, -8.5F, 75.75F, 38, -5.5F);
        g.box(0xb2aba7, 73.5F, 38, -7.75F, 76.5F, 42, -6.25F);
        g.box(0xb2aba7, 74.25F, 42, -8.5F, 75.75F, 46, -5.5F);
        g.box(0xb2aba7, 73.5F, 46, -7.75F, 76.5F, 50, -6.25F);
        g.box(0xb2aba7, 74.25F, 50, -8.5F, 75.75F, 54, -5.5F);
        g.box(0xb2aba7, 73.5F, 54, -7.75F, 76.5F, 58, -6.25F);
        g.box(0xb2aba7, 74.25F, 58, -8.5F, 75.75F, 62, -5.5F);
        g.box(0xb2aba7, 73.5F, 62, -7.75F, 76.5F, 66, -6.25F);
        g.box(0xb2aba7, 82, 48, -11.5F, 88, 54, 7.5F);
      }),
      new Layer(Part.FIXED, "polished_deepslate", g -> {
        g.box(0xf3eee3, -27, 12, -4.5F, -13, 21, 12.5F);
        g.box(0xf3eee3, 13, 12, -4.5F, 27, 21, 12.5F);
        g.box(0xf3eee3, 41.5F, 5, -16.5F, 84.5F, 10, 18.5F);
        g.box(0xf3eee3, 38, 6, -6.5F, 48, 25, 16.5F);
        g.box(0xf3eee3, 78, 6, -6.5F, 88, 25, 16.5F);
      }),
      new Layer(Part.FIXED, "copper_block", g -> {
        g.box(0xffe1bf, -25.5F, 20, -2, -14.5F, 24, 10);
        g.box(0xffe1bf, -25.5F, 69, -2, -14.5F, 73, 10);
        g.box(0xffe1bf, 14.5F, 20, -2, 25.5F, 24, 10);
        g.box(0xffe1bf, 14.5F, 69, -2, 25.5F, 73, 10);
        g.box(0xffe1bf, -30, 56, -12, -26, 58, -8);
        g.box(0xffe1bf, -10.5F, 35, -9, -7.5F, 38, -5);
        g.box(0xffe1bf, -10.5F, 62, -9, -7.5F, 65, -5);
        g.box(0xffe1bf, 7.5F, 35, -9, 10.5F, 38, -5);
        g.box(0xffe1bf, 7.5F, 62, -9, 10.5F, 65, -5);
        g.box(0xffe1bf, -12, 34, -9.5F, 12, 36, 9.5F);
        g.box(0xffe1bf, -12, 57, -9.5F, 12, 59, 9.5F);
        g.box(0xffe1bf, -8, 27, -7, 8, 29, 7);
        g.box(0xffe1bf, -11.5F, 67, -9, 11.5F, 70, 9);
        g.box(0xffe1bf, -1, 74, -5, 65, 76, 5);
        g.box(0xffe1bf, 46, 20.5F, -13.5F, 80, 22, 13.5F);
        g.box(0xffe1bf, 55, 64, -7, 71, 69, 7);
        g.box(0xffe1bf, 41, 28, -2, 45, 31, 0);
        g.box(0xffe1bf, 81, 28, -2, 85, 31, 0);
        g.wheel(0xffe1bf, -20, 26, -9, -7, 5);
        g.wheel(0xffe1bf, 51, 65, -12, -10, 4);
        g.wheel(0xffe1bf, 75, 65, -12, -10, 4);
      }),
      new Layer(Part.FIXED, "spruce_planks", g -> {
        g.beam(0xffdbad, -20, 44, 6, -20, 12, 19, 5);
        g.beam(0xffdbad, 20, 44, 6, 20, 12, 19, 5);
        g.box(0xffdbad, -30.5F, 84, -3.5F, 30.5F, 87, 11.5F);
        g.box(0xffdbad, -29.5F, 57, -11.5F, -26.5F, 59, -8.5F);
        g.box(0xffdbad, -29.5F, 62, -11.5F, -26.5F, 64, -8.5F);
        g.box(0xffdbad, -29.5F, 67, -11.5F, -26.5F, 69, -8.5F);
        g.box(0xffdbad, -12, 36, -9.5F, 12, 38, 9.5F);
        g.box(0xffdbad, -12, 59, -9.5F, 12, 61, 9.5F);
        g.beam(0xffdbad, 20, 43, 3, 44, 66, 4, 5);
        g.box(0xffdbad, 37, 75, -0.5F, 89, 77, 12.5F);
      }),
      new Layer(Part.FIXED, "gold_block", g -> {
        g.box(0xe7ab66, -21.5F, 79, -6, -18.5F, 82, -4);
        g.box(0xe7ab66, 18.5F, 79, -6, 21.5F, 82, -4);
        g.box(0xe7ab66, 7, 35, -11.5F, 9, 37, -10.5F);
        g.box(0xe7ab66, 7, 58, -11.5F, 9, 60, -10.5F);
        g.box(0xe7ab66, -4, 25, -4, 4, 28, 4);
        g.box(0xe7ab66, -5, 15.5F, -4, 5, 16.5F, 0);
        g.box(0xe7ab66, 10.5F, 68, -5.5F, 13.5F, 77, 5.5F);
        g.box(0xe7ab66, 37.5F, 68, -5.5F, 40.5F, 77, 5.5F);
        g.box(0xe7ab66, 55.5F, 68, -5.5F, 58.5F, 77, 5.5F);
        g.box(0xe7ab66, 41.5F, 68, -5, 44.5F, 71, -3);
        g.box(0xe7ab66, 81.5F, 68, -5, 84.5F, 71, -3);
        g.box(0xe7ab66, 50, 64, -15, 52, 66, -13);
        g.box(0xe7ab66, 74, 64, -15, 76, 66, -13);
      }),
      new Layer(Part.FIXED, "metal", g -> {
        g.glow(0xff9628, -31, 47, -13, -25, 54, -7);
        g.glow(0xffed85, -31.2F, 48, -13.2F, -24.8F, 52, -6.8F);
        g.glow(0xff570b, 52.5F, 11, -15, 73.5F, 17, -13);
        g.glow(0xffac17, 54, 12, -15.5F, 72, 15, -14.5F);
        g.glow(0xb24019, 51, 24, -8.5F, 75, 24.3F, 8.5F);
        g.glow(0x98cfba, 58.5F, 45, -4.5F, 59.5F, 66, -3.5F);
        g.glow(0x98cfba, 66.5F, 45, -4.5F, 67.5F, 66, -3.5F);
      }),
      new Layer(Part.FIXED, "dark_prismarine", g -> {
        g.box(0xe0fcff, -10, 31, -7, -8, 68, 7);
        g.box(0xe0fcff, 8, 31, -7, 10, 68, 7);
        g.box(0xe0fcff, -10.5F, 70, -7.5F, 10.5F, 72, 7.5F);
        g.box(0xe0fcff, -8, 15, -7.5F, 8, 16, 7.5F);
        g.box(0xe0fcff, 58, 44, 3, 68, 69, 7);
      }),
      new Layer(Part.FIXED, "weathered_copper", g -> {
        g.box(0xf3fbff, -10, 31, -8, -8, 68, -6);
        g.box(0xf3fbff, 8, 31, -8, 10, 68, -6);
        g.box(0xf3fbff, 57, 44, -4, 59, 68, 4);
        g.box(0xf3fbff, 67, 44, -4, 69, 68, 4);
      }),
      new Layer(Part.FIXED, "sandstone_top", g -> {
        g.box(0xffffef, -9, 37, -8.5F, -5, 38, -7.5F);
        g.box(0xffffef, -8, 41, -8.5F, -6, 42, -7.5F);
        g.box(0xffffef, -9, 45, -8.5F, -5, 46, -7.5F);
        g.box(0xffffef, -8, 49, -8.5F, -6, 50, -7.5F);
        g.box(0xffffef, -9, 53, -8.5F, -5, 54, -7.5F);
        g.box(0xffffef, -8, 57, -8.5F, -6, 58, -7.5F);
        g.box(0xffffef, -9, 61, -8.5F, -5, 62, -7.5F);
      }),
      new Layer(Part.PULL, "polished_blackstone", g -> {
        g.box(0xb2aba7, 16.5F, 45, -11.5F, 23.5F, 51, -6.5F);
      }),
      new Layer(Part.PULL, "copper_block", g -> {
        g.box(0xffe1bf, 18, 46, -13.5F, 22, 50, -10.5F);
      }),
      new Layer(Part.PULL, "stripped_dark_oak_log", g -> {
        g.box(0xe3cec3, 19, 31, -13, 21, 45, -11);
      }),
      new Layer(Part.PULL, "spruce_planks", g -> {
        g.box(0xffdbad, 18.5F, 31, -13.5F, 21.5F, 33, -10.5F);
        g.box(0xffdbad, 18.5F, 36, -13.5F, 21.5F, 38, -10.5F);
        g.box(0xffdbad, 18.5F, 41, -13.5F, 21.5F, 43, -10.5F);
      }),
      new Layer(Part.PULL, "gold_block", g -> {
        g.box(0xe7ab66, 16, 26, -13.5F, 24, 28, -10.5F);
        g.beam(0xe7ab66, 17, 27, -12, 20, 32, -12, 2);
        g.beam(0xe7ab66, 23, 27, -12, 20, 32, -12, 2);
      }),
      new Layer(Part.FIXED, "oxidized_copper", g -> {
        g.box(0xf4f8f5, -0.5F, 69, -4.5F, 64.5F, 71, 4.5F);
      }),
      new Layer(Part.FIXED, "polished_tuff", g -> {
        g.box(0xebe1ce, 42.5F, 10, -16, 51.5F, 19, 16);
        g.box(0xebe1ce, 74.5F, 10, -16, 83.5F, 19, 16);
        g.box(0xebe1ce, 50.5F, 35, -8.5F, 51.5F, 37, -7.5F);
        g.box(0xebe1ce, 50.5F, 39, -8.5F, 51.5F, 41, -7.5F);
        g.box(0xebe1ce, 50.5F, 43, -8.5F, 51.5F, 45, -7.5F);
        g.box(0xebe1ce, 50.5F, 47, -8.5F, 51.5F, 49, -7.5F);
        g.box(0xebe1ce, 50.5F, 51, -8.5F, 51.5F, 53, -7.5F);
        g.box(0xebe1ce, 50.5F, 55, -8.5F, 51.5F, 57, -7.5F);
        g.box(0xebe1ce, 50.5F, 59, -8.5F, 51.5F, 61, -7.5F);
        g.box(0xebe1ce, 50.5F, 63, -8.5F, 51.5F, 65, -7.5F);
        g.box(0xebe1ce, 74.5F, 35, -8.5F, 75.5F, 37, -7.5F);
        g.box(0xebe1ce, 74.5F, 39, -8.5F, 75.5F, 41, -7.5F);
        g.box(0xebe1ce, 74.5F, 43, -8.5F, 75.5F, 45, -7.5F);
        g.box(0xebe1ce, 74.5F, 47, -8.5F, 75.5F, 49, -7.5F);
        g.box(0xebe1ce, 74.5F, 51, -8.5F, 75.5F, 53, -7.5F);
        g.box(0xebe1ce, 74.5F, 55, -8.5F, 75.5F, 57, -7.5F);
        g.box(0xebe1ce, 74.5F, 59, -8.5F, 75.5F, 61, -7.5F);
        g.box(0xebe1ce, 74.5F, 63, -8.5F, 75.5F, 65, -7.5F);
      }),
      new Layer(Part.FIXED, "chiseled_tuff_bricks", g -> {
        g.box(0xffffff, 42.5F, 10, -17.5F, 51.5F, 19, -14.5F);
        g.box(0xffffff, 74.5F, 10, -17.5F, 83.5F, 19, -14.5F);
      }),
      new Layer(Part.FIXED, "deepslate_bricks", g -> {
        g.box(0xd9cdcb, 42.5F, 17, -16.5F, 83.5F, 21, 16.5F);
      }),
      new Layer(Part.RATCHET, "stripped_dark_oak_log", g -> {
        g.beam(0xe3cec3, 95, 51, -13, 92.071F, 58.071F, -13, 4);
        g.beam(0xe3cec3, 92.071F, 58.071F, -13, 85, 61, -13, 4);
        g.beam(0xe3cec3, 85, 61, -13, 77.929F, 58.071F, -13, 4);
        g.beam(0xe3cec3, 77.929F, 58.071F, -13, 75, 51, -13, 4);
        g.beam(0xe3cec3, 75, 51, -13, 77.929F, 43.929F, -13, 4);
        g.beam(0xe3cec3, 77.929F, 43.929F, -13, 85, 41, -13, 4);
        g.beam(0xe3cec3, 85, 41, -13, 92.071F, 43.929F, -13, 4);
        g.beam(0xe3cec3, 92.071F, 43.929F, -13, 95, 51, -13, 4);
        g.wheel(0xe3cec3, 85, 51, -19, -17, 2);
      }),
      new Layer(Part.RATCHET, "copper_block", g -> {
        g.beam(0xffe1bf, 85, 51, -13, 95, 51, -13, 3);
        g.beam(0xffe1bf, 85, 51, -13, 85, 61, -13, 3);
        g.beam(0xffe1bf, 85, 51, -13, 75, 51, -13, 3);
        g.beam(0xffe1bf, 85, 51, -13, 85, 41, -13, 3);
        g.wheel(0xffe1bf, 85, 51, -18, -16, 4);
      }),
      new Layer(Part.RATCHET, "polished_blackstone", g -> {
        g.wheel(0xb2aba7, 85, 51, -17, -11, 5);
      }),
      new Layer(Part.RATCHET, "gold_block", g -> {
        g.box(0xe7ab66, 84, 50, -21, 86, 52, -19);
        g.box(0xe7ab66, 93.5F, 49, -18.5F, 96.5F, 53, -13.5F);
      }),
      new Layer(Part.HOOD, "polished_blackstone", g -> {
        g.box(0xb2aba7, 50, 43, -13.5F, 76, 47, 13.5F);
        g.box(0xb2aba7, 46, 43, -9.5F, 50, 47, 9.5F);
        g.box(0xb2aba7, 76, 43, -9.5F, 80, 47, 9.5F);
        g.box(0xb2aba7, 55.5F, 56, -9, 70.5F, 61, 9);
        g.box(0xb2aba7, 51.5F, 56, -5, 55.5F, 61, 5);
        g.box(0xb2aba7, 70.5F, 56, -5, 74.5F, 61, 5);
        g.box(0xb2aba7, 57.5F, 63, -5.5F, 68.5F, 68, 5.5F);
        g.box(0xb2aba7, 49, 54, -8.5F, 53, 60, 0.5F);
        g.box(0xb2aba7, 73, 54, -8.5F, 77, 60, 0.5F);
      }),
      new Layer(Part.HOOD, "polished_deepslate", g -> {
        g.box(0xf3eee3, 53, 47, -11, 73, 56, 11);
        g.box(0xf3eee3, 49, 47, -7, 53, 56, 7);
        g.box(0xf3eee3, 73, 47, -7, 77, 56, 7);
      }),
      new Layer(Part.HOOD, "copper_block", g -> {
        g.box(0xffe1bf, 56.5F, 61, -6.5F, 69.5F, 64, 6.5F);
        g.box(0xffe1bf, 53.5F, 45, -12.5F, 56.5F, 57, -9.5F);
        g.beam(0xffe1bf, 55, 56, -11, 59, 61, -8, 3);
        g.box(0xffe1bf, 69.5F, 45, -12.5F, 72.5F, 57, -9.5F);
        g.beam(0xffe1bf, 71, 56, -11, 67, 61, -8, 3);
        g.box(0xffe1bf, 50, 43, -14.5F, 76, 45, -11.5F);
      }),
      new Layer(Part.HOOD, "gold_block", g -> {
        g.box(0xe7ab66, 54, 47, -14, 56, 49, -12);
        g.box(0xe7ab66, 70, 47, -14, 72, 49, -12);
        g.box(0xe7ab66, 61, 49, -13, 65, 53, -11);
      }));

  static void bounds(WorkshopGeometry g) {
    for (Layer layer : LAYERS) {
      if (layer.part == Part.FIXED)
        layer.draw.accept(g);
    }
    g.box(0, 46, 24, -15, 80, 68, 14);
    g.box(0, 72, 38, -19, 99, 64, -10);
    g.box(0, 16, 21, -14, 24, 51, -6);
  }
}
