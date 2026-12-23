package io.github.blockboerse;

import java.math.BigDecimal;
import java.text.NumberFormat;
import java.util.Locale;
import java.util.function.Consumer;
import net.labymod.api.client.component.Component;
import net.labymod.api.client.component.format.NamedTextColor;
import net.labymod.api.client.gfx.pipeline.renderer.text.FontFlags;
import net.labymod.api.client.gui.hud.binding.dropzone.NamedHudWidgetDropzones;
import net.labymod.api.client.gui.hud.hudwidget.HudWidgetConfig;
import net.labymod.api.client.gui.hud.hudwidget.SimpleHudWidget;
import net.labymod.api.client.gui.hud.position.HudSize;
import net.labymod.api.client.gui.icon.Icon;
import net.labymod.api.client.gui.screen.ScreenContext;
import net.labymod.api.client.gui.screen.state.ScreenCanvas;
import net.labymod.api.client.resources.ResourceLocation;
import net.labymod.api.client.world.item.ItemStack;

public class PriceWidget extends SimpleHudWidget<HudWidgetConfig> {
  private static final PriceBook.Price PREVIEW_PRICE = PriceBook.Price.format(
      BigDecimal.valueOf(6400000), NumberFormat.getNumberInstance(Locale.GERMANY));
  private static final PriceBook.Price PREVIEW_STACK = PREVIEW_PRICE.forCount(2);
  private static final int ICON_SIZE = 12;
  private final Component unitCaption = caption("blockboerse.price");
  private final Component stackCaption = caption("blockboerse.stackPrice");

  private static Component caption(String key) {
    return Component.text("[", NamedTextColor.GRAY)
      .append(Component.translatable(key, NamedTextColor.GOLD))
      .append(Component.text("]", NamedTextColor.GRAY));
  }

  private final PriceAddon addon;
  private final PriceFeed feed = new PriceFeed();
  private final Consumer<String> reportError;
  private ItemStack previous;
  private PriceBook previousBook;
  private PriceBook.Price price;
  private PriceBook.Price total;

  PriceWidget(PriceAddon addon) {
    super("blockboerse_price", HudWidgetConfig.class);
    this.addon = addon;
    reportError = message -> addon.logger().warn("BlockBörse: {}", message);
    setIcon(Icon.texture(ResourceLocation.create("blockboerse", "logo.png")));
    bindDropzones(NamedHudWidgetDropzones.HOTBAR_STRIP_ABOVE);
  }

  @Override
  public void onTick(boolean editor) {
    if (editor) return;
    if (!addon.configuration().enabled().get()) {
      previous = null;
      price = null;
      total = null;
      return;
    }
    PriceBook book = feed.poll("https://blockboerse.github.io/blockboerse-data/prices.json", reportError);
    var player = labyAPI.minecraft().getClientPlayer();
    ItemStack held = player == null ? null : player.getMainHandItemStack();
    if (held == null || held.isAir() || held.getSize() < 1 || book == PriceBook.EMPTY) {
      previous = null;
      price = null;
      total = null;
      return;
    }
    if (book == previousBook && previous != null && held.getSize() == previous.getSize() && held.matches(previous)) return;
    previousBook = book;
    previous = held.copy();
    PriceBook.ItemKey key = HeldItem.identify(held);
    price = key == null ? null : book.lookup(key);
    total = price == null ? null : price.forCount(held.getSize());
  }

  @Override
  public boolean isVisibleInGame() {
    return price != null && addon.configuration().enabled().get();
  }

  @Override
  public void render(RenderPhase phase, ScreenContext context, boolean editor, HudSize size) {
    PriceConfig options = addon.configuration();
    boolean stack = options.stackPrice().get() && (editor || (previous != null && previous.getSize() > 1));
    PriceBook.Price displayed = stack ? total : price;
    if (editor) displayed = stack ? PREVIEW_STACK : PREVIEW_PRICE;
    Component caption = stack ? stackCaption : unitCaption;
    if (displayed == null) {
      if (phase == RenderPhase.UPDATE_SIZE) size.set(0, 0);
      return;
    }

    boolean icon = options.showIcon().get();
    String label = options.compactPrices().get() ? displayed.compact() : displayed.full();
    boolean withLabel = options.showLabel().get();
    ScreenCanvas canvas = context.canvas();

    int textX = icon ? ICON_SIZE + 2 : 0;
    float priceX = textX + (withLabel ? (float) Math.ceil(canvas.getTextWidth(caption)) + 3 : 0);
    float lineHeight = (float) Math.ceil(canvas.getLineHeight());
    float height = Math.max(lineHeight, icon ? ICON_SIZE : 0) + 1;
    if (phase == RenderPhase.UPDATE_SIZE) {
      size.set(priceX + (float) Math.ceil(canvas.getTextWidth(label)) + 1, height);
      return;
    }

    if (icon) drawIcon(context, editor, (int) ((height - ICON_SIZE) / 2));
    float textY = (float) Math.ceil((height - lineHeight) / 2);
    if (withLabel) canvas.submitComponent(caption, textX, textY, 0xFFFFFFFF, FontFlags.SHADOW);
    canvas.submitText(label, priceX, textY, 0xFFFFFFFF, FontFlags.SHADOW);
  }

  private void drawIcon(ScreenContext context, boolean editor, int y) {
    if (editor) {
      context.canvas().submitIcon(getIcon(), 0, y, ICON_SIZE, ICON_SIZE);
      return;
    }

    context.pushStack();
    try {
      context.translate(0, y, 0);
      context.scale(ICON_SIZE / 16F, ICON_SIZE / 16F);
      context.canvas().submitItem(previous, 0, 0, false);
    } finally {
      context.popStack();
    }
  }
}
