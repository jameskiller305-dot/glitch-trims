package dev.glitchmace.trims;

import java.util.ArrayList;
import java.util.List;

import com.mojang.brigadier.Command;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import io.papermc.paper.command.brigadier.CommandSourceStack;
import io.papermc.paper.command.brigadier.Commands;
import io.papermc.paper.command.brigadier.argument.ArgumentTypes;
import io.papermc.paper.command.brigadier.argument.resolvers.selector.PlayerSelectorArgumentResolver;
import io.papermc.paper.plugin.lifecycle.event.types.LifecycleEvents;
import io.papermc.paper.registry.RegistryAccess;
import io.papermc.paper.registry.RegistryKey;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import org.bukkit.Bukkit;
import org.bukkit.NamespacedKey;
import org.bukkit.Tag;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.RecipeChoice;
import org.bukkit.inventory.SmithingTrimRecipe;
import org.bukkit.inventory.meta.trim.TrimPattern;
import org.bukkit.permissions.Permission;
import org.bukkit.permissions.PermissionDefault;
import org.bukkit.plugin.java.JavaPlugin;

public final class GlitchTrimsPlugin extends JavaPlugin {

    private static final String ADMIN_PERMISSION = "glitchtrims.admin";

    private AbilityManager abilities;
    private final List<NamespacedKey> recipeKeys = new ArrayList<>();

    @Override
    public void onEnable() {
        saveDefaultConfig();

        if (Bukkit.getPluginManager().getPermission(ADMIN_PERMISSION) == null) {
            Bukkit.getPluginManager().addPermission(
                    new Permission(ADMIN_PERMISSION, "Give glitch trim templates and reload the config", PermissionDefault.OP));
        }

        registerRecipes();

        abilities = new AbilityManager(this);
        abilities.start();
        Bukkit.getPluginManager().registerEvents(new TrimListener(abilities), this);

        getLifecycleManager().registerEventHandler(LifecycleEvents.COMMANDS, event -> {
            Commands commands = event.registrar();
            commands.register(buildCommand(), "Give glitch trim templates / reload config", List.of("gtrim"));
        });
    }

    @Override
    public void onDisable() {
        if (abilities != null) {
            abilities.stop();
        }
        for (NamespacedKey key : recipeKeys) {
            Bukkit.removeRecipe(key);
        }
        recipeKeys.clear();
    }

    // ------------------------------------------------------------------ smithing recipes

    private void registerRecipes() {
        var registry = RegistryAccess.registryAccess().getRegistry(RegistryKey.TRIM_PATTERN);
        for (GlitchTrim trim : GlitchTrim.values()) {
            TrimPattern pattern = registry.get(trim.patternKey());
            if (pattern == null) {
                getLogger().severe("Trim pattern " + trim.patternKey() + " is not registered; "
                        + trim.displayName + " cannot be applied at a smithing table.");
                continue;
            }
            NamespacedKey key = new NamespacedKey(this, "smithing_" + trim.id);
            SmithingTrimRecipe recipe = new SmithingTrimRecipe(
                    key,
                    new RecipeChoice.ExactChoice(TrimTemplates.create(trim, 1)),
                    new RecipeChoice.MaterialChoice(Tag.ITEMS_TRIMMABLE_ARMOR),
                    new RecipeChoice.MaterialChoice(Tag.ITEMS_TRIM_MATERIALS),
                    pattern);
            Bukkit.removeRecipe(key);
            if (Bukkit.addRecipe(recipe)) {
                recipeKeys.add(key);
            } else {
                getLogger().warning("Could not register the smithing recipe for " + trim.displayName);
            }
        }
    }

    // ------------------------------------------------------------------ /glitchtrim

    private com.mojang.brigadier.tree.LiteralCommandNode<CommandSourceStack> buildCommand() {
        LiteralArgumentBuilder<CommandSourceStack> give = Commands.literal("give");
        var player = Commands.argument("player", ArgumentTypes.player());

        for (GlitchTrim trim : GlitchTrim.values()) {
            player.then(Commands.literal(trim.id)
                    .executes(ctx -> give(ctx, trim, 1))
                    .then(Commands.argument("amount", IntegerArgumentType.integer(1, 64))
                            .executes(ctx -> give(ctx, trim, IntegerArgumentType.getInteger(ctx, "amount")))));
        }
        player.then(Commands.literal("all")
                .executes(ctx -> give(ctx, null, 1))
                .then(Commands.argument("amount", IntegerArgumentType.integer(1, 64))
                        .executes(ctx -> give(ctx, null, IntegerArgumentType.getInteger(ctx, "amount")))));
        give.then(player);

        return Commands.literal("glitchtrim")
                .requires(src -> src.getSender().hasPermission(ADMIN_PERMISSION))
                .then(give)
                .then(Commands.literal("reload").executes(ctx -> {
                    reloadConfig();
                    ctx.getSource().getSender().sendMessage(Component.text("GlitchTrims config reloaded.", NamedTextColor.GREEN));
                    return Command.SINGLE_SUCCESS;
                }))
                .build();
    }

    /** trim == null gives all four templates. */
    private int give(CommandContext<CommandSourceStack> ctx, GlitchTrim trim, int amount) throws CommandSyntaxException {
        List<Player> targets = ctx.getArgument("player", PlayerSelectorArgumentResolver.class).resolve(ctx.getSource());
        GlitchTrim[] which = trim == null ? GlitchTrim.values() : new GlitchTrim[] {trim};
        for (Player target : targets) {
            for (GlitchTrim t : which) {
                ItemStack stack = TrimTemplates.create(t, amount);
                target.getInventory().addItem(stack).values()
                        .forEach(left -> target.getWorld().dropItemNaturally(target.getLocation(), left));
            }
        }
        ctx.getSource().getSender().sendMessage(Component.text(
                "Gave " + (trim == null ? "all glitch templates" : trim.displayName + " template") + " x" + amount
                        + " to " + targets.size() + " player(s).", NamedTextColor.LIGHT_PURPLE));
        return Command.SINGLE_SUCCESS;
    }
}
