package com.example.examplemod;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;

/** A short private window onto already validated footsteps. No request or client-authored route. */
public record ThreadTrailPayload(Identifier dimension, List<Vec3> points, int lifetime)
    implements CustomPacketPayload {
  static final Type<ThreadTrailPayload> TYPE =
      new Type<>(Identifier.fromNamespaceAndPath(ExampleMod.MODID, "thread_trail"));
  static final int MAX_POINTS = 13;

  public ThreadTrailPayload {
    if (lifetime < 1 || lifetime > 7 || points.size() < 2 || points.size() > MAX_POINTS)
      throw new IllegalArgumentException("Invalid thread window");
    points = List.copyOf(points);
  }

  private static final StreamCodec<RegistryFriendlyByteBuf, ThreadTrailPayload> CODEC =
      StreamCodec.of((buf, payload) -> {
        buf.writeUtf(payload.dimension.toString(), 256);
        buf.writeByte(payload.lifetime);
        buf.writeByte(payload.points.size());
        for (var point : payload.points) {
          buf.writeDouble(point.x);
          buf.writeDouble(point.y);
          buf.writeDouble(point.z);
        }
      }, buf -> {
        var dimension = Identifier.parse(buf.readUtf(256));
        int lifetime = buf.readUnsignedByte(), size = buf.readUnsignedByte();
        if (size > MAX_POINTS) throw new IllegalArgumentException("Oversized thread window");
        var points = new ArrayList<Vec3>(size);
        for (int i = 0; i < size; i++)
          points.add(new Vec3(buf.readDouble(), buf.readDouble(), buf.readDouble()));
        return new ThreadTrailPayload(dimension, points, lifetime);
      });

  @Override
  public Type<ThreadTrailPayload> type() {
    return TYPE;
  }

  static void register(RegisterPayloadHandlersEvent event) {
    event.registrar("1").optional().playToClient(TYPE, CODEC, (payload, context) -> context.enqueueWork(() -> {
      var player = context.player();
      if (player.level().dimension().identifier().equals(payload.dimension))
        com.example.examplemod.client.ThreadTrailRenderer.receive(player, payload.points, payload.lifetime);
    }));
  }
}
