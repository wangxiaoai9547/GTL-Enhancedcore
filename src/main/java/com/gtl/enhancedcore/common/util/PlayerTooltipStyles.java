package com.gtl.enhancedcore.common.util;

import com.gregtechceu.gtceu.client.util.TooltipHelper;
import java.util.Objects;
import net.minecraft.network.chat.Component;

public final class PlayerTooltipStyles {
    private PlayerTooltipStyles() {}

    public static Component rainbow(String translationKey) {
        Objects.requireNonNull(translationKey, "translationKey");
        return Component.translatable(translationKey)
                .withStyle(style -> style.withColor(TooltipHelper.RAINBOW.getCurrent()));
    }
}
