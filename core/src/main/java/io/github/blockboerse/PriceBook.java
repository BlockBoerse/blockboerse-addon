package io.github.blockboerse;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.text.NumberFormat;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

final class PriceBook {
  record ItemKey(String id, String name, List<String> lore) {
    private static final java.util.regex.Pattern SERIAL = java.util.regex.Pattern.compile(
        "(?=.*[a-zA-Z])(?=.*[0-9])[a-zA-Z0-9]{16}");

    ItemKey {
      int last = lore.size() - 1;
      if (last >= 0 && SERIAL.matcher(lore.get(last)).matches()) {
        lore = lore.subList(0, last);
      }
      lore = List.copyOf(lore);
    }
  }

  record Price(BigDecimal amount, String full, String compact) {
    private static final String[] SUFFIXES = {"", "K", "M", "B", "T", "Q"};
    private static final BigDecimal THOUSAND = BigDecimal.valueOf(1000);

    Price forCount(int count) {
      if (count < 1) throw new IllegalArgumentException("Expected a positive stack count");
      if (count == 1) return this;
      return format(amount.multiply(BigDecimal.valueOf(count)), NumberFormat.getNumberInstance(Locale.GERMANY));
    }

    static Price format(BigDecimal amount, NumberFormat money) {
      String full = money.format(amount) + " $";
      if (amount.compareTo(THOUSAND) < 0) return new Price(amount, full, full);

      BigDecimal scaled = amount;
      int unit = 0;
      do {
        scaled = scaled.movePointLeft(3);
        unit++;
      } while (unit < SUFFIXES.length - 1
          && scaled.setScale(2, RoundingMode.HALF_UP).compareTo(THOUSAND) >= 0);
      String digits = scaled.setScale(2, RoundingMode.HALF_UP).stripTrailingZeros().toPlainString();
      return new Price(amount, full, digits + SUFFIXES[unit] + " $");
    }
  }

  // Only templates stored in the catalogue can opt in to variable matching.
  private record Field(String prefix, String suffix, long low, long high) {
    static Field parse(String line) {
      int pos = line.indexOf("{{");
      if (pos < 0) return new Field(line, null, 0, 0);
      int end = line.indexOf("}}", pos);
      if (end < 0 || line.indexOf("{{", pos + 2) >= 0) return null;
      String token = line.substring(pos+2,end);
      String before = line.substring(0,pos), after = line.substring(end+2);
      if (token.equals("text")) return new Field(before,after,-1,-1);
      if (token.equals("zahl")) return new Field(before,after,0,Long.MAX_VALUE);
      if (!token.matches("[0-9]{1,15}-[0-9]{1,15}")) return null;
      String[] bounds = token.split("-");
      long min = Long.parseLong(bounds[0]), max = Long.parseLong(bounds[1]);
      return min <= max ? new Field(before,after,min,max) : null;
    }
    boolean matches(String actual) {
      if (suffix == null) return prefix.equals(actual);
      int end = actual.length()-suffix.length();
      if (end <= prefix.length() || !actual.startsWith(prefix) || !actual.endsWith(suffix)) return false;
      if (low < 0) return true;
      long value=0;
      for(int i=prefix.length(); i<end; i++) {
        int digit=actual.charAt(i)-'0';
        if(digit<0 || digit>9 || value>(Long.MAX_VALUE-digit)/10) return false;
        value=value*10+digit;
      }
      return value>=low && value<=high;
    }
  }

  private record Variant(List<Field> fields, Price price) {
    boolean matches(List<String> lore) {
      if (lore.size()!=fields.size()) return false;
      for (int i=0;i<fields.size();i++) if (!fields.get(i).matches(lore.get(i))) return false;
      return true;
    }
  }
  static final PriceBook EMPTY = new PriceBook(Map.of());
  private final Map<ItemKey, Price> labels = new HashMap<>();
  private record Base(String id, String name) {}
  private final Map<Base,List<Variant>> variants = new HashMap<>();
  private static final java.util.regex.Pattern SPACE = java.util.regex.Pattern.compile("[ \\t\\n\\r\\f\\x0B\\u00a0\\u202f]+");
  private static final java.util.regex.Pattern CODE = java.util.regex.Pattern.compile("[A-Za-z0-9]{16}");
  private static final java.util.regex.Pattern SIGNED = java.util.regex.Pattern.compile("Signiert von .+ am [0-9]{2}\\.[0-9]{2}\\.[0-9]{4}");

  private static boolean hasLetter(String s) {
    for (int i=0;i<s.length();i++) if (Character.isLetter(s.charAt(i))) return true;
    return false;
  }

  private static String spaces(String value) {
    return SPACE.matcher(value).replaceAll(" ").trim();
  }

  private static List<String> normalized(List<String> lines) {
    List<String> result = new ArrayList<>();
    for (String raw : lines) {
      String line = spaces(raw);
      if (line.isEmpty()) continue;
      boolean afterSignature = !result.isEmpty() && SIGNED.matcher(result.get(result.size()-1)).matches();
      if (ItemKey.SERIAL.matcher(line).matches() ||
          (afterSignature && CODE.matcher(line).matches() && hasLetter(line))) continue;
      result.add(line);
    }
    return result;
  }

  PriceBook(Map<ItemKey, Price> items) {
    items.forEach((key,price)->{
      boolean literal=true;
      for (String line:key.lore()) if (line.contains("{{")) { literal=false; break; }
      if (literal) labels.put(key,price);
      List<Field> fields=new ArrayList<>();
      for(String line:normalized(key.lore())) {
        Field field=Field.parse(line);
        if(field==null) throw new IllegalArgumentException("Invalid variant rule");
        fields.add(field);
      }
      variants.computeIfAbsent(new Base(key.id(),spaces(key.name())),k->new ArrayList<>()).add(new Variant(fields,price));
    });
  }

  Price lookup(ItemKey key) {
    Price found=labels.get(key);
    if(found!=null) return found;
    var candidates=variants.get(new Base(key.id(),spaces(key.name())));
    if(candidates==null) return null;
    var lore=normalized(key.lore());
    for(Variant v:candidates) {
      if(!v.matches(lore)) continue;
      if(found!=null) return null;
      found=v.price();
    }
    return found;
  }
}
