package org.dreeam.leaf.config.modules.misc;

import org.dreeam.leaf.config.ConfigModule;
import org.dreeam.leaf.config.ConfigCategory;

public class SecureSeed extends ConfigModule {

    public String basePath() {
        return ConfigCategory.MISC.basePath() + ".secure-seed";
    }

    public static boolean enabled = false;

    @Override
    public void onLoaded() {
        globalConfig.addCommentRegionBased(basePath(), """
                Once you enable secure seed, all ores and structures are generated with 1024-bit seed
                instead of using 64-bit seed in vanilla, made seed cracker become impossible.""",
            """
                安全种子开启后, 所有矿物与结构都将使用1024位的种子进行生成, 无法被破解.""");

        final boolean requested = globalConfig.getBoolean(basePath() + ".enabled", enabled);
        // 26.4 removed persisted WorldOptions.featureSeed. Silently falling
        // back to a 64-bit seed would permanently change generated terrain.
        if (requested) {
            throw new IllegalStateException("Fuji 26.4 secure-seed is not yet ported; disable '" + basePath() + ".enabled' to prevent world-generation corruption");
        }
        enabled = false;
    }
}
