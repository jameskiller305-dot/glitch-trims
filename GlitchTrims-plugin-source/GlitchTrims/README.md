# GlitchTrims (Paper 26.3+)

Four custom armor trims with abilities. Use together with the **GlitchMace resource pack**
(trim textures + animated smithing template icons).

## Build
Needs JDK 25 and access to `repo.papermc.io`.

    mvn package            # -> target/GlitchTrims-1.0.0.jar
    # or
    gradle build           # -> build/libs/GlitchTrims-1.0.0.jar

Drop the jar in `plugins/`, **restart** the server (new trim patterns are not picked up by /reload),
and make the resource pack required (`resource-pack=` in server.properties).

## Use
    /glitchtrim give <player> <reality_desync|corrupted_code|error_404|system_overload|all> [amount]
    /glitchtrim reload          (alias: /gtrim)   permission: glitchtrims.admin (default op)

Put a template + any trimmable armor + any trim material in a smithing table.
Abilities need `required-pieces` (default 4 = full set) worn pieces with the same glitch trim.

| Trim | Ability | Drawback |
|---|---|---|
| Reality Desync | every 10s, 15%: Invisibility 2s + Speed II 3s | 5% (same roll): Slowness II 2s |
| Corrupted Code | every 15s, 20%: nearby enemies get Weakness II + Slowness I 4s | you get Weakness I 2s |
| Error 404 | when damaged, 15%: teleport up to 5 blocks (20s cooldown) | Nausea 3s |
| System Overload | every 30s: Strength II + Resistance I 5s | Slowness II 4s afterwards |

All numbers are in `config.yml`.
