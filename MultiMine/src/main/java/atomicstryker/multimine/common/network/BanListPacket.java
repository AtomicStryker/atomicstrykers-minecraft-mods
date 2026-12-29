package atomicstryker.multimine.common.network;

import atomicstryker.multimine.client.MultiMineClient;
import atomicstryker.multimine.common.MultiMineConfig;
import com.google.common.base.Splitter;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.event.network.CustomPayloadEvent;
import net.minecraftforge.registries.ForgeRegistries;

import java.util.List;
import java.util.Map;

/**
 * Tells a client on login which items and blocks (names or tags) the server does not multi mine.
 */
public record BanListPacket(List<String> items, List<String> blocks) {

    public void encode(FriendlyByteBuf packetBuffer) {
        packetBuffer.writeUtf(String.join(",", this.items));
        packetBuffer.writeUtf(String.join(",", this.blocks));
    }

    public static BanListPacket decode(FriendlyByteBuf packetBuffer) {
        return new BanListPacket(splitNames(packetBuffer.readUtf()), splitNames(packetBuffer.readUtf()));
    }

    private static List<String> splitNames(String joined) {
        return Splitter.on(',').omitEmptyStrings().splitToList(joined);
    }

    public static void handle(BanListPacket packet, CustomPayloadEvent.Context context) {
        context.enqueueWork(() -> MultiMineClient.instance().onServerSentBanlist(packet));
        context.setPacketHandled(true);
    }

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
        return items.contains(ForgeRegistries.ITEMS.getKey(item.getItem()).toString())
                || blocks.contains(ForgeRegistries.BLOCKS.getKey(block.getBlock()).toString())
                || item.tags().anyMatch(tag -> items.contains(tag.location().toString()))
                || block.tags().anyMatch(tag -> blocks.contains(tag.location().toString()));
    }
}
