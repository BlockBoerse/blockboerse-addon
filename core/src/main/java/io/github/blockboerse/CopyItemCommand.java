package io.github.blockboerse;

import com.google.gson.Gson;
import net.labymod.api.client.chat.command.Command;
import net.labymod.api.client.component.Component;

final class CopyItemCommand extends Command {
  private static final Gson JSON = new Gson();

  private final PriceAddon addon;

  CopyItemCommand(PriceAddon addon) {
    super("blockboerse");
    this.addon = addon;
  }

  @Override
  public boolean execute(String prefix, String[] arguments) {
    if (!addon.configuration().enabled().get()) {
      displayMessage(Component.translatable("blockboerse.command.disabled"));
      return true;
    }
    if (arguments.length != 1 || !arguments[0].equalsIgnoreCase("kopieren")) {
      displayMessage(Component.translatable("blockboerse.command.help"));
      return true;
    }
    var minecraft = labyAPI.minecraft();
    var player = minecraft.getClientPlayer();
    var held = player == null ? null : player.getMainHandItemStack();
    if (held == null || held.isAir() || held.getSize() < 1) {
      displayMessage(Component.translatable("blockboerse.command.empty"));
      return true;
    }
    var key = HeldItem.identify(held);
    if (key == null) {
      displayMessage(Component.translatable("blockboerse.command.unsupported"));
      return true;
    }
    var identity = new com.google.gson.JsonObject();
    identity.addProperty("id", key.id());
    identity.addProperty("name", key.name());
    identity.add("lore", JSON.toJsonTree(key.lore()));
    minecraft.setClipboard(JSON.toJson(identity));
    displayMessage(Component.translatable("blockboerse.command.copied"));
    return true;
  }
}
