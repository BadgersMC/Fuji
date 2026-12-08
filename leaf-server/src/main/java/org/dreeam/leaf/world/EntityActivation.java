package org.dreeam.leaf.world;

import io.papermc.paper.entity.activation.ActivationType;
import it.unimi.dsi.fastutil.ints.IntOpenHashSet;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Marker;
import net.minecraft.world.entity.animal.fish.WaterAnimal;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.dreeam.leaf.config.modules.opt.DynamicActivationofBrain;
import org.dreeam.leaf.util.KDTree2D;
import org.dreeam.leaf.util.KDTree3D;

public final class EntityActivation {
    private static final ActivationType[] ACTIVATION_TYPES = ActivationType.values();
    private static final ServerPlayer[] EMPTY_PLAYERS = {};

    private final ObjectArrayList<Entity> entityListCache = new ObjectArrayList<>();
    private final IntOpenHashSet seenEntityIds = new IntOpenHashSet();
    private final KDTree2D kdTree2 = new KDTree2D();
    private final KDTree3D kdTree3 = new KDTree3D();

    public void activateEntities(ServerLevel world) {
        final int miscActivationRange = world.paperConfig().entities.activationRange.misc;
        final int raiderActivationRange = world.paperConfig().entities.activationRange.raiders;
        final int animalActivationRange = world.paperConfig().entities.activationRange.animals;
        final int monsterActivationRange = world.paperConfig().entities.activationRange.monsters;
        final int waterActivationRange = world.paperConfig().entities.activationRange.water;
        final int flyingActivationRange = world.paperConfig().entities.activationRange.flyingMonsters;
        final int villagerActivationRange = world.paperConfig().entities.activationRange.villagers;

        world.wakeupInactiveRemainingAnimals = Math.min(world.wakeupInactiveRemainingAnimals + 1, world.paperConfig().entities.activationRange.wakeUpInactive.animalsMaxPerTick);
        world.wakeupInactiveRemainingVillagers = Math.min(world.wakeupInactiveRemainingVillagers + 1, world.paperConfig().entities.activationRange.wakeUpInactive.villagersMaxPerTick);
        world.wakeupInactiveRemainingMonsters = Math.min(world.wakeupInactiveRemainingMonsters + 1, world.paperConfig().entities.activationRange.wakeUpInactive.monstersMaxPerTick);
        world.wakeupInactiveRemainingFlying = Math.min(world.wakeupInactiveRemainingFlying + 1, world.paperConfig().entities.activationRange.wakeUpInactive.flyingMonstersMaxPerTick);

        int maxRange = Math.max(monsterActivationRange, animalActivationRange);
        maxRange = Math.max(maxRange, raiderActivationRange);
        maxRange = Math.max(maxRange, miscActivationRange);
        maxRange = Math.max(maxRange, flyingActivationRange);
        maxRange = Math.max(maxRange, waterActivationRange);
        maxRange = Math.max(maxRange, villagerActivationRange);
        maxRange = Math.min((world.paperConfig().chunks.simulationDistance.or(world.getServer().getPlayerList().getSimulationDistance()) << 4) - 8, maxRange);

        final double[] ranges = new double[ACTIVATION_TYPES.length];
        ranges[ActivationType.WATER.ordinal()] = waterActivationRange;
        ranges[ActivationType.FLYING_MONSTER.ordinal()] = flyingActivationRange;
        ranges[ActivationType.VILLAGER.ordinal()] = villagerActivationRange;
        ranges[ActivationType.MONSTER.ordinal()] = monsterActivationRange;
        ranges[ActivationType.ANIMAL.ordinal()] = animalActivationRange;
        ranges[ActivationType.RAIDER.ordinal()] = raiderActivationRange;
        ranges[ActivationType.MISC.ordinal()] = miscActivationRange;
        for (int i = 0; i < ranges.length; i++) {
            if (ranges[i] > 0.0) {
                ranges[i] = ranges[i] * ranges[i];
            }
        }

        final long currentTick = MinecraftServer.currentTick; // cast to long
        final ObjectArrayList<Entity> entities = this.entityListCache;
        final IntOpenHashSet seenEntityIds = this.seenEntityIds;
        final KDTree2D kdTree2 = this.kdTree2;
        final KDTree3D kdTree3 = this.kdTree3;
        final boolean tickMarkers = world.paperConfig().entities.markers.tick;
        final boolean dab = DynamicActivationofBrain.enabled;
        int playerSize = 0;
        final ServerPlayer[] players = world.players().toArray(EMPTY_PLAYERS);
        final double[] pxl = new double[players.length];
        final double[] pyl = new double[players.length];
        final double[] pzl = new double[players.length];
        for (int i = 0; i < players.length; i++) {
            final ServerPlayer p = players[i];
            p.activatedTick = currentTick;
            if (world.paperConfig().entities.activationRange.ignoreSpectators && p.isSpectator()) {
                continue;
            }
            if (!world.purpurConfig.idleTimeoutTickNearbyEntities && p.isAfk()) {
                continue; // Purpur - AFK API
            }
            players[playerSize] = p;
            pxl[playerSize] = p.getX();
            pyl[playerSize] = p.getY();
            pzl[playerSize] = p.getZ();
            playerSize++;
        }

        if (playerSize == 0) {
            entities.clear();
            seenEntityIds.clear();
            return;
        }

        final int[] indices = new int[playerSize];
        kdTree2.build(new double[][]{pxl, pzl}, indices);
        if (dab) kdTree3.build(new double[][]{pxl, pyl, pzl}, indices);

        final double worldHeight = world.getHeight();
        getEntities(world, players, playerSize, maxRange, worldHeight, seenEntityIds, entities);
        final Object[] raw = entities.elements();
        final int size = entities.size();

        if (size != 0) {
            activateEntities(size,
                raw,
                tickMarkers,
                currentTick,
                ranges,
                kdTree2,
                dab,
                DynamicActivationofBrain.dontEnableIfInWater,
                kdTree3,
                DynamicActivationofBrain.startDistanceSquared,
                Math.pow(2.0, -DynamicActivationofBrain.activationDistanceMod),
                DynamicActivationofBrain.maximumActivationPrio
            );
        }
        entities.clear();
        seenEntityIds.clear();
    }

