# MobTweaks

A Fabric mod for Minecraft **26.2** with small, vanilla-friendly mob changes:

- **Pig litters:** breeding two pigs gives 2–4 piglets instead of one, and so does wild pigs breeding on their own. Breeding XP, the parents' cooldown and the stats and advancements still happen once, as in vanilla. Each piglet gets its pig variant the vanilla way.
- **No wool from dead sheep:** a killed sheep drops only mutton. Shearing still gives wool, in every color. This also works if a data pack changes the sheep loot tables.
- **Wild cats:** cats spawn naturally in overworld land biomes, not just in villages and swamp huts. Oceans, rivers, mushroom fields and the deep dark are left out, and caves are blocked by a sky-light check. Cat variants still come from vanilla's spawn rules. Untamed cats despawn when no player is near, as they do in vanilla, so tame one to keep it.
- **Kittens follow their mother:** a kitten adopts the nearest adult cat as its mother (one of its parents if it was bred) and stays close to her until it grows up. It trots back when it strays more than 5 blocks, sits beside her when she sits on a chest or furnace, curls up with her on a bed, and joins in when she hunts a rabbit, chicken or baby turtle. A tamed kitten told to sit still stays put.

- **Creepers spare your items:** creeper explosions still break blocks, but items lying on the ground survive. TNT and other explosions are unchanged.
- **Creeper chain reactions:** a creeper caught in another creeper's blast lights its own fuse instead of taking damage, so groups of creepers go off one after another. Only creeper blasts start a chain.
- **Passive endermen:** looking at an enderman no longer makes it angry. Hit one and it still fights back.
- **No friendly fire for pets:** your own attacks, arrows and potions can't hurt your tamed animals, including tamed horses and llamas. An option lets you still hurt them while sneaking.
- **Calamari:** squid and glow squid drop 1–2 raw calamari (more with Looting), or cooked calamari if they die on fire or to Fire Aspect. Cook it in a furnace, smoker or on a campfire. Raw calamari is worth as much as raw cod, cooked as much as cooked salmon. Both are in the creative Food & Drinks tab, and they're tagged as raw and cooked fish (`c:foods/raw_fish`, `c:foods/cooked_fish`) for other mods.
- **More ink sacs:** squid drop 2 more ink sacs (glow squid, glow ink sacs), so vanilla's 1-3 becomes 3-5. Looting still adds on top.
- **Squid ink clouds:** a squid hurt in water leaves a cloud of ink for 3 seconds. Players inside are blinded, and mobs inside the cloud, or hunting something inside it, lose their target. Hitting a squid at arm's length inks you.
- **Glow ink flares:** a hurt glow squid lets out glowing ink instead, and every mob within 12 blocks glows for 5 seconds, visible through walls. In a dark cave, that's a flare that shows what's around you.
- **Jet escape:** a hurt squid shoots away from its attacker in three strong pulses, then goes back to drifting. Hunting squid means cornering them or catching them between pulses.
- **Squid migrate:** like real squid, squid stay near the bottom by day and rise toward the surface at night, so squid hunting is a night job. Glow squid stay in their dark water.
- **Squid breeding:** feed two adult squid (or two glow squid) raw cod and they swim together and have a baby. Fed and bred squid don't despawn, so you can keep a squid pen for ink and calamari, fed by your fish ponds.

- **Cave spiders in the wild:** cave spiders spawn naturally, rarely, deep underground (Y 0 and below by default), not only from mineshaft spawners. Vanilla monster rules still apply, such as darkness and the mob cap.
- **Re-heading snow golems:** use a carved pumpkin on a sheared snow golem to give it its head back.
- **Snow golem snowballs hurt:** snowballs thrown by snow golems deal 1 heart of damage to hostile mobs. Players' snowballs stay harmless, and golem snowballs never hurt players, villagers or pets.
- **Guano:** roosting bats occasionally drop guano (about once every 10 minutes per bat), which piles up under their roosts. Killed bats sometimes drop one too. Use it like bone meal on a 3×3 area, craft 2 guano + 1 coal or charcoal into gunpowder, or craft 1 guano into brown dye.
- **Bats flee danger:** when a hostile mob comes within 8 blocks, bats wake up and fly away from it. A sudden scatter of bats in a cave warns you something is lurking.
- **Molting chickens:** adult chickens shed a feather every 10–20 minutes, so a small coop keeps you in feathers for arrows and book and quills without killing chickens.
- **Witch covens:** witches support the monsters around them. Every 3 seconds at most, a witch throws a splash potion at something within 8 blocks that it can see. A hurt witch comes first: Healing if she's low, Regeneration otherwise (and Regeneration instead of Healing if undead are close enough to be splashed, since Healing hurts them). Otherwise she throws Strength at another hostile monster that's in a fight, so zombies, spiders and the like hit harder; witches never heal other monsters, and creepers and archers are skipped. Take the witch out first, or break her line of sight. The splash hits you too if you're standing next to her target, Strength included.
- **Outer island shulkers:** a few shulkers generate on the outer End islands, sitting on end stone near chorus groves (about one in every six highland or midland chunks), not only inside End cities. A risky early source of shells for your first shulker box. New chunks only.
- **Iron golem ground slam:** when 3 or more hostile mobs crowd around an iron golem, it stops, heaves both arms over its head and smashes them into the ground: every hostile mob within 4 blocks takes 3 damage and is thrown back several blocks. 5-second cooldown. Golems hold up far better against hordes and spiderling broods. Players, pets and animals are never hit.
- **Slimes regroup in a fight:** small and medium slimes that are fighting you pair up with the nearest slime of the same size within 8 blocks. The pair call out with a squelch, leave a dripping trail and hop straight at each other. When they touch they start to fuse: for 4 seconds they press together and quiver while a bridge of slime thickens between them and the squelching rises in pitch, then they become one slime of the next size (two small make a medium, two medium make a large). Hit either one during the fuse and the bridge snaps: they spring apart and won't try again for 10 seconds. Kill one before they meet and the other goes back to fighting. Fresh pieces wait 2 seconds before regrouping, and a pair that can't meet in 10 seconds gives up. Calm slimes never merge.
- **Slime ranching:** feed slimeballs to a slime to grow it: 2 take a small slime to medium, 4 more take it to large. A slime that reaches large by feeding, or a large slime you feed a slimeball, is well fed for 10 minutes and gives off happy particles. A well-fed large slime buds off its first small slime after 1–2 minutes and another every 3–5 minutes after that, as long as there are fewer than 12 slimes within 8 blocks (wild slimes count too). Once its 10 minutes run out, feed it again to keep it going; while it's still well fed and already trusts you, it refuses more slimeballs with a puff of smoke, so none go to waste. Fed slimes and buds don't despawn, so you can farm slimes anywhere, not just in slime chunks and swamps. Magma cubes aren't affected.
- **Slime trust:** slimes grow fond of whoever feeds them. Each slimeball shows hearts and calms the slime toward you for a while (15 seconds after the first, 30 after the second), so you can get close enough to keep feeding, and the third wins its trust for good with a burst of hearts. Like fox kits trusting the players who bred them, a slime that buds off a ranch slime trusts everyone who fed its parent, from birth. A slime that trusts you never targets you and never hurts you, even on contact. Each slime has its own list, so in multiplayer your pen is friendly to you but not to visitors. Trust carries through merging (the merged slime trusts everyone either one did) and splitting (the pieces keep it). Hit a slime and it forgets any fondness or trust it had for you, turns on you, and its future buds won't trust you either.
- **Slimes on leads:** a slime that trusts you can be put on a lead, so you can lead slimes into a pen or tie them to a fence. Slimes that don't trust you refuse the lead.
- **Slime sizes:** each slime size has its own size setting, hitbox included. By default large slimes are 85% of their vanilla size, so they fit pens and caves a little better, and small and medium slimes are unchanged.
- **Guaranteed slimeball:** small slimes always drop at least one slimeball, instead of vanilla's 0–2, so slime farms and ranches never come up empty. Looting still raises the maximum.
- **Slimes hop in sync:** calm slimes gradually fall into step with the slimes around them, like fireflies syncing their flashes, until a whole group bounces in unison.
- **Slimes greet you:** slimes that trust you hop over with a happy squelch and a heart when you come back after 30 seconds away, and follow you while you hold slimeballs, the way animals follow food. Herd a pen without leads.
- **Slimes sleep at night:** calm slimes doze off one by one after dark, stop hopping, and a bubble pops above them now and then. A sleeping slime notices nothing, so you can sneak past a sleeping colony; it wakes with a start if you come within 4 blocks (1.5 if sneaking), hit it, or at dawn, then stays awake for 20 seconds.
- **Slimes call and answer:** now and then a calm slime squelches and others nearby answer a moment later at their own pitch, small ones high and large ones low, so a colony sounds like it's talking.
- **No slime duplication:** a slime made by merging or grown by feeding splits into exactly 2 pieces when it dies, not vanilla's 2–4, and its pieces do the same. Merging and killing can't multiply slimes, and growing a slime to kill it gives back fewer slimeballs than it cost. Natural slimes and budded slimes split as usual.
- **Predators don't hunt prey to extinction:** wild wolves, foxes and polar bears stop hunting a species when only 3 or fewer are left within 32 blocks, never hunt babies, and stay full for 5 minutes after a kill. Tamed wolves and self-defense are unchanged.
- **Slow natural breeding:** wild adult animals occasionally have a baby on their own, about once every 20 minutes per animal. They need a partner of the same species within 8 blocks, and fewer than 8 of their species within 16 blocks, which keeps it out of packed farm pens. Tamed animals and egg-layers (turtles, frogs, sniffers) are left out. Data packs can exclude more species with the `#mobtweaks:no_natural_breeding` entity tag. Wild pigs have litters too, following the pig litter settings.
- **Smaller spiders:** adult spiders are 80% of vanilla size.
- **Baby spiders (spiderlings):** tiny spiders, 35% of vanilla size, with 1.5 hearts and a weaker bite, but quicker. They grow into regular spiders after 16–24 minutes of play nearby (20 by default, varying a little per spiderling) and drop no loot. They come from:
  - **Spider egg sacs,** a new block found on dark cave floors below Y 40 and on mineshaft corridor floors under cobwebs. A sac hatches 3–5 spiderlings when you come within 4 blocks, break it, or blow it up. Silk Touch picks it up safely.
  - **Mother spiders:** 10% of naturally spawned spiders bring a brood of 2–3 spiderlings.
  - **Spawn eggs:** using a spider spawn egg on a spider spawns a spiderling, like baby zombies. The egg's custom name carries over.
  - **Bursting broods:** rarely (5% by default), an adult spider you kill bursts open in a puff of silk and releases 3–5 spiderlings.
