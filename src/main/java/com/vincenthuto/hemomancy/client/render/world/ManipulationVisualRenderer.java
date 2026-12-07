package com.vincenthuto.hemomancy.client.render.world;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import com.vincenthuto.hemomancy.Hemomancy;
import com.vincenthuto.hemomancy.client.render.AnimationTime;
import com.vincenthuto.hemomancy.client.render.HemoRenderTypes;
import com.vincenthuto.hemomancy.common.manipulation.ManipulationVisuals;
import com.vincenthuto.hemomancy.common.network.particle.ManipulationVisualPacket;
import com.vincenthuto.hemomancy.common.util.HemoEasing;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;

import java.util.ArrayList;
import java.util.List;

/** Server-timed spell cues, with physical surfaces and separate Lux/Umbra flow materials. */
@EventBusSubscriber(modid = Hemomancy.MOD_ID, value = Dist.CLIENT)
public final class ManipulationVisualRenderer {
    private static final List<Cue> CUES = new ArrayList<>();
    private static ClientLevel world;
    private static final LuxUmbraBatch FLOWS = new LuxUmbraBatch();
    private static final int EDGE = 0xFF6470;

    private ManipulationVisualRenderer() {}

    /** Forgets every cue, mote and ambient particle on this client at once (a review scene's reset between shots). */
    public static void clearAll() {
        CUES.clear();
        ManipulationMotes.clear();
        ManipulationAmbientParticles.clear();
    }

    public static void accept(ManipulationVisualPacket packet) {
        ClientLevel current = Minecraft.getInstance().level;
        if (world != current) { CUES.clear(); ManipulationMotes.clear(); ManipulationAmbientParticles.clear(); PuppetStringStates.clear();
            com.vincenthuto.hemomancy.client.data.StrandClientState.clear(); world = current; }
        if (current == null || !Float.isFinite(packet.radius()) || packet.radius() < 0 || packet.radius() > 100000
                || packet.radius()>128
                || !finite(packet.from()) || !finite(packet.to())) return;
        long now = current.getGameTime();
        // A strand is drawn by every client from the caster's look; its cue only opens, refreshes and ends it.
        if (packet.form() == ManipulationVisuals.Form.STRAND) {
            com.vincenthuto.hemomancy.client.data.StrandClientState.accept(packet, current);
            return;
        }
        PuppetStringStates.accept(packet,now);
        com.vincenthuto.hemomancy.client.render.layer.MortemSkinLayer.accept(packet,current);
        com.vincenthuto.hemomancy.client.render.layer.ThermalSkinLayer.accept(packet,current);
        com.vincenthuto.hemomancy.client.data.GlacialCourseClientState.accept(packet,current);
        com.vincenthuto.hemomancy.client.data.SpecularPaneClientState.accept(packet,current);
        boolean keyed = packet.entityId() >= 0 || packet.form() == ManipulationVisuals.Form.WELL
                || packet.form() == ManipulationVisuals.Form.BEACON || packet.form() == ManipulationVisuals.Form.ORE
                || packet.form() == ManipulationVisuals.Form.CRUOR_SURFACE || packet.form() == ManipulationVisuals.Form.UMBRAL_FIELD
                || packet.form() == ManipulationVisuals.Form.FACETED_EYE || packet.form() == ManipulationVisuals.Form.SHADE_FIELD;
        if (keyed) {
            for (Cue cue : CUES) {
                if (!cue.life.retiring() && sameSource(cue.packet, packet)) {
                    if (packet.ticks() <= 0 || emptyCount(packet)) retire(cue,current);
                    else {
                        cue.chargeProgress.update(packet.radius(),now+AnimationTime.partialTick());
                        cue.packet=packet;
                        cue.life.refresh(now,packet.ticks());
                    }
                    return;
                }
            }
        }
        if (packet.ticks() <= 0 || emptyCount(packet)) return;
        if (CUES.size() >= 192) CUES.removeFirst();
        ManipulationMotes.emit(packet,current,false);
        ManipulationAmbientParticles.formation(packet,current);
        CUES.add(new Cue(packet,packet.form()==ManipulationVisuals.Form.WHITE_VERDICT
                ? ManipulationLifecycle.afterglow(now,packet.ticks())
                : new ManipulationLifecycle(now,packet.ticks(),keyed)));
    }

    private static boolean emptyCount(ManipulationVisualPacket packet) {
        return packet.count()<=0 && (packet.form()==ManipulationVisuals.Form.CROWN
                || packet.form()==ManipulationVisuals.Form.CHOIR || packet.form()==ManipulationVisuals.Form.WARD);
    }

    private static void retire(Cue cue,ClientLevel level) {
        if(cue.packet.form().name().endsWith("_CHARGE") && cue.lastChargeFrame!=null)
            cue.packet=cue.lastChargeFrame;
        if(cue.life.retire(level.getGameTime())) {
            var packet=cue.packet;
            ManipulationMotes.emit(new ManipulationVisualPacket(packet.form(),-1,cue.lastFrom,
                    packet.to(),packet.radius(),0,packet.count()),level,true);
        }
    }

    private static boolean sourceActive(Cue cue,ClientLevel level) {
        var packet=cue.packet;
        if(packet.form()==ManipulationVisuals.Form.CRUOR_SURFACE) {
            var pos=net.minecraft.core.BlockPos.containing(packet.from());
            if(!level.getBlockState(pos).is(com.vincenthuto.hemomancy.common.init.BlockInit.frozen_cruor.get()))return false;
            int mask=0;
            for(var side:net.minecraft.core.Direction.values())
                if(!level.getBlockState(pos.relative(side)).is(com.vincenthuto.hemomancy.common.init.BlockInit.frozen_cruor.get()))mask|=1<<side.ordinal();
            cue.exposedFaces=mask;
            return true;
        }
        if(packet.entityId()<0)return true;
        var entity=level.getEntity(packet.entityId());
        // An arrival cue can beat the body's spawn packet; wait briefly for it rather than retiring.
        if(entity==null && packet.form()==ManipulationVisuals.Form.PUPPET_DESCEND && level.getGameTime()-cue.life.born<6)return true;
        // Once the haul begins the Recall carries on past its discarded body: the last clot still reels into the Crossbar.
        if(packet.form()==ManipulationVisuals.Form.VESPER_RECALL && level.getGameTime()-cue.life.born>=
                com.vincenthuto.hemomancy.common.entity.boss.endgame.VesperRecallRules.HAUL_TICK
                && (entity==null || !entity.isAlive()))return level.getGameTime()-cue.life.born<packet.ticks();
        if(entity==null || !entity.isAlive())return false;
        cue.lastFrom=entity.position();
        if(packet.form().name().endsWith("_CHARGE"))cue.lastFrom=cue.lastFrom.add(0,entity.getEyeHeight(),0);
        // Remote entities do not synchronize their full effect map to this client.
        if(entity==Minecraft.getInstance().player && entity instanceof net.minecraft.world.entity.LivingEntity living) {
            var required=switch(packet.form()) {
                case MARK -> com.vincenthuto.hemomancy.common.init.EffectInit.disrupted;
                case RETORT -> com.vincenthuto.hemomancy.common.init.EffectInit.iron_retort;
                case HUNGER -> com.vincenthuto.hemomancy.common.init.EffectInit.insatiable_hunger;
                case GRAVE -> com.vincenthuto.hemomancy.common.init.EffectInit.grave_debt;
                case WOUND -> com.vincenthuto.hemomancy.common.init.EffectInit.blood_loss;
                default -> null;
            };
            return required==null || living.hasEffect(required);
        }
        return true;
    }

    private static boolean finite(Vec3 v) {
        return Double.isFinite(v.x) && Double.isFinite(v.y) && Double.isFinite(v.z);
    }

    private static boolean sameSource(ManipulationVisualPacket a, ManipulationVisualPacket b) {
        return a.form() == b.form() && a.entityId() == b.entityId()
                && (a.entityId() >= 0 || a.from().equals(b.from()));
    }

    @SubscribeEvent
    public static void tick(ClientTickEvent.Post event) {
        ClientLevel current = Minecraft.getInstance().level;
        if (world != current) { CUES.clear(); ManipulationMotes.clear(); ManipulationAmbientParticles.clear(); PuppetStringStates.clear();
            com.vincenthuto.hemomancy.client.data.StrandClientState.clear();
            com.vincenthuto.hemomancy.client.render.item.harbinger.HeldWeaponPose.clear(); world = current; }
        LuxUmbraEffects.tick();
        BloodFlowEffects.tick();
        BloodProjectileEffects.tick();
        BloodBindingTendrilRenderer.tick();
        StrandRenderer.tick();
        WorkingCraftSwallowRenderer.tick();
        WorldRiteFinaleGeometry.tick();
        FerricDuctilisEffects.tick();
        ThermalParticles.tick();
        LivingTorchFlames.tick();
        if (current != null) CUES.removeIf(c -> {
            c.fragments.update(c.packet,current.getGameTime()-c.life.born);
            if(!c.life.retiring() && (c.life.expired(current.getGameTime()) || !sourceActive(c,current)))
                retire(c,current);
            if (!c.life.retiring()) {
                c.surface.update(current,c.packet.form(),c.lastFrom,c.packet.radius());
                if (current.getGameTime()-c.life.born>8)
                    ManipulationAmbientParticles.ambient(c.packet,current);
            }
            return c.life.finished(current.getGameTime());
        });
    }

