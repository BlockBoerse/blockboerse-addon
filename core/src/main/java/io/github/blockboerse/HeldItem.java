package io.github.blockboerse;

import java.util.ArrayList;
import java.util.List;
import java.util.regex.Pattern;
import net.labymod.api.client.component.Component;
import net.labymod.api.client.component.TranslatableComponent;
import net.labymod.api.client.component.serializer.plain.PlainTextComponentSerializer;
import net.labymod.api.client.resources.ResourceLocation;
import net.labymod.api.client.world.item.ItemStack;
import net.labymod.api.component.data.BuiltinDataComponents;
import net.labymod.api.component.data.DataComponentContainer;
import net.labymod.api.nbt.NBTTag;
import net.labymod.api.nbt.tags.NBTTagCompound;
import net.labymod.api.nbt.tags.NBTTagList;
import net.labymod.api.nbt.tags.NBTTagString;

final class HeldItem {
  /** Strips legacy formatting from incoming item text for comparison only. Never emits color codes. */
  private static final Pattern FORMATTING = Pattern.compile("(?i)§[0-9a-fk-orx]");

  static PriceBook.ItemKey identify(ItemStack stack) {
    ResourceLocation id = stack.getIdentifier();
    DataComponentContainer data = stack.getDataComponentContainer();
    Component displayed = stack.getDisplayName();
    String keySuffix = id.getNamespace() + "." + id.getPath().replace('/', '.');
    boolean standardName = !data.has(BuiltinDataComponents.CUSTOM_NAME)
        && displayed instanceof TranslatableComponent translation
        && displayed.getChildren().isEmpty()
        && (translation.getKey().equals("item." + keySuffix)
            || translation.getKey().equals("block." + keySuffix));
    String name = standardName ? "" : clean(PlainTextComponentSerializer.plainText().serialize(displayed));
    Object rawLore = data.get(BuiltinDataComponents.LORE);
    List<String> lore = new ArrayList<>();
    if (rawLore != null) {
      if (!(rawLore instanceof NBTTagList<?, ?> lines)) return null;
      for (int i = 0; i < lines.size(); i++) {
        StringBuilder text = new StringBuilder();
        if (!appendLiteral(lines.get(i), text)) return null;
        lore.add(clean(text.toString()));
      }
    }
    return new PriceBook.ItemKey(id.getNamespace() + ":" + id.getPath(), name, lore);
  }

  // Minecraft 26.2 exposes encoded component data as NBT. Unrecognised component
  // types must yield no match, rather than silently discarding part of the lore.
  private static boolean appendLiteral(NBTTag<?> tag, StringBuilder out) {
    if (tag instanceof NBTTagString literal) {
      out.append(literal.value());
      return true;
    }
    if (tag instanceof NBTTagList<?, ?> parts) {
      for (int i = 0; i < parts.size(); i++) {
        if (!appendLiteral(parts.get(i), out)) return false;
      }
      return true;
    }
    if (tag instanceof NBTTagCompound part && part.get("text") instanceof NBTTagString literal) {
      out.append(literal.value());
      return !part.contains("extra") || appendLiteral(part.get("extra"), out);
    }
    return false;
  }

  private static String clean(String text) {
    return FORMATTING.matcher(text).replaceAll("");
  }
}
