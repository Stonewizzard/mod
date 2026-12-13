package com.example.examplemod;

import net.neoforged.neoforge.registries.DeferredItem;

public final class ThreadContent {
  public static final DeferredItem<ThreadSpoolItem> SPOOL =
      ExampleMod.ITEMS.registerItem("thread_spool", ThreadSpoolItem::new, p -> p.stacksTo(1));

  static void register() {}
  private ThreadContent() {}
}
