package atomicstryker.multimine.common.network;

import atomicstryker.multimine.common.MultiMine;
import atomicstryker.multimine.common.MultiMineConfig;
import io.netty.buffer.ByteBuf;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;

import java.util.List;
import java.util.Map;

/**
 * Tells a client on login which items and blocks (names or tags) the server does not multi mine.
 */
public record BanListPacket(List<String> items, List<String> blocks) implements CustomPacketPayload {

    public static final Type<BanListPacket> TYPE = new Type<>(ResourceLocation.fromNamespaceAndPath(MultiMine.MOD_ID, "banlists"));

    public static final StreamCodec<ByteBuf, BanListPacket> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.STRING_UTF8.apply(ByteBufCodecs.list()),
            BanListPacket::items,
            ByteBufCodecs.STRING_UTF8.apply(ByteBufCodecs.list()),
            BanListPacket::blocks,
            BanListPacket::new);

    /**
     * converts the client config file to a BanListPacket to use until server sends one
     */
    public static BanListPacket of(MultiMineConfig config) {
        return new BanListPacket(bannedNames(config.getBannedItems()), bannedNames(config.getBannedBlocks()));
    }

    private static List<String> bannedNames(Map<String, Boolean> entries) {
        return entries.entrySet().stream().filter(entry -> Boolean.TRUE.equals(entry.getValue())).map(Map.Entry::getKey).toList();
    }

    /**
     * checks if the thing in hand or the mined block are on the ban lists either directly or by way of tags
     */
    public boolean isBannedItemOrBlock(ItemStack item, BlockState block) {
        return items.contains(BuiltInRegistries.ITEM.getKey(item.getItem()).toString())
                || blocks.contains(BuiltInRegistries.BLOCK.getKey(block.getBlock()).toString())
                || item.getTags().anyMatch(tag -> items.contains(tag.location().toString()))
                || block.getTags().anyMatch(tag -> blocks.contains(tag.location().toString()));
    }

    @Override
    public Type<BanListPacket> type() {
        return TYPE;
    }
}
