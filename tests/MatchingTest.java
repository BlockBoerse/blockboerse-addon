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
    var item=new ItemKey("minecraft:spawner","Spawnei-Duplizierer",List.of("","Dupliziere ein Spawnei deiner Wahl mit Rechtsklick!","Achtung: Verzauberungen/Signierungen werden nicht übernommen!"));
    rules.put(item,price(77));
    var other=new PriceBook(rules);
    check(other.lookup(new ItemKey(item.id(),item.name(),List.of("Dupliziere  ein Spawnei deiner Wahl mit Rechtsklick!",item.lore().get(2)))).equals(price(77)));
    check(other.lookup(new ItemKey(item.id(),item.name(),List.of(item.lore().get(1),item.lore().get(2).replace("werden","werde"))))==null);
    var fx=new ItemKey("minecraft:yellow_stained_glass","Partikel-Effekt",List.of("Beam","Signiert von Test am 19.12.2024","Ende"));
    rules.put(fx,price(50));
    var fbook=new PriceBook(rules);
    for(String code:List.of("7e6pBGqtzcTBfhWW","AbCdEfGhIjKlMnOp"))
      check(fbook.lookup(new ItemKey(fx.id(),fx.name(),List.of("Beam","Signiert von Test am 19.12.2024",code,"","Ende"))).equals(price(50)));
    check(fbook.lookup(new ItemKey(fx.id(),fx.name(),List.of("Beam","Signiert von Test am 19.12.2024","1234567890123456","Ende")))==null);
    check(fbook.lookup(new ItemKey(fx.id(),fx.name(),List.of("Kegel","Signiert von Test am 19.12.2024","Ende")))==null);
    var one=new ItemKey("minecraft:stick","Wand",List.of("A","B"));
    var two=new ItemKey(one.id(),one.name(),List.of("A","","B"));
    var both=new PriceBook(Map.of(one,price(1),two,price(2)));
    check(both.lookup(one).equals(price(1)));
    check(both.lookup(two).equals(price(2)));
    check(both.lookup(new ItemKey(one.id()," Wand ",List.of("A","  ","B")))==null);
    check(both.lookup(new ItemKey(one.id(),one.name(),List.of("A","Stufe III","B")))==null);
    System.out.println("OK: BlockBoerse matching and price formatting");
  }
}
