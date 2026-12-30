package dev.kzn.sound.client;

import dev.kzn.sound.Look;
import net.fabricmc.fabric.api.client.rendering.v1.WorldRenderContext;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.AbstractClientPlayerEntity;
import net.minecraft.client.render.RenderLayer;
import net.minecraft.client.render.VertexConsumer;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.RotationAxis;
import net.minecraft.util.math.Vec3d;
import org.joml.Matrix4f;
import java.util.*;

/** Pets e cosméticos, desenhados como blocos coloridos (modelos originais). */
public class Wearables {
    public static final Map<UUID, Look> LOOKS = new HashMap<>();
    private static final Map<UUID, Vec3d> PET_POS = new HashMap<>();
    private static long lastFrame;

    public static final String[] PETS = {"Nenhum", "Dragãozinho", "Fantasminha", "Gato Alado", "Abelha Lunar", "Robô Drone"};
    public static final String[] CATEGORIES = {"Estilo Anime", "Heróis", "Fantasia", "Games & Sci-fi"};
    // o índice é o bit salvo na configuração; 3 itens por categoria
    public static final String[] COSMETICS = {
            "Orelhas de Raposa", "Faixa Ninja", "Espada nas Costas",
            "Capa Heroica", "Máscara", "Asas de Penas",
            "Chapéu de Mago", "Coroa", "Chifres",
            "Visor Neon", "Mochila a Jato", "Fones Gamer"};

    public static void render(WorldRenderContext ctx) {
        MinecraftClient mc = MinecraftClient.getInstance();
        if (!Config.I.enabled || mc.world == null || ctx.consumers() == null) return;
        float delta = ctx.tickCounter().getTickDelta(false);
        Vec3d cam = ctx.camera().getPos();
        MatrixStack m = ctx.matrixStack();
        VertexConsumer out = ctx.consumers().getBuffer(RenderLayer.getDebugQuads());
        long now = System.currentTimeMillis();
        double step = Math.min(1, (now - lastFrame) / 250.0);
        lastFrame = now;
        double range = new int[]{16, 32, 64}[Math.floorMod(Config.I.quality, 3)];

        for (AbstractClientPlayerEntity p : mc.world.getPlayers()) {
            boolean self = p == mc.player;
            Look look = self ? new Look(p.getUuid(), Config.I.pet, Config.I.cosmetics) : LOOKS.get(p.getUuid());
            if (look == null || p.isInvisible() || p.isSpectator()) continue;
            Vec3d pos = p.getLerpedPos(delta);
            if (pos.squaredDistanceTo(cam) > range * range) continue;
            float yaw = MathHelper.lerpAngleDegrees(delta, p.prevBodyYaw, p.bodyYaw);

            boolean firstPerson = self && mc.options.getPerspective().isFirstPerson();
            if (Config.I.showCosmetics && look.cosmetics() != 0 && !firstPerson
                    && !p.isSleeping() && !p.isSwimming() && !p.isFallFlying()) {
                m.push();
                m.translate(pos.x - cam.x, pos.y - cam.y - (p.isInSneakingPose() ? .2 : 0), pos.z - cam.z);
                m.multiply(RotationAxis.POSITIVE_Y.rotationDegrees(-yaw));
                for (int i = 0; i < COSMETICS.length; i++)
                    if ((look.cosmetics() & 1 << i) != 0) cosmetic(out, m, i, now);
                m.pop();
            }
            if (Config.I.showPets && look.pet() > 0 && look.pet() < PETS.length) {
                double rad = Math.toRadians(yaw);
                // atrás e à direita do jogador
                Vec3d target = pos.add(-Math.cos(rad) * .9 + Math.sin(rad) * .6, 1.6,
                        -Math.sin(rad) * .9 - Math.cos(rad) * .6);
                Vec3d old = PET_POS.getOrDefault(p.getUuid(), target);
                Vec3d next = old.squaredDistanceTo(target) > 100 ? target : old.lerp(target, step);
                PET_POS.put(p.getUuid(), next);
                m.push();
                m.translate(next.x - cam.x, next.y - cam.y + Math.sin(now / 300.0) * .08, next.z - cam.z);
                m.multiply(RotationAxis.POSITIVE_Y.rotationDegrees(-yaw));
                pet(out, m, look.pet(), now);
                m.pop();
            }
        }
    }