    public static void render(RenderLevelStageEvent event) {
        boolean solids=event.getStage()==RenderLevelStageEvent.Stage.AFTER_ENTITIES;
        if ((!solids && event.getStage()!=RenderLevelStageEvent.Stage.AFTER_LEVEL) || world==null) return;
        var mc = Minecraft.getInstance();
        if (world != mc.level) return;
        float partial = event.getPartialTick().getGameTimeDeltaPartialTick(false);
        double time = AnimationTime.gameTime(world, partial);
        Vec3 camera = event.getCamera().getPosition();
        Vec3 right = new Vec3(new org.joml.Vector3f(1, 0, 0).rotate(event.getCamera().rotation()));
        Vec3 up = new Vec3(new org.joml.Vector3f(0, 1, 0).rotate(event.getCamera().rotation()));
        if(!solids)com.vincenthuto.hemomancy.client.render.item.harbinger.FirstPersonPalm.worldProjection(event.getProjectionMatrix());
        LuxUmbraRenderTypes.begin(time);
        ThermalRenderTypes.begin(time);
        AnimusMortemRenderTypes.begin(time);
        FerricDuctilisRenderTypes.begin(time);
        FerricDuctilisGeometry.begin();
        FLOWS.clear();
        // AFTER_LEVEL has already popped the world's camera matrix and composited clouds.
        PoseStack poses = new PoseStack();
        if(!solids)poses.mulPose(event.getModelViewMatrix());
        var buffers = mc.renderBuffers().bufferSource();
        SchoolStateVisuals.collect(poses, FLOWS, solids ? buffers.getBuffer(FerricDuctilisRenderTypes.IRON) : null,
                solids ? null : buffers.getBuffer(ThermalRenderTypes.CORE), camera, time, partial, solids);
        if (!solids) MycophantSiphonTetherGeometry.collect(world, poses, FLOWS.vertices(LuxUmbraBatch.Material.CRUOR),
                camera, time, partial);
        if (!solids) MycophantGazeGeometry.collect(world, poses, FLOWS.vertices(LuxUmbraBatch.Material.LUX), camera, time, partial);
        if (!solids) VelorumRimeGeometry.collect(world, poses, FLOWS, camera, right, up, partial);
        VelorumTelegraphPass.collect(world, poses, FLOWS, camera, right, up, time, partial, solids);
        if (!solids) PutricielOfferingGeometry.collect(world, poses, FLOWS, camera, right, up, partial);
        PutricielTelegraphPass.collect(world, poses, FLOWS, camera, right, up, time, partial, solids);
        if (!solids) SeraphaeRadianceGeometry.collect(world, poses, FLOWS, camera, right, up, time, partial);
        // A turned pool's school look over its footprint, such as Flammeus's standing flame (ground blood, stage 2).
        if (!solids) BloodPoolRenderer.collectTurned(world, poses, FLOWS, camera, right, up, time);
        // A turned pool's iron, such as Ferric's standing filings (ground blood, stage 3).
        if (solids) BloodPoolRenderer.collectTurnedIron(world, poses, buffers.getBuffer(FerricDuctilisRenderTypes.IRON), camera, time);
        SeraphaeTelegraphPass.collect(world, poses, FLOWS, camera, right, up, time, partial, solids);
        // The plain blood guard's shield, drawn from each bearer's hold rather than a cue (blood moveset, stage 1).
        if (!solids) BloodGuardGeometry.collect(world, poses, FLOWS.vertices(LuxUmbraBatch.Material.ANIMUS), camera, right, up,
                time, partial);
        // The Current's live beads between pulses: the bodies its next sweep can link (blood moveset, stage 3).
        if (!solids) SynapticCurrentGeometry.collect(world, poses, FLOWS.vertices(LuxUmbraBatch.Material.DUCTILIS), camera, right, up,
                time, partial);
        // The magnetic pillar's placement ghost, the caster's own, while the Magnetism family's heavy is only the pillar.
        MagnetismPillarGhost.collect(poses, solids ? buffers.getBuffer(FerricDuctilisRenderTypes.IRON) : FerricDuctilisGeometry.DISCARD,
                solids ? FerricDuctilisGeometry.DISCARD : FLOWS.vertices(LuxUmbraBatch.Material.DUCTILIS), camera, time, solids);
        // Animus's stage 3 moves, drawn from their synced entities: the tide's crest, the slab, the condensed cloud's feed.
        if (!solids) {
            HematicTideGeometry.collect(world, poses, FLOWS.vertices(LuxUmbraBatch.Material.ANIMUS), camera, right, up, time, partial);
            HematicSlabGeometry.collect(world, poses, FLOWS.vertices(LuxUmbraBatch.Material.ANIMUS), camera, right, up, time, partial);
            BloodCloudCondenseGeometry.collect(world, poses, FLOWS.vertices(LuxUmbraBatch.Material.ANIMUS), camera, right, up,
                    time, partial);
        }
        HemorathReliquaryGeometry.collect(world, poses, FLOWS,
                solids ? buffers.getBuffer(HemorathRenderTypes.IRON) : FerricDuctilisGeometry.DISCARD,
                camera, right, up, time, partial, solids);
        for (Cue cue : CUES) {
            var packet = cue.packet;
            if(solids && !FerricDuctilisGeometry.handles(packet.form()) && !LodestoneCollapseGeometry.handles(packet.form())
                    && !LodestoneFieldGeometry.handles(packet.form())
                    && !WeaponConjureGeometry.handles(packet.form()) && !SanguineMendingGeometry.handles(packet.form())
                    && !ForgedNeedleGeometry.handlesCharge(packet.form()) && !HemorathReliquaryGeometry.handles(packet.form())
                    && !StrandRenderer.handlesAccent(packet.form())
                    && !canonGift(packet.form())
                    && !NeedleFlickGeometry.handles(packet.form()) && !IronRetortGuardGeometry.handles(packet.form())
                    && !FerricRecoilGeometry.handles(packet.form()) && !IronForkGeometry.handles(packet.form())
                    && !LodgedNeedleMarks.handles(packet.form())
                    && !LodestoneBedGeometry.handles(packet.form()) && !FilingSnapGeometry.handles(packet.form())
                    && !ClosingPlatesGeometry.handles(packet.form())
                    && !CastImpactGeometry.handles(packet.form()))continue;
            Vec3 from = cue.lastFrom;
            if (!cue.life.retiring() && packet.entityId() >= 0) {
                var entity = world.getEntity(packet.entityId());
                if (!sourceActive(cue,world)) {retire(cue,world);continue;}
                // A Recall whose body has been hauled off keeps drawing at its last position.
                if (entity==null && !VesperRecallGeometry.handles(packet.form())) continue;
                if (entity!=null) {
                    if(AnimusMortemGeometry.handles(packet.form()) && entity.isInvisible())continue;
                    from = entity.getPosition(partial);
                    if (packet.form().name().endsWith("_CHARGE")) from = from.add(0,entity.getEyeHeight(),0);
                    cue.lastFrom=from;
                    if ((packet.form()==ManipulationVisuals.Form.IRON_HEART || packet.form()==ManipulationVisuals.Form.BLACK_HEART
                            || bodyAnchored(packet.form())
                            || RadiantWakeGeometry.handles(packet.form())
                            || canonGift(packet.form())
                            || packet.form()==ManipulationVisuals.Form.RIPOSTE || PhoenixDebtGeometry.handles(packet.form()))
                            && entity instanceof net.minecraft.world.entity.LivingEntity living) {
                        cue.bodyYaw=Mth.rotLerp(partial,living.yBodyRotO,living.yBodyRot);
                        cue.headYaw=Mth.rotLerp(partial,living.yHeadRotO,living.yHeadRot);
                        cue.bodyScale=living.getScale();
                        cue.crouching=living.isCrouching();
                    }
                }
            }
            if (from.distanceToSqr(camera) > 128 * 128) continue;
            if (packet.form().name().endsWith("_CHARGE") && !cue.life.retiring()) {
                var entity=world.getEntity(packet.entityId());
                if (entity!=null) {
                    float progress=cue.chargeProgress.sample(time);
                    if(entity==mc.player) {
                        var selected=com.vincenthuto.hemomancy.common.capability.HemoCapabilityAccess.getKnownManipulations(mc.player).getSelectedManip();
                        int held=com.vincenthuto.hemomancy.client.event.ManipulationChargeInput.getManipulationChargeTicks();
                        if(selected!=null && held>0 && ManipulationVisuals.chargeForm(selected.getName())==packet.form())
                            progress=com.vincenthuto.hemomancy.common.manipulation.ManipulationCastingRules.chargeFraction(
                                    held-1+partial,selected.getRequiredChargeTicks());
                        // The Rend family's Well carries its own progress from the hold (blood moveset, stage 3).
                        else if(packet.form()==ManipulationVisuals.Form.WELL_CHARGE && packet.count()
                                ==com.vincenthuto.hemomancy.common.manipulation.tenebris.UmbralRendFamilyRules.WELL_CUE_COUNT)
                            progress=cue.chargeProgress.sample(time);
                        else if(cue.lastChargeFrame!=null) progress=cue.lastChargeFrame.radius();
                    }
                    Vec3 aim=from.add(entity.getViewVector(partial).scale(8+16*progress));
                    Vec3 to=world.clip(new net.minecraft.world.level.ClipContext(from,aim,
                            net.minecraft.world.level.ClipContext.Block.COLLIDER,
                            net.minecraft.world.level.ClipContext.Fluid.NONE,entity)).getLocation();
                    packet=new ManipulationVisualPacket(packet.form(),packet.entityId(),from,to,
                            progress,packet.ticks(),packet.count());
                    cue.lastChargeFrame=packet;
                }
            }
            float age = (float) (time - cue.life.born);
            poses.pushPose();
            poses.translate(from.x - camera.x, from.y - camera.y, from.z - camera.z);
            if(packet.form()==ManipulationVisuals.Form.IRON_HEART || packet.form()==ManipulationVisuals.Form.BLACK_HEART)
                IronHeartAttachment.apply(poses,cue.bodyYaw,cue.bodyScale*.9f,cue.crouching);
            if(bodyAnchored(packet.form())) {
                // Body-anchored casts author their own timelines from the caster's pose, like the riposte swing.
                float opacity=cue.life.retiring()?cue.life.retiredOpacity()*cue.life.residue(time):1;
                var source=packet.entityId()>=0?world.getEntity(packet.entityId()):null;
                // The slip's own Veil hides its caster the moment it sheds; the shed shade is the slip, so it still shows.
                if(source!=null && source.isInvisible() && !VeilSlipGeometry.showsWhileHidden(packet)) {poses.popPose();continue;}
                CasterFrame frame=casterFrame(cue,source,partial,from);
                Vec3 eye=camera.subtract(from);
                var form=packet.form();
                if(ReapingCutGeometry.handles(form) || HungerDrawGeometry.anchored(form)) {
                    // Mortem's cut and tether root on the Staff's head as it is held (blood moveset, stage 3).
                    Vec3 head=null;
                    if(source instanceof net.minecraft.world.entity.player.Player player) {
                        Vec3 top=com.vincenthuto.hemomancy.client.render.item.harbinger.HeldWeaponPose.top(player,player.getMainArm(),player.getMainHandItem());
                        if(top!=null)head=top.subtract(from);
                    }
                    if(ReapingCutGeometry.handles(form))
                        ReapingCutGeometry.draw(packet,poses,FLOWS.vertices(LuxUmbraBatch.Material.MORTEM),FLOWS.vertices(LuxUmbraBatch.Material.ANIMUS),
                                eye,right,up,time,age,opacity,frame,head,from);
                    else
                        HungerDrawGeometry.draw(packet,poses,FLOWS.vertices(LuxUmbraBatch.Material.MORTEM),FLOWS.vertices(LuxUmbraBatch.Material.ANIMUS),
                                eye,right,up,time,age,opacity,frame,head,from,world,partial);
                }
                else if(DeadPledgeGeometry.handles(form))
                    // The pledge's veins and knots on the guarding forearm and chest (blood moveset, stage 3).
                    DeadPledgeGeometry.draw(packet,poses,FLOWS.vertices(LuxUmbraBatch.Material.MORTEM),FLOWS.vertices(LuxUmbraBatch.Material.ANIMUS),
                            eye,right,up,time,age,opacity,frame,
                            !(source instanceof net.minecraft.world.entity.LivingEntity pledger)
                                    || pledger.getMainArm()==net.minecraft.world.entity.HumanoidArm.RIGHT);
                else if(NeedleFlickGeometry.handles(form)) {
                    // The flick forges at the Staff's head as it is actually held, grip and head as offsets from the feet.
                    Vec3 grip=null,head=null;
                    if(source instanceof net.minecraft.world.entity.player.Player player) {
                        var held=heldWeapon(player,player.getMainArm(),player.getMainHandItem(),from);
                        if(held!=null)grip=held.grip();
                        Vec3 top=com.vincenthuto.hemomancy.client.render.item.harbinger.HeldWeaponPose.top(player,player.getMainArm(),player.getMainHandItem());
                        if(top!=null)head=top.subtract(from);
                    }
                    NeedleFlickGeometry.draw(packet,poses,solids?buffers.getBuffer(FerricDuctilisRenderTypes.IRON):FerricDuctilisGeometry.DISCARD,
                            solids?FerricDuctilisGeometry.DISCARD:FLOWS.vertices(LuxUmbraBatch.Material.DUCTILIS),eye,right,up,time,age,opacity,frame,grip,head);
                }
                else if(SpecularPaneGeometry.anchored(form))
                    // The Specular Pane in its own plane, grown off the guarding forearm (blood moveset, stage 3, Lux's guard).
                    SpecularPaneGeometry.draw(packet,poses,FLOWS.vertices(LuxUmbraBatch.Material.LUX),eye,right,up,time,age,opacity,frame,from,source);
                else if(WakeGlideGeometry.handles(form))
                    // The Wake glide's wings and falling streams, or a crown on a body its pulse lit (Lux's movement).
                    WakeGlideGeometry.draw(packet,poses,FLOWS.vertices(LuxUmbraBatch.Material.LUX),eye,right,up,time,age,opacity,frame,source);
                else if(IronRetortGuardGeometry.anchored(form))
                    // The Retort's collar of spines over chest and shoulders, aimed at needled strikers (blood moveset, stage 3).
                    IronRetortGuardGeometry.draw(packet,poses,solids?buffers.getBuffer(FerricDuctilisRenderTypes.IRON):FerricDuctilisGeometry.DISCARD,
                            solids?FerricDuctilisGeometry.DISCARD:FLOWS.vertices(LuxUmbraBatch.Material.DUCTILIS),eye,right,up,time,age,opacity,frame,
                            source instanceof net.minecraft.world.entity.LivingEntity living?living:null,from);
                else if(SynapticCurrentGeometry.handles(form))
                    // The Current's web (blood moveset, stage 3): the trunk from the casting hand, keyed to the caster each
                    // pulse; a link from the root to a charged body. The count is the struck body's id.
                    SynapticCurrentGeometry.draw(packet,poses,FLOWS.vertices(LuxUmbraBatch.Material.DUCTILIS),eye,right,up,time,age,opacity,
                            frame,world.getEntity(packet.count()),from);
                else if(WeaponConjureGeometry.handles(form)) {
                    // Harden on the weapon as it is actually held; the paired claws harden in both hands.
                    WeaponConjureGeometry.Held main=null,off=null;
                    if(source instanceof net.minecraft.world.entity.player.Player player) {
                        main=heldWeapon(player,player.getMainArm(),player.getMainHandItem(),from);
                        if(com.vincenthuto.hemomancy.common.manipulation.ferric.WeaponConjureRules.decodeWeapon(packet.count())
                                ==com.vincenthuto.hemomancy.common.manipulation.ferric.WeaponConjureRules.CLAWS)
                            off=heldWeapon(player,player.getMainArm().getOpposite(),player.getOffhandItem(),from);
                    }
                    WeaponConjureGeometry.draw(packet,poses,FLOWS,solids?buffers.getBuffer(FerricDuctilisRenderTypes.IRON):FerricDuctilisGeometry.DISCARD,
                            solids?FerricDuctilisGeometry.DISCARD:buffers.getBuffer(ThermalRenderTypes.CORE),solids,eye,right,up,time,age,opacity,frame,main,off);
                }
                else if(SanguineMendingGeometry.handles(form))
                    SanguineMendingGeometry.draw(packet,poses,solids?buffers.getBuffer(FerricDuctilisRenderTypes.IRON):FerricDuctilisGeometry.DISCARD,
                            solids?FerricDuctilisGeometry.DISCARD:FLOWS.vertices(LuxUmbraBatch.Material.DUCTILIS),eye,right,up,time,age,opacity,frame);
                else if(BloodRushGeometry.handles(form))
                    BloodRushGeometry.draw(packet,poses,FLOWS.vertices(LuxUmbraBatch.Material.ANIMUS),FLOWS.vertices(LuxUmbraBatch.Material.FLAME),
                            eye,right,up,time,age,opacity,frame);
                else if(SanguineWardGeometry.handles(form))
                    SanguineWardGeometry.draw(packet,poses,FLOWS.vertices(LuxUmbraBatch.Material.DUCTILIS),eye,right,up,time,age,opacity,frame,
                            source==null?1.8:source.getBbHeight(),source==null?.6:source.getBbWidth());
                else if(CellHandGeometry.handles(form)) {
                    // Reach whatever the hand is draining or pouring into, resolved exactly as the cell particles do.
                    java.util.List<Vec3> targets=java.util.List.of();
                    if(source instanceof net.minecraft.world.entity.LivingEntity living) {
                        Vec3 palm=from.add(frame.hand());
                        var found=com.vincenthuto.hemomancy.client.render.item.harbinger.CellHandParticleEffects.useTargets(living,palm);
                        if(found!=null&&found.replaced()) { poses.popPose(); continue; }
                        if(found!=null) { Vec3 feet=from; targets=found.points().stream().map(t -> t.subtract(feet)).toList(); }
                    }
                    CellHandGeometry.draw(packet,poses,FLOWS.vertices(LuxUmbraBatch.Material.ANIMUS),eye,right,up,time,age,opacity,frame,targets,from);
                }
                else if(CauteryGuardGeometry.handles(form))
                    // Cautery crusts the off forearm the pose raises (blood moveset, stage 3, Flammeus's guard).
                    CauteryGuardGeometry.guard(packet,poses,FLOWS.vertices(LuxUmbraBatch.Material.FLAME),
                            FLOWS.vertices(LuxUmbraBatch.Material.MOLTEN),eye,right,up,time,age,opacity,frame);
                else if(UpdraftLaunchGeometry.handles(form))
                    // The Updraft's jet, hang and plunge ride the body (Flammeus's movement).
                    UpdraftLaunchGeometry.draw(packet,poses,FLOWS.vertices(LuxUmbraBatch.Material.FLAME),
                            FLOWS.vertices(LuxUmbraBatch.Material.MOLTEN),eye,right,up,time,age,opacity,frame);
                else if(FlamePaintHeldGeometry.anchored(form)) {
                    // Crimson Flame's held paint: a ball of flame at the Staff's head, else the palm.
                    Vec3 head=source instanceof net.minecraft.world.entity.player.Player player
                            ?AnimusStaffAnchor.head(player,partial).subtract(from):frame.hand();
                    FlamePaintHeldGeometry.draw(packet,poses,FLOWS.vertices(LuxUmbraBatch.Material.FLAME),eye,right,up,time,age,opacity,frame,head);
                }
                else if(ParoxysmSurgeGeometry.handles(form))
                    // The humoral paroxysm: the body's veins surging in its dominant schools' colours.
                    ParoxysmSurgeGeometry.draw(packet,poses,FLOWS,eye,right,up,time,age,opacity,frame,
                            source==null?1.8:source.getBbHeight());
                else if(VeilSlipGeometry.handles(form))
                    // The slip's sheath, shed strips and cut ride the body (blood moveset, stage 3, Tenebris's guard).
                    VeilSlipGeometry.draw(packet,poses,FLOWS.vertices(LuxUmbraBatch.Material.UMBRA),eye,right,up,time,age,opacity,frame,
                            source!=null && source.isInvisible());
                else if(GlacialCourseGeometry.handles(form))
                    // The course authors its own bloom, glide, kick-off and fray; the track is the caster's last foot positions.
                    GlacialCourseGeometry.draw(packet,poses,FLOWS.vertices(LuxUmbraBatch.Material.CRUOR),FLOWS.vertices(LuxUmbraBatch.Material.RIME),
                            buffers.getBuffer(ThermalRenderTypes.CORE),eye,right,up,time,age,opacity,frame,
                            GlacialCourseGeometry.trail(world,packet,source,from,time,partial));
                else
                    AvatarManifestGeometry.draw(packet,poses,FLOWS.vertices(LuxUmbraBatch.Material.ANIMUS),eye,right,up,time,age,opacity,frame);
                poses.popPose();continue;
            }
            if(canonGift(packet.form())) {
                // The Saint gifts author their own timelines; iron and bone in the solid pass, blood and light in the flow pass.
                float opacity=cue.life.retiring()?cue.life.retiredOpacity()*cue.life.residue(time):1;
                var source=packet.entityId()>=0?world.getEntity(packet.entityId()):null;
                if(source!=null && source.isInvisible()) {poses.popPose();continue;}
                var caster=packet.form()==ManipulationVisuals.Form.TITHE_CHAIN?world.getEntity(packet.count()):source;
                if(packet.form()==ManipulationVisuals.Form.TITHE_CHAIN && caster==null) {poses.popPose();continue;}
                CasterFrame frame=packet.form()==ManipulationVisuals.Form.TITHE_CHAIN?giftChainFrame(caster,partial,from)
                        :casterFrame(cue,source,partial,from);
                var gift=new CanonGiftDraw(poses,FLOWS,buffers,solids,camera.subtract(from),
                        right,up,time,age,opacity,frame,source,caster,from,partial);
                if(CrimsonTitheGeometry.handles(packet.form())) CrimsonTitheGeometry.draw(packet,gift);
                else if(UnclosingEyeGeometry.handles(packet.form())) UnclosingEyeGeometry.draw(packet,gift);
                else if(BloomOfRotGeometry.handles(packet.form())) BloomOfRotGeometry.draw(packet,gift);
                else EndlessHourGeometry.draw(packet,gift);
                poses.popPose();continue;
            }
            if(FerricDuctilisGeometry.handles(packet.form())) {
                float formation=cue.life.retiring()?cue.life.retiredFormation():cue.life.formation(time);
                float opacity=cue.life.retiring()?cue.life.retiredOpacity()*cue.life.residue(time):cue.life.presence(time);
                var source=world.getEntity(packet.entityId());
                FerricDuctilisGeometry.draw(packet,poses,solids?buffers.getBuffer(FerricDuctilisRenderTypes.IRON):FerricDuctilisGeometry.DISCARD,
                        solids?FerricDuctilisGeometry.DISCARD:FLOWS.vertices(LuxUmbraBatch.Material.DUCTILIS),camera.subtract(from),right,up,time,age,formation,opacity,
                        source instanceof net.minecraft.world.entity.LivingEntity living?living:null,cue.life.born);
                poses.popPose();continue;
            }
            if(LodestoneCollapseGeometry.handles(packet.form())) {
                // The collapse authors its own pull, crush and sink; iron goes to the solid pass, field and blood to the flow pass.
                float opacity=cue.life.retiring()?cue.life.retiredOpacity()*cue.life.residue(time):1;
                LodestoneCollapseGeometry.draw(packet,poses,solids?buffers.getBuffer(FerricDuctilisRenderTypes.IRON):FerricDuctilisGeometry.DISCARD,
                        solids?FerricDuctilisGeometry.DISCARD:FLOWS.vertices(LuxUmbraBatch.Material.DUCTILIS),camera.subtract(from),right,up,time,age,opacity);
                poses.popPose();continue;
            }
            if(LodestoneFieldGeometry.handles(packet.form())) {
                // The axe's field authors its own bite, held pulses and sink; iron in the solid pass, field and blood in the flow pass.
                float opacity=cue.life.retiring()?cue.life.retiredOpacity()*cue.life.residue(time):1;
                LodestoneFieldGeometry.draw(packet,poses,solids?buffers.getBuffer(FerricDuctilisRenderTypes.IRON):FerricDuctilisGeometry.DISCARD,
                        solids?FerricDuctilisGeometry.DISCARD:FLOWS.vertices(LuxUmbraBatch.Material.DUCTILIS),camera.subtract(from),right,up,time,age,opacity);
                poses.popPose();continue;
            }
            if(StrandRenderer.handlesAccent(packet.form())) {
                // A strand's accent authors its own flash, burst and fray.
                float opacity=cue.life.retiring()?cue.life.retiredOpacity()*cue.life.residue(time):1;
                StrandRenderer.drawAccent(packet,poses,FLOWS,solids?buffers.getBuffer(FerricDuctilisRenderTypes.IRON):FerricDuctilisGeometry.DISCARD,
                        solids,camera.subtract(from),right,up,time,age,opacity);
                poses.popPose();continue;
            }
            if(SearingLashGeometry.handles(packet.form())) {
                // The whip authors its own uncoil, crack and burn-away.
                float opacity=cue.life.retiring()?cue.life.retiredOpacity()*cue.life.residue(time):1;
                SearingLashGeometry.draw(packet,poses,FLOWS.vertices(LuxUmbraBatch.Material.FLAME),FLOWS.vertices(LuxUmbraBatch.Material.MOLTEN),
                        camera.subtract(from),right,up,time,age,opacity);
                poses.popPose();continue;
            }
            if(CauteryGuardGeometry.handles(packet.form())) {
                // Cautery's drink and vent author their own throw, splash, tongues and fray (blood moveset, stage 3).
                float opacity=cue.life.retiring()?cue.life.retiredOpacity()*cue.life.residue(time):1;
                CauteryGuardGeometry.burst(packet,poses,FLOWS.vertices(LuxUmbraBatch.Material.FLAME),FLOWS.vertices(LuxUmbraBatch.Material.MOLTEN),
                        camera.subtract(from),right,up,time,age,opacity);
                poses.popPose();continue;
            }
            if(UpdraftLaunchGeometry.handles(packet.form())) {
                // The Updraft's slam authors its own splash, tongues and fray.
                float opacity=cue.life.retiring()?cue.life.retiredOpacity()*cue.life.residue(time):1;
                UpdraftLaunchGeometry.slam(packet,poses,FLOWS.vertices(LuxUmbraBatch.Material.FLAME),FLOWS.vertices(LuxUmbraBatch.Material.MOLTEN),
                        camera.subtract(from),right,up,time,age,opacity);
                poses.popPose();continue;
            }
            if(VitricSeedGeometry.handles(packet.form())) {
                // The vitric seed authors its forming, swell, anneal and burst; the held seed's tether runs from the Staff's head.
                float opacity=cue.life.retiring()?cue.life.retiredOpacity()*cue.life.residue(time):1;
                var source=packet.entityId()>=0?world.getEntity(packet.entityId()):null;
                if(source!=null && source.isInvisible()) {poses.popPose();continue;}
                VitricSeedGeometry.draw(packet,poses,FLOWS.vertices(LuxUmbraBatch.Material.FLAME),FLOWS.vertices(LuxUmbraBatch.Material.MOLTEN),
                        FLOWS.vertices(LuxUmbraBatch.Material.GLASS),camera.subtract(from),right,up,from,time,age,opacity,partial);
                poses.popPose();continue;
            }
            if(RimeFlurryGeometry.handles(packet.form())) {
                // The rime string's burst authors its own crack, settle and flake; its crust reads the ground and the bodies round it.
                float opacity=cue.life.retiring()?cue.life.retiredOpacity()*cue.life.residue(time):1;
                RimeFlurryGeometry.splash(world,packet,poses,FLOWS.vertices(LuxUmbraBatch.Material.CRUOR),FLOWS.vertices(LuxUmbraBatch.Material.RIME),
                        buffers.getBuffer(ThermalRenderTypes.CORE),from,camera.subtract(from),right,up,time,age,opacity,cue.life.born,partial);
                poses.popPose();continue;
            }
            if(CrystallineBloomGeometry.handles(packet.form())) {
                // The Bloom's spend authors its own cracks, eruption, hold and fall on each body.
                float opacity=cue.life.retiring()?cue.life.retiredOpacity()*cue.life.residue(time):1;
                var spent=packet.entityId()>=0?world.getEntity(packet.entityId()):null;
                if(spent!=null && spent.isInvisible()) {poses.popPose();continue;}
                CrystallineBloomGeometry.draw(packet,poses,FLOWS.vertices(LuxUmbraBatch.Material.CRUOR),FLOWS.vertices(LuxUmbraBatch.Material.RIME),
                        buffers.getBuffer(ThermalRenderTypes.CORE),camera.subtract(from),right,up,time,age,opacity,cue.life.born,
                        spent==null?1.8:spent.getBbHeight(),spent==null?.6:spent.getBbWidth());
                poses.popPose();continue;
            }
            if(CruorJavelinGeometry.handles(packet.form())) {
                // The javelin authors its own forming, flight, impact and shatter; clots use the solid cruor core.
                float opacity=cue.life.retiring()?cue.life.retiredOpacity()*cue.life.residue(time):1;
                CruorJavelinGeometry.draw(packet,poses,buffers.getBuffer(ThermalRenderTypes.CORE),FLOWS.vertices(LuxUmbraBatch.Material.CRUOR),
                        camera.subtract(from),right,up,time,age,opacity);
                poses.popPose();continue;
            }
            if(VelorumRimeGeometry.handles(packet.form())) {
                VelorumRimeGeometry.draw(packet, poses, FLOWS.vertices(LuxUmbraBatch.Material.RIME),
                        FLOWS.vertices(LuxUmbraBatch.Material.UMBRA), camera.subtract(from), right, up, time, age, 1);
                poses.popPose();continue;
            }
            if(PutricielOfferingGeometry.handles(packet.form())) {
                PutricielOfferingGeometry.draw(packet, poses, FLOWS.vertices(LuxUmbraBatch.Material.PUTRICIEL_ROT),
                        FLOWS.vertices(LuxUmbraBatch.Material.FLAME), camera.subtract(from), right, up, time, age, 1);
                poses.popPose();continue;
            }
            if(HemorathReliquaryGeometry.handles(packet.form())) {
                HemorathReliquaryGeometry.draw(packet, poses,
                        solids ? buffers.getBuffer(HemorathRenderTypes.IRON) : FerricDuctilisGeometry.DISCARD,
                        FLOWS.vertices(LuxUmbraBatch.Material.ANIMUS), FLOWS.vertices(LuxUmbraBatch.Material.ANIMUS), solids,
                        camera.subtract(from), right, up, time, age, 1);
                poses.popPose();continue;
            }
            if(SeraphaeRadianceGeometry.handles(packet.form())) {
                SeraphaeRadianceGeometry.draw(packet, poses, FLOWS.vertices(LuxUmbraBatch.Material.LUX),
                        FLOWS.vertices(LuxUmbraBatch.Material.DUCTILIS), camera.subtract(from), right, up, time, age, 1);
                poses.popPose();continue;
            }
            if(RadiantWakeGeometry.handles(packet.form())) {
                // Wings unfurl on their own clock and stay while the channel refreshes the cue.
                float opacity=cue.life.retiring()?cue.life.retiredOpacity()*cue.life.residue(time):1;
                var source=packet.entityId()>=0?world.getEntity(packet.entityId()):null;
                if(source!=null && source.isInvisible()) {poses.popPose();continue;}
                boolean firstPerson=source==mc.player && mc.options.getCameraType().isFirstPerson();
                RadiantWakeGeometry.draw(packet,poses,FLOWS.vertices(LuxUmbraBatch.Material.LUX),camera.subtract(from),right,up,
                        time,age,opacity,new RadiantWakeGeometry.Frame(cue.bodyYaw,cue.bodyScale,cue.crouching,firstPerson));
                poses.popPose();continue;
            }
            if(FruitingContagionGeometry.handles(packet.form())) {
                // Fruiting and spreading author their own growth, burst and wither.
                float opacity=cue.life.retiring()?cue.life.retiredOpacity()*cue.life.residue(time):1;
                FruitingContagionGeometry.draw(packet,poses,FLOWS.vertices(LuxUmbraBatch.Material.MORTEM),camera.subtract(from),right,up,time,age,opacity);
                poses.popPose();continue;
            }
            if(ShadeStepGeometry.handles(packet.form())) {
                // The shade step authors its own sink, run, rise and fray (blood moveset, stage 3, Tenebris's movement).
                float opacity=cue.life.retiring()?cue.life.retiredOpacity()*cue.life.residue(time):1;
                ShadeStepGeometry.draw(packet,poses,FLOWS.vertices(LuxUmbraBatch.Material.UMBRA),camera.subtract(from),right,up,
                        time,age,opacity,cue.life.born);
                poses.popPose();continue;
            }
            if(UmbralRendGeometry.handles(packet.form())) {
                // The rend authors its own gather, tear and fray, like the riposte swing.
                float opacity=cue.life.retiring()?cue.life.retiredOpacity()*cue.life.residue(time):1;
                UmbralRendGeometry.draw(packet,poses,FLOWS.vertices(LuxUmbraBatch.Material.UMBRA),camera.subtract(from),right,up,time,age,opacity);
                poses.popPose();continue;
            }
            if(BloodRecoilGeometry.handles(packet.form())) {
                // A pool drawing back from its spiller lies flat on its own surface (ground blood, stage 2).
                float opacity=cue.life.retiring()?cue.life.retiredOpacity()*cue.life.residue(time):1;
                BloodRecoilGeometry.draw(packet,poses,FLOWS.vertices(LuxUmbraBatch.Material.ANIMUS),age,opacity);
                poses.popPose();continue;
            }
            if(WokenFlameGeometry.handles(packet.form())) {
                // A Flammeus pool catching, or a body burning where it stands in one (ground blood, stage 2).
                float opacity=cue.life.retiring()?cue.life.retiredOpacity()*cue.life.residue(time):1;
                WokenFlameGeometry.draw(packet,poses,FLOWS.vertices(LuxUmbraBatch.Material.FLAME),camera.subtract(from),right,up,time,age,opacity);
                poses.popPose();continue;
            }
            if(FlameSpurtGeometry.handles(packet.form())) {
                // One jet of a Flammeus pool's spurt authors its own shot, hold and fray.
                float opacity=cue.life.retiring()?cue.life.retiredOpacity()*cue.life.residue(time):1;
                FlameSpurtGeometry.draw(packet,poses,FLOWS.vertices(LuxUmbraBatch.Material.FLAME),FLOWS.vertices(LuxUmbraBatch.Material.ANIMUS),
                        camera.subtract(from),right,up,time,age,opacity);
                poses.popPose();continue;
            }
            if(NapalmGeometry.handles(packet.form())) {
                // A Flammeus pool's burst, its orbs in flight and the napalm they leave; orbs and napalm ride their bodies.
                float opacity=cue.life.retiring()?cue.life.retiredOpacity()*cue.life.residue(time):1;
                var body=packet.entityId()>=0?world.getEntity(packet.entityId()):null;
                if(body!=null && (body.isInvisible() || body==mc.getCameraEntity() && mc.options.getCameraType().isFirstPerson())) {poses.popPose();continue;}
                NapalmGeometry.draw(packet,poses,FLOWS,camera.subtract(from),right,up,from,time,age,opacity,body);
                poses.popPose();continue;
            }
            if(WokenPulseGeometry.handles(packet.form())) {
                // An Animus pool's first beat, or a body pressed where it stands in one (ground blood, stage 3).
                float opacity=cue.life.retiring()?cue.life.retiredOpacity()*cue.life.residue(time):1;
                WokenPulseGeometry.draw(packet,poses,FLOWS.vertices(LuxUmbraBatch.Material.ANIMUS),camera.subtract(from),right,up,time,age,opacity);
                poses.popPose();continue;
            }
            if(LodestoneBedGeometry.handles(packet.form()) || FilingSnapGeometry.handles(packet.form())
                    || ClosingPlatesGeometry.handles(packet.form())) {
                // A Ferric pool's filings, snap, clash, plates and crush (ground blood, stage 3). Iron in the solid pass,
                // blood and light in the flow pass; the snap and the plates ride their bodies.
                float opacity=cue.life.retiring()?cue.life.retiredOpacity()*cue.life.residue(time):1;
                VertexConsumer ferricIron=solids?buffers.getBuffer(FerricDuctilisRenderTypes.IRON):FerricDuctilisGeometry.DISCARD;
                VertexConsumer ferricFlow=solids?FerricDuctilisGeometry.DISCARD:FLOWS.vertices(LuxUmbraBatch.Material.DUCTILIS);
                var body=packet.entityId()>=0?world.getEntity(packet.entityId()):null;
                if(body!=null && body.isInvisible()) {poses.popPose();continue;}
                Vec3 eye=camera.subtract(from);
                if(LodestoneBedGeometry.handles(packet.form()))
                    LodestoneBedGeometry.draw(packet,poses,ferricIron,ferricFlow,eye,right,up,time,age,opacity);
                else if(FilingSnapGeometry.handles(packet.form()))
                    FilingSnapGeometry.draw(packet,poses,ferricIron,ferricFlow,eye,right,up,from,time,age,opacity,body);
                else
                    ClosingPlatesGeometry.draw(packet,poses,ferricIron,ferricFlow,eye,right,up,time,age,opacity,body);
                poses.popPose();continue;
            }
            if(RotBedGeometry.handles(packet.form())) {
                // A Mortem pool going to rot, or a body touched where it stands in one (ground blood, stage 3).
                float opacity=cue.life.retiring()?cue.life.retiredOpacity()*cue.life.residue(time):1;
                RotBedGeometry.draw(packet,poses,FLOWS.vertices(LuxUmbraBatch.Material.MORTEM),camera.subtract(from),right,up,time,age,opacity);
                poses.popPose();continue;
            }
            if(GlazeGeometry.handles(packet.form()) || FrostFrontGeometry.handles(packet.form())) {
                // A Congeatio pool skinning over, or its frost front running out over the surface (ground blood, stage 3).
                float opacity=cue.life.retiring()?cue.life.retiredOpacity()*cue.life.residue(time):1;
                VertexConsumer cruor=FLOWS.vertices(LuxUmbraBatch.Material.CRUOR), rimeFlow=FLOWS.vertices(LuxUmbraBatch.Material.RIME);
                if(GlazeGeometry.handles(packet.form()))
                    GlazeGeometry.draw(packet,poses,cruor,rimeFlow,camera.subtract(from),right,up,time,age,opacity);
                else
                    FrostFrontGeometry.draw(packet,poses,cruor,rimeFlow,camera.subtract(from),right,up,time,age,opacity);
                poses.popPose();continue;
            }
            if(LiveNetGeometry.handles(packet.form()) || NerveArcGeometry.handles(packet.form()) || WokenImpulseGeometry.handles(packet.form())) {
                // A Ductilis pool going live and its shocks, the arc's nerve and the impulse leaping body to body (ground
                // blood, stage 3); the bolts over them are DuctilisLightningEffects' own.
                float opacity=cue.life.retiring()?cue.life.retiredOpacity()*cue.life.residue(time):1;
                VertexConsumer nerve=FLOWS.vertices(LuxUmbraBatch.Material.DUCTILIS);
                if(LiveNetGeometry.handles(packet.form()))
                    LiveNetGeometry.draw(packet,poses,nerve,camera.subtract(from),right,up,time,age,opacity);
                else if(NerveArcGeometry.handles(packet.form()))
                    NerveArcGeometry.draw(packet,poses,nerve,camera.subtract(from),right,up,time,age,opacity);
                else
                    WokenImpulseGeometry.draw(packet,poses,nerve,camera.subtract(from),right,up,time,age,opacity);
                poses.popPose();continue;
            }
            if(LensPoolGeometry.handles(packet.form()) || PrismSweepGeometry.handles(packet.form()) || FacetedEyeGeometry.handles(packet.form())) {
                // A Lux pool turning to light and the bodies it lights, the prism sweep and its rays, the faceted eye and its
                // answers (ground blood, stage 3). The eye is keyed by where it stands, so a zero life closes it.
                float opacity=cue.life.retiring()?cue.life.retiredOpacity()*cue.life.residue(time):1;
                VertexConsumer light=FLOWS.vertices(LuxUmbraBatch.Material.LUX);
                if(LensPoolGeometry.handles(packet.form()))
                    LensPoolGeometry.draw(packet,poses,light,camera.subtract(from),right,up,time,age,opacity);
                else if(PrismSweepGeometry.handles(packet.form()))
                    PrismSweepGeometry.draw(packet,poses,light,camera.subtract(from),right,up,time,age,opacity);
                else
                    FacetedEyeGeometry.draw(packet,poses,light,camera.subtract(from),right,up,time,age,opacity);
                poses.popPose();continue;
            }
            if(ShadePoolGeometry.handles(packet.form()) || ShadeFieldGeometry.handles(packet.form()) || EyeShadowGeometry.handles(packet.form())) {
                // A Tenebris pool going to shade and the bodies it Obscures, the dark field and the bodies it holds blind, and a
                // shadow on a body's eyes (ground blood, stage 3). The field is keyed by where it stands, so a zero life sinks
                // it; the blindfold and the shadow ride their bodies.
                float opacity=cue.life.retiring()?cue.life.retiredOpacity()*cue.life.residue(time):1;
                VertexConsumer ink=FLOWS.vertices(LuxUmbraBatch.Material.UMBRA);
                var body=packet.entityId()>=0?world.getEntity(packet.entityId()):null;
                if(body!=null && (body.isInvisible() || body==mc.getCameraEntity() && mc.options.getCameraType().isFirstPerson())) {poses.popPose();continue;}
                if(ShadePoolGeometry.handles(packet.form()))
                    ShadePoolGeometry.draw(packet,poses,ink,camera.subtract(from),right,up,time,age,opacity);
                else if(ShadeFieldGeometry.handles(packet.form()))
                    ShadeFieldGeometry.draw(packet,poses,ink,camera.subtract(from),right,up,from,time,age,opacity,body);
                else
                    EyeShadowGeometry.draw(packet,poses,ink,camera.subtract(from),right,up,from,time,age,opacity,body);
                poses.popPose();continue;
            }
            if(FrostClimbGeometry.handles(packet.form())) {
                // Frost climbing a body from a Congeatio pool rides the body (ground blood, stage 3).
                float opacity=cue.life.retiring()?cue.life.retiredOpacity()*cue.life.residue(time):1;
                var body=packet.entityId()>=0?world.getEntity(packet.entityId()):null;
                if(body==null || body.isInvisible() || body==mc.getCameraEntity() && mc.options.getCameraType().isFirstPerson()) {poses.popPose();continue;}
                FrostClimbGeometry.draw(packet,poses,FLOWS.vertices(LuxUmbraBatch.Material.CRUOR),FLOWS.vertices(LuxUmbraBatch.Material.RIME),
                        camera.subtract(from),right,up,from,time,age,opacity,body);
                poses.popPose();continue;
            }
            if(MoldMantleGeometry.handles(packet.form()) || FruitingBodyGeometry.handles(packet.form())) {
                // A Mortem pool's mold and fruiting bodies ride their bodies; a reopening, a seeding and a fall are bursts.
                float opacity=cue.life.retiring()?cue.life.retiredOpacity()*cue.life.residue(time):1;
                var body=packet.entityId()>=0?world.getEntity(packet.entityId()):null;
                if(body!=null && (body.isInvisible() || body==mc.getCameraEntity() && mc.options.getCameraType().isFirstPerson())) {poses.popPose();continue;}
                if(MoldMantleGeometry.handles(packet.form()))
                    MoldMantleGeometry.draw(packet,poses,FLOWS.vertices(LuxUmbraBatch.Material.MORTEM),camera.subtract(from),right,up,from,
                            time,age,opacity,body);
                else
                    FruitingBodyGeometry.draw(packet,poses,FLOWS.vertices(LuxUmbraBatch.Material.MORTEM),camera.subtract(from),right,up,from,
                            time,age,opacity,body);
                poses.popPose();continue;
            }
            if(WokenTendonGeometry.handles(packet.form()) || CrawlingHeartGeometry.handles(packet.form())) {
                // An Animus pool's tendons and hearts ride the bodies they seize and seek; a rupture is a burst at its body.
                float opacity=cue.life.retiring()?cue.life.retiredOpacity()*cue.life.residue(time):1;
                var body=packet.entityId()>=0?world.getEntity(packet.entityId()):null;
                if(body!=null && body.isInvisible()) {poses.popPose();continue;}
                if(WokenTendonGeometry.handles(packet.form())) {
                    if(body!=null) WokenTendonGeometry.draw(packet,poses,FLOWS.vertices(LuxUmbraBatch.Material.ANIMUS),camera.subtract(from),
                            right,up,from,time,age,opacity,body);
                } else {
                    CrawlingHeartGeometry.draw(packet,poses,FLOWS.vertices(LuxUmbraBatch.Material.ANIMUS),camera.subtract(from),right,up,from,
                            time,age,opacity,body);
                }
                poses.popPose();continue;
            }
            if(CastImpactGeometry.handles(packet.form())) {
                // Impacts author their own flash, burst and fray; iron splinters go to the solid pass, the rest to the flow pass.
                float opacity=cue.life.retiring()?cue.life.retiredOpacity()*cue.life.residue(time):1;
                CastImpactGeometry.draw(packet,poses,FLOWS,
                        solids?buffers.getBuffer(FerricDuctilisRenderTypes.IRON):FerricDuctilisGeometry.DISCARD,solids,
                        camera.subtract(from),right,up,time,age,opacity);
                poses.popPose();continue;
            }
            if(BloodBindingHeaveGeometry.handles(packet.form())) {
                // The heave authors its own tear, reel, snap and drips over the bind's tendrils (blood moveset, stage 3).
                float opacity=cue.life.retiring()?cue.life.retiredOpacity()*cue.life.residue(time):1;
                var body=packet.entityId()>=0?world.getEntity(packet.entityId()):null;
                if(body==null || body.isInvisible()) {poses.popPose();continue;}
                BloodBindingHeaveGeometry.draw(packet,poses,FLOWS.vertices(LuxUmbraBatch.Material.ANIMUS),camera.subtract(from),right,up,
                        time,age,opacity,body,world.getEntity(packet.count()),from,partial);
                poses.popPose();continue;
            }
            if(SaltatoryStepGeometry.handles(packet.form())) {
                // The signal run's leg (blood moveset, stage 3): the path drawn as its caster rides it, read from the caster's
                // own rendered position (the count carries the caster's id), so a predicted run is drawn as it moves.
                float opacity=cue.life.retiring()?cue.life.retiredOpacity()*cue.life.residue(time):1;
                var rider=world.getEntity(SaltatoryStepGeometry.caster(packet));
                boolean firstPerson=rider==mc.player && mc.options.getCameraType().isFirstPerson();
                SaltatoryStepGeometry.draw(packet,poses,FLOWS.vertices(LuxUmbraBatch.Material.DUCTILIS),camera.subtract(from),right,up,
                        time,age,opacity,rider,firstPerson,partial);
                poses.popPose();continue;
            }
            if(FerricRecoilGeometry.handles(packet.form()) || IronForkGeometry.handles(packet.form())
                    || IronRetortGuardGeometry.handles(packet.form()) || LodgedNeedleMarks.handles(packet.form())) {
                // Ferric's moveset (blood moveset, stage 3) authors its own timelines: Recoil's print, a run's fork, the
                // Retort's repel at the striker, needles ripping out of a body. Iron in the solid pass, blood in the flow pass.
                float opacity=cue.life.retiring()?cue.life.retiredOpacity()*cue.life.residue(time):1;
                VertexConsumer ferricIron=solids?buffers.getBuffer(FerricDuctilisRenderTypes.IRON):FerricDuctilisGeometry.DISCARD;
                VertexConsumer ferricFlow=solids?FerricDuctilisGeometry.DISCARD:FLOWS.vertices(LuxUmbraBatch.Material.DUCTILIS);
                Vec3 eye=camera.subtract(from);
                if(FerricRecoilGeometry.handles(packet.form()))
                    FerricRecoilGeometry.draw(packet,poses,ferricIron,ferricFlow,eye,right,up,time,age,opacity);
                else if(IronForkGeometry.handles(packet.form()))
                    IronForkGeometry.draw(packet,poses,ferricIron,ferricFlow,eye,right,up,time,age,opacity);
                else if(IronRetortGuardGeometry.handles(packet.form()))
                    IronRetortGuardGeometry.burst(packet,poses,ferricIron,ferricFlow,eye,right,up,time,age,opacity);
                else {
                    var body=world.getEntity(packet.entityId());
                    LodgedNeedleMarks.spent(packet,poses,ferricIron,ferricFlow,eye,right,up,time,age,opacity,
                            body instanceof net.minecraft.world.entity.LivingEntity living?living:null,partial);
                }
                poses.popPose();continue;
            }
            if(FlareGlintGeometry.handles(packet.form()) || SpecularPaneGeometry.handles(packet.form())) {
                // Lux's moveset bursts (blood moveset, stage 3) author their own strike, hold and fray: the glint's legs
                // (the first rooted on the Staff's head as drawn), and a returned shot's two legs at the pane.
                float opacity=cue.life.retiring()?cue.life.retiredOpacity()*cue.life.residue(time):1;
                if(FlareGlintGeometry.handles(packet.form()))
                    FlareGlintGeometry.draw(packet,poses,FLOWS.vertices(LuxUmbraBatch.Material.LUX),camera.subtract(from),right,up,
                            time,age,opacity,from,world);
                else
                    SpecularPaneGeometry.ret(packet,poses,FLOWS.vertices(LuxUmbraBatch.Material.LUX),camera.subtract(from),right,up,
                            time,age,opacity);
                poses.popPose();continue;
            }
            if(HungerDrawGeometry.handles(packet.form()) || GravewalkGeometry.handles(packet.form())) {
                // Mortem's moveset bursts and the walk under the ground author their own timelines (blood moveset, stage 3).
                float opacity=cue.life.retiring()?cue.life.retiredOpacity()*cue.life.residue(time):1;
                VertexConsumer mortemRot=FLOWS.vertices(LuxUmbraBatch.Material.MORTEM);
                VertexConsumer mortemBlood=FLOWS.vertices(LuxUmbraBatch.Material.ANIMUS);
                if(GravewalkGeometry.handles(packet.form())) {
                    var walker=packet.entityId()>=0?world.getEntity(packet.entityId()):null;
                    boolean firstPerson=walker!=null && walker==mc.player && mc.options.getCameraType().isFirstPerson();
                    GravewalkGeometry.draw(packet,poses,mortemRot,mortemBlood,camera.subtract(from),right,up,time,age,opacity,walker,from,firstPerson);
                }
                else HungerDrawGeometry.burst(packet,poses,mortemRot,mortemBlood,camera.subtract(from),right,up,time,age,opacity,world,partial);
                poses.popPose();continue;
            }
            if(HematicRiposteGeometry.handles(packet.form())) {
                // The swing authors its own eruption and fray; the shared entrance fade would swallow the first ticks.
                float opacity=cue.life.retiring()?cue.life.retiredOpacity()*cue.life.residue(time):1;
                var source=packet.entityId()>=0?world.getEntity(packet.entityId()):null;
                if(source!=null && source.isInvisible()) {poses.popPose();continue;}
                boolean firstPerson=source==mc.player && mc.options.getCameraType().isFirstPerson();
                HematicRiposteGeometry.draw(packet,poses,FLOWS.vertices(LuxUmbraBatch.Material.ANIMUS),camera.subtract(from),right,up,
                        time,age,opacity,new HematicRiposteGeometry.Frame(cue.bodyYaw,cue.headYaw,cue.bodyScale,cue.crouching,firstPerson));
                poses.popPose();continue;
            }
            if(PuppetStringsGeometry.handles(packet.form())) {
                // Arrival and departure author their own timelines, like the riposte swing.
                float opacity=cue.life.retiring()?cue.life.retiredOpacity()*cue.life.residue(time):1;
                var source=packet.entityId()>=0?world.getEntity(packet.entityId()):null;
                if(source!=null && source.isInvisible()) {poses.popPose();continue;}
                PuppetStringsGeometry.draw(packet,poses,FLOWS.vertices(LuxUmbraBatch.Material.ANIMUS),camera.subtract(from),right,up,time,age,opacity);
                poses.popPose();continue;
            }
            if(VesperRecallGeometry.handles(packet.form())) {
                // Vesper's strings run to his raised Crossbar wherever the mount is now, not where it stood at the cast.
                float opacity=cue.life.retiring()?cue.life.retiredOpacity()*cue.life.residue(time):1;
                var puppet=packet.entityId()>=0?world.getEntity(packet.entityId()):null;
                var vesper=world.getEntity(packet.count());
                Vec3 crossbar=packet.to();
                if(vesper instanceof net.minecraft.world.entity.LivingEntity mount) {
                    double[] tip=com.vincenthuto.hemomancy.common.entity.boss.endgame.VesperRecallRules.crossbarOffset(
                            Mth.rotLerp(partial,mount.yBodyRotO,mount.yBodyRot));
                    crossbar=mount.getPosition(partial).add(tip[0],tip[1],tip[2]);
                }
                VesperRecallGeometry.draw(packet,poses,FLOWS.vertices(LuxUmbraBatch.Material.ANIMUS),camera.subtract(from),right,up,
                        time,age,opacity,crossbar.subtract(from),puppet==null?0.6:puppet.getBbWidth());
                poses.popPose();continue;
            }
            if(BloodShotGeometry.handles(packet.form())) {
                // The splash authors its own flash and settle, like the riposte swing.
                float opacity=cue.life.retiring()?cue.life.retiredOpacity()*cue.life.residue(time):1;
                BloodShotGeometry.splash(packet,poses,FLOWS.vertices(LuxUmbraBatch.Material.ANIMUS),camera.subtract(from),right,up,time,age,opacity);
                poses.popPose();continue;
            }
            if(ForgedNeedleGeometry.handlesCharge(packet.form())) {
                // Ferric needles forge in iron (solid pass) out of gathered blood (Ductilis flow pass).
                float opacity=cue.life.retiring()?cue.life.retiredOpacity()*cue.life.residue(time):cue.life.presence(time);
                ForgedNeedleGeometry.charge(packet,poses,solids?buffers.getBuffer(FerricDuctilisRenderTypes.IRON):FerricDuctilisGeometry.DISCARD,
                        solids?FerricDuctilisGeometry.DISCARD:FLOWS.vertices(LuxUmbraBatch.Material.DUCTILIS),camera.subtract(from),right,up,time,opacity);
                poses.popPose();continue;
            }
            if(FuneralBellGeometry.handles(packet.form())) {
                float opacity=cue.life.retiring()?cue.life.retiredOpacity()*cue.life.residue(time)
                        :packet.form()==ManipulationVisuals.Form.BELL_CHARGE?cue.life.presence(time):1;
                FuneralBellGeometry.draw(packet,poses,FLOWS.vertices(LuxUmbraBatch.Material.MORTEM),camera.subtract(from),right,up,time,age,opacity);
                poses.popPose();continue;
            }
            if(CrimsonCoronationGeometry.handles(packet.form())) {
                var source=packet.entityId()>=0?world.getEntity(packet.entityId()):null;
                if(source!=null && source.isInvisible() && !cue.life.retiring()) {poses.popPose();continue;}
                float formation=cue.life.retiring()?cue.life.retiredFormation():cue.life.formation(time);
                float opacity=cue.life.retiring()?cue.life.retiredOpacity()*cue.life.residue(time):cue.life.presence(time);
                CrimsonCoronationGeometry.draw(packet,poses,FLOWS.vertices(LuxUmbraBatch.Material.ANIMUS),camera.subtract(from),right,up,time,formation,opacity);
                poses.popPose();continue;
            }
            if(UmbralTearGeometry.handles(packet.form())) {
                float opacity=cue.life.retiring()?cue.life.retiredOpacity()*cue.life.residue(time):1;
                UmbralTearGeometry.draw(packet,poses,FLOWS.vertices(LuxUmbraBatch.Material.UMBRA),camera.subtract(from),right,up,time,age,opacity);
                poses.popPose();continue;
            }
            if(BloodAneurysmGeometry.handles(packet.form())) {
                float opacity=cue.life.retiring()?cue.life.retiredOpacity()*cue.life.residue(time)
                        :packet.form()==ManipulationVisuals.Form.ANEURYSM_CHARGE?cue.life.presence(time):1;
                BloodAneurysmGeometry.draw(packet,poses,FLOWS.vertices(LuxUmbraBatch.Material.ANIMUS),FLOWS.vertices(LuxUmbraBatch.Material.MORTEM),
                        camera.subtract(from),right,up,time,age,opacity);
                poses.popPose();continue;
            }
            if(PhoenixDebtGeometry.handles(packet.form())) {
                // The eruption authors its own unfurl and burn; the armed heart follows the shared presence fade.
                float opacity=cue.life.retiring()?cue.life.retiredOpacity()*cue.life.residue(time)
                        :packet.form()==ManipulationVisuals.Form.PHOENIX_READY?cue.life.presence(time):1;
                var source=packet.entityId()>=0?world.getEntity(packet.entityId()):null;
                if(source!=null && source.isInvisible()) {poses.popPose();continue;}
                boolean firstPerson=source==mc.player && mc.options.getCameraType().isFirstPerson();
                PhoenixDebtGeometry.draw(packet,poses,FLOWS.vertices(LuxUmbraBatch.Material.FLAME),FLOWS.vertices(LuxUmbraBatch.Material.MOLTEN),
                        camera.subtract(from),right,up,time,age,opacity,
                        new PhoenixDebtGeometry.Frame(cue.bodyYaw,cue.bodyScale,cue.crouching,firstPerson));
                poses.popPose();continue;
            }
            if(NerveCommandGeometry.handles(packet.form())) {
                // The command authors its own impulse, recoil and leash; the cue refreshes while it holds.
                float opacity=cue.life.retiring()?cue.life.retiredOpacity()*cue.life.residue(time):1;
                var source=packet.entityId()>=0?world.getEntity(packet.entityId()):null;
                if(source!=null && source.isInvisible()) {poses.popPose();continue;}
                NerveCommandGeometry.draw(packet,poses,FLOWS.vertices(LuxUmbraBatch.Material.DUCTILIS),camera.subtract(from),right,up,
                        time,age,opacity,source instanceof net.minecraft.world.entity.LivingEntity living?living:null);
                poses.popPose();continue;
            }
            if(MarionetteTetherGeometry.handles(packet.form())) {
                // The Command's puppet (blood moveset, stage 3): a puppeteer's cross-bar over the caster's hand and four strings
                // to the puppet's shoulders and knees, snapped by its orders. A menagerie leash and Vesper's borrowed threads
                // share the two forms and keep the older thread in the legacy path below.
                var body=packet.entityId()>=0?world.getEntity(packet.entityId()):null;
                var puppet=MarionetteTetherGeometry.puppet(packet,body);
                if(puppet!=null) {
                    if(!puppet.isInvisible()) {
                        float opacity=cue.life.retiring()?cue.life.retiredOpacity()*cue.life.residue(time):1;
                        var caster=world.getEntity(packet.count());
                        CasterFrame frame=packet.form()==ManipulationVisuals.Form.MARIONETTE_TETHER && caster!=null
                                ?giftChainFrame(caster,partial,from):null;
                        MarionetteTetherGeometry.draw(packet,poses,FLOWS.vertices(LuxUmbraBatch.Material.DUCTILIS),camera.subtract(from),
                                right,up,time,age,opacity,puppet,caster,frame,from,world);
                    }
                    poses.popPose();continue;
                }
            }
            if(DeadlyGazeGeometry.handles(packet.form())) {
                // The charge follows the shared presence fade; the grip and slam author their own seize and release.
                float opacity=cue.life.retiring()?cue.life.retiredOpacity()*cue.life.residue(time)
                        :packet.form()==ManipulationVisuals.Form.GAZE_CHARGE?cue.life.presence(time):1;
                var source=packet.entityId()>=0?world.getEntity(packet.entityId()):null;
                boolean firstPerson=source==mc.player && mc.options.getCameraType().isFirstPerson();
                DeadlyGazeGeometry.draw(packet,poses,FLOWS.vertices(LuxUmbraBatch.Material.DUCTILIS),FLOWS.vertices(LuxUmbraBatch.Material.UMBRA),
                        camera.subtract(from),from,right,up,time,age,opacity,
                        source instanceof net.minecraft.world.entity.LivingEntity living?living:null,firstPerson);
                poses.popPose();continue;
            }
            if(AnimusMortemGeometry.handles(packet.form())) {
                float formation=cue.life.retiring()?cue.life.retiredFormation():cue.life.formation(time);
                float opacity=cue.life.retiring()?cue.life.retiredOpacity()*cue.life.residue(time):cue.life.presence(time);
                if(!cue.surface.patches().isEmpty()) {
                    boolean chum=packet.form()==ManipulationVisuals.Form.CHUM_BLOOM;
                    double spread=packet.radius()*Math.min(1,(age+1)/(chum?20.0:12.0));
                    int seed=Math.floorMod(CueSeed.of(packet,cue.life.born),113);
                    // Chum lies thin and partly clear on the water, by the pool's strength (its count, in hundredths).
                    float patchAlpha=chum?opacity*(.1f+.16f*Math.min(1,packet.count()/100f)):opacity*.8f;
                    for(var patch:cue.surface.patches()) {
                        Vec3 local=patch.center().subtract(from);
                        if(local.x*local.x+local.z*local.z>spread*spread)continue;
                        LuxUmbraGeometry.ground(poses,FLOWS.vertices(chum?LuxUmbraBatch.Material.ANIMUS:LuxUmbraBatch.Material.MORTEM),local,
                                patch.halfWidth(),2,seed++,0xFFFFFF,patchAlpha);
                    }
                }
                AnimusMortemGeometry.draw(packet,poses,FLOWS.vertices(AnimusMortemGeometry.mortem(packet.form())
                        ?LuxUmbraBatch.Material.MORTEM:LuxUmbraBatch.Material.ANIMUS),camera.subtract(from),right,up,time,age,formation,opacity,cue.life.born);
                poses.popPose();continue;
            }
            if(ThermalGeometry.handles(packet.form())) {
                float formation=cue.life.retiring()?cue.life.retiredFormation():cue.life.formation(time);
                float opacity=cue.life.retiring()?cue.life.retiredOpacity()*cue.life.residue(time):cue.life.presence(time);
                var thermalPacket=packet.form()==ManipulationVisuals.Form.CRUOR_SURFACE?
                        new ManipulationVisualPacket(packet.form(),packet.entityId(),packet.from(),packet.to(),packet.radius(),packet.ticks(),cue.exposedFaces):packet;
                ThermalGeometry.draw(thermalPacket,poses,FLOWS,buffers.getBuffer(ThermalRenderTypes.CORE),from,camera.subtract(from),right,up,
                        time,age,formation,opacity,cue.surface,cue.fragments,partial,mc.options.particles().get()!=net.minecraft.client.ParticleStatus.MINIMAL,cue.life.born);
                poses.popPose();continue;
            }
            if (LuxUmbraGeometry.handles(packet.form())) {
                float formation = cue.life.retiring() ? cue.life.retiredFormation() : cue.life.formation(time);
                float opacity = cue.life.retiring() ? cue.life.retiredOpacity() * cue.life.residue(time) : cue.life.presence(time);
                LuxUmbraGeometry.draw(packet, poses, FLOWS.vertices(LuxUmbraGeometry.umbra(packet.form())), camera.subtract(from), right, up,
                        time, age, formation, opacity, cue.life.born);
                poses.popPose();
                continue;
            }
            VertexConsumer vertices=buffers.getBuffer(packet.form() == ManipulationVisuals.Form.ORE
                    ? HemoRenderTypes.MANIPULATION_LOCATOR : ManipulationMaterials.forForm(packet.form()).renderType());
            if(cue.life.retiring()) {
                if(packet.form()!=ManipulationVisuals.Form.ORE) {
                    float departure=1-cue.life.residue(time);
                    if(ManipulationBloodFormation.retainsDissolvingBody(packet.form()) && cue.life.retiredOpacity()>0) {
                        poses.pushPose();
                        draw(packet,poses,new CoalescingVertexConsumer(vertices,cue.life.retiredFormation(),departure,true),
                                time,age,cue.life.retiredOpacity(),cue.life.born);
                        poses.popPose();
                    }
                    ManipulationBloodFormation.draw(packet,poses,vertices,departure,true,time);
                }
            } else {
                float formation=cue.life.formation(time),departure=cue.life.departure(time);
                VertexConsumer body=packet.form()==ManipulationVisuals.Form.ORE?vertices:
                        new CoalescingVertexConsumer(vertices,formation,departure);
                poses.pushPose();
                draw(packet,poses,body,time,age,1,cue.life.born);
                poses.popPose();
                if(formation<1 && packet.form()!=ManipulationVisuals.Form.ORE)
                    ManipulationBloodFormation.draw(packet,poses,vertices,formation,false,time);
            }
            poses.popPose();
        }
        if(solids) {
            FerricDuctilisEffects.render(poses,FLOWS,buffers.getBuffer(FerricDuctilisRenderTypes.IRON),camera,right,up,time,partial,true);
            BloodProjectileEffects.renderIron(poses,buffers.getBuffer(FerricDuctilisRenderTypes.IRON),camera,time,partial);
            buffers.endBatch(FerricDuctilisRenderTypes.IRON);return;
        }
        BloodProjectileEffects.render(poses,FLOWS,camera,right,up,time,partial);
        BloodEffectParticles.render(poses,FLOWS,camera,right,up,time);
        BloodFlowEffects.render(poses,FLOWS,camera,right,up,time,partial);
        BloodBindingTendrilRenderer.collect(poses,FLOWS,camera,partial);
        IchorianSigilFormGeometry.collect(world,poses,FLOWS,camera,right,up,partial);
        StrandRenderer.collect(poses,FLOWS,camera,right,up,time,partial);
        RimeFlurryGeometry.collect(world,poses,FLOWS,buffers.getBuffer(ThermalRenderTypes.CORE),camera,right,up,time,partial);
        WorkingCraftSwallowGeometry.collect(poses,FLOWS,camera,partial);
        WorldRiteFinaleGeometry.collect(poses,FLOWS,camera,partial);
        LuxUmbraEffects.render(poses, FLOWS, camera, right, up, time, partial);
        FerricDuctilisEffects.render(poses,FLOWS,FerricDuctilisGeometry.DISCARD,camera,right,up,time,partial,false);
        BlackVeilRenderer.collect(poses, FLOWS, partial);
        ThermalParticles.render(poses,FLOWS,camera,right,up,time,partial);
        LivingTorchFlames.render(poses,FLOWS,camera,right,up,time);
        buffers.endBatch(ThermalRenderTypes.CORE);
        FLOWS.drawMaterials(material -> buffers.getBuffer(ThermalRenderTypes.material(material)));
        for(var material:LuxUmbraBatch.Material.values())buffers.endBatch(ThermalRenderTypes.material(material));
        LuxUmbraRenderTypes.finish(buffers);
        BlackVeilRenderer.boundaries(poses, partial);
        ManipulationMotes.render(poses,buffers,camera,time,mc.options.particles().get());
        for (var material : ManipulationMaterials.values()) buffers.endBatch(material.renderType());
        buffers.endBatch(HemoRenderTypes.MANIPULATION_LOCATOR);
        renderBoundaries(poses,buffers,camera,time,true);
        renderBoundaries(poses,buffers,camera,time,false);
    }

