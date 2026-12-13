package com.example.examplemod.client;

import com.example.examplemod.Cruncher;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;

public class CruncherRenderState extends LivingEntityRenderState {
    public static final int RELEASE_TICKS = 5;
    public boolean crunching;
    public float biteTime = -1;
    public float faceDistance;
    public boolean pedestal;

    public boolean bitingSpecimen() {
        return !isBaby && biteTime >= 0 && biteTime < Cruncher.CRUNCH_TICKS + RELEASE_TICKS;
    }
}