    /** Caixa centrada em (x,y,z); medidas em "pixels" de 1/16 de bloco. +Z é a frente. */
    private static void box(VertexConsumer v, MatrixStack s, float x, float y, float z,
                            float w, float h, float d, int rgb) {
        Matrix4f m = s.peek().getPositionMatrix();
        float x0 = (x - w / 2) / 16, x1 = (x + w / 2) / 16, y0 = (y - h / 2) / 16, y1 = (y + h / 2) / 16;
        float z0 = (z - d / 2) / 16, z1 = (z + d / 2) / 16;
        float[][][] faces = {
                {{x0, y1, z0}, {x0, y1, z1}, {x1, y1, z1}, {x1, y1, z0}},
                {{x0, y0, z0}, {x1, y0, z0}, {x1, y0, z1}, {x0, y0, z1}},
                {{x0, y0, z1}, {x1, y0, z1}, {x1, y1, z1}, {x0, y1, z1}},
                {{x0, y0, z0}, {x0, y1, z0}, {x1, y1, z0}, {x1, y0, z0}},
                {{x0, y0, z0}, {x0, y0, z1}, {x0, y1, z1}, {x0, y1, z0}},
                {{x1, y0, z0}, {x1, y1, z0}, {x1, y1, z1}, {x1, y0, z1}}};
        float[] shade = {1f, .55f, .9f, .75f, .68f, .68f};
        for (int i = 0; i < 6; i++) {
            int c = 0xff000000 | (int) ((rgb >> 16 & 255) * shade[i]) << 16
                    | (int) ((rgb >> 8 & 255) * shade[i]) << 8 | (int) ((rgb & 255) * shade[i]);
            for (float[] p : faces[i]) v.vertex(m, p[0], p[1], p[2]).color(c);
        }
    }

    // cabeça: y 24 a 32, de -4 a 4; tronco: y 12 a 24, z -2 a 2
    private static void cosmetic(VertexConsumer v, MatrixStack m, int id, long now) {
        float wave = (float) Math.sin(now / 250.0);
        for (int side = -1; side <= 1; side += 2) {
            if (id == 0) { box(v, m, side * 3, 34, 0, 2.5f, 4, 1.5f, 0xf08a3c); box(v, m, side * 3, 33.5f, .9f, 1.2f, 2.5f, .4f, 0xfff0e0); }
            if (id == 5) for (int k = 0; k < 4; k++)
                box(v, m, side * (3 + k * 3), 21 + k * 1.2f + wave * k, -3.5f - k * .3f, 3, 8 - k, .8f, 0xf4f4ff);
            if (id == 8) { box(v, m, side * 3.5f, 33, 1, 2, 3, 2, 0x8b1e2d); box(v, m, side * 4.5f, 35.5f, 1, 1.2f, 3, 1.2f, 0xd9c7a0); }
            if (id == 10) { box(v, m, side * 2.2f, 18, -4, 3, 8, 3, 0x8c96a8); box(v, m, side * 2.2f, 12.5f, -4, 2, 2.5f + wave, 2, 0xff9a2e); }
            if (id == 11) box(v, m, side * 4.8f, 28, 0, 1.6f, 4, 4, 0x9d7bff);
        }
        switch (id) {
            case 1 -> { box(v, m, 0, 30, 0, 8.6f, 1.8f, 8.6f, 0x27304f); box(v, m, 0, 30, 4.45f, 4, 1.4f, .3f, 0xc8ced8);
                        box(v, m, 1, 28.5f + wave * .4f, -5, 1, 4, .6f, 0x27304f); }
            case 2 -> { for (int k = 0; k < 9; k++) box(v, m, -5 + k * 1.2f, 12 + k * 1.6f, -2.8f, 1.8f, 1.8f, .8f, k < 6 ? 0x2b2233 : k == 6 ? 0xd4a63a : 0x7a2e2e); }
            case 3 -> { for (int k = 0; k < 6; k++) box(v, m, 0, 22.5f - k * 3, -2.8f - k * (.6f + wave * .12f), 8 + k * .4f, 3.2f, .6f, 0xb3243b); }
            case 4 -> { box(v, m, 0, 28, 4.3f, 8.4f, 2.4f, .4f, 0x1b1b24); box(v, m, -2, 28, 4.6f, 1.8f, 1, .2f, 0xffffff); box(v, m, 2, 28, 4.6f, 1.8f, 1, .2f, 0xffffff); }
            case 6 -> { box(v, m, 0, 32.5f, 0, 12, 1, 12, 0x3b2a78); for (int k = 0; k < 4; k++) box(v, m, 0, 34 + k * 2, -k * .6f, 7 - k * 1.8f, 2, 7 - k * 1.8f, 0x4c37a0);
                        box(v, m, 0, 34, 3.6f, 1.5f, 1.5f, .3f, 0xffd54a); }
            case 7 -> { box(v, m, 0, 33, 0, 8.4f, 2, 8.4f, 0xf2c230); for (int x = -3; x <= 3; x += 3) box(v, m, x, 35, 3.6f, 1.4f, 2, 1.2f, 0xf2c230);
                        box(v, m, 0, 33, 4.4f, 1.4f, 1.2f, .3f, 0xd1344b); }
            case 9 -> box(v, m, 0, 28, 4.5f, 8.8f, 1.8f, .8f, 0x2ff3e0);
            case 11 -> box(v, m, 0, 32.6f, 0, 10, 1, 2, 0x2b2b38);
            default -> { }
        }
    }

