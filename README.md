# StandGen 0.2.8c (Fabric 1.20.1)

Stands that are generated from **how you play**. Your actions decide your stand's type, look and abilities, and the stand
evolves together with your progress through the game. Inspired by the "stand" idea from JoJo, with no copied characters or assets.

- Requires: **Fabric Loader** + **Fabric API** (the only dependency), Minecraft 1.20.1, Java 17.
- Languages: English, Ukrainian (uk_ua), Russian (ru_ru), German (de_de).

## What's new in this update (0.2.8c)
- **Stand Discs (creative only for now).** A disc stores a whole stand. Hold right-click on an **empty disc** to put your stand onto it, and hold right-click on a
  **filled disc** to take the stand from it; your own stand then goes onto the disc (a swap). The disc takes the colour of the stand it holds.
  Outside creative a taken stand cannot be stronger than your own progress. Operators can use `/stand disc` to get a disc with a copy of their stand.
- **Ultimates are weaker until you enter the End.** Every ultimate (slot 4) works at about 65% of its damage, radius, duration and healing until then, and at full strength afterwards.
  The soul menu marks such an ultimate while it is weakened.
- **Time Stop moved to the End.** The Traveller (Runner) ultimate is now **Time Slow** (enemies in a radius are slowed and weakened, you speed up).
  It turns into the full **Time Stop** once you have entered the End.
- **Beast stands can be ridden by a skill.** Slot 1 of the Horse, Bear and Eagle is now **Ride** (Eagle: **Take-off**); the `H` key still works too.
  Their former second skill moved to slot 3, the Dog keeps its normal slot 1 skill. Beasts now walk on the ground, step up one block and no longer pass through walls;
  if one gets stuck or left behind it reappears next to you.
- **Transformation of the Elemental stand** now also includes **Beast** (the animal that fits your soul best), and Support and Beast bring their own skills.
  Cycle: Elemental, Weapon, Armor, Support, Beast, Elemental.
- **Soul menu (creative / operator):** the element and colour buttons show only on the Elemental form, the animal button only on the Beast form.
  The rare colour is now switched by its own button, and it resets when the form changes.

### Earlier in this version line
- Element colours: Fire (orange), Water (blue), Ice (light cyan), Sand (yellow), each with a rare alternative (Blue Fire, Tropical Water, Deep Blue Ice, Red Sand).
- Transformation animation: the form twists and shrinks into a spiral of element particles, then the new form unfolds.
- **Beast form:** Dog, Bear, Eagle and Horse with their own models, behaviour, skills and passives. The Eagle grips you from above so you glide like with elytra.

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
`/stand info` prints your stand in chat. `/stand menu` opens the soul menu. For operators: `/stand awaken`, `/stand reset`, `/stand stage 0..8` (for testing skills).

## For developers
- `StatCollector.register(...)` lets other mods add soul scores. `Progression.addMilestone(...)` adds stage milestones.
- All player-facing text is in `assets/standgen/lang/*.json`. To add a language, copy `en_us.json` and translate it.
- New form: add a constant to `StandForm`, a model in `client/StandModels.java`, and a method in `client/StandRenderer.java`.
