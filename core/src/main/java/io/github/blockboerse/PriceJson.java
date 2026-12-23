package io.github.blockboerse;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.text.NumberFormat;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

import io.github.blockboerse.PriceBook.ItemKey;
import io.github.blockboerse.PriceBook.Price;

final class PriceJson {
  static PriceBook parse(String json) {
    JsonObject root = JsonParser.parseString(json).getAsJsonObject();
    if (!root.keySet().equals(Set.of("items"))) {
      throw new IllegalArgumentException("Expected an items array");
    }
    Map<ItemKey, Price> result = new HashMap<>();
    NumberFormat money = NumberFormat.getNumberInstance(Locale.GERMANY);
    money.setMaximumFractionDigits(2);
    for (JsonElement element : root.getAsJsonArray("items")) {
      JsonObject row = element.getAsJsonObject();
      if (!Set.of("id", "name", "lore", "price").equals(row.keySet())) {
        throw new IllegalArgumentException("Unknown item field");
      }
      String id = string(row.get("id"));
      if (!id.matches("[a-z0-9_.-]+:[a-z0-9_./-]+")) {
        throw new IllegalArgumentException("Invalid item ID");
      }
      String name = row.has("name") ? string(row.get("name")) : "";
      List<String> lore = new ArrayList<>();
      if (row.has("lore")) {
        JsonArray lines = row.getAsJsonArray("lore");
        for (JsonElement line : lines) {
          lore.add(string(line));
        }
      }
      if (!row.getAsJsonPrimitive("price").isNumber()) {
        throw new IllegalArgumentException("Expected a numeric price");
      }
      BigDecimal price = row.get("price").getAsBigDecimal();
      if (price.signum() <= 0 || price.scale() > 2 || price.compareTo(new BigDecimal("1000000000000000")) > 0) {
        throw new IllegalArgumentException("Invalid price");
      }
      if (result.put(new ItemKey(id, name, lore), Price.format(price, money)) != null) {
        throw new IllegalArgumentException("Duplicate item entry");
      }
    }
    return new PriceBook(result);
  }

  private static String string(JsonElement value) {
    if (value == null || !value.isJsonPrimitive() || !value.getAsJsonPrimitive().isString()) {
      throw new IllegalArgumentException("Expected text");
    }
    return value.getAsString();
  }
}
