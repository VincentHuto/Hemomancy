package com.vincenthuto.hemomancy.client.render.entity.mob;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import com.vincenthuto.hemomancy.Hemomancy;
import com.vincenthuto.hemomancy.client.render.AnimationTime;
import com.vincenthuto.hemomancy.common.capability.HemoCapabilityAccess;
import com.vincenthuto.hemomancy.common.entity.menagerie.WildParasite;
import com.vincenthuto.hemomancy.common.entity.menagerie.WildParasiteState;
import com.vincenthuto.hemomancy.common.init.EntityInit;
import com.vincenthuto.hemomancy.common.network.menagerie.WildParasiteVisualPacket;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.animal.AbstractFish;
import net.minecraft.world.entity.animal.Chicken;
import net.minecraft.world.entity.animal.Squid;
import net.minecraft.world.level.Level;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RenderLivingEvent;
import net.neoforged.neoforge.network.handling.IPayloadContext;

import java.util.EnumMap;

@EventBusSubscriber(modid = Hemomancy.MOD_ID, value = Dist.CLIENT)
public final class WildParasiteVisuals {
    private static final ResourceLocation FLEA = Hemomancy.rloc("textures/particle/host_flea.png");
    private static final ResourceLocation OPEN_WINGS = Hemomancy.rloc("textures/particle/roost_mosquito_open.png");
    private static final ResourceLocation CLOSED_WINGS = Hemomancy.rloc("textures/particle/roost_mosquito_folded.png");
    private static final EnumMap<WildParasite, Entity> MODELS = new EnumMap<>(WildParasite.class);
    private static Level modelLevel;

    private WildParasiteVisuals() {}

    public static void sync(WildParasiteVisualPacket message, IPayloadContext context) {
        context.enqueueWork(() -> {
            var level = Minecraft.getInstance().level;
            if (level != null && level.getEntity(message.entityId()) instanceof LivingEntity host
                    && host.getUUID().equals(message.host())) {
                HemoCapabilityAccess.setWildParasites(host, new WildParasiteState(message.kind(), -1, false));
            }
        });
    }

    @SubscribeEvent
    public static void onLevelUnload(net.neoforged.neoforge.event.level.LevelEvent.Unload event) {
        if (event.getLevel() == modelLevel) {
            MODELS.clear();
            modelLevel = null;
        }
    }

    @SubscribeEvent
    public static void drawOnHost(RenderLivingEvent.Post<?, ?> event) {
        LivingEntity host = event.getEntity();
        WildParasite kind = HemoCapabilityAccess.wildParasites(host).parasite();
        if (kind == null || !host.isAlive() || host.isInvisible()
                || host.distanceToSqr(Minecraft.getInstance().gameRenderer.getMainCamera().getPosition()) > 24 * 24) return;
        PoseStack pose = event.getPoseStack();
        float partial = event.getPartialTick();
        float time = AnimationTime.gameTime(host.level(), partial);
        float width = host.getBbWidth(), height = host.getBbHeight();
        pose.pushPose();
        if (kind == WildParasite.TICK || kind == WildParasite.LEECH) {
            boolean swimmer = host instanceof AbstractFish || host instanceof Squid;
            boolean bird = host instanceof Chicken;
            float yaw = Mth.rotLerp(partial, host.yBodyRotO, host.yBodyRot);
            pose.mulPose(Axis.YP.rotationDegrees(-yaw));
            if (swimmer) pose.mulPose(Axis.XP.rotationDegrees(host.getViewXRot(partial)));
            float side = (host.getId() & 1) == 0 ? 1F : -1F;
            pose.translate(side * width * (swimmer ? .20F : .44F), height * (swimmer ? .04F : bird ? .70F : .62F),
                    swimmer ? -.17F * width : .24F * width);
            pose.mulPose(Axis.ZP.rotationDegrees(side * (kind == WildParasite.LEECH ? 72 : 36)));
            pose.mulPose(Axis.YP.rotationDegrees(kind == WildParasite.LEECH ? 90 : 18));
            if (kind == WildParasite.LEECH) {
                pose.mulPose(Axis.XP.rotationDegrees(Mth.sin(time * .14F) * 10F));
            }
            drawModel(kind, host.level(), pose, event.getMultiBufferSource(), event.getPackedLight(),
                    kind == WildParasite.TICK ? .15F : .63F, time);
        } else {
            pose.translate(0, height * (kind == WildParasite.FLEA ? .72 : .86), 0);
            drawCloud(kind, pose, event.getMultiBufferSource(), event.getPackedLight(), time,
                    kind == WildParasite.MOSQUITO ? Math.max(1.12F, width * 1.55F) : width * .52F,
                    kind == WildParasite.MOSQUITO ? Math.max(.46F, height * .62F) : .26F,
                    kind == WildParasite.MOSQUITO ? 36 : 6, 1);
        }
        pose.popPose();
    }

