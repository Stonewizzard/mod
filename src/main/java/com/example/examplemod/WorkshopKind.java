package com.example.examplemod;

public enum WorkshopKind {
  FOUNDRY("melting_rune", "Alloy Foundry"),
  STILL("distilling_rune", "Scaling Still"),
  BATH("cleansing_rune", "Restoration Bath"),
  UNVEILER("unveiling_rune", "Unveiling Table"),
  TRANSFER("transfer_rune", "Transfer Forge"),
  INFLUENCE("influence_rune", "Influence Altar"),
  SCULK("binding_rune", "Sculk Chamber"),
  ARRAY("resonance_rune", "Runic Array"),
  BELL("creaking_heart_bell", "Creaking Heart Bell"),
  GRAFTING("grafting_engine", "Grafting Engine");

  // Standalone Creative controllers reserve air instead of consuming a material frame.
  boolean standalone() { return this == BELL || this == GRAFTING; }

  final String id;
  final String title;

  WorkshopKind(String id, String title) {
    this.id = id;
    this.title = title;
  }
}
