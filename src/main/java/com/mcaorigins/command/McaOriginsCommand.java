package com.mcaorigins.command;

import com.mcaorigins.config.McaOriginsConfig;
import com.mcaorigins.inheritance.OriginInheritanceData;
import com.mcaorigins.inheritance.OriginInheritanceEngine;
import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import io.github.apace100.origins.origin.Origin;
import io.github.apace100.origins.origin.OriginManager;
import net.conczin.mca.entity.VillagerEntityMCA;
import net.minecraft.command.argument.EntityArgumentType;
import net.minecraft.command.argument.IdentifierArgumentType;
import net.minecraft.entity.Entity;
import net.minecraft.server.command.CommandManager;
import net.minecraft.server.command.ServerCommandSource;
import net.minecraft.text.MutableText;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;
import net.minecraft.util.Identifier;

import java.util.List;
import java.util.Optional;
import java.util.Random;

public final class McaOriginsCommand {
    private McaOriginsCommand() {
    }

    public static void register(CommandDispatcher<ServerCommandSource> dispatcher) {
        dispatcher.register(CommandManager.literal("mcaorigins")
                .requires(source -> source.hasPermissionLevel(2))
                .then(CommandManager.literal("inspect")
                        .then(CommandManager.argument("target", EntityArgumentType.entity())
                                .executes(McaOriginsCommand::inspect)))
                .then(CommandManager.literal("set")
                        .then(CommandManager.argument("target", EntityArgumentType.entity())
                                .then(CommandManager.argument("origin", IdentifierArgumentType.identifier())
                                        .executes(McaOriginsCommand::setOrigin))))
                .then(CommandManager.literal("reroll")
                        .then(CommandManager.argument("target", EntityArgumentType.entity())
                                .executes(McaOriginsCommand::reroll)))
                .then(CommandManager.literal("reload")
                        .executes(ctx -> {
                            McaOriginsConfig.load();
                            ctx.getSource().sendFeedback(() -> Text.translatable(
                                    "command.mca_origins.reloaded",
                                    String.format("%.0f%%", McaOriginsConfig.get().originInheritanceChance),
                                    String.format("%.0f%%", McaOriginsConfig.get().powerInheritanceChance)
                            ).formatted(Formatting.GREEN), false);
                            return 1;
                        }))
        );
    }

    private static int inspect(CommandContext<ServerCommandSource> ctx) throws CommandSyntaxException {
        Entity entity = EntityArgumentType.getEntity(ctx, "target");
        if (!(entity instanceof VillagerEntityMCA villager)) {
            ctx.getSource().sendError(Text.translatable("command.mca_origins.not_villager"));
            return 0;
        }

        OriginInheritanceData data = OriginInheritanceEngine.getVillagerData(villager);
        if (!data.isInitialized()) {
            ctx.getSource().sendFeedback(() -> Text.translatable(
                    "command.mca_origins.no_origin_data", villager.getDisplayName()).formatted(Formatting.GRAY), false);
            return 1;
        }

        MutableText msg = Text.translatable("command.mca_origins.inspect_header",
                villager.getDisplayName(), OriginInheritanceEngine.formatOriginHeader(data));
        ctx.getSource().sendFeedback(() -> msg, false);

        List<Identifier> inherited = data.getInheritedPowers().stream()
                .filter(id -> !OriginInheritanceEngine.isTechnicalHelperPower(id))
                .toList();
        for (Identifier powerId : inherited) {
            ctx.getSource().sendFeedback(() -> Text.literal("  + ")
                    .formatted(Formatting.GREEN)
                    .append(OriginInheritanceEngine.getPowerDisplayName(powerId).copy().formatted(Formatting.GREEN))
                    .append(Text.literal(" (" + powerId + ")").formatted(Formatting.DARK_GRAY)), false);
        }

        List<Identifier> rejected = data.getRejectedPowers().stream()
                .filter(id -> !OriginInheritanceEngine.isTechnicalHelperPower(id))
                .toList();
        for (Identifier powerId : rejected) {
            ctx.getSource().sendFeedback(() -> Text.literal("  - ")
                    .formatted(Formatting.DARK_GRAY)
                    .append(OriginInheritanceEngine.getPowerDisplayName(powerId).copy().formatted(Formatting.GRAY))
                    .append(Text.literal(" (" + powerId + ")").formatted(Formatting.DARK_GRAY)), false);
        }

        return 1;
    }

    private static int setOrigin(CommandContext<ServerCommandSource> ctx) throws CommandSyntaxException {
        Entity entity = EntityArgumentType.getEntity(ctx, "target");
        if (!(entity instanceof VillagerEntityMCA villager)) {
            ctx.getSource().sendError(Text.translatable("command.mca_origins.not_villager"));
            return 0;
        }

        Identifier originId = IdentifierArgumentType.getIdentifier(ctx, "origin");
        Optional<Origin> originOpt = OriginManager.getOptional(originId);
        if (originOpt.isEmpty()) {
            ctx.getSource().sendError(Text.translatable("command.mca_origins.unknown_origin", originId.toString()));
            return 0;
        }

        Origin origin = originOpt.get();
        McaOriginsConfig config = McaOriginsConfig.get();
        OriginInheritanceData rolled;
        if (!OriginInheritanceEngine.isNonHumanOrigin(origin)) {
            rolled = OriginInheritanceData.human();
        } else {
            List<Identifier> pool = OriginInheritanceEngine.buildRollablePowerList(origin, config);
            rolled = OriginInheritanceEngine.rollPowersForSingleOrigin(
                    origin.getId(), pool, config.powerInheritanceChance, new Random());
        }

        OriginInheritanceEngine.applyToVillager(villager, rolled);
        ctx.getSource().sendFeedback(() -> Text.translatable(
                "command.mca_origins.set_success",
                villager.getDisplayName(),
                OriginInheritanceEngine.formatOriginHeader(rolled),
                rolled.getInheritedPowers().size()
        ).formatted(Formatting.AQUA), true);
        return 1;
    }

    private static int reroll(CommandContext<ServerCommandSource> ctx) throws CommandSyntaxException {
        Entity entity = EntityArgumentType.getEntity(ctx, "target");
        if (!(entity instanceof VillagerEntityMCA villager)) {
            ctx.getSource().sendError(Text.translatable("command.mca_origins.not_villager"));
            return 0;
        }

        OriginInheritanceData current = OriginInheritanceEngine.getVillagerData(villager);
        if (!current.isInitialized() || current.isHuman()) {
            ctx.getSource().sendError(Text.translatable("command.mca_origins.reroll_no_origin"));
            return 0;
        }

        Optional<Origin> originOpt = OriginManager.getOptional(current.getOriginId());
        if (originOpt.isEmpty()) {
            ctx.getSource().sendError(Text.translatable("command.mca_origins.unknown_origin", current.getOriginId().toString()));
            return 0;
        }

        McaOriginsConfig config = McaOriginsConfig.get();
        List<Identifier> pool = OriginInheritanceEngine.buildRollablePowerList(originOpt.get(), config);
        OriginInheritanceData rolled = OriginInheritanceEngine.rollPowersForSingleOrigin(
                originOpt.get().getId(), pool, config.powerInheritanceChance, new Random());

        OriginInheritanceEngine.applyToVillager(villager, rolled);
        ctx.getSource().sendFeedback(() -> Text.translatable(
                "command.mca_origins.set_success",
                villager.getDisplayName(),
                OriginInheritanceEngine.formatOriginHeader(rolled),
                rolled.getInheritedPowers().size()
        ).formatted(Formatting.AQUA), true);
        return 1;
    }
}
