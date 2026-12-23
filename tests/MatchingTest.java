package io.github.blockboerse;
import java.math.BigDecimal;
import java.text.NumberFormat;
import java.util.*;
import io.github.blockboerse.PriceBook.*;

public class MatchingTest {
  static ItemKey ball(String count) {
    return new ItemKey("minecraft:player_head","Sammelball",
      List.of("Typ: Zombie","Anzahl: "+count,"Verbleibende Haltbarkeit: 499"));
  }
  static Price price(int n) {
    return Price.format(BigDecimal.valueOf(n),NumberFormat.getNumberInstance(Locale.GERMANY));
  }
  static void check(boolean ok) {
    if(!ok) throw new AssertionError();
  }
  public static void main(String[] args) {
    var rules=new HashMap<ItemKey,Price>();
    var shoes=new ItemKey("minecraft:diamond_boots","Rypex Sneakers",
      List.of("","Diese Schuhe haben keinen Fall-Schaden-Bug! #Bugfrei","Signiert von RypexYT am 11.07.2020"));
    rules.put(shoes,price(7700));
    rules.put(new ItemKey("minecraft:player_head","Sammelball",
      List.of("Typ: {{text}}","Anzahl: {{zahl}}/1000","Verbleibende Haltbarkeit: {{250-500}}")),price(5000));
    rules.put(new ItemKey("minecraft:diamond","Upgrade",List.of("Stufe II")),price(100));
    var book=new PriceBook(rules);
    check(book.lookup(shoes).full().equals("7.700 $"));
    check(book.lookup(shoes).forCount(2).compact().equals("15.4K $"));
    check(book.lookup(new ItemKey(shoes.id(),shoes.name(),List.of()))==null);
    check(book.lookup(ball("0/1000")).equals(price(5000)));
    check(book.lookup(ball("1/1000")).equals(price(5000)));
    check(book.lookup(ball("1/500"))==null);
    check(book.lookup(ball("x/1000"))==null);
    for(String serial:List.of("7e6pBGqtzcTBfhWW","abcd1234abcd1234"))
      check(book.lookup(new ItemKey("minecraft:diamond","Upgrade",List.of("Stufe II",serial))).equals(price(100)));
    rules.put(ball("{{0-10}}/1000"),price(900));
    check(new PriceBook(rules).lookup(ball("1/1000"))==null);
    rules.put(ball("1/1000"),price(1000));
    check(new PriceBook(rules).lookup(ball("1/1000")).equals(price(1000)));
    System.out.println("OK: BlockBoerse matching and price formatting");
  }
}
