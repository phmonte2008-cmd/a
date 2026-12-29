package dev.sedahud.mixin;

import dev.sedahud.Config;
import dev.sedahud.Draw;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.hud.InGameHud;
import net.minecraft.client.render.RenderTickCounter;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(InGameHud.class)
public class InGameHudMixin {
    @Unique private final Draw.Smooth seda$slot = new Draw.Smooth();
    @Unique private final Draw.Smooth seda$hp = new Draw.Smooth();
    @Unique private final Draw.Smooth seda$trail = new Draw.Smooth();

    @Inject(method = "renderHotbar", at = @At("HEAD"), cancellable = true)
    private void seda$hotbar(DrawContext c, RenderTickCounter tick, CallbackInfo ci) {
        MinecraftClient mc = MinecraftClient.getInstance();
        if (!Config.INSTANCE.boxes[13].on || mc.player == null) return;
        var cfg = Config.INSTANCE.boxes[13];
        Draw.use(cfg);
        ci.cancel();
        var inv = mc.player.getInventory();
        int x = c.getScaledWindowWidth() / 2 - 91, y = c.getScaledWindowHeight() - 23;
        Draw.round(c, x, y, 182, 22, 8, Draw.BG);
        int sel = Math.round(x + 1 + seda$slot.to(inv.selectedSlot * 20, 18));
        Draw.round(c, sel, y + 1, 20, 20, 7, 0x70FFFFFF);
        int outline = cfg.outline;
        if (outline > 0) Draw.ring(c, x - 1, y - 1, 184, 24, 9, outline == 2 ? Draw.rainbow(0) : Draw.ACCENT);
        for (int i = 0; i < 9; i++) {
            ItemStack s = inv.getStack(i);
            if (cfg.extra && s.hasGlint()) {
                int rgb = (outline == 2 ? Draw.rainbow(i * 200) : Draw.ACCENT) & 0xFFFFFF;
                Draw.ring(c, x + 1 + i * 20, y + 1, 20, 20, 7, 0xE0000000 | rgb);
                Draw.ring(c, x + 2 + i * 20, y + 2, 18, 18, 6, 0x60000000 | rgb);
            }
            seda$item(c, s, x + 3 + i * 20, y + 3);
        }
        ItemStack off = mc.player.getOffHandStack();
        if (!off.isEmpty()) {
            Draw.round(c, x - 28, y, 22, 22, 8, Draw.BG);
            seda$item(c, off, x - 25, y + 3);
        }
    }

    @Unique
    private void seda$item(DrawContext c, ItemStack s, int x, int y) {
        c.drawItem(s, x, y);
        c.drawItemInSlot(MinecraftClient.getInstance().textRenderer, s, x, y);
    }

    @Inject(method = "renderHealthBar", at = @At("HEAD"), cancellable = true)
    private void seda$health(DrawContext c, PlayerEntity player, int x, int y, int lines, int regen,
                             float maxHealth, int lastHealth, int health, int absorption,
                             boolean blinking, CallbackInfo ci) {
        if (!Config.INSTANCE.boxes[14].on) return;
        Draw.use(Config.INSTANCE.boxes[14]);
        ci.cancel();
        float max = Math.max(1, maxHealth);
        float now = seda$hp.to(player.getHealth(), 14);
        float trail = seda$trail.to(player.getHealth(), 3);
        Draw.round(c, x, y, 81, 9, 4, Draw.BG);
        seda$bar(c, x, y, trail / max, 0xFFFFD27A);
        seda$bar(c, x, y, now / max, absorption > 0 ? 0xFFFFC83D : Draw.ACCENT);
        String text = String.valueOf((int) Math.ceil(player.getHealth() + absorption));
        var font = MinecraftClient.getInstance().textRenderer;
        c.drawText(font, text, x + 40 - font.getWidth(text) / 2, y + 1, 0xFFFFFFFF, true);
    }

    @Inject(method = "renderCrosshair", at = @At("HEAD"), cancellable = true)
    private void seda$crosshair(DrawContext c, RenderTickCounter tick, CallbackInfo ci) {
        var b = Config.INSTANCE.boxes[15];
        if (!b.on || !MinecraftClient.getInstance().options.getPerspective().isFirstPerson()) return;
        ci.cancel();
        Draw.use(b);
        int color = b.outline == 2 ? Draw.rainbow(0) : Draw.ACCENT;
        int x = c.getScaledWindowWidth() / 2, y = c.getScaledWindowHeight() / 2;
        double r = 4 * b.scale;
        for (int i = 0; i < 32; i++) {
            int px = x + (int) Math.round(r * Math.cos(i * Math.PI / 16));
            int py = y + (int) Math.round(r * Math.sin(i * Math.PI / 16));
            c.fill(px, py, px + 1, py + 1, color);
        }
    }

    @Unique
    private void seda$bar(DrawContext c, int x, int y, float ratio, int color) {
        int w = Math.round(81 * Math.max(0, Math.min(1, ratio)));
        if (w > 1) Draw.round(c, x, y, w, 9, 4, color);
    }
}