    /**
     * {@code entityId}'s live keyed cue of {@code form}, or null. A third-person pose reads it so every viewer poses a
     * move as it is drawn (blood moveset, stage 3: Cautery, the Updraft); a review still waits on it.
     */
    public static ManipulationVisualPacket liveCue(int entityId, ManipulationVisuals.Form form) {
        for (Cue cue : CUES)
            if (!cue.life.retiring() && cue.packet.entityId() == entityId && cue.packet.form() == form) return cue.packet;
        return null;
    }

    /** How long {@code entityId}'s live keyed cue of {@code form} has run at {@code time}, in ticks, or -1 with none. */
    public static float liveCueAge(int entityId, ManipulationVisuals.Form form, double time) {
        for (Cue cue : CUES)
            if (!cue.life.retiring() && cue.packet.entityId() == entityId && cue.packet.form() == form)
                return (float) Math.max(0.0D, time - cue.life.born);
        return -1.0F;
    }

    /** Whether any cue of {@code form} is live now; review stills wait on a burst with it. */
    public static boolean showing(ManipulationVisuals.Form form) {
        for (Cue cue : CUES) if (!cue.life.retiring() && cue.packet.form() == form) return true;
        return false;
    }

    /**
     * How deep {@code viewer} stands in a field of dark (core-loop round two P8), 0 to 1: the deepest of the live
     * {@code UMBRAL_FIELD} cues by {@code DarkFieldRules.depth}, eased in as the cue forms and out as it retires.
     */
    public static float umbralDepth(Vec3 viewer, double time) {
        if (world == null || viewer == null) return 0;
        float deepest = 0;
        for (Cue cue : CUES) {
            if (cue.packet.form() != ManipulationVisuals.Form.UMBRAL_FIELD) continue;
            // A dome carried by this client's own player is theirs to see through.
            var me = net.minecraft.client.Minecraft.getInstance().player;
            if (cue.packet.entityId() >= 0 && me != null && cue.packet.entityId() == me.getId()) continue;
            float presence = cue.life.retiring() ? cue.life.retiredOpacity() * cue.life.residue(time) : cue.life.presence(time);
            float depth = com.vincenthuto.hemomancy.common.world.ground.DarkFieldRules.depth(
                    viewer.distanceTo(cue.packet.entityId() >= 0 ? cue.lastFrom : cue.packet.from()), cue.packet.radius()) * presence;
            deepest = Math.max(deepest, depth);
        }
        return deepest;
    }

