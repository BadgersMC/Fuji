package org.dreeam.leaf.async.world;

/**
 * Legacy Leaf parallel-world-tick thread marker.
 *
 * Parallel world ticking is disabled in Fuji until Moonrise's per-world
 * thread-ownership checks are ported and independently validated.
 */
public final class ServerLevelTickThread extends ca.spottedleaf.moonrise.common.util.TickThread.ServerLevelTickThread {

    public ServerLevelTickThread(final Runnable task, final String name) {
        super(task, name);
    }
}
