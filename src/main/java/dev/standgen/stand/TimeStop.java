package dev.standgen.stand;

import dev.standgen.entity.StandFxEntity;
import net.fabricmc.fabric.api.event.player.AttackBlockCallback;
import net.fabricmc.fabric.api.event.player.AttackEntityCallback;
import net.fabricmc.fabric.api.event.player.UseBlockCallback;
import net.fabricmc.fabric.api.event.player.UseEntityCallback;
import net.fabricmc.fabric.api.event.player.UseItemCallback;
import net.minecraft.entity.Entity;
import net.minecraft.entity.FallingBlockEntity;
import net.minecraft.entity.TntEntity;
import net.minecraft.entity.mob.CreeperEntity;
import net.minecraft.entity.projectile.FireworkRocketEntity;
import net.minecraft.entity.vehicle.AbstractMinecartEntity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.entity.effect.StatusEffects;
import net.minecraft.entity.mob.MobEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.entity.projectile.ProjectileEntity;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.util.ActionResult;
import net.minecraft.util.TypedActionResult;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.Vec3d;

import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * Зупинка часу: у сфері навколо місця здібності моби й чужі снаряди по-справжньому завмирають
 * (без руху, без гравітації, без цілі), а власник рухається вільно. Коли час спливає, усе відновлюється.
 */
public final class TimeStop {
    private TimeStop() {}

    private static final class Frozen {
        final boolean noGravity;
        final Vec3d velocity;
        /** Для снарядів: майже нульова швидкість у ТОМУ Ж напрямку, щоб стріла не крутилась і зберігала нахил. */
        final Vec3d hold;
        Frozen(boolean noGravity, Vec3d velocity, Vec3d hold) { this.noGravity = noGravity; this.velocity = velocity; this.hold = hold; }
    }

    private static final class Zone {
        final UUID owner;
        final ServerWorld world;
        final Vec3d center;
        final double radius;
        final int end;
        final int color1, color2;
        /** 0 = повна зупинка часу; більше нуля = Сповільнення часу (снаряди летять із цією часткою швидкості). */
        final double slow;
        final Map<UUID, Frozen> frozen = new HashMap<>();
        Zone(UUID owner, ServerWorld world, Vec3d center, double radius, int end, int c1, int c2) {
            this(owner, world, center, radius, end, c1, c2, 0.0);
        }
        Zone(UUID owner, ServerWorld world, Vec3d center, double radius, int end, int c1, int c2, double slow) {
            this.owner = owner; this.world = world; this.center = center; this.radius = radius;
            this.end = end; this.color1 = c1; this.color2 = c2; this.slow = slow;
        }
    }

    private static final Map<UUID, Zone> ZONES = new HashMap<>();

    public static boolean isActive(UUID owner) { return ZONES.containsKey(owner); }

    /** Швидкість завислого снаряда (блоків за тік): майже стоїть, але дивиться в той самий бік. За 8 с зсувається менш ніж на пів блока. */
    private static final double HOLD_SPEED = 0.0016;
    /** Чи завмирають ІНШІ гравці у зоні. Вимкнути = гравці вільно діють під час чужої Зупинки часу. */
    public static final boolean FREEZE_PLAYERS = true;

    /** Чи гравець завмер у чужій Зупинці часу (не може бити, користуватися предметами й стендом). */
    public static boolean isPlayerFrozen(net.minecraft.entity.player.PlayerEntity p) {
        if (!FREEZE_PLAYERS || ZONES.isEmpty() || p.getWorld().isClient || p.isSpectator()) return false;
        for (Zone z : ZONES.values()) {
            if (z.slow > 0 || z.world != p.getWorld() || z.owner.equals(p.getUuid())) continue;
            if (p.squaredDistanceTo(z.center) <= z.radius * z.radius) return true;
        }
        return false;
    }

    /** Блокує удари й користування предметами у завмерлих гравців. Викликати один раз при запуску мода. */
    public static void register() {
        AttackEntityCallback.EVENT.register((player, world, hand, entity, hit) ->
                isPlayerFrozen(player) ? ActionResult.FAIL : ActionResult.PASS);
        AttackBlockCallback.EVENT.register((player, world, hand, pos, dir) ->
                isPlayerFrozen(player) ? ActionResult.FAIL : ActionResult.PASS);
        UseBlockCallback.EVENT.register((player, world, hand, hit) ->
                isPlayerFrozen(player) ? ActionResult.FAIL : ActionResult.PASS);
        UseEntityCallback.EVENT.register((player, world, hand, entity, hit) ->
                isPlayerFrozen(player) ? ActionResult.FAIL : ActionResult.PASS);
        UseItemCallback.EVENT.register((player, world, hand) ->
                isPlayerFrozen(player) ? TypedActionResult.fail(player.getStackInHand(hand)) : TypedActionResult.pass(player.getStackInHand(hand)));
    }

