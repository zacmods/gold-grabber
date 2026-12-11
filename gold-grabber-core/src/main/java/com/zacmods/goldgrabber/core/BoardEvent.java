package com.zacmods.goldgrabber.core;

/**
 * Something that happened during a tick, at tile (x, y). The Minecraft layer turns these into
 * sounds, particles and block updates; the playtest window ignores most of them.
 */
public record BoardEvent(Type type, int x, int y) {
    public enum Type {
        GOLD_COLLECTED,
        LADDERS_REVEALED,
        DIG_STARTED,
        DIG_ABORTED,
        HOLE_OPENED,
        HOLE_FILLING,
        HOLE_CLOSED,
        GUARD_TRAPPED,
        GUARD_ESCAPED,
        GUARD_KILLED,
        GUARD_RESPAWNED,
        GUARD_TOOK_GOLD,
        GUARD_DROPPED_GOLD,
        RUNNER_DIED,
        ITEM_PICKED_UP,
        WEB_LAID,
        HONEY_LAID,
        POTION_THROWN,
        GUARD_FROZEN,
        GUARD_THAWED,
        BIG_TNT_LIT,
        BIG_TNT_EXPLODED,
        TERRAIN_DESTROYED,
        GUARD_SNARED,
        GUARD_FREED,
        RUNNER_TELEPORTED,
        GUARD_TELEPORTED,
        PICKAXE_USED,
        TNT_LIT,
        TNT_EXPLODED,
        ROCK_PLACED,
        ROCK_PLUGGED_HOLE,
        ROCK_DESTROYED,
        LEVEL_COMPLETE
    }
}
