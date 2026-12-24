package io.github.blockboerse;

import net.labymod.api.addon.LabyAddon;
import net.labymod.api.models.addon.annotation.AddonMain;

@AddonMain
public class PriceAddon extends LabyAddon<PriceConfig> {
  @Override
  protected void enable() {
    registerSettingCategory();
    registerCommand(new CopyItemCommand(this));
    labyAPI().hudWidgetRegistry().register(new PriceWidget(this));
  }

  @Override
  protected Class<PriceConfig> configurationClass() {
    return PriceConfig.class;
  }
}