    /**
     * Чи завис цей об'єкт у чужій зупинці часу (для зброї, що летить, яку рухає сам мод). Стенд, що зупинив час, не зупиняється,
     * а зброя інших гравців зупиняється (для кооперативу).
     */
    public static boolean isFrozenFor(Entity e, UUID entityOwner) {
        if (ZONES.isEmpty() || e.getWorld().isClient) return false;
        for (Zone z : ZONES.values()) {
            if (z.slow > 0 || z.world != e.getWorld()) continue;
            if (entityOwner != null && z.owner.equals(entityOwner)) continue;
            if (e.squaredDistanceTo(z.center) <= z.radius * z.radius) return true;
        }
        return false;
    }

    public static void start(ServerPlayerEntity p, ServerWorld w, StandData d, double radius, int dur) {
        Zone old = ZONES.remove(p.getUuid());
        if (old != null) release(old, false);
        Vec3d c = p.getPos();
        ZONES.put(p.getUuid(), new Zone(p.getUuid(), w, c, radius, p.getServer().getTicks() + dur, d.color1, d.color2));
        // сфера живе трохи довше за заморозку: останні тіки вона стискається, і час "повертається"
        StandFxEntity.spawnSphere(w, c, d.color1, d.color2, (float) radius, dur + 10);
        StandFxEntity.spawnPulse(w, c, d.color1, d.color2, (float) radius, 14);
        w.playSound(null, c.x, c.y, c.z, SoundEvents.ENTITY_ENDERMAN_TELEPORT, SoundCategory.PLAYERS, 1f, 0.5f);
        w.playSound(null, c.x, c.y, c.z, SoundEvents.BLOCK_BEACON_ACTIVATE, SoundCategory.PLAYERS, 1f, 0.5f);
    }

    /** Сповільнення часу: снаряди в зоні летять повільніше (мобів сповільнює сама здібність). Сферу малює здібність. */
    public static void startSlow(ServerPlayerEntity p, ServerWorld w, StandData d, double radius, int dur) {
        Zone old = ZONES.remove(p.getUuid());
        if (old != null) release(old, false);
        ZONES.put(p.getUuid(), new Zone(p.getUuid(), w, p.getPos(), radius, p.getServer().getTicks() + dur, d.color1, d.color2, 0.25));
    }

    /** Щотіка (END_SERVER_TICK). */
    public static void tick(MinecraftServer server) {
        if (ZONES.isEmpty()) return;
        int now = server.getTicks();
        Iterator<Zone> it = ZONES.values().iterator();
        while (it.hasNext()) {
            Zone z = it.next();
            ServerPlayerEntity owner = server.getPlayerManager().getPlayer(z.owner);
            if (now >= z.end || owner == null || !owner.isAlive() || owner.getWorld() != z.world) {
                release(z, true);
                it.remove();
                continue;
            }
            apply(z, owner, now);
        }
    }

    /** Зупинка сервера: повернути всім гравітацію, щоб "NoGravity" не збереглося у світі. */
    public static void endAll() {
        for (Zone z : ZONES.values()) release(z, false);
        ZONES.clear();
    }

