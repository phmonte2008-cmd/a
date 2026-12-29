package dev.sedahud;

import net.fabricmc.fabric.api.event.player.AttackEntityCallback;
import net.minecraft.entity.Entity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.particle.DustParticleEffect;
import net.minecraft.particle.ParticleEffect;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.util.ActionResult;
import net.minecraft.world.World;
import org.joml.Vector3f;

/** Particulas locais ao bater: so voce ve. */
public class HitEffects {
    public static final String[] NAMES = {"Galáxia", "Corações", "Fogo", "Fogo azul", "Cerejeira", "Magia", "Totem", "Cor"};

    static void register() {
        AttackEntityCallback.EVENT.register((player, world, hand, entity, hit) -> {
            if (world.isClient && !player.isSpectator() && entity instanceof LivingEntity
                    && Config.INSTANCE.boxes[17].on) spawn(world, entity);
            return ActionResult.PASS;
        });
    }

    private static void spawn(World world, Entity target) {
        Config.Box b = Config.INSTANCE.boxes[17];
        int rgb = Config.COLORS[Math.floorMod(b.color, Config.COLORS.length)];
        DustParticleEffect dust = new DustParticleEffect(
                new Vector3f((rgb >> 16 & 255) / 255f, (rgb >> 8 & 255) / 255f, (rgb & 255) / 255f), 1.2f);
        ParticleEffect main = switch (b.effect) {
            case 1 -> ParticleTypes.HEART;
            case 2 -> ParticleTypes.FLAME;
            case 3 -> ParticleTypes.SOUL_FIRE_FLAME;
            case 4 -> ParticleTypes.CHERRY_LEAVES;
            case 5 -> ParticleTypes.ENCHANT;
            case 6 -> ParticleTypes.TOTEM_OF_UNDYING;
            case 7 -> dust;
            default -> ParticleTypes.END_ROD;
        };
        double x = target.getX(), y = target.getY() + target.getHeight() / 2, z = target.getZ();
        int n = Math.round(24 * b.scale);
        for (int i = 0; i < n; i++) {
            double a = i * Math.PI * 2 / n;
            if (b.effect == 0) {
                // galaxia: dois bracos em espiral na cor escolhida + estrelas
                double r = 0.2 + 1.1 * i / n, s = i * 0.5 + (i % 2) * Math.PI;
                world.addParticle(dust, x + Math.cos(s) * r, y + (world.random.nextDouble() - 0.5) * 0.3,
                        z + Math.sin(s) * r, 0, 0, 0);
                if (i % 3 != 0) continue;
            }
            world.addParticle(main, x + Math.cos(a) * 0.5, y + (world.random.nextDouble() - 0.5),
                    z + Math.sin(a) * 0.5, Math.cos(a) * 0.08, 0.04, Math.sin(a) * 0.08);
        }
    }
}
