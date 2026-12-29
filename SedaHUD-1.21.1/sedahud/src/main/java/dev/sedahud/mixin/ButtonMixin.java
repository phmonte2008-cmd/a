package dev.sedahud.mixin;

import dev.sedahud.Config;
import dev.sedahud.Draw;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.widget.ClickableWidget;
import net.minecraft.client.gui.widget.PressableWidget;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(PressableWidget.class)
public class ButtonMixin {
    @Inject(method = "renderWidget", at = @At("HEAD"), cancellable = true)
    private void seda$pill(DrawContext c, int mx, int my, float delta, CallbackInfo ci) {
        var b = Config.INSTANCE.boxes[16];
        if (!b.on) return;
        ci.cancel();
        ClickableWidget w = (ClickableWidget) (Object) this;
        Draw.use(b);
        boolean hover = w.isSelected() && w.active;
        Draw.round(c, w.getX(), w.getY(), w.getWidth(), w.getHeight(), w.getHeight() / 2,
                hover ? 0xF0FFFFFF : 0xB02A2F42);
        var font = MinecraftClient.getInstance().textRenderer;
        int color = hover ? 0xFF101018 : w.active ? 0xFFFFFFFF : 0xFF808080;
        c.drawText(font, w.getMessage().getString(), w.getX() + (w.getWidth() - font.getWidth(w.getMessage())) / 2,
                w.getY() + (w.getHeight() - 8) / 2, color, false);
        Draw.use(null);
    }
}
