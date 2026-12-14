package com.example.examplemod;

import java.util.List;
import java.util.function.Consumer;

/** Shared casting geometry. Coordinates are in sixteenths from the rune, measured from the
 * front looking in. The client transforms the moving groups. The server reserves their sweep. */
public final class GuardianFoundryModel {
  public static final float SCALE = .8F;

  private GuardianFoundryModel() {}

  public enum Part { FIXED, WATER, LAVA, WINCH, TRAY, TROLLEY, LEFT, RIGHT, HOIST, BUCKET }
  public record Layer(Part part, String texture, Consumer<WorkshopGeometry> draw) {}

  public static final List<Layer> LAYERS = List.of(
      new Layer(Part.FIXED, "polished_blackstone", g -> {
        g.box(0xb2aba7, -92.5F, 0.2F, 5.5F, -13.5F, 5.2F, 60.5F);
        g.box(0xb2aba7, -75, 53, 18.5F, -57, 65, 25.5F);
        g.box(0xb2aba7, -49, 53, 18.5F, -31, 65, 25.5F);
        g.box(0xb2aba7, -66.5F, 35, 19.5F, -39.5F, 46, 24.5F);
        g.box(0xb2aba7, -64.5F, 36, 16, -41.5F, 45, 20);
        g.box(0xb2aba7, -60.5F, 67, 17, -45.5F, 80, 23);
        g.box(0xb2aba7, 76.5F, 37, -14.5F, 83.5F, 43, -9.5F);
        g.box(0xb2aba7, -28.5F, 2.1F, -11.5F, 36.5F, 4.1F, -8.5F);
        g.box(0xb2aba7, -28.5F, 2.1F, 10.5F, 36.5F, 4.1F, 13.5F);
        g.box(0xb2aba7, 33, 8, -17, 75, 11, 19);
        g.box(0xb2aba7, 43.5F, 6, -20.5F, 64.5F, 17, -19.5F);
        g.wheel(0xb2aba7, 80, 67, -12, -6, 6);
        g.box(0xb2aba7, -87, 22, -2.5F, -75, 23, 8.5F);
        g.box(0xb2aba7, -84.5F, 52, -2.5F, -77.5F, 58, 2.5F);
      }),
      new Layer(Part.FIXED, "deepslate_bricks", g -> {
        g.box(0xd9cdcb, -81.5F, 0, 23.5F, -24.5F, 67, 58.5F);
        g.box(0xd9cdcb, -83, 70, 23, -73, 84, 37);
        g.box(0xd9cdcb, -33, 70, 23, -23, 78, 37);
        g.box(0xd9cdcb, 65, 0, -13, 95, 6, 17);
        g.box(0xd9cdcb, 69, 11, -9, 91, 45, 13);
        g.box(0xd9cdcb, 69.5F, 45, -7, 84.5F, 50, 11);
        g.box(0xd9cdcb, 31, 0, -19, 77, 5, 21);
        g.box(0xd9cdcb, 32.5F, 5, -20, 41.5F, 20, -12);
        g.box(0xd9cdcb, 66.5F, 5, -20, 75.5F, 20, -12);
        g.box(0xd9cdcb, 73, 53, -9, 87, 77, -3);
      }),
      new Layer(Part.FIXED, "cracked_deepslate_bricks", g -> {
        g.box(0xf5eee2, -76, 67, 24, -30, 80, 56);
        g.box(0xf5eee2, -88.5F, 0, 19.5F, -73.5F, 48, 52.5F);
        g.box(0xf5eee2, -32.5F, 0, 19.5F, -17.5F, 48, 52.5F);
        g.box(0xf5eee2, 37.5F, 0, 24, 82.5F, 23, 40);
        g.box(0xf5eee2, 38, 23, 24.5F, 49, 38, 39.5F);
        g.box(0xf5eee2, 48, 23, 24.5F, 59, 33, 39.5F);
        g.box(0xf5eee2, 58, 23, 24.5F, 69, 28, 39.5F);
      }),
      new Layer(Part.FIXED, "polished_deepslate", g -> {
        g.box(0xf3eee3, -78, 80, 29, -44, 86, 55);
        g.box(0xf3eee3, -88.5F, 44, 17, -75.5F, 69, 43);
        g.box(0xf3eee3, -68.5F, 59, 13, -55.5F, 64, 21);
        g.box(0xf3eee3, -77.5F, 37, 17.5F, -68.5F, 52, 26.5F);
        g.box(0xf3eee3, -30.5F, 44, 17, -17.5F, 69, 43);
        g.box(0xf3eee3, -50.5F, 59, 13, -37.5F, 64, 21);
        g.box(0xf3eee3, -37.5F, 37, 17.5F, -28.5F, 52, 26.5F);
        g.box(0xf3eee3, -61, 46, 9.5F, -45, 52, 20.5F);
        g.box(0xf3eee3, -68, 32, 15, -38, 36, 25);
        g.box(0xf3eee3, -92.5F, 0, 6.5F, -77.5F, 14, 21.5F);
        g.box(0xf3eee3, -28.5F, 0, 6.5F, -13.5F, 14, 21.5F);
        g.box(0xf3eee3, 67, 6, -11, 93, 11, 15);
        g.box(0xf3eee3, 69.5F, 17, -10, 72.5F, 43, -8);
        g.box(0xf3eee3, 87.5F, 17, -10, 90.5F, 43, -8);
        g.box(0xf3eee3, 69.5F, 50, -5.5F, 80.5F, 53, 9.5F);
        g.box(0xf3eee3, 69, 43, -10.5F, 91, 52, 14.5F);
        g.box(0xf3eee3, -33.5F, 0, -13, -22.5F, 2, 17);
        g.box(0xf3eee3, -21.5F, 0, -13, -10.5F, 2, 17);
        g.box(0xf3eee3, -9.5F, 0, -13, 1.5F, 2, 17);
        g.box(0xf3eee3, 2.5F, 0, -13, 13.5F, 2, 17);
        g.box(0xf3eee3, 14.5F, 0, -13, 25.5F, 2, 17);
        g.box(0xf3eee3, 26.5F, 0, -13, 37.5F, 2, 17);
        g.box(0xf3eee3, 32.5F, 10, -17, 37.5F, 20, 19);
        g.box(0xf3eee3, 36, 10, -17, 72, 20, -13);
        g.box(0xf3eee3, 70.5F, 10, -17, 75.5F, 20, 19);
        g.box(0xf3eee3, 36, 10, 15, 72, 20, 19);
        g.box(0xf3eee3, 41.5F, 4, -20, 66.5F, 19, -16);
        g.box(0xf3eee3, -88, 17, -4, -74, 23, 10);
      }),
      new Layer(Part.FIXED, "polished_tuff", g -> {
        g.box(0xebe1ce, -76.5F, 86, 30, -57.5F, 92, 54);
        g.box(0xebe1ce, -79.5F, 62, 15, -58.5F, 68, 23);
        g.box(0xebe1ce, -82.5F, 67, 17, -65.5F, 72, 25);
        g.box(0xebe1ce, -75, 33, 14, -69, 46, 20);
        g.box(0xebe1ce, -72, 29, 13.5F, -68, 35, 18.5F);
        g.box(0xebe1ce, -47.5F, 62, 15, -26.5F, 68, 23);
        g.box(0xebe1ce, -40.5F, 67, 17, -23.5F, 72, 25);
        g.box(0xebe1ce, -37, 33, 14, -31, 46, 20);
        g.box(0xebe1ce, -38, 29, 13.5F, -34, 35, 18.5F);
        g.box(0xebe1ce, -57, 49, 11, -49, 64, 21);
        g.box(0xebe1ce, -93, 14, 6, -77, 17, 22);
        g.box(0xebe1ce, -29, 14, 6, -13, 17, 22);
        g.box(0xebe1ce, 68.5F, 12, -9.5F, 91.5F, 15, 13.5F);
        g.box(0xebe1ce, -77.5F, 69, 8.5F, -68.5F, 78, 27.5F);
        g.box(0xebe1ce, -37.5F, 69, 8.5F, -28.5F, 78, 27.5F);
        g.box(0xebe1ce, 32, 5, -18, 76, 8, 20);
        g.box(0xebe1ce, 32, 20, -17.5F, 38, 22, 19.5F);
        g.box(0xebe1ce, 36, 20, -17.5F, 72, 22, -12.5F);
        g.box(0xebe1ce, 70, 20, -17.5F, 76, 22, 19.5F);
        g.box(0xebe1ce, 36, 20, 14.5F, 72, 22, 19.5F);
      }),
      new Layer(Part.FIXED, "chiseled_tuff_bricks", g -> {
        g.box(0xffffff, -88.5F, 42, 16, -75.5F, 56, 20);
        g.box(0xffffff, -30.5F, 42, 16, -17.5F, 56, 20);
        g.box(0xffffff, -89.5F, 5, 5, -80.5F, 13, 7);
        g.box(0xffffff, -25.5F, 5, 5, -16.5F, 13, 7);
        g.box(0xffffff, 33.5F, 8, -21, 40.5F, 17, -19);
        g.box(0xffffff, 67.5F, 8, -21, 74.5F, 17, -19);
      }),
      new Layer(Part.FIXED, "gold_block", g -> {
        g.box(0xe7ab66, -72.5F, 56, 17, -59.5F, 60, 19);
        g.box(0xe7ab66, -46.5F, 56, 17, -33.5F, 60, 19);
        g.box(0xe7ab66, 76, 18, -16.5F, 84, 20, -13.5F);
        g.beam(0xe7ab66, 77, 19, -15, 80, 24, -15, 2);
        g.beam(0xe7ab66, 83, 19, -15, 80, 24, -15, 2);
        g.box(0xe7ab66, -85, 33, -4.5F, -77, 35, -1.5F);
        g.beam(0xe7ab66, -84, 34, -3, -81, 39, -3, 2);
        g.beam(0xe7ab66, -78, 34, -3, -81, 39, -3, 2);
      }),
      new Layer(Part.FIXED, "metal", g -> {
        g.glow(0xffac17, -73.5F, 55, 16.4F, -58.5F, 59, 17.4F);
        g.glow(0xffed82, -66, 55, 15.7F, -62, 59, 16.7F);
        g.glow(0xffac17, -47.5F, 55, 16.4F, -32.5F, 59, 17.4F);
        g.glow(0xffed82, -44, 55, 15.7F, -40, 59, 16.7F);
        g.glow(0xffac17, -54, 78, 15.5F, -52, 80, 16.5F);
        g.glow(0xffac17, -56, 76, 15.5F, -54, 78, 16.5F);
        g.glow(0xffac17, -54, 76, 15.5F, -52, 78, 16.5F);
        g.glow(0xffac17, -52, 76, 15.5F, -50, 78, 16.5F);
        g.glow(0xffac17, -58, 74, 15.5F, -56, 76, 16.5F);
        g.glow(0xffac17, -56, 74, 15.5F, -54, 76, 16.5F);
        g.glow(0xffac17, -52, 74, 15.5F, -50, 76, 16.5F);
        g.glow(0xffac17, -50, 74, 15.5F, -48, 76, 16.5F);
        g.glow(0xffac17, -56, 72, 15.5F, -54, 74, 16.5F);
        g.glow(0xffac17, -52, 72, 15.5F, -50, 74, 16.5F);
        g.glow(0xffac17, -56, 70, 15.5F, -54, 72, 16.5F);
        g.glow(0xffac17, -52, 70, 15.5F, -50, 72, 16.5F);
        g.glow(0xffac17, -54, 68, 15.5F, -52, 70, 16.5F);
      }),
      new Layer(Part.WATER, "metal", g -> {
        g.glow(0x115784, 37, 14, -13.5F, 71, 18, 15.5F);
        g.glow(0x258ea4, 37, 18, -13, 71, 18.35F, 15);
        g.glow(0x52c5ce, 40.5F, 18.4F, -9.5F, 47.5F, 18.75F, -8.5F);
        g.glow(0x52c5ce, 56.5F, 18.4F, -11.5F, 61.5F, 18.75F, -10.5F);
        g.glow(0x52c5ce, 42, 18.4F, 9.5F, 50, 18.75F, 10.5F);
        g.glow(0x52c5ce, 62.5F, 18.4F, 11.5F, 67.5F, 18.75F, 12.5F);
      }),
      new Layer(Part.FIXED, "moss_block", g -> {
        g.box(0x9ab391, -77, 92, 29.5F, -61, 94, 52.5F);
        g.box(0x9ab391, -75.233F, 88, 28.7F, -73.433F, 93, 30.3F);
        g.box(0x9ab391, -77.633F, 90, 28.1F, -74.633F, 93, 30.1F);
        g.box(0x9ab391, -74.033F, 86, 28.1F, -71.033F, 89, 30.1F);
        g.box(0x9ab391, -72.233F, 81, 28.7F, -70.433F, 93, 30.3F);
        g.box(0x9ab391, -74.633F, 90, 28.1F, -71.633F, 93, 30.1F);
        g.box(0x9ab391, -71.033F, 86, 28.1F, -68.033F, 89, 30.1F);
        g.box(0x9ab391, -74.633F, 82, 28.1F, -71.633F, 85, 30.1F);
        g.box(0x9ab391, -69.233F, 87, 28.7F, -67.433F, 93, 30.3F);
        g.box(0x9ab391, -71.633F, 90, 28.1F, -68.633F, 93, 30.1F);
        g.box(0x9ab391, -68.033F, 86, 28.1F, -65.033F, 89, 30.1F);
        g.box(0x9ab391, -32, 78, 23.5F, -22, 80, 38.5F);
        g.box(0x9ab391, -31.233F, 74, 22.7F, -29.433F, 79, 24.3F);
        g.box(0x9ab391, -33.633F, 76, 22.1F, -30.633F, 79, 24.1F);
        g.box(0x9ab391, -30.033F, 72, 22.1F, -27.033F, 75, 24.1F);
        g.box(0x9ab391, -28.233F, 67, 22.7F, -26.433F, 79, 24.3F);
        g.box(0x9ab391, -30.633F, 76, 22.1F, -27.633F, 79, 24.1F);
        g.box(0x9ab391, -27.033F, 72, 22.1F, -24.033F, 75, 24.1F);
        g.box(0x9ab391, -30.633F, 68, 22.1F, -27.633F, 71, 24.1F);
        g.box(0x9ab391, -25.233F, 73, 22.7F, -23.433F, 79, 24.3F);
        g.box(0x9ab391, -27.633F, 76, 22.1F, -24.633F, 79, 24.1F);
        g.box(0x9ab391, -24.033F, 72, 22.1F, -21.033F, 75, 24.1F);
      }),
      new Layer(Part.FIXED, "stripped_dark_oak_log", g -> {
        g.box(0xe3cec3, 74, 52, -4, 86, 91, 8);
        g.box(0xe3cec3, -58.5F, 80, -4, -47.5F, 96, 32);
        g.beam(0xe3cec3, -73, 74, 14, -73, 86, 1, 6);
        g.beam(0xe3cec3, -33, 74, 14, -33, 86, 1, 6);
        g.box(0xe3cec3, -66, 84, -5.5F, 92, 96, 7.5F);
        g.beam(0xe3cec3, 78, 64, 1, 59, 86, 1, 8);
        g.beam(0xe3cec3, 80, 65, 2, 80, 39, 29, 7);
        g.box(0xe3cec3, 79, 23, -16, 81, 37, -14);
        g.box(0xe3cec3, -29.5F, 4, -12, 37.5F, 6, -8);
        g.box(0xe3cec3, -29.5F, 4, 10, 37.5F, 6, 14);
        g.box(0xe3cec3, 37.5F, 12, -8.5F, 40.5F, 29, -5.5F);
        g.box(0xe3cec3, 37.5F, 12, 7.5F, 40.5F, 29, 10.5F);
        g.box(0xe3cec3, 67.5F, 12, -8.5F, 70.5F, 29, -5.5F);
        g.box(0xe3cec3, 67.5F, 12, 7.5F, 70.5F, 29, 10.5F);
        g.box(0xe3cec3, 78, 47, -11, 82, 66, -7);
        g.box(0xe3cec3, -82, 38, -4, -80, 52, -2);
      }),
      new Layer(Part.FIXED, "copper_block", g -> {
        g.box(0xffe1bf, -75, 71, 6.5F, -71, 76, 9.5F);
        g.box(0xffe1bf, -35, 71, 6.5F, -31, 76, 9.5F);
        g.box(0xffe1bf, -56.5F, 83, -7, -53.5F, 99, 9);
        g.box(0xffe1bf, -51.5F, 83, -7, -48.5F, 99, 9);
        g.box(0xffe1bf, 75.5F, 83, -7, 78.5F, 99, 9);
        g.box(0xffe1bf, 80.5F, 83, -7, 83.5F, 99, 9);
        g.box(0xffe1bf, 78, 38, -16.5F, 82, 42, -13.5F);
        g.box(0xffe1bf, 34.5F, 22.7F, -18, 39.5F, 23.7F, -14);
        g.box(0xffe1bf, 37, 28, -9, 41, 31, -5);
        g.box(0xffe1bf, 37, 28, 7, 41, 31, 11);
        g.box(0xffe1bf, 68.5F, 22.7F, -18, 73.5F, 23.7F, -14);
        g.box(0xffe1bf, 67, 28, -9, 71, 31, -5);
        g.box(0xffe1bf, 67, 28, 7, 71, 31, 11);
        g.box(0xffe1bf, 43, 6, -22, 65, 7.5F, -20);
        g.box(0xffe1bf, 43, 16, -22, 65, 17.5F, -20);
        g.box(0xffe1bf, 77.5F, 45, -12, 82.5F, 47, -8);
        g.box(0xffe1bf, 77.5F, 49, -12, 82.5F, 51, -8);
        g.box(0xffe1bf, 77.5F, 53, -12, 82.5F, 55, -8);
        g.box(0xffe1bf, 77.5F, 57, -12, 82.5F, 59, -8);
        g.box(0xffe1bf, -87, 20, -5.5F, -75, 23, -2.5F);
        g.box(0xffe1bf, -83, 53, -4.5F, -79, 57, -1.5F);
      }),
      new Layer(Part.FIXED, "spruce_planks", g -> {
        g.box(0xffdbad, -65, 95, -6, 95, 98, 8);
        g.box(0xffdbad, 74, 58, -4, 86, 60, 8);
        g.box(0xffdbad, 74, 61, -4, 86, 63, 8);
        g.box(0xffdbad, 74, 64, -4, 86, 66, 8);
        g.box(0xffdbad, 78.5F, 23, -16.5F, 81.5F, 25, -13.5F);
        g.box(0xffdbad, 78.5F, 28, -16.5F, 81.5F, 30, -13.5F);
        g.box(0xffdbad, 78.5F, 33, -16.5F, 81.5F, 35, -13.5F);
        g.box(0xffdbad, -82.5F, 38, -4.5F, -79.5F, 40, -1.5F);
        g.box(0xffdbad, -82.5F, 43, -4.5F, -79.5F, 45, -1.5F);
        g.box(0xffdbad, -82.5F, 48, -4.5F, -79.5F, 50, -1.5F);
      }),
      new Layer(Part.FIXED, "oxidized_copper", g -> {
        g.box(0xf4f8f5, 32, 20, -20.5F, 42, 23, -11.5F);
        g.box(0xf4f8f5, 66, 20, -20.5F, 76, 23, -11.5F);
        g.box(0xf4f8f5, 45, 7, -22, 47, 16, -20);
        g.box(0xf4f8f5, 49, 7, -22, 51, 16, -20);
        g.box(0xf4f8f5, 53, 7, -22, 55, 16, -20);
        g.box(0xf4f8f5, 57, 7, -22, 59, 16, -20);
        g.box(0xf4f8f5, 61, 7, -22, 63, 16, -20);
      }),
      new Layer(Part.FIXED, "dark_prismarine", g -> {
        g.box(0xe0fcff, 37, 11, -13.5F, 71, 14, 15.5F);
      }),
      new Layer(Part.WINCH, "stripped_dark_oak_log", g -> {
        g.wheel(0xe3cec3, 80, 67, -14, -10, 11);
        g.box(0xe3cec3, 86.5F, 65, -22, 89.5F, 69, -16);
      }),
      new Layer(Part.WINCH, "spruce_planks", g -> {
        g.wheel(0xffdbad, 80, 67, -15, -13, 9);
      }),
      new Layer(Part.WINCH, "polished_blackstone", g -> {
        g.wheel(0xb2aba7, 80, 67, -16, -14, 7);
      }),
      new Layer(Part.WINCH, "copper_block", g -> {
        g.beam(0xffe1bf, 72, 67, -17, 88, 67, -17, 2);
        g.beam(0xffe1bf, 74.343F, 61.343F, -17, 85.657F, 72.657F, -17, 2);
        g.beam(0xffe1bf, 80, 59, -17, 80, 75, -17, 2);
        g.beam(0xffe1bf, 85.657F, 61.343F, -17, 74.343F, 72.657F, -17, 2);
      }),
      new Layer(Part.WINCH, "gold_block", g -> {
        g.wheel(0xe7ab66, 80, 67, -20, -16, 3);
        g.box(0xe7ab66, 86.5F, 65, -24, 89.5F, 69, -22);
      }),
      new Layer(Part.TRAY, "polished_blackstone", g -> {
        g.box(0xb2aba7, 42, 21, -6.5F, 66, 24, 8.5F);
        g.box(0xb2aba7, 42.5F, 24, -6, 45.5F, 27, 8);
        g.box(0xb2aba7, 44, 24, -6.5F, 64, 27, -3.5F);
        g.box(0xb2aba7, 62.5F, 24, -6, 65.5F, 27, 8);
        g.box(0xb2aba7, 44, 24, 5.5F, 64, 27, 8.5F);
      }),
      new Layer(Part.TRAY, "polished_tuff", g -> {
        g.box(0xebe1ce, 44.5F, 23.8F, -4.5F, 63.5F, 24.8F, 6.5F);
      }),
      new Layer(Part.TRAY, "copper_block", g -> {
        g.box(0xffe1bf, 38.5F, 22, -1, 43.5F, 25, 3);
        g.box(0xffe1bf, 64.5F, 22, -1, 69.5F, 25, 3);
      }),
      new Layer(Part.TRAY, "polished_deepslate", g -> {
        g.box(0xf3eee3, 38.5F, 22, -7, 41.5F, 25, 9);
        g.box(0xf3eee3, 66.5F, 22, -7, 69.5F, 25, 9);
      }),
      new Layer(Part.TRAY, "gold_block", g -> {
        g.box(0xe7ab66, 38.5F, 23, -9.5F, 41.5F, 25, -6.5F);
        g.box(0xe7ab66, 66.5F, 23, -9.5F, 69.5F, 25, -6.5F);
      }),
      new Layer(Part.TROLLEY, "polished_blackstone", g -> {
        g.box(0xb2aba7, -15.5F, 77, -7.5F, 15.5F, 83, 9.5F);
      }),
      new Layer(Part.TROLLEY, "spruce_planks", g -> {
        g.box(0xffdbad, -14, 76, -11.5F, 14, 81, -6.5F);
      }),
      new Layer(Part.TROLLEY, "polished_deepslate", g -> {
        g.box(0xf3eee3, -13.5F, 78, -11.5F, -6.5F, 91, -6.5F);
        g.box(0xf3eee3, 6.5F, 78, -11.5F, 13.5F, 91, -6.5F);
      }),
      new Layer(Part.TROLLEY, "copper_block", g -> {
        g.box(0xffe1bf, -12.5F, 78, -13, -7.5F, 82, -11);
        g.box(0xffe1bf, 7.5F, 78, -13, 12.5F, 82, -11);
      }),
      new Layer(Part.LEFT, "polished_blackstone", g -> {
        g.wheel(0xb2aba7, -10, 90, -13, -8, 7);
      }),
      new Layer(Part.LEFT, "copper_block", g -> {
        g.wheel(0xffe1bf, -10, 90, -14, -12, 5);
      }),
      new Layer(Part.LEFT, "polished_deepslate", g -> {
        g.wheel(0xf3eee3, -10, 90, -15, -13, 3);
      }),
      new Layer(Part.LEFT, "gold_block", g -> {
        g.box(0xe7ab66, -14.5F, 89, -17, -5.5F, 91, -15);
      }),
      new Layer(Part.RIGHT, "polished_blackstone", g -> {
        g.wheel(0xb2aba7, 10, 90, -13, -8, 7);
      }),
      new Layer(Part.RIGHT, "copper_block", g -> {
        g.wheel(0xffe1bf, 10, 90, -14, -12, 5);
      }),
      new Layer(Part.RIGHT, "polished_deepslate", g -> {
        g.wheel(0xf3eee3, 10, 90, -15, -13, 3);
      }),
      new Layer(Part.RIGHT, "gold_block", g -> {
        g.box(0xe7ab66, 5.5F, 89, -17, 14.5F, 91, -15);
      }),
      new Layer(Part.HOIST, "polished_blackstone", g -> {
        g.beam(0xb2aba7, -10, 78, -8, -10, 49, -13, 2);
        g.beam(0xb2aba7, -10, 50, -13, 0, 23, -13, 2);
        g.beam(0xb2aba7, -10, 78, 12, -10, 49, 15, 2);
        g.beam(0xb2aba7, -10, 50, 15, 0, 23, 15, 2);
        g.beam(0xb2aba7, 10, 78, -8, 10, 49, -13, 2);
        g.beam(0xb2aba7, 10, 50, -13, 0, 23, -13, 2);
        g.beam(0xb2aba7, 10, 78, 12, 10, 49, 15, 2);
        g.beam(0xb2aba7, 10, 50, 15, 0, 23, 15, 2);
      }),
      new Layer(Part.HOIST, "stripped_dark_oak_log", g -> {
        g.box(0xe3cec3, -11.5F, 50, -14.328F, -8.5F, 52, -11.328F);
        g.box(0xe3cec3, -11.5F, 55, -13.466F, -8.5F, 57, -10.466F);
        g.box(0xe3cec3, -11.5F, 60, -12.603F, -8.5F, 62, -9.603F);
        g.box(0xe3cec3, -11.5F, 65, -11.741F, -8.5F, 67, -8.741F);
        g.box(0xe3cec3, -11.5F, 70, -10.879F, -8.5F, 72, -7.879F);
        g.box(0xe3cec3, -11.5F, 75, -10.017F, -8.5F, 77, -7.017F);
        g.box(0xe3cec3, -11.5F, 50, 13.397F, -8.5F, 52, 16.397F);
        g.box(0xe3cec3, -11.5F, 55, 12.879F, -8.5F, 57, 15.879F);
        g.box(0xe3cec3, -11.5F, 60, 12.362F, -8.5F, 62, 15.362F);
        g.box(0xe3cec3, -11.5F, 65, 11.845F, -8.5F, 67, 14.845F);
        g.box(0xe3cec3, -11.5F, 70, 11.328F, -8.5F, 72, 14.328F);
        g.box(0xe3cec3, -11.5F, 75, 10.81F, -8.5F, 77, 13.81F);
        g.box(0xe3cec3, 8.5F, 50, -14.328F, 11.5F, 52, -11.328F);
        g.box(0xe3cec3, 8.5F, 55, -13.466F, 11.5F, 57, -10.466F);
        g.box(0xe3cec3, 8.5F, 60, -12.603F, 11.5F, 62, -9.603F);
        g.box(0xe3cec3, 8.5F, 65, -11.741F, 11.5F, 67, -8.741F);
        g.box(0xe3cec3, 8.5F, 70, -10.879F, 11.5F, 72, -7.879F);
        g.box(0xe3cec3, 8.5F, 75, -10.017F, 11.5F, 77, -7.017F);
        g.box(0xe3cec3, 8.5F, 50, 13.397F, 11.5F, 52, 16.397F);
        g.box(0xe3cec3, 8.5F, 55, 12.879F, 11.5F, 57, 15.879F);
        g.box(0xe3cec3, 8.5F, 60, 12.362F, 11.5F, 62, 15.362F);
        g.box(0xe3cec3, 8.5F, 65, 11.845F, 11.5F, 67, 14.845F);
        g.box(0xe3cec3, 8.5F, 70, 11.328F, 11.5F, 72, 14.328F);
        g.box(0xe3cec3, 8.5F, 75, 10.81F, 11.5F, 77, 13.81F);
      }),
      new Layer(Part.BUCKET, "polished_blackstone", g -> {
        g.box(0xb2aba7, -9.5F, -9, -8, 9.5F, -5, 10);
        g.box(0xb2aba7, -14, 4, -11.5F, 14, 8, -6.5F);
        g.box(0xb2aba7, -14, 4, -8.5F, -10, 8, 10.5F);
        g.box(0xb2aba7, -14, 4, 8.5F, 14, 8, 13.5F);
        g.box(0xb2aba7, 10, 4, -8.5F, 14, 8, 10.5F);
        g.box(0xb2aba7, -9.5F, -6, -12, -6.5F, 8, -10);
        g.box(0xb2aba7, 6.5F, -6, -12, 9.5F, 8, -10);
      }),
      new Layer(Part.BUCKET, "polished_deepslate", g -> {
        g.box(0xf3eee3, -13, -6, -11, 13, 6, -7);
        g.box(0xf3eee3, -13, -6, -8, -9, 6, 10);
        g.box(0xf3eee3, -13, -6, 9, 13, 6, 13);
        g.box(0xf3eee3, 9, -6, -8, 13, 6, 10);
      }),
      new Layer(Part.BUCKET, "gold_block", g -> {
        g.wheel(0xe7ab66, 0, 0, -16, -12, 3);
        g.wheel(0xe7ab66, 0, 0, 14, 18, 3);
      }),
      new Layer(Part.BUCKET, "copper_block", g -> {
        g.box(0xffe1bf, 11, 5, -3, 17, 8, 5);
      }),
      new Layer(Part.LAVA, "metal", g -> {
        g.glow(0xff7318, -86, 23, -1.5F, -76, 24, 7.5F);
        g.glow(0xffd861, -84, 24, 0.5F, -80, 24.3F, 3.5F);
      }));

  static void bounds(WorkshopGeometry g) {
    for (Layer layer : LAYERS) {
      if (layer.part == Part.FIXED || layer.part == Part.LAVA || layer.part == Part.WATER)
        layer.draw.accept(g);
    }
    g.box(0, 68, 55, -24, 92, 79, -9);
    g.box(0, 38, 11, -10, 70, 28, 11);
    // Include the cooled connector standing proud of the raised mould.
    g.box(0, 42, 22, -7, 65, 36, 10);
    g.box(0, -71, 75, -18, 55, 98, 10);
    g.box(0, -65, 21, -15, 49, 79, 17);
    g.box(0, -68, 13, -16, 56, 61, 18);
  }
}
