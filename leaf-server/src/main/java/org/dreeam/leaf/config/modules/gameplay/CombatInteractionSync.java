package org.dreeam.leaf.config.modules.gameplay;

import org.dreeam.leaf.config.ConfigCategory;
import org.dreeam.leaf.config.ConfigModule;

/** Opt-in network synchronization for authoritative combat state. */
public final class CombatInteractionSync extends ConfigModule {

    public static volatile boolean crystalSpawnFlush = false;
    public static volatile boolean crystalRemovalFlush = false;
    public static volatile boolean crystalPlacementSync = false;
    public static volatile boolean anchorBlockSync = false;
    public static volatile boolean totemInventorySync = false;
    public static volatile boolean totemPopFlush = false;
    public static volatile boolean totemSwapSync = false;

    public String basePath() {
        return ConfigCategory.GAMEPLAY.basePath() + ".combat";
    }

    @Override
    public void onLoaded() {
        crystalSpawnFlush = globalConfig.getBoolean(basePath() + ".crystals.immediate-spawn-flush", false);
        crystalRemovalFlush = globalConfig.getBoolean(basePath() + ".crystals.immediate-removal-flush", false);
        crystalPlacementSync = globalConfig.getBoolean(basePath() + ".crystals.immediate-placement-sync", false);
        anchorBlockSync = globalConfig.getBoolean(basePath() + ".anchors.immediate-block-sync", false);
        totemInventorySync = globalConfig.getBoolean(basePath() + ".totems.immediate-inventory-sync", false);
        totemPopFlush = globalConfig.getBoolean(basePath() + ".totems.immediate-pop-flush", false);
        totemSwapSync = globalConfig.getBoolean(basePath() + ".totems.reconcile-hand-swaps", false);
    }
}
