package dev.glitchmace.trims;

import java.util.ArrayList;
import java.util.List;

import io.papermc.paper.datacomponent.DataComponentTypes;
import io.papermc.paper.datacomponent.item.ItemLore;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.format.TextDecoration;
import org.bukkit.Material;
import org.bukkit.inventory.ItemStack;

/** Builds the custom smithing template items. */
public final class TrimTemplates {

    /**
     * Base item. Must not be an item used by a vanilla smithing recipe, otherwise the vanilla
     * recipe would also accept the template.
     */
    private static final Material BASE = Material.PAPER;

    private TrimTemplates() {
    }

    public static ItemStack create(GlitchTrim trim, int amount) {
        ItemStack item = ItemStack.of(BASE, amount);
        item.setData(DataComponentTypes.ITEM_MODEL, trim.modelKey());
        item.setData(DataComponentTypes.ITEM_NAME, Component.text(trim.displayName + " Armor Trim", trim.color())
                .decoration(TextDecoration.ITALIC, false));

        List<Component> lore = new ArrayList<>();
        lore.add(line("Smithing Template", NamedTextColor.GRAY));
        lore.add(Component.empty());
        lore.add(line("Applies to:", NamedTextColor.GRAY));
        lore.add(line(" Armor", NamedTextColor.BLUE));
        lore.add(line("Ingredients:", NamedTextColor.GRAY));
        lore.add(line(" Ingots & Crystals", NamedTextColor.BLUE));
        lore.add(Component.empty());
        NamedTextColor current = NamedTextColor.GRAY;
        for (String text : trim.loreLines) {
            if (text.startsWith("Ability")) {
                current = NamedTextColor.AQUA;
            } else if (text.startsWith("Drawback")) {
                current = NamedTextColor.RED;
            }
            lore.add(line(text, current));
        }
        item.setData(DataComponentTypes.LORE, ItemLore.lore(lore));
        return item;
    }

    private static Component line(String text, NamedTextColor color) {
        return Component.text(text, color).decoration(TextDecoration.ITALIC, false);
    }
}
