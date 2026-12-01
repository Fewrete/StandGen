package dev.standgen.item;

import dev.standgen.StandGenMod;
import dev.standgen.stand.Progression;
import dev.standgen.stand.StandData;
import dev.standgen.stand.StandManager;
import dev.standgen.stand.StandRuntime;
import net.minecraft.client.item.TooltipContext;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.nbt.NbtElement;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;
import net.minecraft.util.Hand;
import net.minecraft.util.TypedActionResult;
import net.minecraft.util.UseAction;
import net.minecraft.world.World;

import java.util.List;

/**
 * Диск Стенда. Зберігає стенд (повний StandData у NBT, а також колір для тонування й ім'я для підказки).
 * Порожній диск: утримувати ПКМ, щоб записати на нього свій стенд (стенд зникає з гравця).
 * Повний диск: утримувати ПКМ, щоб прийняти стенд з диска. Власний стенд при цьому переходить на диск (обмін).
 */
public class StandDiscItem extends Item {
    public static final String KEY = "Stand";
    private static final int HOLD_TICKS = 30;

    public StandDiscItem(Settings settings) { super(settings); }

    public static boolean isFilled(ItemStack st) {
        return st.hasNbt() && st.getNbt().contains(KEY, NbtElement.COMPOUND_TYPE);
    }

    /** Записує стенд на диск (копія даних) разом з кольором і ім'ям для тонування й підказки. */
    public static void store(ItemStack st, StandData d) {
        NbtCompound n = st.getOrCreateNbt();
        n.put(KEY, d.toNbt());
        n.putInt("c1", d.color1);
        n.putString("dn", d.name);
    }

    public static void clear(ItemStack st) {
        NbtCompound n = st.getNbt();
        if (n == null) return;
        n.remove(KEY);
        n.remove("c1");
        n.remove("dn");
        if (n.isEmpty()) st.setNbt(null);
    }

    @Override
    public void appendTooltip(ItemStack stack, World world, List<Text> tooltip, TooltipContext context) {
        if (isFilled(stack)) {
            StandData d = StandData.fromNbt(stack.getNbt().getCompound(KEY));
            List<Text> lines = d.describe();
            int n = 3 + (d.element != dev.standgen.stand.Element.NONE ? 1 : 0) + (d.animal != dev.standgen.stand.Animal.NONE ? 1 : 0);
            for (int i = 0; i < n && i < lines.size(); i++) tooltip.add(lines.get(i));
            tooltip.add(Text.translatable("item.standgen.stand_disc.filled").formatted(Formatting.GRAY));
        } else {
            tooltip.add(Text.translatable("item.standgen.stand_disc.empty").formatted(Formatting.GRAY));
        }
    }

    @Override public int getMaxUseTime(ItemStack stack) { return HOLD_TICKS; }
    @Override public UseAction getUseAction(ItemStack stack) { return UseAction.BOW; }

    @Override
    public TypedActionResult<ItemStack> use(World world, PlayerEntity user, Hand hand) {
        ItemStack stack = user.getStackInHand(hand);
        if (!world.isClient && user instanceof ServerPlayerEntity sp && !isFilled(stack)
                && StandManager.get(sp.getServer()).get(sp.getUuid()) == null) {
            sp.sendMessage(Text.translatable("msg.standgen.disc_nostand").formatted(Formatting.RED), true);
            return TypedActionResult.fail(stack);
        }
        user.setCurrentHand(hand);
        return TypedActionResult.consume(stack);
    }

    @Override
    public void usageTick(World world, LivingEntity user, ItemStack stack, int remainingUseTicks) {
        if (world instanceof ServerWorld sw && remainingUseTicks % 4 == 0) {
            sw.spawnParticles(ParticleTypes.ENCHANT, user.getX(), user.getY() + 1.0, user.getZ(), 8, 0.5, 0.6, 0.5, 0.6);
        }
    }

    @Override
    public ItemStack finishUsing(ItemStack stack, World world, LivingEntity user) {
        if (world.isClient || !(user instanceof ServerPlayerEntity sp)) return stack;
        StandManager m = StandManager.get(sp.getServer());
        StandData own = m.get(sp.getUuid());

        if (isFilled(stack)) {
            // прийняти стенд з диска; власний (якщо є) переходить на диск
            StandData incoming = StandData.fromNbt(stack.getNbt().getCompound(KEY));
            incoming.shift = null;
            if (!sp.getAbilities().creativeMode) {
                // не в креативі стенд підлаштовується під прогрес нового власника (не може бути сильнішим за нього)
                incoming.stage = Math.min(incoming.stage, Progression.stage(sp));
                incoming.milestones = Progression.mask(sp);
            }
            incoming.recalc();
            StandRuntime.dismiss(sp);
            m.put(sp.getUuid(), incoming);
            if (own != null) store(stack, own); else clear(stack);
            StandGenMod.sendHasStand(sp, true);
            StandGenMod.sendStandData(sp);
            sp.sendMessage(Text.translatable(own != null ? "msg.standgen.disc_swapped" : "msg.standgen.disc_inserted")
                    .formatted(Formatting.LIGHT_PURPLE), true);
            for (Text t : incoming.describe()) sp.sendMessage(t);
        } else if (own != null) {
            // записати свій стенд на порожній диск
            StandRuntime.dismiss(sp);
            own.shift = null;
            store(stack, own);
            m.remove(sp.getUuid());
            StandGenMod.sendHasStand(sp, false);
            StandGenMod.sendStandData(sp);
            sp.sendMessage(Text.translatable("msg.standgen.disc_stored").formatted(Formatting.LIGHT_PURPLE), true);
        }
        world.playSound(null, sp.getX(), sp.getY(), sp.getZ(), SoundEvents.BLOCK_ENCHANTMENT_TABLE_USE, SoundCategory.PLAYERS, 1f, 1.2f);
        return stack;
    }
}
