# StandGen 0.2.9f (Fabric 1.20.1)

Stands that are generated from **how you play**. Your actions decide your stand's type, look and abilities, and the stand
evolves together with your progress through the game. Inspired by the "stand" idea from JoJo, with no copied characters or assets.

- Requires: **Fabric Loader** + **Fabric API** (the only dependency), Minecraft 1.20.1, Java 17.
- Languages: English, Ukrainian (uk_ua), Russian (ru_ru), German (de_de).

## What's new in this update (0.2.9c to 0.2.9f)
- **Weapon form reworked: a real weapon.** The stand no longer flies around and attacks by itself. Press the summon key to **draw the weapon into your hand**; press it again
  to **put it away**, and it hangs on your back. The weapon is always manual (the `G` key does nothing for it). Skills, including the weapon throw, need the weapon in your hand.
- **Screen effect in Time Stop and Time Slow:** while you are inside the sphere the picture turns grey like an old film, with dark edges and a flash at the start.
- **Time Slow also slows arrows, tridents and other projectiles** inside the sphere (they fly at a quarter of their speed).
- **Time Stop now holds more things:** creepers no longer explode, lit TNT (also from redstone) and falling blocks stand still, minecarts stop. Fireworks are not frozen.
- **Operator commands accept a player:** every command now takes an optional player (for example `/stand stage 8 Name`). New: `/stand stat <power|speed|range|durability|precision|mastery> <0-100> [player]` forces a stat for testing, `/stand stat reset [player]` removes it.
- The stand can no longer be hurt or picked as a target by most mobs.
- **Time Slow now has a sphere** with a clock whose hands race around, instead of the slow ticking of Time Stop.
- **Time Stop details.** Frozen arrows and tridents keep their direction. Other players inside the sphere are frozen too: they cannot walk, jump, hit, use items or use their stand.
  Players who fall slowly drift down. The player who stopped time is not affected.
- **Mobs ignore your stand.** Piglins and other mobs no longer rush at the stand (even with gold armor on the player).
- **0.2.9d: build fix only.** The build now uses a mirror of Maven Central and retries, because GitHub sometimes gets "429 Too Many Requests" while downloading libraries. No gameplay changes.
- **Weapon form no longer attacks by itself.** An automatic strike at nearby enemies was left over from the Armor form and is now removed; you hit with the weapon yourself.
- **Time Stop now also freezes arrows and tridents** (including your own), and the thrown weapon of other players. The stand that stopped time is not stopped itself.
- **Stand Discs are given empty.** Put your stand on one by holding right-click, as before.
- **Weapon throw works like a trident.** When you throw the weapon it leaves your hand and your inventory, and it comes back to your hand together with the flying weapon.
  Until then you cannot draw another one. If your hands are full when it returns, it hangs on your back.
- **Swarm in manual control** now circles around you instead of staying beside you.
- **More varied stats.** Every stand now has its own talent spread: one stat is higher and another lower, so stands feel more different, and about 1 in 20 is a rare prodigy
  with an extra strong stat. Stats of existing stands are recalculated, so they may change a little.

## Getting a stand
- **Craft:** Arrow + Diamond + Gold Ingot (shapeless).
- **Find:** chests in desert pyramids, jungle temples, pillager outposts, shipwrecks, buried treasure, woodland mansions, strongholds,
  village temples, ruined portals, ancient cities, bastions and End cities. Also dropped by evokers, piglin brutes, elder guardians
  and (rarely) wither skeletons, and found as rare fishing treasure.
- **Use:** hold right-click with the Stand Arrow for about 1 second.
- **Multiplayer:** shoot the arrow from a bow or crossbow. The player it hits awakens a stand.
  The arrow is in the `minecraft:arrows` tag, so a bow may pick it from your inventory. Keep it in your off-hand to shoot it on purpose.

## Controls
All keys are rebindable: Options > Controls > Key Binds > **StandGen** (keyboard keys and mouse buttons).
Defaults:
| Key | Action |
|---|---|
| R | Summon / dismiss stand |
| G | Toggle AUTO / MANUAL control |
| K | Open the soul menu |
| Z (hold) | Manual attack: the stand punches where you look |
| X / C / V / B | Skill 1 (soul type) / skill 2 (second type, stage 2) / skill 3 (form, stage 3) / skill 4 (ultimate, stage 4) |

AUTO: the stand fights nearby hostile mobs by itself (small radius, except Swarm) and hits what you hit.
MANUAL: the stand only follows you and attacks while Z is held.

## How it works
- **Soul** = vanilla statistics (blocks mined, kills, blocks placed, distance travelled, bow use, deaths and damage taken).
  This gives a main type and a second type: Miner, Fighter, Builder, Traveler, Archer, Survivor.
- **Stage** = number of completed milestones (iron, diamonds, Nether, fortress, Wither, End, dragon, elytra). Higher stage means higher stats,
  more skills and a more impressive look.
- **Form** (chosen when you awaken, weighted by your soul): Humanoid (+precision), Armor (+durability), Weapon (+power), Swarm (+speed, range), Support, and the rare Elemental and Beast forms.
  Small details (horns, crest, spikes, lamp, halo, quiver...) depend on your type and a seed.
- **16 skills:** 6 by type, 4 by form, 6 ultimates (one per main type).

## Stats and the soul menu
Your stand and its stats appear in chat when it awakens and with `/stand info`. The **soul scores** (where your stand's type comes from) live in the soul menu: press **K** or use `/stand menu`.
- **Power:** damage of the stand, its skills and stand weapons. **Speed:** attack rate and shorter skill cooldowns. **Range:** reach and radius.
- **Precision:** critical-hit chance (up to 40%, x1.5 damage) for the stand and stand weapons.
- **Mastery:** improves skills that are not direct attacks (buffs, heals, utility): duration, strength and radius.
- **Durability:** shown only for the Armor form (armor points, toughness, knockback resistance).
- **Testing:** in creative mode (or as an operator) you can edit the soul scores and change the form in the soul menu.

## Multiplayer
- A player who has no stand **cannot see other players' stands** (the figure, the armor and its particles). Spectators see everything.
- All stand messages (awakening, evolution, `/stand info`) are private to the player. Nothing is broadcast to the server chat.

## Commands
`/stand info` prints your stand in chat. `/stand menu` opens the soul menu. For operators (all accept an optional player name at the end): `/stand awaken`, `/stand reset`, `/stand stage 0..8`, `/stand cooldown` (reset all cooldowns), `/stand stat ...` (force a stat), `/stand disc` (an empty disc) and `/stand disc copy` (a disc with a copy of a stand), all for testing.

## For developers
- `StatCollector.register(...)` lets other mods add soul scores. `Progression.addMilestone(...)` adds stage milestones.
- All player-facing text is in `assets/standgen/lang/*.json`. To add a language, copy `en_us.json` and translate it.
- New form: add a constant to `StandForm`, a model in `client/StandModels.java`, and a method in `client/StandRenderer.java`.