- **Polar bears breed with fish:** feed two adult polar bears raw cod or salmon and they have a cub. Feeding cubs speeds up their growth, like other animals. The food list is the `#mobtweaks:polar_bear_food` item tag, so data packs can change it. Wild polar bears also breed on their own through natural breeding.
- **Silverfish scales and the Potion of Haste:** silverfish killed by a player drop a silverfish scale 20% of the time (more with Looting). Brew an Awkward Potion with a scale for a Potion of Haste (3:00), add redstone for 8:00 or glowstone for Haste II (1:30). Splash, lingering and tipped-arrow versions work too. Vanilla has no Haste potion, so windswept hills (full of infested stone) and strongholds become places worth hunting silverfish.
- **Light-shy silverfish:** silverfish in torchlight (block light 8 or more) dig into the nearest stone or run for the dark, and won't attack anyone standing in the light. Silverfish woken in a lit stronghold room dig straight back into the walls instead of swarming you, so lighting up actually protects you.
- **Smaller silverfish:** silverfish are 85% of their vanilla size, hitbox included, so they read more like insects.
- **Darting silverfish:** silverfish move in quick bursts with short stops in between, like real ones, instead of a steady walk.
- **Damp homes:** infested stone is more common in dripstone and lush caves, and silverfish hiding from light pick stone next to water. Wet caves are where silverfish ambush you; dry, lit tunnels stay calmer.
- **Sturdier adult zombies:** adult zombies, husks, drowned and zombie villagers take 30% less knockback, so you can't keep them at bay just by swinging. Babies keep vanilla knockback. It uses the same knockback-resistance attribute as netherite armor and stacks with it the vanilla way. Data packs can change which mobs count with the `#mobtweaks:knockback_resistant_zombies` entity tag.
- **Spiders web you:** in a fight, spiders and cave spiders (not spiderlings) spit webs from 3 to 10 blocks away with line of sight. The spider stops and hisses, then half a second later a strand of silk flies to where you were standing and a cobweb lands with a burst of silk. Move after the hiss and it misses you. Never on Easy; about every 12–16 seconds per spider on Normal and every 8–12 on Hard. Webs last 5 seconds; shears, swords and water clear them sooner.
- **Skeletons keep their distance:** when you close within 5 blocks, archer skeletons, strays and bogged back off to bow range, then start shooting again. A cornered skeleton keeps fighting. Off on Easy; on Hard they're ready to retreat again sooner. Data packs can change which mobs do this with `#mobtweaks:retreating_skeletons`.
- **Prey reacts to predators:** when any mob starts hunting a wild animal (a wolf after a sheep, a fox after a rabbit, a zombie after a baby turtle), the animal bolts immediately instead of waiting to be bitten, and others of its kind within 8 blocks scatter too. Foxes are extra alert: they notice a hunter from 24 blocks (16 for other animals) and run faster. Chickens also avoid foxes on sight within 8 blocks, but not sleeping ones; data packs can add more chicken threats, such as ocelots, with `#mobtweaks:scares_chickens`. Pets, hostile animals like hoglins, and brain-driven animals (goats, axolotls, frogs, camels, armadillos, sniffers) are left out.
- **Wolf packs:**
  - **Leaders:** wild wolves near each other form a pack and elect a leader. It's bigger, with +12 health and +1 attack, and stays a leader across saves. Packmates follow it as it roams.
  - **Kill the leader, break the pack:** when a leader dies, the rest stop fighting and scatter for 2 minutes, then regroup under a new leader.
  - **Pack hunts:** when one wolf picks a target, the pack joins, and wolves behind the lead attacker swing out to flank. Tamed wolves flank too when they fight alongside you.
  - **Night raids:** at night, a pack of 3 or more goes after bigger prey that lone wolves ignore: cows, mooshrooms, pigs, goats, horses, donkeys and mules (`#mobtweaks:pack_prey`). Tamed or owned animals are left alone, and the predator rules still apply.
  - **Howling:** at night, a leader howls now and then, audible from about 64 blocks, and the pack regroups on it.
