package dev.glitchmace.trims;

import java.util.List;
import java.util.Optional;

import net.kyori.adventure.key.Key;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.TextColor;

/** The four glitch trim patterns. */
public enum GlitchTrim {
    REALITY_DESYNC("reality_desync", "reality-desync", "Reality Desync", 0xB45CFF, List.of(
            "Ability: now and then you flicker out of sight",
            "and surge forward with speed.",
            "Drawback: sometimes you lag behind.")),
    CORRUPTED_CODE("corrupted_code", "corrupted-code", "Corrupted Code", 0x00E5FF, List.of(
            "Ability: now and then nearby enemies are",
            "weakened and slowed.",
            "Drawback: the corruption weakens you too.")),
    ERROR_404("error_404", "error-404", "Error 404", 0xFF4DDB, List.of(
            "Ability: when hurt you may blink away.",
            "Drawback: the jump leaves you nauseous.")),
    SYSTEM_OVERLOAD("system_overload", "system-overload", "System Overload", 0x5CFFE6, List.of(
            "Ability: periodically surge with strength",
            "and resistance.",
            "Drawback: the crash leaves you slowed."));

    public static final String NAMESPACE = "glitchmace";

    public final String id;
    public final String configKey;
    public final String displayName;
    public final int rgb;
    public final List<String> loreLines;

    GlitchTrim(String id, String configKey, String displayName, int rgb, List<String> loreLines) {
        this.id = id;
        this.configKey = configKey;
        this.displayName = displayName;
        this.rgb = rgb;
        this.loreLines = loreLines;
    }

    public TextColor color() {
        return TextColor.color(rgb);
    }

    /** Key of the trim pattern in the trim_pattern registry (also the resource pack asset id). */
    public Key patternKey() {
        return Key.key(NAMESPACE, id);
    }

    /** Item model used by the smithing template item (provided by the resource pack). */
    public Key modelKey() {
        return Key.key(NAMESPACE, id + "_template");
    }

    public Component patternDescription() {
        return Component.translatable()
                .key("trim_pattern." + NAMESPACE + "." + id)
                .fallback(displayName + " Armor Trim")
                .color(color())
                .build();
    }

    public static Optional<GlitchTrim> fromKey(Key key) {
        if (!NAMESPACE.equals(key.namespace())) {
            return Optional.empty();
        }
        for (GlitchTrim t : values()) {
            if (t.id.equals(key.value())) {
                return Optional.of(t);
            }
        }
        return Optional.empty();
    }

    public static Optional<GlitchTrim> fromId(String id) {
        for (GlitchTrim t : values()) {
            if (t.id.equalsIgnoreCase(id)) {
                return Optional.of(t);
            }
        }
        return Optional.empty();
    }
}
