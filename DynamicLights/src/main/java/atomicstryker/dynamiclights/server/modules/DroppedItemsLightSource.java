package atomicstryker.dynamiclights.server.modules;

import atomicstryker.dynamiclights.server.DynamicLights;
import atomicstryker.dynamiclights.server.GsonConfig;
import atomicstryker.dynamiclights.server.IDynamicLightSource;
import atomicstryker.dynamiclights.server.ItemConfigHelper;
import atomicstryker.dynamiclights.server.ItemLightLevels;
import net.minecraft.core.RegistryAccess;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Blocks;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.EntityJoinLevelEvent;
import net.minecraftforge.event.server.ServerAboutToStartEvent;
import net.minecraftforge.eventbus.api.bus.BusGroup;
import net.minecraftforge.eventbus.api.listener.SubscribeEvent;
import net.minecraftforge.fml.LogicalSide;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import java.io.File;
import java.io.IOException;
import java.lang.invoke.MethodHandles;
import java.util.HashMap;
import java.util.Iterator;
import java.util.Map;

/**
 * @author AtomicStryker
 * <p>
 * Offers Dynamic Light functionality to EntityItem instances. Dropped
 * Torches and such can give off Light through this Module.
 */
public class DroppedItemsLightSource {

    private static final Logger LOGGER = LogManager.getLogger();
    private static ItemConfigHelper itemsMap;
    private static ItemConfigHelper notWaterProofItems;
    private static final HashMap<ItemEntity, EntityItemAdapter> trackedItemMap = new HashMap<>();

    private LightConfig config;

    public DroppedItemsLightSource() {
        BusGroup.DEFAULT.register(MethodHandles.lookup(), this);
    }

    @SubscribeEvent
    public void serverStartEvent(ServerAboutToStartEvent event) {

        MinecraftServer server = event.getServer();
        RegistryAccess registryAccess = server.registryAccess();

        LightConfig defaultConfig = new LightConfig();
        defaultConfig.getItemsList().add(ItemConfigHelper.fromItemStack(new ItemStack(Blocks.TORCH), 14, registryAccess));
        defaultConfig.getItemsList().add(ItemConfigHelper.fromItemStack(new ItemStack(Blocks.LANTERN), 15, registryAccess));
        defaultConfig.getItemsList().add(ItemConfigHelper.fromItemStack(new ItemStack(Blocks.CAMPFIRE), 15, registryAccess));
        defaultConfig.getItemsList().add(ItemConfigHelper.fromItemStack(new ItemStack(Blocks.GLOWSTONE), 15, registryAccess));
        defaultConfig.getItemsList().add(ItemConfigHelper.fromItemStack(new ItemStack(Blocks.REDSTONE_TORCH), 10, registryAccess));
        defaultConfig.getItemsList().add(ItemConfigHelper.fromItemStack(new ItemStack(Blocks.REDSTONE_ORE), 10, registryAccess));
        defaultConfig.getItemsList().add(ItemConfigHelper.fromItemStack(new ItemStack(Blocks.REDSTONE_BLOCK), 10, registryAccess));
        defaultConfig.getItemsList().add(ItemConfigHelper.fromItemStack(new ItemStack(Blocks.SOUL_LANTERN), 15, registryAccess));
        defaultConfig.getItemsList().add(ItemConfigHelper.fromItemStack(new ItemStack(Blocks.SOUL_CAMPFIRE), 15, registryAccess));
        defaultConfig.getItemsList().add(ItemConfigHelper.fromItemStack(new ItemStack(Blocks.SOUL_TORCH), 14, registryAccess));
        defaultConfig.getNotWaterProofList().add(ItemConfigHelper.fromItemStack(new ItemStack(Blocks.TORCH), 0, registryAccess));
        defaultConfig.getNotWaterProofList().add(ItemConfigHelper.fromItemStack(new ItemStack(Blocks.SOUL_TORCH), 0, registryAccess));
        defaultConfig.getNotWaterProofList().add(ItemConfigHelper.fromItemStack(new ItemStack(Blocks.CAMPFIRE), 0, registryAccess));
        defaultConfig.getNotWaterProofList().add(ItemConfigHelper.fromItemStack(new ItemStack(Blocks.SOUL_CAMPFIRE), 0, registryAccess));

        File configFile = server.getServerDirectory().resolve("config" + File.separatorChar + "dynamiclights_droppeditems.cfg").toFile();
        try {
            config = GsonConfig.loadConfigWithDefault(LightConfig.class, configFile, defaultConfig);
            if (config == null) {
                throw new UnsupportedOperationException("DroppedItemsLightSource failed parsing config file somehow...");
            }
            itemsMap = new ItemConfigHelper(config.getItemsList(), LOGGER, registryAccess);
            notWaterProofItems = new ItemConfigHelper(config.getNotWaterProofList(), LOGGER, registryAccess);
        } catch (IOException e) {
            e.printStackTrace();
        }
    }

