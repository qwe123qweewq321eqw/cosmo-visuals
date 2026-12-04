package dev.cosmo.visuals.fx;

import dev.cosmo.visuals.Config;
import dev.cosmo.visuals.hud.CosmoHud;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

import java.util.concurrent.ThreadLocalRandom;

/**
 * All world effects. Everything here uses vanilla particles, so there are no custom
 * shaders and no extra render passes: the cost is a handful of particles per event.
 */
public final class Effects {
    public static final String[] STYLE_NAMES = {"Spark", "Star", "Crit", "Firework", "Soul fire", "Glow"};
    private static final ParticleOptions[] STYLES = {
            ParticleTypes.ELECTRIC_SPARK,
            ParticleTypes.END_ROD,
            ParticleTypes.CRIT,
            ParticleTypes.FIREWORK,
            ParticleTypes.SOUL_FIRE_FLAME,
            ParticleTypes.GLOW
    };

    private static Entity target;     // last entity we hit
    private static int targetTicks;   // how long we keep watching it
    private static int tickCounter;

    private Effects() {}

    private static ParticleOptions style() {
        int i = Config.get().particleStyle;
        return STYLES[Math.floorMod(i, STYLES.length)];
    }

    /** particle amount scaled by quality: low = 50%, medium = 100%, high = 150% */
    private static int scaled(int base) {
        int q = Math.max(0, Math.min(2, Config.get().quality));
        return Math.max(1, base * (1 + q) / 2);
    }

    /** Called when the local player attacks an entity. */
    public static void onAttack(Entity entity) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null || mc.player == null) return;
        if (!(entity instanceof LivingEntity)) return;

        Config c = Config.get();
        target = entity;
        targetTicks = 100;
        CosmoHud.onHit(false);

        if (c.hitFx) {
            double x = entity.getX();
            double y = entity.getY() + entity.getBbHeight() * 0.6;
            double z = entity.getZ();
            burst(mc.level, x, y, z, scaled(10), 0.18, style());
        }
    }

    public static void tick(Minecraft mc) {
        LocalPlayer p = mc.player;
        ClientLevel level = mc.level;
        if (p == null || level == null) {
            target = null;
            return;
        }
        tickCounter++;
        Config c = Config.get();
        ThreadLocalRandom rnd = ThreadLocalRandom.current();

        // --- kill effect ---
        if (target != null) {
            targetTicks--;
            boolean dead = target instanceof LivingEntity le && le.isDeadOrDying();
            if (dead || target.isRemoved()) {
                if (c.killFx) {
                    double x = target.getX();
                    double y = target.getY() + target.getBbHeight() * 0.5;
                    double z = target.getZ();
                    burst(level, x, y, z, scaled(36), 0.32, style());
                    burst(level, x, y, z, scaled(14), 0.12, ParticleTypes.END_ROD);
                }
                CosmoHud.onHit(true);
                target = null;
            } else if (targetTicks <= 0) {
                target = null;
            }
        }

        boolean firstPerson = mc.options.getCameraType().isFirstPerson();

        // --- trail: only while really moving, every 2nd tick ---
        if (c.trail && (tickCounter & 1) == 0) {
            Vec3 m = p.getDeltaMovement();
            if (m.x * m.x + m.z * m.z > 0.0025) {
                int n = scaled(1);
                for (int i = 0; i < n; i++) {
                    level.addParticle(style(),
                            p.getX() - m.x * 1.5 + (rnd.nextDouble() - 0.5) * 0.3,
                            p.getY() + 0.15 + rnd.nextDouble() * 0.2,
                            p.getZ() - m.z * 1.5 + (rnd.nextDouble() - 0.5) * 0.3,
                            0.0, 0.01, 0.0);
                }
            }
        }

        // --- aura: two orbiting points, third person only (nobody sees it in first person) ---
        if (c.aura && !firstPerson && (tickCounter & 1) == 0) {
            double a = tickCounter * 0.18;
            double r = 0.85;
            double yy = p.getY() + 0.9 + Math.sin(tickCounter * 0.07) * 0.7;
            for (int k = 0; k < 2; k++) {
                double ang = a + k * Math.PI;
                level.addParticle(style(),
                        p.getX() + Math.cos(ang) * r,
                        yy,
                        p.getZ() + Math.sin(ang) * r,
                        0.0, 0.0, 0.0);
            }
        }
    }

    /** Spherical burst of particles. */
    private static void burst(ClientLevel level, double x, double y, double z,
                              int count, double speed, ParticleOptions particle) {
        ThreadLocalRandom rnd = ThreadLocalRandom.current();
        for (int i = 0; i < count; i++) {
            double theta = rnd.nextDouble() * Math.PI * 2.0;
            double cosPhi = rnd.nextDouble() * 2.0 - 1.0;
            double sinPhi = Math.sqrt(1.0 - cosPhi * cosPhi);
            double s = speed * (0.6 + rnd.nextDouble() * 0.4);
            level.addParticle(particle, x, y, z,
                    sinPhi * Math.cos(theta) * s,
                    cosPhi * s,
                    sinPhi * Math.sin(theta) * s);
        }
    }
}
