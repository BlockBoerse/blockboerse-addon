package io.github.blockboerse;

import com.google.gson.Gson;
import net.labymod.api.client.chat.command.Command;
import net.labymod.api.client.component.Component;

final class CopyItemCommand extends Command {
  private static final Gson JSON = new Gson();

  CopyItemCommand() {
    super("blockboerse");
  }

  @Override
  public boolean execute(String prefix, String[] arguments) {
    if (arguments.length != 1 || !arguments[0].equalsIgnoreCase("kopieren")) {
      displayMessage(Component.text("BlockBörse 0.1.0 · /blockboerse kopieren – Itemdaten in die Zwischenablage"));
      return true;
    }
    var minecraft = labyAPI.minecraft();
    var player = minecraft.getClientPlayer();
    var held = player == null ? null : player.getMainHandItemStack();
    if (held == null || held.isAir() || held.getSize() < 1) {
      displayMessage(Component.text("Nimm zuerst ein Item in die Haupthand."));
      return true;
    }
    var key = HeldItem.identify(held);
    if (key == null) {
      displayMessage(Component.text("BlockBörse kann die Lore dieses Items noch nicht erkennen."));
      return true;
    }
    var identity = new com.google.gson.JsonObject();
    identity.addProperty("id", key.id());
    identity.addProperty("name", key.name());
    identity.add("lore", JSON.toJsonTree(key.lore()));
    minecraft.setClipboard(JSON.toJson(identity));
    displayMessage(Component.text("Item kopiert. Im BlockBörse-Katalog unter „Itemdaten“ einfügen."));
    return true;
  }
}
