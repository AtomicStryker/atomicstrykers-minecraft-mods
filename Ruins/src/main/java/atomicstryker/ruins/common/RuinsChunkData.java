package atomicstryker.ruins.common;

import net.minecraft.core.Direction;
import net.minecraft.nbt.ByteTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraftforge.common.capabilities.Capability;
import net.minecraftforge.common.capabilities.CapabilityManager;
import net.minecraftforge.common.capabilities.CapabilityToken;
import net.minecraftforge.common.capabilities.ICapabilitySerializable;
import net.minecraftforge.common.util.LazyOptional;

/**
 * Data Ruins attaches to every chunk on the server, saved together with the chunk.
 */
public class RuinsChunkData implements ICapabilitySerializable<ByteTag> {

    public static final ResourceLocation ID = new ResourceLocation(RuinsMod.MOD_ID, "chunk_data");
    public static final Capability<RuinsChunkData> CAPABILITY = CapabilityManager.get(new CapabilityToken<>() {
    });

    private final LazyOptional<RuinsChunkData> holder = LazyOptional.of(() -> this);
    // flag for Ruins to know this chunk was already subject to template spawn attempts
    private boolean inspected;

    public boolean isInspected() {
        return inspected;
    }

    public void setInspected() {
        inspected = true;
    }

    public void invalidate() {
        holder.invalidate();
    }

    @Override
    public <T> LazyOptional<T> getCapability(Capability<T> cap, Direction side) {
        return CAPABILITY.orEmpty(cap, holder);
    }

    @Override
    public ByteTag serializeNBT() {
        return ByteTag.valueOf(inspected);
    }

    @Override
    public void deserializeNBT(ByteTag tag) {
        inspected = tag.getAsByte() != 0;
    }
}