package atomicstryker.infernalmobs.client;

import atomicstryker.infernalmobs.common.InfernalMobsCore;
import atomicstryker.infernalmobs.common.MobModifier;
import atomicstryker.infernalmobs.common.SidedCache;
import net.minecraft.client.Minecraft;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RenderHudEvent;

import java.util.Map;

@EventBusSubscriber(value = Dist.CLIENT, modid = InfernalMobsCore.MOD_ID)
public class RendererBossGlow {

    protected static long nextParticleTimeMillis;

    @SubscribeEvent
    public static void onHudRenderFinished(RenderHudEvent.Post event) {
        Minecraft mc = Minecraft.getInstance();
        Entity viewEnt = mc.getCameraEntity();
        if (mc.isPaused() || viewEnt == null) {
            return;
        }
        if (System.currentTimeMillis() < nextParticleTimeMillis) {
            return;
        }
        nextParticleTimeMillis = System.currentTimeMillis() + 100L;
        Vec3 curPos = viewEnt.position();
        Map<LivingEntity, MobModifier> mobsmap = SidedCache.getInfernalMobs(viewEnt.level());
        mobsmap.keySet().stream().filter(ent -> ent.shouldRenderAtSqrDistance(curPos.distanceToSqr(ent.position()))
                && ent.isAlive()).forEach(ent -> ent.level().addParticle(ParticleTypes.WITCH,
                ent.getX() + (ent.level().getRandom().nextDouble() - 0.5D) * (double) ent.getBbWidth(),
                ent.getY() + ent.level().getRandom().nextDouble() * (double) ent.getBbHeight() - 0.25D,
                ent.getZ() + (ent.level().getRandom().nextDouble() - 0.5D) * (double) ent.getBbWidth(),
                (ent.level().getRandom().nextDouble() - 0.5D) * 2.0D,
                -ent.level().getRandom().nextDouble(),
                (ent.level().getRandom().nextDouble() - 0.5D) * 2.0D));
    }

}