    @SubscribeEvent
    public void entityJoinsWorld(EntityJoinLevelEvent event) {

        if (event.getLevel().isClientSide()) {
            return;
        }

        if (event.getEntity() instanceof ItemEntity itemEntity) {
            int lightLevel = getLightFromItemStack(itemEntity.getItem(), event.getLevel().registryAccess());
            if (lightLevel > 0) {
                EntityItemAdapter entityItemAdapter = new EntityItemAdapter(itemEntity);
                trackedItemMap.put(itemEntity, entityItemAdapter);
            }
        }
    }

    @SubscribeEvent
    public void serverWorldTick(TickEvent.LevelTickEvent.Post event) {

        if (event.side() != LogicalSide.SERVER) {
            return;
        }

        Iterator<Map.Entry<ItemEntity, EntityItemAdapter>> iterator = trackedItemMap.entrySet().iterator();
        while (iterator.hasNext()) {
            Map.Entry<ItemEntity, EntityItemAdapter> mapEntry = iterator.next();
            if (mapEntry.getKey().isAlive()) {
                mapEntry.getValue().onTick();
            } else {
                iterator.remove();
            }
        }
    }

    private int getLightFromItemStack(ItemStack stack, RegistryAccess registryAccess) {
        // First check whether the item has a tag that makes it emit light
        int level = ItemLightLevels.getLightFromItemStack(stack, "dropped");
        if (level > 0 && level <= 15) {
            return level;
        }

        // Then use our config file
        return itemsMap.getLightLevel(stack, registryAccess);
    }

    private class EntityItemAdapter implements IDynamicLightSource {

        private ItemEntity entity;
        private int lightLevel;
        private boolean enabled;
        private boolean notWaterProof;

        public EntityItemAdapter(ItemEntity eI) {
            lightLevel = 0;
            enabled = false;
            entity = eI;
            notWaterProof = notWaterProofItems.getLightLevel(eI.getItem(), eI.level().registryAccess()) > 0 || eI.getItem().tags().anyMatch(rl -> rl.location().equals(DynamicLights.NOT_WATERPROOF_TAG));
        }

        /**
         * Since they are IDynamicLightSource instances, they will already receive
         * updates! Why do we need to do this? Because seperate Thread!
         */
        public void onTick() {
            if (entity.isOnFire()) {
                lightLevel = 15;
            } else {
                lightLevel = getLightFromItemStack(entity.getItem(), entity.level().registryAccess());
                if (notWaterProof && entity.isInWater()) {
                    lightLevel = 0;
                }
            }

            if (!enabled && lightLevel > 0) {
                enableLight();
            } else if (enabled && lightLevel < 1) {
                disableLight();
            }
        }

        private void enableLight() {
            DynamicLights.addLightSource(this);
            enabled = true;
        }

        private void disableLight() {
            DynamicLights.removeLightSource(this);
            enabled = false;
        }

        @Override
        public Entity getAttachmentEntity() {
            return entity;
        }

        @Override
        public int getLightLevel() {
            return (notWaterProof && entity.isInWater()) ? 0 : lightLevel;
        }
    }

}