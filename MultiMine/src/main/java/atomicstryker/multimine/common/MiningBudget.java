package atomicstryker.multimine.common;

import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.Level;

/**
 * Tracks how much progress a player can really have made on a block they are CURRENTLY mining, so the server
 * can validate the partial progress packets a client sends. Otherwise, malicious packets could cause world generation
 * or straight up cheat. Budget grows every server tick by the mining speed the server itself computes for the player.
 */
public class MiningBudget {

    /**
     * ServerPlayerGameMode breaks a block once the server counted 70% of the needed time, to make up for lag.
     */
    private static final float VANILLA_TOLERANCE = 0.7F;

    private final ResourceKey<Level> dimension;
    private final BlockPos pos;
    private float plausiblePossibleProgress;
    private boolean clientFinished;

    /**
     * a budget is specifically for a player in a fixed dimension and one particular block
     */
    public MiningBudget(ServerPlayer player, BlockPos pos) {
        this.dimension = player.level().dimension();
        this.pos = pos;
    }

    public ResourceKey<Level> getDimension() {
        return dimension;
    }

    public BlockPos getPos() {
        return pos;
    }

    public boolean isFor(ServerPlayer player, BlockPos other) {
        return pos.equals(other) && dimension.equals(player.level().dimension());
    }

    /**
     * Adds one sever tick of mining time. Unbreakable blocks have a speed of 0 and never advance
     */
    public void onLevelTick(ServerPlayer player) {
        plausiblePossibleProgress += player.level().getBlockState(pos).getDestroyProgress(player, player.level(), pos) / VANILLA_TOLERANCE;
    }

    /**
     * Uses up the budget to advance from the current to the reported progress.
     *
     * @return the progress the server accepts, never less than current
     */
    public float advanceByPlausibleAmount(float current, float reported) {
        // also false if reported is NaN
        if (!(reported > current)) {
            return current;
        }
        // if the progress reported is implausibly fast, limit it down
        float granted = Math.min(reported - current, plausiblePossibleProgress);
        plausiblePossibleProgress -= granted;
        return current + granted;
    }

    /**
     * True once the client reported the block as done. If the server is not there yet it keeps counting
     * and breaks the block later, like the delayed destroy in ServerPlayerGameMode.
     */
    public boolean isClientFinished() {
        return clientFinished;
    }

    public void setClientFinished() {
        clientFinished = true;
    }
}