    /**
     * The cell-hand use mode ({@code CellHandRules.PROJECTING} or {@code ABSORBING}) {@code entityId} is channelling by
     * its live cue, or 0. Another player's selected utility is not synced here, so their Living Staff is read from this.
     */
    public static int cellHandUse(int entityId) {
        for(Cue cue:CUES)
            if(!cue.life.retiring() && cue.packet.entityId()==entityId && CellHandGeometry.handles(cue.packet.form())
                    && com.vincenthuto.hemomancy.common.manipulation.ferric.CellHandRules.using(cue.packet.count()))
                return cue.packet.count();
        return 0;
    }

    /** Casts drawn from the caster's own pose: the early-game basics, the Living Arsenal, the cell hands and the avatar. */
    static boolean bodyAnchored(ManipulationVisuals.Form form) {
        return BloodRushGeometry.handles(form) || SanguineWardGeometry.handles(form) || SanguineMendingGeometry.handles(form)
                || WeaponConjureGeometry.handles(form) || CellHandGeometry.handles(form) || AvatarManifestGeometry.handles(form)
                || CauteryGuardGeometry.anchored(form) || UpdraftLaunchGeometry.anchored(form) || FlamePaintHeldGeometry.anchored(form)
                || ParoxysmSurgeGeometry.handles(form)
                || GlacialCourseGeometry.handles(form)
                || NeedleFlickGeometry.handles(form) || IronRetortGuardGeometry.anchored(form)
                || SynapticCurrentGeometry.handles(form)
                || SpecularPaneGeometry.anchored(form) || WakeGlideGeometry.handles(form)
                || ReapingCutGeometry.handles(form) || HungerDrawGeometry.anchored(form) || DeadPledgeGeometry.handles(form)
                || VeilSlipGeometry.handles(form);
    }

