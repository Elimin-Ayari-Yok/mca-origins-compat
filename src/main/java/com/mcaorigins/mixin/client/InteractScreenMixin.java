package com.mcaorigins.mixin.client;

import com.mcaorigins.client.OriginTooltipHelper;
import com.mcaorigins.config.McaOriginsConfig;
import com.mcaorigins.inheritance.OriginInheritanceData;
import com.mcaorigins.inheritance.OriginInheritanceEngine;
import net.conczin.mca.client.gui.InteractScreen;
import net.conczin.mca.entity.VillagerEntityMCA;
import net.conczin.mca.entity.VillagerLike;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.text.MutableText;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;
import net.minecraft.util.Identifier;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.ArrayList;
import java.util.List;

@Mixin(InteractScreen.class)
public abstract class InteractScreenMixin extends Screen {
    @Shadow
    @Final
    private VillagerLike<?> villager;

    protected InteractScreenMixin(Text title) {
        super(title);
    }

    @Inject(method = "render", at = @At("TAIL"))
    private void mcaOrigins$renderOriginPanel(DrawContext context, int mouseX, int mouseY, float delta, CallbackInfo ci) {
        if (!McaOriginsConfig.get().showOriginInInteractScreen) {
            return;
        }
        if (!(this.villager instanceof VillagerEntityMCA villagerEntity)) {
            return;
        }

        OriginInheritanceData data = OriginInheritanceEngine.getVillagerData(villagerEntity);
        if (!data.isInitialized()) {
            return;
        }

        List<Identifier> inherited = data.getInheritedPowers().stream()
                .filter(id -> !OriginInheritanceEngine.isTechnicalHelperPower(id))
                .toList();
        List<Identifier> rejected = data.getRejectedPowers().stream()
                .filter(id -> !OriginInheritanceEngine.isTechnicalHelperPower(id))
                .toList();

        List<Text> displayLines = new ArrayList<>();

        MutableText header = Text.translatable("gui.mca_origins.origin_badge",
                OriginInheritanceEngine.formatOriginHeader(data)).formatted(Formatting.WHITE);
        int totalPowers = inherited.size() + rejected.size();
        if (!data.isHuman() && totalPowers > 0) {
            header.append(Text.literal(" (" + inherited.size() + "/" + totalPowers + ")")
                    .formatted(Formatting.GRAY));
        }
        displayLines.add(header);

        if (!data.isHuman()) {
            int maxPowerLines = 10;
            int shown = 0;
            for (Identifier powerId : inherited) {
                if (shown >= maxPowerLines) {
                    break;
                }
                displayLines.add(Text.literal("\u2714 ")
                        .formatted(Formatting.GREEN)
                        .append(OriginInheritanceEngine.getPowerDisplayName(powerId).copy().formatted(Formatting.GREEN)));
                shown++;
            }
            if (McaOriginsConfig.get().showMissingPowersInTooltip) {
                for (Identifier powerId : rejected) {
                    if (shown >= maxPowerLines) {
                        break;
                    }
                    displayLines.add(Text.literal("\u2718 ")
                            .formatted(Formatting.DARK_GRAY)
                            .append(OriginInheritanceEngine.getPowerDisplayName(powerId).copy()
                                    .formatted(Formatting.DARK_GRAY, Formatting.STRIKETHROUGH)));
                    shown++;
                }
            }
            int remaining = (inherited.size() + (McaOriginsConfig.get().showMissingPowersInTooltip ? rejected.size() : 0)) - shown;
            if (remaining > 0) {
                displayLines.add(Text.translatable("gui.mca_origins.more_powers", remaining)
                        .formatted(Formatting.GRAY, Formatting.ITALIC));
            }
        }

        int paddingX = 7;
        int paddingY = 5;
        int lineHeight = this.textRenderer.fontHeight + 2;

        int maxTextWidth = 0;
        for (Text line : displayLines) {
            maxTextWidth = Math.max(maxTextWidth, this.textRenderer.getWidth(line));
        }

        int boxWidth = maxTextWidth + paddingX * 2;
        int boxHeight = paddingY * 2 + displayLines.size() * lineHeight - 2 + (displayLines.size() > 1 ? 4 : 0);

        // Place in bottom-left corner where MCA draws no widgets or info icons
        int boxX = 10;
        int boxY = Math.max(175, this.height - boxHeight - 10);

        // Sleek MCA-matching dark translucent card with purple/slate border
        context.fill(boxX, boxY, boxX + boxWidth, boxY + boxHeight, 0xCC100B1A);
        int borderColor = data.isHuman() ? 0xFF666677 : 0xFFAA55FF;
        context.drawBorder(boxX, boxY, boxWidth, boxHeight, borderColor);

        int y = boxY + paddingY;
        for (int i = 0; i < displayLines.size(); i++) {
            context.drawTextWithShadow(this.textRenderer, displayLines.get(i), boxX + paddingX, y, 0xFFFFFF);
            y += lineHeight;
            if (i == 0 && displayLines.size() > 1) {
                // Subtle divider line under the Origin header
                context.fill(boxX + paddingX, y - 1, boxX + boxWidth - paddingX, y, 0x66AA55FF);
                y += 4;
            }
        }

        // Full hover tooltip if mouse hovers over the card
        boolean hovered = mouseX >= boxX && mouseX <= boxX + boxWidth
                && mouseY >= boxY && mouseY <= boxY + boxHeight;
        if (hovered && !data.isHuman()) {
            List<Text> tooltipLines = new ArrayList<>();
            OriginTooltipHelper.appendOriginTooltip(data, tooltipLines, true);
            context.drawTooltip(this.textRenderer, tooltipLines, mouseX, mouseY);
        }
    }
}
