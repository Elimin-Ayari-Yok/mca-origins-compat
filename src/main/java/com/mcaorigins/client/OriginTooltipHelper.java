package com.mcaorigins.client;

import com.mcaorigins.config.McaOriginsConfig;
import com.mcaorigins.inheritance.OriginInheritanceData;
import com.mcaorigins.inheritance.OriginInheritanceEngine;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;
import net.minecraft.util.Identifier;

import java.util.List;

public final class OriginTooltipHelper {
    private OriginTooltipHelper() {
    }

    public static void appendOriginTooltip(OriginInheritanceData data, List<Text> tooltip, boolean alwaysExpand) {
        if (data == null || !data.isInitialized()) {
            return;
        }

        tooltip.add(Text.translatable("tooltip.mca_origins.origin",
                OriginInheritanceEngine.formatOriginHeader(data)).formatted(Formatting.GRAY));

        if (data.isHuman()) {
            return;
        }

        List<Identifier> inherited = data.getInheritedPowers().stream()
                .filter(id -> !OriginInheritanceEngine.isTechnicalHelperPower(id))
                .toList();
        List<Identifier> rejected = data.getRejectedPowers().stream()
                .filter(id -> !OriginInheritanceEngine.isTechnicalHelperPower(id))
                .toList();

        boolean expanded = alwaysExpand || Screen.hasShiftDown();
        if (!expanded) {
            int total = inherited.size() + rejected.size();
            tooltip.add(Text.translatable("tooltip.mca_origins.powers_summary",
                    inherited.size(), total).formatted(Formatting.DARK_AQUA));
            tooltip.add(Text.translatable("tooltip.mca_origins.hold_shift")
                    .formatted(Formatting.DARK_GRAY, Formatting.ITALIC));
            return;
        }

        if (inherited.isEmpty()) {
            tooltip.add(Text.translatable("tooltip.mca_origins.no_inherited_powers")
                    .formatted(Formatting.DARK_GRAY));
        } else {
            for (Identifier powerId : inherited) {
                tooltip.add(Text.literal("  \u2714 ")
                        .formatted(Formatting.GREEN)
                        .append(OriginInheritanceEngine.getPowerDisplayName(powerId).copy().formatted(Formatting.GREEN)));
            }
        }

        if (McaOriginsConfig.get().showMissingPowersInTooltip && !rejected.isEmpty()) {
            for (Identifier powerId : rejected) {
                tooltip.add(Text.literal("  \u2718 ")
                        .formatted(Formatting.DARK_GRAY)
                        .append(OriginInheritanceEngine.getPowerDisplayName(powerId).copy()
                                .formatted(Formatting.DARK_GRAY, Formatting.STRIKETHROUGH)));
            }
        }
    }
}
