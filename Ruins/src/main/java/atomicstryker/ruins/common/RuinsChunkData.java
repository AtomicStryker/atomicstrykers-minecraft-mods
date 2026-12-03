package atomicstryker.ruins.common;

import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.ByteTag;
import net.minecraft.resources.Identifier;
import net.minecraftforge.common.capabilities.AutoRegisterCapability;
import net.minecraftforge.common.capabilities.Capability;
import net.minecraftforge.common.capabilities.CapabilityManager;
import net.minecraftforge.common.capabilities.CapabilityToken;
import net.minecraftforge.common.capabilities.ICapabilitySerializable;
import net.minecraftforge.common.util.LazyOptional;
import org.jspecify.annotations.NonNull;

/**
 * Data Ruins attaches to every chunk on the server, saved together with the chunk.
 */
@AutoRegisterCapability
public class RuinsChunkData implements ICapabilitySerializable<ByteTag> {

    public static final Identifier ID = Identifier.fromNamespaceAndPath(RuinsMod.MOD_ID, "chunk_data");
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
    public <T> @NonNull LazyOptional<T> getCapability(@NonNull Capability<T> cap, Direction side) {
        return CAPABILITY.orEmpty(cap, holder);
    }

    @Override
    public ByteTag serializeNBT(HolderLookup.Provider registryAccess) {
        return ByteTag.valueOf(inspected);
    }

    @Override
    public void deserializeNBT(HolderLookup.Provider registryAccess, ByteTag nbt) {
        inspected = nbt.asByte().isPresent() && nbt.asByte().get() != 0;
    }
}