    public static void inJar(WildParasite kind, Level level, float partial, PoseStack pose, MultiBufferSource buffer, int light) {
        float time = level == null ? 0 : AnimationTime.gameTime(level, partial);
        pose.pushPose();
        pose.translate(.5, .28, .5);
        if (level != null && (kind == WildParasite.TICK || kind == WildParasite.LEECH || kind == WildParasite.FLEA)) {
            pose.mulPose(Axis.YP.rotationDegrees(time * 1.3F));
            drawModel(kind, level, pose, buffer, light, kind == WildParasite.LEECH ? .57F : .23F, time);
        } else {
            drawCloud(kind, pose, buffer, light, time, .16F, .12F, kind == WildParasite.MOSQUITO ? 10 : 3, .56F);
        }
        pose.popPose();
    }

    private static void drawModel(WildParasite kind, Level level, PoseStack pose, MultiBufferSource buffer, int light,
                                  float scale, float time) {
        if (modelLevel != level) {
            MODELS.clear();
            modelLevel = level;
        }
        Entity display = MODELS.computeIfAbsent(kind, key -> switch (key) {
            case TICK -> EntityInit.ordinary_tick.get().create(level);
            case LEECH -> EntityInit.leech.get().create(level);
            case FLEA -> EntityInit.flea.get().create(level);
            case MOSQUITO -> null;
        });
        if (display == null) return;
        display.tickCount = (int) time;
        pose.scale(scale, scale, scale);
        Minecraft.getInstance().getEntityRenderDispatcher().getRenderer(display)
                .render(display, 0, time - Mth.floor(time), pose, buffer, light);
    }

    private static void drawCloud(WildParasite kind, PoseStack pose, MultiBufferSource buffer, int light,
                                  float time, float width, float height, int count, float size) {
        boolean swarm = kind == WildParasite.MOSQUITO;
        for (int i = 0; i < count; i++) {
            float phase = i * 2.39996F;
            float spin = phase + time * (i % 2 == 0 ? .13F : -.095F);
            float radius = width * (swarm && i % 6 != 0 ? .86F + .16F * Mth.sin(time * .09F + phase)
                    : .54F + .24F * Mth.sin(time * .19F + phase));
            float y = swarm ? height * Mth.sin(time * .085F + phase * 2.9F) : height * Math.abs(Mth.sin(time * .21F + phase));
            pose.pushPose();
            pose.translate(Mth.cos(spin) * radius, y, Mth.sin(spin) * radius);
            pose.mulPose(Minecraft.getInstance().getEntityRenderDispatcher().cameraOrientation());
            pose.mulPose(Axis.ZP.rotationDegrees(Mth.sin(spin) * 48));
            ResourceLocation sprite = !swarm ? FLEA : ((int) (time + i) & 1) == 0 ? OPEN_WINGS : CLOSED_WINGS;
            VertexConsumer out = buffer.getBuffer(RenderType.entityCutoutNoCull(sprite));
            float extent = size * (swarm ? .10F : .052F);
            vertex(out, pose.last(), -extent, -extent, 0, 1, light);
            vertex(out, pose.last(), extent, -extent, 1, 1, light);
            vertex(out, pose.last(), extent, extent, 1, 0, light);
            vertex(out, pose.last(), -extent, extent, 0, 0, light);
            pose.popPose();
        }
    }

    private static void vertex(VertexConsumer out, PoseStack.Pose pose, float x, float y, int u, int v, int light) {
        out.addVertex(pose, x, y, 0).setColor(255, 255, 255, 255).setUv(u, v)
                .setOverlay(OverlayTexture.NO_OVERLAY).setLight(light).setNormal(pose, 0, 0, 1);
    }
}
