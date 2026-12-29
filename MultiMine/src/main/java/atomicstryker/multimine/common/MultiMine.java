package atomicstryker.multimine.common;

import atomicstryker.multimine.client.MultiMineClient;
import atomicstryker.multimine.common.network.BanListPacket;
import atomicstryker.multimine.common.network.PartialBlockPacket;
import atomicstryker.multimine.common.network.PartialBlockRemovalPacket;
import net.minecraft.resources.Identifier;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.level.Level;
import net.minecraftforge.eventbus.api.bus.BusGroup;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.network.ChannelBuilder;
import net.minecraftforge.network.SimpleChannel;
import net.minecraftforge.server.ServerLifecycleHooks;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import java.io.File;
import java.lang.invoke.MethodHandles;
import java.nio.file.Path;

/**
 * FML superclass causing all of the things to happen. Registers everything, causes the Mod parts
 * to load, keeps the common config file.
 */
@Mod(MultiMine.MOD_ID)
public class MultiMine {
    public static final String MOD_ID = "multimine";

    private static MultiMine instance;

    public static Logger LOGGER;

    private File configFile;
    private MultiMineConfig config;

    public static SimpleChannel networkChannel = ChannelBuilder.named(Identifier.parse("as_mm")).
            clientAcceptedVersions((status, version) -> true).
            serverAcceptedVersions((status, version) -> true).
            networkProtocolVersion(1)
            .simpleChannel()

            .messageBuilder(PartialBlockPacket.class)
            .decoder(PartialBlockPacket::decode)
            .encoder(PartialBlockPacket::encode)
            .consumerNetworkThread(PartialBlockPacket::handle)
            .add()

            .messageBuilder(PartialBlockRemovalPacket.class)
            .decoder(PartialBlockRemovalPacket::decode)
            .encoder(PartialBlockRemovalPacket::encode)
            .consumerNetworkThread(PartialBlockRemovalPacket::handle)
            .add();

    // separate channel, so we can tell whether the other side knows the ban list packet at all
    public static SimpleChannel banListChannel = ChannelBuilder.named(Identifier.parse("as_mm_bans")).
            clientAcceptedVersions((status, version) -> true).
            serverAcceptedVersions((status, version) -> true).
            networkProtocolVersion(1)
            .simpleChannel()

            .messageBuilder(BanListPacket.class)
            .decoder(BanListPacket::decode)
            .encoder(BanListPacket::encode)
            .consumerNetworkThread(BanListPacket::handle)
            .add();

    public MultiMine() {
        instance = this;

        LOGGER = LogManager.getLogger();
        MultiMine.LOGGER.info("mod instantiated");
        BusGroup.DEFAULT.register(MethodHandles.lookup(), new MultiMineServer());
    }

    /**
     * is triggered either by server start or by client login event from InfernalMobsClient
     */
    public void initIfNeeded(Level world) {
        if (configFile == null) {
            Path mcFolder;
            if (world.isClientSide()) {
                mcFolder = MultiMineClient.getMcFolder().toPath();
            } else {
                MinecraftServer server = ServerLifecycleHooks.getCurrentServer();
                mcFolder = server.getServerDirectory();
            }

            configFile = mcFolder.resolve("config" + File.separatorChar + "multimine.cfg").toFile();
            loadConfig();
        }
    }

    public void shutDown() {
        configFile = null;
    }

    private void loadConfig() {
        MultiMineConfig defaultConfig = new MultiMineConfig();
        defaultConfig.setDisableForAllTileEntities(false);
        LOGGER.info("config loading now");
        config = GsonConfig.loadConfigWithDefault(MultiMineConfig.class, configFile, defaultConfig);
        LOGGER.info("config loaded successfully");
    }

    public static MultiMine instance() {
        return instance;
    }

    public boolean getBlockRegenEnabled() {
        return config.isBlockRegenerationEnabled();
    }

    public long getInitialBlockRegenDelay() {
        return config.getInitialBlockRegenDelayMillis();
    }

    public long getBlockRegenInterval() {
        return config.getBlockRegenIntervalMillis();
    }

    public MultiMineConfig getConfig() {
        return config;
    }

    public void saveConfig() {
        GsonConfig.saveConfig(config, configFile);
    }

    public void debugPrint(String s, Object... params) {
        if (config.isDebugMode()) {
            LOGGER.info(s, params);
        }
    }
}
