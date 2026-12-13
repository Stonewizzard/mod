package com.example.examplemod;

import com.mojang.serialization.Codec;
import java.util.Collections;
import java.util.EnumMap;
import java.util.Map;
import java.util.Set;
import java.util.WeakHashMap;
import java.util.function.Supplier;
import net.minecraft.core.Direction;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.entity.BarrelBlockEntity;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.attachment.AttachmentSyncHandler;
import net.neoforged.neoforge.attachment.AttachmentType;
import net.neoforged.neoforge.attachment.IAttachmentHolder;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;
import net.neoforged.neoforge.registries.NeoForgeRegistries;

/** Marks live on the actual barrel. Neither coordinates nor adjacent blocks own any state. */
public final class DispatchContent {
  private DispatchContent() {}

  public static final DeferredItem<Item> STYLUS = ExampleMod.ITEMS.registerSimpleItem(
      "dispatch_stylus", p -> p.stacksTo(1));

  private static final DeferredRegister<AttachmentType<?>> TYPES =
      DeferredRegister.create(NeoForgeRegistries.Keys.ATTACHMENT_TYPES, ExampleMod.MODID);

  // A weak client-side index avoids scanning every barrel in every loaded chunk each frame.
  private static final Set<BarrelBlockEntity> TRACKED = Collections.newSetFromMap(new WeakHashMap<>());

  private record Marks(Map<Direction, RunicLink> links, int etched, int bound) {
    static Marks from(Map<Direction, RunicLink> links) {
      int etched = 0, bound = 0;
      for (var entry : links.entrySet()) {
        int bit = 1 << entry.getKey().ordinal();
        etched |= bit;
        if (entry.getValue().bound()) bound |= bit;
      }
      return new Marks(Map.copyOf(links), etched, bound);
    }
  }

  // Send only the six visible glyphs and their colour. Bank identities stay on the server.
  private static final class Sync implements AttachmentSyncHandler<Marks> {
    @Override
    public void write(RegistryFriendlyByteBuf buf, Marks marks, boolean initial) {
      buf.writeByte(marks.etched);
      buf.writeByte(marks.bound);
    }

    @Override
    public Marks read(IAttachmentHolder holder, RegistryFriendlyByteBuf buf, Marks previous) {
      if (holder instanceof BarrelBlockEntity barrel) TRACKED.add(barrel);
      return new Marks(Map.of(), buf.readUnsignedByte(), buf.readUnsignedByte());
    }
  }

  private static final Supplier<AttachmentType<Marks>> TYPE = TYPES.register("dispatch_faces", () ->
      AttachmentType.builder(() -> Marks.from(Map.of()))
          .serialize(Codec.unboundedMap(Direction.CODEC, RunicLink.CODEC)
              .xmap(Marks::from, Marks::links).fieldOf("faces"))
          .sync(new Sync()).build());

  public static void register(IEventBus bus) {
    TYPES.register(bus);
    NeoForge.EVENT_BUS.addListener(EventPriority.LOWEST, Dispatch::click);
  }

  public static Iterable<BarrelBlockEntity> visibleBarrels() {
    TRACKED.removeIf(b -> b.isRemoved() || !b.hasData(TYPE));
    return TRACKED;
  }

  public static boolean etched(BarrelBlockEntity barrel, Direction face) {
    return barrel.hasData(TYPE) && (barrel.getData(TYPE).etched & 1 << face.ordinal()) != 0;
  }

  public static boolean bound(BarrelBlockEntity barrel, Direction face) {
    return barrel.hasData(TYPE) && (barrel.getData(TYPE).bound & 1 << face.ordinal()) != 0;
  }

  static RunicLink link(BarrelBlockEntity barrel, Direction face) {
    return barrel.hasData(TYPE) ? barrel.getData(TYPE).links.get(face) : null;
  }

  static void change(BarrelBlockEntity barrel, Direction face, RunicLink link) {
    var links = new EnumMap<Direction, RunicLink>(Direction.class);
    if (barrel.hasData(TYPE)) links.putAll(barrel.getData(TYPE).links);
    if (link == null) links.remove(face);
    else links.put(face, link);
    if (links.isEmpty()) barrel.removeData(TYPE.get());
    else barrel.setData(TYPE.get(), Marks.from(links));
  }
}
