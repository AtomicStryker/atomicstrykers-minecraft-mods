package atomicstryker.infernalmobs.common;

import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import net.minecraft.commands.CommandPermissionLevels;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.arguments.IntegerArgument;
import net.minecraft.commands.arguments.StringArgument;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import org.apache.logging.log4j.Level;

import java.util.Optional;

public class InfernalCommandSpawnInfernal {

    public static final LiteralArgumentBuilder<CommandSourceStack> BUILDER =
            Commands.literal("spawninfernal")
                    .requires(Commands.hasPermission(CommandPermissionLevels.LEVEL_ADMINS))
                    .then(Commands.argument("x", IntegerArgument.integer())
                            .then(Commands.argument("y", IntegerArgument.integer())
                                    .then(Commands.argument("z", IntegerArgument.integer())
                                            .then(Commands.argument("entClass", StringArgument.word())
                                                    .then(Commands.argument("modifiers", StringArgument.greedyString())
                                                            .executes((caller) -> {
                                                                execute(caller.getSource(), IntegerArgument.getInteger(caller, "x"), IntegerArgumentType.getInteger(caller, "y"), IntegerArgumentType.getInteger(caller, "z"), StringArgumentType.getString(caller, "entClass"), StringArgumentType.getString(caller, "modifiers"));
                                                                return 1;
                                                            }))))));

    private static void execute(CommandSourceStack source, int x, int y, int z, String entClassName, String modifiers) {

        Optional<EntityType<?>> chosenType = BuiltInRegistries.ENTITY_TYPE.getOptional(Identifier.parse(entClassName));
        if (chosenType.isEmpty() || chosenType.get().getCategory().isFriendly() || chosenType.get().getCategory().isPersistent()) {
            source.sendFailure(Component.literal("Invalid SpawnInfernal command, no Entity Resource [" + entClassName + "] known or noncombat entity type"));
            return;
        }

        LivingEntity mob = (LivingEntity) chosenType.get().create(source.getLevel(), EntitySpawnReason.COMMAND);
        if (mob == null) {
            source.sendFailure(Component.literal("Invalid SpawnInfernal command, failed to create [" + entClassName + "] instance in world"));
        }

        mob.setPos(x + 0.5, y + 0.5, z + 0.5);
        source.getLevel().addFreshEntity(mob);

        SidedCache.getInfernalMobs(mob.level()).remove(mob);
        InfernalMobsCore.instance().addEntityModifiersByString(mob, modifiers);
        MobModifier mod = InfernalMobsCore.getMobModifiers(mob);
        if (mod != null) {
            InfernalMobsCore.LOGGER.log(Level.INFO,
                    source.getTextName() + " spawned: " + InfernalMobsCore.getMobModifiers(mob).getLinkedModNameUntranslated() + " at [" + x + "|" + y + "|" + z + "]");
        } else {
            source.sendFailure(Component.literal("Error adding Infernal Modifier " + modifiers + " to mob " + mob));
        }
    }
}
