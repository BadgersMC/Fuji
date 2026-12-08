package org.dreeam.leaf.async;

import net.minecraft.util.Util;
import org.dreeam.leaf.config.modules.async.AsyncPlayerDataSave;

import java.util.Optional;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Future;
import java.util.concurrent.LinkedBlockingQueue;
import java.util.concurrent.ThreadPoolExecutor;
import java.util.concurrent.TimeUnit;

public class AsyncPlayerDataSaving {

    public static volatile ExecutorService IO_POOL = null;

    private AsyncPlayerDataSaving() {
    }

    public static synchronized void init() {
        if (IO_POOL == null) {
            IO_POOL = new ThreadPoolExecutor(
                1,
                1,
                0L, TimeUnit.MILLISECONDS,
                new LinkedBlockingQueue<>(),
                new com.google.common.util.concurrent.ThreadFactoryBuilder()
                    .setPriority(Thread.NORM_PRIORITY - 2)
                    .setNameFormat("Leaf IO Thread")
                    .setUncaughtExceptionHandler(Util::onThreadException)
                    .build(),
                new ThreadPoolExecutor.AbortPolicy()
            );
        } else {
            // Temp no-op
            //throw new IllegalStateException();
        }
    }

    public static Optional<Future<?>> submit(Runnable runnable) {
        ExecutorService pool = IO_POOL;
        if (!AsyncPlayerDataSave.enabled || pool == null) {
            runnable.run();
            return Optional.empty();
        }
        return Optional.of(pool.submit(runnable)); // Rejection is explicit; never silently discard a save.
    }

    public static void await(Future<?> future) {
        boolean interrupted = false;
        try {
            for (;;) {
                try {
                    future.get();
                    return;
                } catch (InterruptedException ignored) {
                    interrupted = true;
                } catch (java.util.concurrent.ExecutionException exception) {
                    throw new IllegalStateException("Asynchronous data save failed", exception.getCause());
                }
            }
        } finally {
            if (interrupted) Thread.currentThread().interrupt();
        }
    }

    public static void flush() {
        ExecutorService pool = IO_POOL;
        if (pool == null) return;
        try {
            await(pool.submit(() -> {}));
        } catch (java.util.concurrent.RejectedExecutionException rejected) {
            // During shutdown, wait for queued work rather than racing the directory lock.
            boolean interrupted = false;
            try {
                while (!pool.isTerminated()) {
                    try {
                        pool.awaitTermination(1L, TimeUnit.SECONDS);
                    } catch (InterruptedException ignored) {
                        interrupted = true;
                    }
                }
            } finally {
                if (interrupted) Thread.currentThread().interrupt();
            }
        }
    }
}
