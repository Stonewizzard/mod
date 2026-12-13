package com.example.examplemod;

import static com.example.examplemod.SpecimenVolume.*;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

/** No inventory, tick, data packet or saved copy of the study. Both sides read the current cut mask. */
public final class SurveyStandBlockEntity extends BlockEntity {
  public SurveyStandBlockEntity(BlockPos pos, BlockState state) {
    super(ExampleMod.SURVEY_ENTITY.get(), pos, state);
  }

  public record Reading(boolean active, int heights) {
    static final Reading PARKED = new Reading(false, 0);

    public int pin(int index) {
      return (heights >>> (index * 2)) & 3;
    }
  }

  public Reading reading() {
    var state = getBlockState();
    if (level == null || !state.getValue(SurveyStandBlock.OPEN)) return Reading.PARKED;
    var study = SpecimenBlock.study(level, worldPosition.above());
    if (study == null)
      return Reading.PARKED;
    return measure(study.volume(), state.getValue(SurveyStandBlock.FACING));
  }

  // Read the first contiguous run of dense clay on this half of the sample.
  // A three-step pin means three or more layers. Stop at gaps and soft material.
  // Pin 0 sits at local x=0 on the north model. Rotate the row together with its stand.
  static Reading measure(SpecimenVolume volume, Direction face) {
    if (volume.hardened() || volume.complete()) return Reading.PARKED;
    int heights = 0;
    for (int pin = 0; pin < SIZE; pin++) {
      int i = switch (face) {
        case NORTH -> cell(pin, 8, 0);
        case EAST -> cell(15, 8, pin);
        case SOUTH -> cell(15 - pin, 8, 15);
        case WEST -> cell(0, 8, 15 - pin);
        default -> throw new IllegalArgumentException("Survey needs a horizontal face");
      };
      int thickness = 0;
      for (int depth = 0; depth < SIZE / 2; depth++, i = step(i, face.getOpposite())) {
        if (thickness == 0 && volume.material(i) == Material.AIR) continue;
        if (!volume.compacted(i)) break;
        if (++thickness == 3) break;
      }
      heights |= thickness << (pin * 2);
    }
    return new Reading(true, heights);
  }
}
