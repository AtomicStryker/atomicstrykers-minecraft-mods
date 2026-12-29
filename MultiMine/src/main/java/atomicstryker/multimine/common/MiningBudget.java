package atomicstryker.multimine.common;

import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.Level;

/**
 * Tracks how much progress a player can really have made on the block they are mining, so the server
 * does not have to believe the progress a client reports.
 * It grows every server tick by the mining speed the server itself computes for the player.
 */
class MiningBudget {

    /**
     * ServerPlayerGameMode breaks a block once the server counted 70% of the needed time, to make up for lag.
     */
    private static final float VANILLA_TOLERANCE = 0.7F;

    private final ResourceKey<Level> dimension;
    private final BlockPos pos;
    private float available;
    private boolean clientFinished;

    MiningBudget(ServerPlayer player, BlockPos pos) {
        this.dimension = player.level().dimension();
        this.pos = pos.immutable();
    }

    ResourceKey<Level> getDimension() {
        return dimension;
    }

    BlockPos getPos() {
        return pos;
    }

    boolean isFor(ServerPlayer player, BlockPos other) {
        return pos.equals(other) && dimension.equals(player.level().dimension());
    }

    /**
     * Adds one tick of mining. Unbreakable blocks have a speed of 0 and never gain anything.
     */
    void tick(ServerPlayer player) {
        available += player.level().getBlockState(pos).getDestroyProgress(player, player.level(), pos) / VANILLA_TOLERANCE;
    }

    /**
     * Uses up the budget to advance from the current to the reported progress.
     *
     * @return the progress the server accepts, never less than current
     */
    float advance(float current, float reported) {
        // also false if reported is NaN
        if (!(reported > current)) {
            return current;
        }
        float granted = Math.min(reported - current, available);
        available -= granted;
        return current + granted;
    }

    /**
     * True once the client reported the block as done. If the server is not there yet it keeps counting
     * and breaks the block later, like the delayed destroy in ServerPlayerGameMode.
     */
    boolean isClientFinished() {
        return clientFinished;
    }

    void setClientFinished() {
        clientFinished = true;
    }
}