    private static WeaponConjureGeometry.Held heldWeapon(net.minecraft.world.entity.player.Player player,
            net.minecraft.world.entity.HumanoidArm arm,net.minecraft.world.item.ItemStack stack,Vec3 from) {
        var held=com.vincenthuto.hemomancy.client.render.item.harbinger.HeldWeaponPose.held(player,arm,stack,from);
        return held==null?null:new WeaponConjureGeometry.Held(held.faces(),held.grip());
    }

    private static CasterFrame casterFrame(Cue cue,net.minecraft.world.entity.Entity source,float partial,Vec3 from) {
        var mc=Minecraft.getInstance();
        boolean firstPerson=source==mc.player && mc.options.getCameraType().isFirstPerson();
        Vec3 look=source==null?Vec3.ZERO:source.getViewVector(partial);
        Vec3 motion=source==null?Vec3.ZERO:new Vec3(source.getX()-source.xo,source.getY()-source.yo,source.getZ()-source.zo);
        int side=source instanceof net.minecraft.world.entity.LivingEntity living
                && living.getMainArm()==net.minecraft.world.entity.HumanoidArm.LEFT?-1:1;
        Vec3 hand=null,fingers=null;
        Vec3 staff=CellHandGeometry.handles(cue.packet.form()) && source instanceof net.minecraft.world.entity.player.Player channeller
                ?CellHandStreams.staffHead(channeller):null;
        if(staff!=null) {
            // A Living Staff channels the cell hand's utilities through its head; the streams reach where it looks.
            hand=staff.subtract(from);
        } else if(firstPerson && source instanceof net.minecraft.world.entity.player.Player player) {
            // First person follows the drawn cell hand's palm, or where vanilla holds an ordinary item.
            var arm=player.getMainArm();
            Vec3 palm=com.vincenthuto.hemomancy.client.render.item.harbinger.FirstPersonPalm.world(arm);
            if(palm!=null) { hand=palm.subtract(from); fingers=com.vincenthuto.hemomancy.client.render.item.harbinger.FirstPersonPalm.fingers(arm); }
            else hand=com.vincenthuto.hemomancy.client.render.item.harbinger.FirstPersonPalm.itemHand(arm).subtract(from);
        } else if(source instanceof net.minecraft.world.entity.player.Player player) {
            // Third person follows the posed model's real hand.
            Vec3 captured=com.vincenthuto.hemomancy.client.render.outpouring.OutpouringAnchors.capturedMainHand(player);
            if(captured!=null && captured.distanceToSqr(from)<9)hand=captured.subtract(from);
        }
        if(hand==null)hand=CasterFrame.estimateHand(firstPerson?cue.headYaw:cue.bodyYaw,cue.bodyScale,cue.crouching,firstPerson,look,side);
        return new CasterFrame(cue.bodyYaw,cue.headYaw,cue.bodyScale,cue.crouching,firstPerson,hand,look,motion,
                cue.packet.from().subtract(from),fingers);
    }

