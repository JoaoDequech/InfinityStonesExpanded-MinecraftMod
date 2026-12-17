# Changelog

## 1.3.4
Server performance and fixes. 🛠️

### Performance
- **Server freezes:** the mod no longer reads whole player inventories as data every second to find stones on the ground and treasure maps. It now uses direct item checks, which removes the long freezes seen on servers with several players online.

### Fixes
- **Baby Gauntlet:** the mini gems set in it are drawn as mini gems again, not as full-size stones.
- **Mini gems:** breaking a mini gem now ends what it lent right away. A channelled power stops, and a Return Pact signed through that gem is broken.

### New
- **Creation Chest + Create clipboard:** carry a Create clipboard with a schematic's material list and press **Clipboard** in the Creation Chest picker. Every listed item, in order, goes into a chest placed in front of you (two chests side by side for long lists). Whatever does not fit goes to your inventory. Needs Create; without it the button does not appear.

## 1.3.3
Startup fix. 🛠️

### Fixes
- **Startup crash:** the game no longer fails to load with "Infinity Stones (Tensura Edition) (infinity) has failed to load correctly" on NeoForge 1.21.1 modpacks. The mod tried to register a vanilla advancement trigger after the registry was already frozen, which is not allowed on this platform.

## 1.3.2
Polish update for modpacks. 🛠️

### Fixes
- **Ponder scenes:** 14 Create Ponder scenes (Space, Reality and Time lines) rebuilt so their blocks show correctly, the Space Vault scene now forms the full multiblock, and the missing scene texts are back.
- **Temporal Chime:** its recipe and block drop are fixed.

### Balance
- **Baby Gauntlet:** full-gauntlet powers cast through a Baby Gauntlet with all six mini gems now deal half damage for a few seconds after the cast, on top of their cooldown and magicule cost.

## 1.3.1
Fixes for 1.3.0, plus a first new look for the gauntlet. 🛠️

### Fixes
- **Stellar Crucible and Cosmic Reactor:** their skins were scrambled and their items showed an empty slot; both are textured properly now and show the machine in the inventory.
- **Gauntlet stones with shaders:** with a shader pack on, the stones set in the gauntlet vanished in first person unless a loose stone was in hand. They now always show.
- **Mini gems:** drawn as small faceted gems instead of stretched bars, and there is no longer a limit on how many you can create.
- **Wheel key:** the wheel has its own key again (default H), always listed in Controls so you can rebind it (even to a mouse button). Mods that link to the wheel keep working.
- **Mini gem wheel:** no more repeated slices. One slice per stone (a second gem of the same stone goes on page 2, scroll over the centre), and the Baby Gauntlet gets its own slice with its combined powers.
- **Mini Snap:** now a power in the Baby Gauntlet's wheel slice (needs all six mini gems), instead of a button in its panel.
- **Temples:** the Vormir temple is placed reliably at the dimension's centre, and the Time and Space temples now generate within about 15,000 blocks and in their own biomes.

### New
- **Gauntlet looks:** a new tab in the control panel lets you change how your Infinity Gauntlet looks. The first new look is Tech, a hologram hand. More are on the way.

## 1.3.0
The standalone update! The mod no longer needs Tensura: every stone, power and boss runs on its own, and Tensura becomes an optional extra. Plus the Infinity Codex, a control panel, new gauntlet powers and six new Create machines. 💎📖⚙️

### Highlights
- **Standalone:** Tensura, ManasCore and Architectury are now optional. Stone progress is kept in the mod's own player data and is carried over from older worlds automatically.
- **Infinity Codex:** the mod's own menu on its own key, with a stone orrery that opens each unlock tree, the gauntlet and the guardians.
- **Control panel:** your saved constructs, active powers, captured souls and fallen companions in one place.
- **Create: Space line, second wave:** Fold Elevator, Fold Belt Gate, Fold Bulwark, Gravity Well, Spatial Compressor and Stellar Cartographer.

