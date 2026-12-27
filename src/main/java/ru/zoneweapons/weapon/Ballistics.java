package ru.zoneweapons.weapon;

import net.minecraft.block.BlockState;
import net.minecraft.entity.Entity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.damage.DamageSource;
import net.minecraft.entity.damage.DamageType;
import net.minecraft.entity.projectile.ProjectileUtil;
import net.minecraft.particle.BlockStateParticleEffect;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.registry.RegistryKey;
import net.minecraft.registry.RegistryKeys;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.BlockSoundGroup;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvent;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.hit.EntityHitResult;
import net.minecraft.util.hit.HitResult;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.RaycastContext;
import ru.zoneweapons.ZoneWeapons;
import ru.zoneweapons.net.ServerNetworking;
import ru.zoneweapons.registry.ModSounds;

public final class Ballistics {
    private static final RegistryKey<DamageType> BULLET =
            RegistryKey.of(RegistryKeys.DAMAGE_TYPE, ZoneWeapons.id("bullet"));

    public static void fire(ServerPlayerEntity player, WeaponSpec spec, float heat) {
        ServerWorld world = player.getServerWorld();
        float spread = Math.min(spec.maxSpread(), spec.baseSpread() + heat);
        if (player.isSneaking()) {
            spread *= 0.6f;
        }
        if (player.isSprinting() || !player.isOnGround()) {
            spread *= 2.0f;
        }

        Vec3d look = player.getRotationVec(1.0f);
        // 0.0175 ≈ тангенс одного градуса.
        Vec3d dir = look.add(
                world.random.nextGaussian() * spread * 0.0175 * 0.5,
                world.random.nextGaussian() * spread * 0.0175 * 0.5,
                world.random.nextGaussian() * spread * 0.0175 * 0.5).normalize();
        Vec3d start = player.getEyePos();
        Vec3d end = start.add(dir.multiply(spec.range()));

        BlockHitResult block = world.raycast(new RaycastContext(start, end,
                RaycastContext.ShapeType.COLLIDER, RaycastContext.FluidHandling.NONE, player));
        Vec3d limit = block.getType() == HitResult.Type.MISS ? end : block.getPos();

        Box area = player.getBoundingBox().stretch(limit.subtract(start)).expand(1.0);
        EntityHitResult entityHit = ProjectileUtil.raycast(player, start, limit, area,
                e -> !e.isSpectator() && e.canHit() && e != player.getVehicle(),
                start.squaredDistanceTo(limit));

        muzzleEffects(world, player, look);
        world.playSound(null, player.getX(), player.getEyeY(), player.getZ(), ModSounds.SHOT,
                SoundCategory.PLAYERS, 3.0f, 0.95f + world.random.nextFloat() * 0.1f);

        if (entityHit != null) {
            hitEntity(world, player, spec, entityHit);
        } else if (block.getType() == HitResult.Type.BLOCK) {
            hitBlock(world, block);
        }
    }

    private static void muzzleEffects(ServerWorld world, ServerPlayerEntity player, Vec3d look) {
        Vec3d right = look.crossProduct(new Vec3d(0, 1, 0)).normalize();
        Vec3d muzzle = player.getEyePos().add(look.multiply(0.9)).add(right.multiply(0.2)).add(0, -0.18, 0);
        world.spawnParticles(ParticleTypes.SMOKE, muzzle.x, muzzle.y, muzzle.z, 2, 0.02, 0.02, 0.02, 0.01);
        world.spawnParticles(ParticleTypes.SMALL_FLAME, muzzle.x, muzzle.y, muzzle.z, 1, 0.0, 0.0, 0.0, 0.0);
    }

    private static void hitEntity(ServerWorld world, ServerPlayerEntity shooter, WeaponSpec spec,
                                  EntityHitResult hit) {
        Entity target = hit.getEntity();
        DamageSource source = new DamageSource(
                world.getRegistryManager().get(RegistryKeys.DAMAGE_TYPE).entryOf(BULLET), shooter);
        // Иначе неуязвимость после удара съедала бы большинство пуль очереди.
        target.timeUntilRegen = 0;
        boolean hurt = target.damage(source, spec.damage());
        Vec3d p = hit.getPos();
        if (hurt && target instanceof LivingEntity) {
            world.spawnParticles(ParticleTypes.DAMAGE_INDICATOR, p.x, p.y, p.z, 2, 0.1, 0.1, 0.1, 0.05);
            sound(world, p, ModSounds.IMPACT_FLESH);
        }
    }

    private static void hitBlock(ServerWorld world, BlockHitResult hit) {
        BlockState state = world.getBlockState(hit.getBlockPos());
        Vec3d p = hit.getPos();
        world.spawnParticles(new BlockStateParticleEffect(ParticleTypes.BLOCK, state),
                p.x, p.y, p.z, 6, 0.04, 0.04, 0.04, 0.05);
        sound(world, p, impactSound(state.getSoundGroup()));
        ServerNetworking.sendImpact(world, p, hit.getSide());
    }

    private static SoundEvent impactSound(BlockSoundGroup g) {
        if (g == BlockSoundGroup.METAL || g == BlockSoundGroup.ANVIL || g == BlockSoundGroup.COPPER
                || g == BlockSoundGroup.CHAIN || g == BlockSoundGroup.NETHERITE) {
            return ModSounds.IMPACT_METAL;
        }
        if (g == BlockSoundGroup.WOOD || g == BlockSoundGroup.BAMBOO_WOOD || g == BlockSoundGroup.CHERRY_WOOD
                || g == BlockSoundGroup.NETHER_WOOD || g == BlockSoundGroup.LADDER) {
            return ModSounds.IMPACT_WOOD;
        }
        if (g == BlockSoundGroup.GLASS) {
            return ModSounds.IMPACT_GLASS;
        }
        if (g == BlockSoundGroup.GRASS || g == BlockSoundGroup.GRAVEL || g == BlockSoundGroup.SAND
                || g == BlockSoundGroup.SNOW || g == BlockSoundGroup.WOOL) {
            return ModSounds.IMPACT_SOFT;
        }
        return ModSounds.IMPACT_STONE;
    }

    private static void sound(ServerWorld world, Vec3d p, SoundEvent sound) {
        world.playSound(null, p.x, p.y, p.z, sound, SoundCategory.BLOCKS, 0.8f,
                0.9f + world.random.nextFloat() * 0.2f);
    }

    private Ballistics() {
    }
}