    private static void pet(VertexConsumer v, MatrixStack m, int id, long now) {
        float flap = (float) Math.sin(now / 90.0) * 1.5f;
        int body = new int[]{0, 0x4fbf5a, 0xe8f2ff, 0x3a3a48, 0xf5c33b, 0x8fa0b8}[id];
        box(v, m, 0, 0, 0, 5, 4.5f, 6, body);
        box(v, m, 0, 2.5f, 3.5f, 5, 4.5f, 4.5f, body);
        int eye = id == 5 ? 0x2ff3e0 : 0x101018;
        box(v, m, -1.3f, 3, 5.9f, 1, 1.3f, .3f, eye);
        box(v, m, 1.3f, 3, 5.9f, 1, 1.3f, .3f, eye);
        for (int side = -1; side <= 1; side += 2) {
            int wing = id == 1 ? 0xf0a860 : id == 5 ? 0x4a5468 : 0xdff4ff;
            if (id != 2) box(v, m, side * 4.8f, 1.5f + flap, -.5f, 4.5f, .6f, 3.5f, wing);
            if (id == 1) box(v, m, side * 1.6f, 5.7f, 2.8f, 1, 2, 1, 0xf3e2b0);
            if (id == 3) box(v, m, side * 1.7f, 5.5f, 3.5f, 1.4f, 1.8f, 1.2f, body);
            if (id == 4) box(v, m, side * 1.2f, 6, 4, .5f, 2.5f, .5f, 0x222222);
        }
        if (id == 1 || id == 3) box(v, m, 0, flap * .3f, -4.5f, 1.6f, 1.6f, 4, body);
        if (id == 2) box(v, m, 0, -3.5f, -1 + flap * .4f, 3, 3, 3, 0xc8dcff);
        if (id == 4) { box(v, m, 0, 0, -1.5f, 5.2f, 4.7f, 1.2f, 0x222222); box(v, m, 0, 0, 1, 5.2f, 4.7f, 1.2f, 0x222222); }
        if (id == 5) box(v, m, 0, 6.5f, 2, 7 * (float) Math.abs(Math.cos(now / 60.0)) + 1, .4f, 1, 0xd0d8e8);
    }
}