### Infinity Gauntlet
- New complete-gauntlet powers, among them the **Reality Zipper**, the **Paper World** and the **Shadow Army**, each with its own animation, sound and text.
- Empty sockets now really are empty: each gem appears on the gauntlet only when you set it.
- **Baby Gauntlet:** worn on the arm in first person, a see-through holographic glove with mini gems set in glass sockets; the Mini Snap is cast from the wheel panel.
- **The Snap:** survival players caught by it spend one minute in the Soulworld and then return to where they stood. Pets, tamed animals, named creatures and bosses are never touched.

### Stones and powers
- **Soul Stone – Astral Projection:** leave your body and fly as a golden soul tied to it by a cord of light; you pass through walls, and a blow to your empty body pulls you back.
- Super-hero flight pose that leans with your speed.
- Mini gems now resonate with nearby gems of the same stone.
- Your power damage against other players never goes above 35% of their max health in one hit.

### Skill tree and menus
- Reset: hold to forget every power, with a partial refund and a fade-out.
- The stone name no longer runs under the reset button.
- Destination map works with Xaero's World Map, JourneyMap or FTB Chunks.

### Create integration
- Space line machines turned into real Create recipe chains (sequenced assembly with unfinished parts).
- Ponder scenes and JEI info pages for the Space line.
- Goggle tooltips for every machine.
- Fixed a crash when opening some Ponder scenes.
- The mod loads cleanly without Create; Create-only recipes and loot load only when Create is installed.

### For mod developers
- New public API (`com.infinitystones.tensura.api`): read a player's stones and unlocked powers, and cancel a power with `StonePowerEvent` (for example inside a protected area).

### Fixes
- Ground effects now appear on the client in every terrain (they were invisible on some worlds).
- Fear creatures have their sounds again.
- Soul lantern goes out by itself after 10 seconds with no soul.
- Many Portuguese (pt-BR) translations completed.

## 1.2.0
The guardians update! Each Infinity Stone now has a guardian boss and a temple of its own. The gauntlet gets its legendary Snap, powers look like a movie, and Create players get a whole Space machine line. 💎⚔️🎬

### Highlights
- **Stone guardians:** five new bosses, each in its own temple, each guarding its stone.
- **The Snap:** hold to charge the full Infinity Gauntlet, release to snap... and watch what happens.
- **Cinematic powers:** new effects, sounds and body poses for the abilities.
- **Create: Space line:** machines, Void Dust, unlimited storage and the Fold Ring that sends trains between dimensions.

### Stone guardians (bosses)
- **Titan of Magma and Chains** (Power Stone) in the Titan Forge.
- **Clockmaker** (Time Stone) in the Horologium.
- **Rift Warden** (Space Stone) in the Hall of the Far Shore.
- **Crimson Weaver** (Reality Stone) in the Weaver's Loom.
- **Whispering Oracle** (Mind Stone) in the Whispering Gallery.
- Each one is summoned with its own ritual, has its own attacks, voice lines with subtitles, sound design, boss bar and camera scenes for the entrance and the death.
- The stone drops on the first victory; the ritual can summon the guardian again afterwards.
- Chain and cloth physics on the boss models.

### Hollow Warden
- Its body now sits on a throne: offer at the altar with a right-click and the throne rises.
- The Infinity Gauntlet is taken from the Warden's hand after the fight.
- New sound theme, and the death-scene camera no longer clips into walls.

### Infinity Gauntlet
- **The Snap:** with all six stones, hold to charge (the fist closes and the stones orbit), release to snap. Right-click cancels. After a Snap the arm is burned for one Minecraft day (20 minutes); the other gauntlet powers keep working.
- Everyone nearby sees your gauntlet glow, flash and gesture when you use it.
- **Residue:** stones now earn residue, stored inside each stone; take or store it from the gems screen. Residue is the currency of the stone machines.
- An endgame crafting recipe for the gauntlet, as a (very hard) alternative to defeating the boss.
- New "Gauntlet Veil" switch on the gauntlet page of the power wheel, to hide the gauntlet.

