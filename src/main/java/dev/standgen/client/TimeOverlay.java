package dev.standgen.client;

import dev.standgen.entity.StandFxEntity;
import net.fabricmc.fabric.api.client.rendering.v1.HudRenderCallback;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.util.math.MathHelper;

/**
 * Ефект на екрані, поки гравець усередині сфери Зупинки або Сповільнення часу: сірий серпанок (наче чорно-біле кіно),
 * темна віньєтка вгорі й внизу та спалах на початку. Рахується за найближчою сферою (StandFxEntity SPHERE).
 */
public final class TimeOverlay {
    private TimeOverlay() {}

    public static void register() {
        HudRenderCallback.EVENT.register(TimeOverlay::render);
    }

    private static void render(DrawContext ctx, float tickDelta) {
        MinecraftClient mc = MinecraftClient.getInstance();
        if (mc.world == null || mc.player == null) return;

        float fade = 0f;          // 0..1, наскільки сильно ефект
        boolean slow = false;     // Сповільнення (м'якший синюватий ефект)
        float flash = 0f;         // спалах на початку Зупинки часу
        for (StandFxEntity e : mc.world.getEntitiesByClass(StandFxEntity.class, mc.player.getBoundingBox().expand(40),
                x -> x.getFx() == StandFxEntity.SPHERE)) {
            float t = e.getTicks() + tickDelta;
            float grow = MathHelper.clamp(t / 8f, 0f, 1f);
            grow = 1f - (1f - grow) * (1f - grow) * (1f - grow);
            float shrink = MathHelper.clamp((e.getLife() - t) / 10f, 0f, 1f);
            float rad = e.getSize() * Math.min(grow, shrink * shrink);
            if (mc.player.squaredDistanceTo(e) > rad * rad) continue;       // гравець поза сферою
            float f = Math.min(grow, shrink);
            if (f > fade) {
                fade = f;
                slow = e.getWeaponKind() == 1;
            }
            if (e.getWeaponKind() == 0 && t < 5f) flash = Math.max(flash, (5f - t) / 5f);
        }
        if (fade <= 0.01f) return;

        int w = ctx.getScaledWindowWidth(), h = ctx.getScaledWindowHeight();
        // сірий серпанок: знебарвлює картинку (чорно-біле кіно); для Сповільнення слабший і трохи синій
        int veil = (int) (fade * (slow ? 46 : 92));
        int rgb = slow ? 0x8C98B0 : 0x888888;
        ctx.fill(0, 0, w, h, (veil << 24) | rgb);
        // віньєтка: затемнення вгорі й внизу
        int vig = (int) (fade * (slow ? 70 : 130));
        ctx.fillGradient(0, 0, w, h / 3, (vig << 24), 0x00000000);
        ctx.fillGradient(0, h - h / 3, w, h, 0x00000000, (vig << 24));
        if (flash > 0f) ctx.fill(0, 0, w, h, ((int) (flash * 150) << 24) | 0xFFFFFF);
    }
}