    /** A Tithe chain's frame: the caster's palm in world space, offset from the chained body's feet {@code from}. */
    /** The Saint gifts' own geometry (D-1): each authors its timeline over the flow and solid passes. */
    private static boolean canonGift(ManipulationVisuals.Form form) {
        return CrimsonTitheGeometry.handles(form) || UnclosingEyeGeometry.handles(form) || BloomOfRotGeometry.handles(form)
                || EndlessHourGeometry.handles(form);
    }

    private static CasterFrame giftChainFrame(net.minecraft.world.entity.Entity caster,float partial,Vec3 from) {
        var mc=Minecraft.getInstance();
        boolean firstPerson=caster==mc.player && mc.options.getCameraType().isFirstPerson();
        Vec3 feet=caster.getPosition(partial);
        float yaw=caster instanceof net.minecraft.world.entity.LivingEntity living?Mth.rotLerp(partial,living.yBodyRotO,living.yBodyRot):caster.getYRot();
        Vec3 palm=null;
        if(caster instanceof net.minecraft.world.entity.player.Player player) {
            var arm=player.getMainArm();
            if(firstPerson) {
                palm=com.vincenthuto.hemomancy.client.render.item.harbinger.FirstPersonPalm.world(arm);
                if(palm==null)palm=com.vincenthuto.hemomancy.client.render.item.harbinger.FirstPersonPalm.itemHand(arm);
            } else {
                Vec3 captured=com.vincenthuto.hemomancy.client.render.outpouring.OutpouringAnchors.capturedMainHand(player);
                if(captured!=null && captured.distanceToSqr(feet)<9)palm=captured;
            }
        }
        Vec3 look=caster.getViewVector(partial);
        if(palm==null)palm=feet.add(CasterFrame.estimateHand(yaw,1,caster.isCrouching(),firstPerson,look,1));
        return new CasterFrame(yaw,yaw,1,caster.isCrouching(),firstPerson,palm.subtract(from),look,Vec3.ZERO,Vec3.ZERO,null);
    }

