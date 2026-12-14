package com.elementalpower.combat;

import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;

import java.util.ArrayList;
import java.util.List;
import java.util.function.IntConsumer;

/** Tick-based delayed tasks, used for hit frames, pulses and temporary blocks. Server thread only. */
public final class Scheduler {
    private record Task(long due, Runnable action, Runnable onShutdown) {}

    private static final List<Task> TASKS = new ArrayList<>();
    private static long tick;

    public static void init() {
        ServerTickEvents.END_SERVER_TICK.register(server -> {
            tick++;
            List<Task> due = new ArrayList<>();
            TASKS.removeIf(t -> {
                if (t.due > tick) return false;
                due.add(t);
                return true;
            });
            due.forEach(t -> t.action.run());
        });
        ServerLifecycleEvents.SERVER_STOPPING.register(server -> {
            List<Task> pending = new ArrayList<>(TASKS);
            TASKS.clear();
            pending.forEach(t -> { if (t.onShutdown != null) t.onShutdown.run(); });
        });
    }

    public static void later(int delay, Runnable action) {
        TASKS.add(new Task(tick + Math.max(1, delay), action, null));
    }

    /** Like later(), but also runs if the server stops first (restoring temporary blocks). */
    public static void cleanup(int delay, Runnable action) {
        TASKS.add(new Task(tick + Math.max(1, delay), action, action));
    }

    public static void repeat(int times, int interval, IntConsumer action) {
        for (int i = 0; i < times; i++) {
            final int n = i;
            later(1 + i * interval, () -> action.accept(n));
        }
    }
}
