<!-- Thanks for contributing to MobTweaks! Delete any section or checklist line that doesn't apply. -->

## What this changes

<!-- What does this pull request do, and why? -->

Closes #<!-- issue number, if there is one -->

## Screenshots or video

<!-- For anything visible in game (new behavior, animations, textures): before and after. -->

## Testing

- [ ] `./gradlew build` passes for **26.2**
- [ ] Tried in game with `./gradlew runClient`: <!-- what you checked -->
- [ ] Tried with the feature's config toggle turned off: the mob behaves like vanilla again

## Checklist

- [ ] One change per pull request (unrelated fixes go in their own)
- [ ] New features have a config option in `MobTweaksConfig`, on the config screen, and in the README's config table
- [ ] Player-facing text is in `lang/en_us.json`, not written in the code, and uses American English
- [ ] Mobs are matched by registry id through `VanillaRefs` where possible, not by class (Mojang keeps moving entity classes)
- [ ] New or changed mixins, accessors and vanilla assumptions are listed in `COMPATIBILITY.md`
- [ ] Per-tick work is staggered or throttled (no world scans every tick for every mob)
- [ ] README features list, "How it works" table and test checklist updated if players will notice the change
- [ ] New sounds or art are licensed for use here and credited in the README