### Abilities
- Movie-style effects: glowing beams, energy bolts, liquid ribbons, portals, psychic waves, time gyroscopes and stone signatures.
- Designed sounds for the new effects.
- Your character now strikes a pose for every power (aim, sky, slam, push, conjure…), in first and third person.
- A message tells you when an aimed ability finds no target.
- Weaker Space, Power and Time abilities have a clearer first second.
- Clearer descriptions for 21 abilities.

### Skill tree
- Unlock a node with a second click.
- Attunement keeps every bought node.

### Fear Dimension
- New hand-built mansion scene with five seals to break as the escape objective.
- Hiding spots where you hold your breath, tension cues when the creature is near.
- The creature hunts by default; getting caught is a jumpscare that breaks a seal instead of ending the scene.
- Cinematic darkness instead of a black screen; the torch lasts twice as long.

### Create (optional)
- **Space line:** Void Condenser, Void Dust (pipeable like a fluid), Stone Socket, Fold Port.
- **Space Tank and Space Vault:** Create multiblocks with unlimited storage, horizontal and vertical variants, and a shared storage key.
- **Fold Ring:** a ring portal from 5x5 to 15x15 that lets trains cross between dimensions, with its own ripple and chime.
- Ponder scenes and JEI pages for the whole line.
- Creative tabs split into sections.

### Fixes
- Temples no longer spawn over the sea, and flooded halls are dried.
- Film cameras never end a shot inside a block.
- Missing item names and sound subtitles were added.

## 1.1.2
A fix for creating new worlds.

### Fixes
- Fixed a crash when creating a new world ("Failed to load registries"): a leftover broken structure file was removed.

## 1.1.1
A small stability update.

### Fixes
- The space dimension no longer depends on a block from another mod, so worlds load cleanly in modpacks without it.

## 1.1.0
A big spooky and epic update! Step into the Fear Dimension, share your power with Mini Gems, and face the first boss of the mod: the Hollow Warden. 👻💎⚔️

### Highlights
- **Hollow Warden:** a fallen knight that hunts the six stones, waiting in its own temple deep in the Nether. Beat it to earn an Infinity Gauntlet.
- **Fear Dimension:** with the Mind and Soul stones, send someone into a living nightmare and direct it from your own Control Room.
- **Mini Gems:** wear the complete Infinity Gauntlet to create holographic copies of your stones with the powers you choose, and lend them to friends.
- **Fresh look:** cut 3D stones, a new gauntlet model, a new power wheel and better ability effects.

### Hollow Warden (boss)
- A new temple in the Nether, the **Hollow Sanctum**: a ruined round cathedral with six hooded Keepers, each holding up one stone.
- Offer netherite at the altar to perform the summoning ritual and wake the Warden.
- Cinematic entrance, a second phase with its own cutscene and an epic death sequence (hold **Esc** to skip a cutscene).
- It fights with the leftovers of all six stones: one domain per stone, decoy clones, a storm, dashes, stomps and combos, each with its own animation, sound and effects.
- A custom boss bar, heavy footsteps and its own ambience. The Warden never despawns, so a fight is never lost.
- Defeating it rewards an **Infinity Gauntlet** and rare ingots.

### Fear Dimension
- A new dimension made of nightmares, opened from the **Fear Dimension panel** (new key in Controls).
- **Control Room:** pick scenes, creatures, apparitions, effects and the environment, or let the automatic director run the show. Save your favourite setups as presets.
- **11 handcrafted-feeling scenes** built on the fly: a mansion, a hospital, a church, a fair, a well, a graveyard, the backrooms, a mountain, a forest, and even the victim's own home and base.
- **10 creatures and 7 apparitions**, each with its own look, sounds and behaviour.
- **Fear Radio:** a small in-game panel to pause the director, skip events, change the scene and switch creature modes.
- **Watch the show:** see through the victim's eyes, orbit around them, or sit in the audience. Invite friends to watch too.
- **Escape:** grab your flashlight, light the candles and find your way out, or use **Leave the Fear Dimension** to go straight back to the exact spot you came from.
- **Enter yourself:** try any preset on yourself for a solo scare.
- When the nightmare ends, everyone returns to the exact spot where they were taken from.