- **Predators eat their kills:** an animal killed by a wild wolf, fox or polar bear drops nothing, because the predator ate it. Losing livestock to a raid costs you the meat and leather. Kills by your tamed wolves drop normally, so they work as hunting dogs.
- **Llamas guard livestock:** wild wolves and foxes won't target animals within 12 blocks of an adult llama. When one tries, the llama spits at it, and the predator (and its pack) runs from the llama. Vanilla llamas already spit at wolves, but hunting wolves ignore them and the sheep still die; now a llama in the pen protects it. Riders are protected too: a wild wolf can't target you while you ride an adult llama. Hit one from the saddle and, instead of fleeing and coming back angry, it drops its anger and keeps running from the llama.
- **Truffle pigs:** adult pigs standing on dirt, grass, podzol or moss in forests occasionally root up a **truffle**, with a snuffle and a spray of soil. Dark forests, pale gardens and old-growth taigas are the richest grounds. Lead or tempt a pig through the woods to go truffle hunting. Truffles are edible, and Awkward Potion + Truffle brews vanilla's **Potion of Luck** (better fishing catches and loot), which you can't otherwise brew in survival. Soil and biomes are the `#mobtweaks:truffle_soil` and `#mobtweaks:truffle_rich` tags.
- **Drowned drag you under:** when an adult drowned hits you in melee while you're swimming, it may grab hold and pull you down for a few seconds. Hit it to break free (you kick toward the surface), or get out of the water. Easy 25% chance / 2 s hold, Normal 50% / 3 s, Hard 75% / 4 s. **Conduit Power** or **Dolphin's Grace** halves the hold. You can't be grabbed in a boat or by a thrown trident, each drowned grabs at most once every 10 seconds, and only one drowned can hold you at a time. Turn it off with `drowned.dragUnder`.
- **More trident drops:** drowned holding a trident drop it 15% of the time instead of 8.5% (Looting still adds more). Applies to drowned already in your world too. How often they spawn with tridents is unchanged.
- **Smarter phantoms:** phantoms only dive when they can see you, call the dive off if their view is blocked or they hit a wall, and climb or turn away from terrain (hills, trees, End islands) while circling. Phantoms hunting the same player circle together and take turns: one dives at a time (two in a flock of four or more) while the others wait. Within 64 blocks they switch to players flying with an elytra and dive from above. However you're moving (sprinting, riding, boating or flying), they chase faster the faster you go and aim where you're heading. Blocking a swoop with a shield staggers the phantom for 2 seconds so you can hit back. Phantoms won't dive at you while you stand in bright block light (level 10+ by default: within about 4 blocks of a torch or 5 of a lantern) and break off a dive if you step into it; they circle and screech instead. As in vanilla, they won't dive near cats.
- **Phantoms perch by day:** at dawn, phantoms give up the hunt and fly in under cliff overhangs, cave mouths and the undersides of floating islands and hang there upside down asleep, instead of burning: wings folded (no wing trail or flapping sound), eyes closed and not glowing, tail swaying slowly, and silent. Flocks roost together. Perched phantoms ignore you, but hit one or come within 4 blocks without sneaking and the whole roost wakes and attacks (burning in the sun). At nightfall they drop off and hunt near their roost. If you hit a phantom and the sun burns it to death within 30 seconds, you still get its membrane and XP (vanilla only counts the last 5 seconds). Up to 8 perch per area; extras, and any that find no perch, burn as in vanilla. Because they survive the day, flocks grow while you keep skipping sleep.
- **Bees:** bees are 55% of their vanilla size and fly with a gentle zigzag and bob. They forage like real bees: each trip they stick to one kind of flower, they fly straight back to the patch where they last found nectar, and a bee bringing nectar home shares its patch with hivemates (the waggle dance), so a hive works a good field together. After pollinating a small flower, a bee sometimes plants another of the same kind on nearby dirt or grass, so meadows slowly grow around hives (not wither roses: `#mobtweaks:bees_dont_spread`). Hives with more kinds of flowers within 8 blocks sometimes gain extra honey: 3-4 kinds 20% per delivery, 5-6 kinds 40%, 7+ kinds 60%.
- **Bee movement:** a bee carrying nectar home flies 20% slower and a bit lower with a heavier bob. On long trips bees cruise 3-6 blocks above the ground (treetops count) and drop down near flowers. Idle bees sometimes land on a flower or leaf block and rest for a few seconds. A bee that just grew up circles its hive in widening loops for 40 seconds before foraging. When you come within 5 blocks of a hive, one guard bee flies out and buzzes in your face as a warning (a campfire under the hive keeps it calm). Where it's cold enough to snow, including high mountains, bees fly 25% slower and make shorter trips.
- **Bigger colonies:** hives and nests hold 6 bees instead of 3 (configurable 3-12). Wild colonies fill up through natural breeding.
- **Herds stay together:** wild cows, mooshrooms, sheep, goats, horses, donkeys, camels and llamas drift back toward others of their kind instead of scattering, so you find them in loose groups. Tamed, leashed and ridden animals are left alone, and so are crowds of 16 or more of one kind (farms), which only re-check every 30 seconds. The list is the `#mobtweaks:herd_animals` tag.
- **Wary rabbits:** walk near a rabbit and it freezes; get within 4.5 blocks or sprint and it bolts away in sharp zigzags. Sneak and it stays calm until you're within 2.5 blocks. Holding carrots or dandelions still tempts them. Rabbits also land well: they can drop 6 blocks without damage (vanilla 3) and take half damage from higher falls. Rabbits have litters of 2-5 kits, from your breeding and natural breeding alike.
- **More leather:** cows and mooshrooms drop 1 extra leather (1-3 instead of 0-2, plus Looting), and horses, donkeys and mules drop 2 extra (2-4), so leather is easier to get early on. Animals killed by wild predators still drop nothing. Rotten flesh also smelts into leather in a furnace, one for one.
- **Llamas:** spawning llamas (and trader llamas) are equally likely to have any strength from 1 to 5, 20% each, so big-chested strength 4 and 5 llamas are no longer under 1%. Breeding is unchanged. Tamed llamas can also wear a saddle (shown on the llama) and be ridden and steered like a donkey.
- **Fish ponds:** 3 or more fish of one kind in still, shallow water (4 blocks deep or less) sometimes lay a clutch of roe on the floor, which hatches into 2-3 more fish after 2-4 minutes. Ponds stop filling at 12 fish of a kind within 12 blocks, and hatched fish don't despawn.

Because MobTweaks adds items, install it on the server **and** on every client. Players need the same MobTweaks version as the server.

## Requirements