    private static void apply(Zone z, ServerPlayerEntity owner, int now) {
        double r = z.radius;
        Box box = new Box(z.center.x - r, z.center.y - r, z.center.z - r, z.center.x + r, z.center.y + r, z.center.z + r);
        Set<UUID> seen = new HashSet<>();
        for (Entity e : z.world.getOtherEntities(owner, box)) {
            if (e.squaredDistanceTo(z.center) > r * r) continue;
            UUID id = e.getUuid();
            Frozen f = z.frozen.get(id);
            if (e instanceof FireworkRocketEntity) continue;       // феєрверки лишаємо як є: їхній запас польоту не можна призупинити, вони б просто зникали
            if (e instanceof ProjectileEntity pe) {
                if (f == null) {
                    Vec3d v0 = pe.getVelocity();
                    if (v0.lengthSquared() < 0.0025) continue;                 // уже встромлена стріла
                    // повна зупинка: майже нуль у тому ж напрямку; сповільнення: та сама швидкість, помножена на частку, без гравітації
                    Vec3d hold = z.slow > 0 ? v0.multiply(z.slow) : v0.normalize().multiply(HOLD_SPEED);
                    z.frozen.put(id, new Frozen(pe.hasNoGravity(), v0, hold));
                    pe.setNoGravity(true);
                    pe.setVelocity(hold);                                      // не нуль, щоб напрямок (нахил стріли) не скидався
                    pe.velocityModified = true;
                } else {
                    pe.setVelocity(f.hold);
                    if (now % 10 == 0) pe.velocityModified = true;
                }
                seen.add(id);
            } else if (z.slow > 0) {
                continue;                                              // Сповільнення діє лише на снаряди
            } else if (e instanceof TntEntity tnt) {
                // запалений ТНТ (у т. ч. від редстоуну) не вибухає, поки час зупинено
                if (f == null) {
                    z.frozen.put(id, new Frozen(tnt.hasNoGravity(), Vec3d.ZERO, Vec3d.ZERO));
                    tnt.setNoGravity(true);
                }
                tnt.setVelocity(Vec3d.ZERO);
                tnt.setFuse(tnt.getFuse() + 1);
                seen.add(id);
            } else if (e instanceof FallingBlockEntity fb) {
                if (f == null) {
                    z.frozen.put(id, new Frozen(fb.hasNoGravity(), Vec3d.ZERO, Vec3d.ZERO));
                    fb.setNoGravity(true);
                }
                fb.setVelocity(Vec3d.ZERO);
                seen.add(id);
            } else if (e instanceof AbstractMinecartEntity mc) {
                mc.setVelocity(Vec3d.ZERO);                            // вагонетки стоять на місці
            } else if (e instanceof ServerPlayerEntity sp) {
                // інші гравці завмирають: не ходять (Сповільнення), не стрибають (інакше пересувалися б стрибками з бігу), повільно падають
                if (FREEZE_PLAYERS && !sp.isSpectator() && now % 4 == 0) {
                    sp.addStatusEffect(new StatusEffectInstance(StatusEffects.SLOWNESS, 8, 6, false, false));
                    sp.addStatusEffect(new StatusEffectInstance(StatusEffects.JUMP_BOOST, 8, -10, false, false));
                    sp.addStatusEffect(new StatusEffectInstance(StatusEffects.SLOW_FALLING, 8, 0, false, false));
                }
            } else if (e instanceof LivingEntity le) {
                if (le instanceof PlayerEntity || !Abilities.validTarget(le, owner)) continue;
                if (f == null) {
                    z.frozen.put(id, new Frozen(le.hasNoGravity(), Vec3d.ZERO, Vec3d.ZERO));
                    le.setNoGravity(true);
                    le.velocityModified = true;
                }
                le.setVelocity(Vec3d.ZERO);
                if (le instanceof CreeperEntity cr) {                  // кріпер не підривається: запал щотіка скидається
                    cr.setFuseSpeed(-1);
                    cr.setTarget(null);
                }
                if (now % 4 == 0) {
                    le.addStatusEffect(new StatusEffectInstance(StatusEffects.SLOWNESS, 8, 6, false, false));
                    le.addStatusEffect(new StatusEffectInstance(StatusEffects.WEAKNESS, 8, 3, false, false));
                    if (le instanceof MobEntity mob) {
                        mob.setTarget(null);          // не атакує і не підпалює кріпер
                        mob.getNavigation().stop();
                    }
                }
                seen.add(id);
            }
        }
        // хто вийшов із зони або зник: відпустити
        Iterator<Map.Entry<UUID, Frozen>> it = z.frozen.entrySet().iterator();
        while (it.hasNext()) {
            Map.Entry<UUID, Frozen> en = it.next();
            if (seen.contains(en.getKey())) continue;
            Entity ent = z.world.getEntity(en.getKey());
            if (ent != null) restore(ent, en.getValue());
            it.remove();
        }
    }

    private static void restore(Entity e, Frozen f) {
        e.setNoGravity(f.noGravity);
        if (e instanceof ProjectileEntity) {
            e.setVelocity(f.velocity);
            e.velocityModified = true;
        }
    }

    private static void release(Zone z, boolean effects) {
        for (Map.Entry<UUID, Frozen> en : z.frozen.entrySet()) {
            Entity ent = z.world.getEntity(en.getKey());
            if (ent != null) restore(ent, en.getValue());
        }
        z.frozen.clear();
        if (effects) {
            Vec3d c = z.center;
            StandFxEntity.spawnPulse(z.world, c, z.color2, z.color1, (float) z.radius, 14);
            z.world.playSound(null, c.x, c.y, c.z, SoundEvents.BLOCK_BEACON_DEACTIVATE, SoundCategory.PLAYERS, 1f, 0.6f);
        }
    }
}