### Mini Gems
- New power **Borrowed Shard**: create a **Mini Gem**, a temporary holographic copy of one of your stones.
- Choose exactly which powers it carries and how long it lasts (or keep it until you delete it).
- The first friend who receives it becomes its owner and gets a power wheel page with those powers, each with its own cooldown and magicule cost.
- Keep up to 6 active at once, see them all in the **My mini gems** list, and delete any of them at any time.
- When time runs out, the gem warns you and shatters.

### Visuals
- **Stones:** each stone now has its own 3D cut, in your inventory, on the gauntlet and in the center of the wheel.
- **Infinity Gauntlet:** brand new model with a sharper texture, also worn on your arm.
- **Power wheel:** redesigned, with an info panel on the right that fits any screen size (Shift for details) and a **favourites bar** for the powers you use most.
- **Gauntlet stone screen:** a ring of 3D sockets around the gauntlet with clear click hints.
- Casting a power now plays a small hand gesture.
- Stronger and clearer effects for many abilities (seismic waves, laser shards, energy orbs and beams, departures and more).
- Glowing outlines and soul sight now show through walls even with shaders and performance mods (Sodium, Iris).

### Mods that work together
- Powers that need another mod are hidden when that mod is missing, and nothing breaks.
- Summoned constructions bring their **Create** machines back to life, so motors, ejectors and contraptions keep working.
- The weighted ejector can launch entities standing on moving ships and physics bodies.

### Fixes
- Fixed broken accents in the Portuguese and English translations.
- Added missing Portuguese translations (Uru and Titanium-Gold blocks and nuggets, gauntlet skins, Cosmi-Rod tips and more).
- Leaving a world in the middle of a nightmare no longer leaves the next one stuck on an empty scene.
- Effects attached to your own body no longer block your view in first person.
- Revealed entities are no longer hidden by Entity Culling.
- Fear Control Room: the HUD hides while the panel is open, and creatures show their real names.

## 1.0.0
First official release! A cozy update with new abilities, quality-of-life touches and fresh visuals. Have fun! ✨

### Highlights
- New abilities for every stone, new stone combinations and new Infinity Gauntlet powers.
- Power wheel: a second page for each stone (scroll over the center) and a stats panel when holding Shift.
- Abilities use a bit of your magicules when you cast them.

### Infinity Gauntlet
- Your stones now stay safely inside the gauntlet when you drop it, store it in a chest or pick it back up.
- New gauntlet page at the top of the power wheel, with little lights showing which stones are in place.
- New stone screen: click a socket to take a stone out, or click a stone to put it in. "Insert all" and "Remove all" buttons are there too.
- The gauntlet is recognized wherever you carry it: in your hands, in the accessory slot or in your inventory.

### Abilities
- **Sky Fist:** a much bigger and prettier arm now comes down from a magic circle in the sky.
- **Climate Zone:** nine new climates: Blizzard, Ashfall, Cherry Blossom, Supercell, Meteor Shower, Toxic Fog, Starry Night, Heatwave and Rainbow.
- **Paint the World:** a palette menu, with a "Back to normal" option whenever you want your world back.
- **Lucid Dream:** now a fun building tool, with a golden preview, a shape menu, size on the scroll wheel and undo.
- **Harmless Form:** now really turns players and mobs into chickens. 🐔
- **Nightmare:** spookier than ever, with darkness, strange sounds and shadows at the edge of your view.
- **Soul World:** leaving brings you and your friends back to the exact spot where you entered.

### Skill tree
- Fixed a few abilities that couldn't be unlocked because they were overlapping other nodes.

### Claims (Open Parties and Claims)
- Claims protect blocks, so other players' builds stay safe.
- Playing with friends works everywhere: teleports, effects and abilities are no longer blocked by claims.

### Stability
- Bug fixes and small performance improvements.