    private static void renderBoundaries(PoseStack poses,MultiBufferSource.BufferSource buffers,
            Vec3 camera,double time,boolean glow) {
        var type=glow?com.vincenthuto.hemomancy.client.render.RenderTypeInit.RITE_BOUNDARY_GLOW:
                com.vincenthuto.hemomancy.client.render.RenderTypeInit.RITE_BOUNDARY_CORE;
        VertexConsumer vertices=buffers.getBuffer(type);
        for(Cue cue:CUES) {
            if(cue.life.retiring() || cue.lastFrom.distanceToSqr(camera)>128*128)continue;
            float age=(float)(time-cue.life.born);
            var boundary=ManipulationBoundaryStyle.forForm(cue.packet.form(),cue.packet.radius(),cue.packet.count(),age);
            if(boundary==null)continue;
            poses.pushPose();
            Vec3 at=cue.lastFrom.subtract(camera);
            poses.translate(at.x,at.y+boundary.height(),at.z);
            BloodCraftRingRenderer.drawBoundary(poses,glow?vertices:null,glow?null:vertices,
                    boundary.radius(),cue.packet.form()==ManipulationVisuals.Form.STILLNESS?8:(float)time,
                    .8F,boundary.color());
            poses.popPose();
        }
        buffers.endBatch(type);
    }