    private static void activateEntities(int size, Object[] entities, boolean tickMarkers, long currentTick, double[] ranges, KDTree2D kdTree2, boolean dab, boolean dontEnableIfInWater, KDTree3D kdTree3, double startSq, double scale, int maxPriority) {
        for (int i = 0; i < size; i++) {
            final Entity entity = (Entity) entities[i];
            if (!tickMarkers && entity instanceof Marker) {
                continue;
            }
            if (currentTick <= entity.activatedTick) {
                continue;
            }
            final Vec3 p = entity.position;
            if (entity.defaultActivationState) {
                entity.activatedTick = currentTick;
            } else {
                final double max = ranges[entity.activationType.ordinal()];
                final double near = kdTree2.nearestSqr(p.x, p.z, max);
                if (near != max) {
                    entity.activatedTick = currentTick;
                }
            }
            final int priority;
            if (dab
                && entity.getType().dabEnabled
                && (!dontEnableIfInWater || !entity.isInWater() || entity.is(net.minecraft.tags.EntityTypeTags.CAN_BREATHE_UNDER_WATER))) {
                final double distSq = kdTree3.nearestSqr(p.x, p.y, p.z, 16384.0);
                //noinspection MathClampMigration
                priority = distSq > startSq ? Math.min(maxPriority, Math.max((int) (distSq * scale), 1)) : 1;
            } else {
                priority = 1;
            }
            entity.activatedPriority = priority;
        }
    }

    private static void getEntities(ServerLevel world, ServerPlayer[] players, int playerSize, int maxRange, double worldHeight, IntOpenHashSet seenEntityIds, ObjectArrayList<Entity> entities) {
        for (int k = 0; k < playerSize; k++) {
            final ServerPlayer player = players[k];
            final AABB box = player.getBoundingBox().inflate(maxRange, worldHeight, maxRange);
            // Frontier 26.4 uses the native entity lookup rather than the legacy Moonrise chunk API.
            for (final Entity entity : world.getEntities((Entity) null, box, ignored -> true)) {
                if (seenEntityIds.add(entity.getId())) {
                    entities.add(entity);
                }
            }
        }
    }
}
