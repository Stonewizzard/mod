package com.example.examplemod;

public enum WorkshopKind {
  FOUNDRY("melting", "Alloy Foundry"),
  STILL("distilling", "Scaling Still"),
  BATH("cleansing", "Restoration Bath"),
  UNVEILER("unveiling", "Unveiling Table"),
  TRANSFER("transfer", "Transfer Forge"),
  INFLUENCE("influence", "Influence Altar"),
  SCULK("binding", "Sculk Chamber"),
  ARRAY("resonance", "Runic Array");

  final String id;
  final String title;

  WorkshopKind(String glyph, String title) {
    this.id = glyph + "_rune";
    this.title = title;
  }
}