- Minecraft 26.2, Fabric Loader ≥ 0.20.1, Fabric API (0.161.0+26.2 or newer)
- Optional, client only, for the in-game settings screen: [Mod Menu](https://modrinth.com/mod/modmenu) (20.0.3+) and [YetAnotherConfigLib](https://modrinth.com/mod/yacl) (3.9.7+26.2-fabric+). Without YACL there's no Configure button, and MobTweaks logs a warning at startup saying so
- To build: JDK 25. The wrapper downloads Gradle 9.8.2.

## Build

```
./gradlew build
```

The mod jar is written to `build/libs/mobtweaks-1.0.0.jar` (ignore the `-sources` jar).
Test in dev with `./gradlew runServer` or `./gradlew runClient`.

## Config

You can change settings in two places. Both use the same values.

- **In game:** open Mods → MobTweaks → Configure. This needs Mod Menu and YACL. Press Save to write the file.
- **The file:** `config/mobtweaks.json`, created on first launch. Restart the game or server after you edit it by hand.

When changes take effect:
- **Everything else:** immediately.
- **Wild-cat, cave-spider, egg-sac, enderman, damp-home and shulker settings:** the next time a world loads. Egg sacs only appear in chunks generated after that. In singleplayer, leave the world and open it again.

The screen changes the config of the game it runs in: your singleplayer or LAN world. A dedicated server uses its own `config/mobtweaks.json`. Out-of-range values are fixed when saved; for example, a maximum below the minimum is raised to match.

| Option | Default | Meaning |
|---|---|---|
| `pigLitters.enabled` | `true` | |
| `pigLitters.minLitterSize` / `maxLitterSize` | `2` / `4` | Piglets per breeding, counting the vanilla one |
| `sheepWool.noWoolOnDeath` | `true` | |
| `wildCats.enabled` | `true` | |
| `wildCats.spawnWeight` | `4` | Weight in the creature spawn list. Pigs, sheep and cows use 10–12 |
| `wildCats.minGroupSize` / `maxGroupSize` | `1` / `2` | |
| `wildCats.onlyInBiomesWithoutVillages` | `false` | `true` limits wild cats to biomes where villages can't generate |
| `creepers.protectGroundItems` | `true` | Items on the ground survive creeper explosions |
| `creepers.chainReaction` | `true` | Creeper blasts ignite nearby creepers |
| `endermen.passive` | `true` | Endermen only attack when attacked |
| `pets.noFriendlyFire` | `true` | Owners can't hurt their own pets |
| `pets.allowWhenSneaking` | `false` | `true` lets owners hurt their pets while sneaking |
| `caveSpiders.naturalSpawning` | `true` | |
| `caveSpiders.spawnWeight` | `10` | Weight among monsters. Zombies use 95, spiders 100 |
| `caveSpiders.minGroupSize` / `maxGroupSize` | `1` / `2` | |
| `caveSpiders.maxSpawnHeight` | `0` | Natural spawns only at or below this Y level |
| `snowGolems.pumpkinReheading` | `true` | |
| `snowGolems.snowballDamage` | `2` | In half-hearts, against hostile mobs only. `0` = vanilla |
| `bats.dropGuano` | `true` | Roosting and killed bats drop guano. The item exists either way |
| `bats.guanoIntervalMinutes` | `10` | Average minutes between drops for each roosting bat |
| `bats.fleeDanger` | `true` | |
| `bats.fleeRadius` | `8` | How close, in blocks, a hostile mob must be to scare a bat |
| `chickens.molting` | `true` | Adult chickens shed feathers |
| `chickens.moltIntervalMinutes` | `15` | Average minutes between feathers per chicken (2-60; each wait varies by a third) |
| `silverfish.lightShy` | `true` | Silverfish hide from block light and won't attack in it |
| `silverfish.lightLevel` | `8` | Block light that scares silverfish (1-15) |
| `silverfish.darting` | `true` | Silverfish move in bursts and stops |
| `silverfish.dampHomes` | `true` | More infested stone in dripstone and lush caves; hiding silverfish prefer damp stone (new chunks; world reload) |
| `silverfish.sizePercent` | `85` | Silverfish size as a percentage of vanilla (50-100; existing ones change when they next load) |
| `witches.covens` | `true` | Witches heal hurt witches and throw Strength at other monsters in a fight |
| `shulkers.outerIslandSpawns` | `true` | A few shulkers generate near chorus groves on outer End islands (new chunks; world reload) |
| `ironGolems.groundSlam` | `true` | Iron golems slam the ground when crowded by 3+ hostile mobs |
| `slimes.merging` | `true` | Fighting small and medium slimes pair up and hop together to merge |
| `slimes.ranching` | `true` | Slimeballs grow slimes; well-fed large slimes bud small ones |
| `slimes.trust` | `true` | Three slimeballs win a slime's trust; buds trust whoever fed their parent; trusted slimes never target or hurt you |
| `slimes.leads` | `true` | Players a slime trusts can put it on a lead |
| `slimes.smallSizePercent` | `100` | Small slime size as a percentage of vanilla (50-150) |
| `slimes.mediumSizePercent` | `100` | Medium slime size as a percentage of vanilla (50-150) |
| `slimes.largeSizePercent` | `85` | Large slime size as a percentage of vanilla (50-150) |
| `slimes.guaranteedSlimeball` | `true` | Small slimes always drop at least one slimeball |
| `slimes.syncedHopping` | `true` | Calm slimes gradually hop in unison |
| `slimes.greetRancher` | `true` | Trusted slimes greet you and follow your slimeballs |
| `slimes.sleepAtNight` | `true` | Calm slimes sleep at night; sneak past them |
| `slimes.callAndAnswer` | `true` | Calm slimes squelch and others answer |
| `cats.kittensFollowMother` | `true` | Kittens stay near their mother and copy her |
| `predators.sparePrey` | `true` | Wild wolves, foxes and polar bears leave some prey alive |
| `predators.minPopulation` | `3` | They stop hunting a species at this many or fewer within 32 blocks. `0` = no floor |
| `predators.spareBabies` | `true` | They never hunt baby animals |
| `predators.fullMinutes` | `5` | Minutes a wolf or fox won't hunt after a kill. `0` = never full |
| `naturalBreeding.enabled` | `true` | Wild animals slowly breed on their own |
| `naturalBreeding.averageMinutes` | `20` | Average minutes between births per eligible animal |
| `naturalBreeding.maxNearby` | `8` | No natural breeding at this many of the species within 16 blocks |
| `spiderlings.eggSacs` | `true` | Egg sacs generate in caves and mineshafts (newly generated chunks only) |
| `spiderlings.eggSacHatchMin` / `eggSacHatchMax` | `3` / `5` | Spiderlings per egg sac |
| `spiderlings.motherSpiders` | `true` | |
| `spiderlings.motherChancePercent` | `10` | Chance a naturally spawned spider is a mother |
| `spiderlings.broodMin` / `broodMax` | `2` / `3` | Spiderlings following a mother |
| `spiderlings.growUpMinutes` | `20` | Minutes before a spiderling grows up (each one varies by up to 20%) |
| `spiderlings.deathBroodChancePercent` | `5` | Chance an adult spider you kill bursts into spiderlings |
| `squid.dropCalamari` | `true` | Squid and glow squid drop calamari. The items exist either way |
| `squid.extraInkSacs` | `2` | Extra ink sacs per squid or glow squid (0-4; 0 = vanilla) |
| `squid.inkClouds` | `true` | Hurt squid leave ink that blinds and breaks targeting |
| `squid.glowInkFlares` | `true` | Hurt glow squid make nearby mobs glow |
| `squid.jetEscape` | `true` | Hurt squid jet away in pulses |
| `squid.dayNightMigration` | `true` | Squid deep by day, near the surface at night |
| `squid.breeding` | `true` | Breed squid with raw cod |
| `drowned.dragUnder` | `true` | Drowned can grab swimming players and drag them under |
| `drowned.showMessages` | `true` | Show the grab / broke-free messages above the hotbar |
| `drowned.tridentDropPercent` | `15` | Chance a drowned drops its trident (vanilla 8.5) |
| `bees.smaller` | `true` | Bees are 55% size (applies as bees load) |
| `bees.bumblingFlight` | `true` | Zigzag-and-bob flight |
| `bees.smartForaging` | `true` | Flower constancy, flying back to known patches, waggle dance |
| `bees.spreadFlowers` | `true` | Bees plant matching small flowers near ones they pollinate |
| `bees.spreadChancePercent` | `10` | Chance per finished pollination (0-100) |
| `bees.varietyBonus` | `true` | Extra honey for hives near many kinds of flowers |
| `bees.heavyWhenLoaded` | `true` | Nectar-laden bees fly slower and lower |
| `bees.cruiseHeight` | `true` | Bees fly 3-6 blocks up on long trips |
| `bees.landAndRest` | `true` | Idle bees land on flowers or leaves and rest |
| `bees.orientationFlights` | `true` | Newly grown bees circle their hive first |
| `bees.guardBees` | `true` | A guard bee buzzes at players near its hive |
| `bees.coldSlowsBees` | `true` | Slower bees and shorter trips in cold places |
| `bees.maxPerHive` | `6` | Bees a hive or nest holds (3-12; vanilla 3) |
| `herds.stayTogether` | `true` | Wild herd animals drift back toward their group |
| `rabbits.wary` | `true` | Rabbits freeze, bolt in zigzags, and let sneaking players close |
| `rabbits.litters` | `true` | Rabbits have litters |
| `rabbits.minLitterSize` / `maxLitterSize` | `2` / `5` | Kits per birth, including the vanilla one |
| `rabbits.fallResistance` | `true` | Rabbits take no damage from 6-block falls, half damage beyond (applies as rabbits load) |
| `cows.extraLeather` | `1` | Extra leather per cow or mooshroom (0-4; 0 = vanilla) |
| `horses.extraLeather` | `2` | Extra leather per horse, donkey or mule (0-4; 0 = vanilla) |
| `llamas.evenStrength` | `true` | Spawning llamas roll strength 1-5 at 20% each |
| `llamas.saddles` | `true` | Tamed llamas can be saddled and steered |
| `fish.ponds` | `true` | Schools in shallow still water lay roe that hatches |
| `phantoms.smarterAI` | `true` | Line-of-sight swoops, terrain avoidance, flock turn-taking (applies as phantoms load) |
| `phantoms.huntGliders` | `true` | Phantoms chase elytra fliers |
| `phantoms.matchSpeed` | `true` | Phantoms chase faster as their target goes faster |
| `phantoms.shieldStagger` | `true` | Shield-blocked swoops stagger the phantom |
| `phantoms.avoidLight` | `true` | No dives at players in bright block light |
| `phantoms.safeLightLevel` | `10` | Block light (feet or head) that stops dives (1-15) |
| `phantoms.perchByDay` | `true` | Phantoms hang under overhangs by day instead of burning |

## Quick test checklist

1. `./gradlew runServer` reaches `Done`. Search the log for `was not applied` or `FAILED during APPLY`. There should be no matches.
2. Breed two pigs: several piglets appear.
3. `/summon sheep` then `/kill` it: you get mutton and no wool. Shear another sheep: you get wool.
4. In a new world, explore plains or forest away from villages: you'll see stray cats.
5. Drop a stack of items, then blow up a creeper next to it: blocks break and the items remain. TNT still destroys items.
6. Summon a row of creepers about two blocks apart, then ignite the first with flint and steel: they explode one after another.
7. Stare at an enderman: it stays calm. Hit it: it attacks you.
8. Tame a wolf and hit it, with a sword and with an arrow: no damage.
9. In a new world, explore caves below Y 0 in the dark: you'll occasionally meet cave spiders.
10. Shear a snow golem, then use a carved pumpkin on it: the head comes back. Watch a snow golem fight a zombie: the zombie takes damage.
11. Find bats roosting in a cave and wait near them: guano drops under the roost. Use guano on a 3×3 patch of crops, craft 2 guano + coal into gunpowder, and 1 guano into brown dye. Summon a zombie near roosting bats: they wake and fly off.
12. Summon a wild wolf next to 4 sheep: it hunts one, then leaves the other 3 alone. Summon a baby sheep near a wolf: the wolf ignores it.
13. Set `naturalBreeding.averageMinutes` to 5, put two adult cows in an open field, and wait several minutes: hearts appear and a calf is born. A pen with 8 or more cows never breeds on its own.
14. `/give @s mobtweaks:spider_egg_sac`, place it in survival, step back, then walk up to it: it bursts into small spiders. Break one with a Silk Touch pickaxe: you keep the sac. Explore a mineshaft in a new world: look for sacs on the floor under cobwebs.
15. Use a spider spawn egg on a spider: a spiderling appears. Name the egg in an anvil first: the spiderling gets the name.
16. Feed raw cod to two adult polar bears: hearts appear and a cub is born. Feed salmon to a cub: it grows faster.
17. Kill silverfish (from infested stone, or `/summon silverfish`) until a scale drops. Brew Awkward Potion + scale: Potion of Haste. Add redstone, then glowstone to another: 8:00 and Haste II. Drink one and mine stone: it's faster.
18. Hit an adult zombie and a baby zombie with a sword: the adult slides back noticeably less, the baby flies like vanilla. `/attribute @e[type=zombie,limit=1,sort=nearest] minecraft:knockback_resistance get` shows 0.3 on an adult.
19. On Normal or Hard, let a spider chase you across open ground: it stops and hisses, a strand of silk flies at you and a cobweb lands at your feet, then vanishes after 5 seconds. Step aside right after the hiss: the web lands where you were.
20. Run at a skeleton with a sword: it backs away to range and resumes shooting. Trap one in a corner: it stands and fights.
21. Summon a wild wolf near a flock of sheep: as soon as it picks a target, that sheep and the rest of the flock scatter. Summon a fox and a wild wolf about 15 blocks apart: the fox bolts as soon as the wolf locks on. Put a fox near some chickens at night: the chickens scatter. They ignore a sleeping fox in the daytime.
22. Summon 4 wolves together: within a few seconds one grows a little larger (the leader) and the rest trail after it. At night, near a few cows, the pack moves in together, spreads out and attacks from several sides, and you hear a howl now and then. Kill the leader mid-fight: the others break off and scatter.
23. Let a wild wolf kill a sheep: no wool or mutton drops. Have your tamed wolf kill one: normal drops. Put a llama in a sheep pen and lure wolves nearby: they won't go for the sheep, the llama spits, and the wolves run. Ride a llama and hit a wild wolf: it runs from the llama and doesn't come back.
24. Lead a pig into a dark forest and wait a few minutes: it snuffles, soil sprays up and a truffle drops. Brew Awkward Potion + Truffle: Potion of Luck.
25. On Normal or Hard, swim near drowned at night: one grabs you, bubbles stream and you're pulled down. Hit it to break free. With Conduit Power, the hold is shorter.
26. Place a beehive with bees between a patch of poppies and a patch of cornflowers. Watch one bee: it keeps to one kind per trip. Bees fly slightly zigzag and are noticeably smaller. Leave them for a while: new flowers appear around the patches. Plant 7+ kinds of flowers near a hive: it fills noticeably faster.
27. Walk up to a beehive in survival: a bee flies out and buzzes in your face. Put a campfire under it and try again: no guard. Watch a bee heading home with nectar (pollen on its body): it's slower and lower. Breed bees beside a hive until more than 3 live in it. Take bees to a snowy biome: they're visibly slower.
28. Find a herd of cows or sheep and lead one away with wheat, then put the wheat away: within a few seconds it wanders back to the group. Walk toward a rabbit: it freezes, then bolts in zigzags when you get close or sprint. Sneak toward another: you can get within a couple of blocks.
29. Breed two rabbits with carrots: 2-5 kits appear.
30. Kill a few cows: each drops at least 1 leather. Kill a horse: it drops at least 2. Smelt rotten flesh in a furnace: it gives leather, and the recipe appears in the recipe book once you pick up rotten flesh.
31. Kill trident-wielding drowned: roughly one in seven drops its trident.
32. Spawn 20 llamas and add chests: big chests (strength 4-5, 12-15 slots) are common. Tame a llama, put a saddle on it (you see it on its back), and ride it: you can steer it.
33. Build a still pond 3 blocks deep and add 4 cod with buckets, then wait a few minutes: roe appears on the floor and hatches into more cod after 2-4 minutes. Flowing water or a pond already holding 12 cod gets no roe.
34. Skip sleeping for three nights to get phantoms: with several, only one or two dive at a time. Stand under a roof edge: they don't dive into it. Block a swoop with a shield: the phantom reels and sinks. Fly with an elytra: they chase and dive at you. Stand next to a torch or lantern: they circle and screech but don't dive. Keep a few alive until morning near a cliff with an overhang: they fly in under it and hang upside down with folded wings. Walk up without sneaking: the roost wakes. Sneak up instead: you can get close.
35. Set `spiderlings.growUpMinutes` to 5 and watch a fresh spiderling: it stays small for at least 4 minutes, then grows into a full spider by 6. Leave and come back: its age is kept.
36. Kill a squid: you get 3-5 ink sacs and raw calamari. Kill one with Fire Aspect: cooked calamari. Cook raw calamari in a furnace, smoker and campfire. Hit a squid underwater without killing it: an ink cloud appears and the squid jets away in three bursts; swim into the cloud and you're blinded. Have a drowned chase you, then hit a squid next to you: the drowned loses you for a moment. Hit a glow squid in a cave: nearby mobs glow through the walls. Watch squid in an ocean by day (near the bottom), then at night (near the surface). Feed two squid raw cod: they swim together and a baby squid appears.
37. Set `chickens.moltIntervalMinutes` to 2 and stand near a few adult chickens: each drops a feather every 1-3 minutes, never sooner. Baby chickens drop none.
38. Summon silverfish in a dark stone room: they're a bit smaller than vanilla and dart in bursts and stops. Place torches around one: it digs into the stone wall (preferring stone next to water) or runs for the dark. Stand in torchlight: silverfish won't come for you. Find a dripstone or lush cave in new chunks: break stone and look for infested blocks more often than elsewhere.
39. Summon two witches a few blocks apart in Survival and hit one hard: the other throws a splash potion of Healing or Regeneration at her. Put a wall between them: no more heals. Summon a witch and a zombie and let the zombie chase you: the witch throws Strength at the zombie, which hits much harder. A skeleton or creeper gets nothing.
40. In a new world, go through an End gateway to unexplored outer islands and look around chorus groves: now and then a shulker sits on the end stone, away from any End city.
41. Summon an iron golem and four zombies around it at night: the golem stops, lifts both arms over its head for half a second, then smashes them down, throwing the zombies back with a puff of dust. Stand next to it: you aren't hit. It doesn't slam again for 5 seconds.
42. In Survival, summon a large slime and kill it: after 2 seconds the medium pieces pair up with a squelch, leave dripping trails and hop toward each other. When two touch, they quiver for 4 seconds with a thickening bridge of slime between them and rising squelches, then become a large slime. Do it again but hit one of the fusing pair: the bridge snaps and they spring apart. Feed a small slime 2 slimeballs: it grows to medium; 4 more: large, with happy particles. Wait 1-2 minutes: a small slime buds off it. Kill a slime that formed by merging: it splits into exactly 2 pieces. Feed a hostile slime a slimeball: hearts, and it stops attacking you for 15 seconds; feed it twice more and it trusts you for good. Feed a large slime once and wait for it to bud: the small slime ignores you, and walking into it doesn't hurt; a second player gets attacked. Grow the bud by feeding it and it stays friendly. Walk away from slimes that trust you for 30 seconds and come back: they hop over with a squelch. Hold a slimeball: they follow you. Leave several calm slimes together and watch: within a minute or so they hop in unison, and now and then one squelches and others answer. At night they settle down and stop hopping; sneak right past them, then walk up normally and they wake with a start. Put a lead on a slime that trusts you and lead it around; a second player can't. Hit it: angry particles, and it attacks you.
43. Tame two cats and breed them with fish: the kitten stays near one of them (its mother). Walk the mother away with a lead: the kitten follows. Tell the mother to sit: the kitten sits beside her. Sleep in a bed and let her curl up on it: the kitten curls up too.
44. `./gradlew runClient` → Mods → MobTweaks → Configure. Change the max litter size, save, and breed pigs again. Check that `config/mobtweaks.json` changed.

## Compatibility

- **Iron golem slam and EMF packs:** packs that replace the iron golem's animations (such as Fresh Animations) may override the slam pose; the slam itself still happens.
- **Fresh Animations and other Entity Model Features (EMF) packs:** awake phantoms use the pack's animations. While a phantom is perched, EMF is asked to draw it with the vanilla model, so it hangs upside down with folded wings, closed eyes and a slow tail as intended. MobTweaks also registers a `perched` animation variable (mod id `mobtweaks`) that pack authors can use to give sleeping phantoms a pose in their own style. No EMF dependency: this only runs when EMF is installed.

## How it works

For every hook that depends on Minecraft internals, and what to check when updating Minecraft versions, see [COMPATIBILITY.md](COMPATIBILITY.md).

| Feature | Hook |
|---|---|
| Pig and rabbit litters | `AnimalMixin` → `Animal.finalizeSpawnChildFromBreeding` (HEAD); `NaturalBreeding` calls the same code for wild births |
| Sheep wool | Fabric `LootTableEvents.MODIFY_DROPS`, death drops only (a damage source is present) |
| Wild cats | Fabric `BiomeModifications.create(...).add(...)`, which reads the config at each world load, + `MobMixin` → `Mob.checkSpawnRules` |
| Creeper items | `ItemEntityMixin` → `ItemEntity.hurtServer`, cancels damage from creeper explosions |
| Creeper chain | Fabric `ServerLivingEntityEvents.ALLOW_DAMAGE`: cancels creeper-blast damage to creepers and calls `Creeper.ignite()` |
| Passive endermen | Fabric `ServerEntityEvents.ENTITY_LOAD` + `MobAccessor`: removes the enderman's "look for player" target goal |
| Pet friendly fire | Fabric `ServerLivingEntityEvents.ALLOW_DAMAGE` |
| Calamari | `ModItems` registers the items; Fabric `LootTableEvents.MODIFY` adds a pool to the squid tables that references `data/mobtweaks/loot_table/entities/squid_calamari.json`; recipes, recipe-book unlocks and tags are data files |
| Squid | `Squids`: loaded squid are tracked through `ENTITY_LOAD`/`UNLOAD`. Fabric `AFTER_DAMAGE` starts an ink cloud (a list of short-lived clouds checked every 5 ticks: blindness, `setTarget(null)` for mobs in or hunting into it) or a glow flare (Glowing on mobs within 12 blocks), and a jet. `END_LEVEL_TICK` sets the jet's velocity, adds the migration push (water column rescanned every 2 seconds) and pulls fed squid together; vanilla squid set their velocity at the end of their AI step and move by it next tick, so this runs between the two. `UseEntityCallback` handles feeding raw cod; babies come from `EntityType.create` with `setBaby(true)` and grow up as `AgeableMob`s |
| Cave spiders | Fabric `BiomeModifications` (monster spawn list, read at world load) + `MobMixin` → `Mob.checkSpawnRules` for the depth limit |
| Snow golem re-heading | Fabric `UseEntityCallback` → `SnowGolem.setPumpkin(true)` |
| Snow golem snowballs | `SnowballMixin` → `Snowball.onHitEntity` (TAIL): extra damage when the thrower is a snow golem and the target is hostile |
| Bats | `BatMixin` → `Bat.customServerAiStep` (HEAD): drops guano while roosting, and when a hostile mob is near, wakes the bat and sets its flight target away from the threat. Fabric `LootTableEvents.MODIFY` adds guano to the bat loot table |
| Guano | `item/GuanoItem` (3×3 bone-meal effect); gunpowder recipe and its recipe-book unlock are data files |
| Predators | `MobMixin` → `Mob.setTarget` (HEAD) refuses prey targets for wild wolves, foxes and polar bears; Fabric `ServerLivingEntityEvents.AFTER_DEATH` records kills for the "full" timer |
| Natural breeding | `AnimalMixin` → `Animal.customServerAiStep` (HEAD): a staggered 30-second check that spawns a baby directly and puts both parents on cooldown. Exclusions come from the `#mobtweaks:no_natural_breeding` tag |
| Spiderlings | Every spider gets a saved -0.2 scale modifier (80% size). A spiderling is a spider with four more saved modifiers (another -0.45 scale for 35% size, less health and damage, more speed), which also mark it as a spiderling; a saved `mobtweaks:spiderling_age` attachment counts its age, and it grows up at its own fixed time (configured minutes ±20%, from its UUID). Sizes are re-applied on load. Bursting broods: Fabric `AFTER_DEATH`. Growth: `MobMixin` → `Mob.customServerAiStep`. Mothers: `MobMixin` → `Mob.finalizeSpawn` (RETURN). No drops: Fabric `MODIFY_DROPS` |
| Spider egg sac | `block/SpiderEggSacBlock`: a once-a-second scheduled proximity check, hatching on break via `spawnAfterBreak` (like infested stone), Silk Touch loot table. Caves: data-driven placed feature added with Fabric `BiomeModifications`. Mineshafts: `MineShaftCorridorMixin` → `maybePlaceCobWeb` (TAIL) |
| Polar bear breeding | `PolarBearMixin` → `PolarBear.isFood` (HEAD) accepts `#mobtweaks:polar_bear_food`, and `PolarBear.registerGoals` (TAIL) adds vanilla's `BreedGoal` |
| Silverfish scales & Haste | `ModPotions` registers the three Haste potions; Fabric `FabricPotionBrewingBuilder.BUILD` adds the brewing mixes (26.2 brewing is code-registered); Fabric `LootTableEvents.MODIFY` adds `data/mobtweaks/loot_table/entities/silverfish_scale.json` to the silverfish loot table |
| Zombie knockback | Fabric `ServerEntityEvents.ENTITY_LOAD`: adds (or updates) a saved +0.3 `knockback_resistance` modifier to adult members of `#mobtweaks:knockback_resistant_zombies` (and removes it from babies) |
| Spider webs | `MobMixin` → `Mob.customServerAiStep` starts a shot (hiss); Fabric `ServerTickEvents.END_LEVEL_TICK` runs the wind-up, the strand's flight and the impact, and removes the web after 5 seconds |
| Skeleton retreat | Fabric `ServerEntityEvents.ENTITY_LOAD` adds a "keep distance" AI goal (priority 3, above the bow attack) to `#mobtweaks:retreating_skeletons` |
| Prey fear | `MobMixin` → `Mob.setTarget` records who is hunting whom and alarms the herd; Fabric `ServerEntityEvents.ENTITY_LOAD` adds a "flee my hunter" goal to wild animals (priority 1; foxes 3) and vanilla's `AvoidEntityGoal` for `#mobtweaks:scares_chickens` to chickens |
| Wolf packs | Leader status is three saved attribute modifiers. `MobMixin` → `Mob.customServerAiStep` runs elections (lowest entity id in a leaderless group), night howls (`ModSounds.WOLF_PACK_HOWL`, a synthesized sound) and night raids; `Mob.setTarget` rallies the pack. Fabric `ENTITY_LOAD` adds the follow-leader (priority 7) and flanking (priority 4) goals; Fabric `AFTER_DEATH` scatters a pack whose leader died |
| Predator kills & llama guards | Fabric `MODIFY_DROPS` clears drops when the `attacking_entity` is a wild predator. `Predators.shouldSpare` (from `Mob.setTarget`) asks `LlamaGuards.deters`, which refuses the target and sets the nearest adult llama on the predator; prey fear makes the predator flee `LlamaGuards.protectsRider` (from `MobMixin.setTarget`, plus a half-second check from `customServerAiStep`) cancels a wild wolf's target when it rides an adult llama, calls vanilla `NeutralMob.stopBeingAngry`, and has the llama spit |
| Truffle pigs | `MobMixin` → `Mob.customServerAiStep`: a staggered 30-second roll per adult pig on `#mobtweaks:truffle_soil` in `#minecraft:is_forest` (1 in 6) or `#mobtweaks:truffle_rich` (1 in 3). Brewing: Fabric `FabricPotionBrewingBuilder` (Awkward + Truffle → vanilla `Potions.LUCK`) |
| Drowned grab | Fabric `ServerLivingEntityEvents.AFTER_DAMAGE`: a drowned's melee hit on a swimming player rolls the grab; the player hitting their captor releases it. While held, `ServerTickEvents.END_SERVER_TICK` sinks the drowned and pulls the player toward it (velocity synced with `hurtMarked`). Nothing runs when no one is held |
| Trident drops | Fabric `ServerEntityEvents.ENTITY_LOAD`: a drowned holding a trident gets its main-hand drop chance set with `Mob.setDropChance`, unless the trident is preserved (picked up from a player) |
| Smarter phantoms | `PhantomAI`: on `ENTITY_LOAD`, vanilla's `PhantomAttackStrategyGoal` and `PhantomSweepAttackGoal` are replaced by one flock-aware goal that steers through `PhantomAccessor` (`moveTargetPoint`); flocks are shared per target. A target-selector goal at priority 0 picks elytra fliers. If the vanilla goals aren't found, phantoms stay vanilla and a warning is logged |
| Phantom perches | `PhantomPerch`: a goal at priority 0 searches for a perch at dawn and holds the phantom there; the perched flag is a Fabric data attachment (saved and synced to clients). Client: `LivingEntityRendererMixin` → `isEntityUpsideDown` (vanilla's Dinnerbone flip) and `PhantomModelMixin` → `setupAnim` TAIL folds the wings |
| Bees | Fabric `ServerEntityEvents.ENTITY_LOAD` applies a `SCALE` modifier and, for bees just out of a hive, the hive's advertised patch; vanilla's go-to-known-flower goal is unlocked through `BeeAccessor`. `ENTITY_UNLOAD` (bee discarded into its hive with nectar) records the waggle-dance ad and rolls the variety bonus (flower kinds cached per hive for 5 minutes; honey added at end of tick). `BeeMixin` → `Bee.customServerAiStep`: bumbling nudge and pollination detection for flower spreading. `BeePollinateGoalMixin` → `findNearbyFlower` RETURN: flower constancy |
| Bee movement | `BeeMovement`, run from `BeeMixin`: `FLYING_SPEED` modifiers for nectar and cold (vanilla `Biome.coldEnoughToSnow`); cruise height from the `MOTION_BLOCKING` heightmap; guard, orientation and rest goals added to each bee's goal selector at priorities 2, 3 and 7. Cold also advances vanilla's no-nectar timer, so bees tire and go home sooner. Guards are skipped when `CampfireBlock.isSmokeyPos` |
| Bigger colonies | `BeehiveBlockEntityMixin`: `isFull()` HEAD compares against `bees.maxPerHive`, plus an optional `@ModifyConstant` on the inlined limit of 3 |
| Herds | `AnimalMixin` → `Animal.customServerAiStep`: every 5 s (staggered) an idle animal in `#mobtweaks:herd_animals` finds others of its type within 16 blocks and walks back toward their middle if it's more than 6 blocks out. With 16+ of its kind in range it does nothing and backs off for 30 s |
| Wary rabbits | Fabric `ServerEntityEvents.ENTITY_LOAD` adds a goal at priority 3 (above vanilla's avoid-player goal at 4): freeze, zigzag bolt, or stay calm for a sneaking player. The same event adds `SAFE_FALL_DISTANCE` +3 and `FALL_DAMAGE_MULTIPLIER` -50% modifiers |
| More leather and ink sacs | `ExtraDrops`, Fabric `LootTableEvents.MODIFY_DROPS`: adds ink sacs to squid and glow squid drops, and leather to cow, mooshroom, horse, donkey and mule death drops, unless a wild predator made the kill |
| Llamas | `LlamaMixin`: `finalizeSpawn` RETURN re-rolls strength through the private `setStrength` (shadowed); `canUseSlot` HEAD allows the saddle slot. `data/minecraft/tags/entity_type/can_equip_saddle.json` adds llamas and trader llamas to the saddle tag. Riding and steering are vanilla's horse code |
| Llama saddle look | Client: Fabric `LivingEntityRenderLayerRegistrationCallback` adds a vanilla `SimpleEquipmentLayer` (`LLAMA_BODY` layer type, llama decor models) to llama and trader llama renderers. `LlamaRenderStateMixin` adds a saddle field to the render state, filled by `LlamaRendererMixin` → `extractRenderState`. `assets/minecraft/equipment/saddle.json` is vanilla's plus a `llama_body` layer pointing at `mobtweaks:llama_saddle` |
| Fish ponds | `FishPonds`, from `MobMixin` at the end of `Mob.serverAiStep`: once a minute per schooling fish (staggered), checks for still shallow water, 3+ fish of its kind within 6 blocks, fewer than 12 within 12 and no roe nearby, then places `mobtweaks:fish_roe` on the floor; the roe block's scheduled tick hatches it with `EntityType.spawn` |
| Molting chickens | `Chickens`, from `MobMixin` at the end of `Mob.serverAiStep`: each adult chicken checks a per-chicken timer (game time of its next molt, kept in memory) once a second and drops a feather with `spawnAtLocation` when it's due |
| Silverfish behaviour | `SilverfishBehaviour`: a goal added on load at priority 2 (MOVE) checks block light every 10 ticks; when lit it turns an adjacent infestable block into its infested form with `InfestedBlock.infestedStateByHost` (respecting `mobGriefing`, like vanilla) and removes the silverfish, or navigates to a sampled darker spot. `MobMixin.setTarget` refuses lit targets. Size is a `SCALE` modifier applied on load. Darting toggles a `MOVEMENT_SPEED` modifier (+60% / x0) from `customServerAiStep`. Damp homes add the `mobtweaks:ore_infested_damp` placed feature to dripstone and lush caves with a Fabric biome modification |
| Witch covens | `Witches`, from `MobMixin` at the end of `Mob.serverAiStep`: once a second per witch (staggered), finds the most hurt witch within 8 blocks it can see (Healing, or Regeneration if she isn't low or a mob in the `minecraft:undead` tag is within 4 blocks of her), or else the nearest `Enemy` with a target and no Strength (not a creeper or a mob holding a bow or crossbow), and throws a splash potion with `Projectile.spawnProjectileUsingShoot(ThrownSplashPotion::new, ...)`, copying vanilla's `Witch.performRangedAttack`; 3-second cooldown per witch, skipped while drinking |
| Outer island shulkers | `Shulkers` registers a worldgen feature, `mobtweaks:outer_island_shulker` (`OuterIslandShulkerFeature`), and adds its placed feature (rarity 1 in 6 chunks) to `end_highlands` and `end_midlands` in the vegetal decoration step with a Fabric biome modification. The feature tries 12 spots for open air on end stone with chorus within 4 blocks and adds one persistent shulker |
| Iron golem ground slam | `IronGolems`, from `MobMixin` at the end of `Mob.serverAiStep`: twice a second per golem (staggered), counts `Enemy` mobs within 3.5 blocks; at 3 or more it stops and records the start time in a synced attachment (`mobtweaks:golem_slam`), and 10 ticks later (the impact) applies `hurtServer` (3, a mob attack from the golem) and a push away from the golem (set directly, like vanilla knockback, scaled by knockback resistance) to every `Enemy` still within 4 blocks; 5-second cooldown per golem. The client poses the arms from the start time (`IronGolemRendererMixin` fills a slam timer in the render state, `IronGolemModelMixin` raises the arms overhead, smashes them down and eases back) |
| Slimes | `Slimes`: each slime gets a `MergeGoal` on load (priority 1, MOVE + LOOK + JUMP). A fighting small or medium slime at least 2 seconds old picks the nearest unpaired slime of the same size within 8 blocks (both recorded as partners); the pair hop at each other with hand-made jumps; on contact they fuse for 80 ticks (pulled together, particle bridge, rising squelches; a hit on either, via `hurtTime`, cancels it), then one gets `setSize(next, true)` at the midpoint and keeps the target while the other is discarded. 10-second seek timeout and cooldown. Budding runs from `MobMixin` at the end of `Mob.serverAiStep`: a large slime that's well fed (a saved `mobtweaks:slime_well_fed_until` time) buds a size-1 slime at a saved `mobtweaks:slime_next_bud` time: 1-2 minutes after it becomes well fed, then every 3-5 minutes, waiting while 12 or more slimes are within 8 blocks. `UseEntityCallback` handles feeding slimeballs; growth progress is a saved `mobtweaks:slime_growth` count. Merged and fed slimes carry a saved `mobtweaks:slime_bound` mark; when one dies, the first 2 slimes that appear within 3 blocks of its body in the next 3 seconds (`ENTITY_LOAD`) are kept and marked, and any more are discarded at the end of the tick Trust: saved player lists `mobtweaks:slime_trusted` and `mobtweaks:slime_ranchers` (feeding adds you to the ranchers and to a saved `mobtweaks:slime_fondness` count, calming the slime toward you in memory for 15/30 seconds and trusting you at 3; a bud's trusted list is its parent's ranchers; merging takes the union; pieces copy their parent's lists). `MobMixin.setTarget` refuses trusted players, Fabric `ALLOW_DAMAGE` blocks damage from a slime to a player it trusts, and `AFTER_DAMAGE` removes a player who hits a slime from both its lists Leads: `MobMixin` makes `canBeLeashed` return true for a slime that trusts anyone, and a `UseEntityCallback` refuses a lead from a player it doesn't trust Each slime gets a `SCALE` modifier for its size's setting (rechecked on load, once a second and after any size change). Fabric `LootTableEvents.MODIFY_DROPS` adds a slimeball to a small slime's death drops when there are none Calm hopping: a `CalmHopGoal` (priority 4, MOVE + JUMP, only with no target) hops on a per-slime phase, nudged 30% toward the circular mean of nearby calm slimes every 2 seconds. Greeting: a `RancherGoal` (priority 2) hops toward a trusted player who returns after 30 seconds away (in-memory last-seen times) or who holds slimeballs within 10 blocks Sleeping: a `SleepGoal` (priority 3) at night while calm; `setTarget` is refused while asleep; wakes on `hurtTime`, a nearby player (4 blocks, 1.5 sneaking) or dawn. Call and answer: once a second a calm slime has a 1 in 40 chance to squelch (not within 8 blocks of a call in the last 5 seconds), and up to 2 calm slimes within 12 blocks are scheduled to answer 10-35 ticks later |
| Kittens | `Kittens`: cats get two goals on load. A kitten adopts the nearest adult cat within 8 blocks as its mother (saved as `mobtweaks:kitten_mother`). `CopyMotherGoal` (priority 3) sits it or lays it down (`setInSittingPose` / `setLying`) while she's sitting or lying within 4 blocks; `FollowMotherGoal` (priority 5) walks it back when more than 5 blocks away and copies her target when it's a nearby animal. Vanilla's sit-when-ordered (priority 2) still wins |
| Config screen | `client/MobTweaksModMenu` (Mod Menu entrypoint) → `client/MobTweaksConfigScreen` (YACL). If YACL is missing on the client, no button is shown, nothing crashes, and `MobTweaks.onInitialize` logs a warning |

Pigs, sheep and cats are matched by registry id (`minecraft:pig`, and so on), not by class. Mojang has been moving these classes between packages, so this keeps the mod working when they move again.

## Support

MobTweaks is free and always will be. If you'd like to support its development, you can on
[Ko-fi](https://ko-fi.com/mylesgit).

## Credits

Wolf pack howls (`src/main/resources/assets/mobtweaks/sounds/wolf_pack/`) by **DRAGON-STUDIO** on Pixabay, used under the [Pixabay Content License](https://pixabay.com/service/license-summary/):

- `howl1.ogg`: [Wolf Howl](https://pixabay.com/sound-effects/nature-wolf-howl-359873/)
- `howl2.ogg`: [A lone wolf cries](https://pixabay.com/sound-effects/nature-a-lone-wolf-cries-359871/)

These sound files are not covered by the LGPL license that applies to the rest of the project.

## License

MobTweaks is free software: you can redistribute it and/or modify it under the terms of the GNU Lesser General Public License as published by the Free Software Foundation, either version 3 of the License, or (at your option) any later version (`LGPL-3.0-or-later`).

It is distributed in the hope that it will be useful, but WITHOUT ANY WARRANTY; without even the implied warranty of MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE. See [`LICENSE`](LICENSE) and [`COPYING`](COPYING) (the GNU General Public License, which the LGPL builds on) for details.
