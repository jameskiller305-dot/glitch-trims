package dev.glitchmace.trims;

import io.papermc.paper.plugin.bootstrap.BootstrapContext;
import io.papermc.paper.plugin.bootstrap.PluginBootstrap;
import io.papermc.paper.registry.RegistryKey;
import io.papermc.paper.registry.TypedKey;
import io.papermc.paper.registry.event.RegistryEvents;

/** Registers the four custom trim patterns before the server finishes loading registries. */
public final class GlitchTrimsBootstrap implements PluginBootstrap {

    @Override
    public void bootstrap(BootstrapContext context) {
        context.getLifecycleManager().registerEventHandler(RegistryEvents.TRIM_PATTERN.compose().newHandler(event -> {
            for (GlitchTrim trim : GlitchTrim.values()) {
                event.registry().register(
                        TypedKey.create(RegistryKey.TRIM_PATTERN, trim.patternKey()),
                        builder -> builder
                                .assetId(trim.patternKey())
                                .description(trim.patternDescription())
                                .decal(false));
            }
        }));
    }
}
