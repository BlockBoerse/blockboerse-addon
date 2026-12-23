package io.github.blockboerse;

import net.labymod.api.addon.AddonConfig;
import net.labymod.api.client.gui.screen.widget.widgets.input.SwitchWidget.SwitchSetting;
import net.labymod.api.configuration.loader.annotation.ConfigName;
import net.labymod.api.configuration.loader.property.ConfigProperty;

@ConfigName("settings")
public class PriceConfig extends AddonConfig {
  @SwitchSetting
  private final ConfigProperty<Boolean> enabled = new ConfigProperty<>(true);

  @SwitchSetting
  private final ConfigProperty<Boolean> showIcon = new ConfigProperty<>(true);

  @SwitchSetting
  private final ConfigProperty<Boolean> compactPrices = new ConfigProperty<>(false);

  @SwitchSetting
  private final ConfigProperty<Boolean> showLabel = new ConfigProperty<>(true);

  @SwitchSetting
  private final ConfigProperty<Boolean> stackPrice = new ConfigProperty<>(true);

  public ConfigProperty<Boolean> stackPrice() {
    return stackPrice;
  }

  public ConfigProperty<Boolean> showIcon() {
    return showIcon;
  }

  public ConfigProperty<Boolean> compactPrices() {
    return compactPrices;
  }

  public ConfigProperty<Boolean> showLabel() {
    return showLabel;
  }

  @Override
  public ConfigProperty<Boolean> enabled() {
    return enabled;
  }
}