    private static void draw(ManipulationVisualPacket packet, PoseStack p, VertexConsumer v,
            double time, float age, float fade, long salt) {
        if(packet.form()!=ManipulationVisuals.Form.ORE) {
            int seed=CueSeed.of(packet,salt);
            v=new UndulatingVertexConsumer(v,new ManipulationUndulation(packet.form(),time,age,seed,
                    packet.radius(),packet.to().subtract(packet.from())));
        }
        if (ManipulationSignatureEffects.draw(packet.form(), packet.radius(), packet.count(),
                packet.to().subtract(packet.from()), p, v, time, age, fade)) return;
        double r = packet.radius();
        switch (packet.form()) {
            // Only forms no school tier claims reach this legacy path.
            case MARIONETTE_TETHER -> {
                float partial = (float)(time - Math.floor(time));
                var body = world.getEntity(packet.entityId());
                var caster = world.getEntity(packet.count());
                if (body != null && caster != null) {
                    var mc = Minecraft.getInstance();
                    boolean firstPerson = caster == mc.player && mc.options.getCameraType().isFirstPerson();
                    float yaw = Mth.rotLerp(partial, caster.yRotO, caster.getYRot()) * Mth.DEG_TO_RAD;
                    Vec3 endpoint = PuppeteerThreadEndpointRules.playerHandEndpoint(caster.getEyePosition(partial),
                            caster.getViewVector(partial), yaw,
                            caster instanceof net.minecraft.world.entity.LivingEntity living
                                    && living.getMainArm() == net.minecraft.world.entity.HumanoidArm.LEFT ? 1 : -1,
                            firstPerson).add(0, firstPerson ? -.3 : 0, 0).subtract(body.getPosition(partial));
                    Vec3 root = new Vec3(0, r * .65, 0);
                    Vec3 previous = root;
                    for (int segment = 1; segment <= 32; segment++) {
                        double t = segment / 32.0;
                        Vec3 next = VisceralGeometry.strandPoint(root, endpoint, t, .12, time * .015);
                        VisceralMesh.segment(p, v, previous, next, .016 - (t - 1.0 / 32) * .01,
                                .016 - t * .01, 0xC3324D, fade * .9F, (segment - 1) * .2, segment * .2);
                        previous = next;
                    }
                    double pulse = (time * .055) % 1;
                    VisceralMesh.drop(p, v, root.lerp(endpoint, pulse), .018, .035, 0xFF9AAB, fade, 0);
                }
            }
            case MARIONETTE_ORDER -> {
                float partial = (float)(time - Math.floor(time));
                var body = world.getEntity(packet.entityId());
                var enemy = packet.count() < 0 ? null : world.getEntity(packet.count());
                Vec3 at = enemy == null ? packet.to() : enemy.getPosition(partial).add(0, enemy.getBbHeight() + .35, 0);
                if (body != null) at = at.subtract(body.getPosition(partial));
                else at = at.subtract(packet.from());
                p.translate(at.x, at.y + .04, at.z);
                if (enemy == null) {
                    ring(p, v, .28, 0, 0xFFAB96, fade, .025);
                    tube(p, v, new Vec3(-.12, 0, 0), new Vec3(.12, 0, 0), .018, EDGE, fade);
                } else {
                    diamond(p, v, .16, .25, .04, EDGE, fade);
                }
            }
            case ORE -> {
                VisceralMesh.locatorBox(p,v,.48,0xF0C985,fade*.6F);
            }
        }
    }

    public static void sword(PoseStack p, VertexConsumer v, float alpha) {
        VisceralMesh.sword(p,v,alpha,0);
    }

    public static void projectileSword(PoseStack p, MultiBufferSource buffers, Vec3 direction, float alpha) {
        projectileSword(p,buffers,direction,alpha,8);
    }

    public static void projectileSword(PoseStack p, MultiBufferSource buffers, Vec3 direction, float alpha, float age) {
        projectileSword(p,buffers,direction,alpha,age,17);
    }

    public static void projectileSword(PoseStack p, MultiBufferSource buffers, Vec3 direction, float alpha, float age,int seed) {
        p.pushPose();
        Vec3 d=direction.lengthSqr()<1e-8?new Vec3(0,1,0):direction.normalize();
        p.mulPose(new org.joml.Quaternionf().rotationTo(0,1,0,(float)d.x,(float)d.y,(float)d.z));
        AnimusMortemRenderTypes.begin(AnimationTime.gameTime(Minecraft.getInstance().level));
        var vertices=new UndulatingVertexConsumer(formingProjectile(new BloodSurfaceVertices(buffers.getBuffer(AnimusMortemRenderTypes.ANIMUS)),age),
                new ManipulationUndulation(ManipulationVisuals.Form.CROWN,age,age,seed,1,Vec3.ZERO));
        VisceralMesh.sword(p,vertices,alpha,age);
        p.popPose();
    }

    public static VertexConsumer formingProjectile(VertexConsumer vertices,float age) {
        return new CoalescingVertexConsumer(vertices,.6F+.4F*HemoEasing.smoothstep(age/3),0);
    }

    @SubscribeEvent
    public static void projectileRemoved(net.neoforged.neoforge.event.entity.EntityLeaveLevelEvent event) {
        if(!event.getLevel().isClientSide() || Minecraft.getInstance().level!=event.getLevel())return;
        var entity=event.getEntity();
        if(!(entity instanceof com.vincenthuto.hemomancy.common.entity.projectile.BloodNeedleEntity)
                && !(entity instanceof com.vincenthuto.hemomancy.common.entity.projectile.BloodShotEntity))return;
        var reason=entity.getRemovalReason();
        if(reason!=net.minecraft.world.entity.Entity.RemovalReason.DISCARDED
                && reason!=net.minecraft.world.entity.Entity.RemovalReason.KILLED)return;
        if(entity instanceof com.vincenthuto.hemomancy.common.entity.projectile.BloodShotEntity shot) {
            BloodProjectileEffects.shotRemoved(shot);
            return;
        }
        if(entity instanceof com.vincenthuto.hemomancy.common.entity.projectile.BloodNeedleEntity needle && !needle.isCoronationSword()) {
            BloodProjectileEffects.needleRemoved(needle);
            return;
        }
        // Only residue survives removal; never retain a flying projectile or damage cue.
        var packet=new ManipulationVisualPacket(ManipulationVisuals.Form.RUPTURE,-1,entity.position(),
                entity.position(),.3F,8,1);
        var current=Minecraft.getInstance().level;
        if(world!=current)return;
        if(CUES.size()>=192)CUES.removeFirst();
        Cue residue=new Cue(packet,new ManipulationLifecycle(current.getGameTime(),8,false));
        residue.life.retire(current.getGameTime());
        CUES.add(residue);
        ManipulationMotes.emit(packet,current,true);
    }


    private static void ring(PoseStack p,VertexConsumer v,double radius,double y,int color,float alpha,double width) {
        for(int i=0;i<48;i++) {double a=i*Math.PI/24,b=(i+1)*Math.PI/24;
            double wobbleA=1+.012*Math.sin(a*5),wobbleB=1+.012*Math.sin(b*5);
            VisceralMesh.segment(p,v,new Vec3(Math.cos(a)*radius*wobbleA,y,Math.sin(a)*radius*wobbleA),
                    new Vec3(Math.cos(b)*radius*wobbleB,y,Math.sin(b)*radius*wobbleB),
                    width*(.7+.3*Math.sin(a*3)*Math.sin(a*3)),width*(.7+.3*Math.sin(b*3)*Math.sin(b*3)),
                    color,alpha,i/48.0,(i+1)/48.0);}
    }

    private static void diamond(PoseStack p,VertexConsumer v,double x,double y,double z,int color,float alpha) {
        p.pushPose();
        if(x>0)p.scale(1,1,(float)(z/x));
        VisceralMesh.drop(p,v,Vec3.ZERO,x,y,color,alpha,0);
        p.popPose();
    }

    private static void tube(PoseStack p,VertexConsumer v,Vec3 a,Vec3 b,double width,int color,float alpha) {
        VisceralMesh.tube(p,v,a,b,width,color,alpha);
    }

    private static final class Cue {
        ManipulationVisualPacket packet;
        ManipulationVisualPacket lastChargeFrame;
        final ManipulationLifecycle life;
        final ChargeVisualProgress chargeProgress;
        final ThermalSurface surface=new ThermalSurface();
        final ThermalFragments fragments=new ThermalFragments();
        Vec3 lastFrom;
        float bodyYaw;
        float headYaw;
        float bodyScale=1;
        boolean crouching;
        int exposedFaces=63;
        Cue(ManipulationVisualPacket packet,ManipulationLifecycle life) {
            this.packet=packet;this.life=life;this.lastFrom=packet.from();
            this.chargeProgress=new ChargeVisualProgress(packet.radius(),life.born);
        }
    }
}
