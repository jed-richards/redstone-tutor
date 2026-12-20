# Redstone Tutor

A client-only Fabric mod for Minecraft 26.4.1 that teaches redstone through real builds you keep in your world. Ghost blocks show where each piece goes, a short card explains what it does, and at the end the mod checks that the build actually works.

Status: early development. See [SPEC.md](SPEC.md) for the v1 plan.

Client-only: install it on your own game; it works in singleplayer and on a friend's LAN world without the host installing anything.

## Building

```sh
./gradlew build          # jar in build/libs/
./gradlew runClient      # dev client
```

Requires Java 25.
