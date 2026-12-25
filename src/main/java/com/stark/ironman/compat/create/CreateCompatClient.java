package com.stark.ironman.compat.create;

import com.simibubi.create.AllPartialModels;
import com.simibubi.create.CreateClient;
import com.simibubi.create.content.decoration.encasing.EncasedCTBehaviour;
import com.simibubi.create.content.fluids.pipes.EncasedPipeBlock;
import com.simibubi.create.content.fluids.pump.PumpRenderer;
import com.simibubi.create.content.kinetics.base.KineticBlockEntityRenderer;
import com.simibubi.create.content.kinetics.base.OrientedRotatingVisual;
import com.simibubi.create.content.kinetics.base.RotatingInstance;
import com.simibubi.create.content.kinetics.base.ShaftRenderer;
import com.simibubi.create.content.kinetics.base.ShaftVisual;
import com.simibubi.create.content.kinetics.base.SingleAxisRotatingVisual;
import com.simibubi.create.content.kinetics.deployer.DeployerRenderer;
import com.simibubi.create.content.kinetics.deployer.DeployerVisual;
import com.simibubi.create.content.kinetics.drill.DrillRenderer;
import com.simibubi.create.content.kinetics.mechanicalArm.ArmBlockEntity;
import com.simibubi.create.content.kinetics.mechanicalArm.ArmRenderer;
import com.simibubi.create.content.kinetics.mechanicalArm.ArmVisual;
import com.simibubi.create.content.kinetics.millstone.MillstoneRenderer;
import com.simibubi.create.content.kinetics.mixer.MechanicalMixerBlockEntity;
import com.simibubi.create.content.kinetics.mixer.MechanicalMixerRenderer;
import com.simibubi.create.content.kinetics.press.MechanicalPressRenderer;
import com.simibubi.create.content.kinetics.press.PressVisual;
import com.simibubi.create.content.kinetics.saw.SawRenderer;
import com.simibubi.create.content.kinetics.saw.SawVisual;
import com.simibubi.create.content.kinetics.simpleRelays.encased.EncasedCogCTBehaviour;
import com.simibubi.create.content.kinetics.simpleRelays.encased.EncasedCogRenderer;
import com.simibubi.create.content.kinetics.simpleRelays.encased.EncasedCogVisual;
import com.simibubi.create.content.kinetics.simpleRelays.encased.EncasedCogwheelBlock;
import com.simibubi.create.content.kinetics.simpleRelays.encased.EncasedShaftBlock;
import com.simibubi.create.foundation.block.connected.AllCTTypes;
import com.simibubi.create.foundation.block.connected.CTModel;
import com.simibubi.create.foundation.block.connected.CTSpriteShiftEntry;
import com.simibubi.create.foundation.block.connected.CTSpriteShifter;
import com.simibubi.create.foundation.render.AllInstanceTypes;
import com.stark.ironman.IronManMod;
import com.stark.ironman.compat.create.ponder.IronManPonderPlugin;
import com.stark.ironman.registry.ModBlocks;
import dev.engine_room.flywheel.api.instance.Instance;
import dev.engine_room.flywheel.api.visual.DynamicVisual;
import dev.engine_room.flywheel.api.visualization.VisualizationContext;
import dev.engine_room.flywheel.lib.instance.FlatLit;
import dev.engine_room.flywheel.lib.instance.InstanceTypes;
import dev.engine_room.flywheel.lib.instance.OrientedInstance;
import dev.engine_room.flywheel.lib.instance.TransformedInstance;
import dev.engine_room.flywheel.lib.model.Models;
import dev.engine_room.flywheel.lib.model.baked.PartialModel;
import dev.engine_room.flywheel.lib.visual.SimpleDynamicVisual;
import dev.engine_room.flywheel.lib.visualization.SimpleBlockEntityVisualizer;
import net.createmod.catnip.data.Couple;
import net.createmod.catnip.render.CachedBuffers;
import net.createmod.catnip.render.SuperByteBuffer;
import net.createmod.ponder.foundation.PonderIndex;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.event.lifecycle.FMLClientSetupEvent;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;

import java.lang.reflect.Field;
import java.util.ArrayList;
import java.util.function.Consumer;

/**
 * Client-only Create integration registering the rotating shaft renderer for {@link KineticDynamoBlock}
 * and the optional Ponder scenes plugin.
 */
public final class CreateCompatClient {
    private static final CTSpriteShiftEntry GOLD_TITANIUM_CASING_CT = CTSpriteShifter.getCT(
            AllCTTypes.OMNIDIRECTIONAL,
            IronManMod.id("block/gold_titanium_casing"),
            IronManMod.id("block/gold_titanium_casing_connected")
    );
    private static final CTSpriteShiftEntry GOLD_TITANIUM_ENCASED_COGWHEEL_SIDE_CT = CTSpriteShifter.getCT(
            AllCTTypes.VERTICAL,
            IronManMod.id("block/gold_titanium_encased_cogwheel_side"),
            IronManMod.id("block/gold_titanium_encased_cogwheel_side_connected")
    );
    private static final CTSpriteShiftEntry GOLD_TITANIUM_ENCASED_COGWHEEL_OTHERSIDE_CT = CTSpriteShifter.getCT(
            AllCTTypes.HORIZONTAL,
            IronManMod.id("block/gold_titanium_encased_cogwheel_side"),
            IronManMod.id("block/gold_titanium_encased_cogwheel_side_connected")
    );
    private static final PartialModel STARK_CRUSHING_WHEEL_PARTIAL =
            PartialModel.of(IronManMod.id("block/stark_crushing_wheel/block"));
    private static final PartialModel STARK_DRILL_HEAD_PARTIAL =
            PartialModel.of(IronManMod.id("block/stark_drill/head"));
    private static final PartialModel STARK_MILLSTONE_COG_PARTIAL =
            PartialModel.of(IronManMod.id("block/stark_millstone/inner"));
    private static final PartialModel STARK_PUMP_COG_PARTIAL =
            PartialModel.of(IronManMod.id("block/stark_pump/cog"));
    private static final PartialModel STARK_SHAFTLESS_COGWHEEL_PARTIAL =
            PartialModel.of(IronManMod.id("block/stark_mixer/cog"));
    private static final PartialModel STARK_ARM_COG =
            PartialModel.of(IronManMod.id("block/stark_mechanical_arm/cog"));
    private static final PartialModel STARK_ARM_BASE =
            PartialModel.of(IronManMod.id("block/stark_mechanical_arm/base"));
    private static final PartialModel STARK_ARM_LOWER_BODY =
            PartialModel.of(IronManMod.id("block/stark_mechanical_arm/lower_body"));
    private static final PartialModel STARK_ARM_UPPER_BODY =
            PartialModel.of(IronManMod.id("block/stark_mechanical_arm/upper_body"));
    private static final PartialModel STARK_ARM_CLAW_BASE =
            PartialModel.of(IronManMod.id("block/stark_mechanical_arm/claw_base"));
    private static final PartialModel STARK_ARM_CLAW_BASE_GOGGLES =
            PartialModel.of(IronManMod.id("block/stark_mechanical_arm/claw_base_goggles"));
    private static final PartialModel STARK_ARM_CLAW_GRIP_UPPER =
            PartialModel.of(IronManMod.id("block/stark_mechanical_arm/upper_claw_grip"));
    private static final PartialModel STARK_ARM_CLAW_GRIP_LOWER =
            PartialModel.of(IronManMod.id("block/stark_mechanical_arm/lower_claw_grip"));

    private CreateCompatClient() {
    }

    public static void register(IEventBus modEventBus) {
        modEventBus.addListener(CreateCompatClient::onRegisterRenderers);
        modEventBus.addListener(CreateCompatClient::onClientSetup);
        registerConnectedTextures();
    }

    private static void registerConnectedTextures() {
        var customModels = CreateClient.MODEL_SWAPPER.getCustomBlockModels();
        customModels.register(
                ModBlocks.GOLD_TITANIUM_CASING.getId(),
                model -> new CTModel(model, new EncasedCTBehaviour(GOLD_TITANIUM_CASING_CT))
        );
        customModels.register(
                CreateCompat.GOLD_TITANIUM_ENCASED_SHAFT.getId(),
                model -> new CTModel(model, new EncasedCTBehaviour(GOLD_TITANIUM_CASING_CT))
        );
        customModels.register(
                CreateCompat.GOLD_TITANIUM_ENCASED_COGWHEEL.getId(),
                model -> new CTModel(
                        model,
                        new EncasedCogCTBehaviour(
                                GOLD_TITANIUM_CASING_CT,
                                Couple.create(
                                        GOLD_TITANIUM_ENCASED_COGWHEEL_SIDE_CT,
                                        GOLD_TITANIUM_ENCASED_COGWHEEL_OTHERSIDE_CT
                                )
                        )
                )
        );
        customModels.register(
                CreateCompat.GOLD_TITANIUM_ENCASED_LARGE_COGWHEEL.getId(),
                model -> new CTModel(model, new EncasedCogCTBehaviour(GOLD_TITANIUM_CASING_CT))
        );
        customModels.register(
                CreateCompat.GOLD_TITANIUM_ENCASED_PIPE.getId(),
                model -> new CTModel(model, new EncasedCTBehaviour(GOLD_TITANIUM_CASING_CT))
        );
    }

    private static void registerCasingConnectivity() {
        var connectivity = CreateClient.CASING_CONNECTIVITY;
        connectivity.makeCasing(ModBlocks.GOLD_TITANIUM_CASING.get(), GOLD_TITANIUM_CASING_CT);
        connectivity.make(
                CreateCompat.GOLD_TITANIUM_ENCASED_SHAFT.get(),
                GOLD_TITANIUM_CASING_CT,
                (state, face) -> face.getAxis() != state.getValue(EncasedShaftBlock.AXIS)
        );
        connectivity.make(
                CreateCompat.GOLD_TITANIUM_ENCASED_COGWHEEL.get(),
                GOLD_TITANIUM_CASING_CT,
                (state, face) -> face.getAxis() == state.getValue(EncasedCogwheelBlock.AXIS)
                        && !state.getValue(face.getAxisDirection() == Direction.AxisDirection.POSITIVE
                                ? EncasedCogwheelBlock.TOP_SHAFT
                                : EncasedCogwheelBlock.BOTTOM_SHAFT)
        );
        connectivity.make(
                CreateCompat.GOLD_TITANIUM_ENCASED_LARGE_COGWHEEL.get(),
                GOLD_TITANIUM_CASING_CT,
                (state, face) -> face.getAxis() == state.getValue(EncasedCogwheelBlock.AXIS)
                        && !state.getValue(face.getAxisDirection() == Direction.AxisDirection.POSITIVE
                                ? EncasedCogwheelBlock.TOP_SHAFT
                                : EncasedCogwheelBlock.BOTTOM_SHAFT)
        );
        connectivity.make(
                CreateCompat.GOLD_TITANIUM_ENCASED_PIPE.get(),
                GOLD_TITANIUM_CASING_CT,
                (state, face) -> !state.getValue(EncasedPipeBlock.FACING_TO_PROPERTY_MAP.get(face))
        );
    }

    private static void onClientSetup(FMLClientSetupEvent event) {
        event.enqueueWork(() -> {
            registerCasingConnectivity();
            PonderIndex.addPlugin(new IronManPonderPlugin());
            registerVisualizers();
        });
    }

    private static void registerVisualizers() {
        SimpleBlockEntityVisualizer.builder(CreateCompat.KINETIC_DYNAMO_BE.get())
                .factory(OrientedRotatingVisual.backHorizontal(AllPartialModels.SHAFT_HALF))
                .apply();
        SimpleBlockEntityVisualizer.builder(CreateCompat.GOLD_TITANIUM_ENCASED_SHAFT_BE.get())
                .factory(ShaftVisual::new)
                .apply();
        SimpleBlockEntityVisualizer.builder(CreateCompat.GOLD_TITANIUM_ENCASED_COGWHEEL_BE.get())
                .factory(EncasedCogVisual::small)
                .apply();
        SimpleBlockEntityVisualizer.builder(CreateCompat.GOLD_TITANIUM_ENCASED_LARGE_COGWHEEL_BE.get())
                .factory(EncasedCogVisual::large)
                .apply();
        SimpleBlockEntityVisualizer.builder(CreateCompat.STARK_PRESS_BE.get())
                .factory(PressVisual::new)
                .apply();
        SimpleBlockEntityVisualizer.builder(CreateCompat.STARK_MIXER_BE.get())
                .factory(StarkMixerVisual::new)
                .apply();
        SimpleBlockEntityVisualizer.builder(CreateCompat.STARK_DEPLOYER_BE.get())
                .factory(DeployerVisual::new)
                .neverSkipVanillaRender()
                .apply();
        SimpleBlockEntityVisualizer.builder(CreateCompat.STARK_ARM_BE.get())
                .factory(StarkArmVisual::new)
                .neverSkipVanillaRender()
                .apply();
        SimpleBlockEntityVisualizer.builder(CreateCompat.STARK_SAW_BE.get())
                .factory(SawVisual::new)
                .neverSkipVanillaRender()
                .apply();
        SimpleBlockEntityVisualizer.builder(CreateCompat.STARK_DRILL_BE.get())
                .factory(OrientedRotatingVisual.of(STARK_DRILL_HEAD_PARTIAL))
                .apply();
        SimpleBlockEntityVisualizer.builder(CreateCompat.STARK_MILLSTONE_BE.get())
                .factory(SingleAxisRotatingVisual.of(STARK_MILLSTONE_COG_PARTIAL))
                .apply();
        SimpleBlockEntityVisualizer.builder(CreateCompat.STARK_PUMP_BE.get())
                .factory(SingleAxisRotatingVisual.ofZ(STARK_PUMP_COG_PARTIAL))
                .apply();
        SimpleBlockEntityVisualizer.builder(CreateCompat.STARK_CRUSHING_WHEEL_BE.get())
                .factory(SingleAxisRotatingVisual.of(STARK_CRUSHING_WHEEL_PARTIAL))
                .apply();
    }

    private static void onRegisterRenderers(EntityRenderersEvent.RegisterRenderers event) {
        event.registerBlockEntityRenderer(CreateCompat.KINETIC_DYNAMO_BE.get(), KineticDynamoRenderer::new);
        event.registerBlockEntityRenderer(CreateCompat.GOLD_TITANIUM_ENCASED_SHAFT_BE.get(), ShaftRenderer::new);
        event.registerBlockEntityRenderer(CreateCompat.GOLD_TITANIUM_ENCASED_COGWHEEL_BE.get(), EncasedCogRenderer::small);
        event.registerBlockEntityRenderer(CreateCompat.GOLD_TITANIUM_ENCASED_LARGE_COGWHEEL_BE.get(), EncasedCogRenderer::large);
        event.registerBlockEntityRenderer(CreateCompat.STARK_PRESS_BE.get(), MechanicalPressRenderer::new);
        event.registerBlockEntityRenderer(CreateCompat.STARK_MIXER_BE.get(), MechanicalMixerRenderer::new);
        event.registerBlockEntityRenderer(CreateCompat.STARK_DEPLOYER_BE.get(), DeployerRenderer::new);
        event.registerBlockEntityRenderer(CreateCompat.STARK_ARM_BE.get(), ArmRenderer::new);
        event.registerBlockEntityRenderer(CreateCompat.STARK_SAW_BE.get(), SawRenderer::new);
        event.registerBlockEntityRenderer(CreateCompat.STARK_DRILL_BE.get(), DrillRenderer::new);
        event.registerBlockEntityRenderer(CreateCompat.STARK_MILLSTONE_BE.get(), MillstoneRenderer::new);
        event.registerBlockEntityRenderer(CreateCompat.STARK_PUMP_BE.get(), PumpRenderer::new);
        event.registerBlockEntityRenderer(CreateCompat.STARK_CRUSHING_WHEEL_BE.get(), KineticBlockEntityRenderer::new);
    }

    private static class StarkArmVisual extends ArmVisual {
        private static final Field MODELS_FIELD;
        private static final Field GOGGLES_FIELD;
        private static boolean loggedSwapFailure = false;
        private Boolean lastHasGoggles = null;

        static {
            Field mf = null;
            Field gf = null;
            try {
                mf = ArmVisual.class.getDeclaredField("models");
                mf.setAccessible(true);
                gf = ArmBlockEntity.class.getDeclaredField("goggles");
                gf.setAccessible(true);
            } catch (ReflectiveOperationException e) {
                IronManMod.LOGGER.warn("StarkArmVisual could not reflect Create ArmVisual fields; using default arm geometry.", e);
            }
            MODELS_FIELD = mf;
            GOGGLES_FIELD = gf;
        }

        StarkArmVisual(VisualizationContext context, ArmBlockEntity blockEntity, float partialTick) {
            super(context, blockEntity, partialTick);
            swapModels(blockEntity);
        }

        @Override
        public void update(float partialTick) {
            super.update(partialTick);
            swapModels(blockEntity);
        }

        @SuppressWarnings("unchecked")
        private void swapModels(ArmBlockEntity be) {
            if (MODELS_FIELD == null) {
                return;
            }
            try {
                boolean hasGoggles = GOGGLES_FIELD != null && GOGGLES_FIELD.getBoolean(be);
                if (lastHasGoggles != null && lastHasGoggles == hasGoggles) {
                    return;
                }
                ArrayList<TransformedInstance> armModels = (ArrayList<TransformedInstance>) MODELS_FIELD.get(this);
                if (armModels == null || armModels.size() < 6) {
                    return;
                }
                instancerProvider()
                        .instancer(AllInstanceTypes.ROTATING, Models.partial(STARK_ARM_COG))
                        .stealInstance(rotatingModel);
                PartialModel[] replacements = {
                        STARK_ARM_BASE,
                        STARK_ARM_LOWER_BODY,
                        STARK_ARM_UPPER_BODY,
                        hasGoggles ? STARK_ARM_CLAW_BASE_GOGGLES : STARK_ARM_CLAW_BASE,
                        STARK_ARM_CLAW_GRIP_UPPER,
                        STARK_ARM_CLAW_GRIP_LOWER
                };
                for (int i = 0; i < 6; i++) {
                    instancerProvider()
                            .instancer(InstanceTypes.TRANSFORMED, Models.partial(replacements[i]))
                            .stealInstance(armModels.get(i));
                }
                lastHasGoggles = hasGoggles;
            } catch (ReflectiveOperationException e) {
                if (!loggedSwapFailure) {
                    loggedSwapFailure = true;
                    IronManMod.LOGGER.warn("StarkArmVisual failed to swap Create arm models; falling back to defaults.", e);
                }
            }
        }
    }

    private static class StarkMixerVisual extends SingleAxisRotatingVisual<MechanicalMixerBlockEntity>
            implements SimpleDynamicVisual {
        private final RotatingInstance mixerHead;
        private final OrientedInstance mixerPole;
        private final MechanicalMixerBlockEntity mixer;

        StarkMixerVisual(VisualizationContext context, MechanicalMixerBlockEntity blockEntity, float partialTick) {
            super(context, blockEntity, partialTick, Models.partial(STARK_SHAFTLESS_COGWHEEL_PARTIAL));
            this.mixer = blockEntity;
            this.mixerHead = instancerProvider()
                    .instancer(AllInstanceTypes.ROTATING, Models.partial(AllPartialModels.MECHANICAL_MIXER_HEAD))
                    .createInstance();
            this.mixerHead.setRotationAxis(Direction.Axis.Y);
            this.mixerPole = instancerProvider()
                    .instancer(InstanceTypes.ORIENTED, Models.partial(AllPartialModels.MECHANICAL_MIXER_POLE))
                    .createInstance();
            animate(partialTick);
        }

        @Override
        public void beginFrame(DynamicVisual.Context ctx) {
            animate(ctx.partialTick());
        }

        private void animate(float pt) {
            float headOffset = mixer.getRenderedHeadOffset(pt);
            mixerPole.position(getVisualPosition())
                    .translatePosition(0f, -headOffset, 0f)
                    .setChanged();
            float speed = mixer.getRenderedHeadRotationSpeed(pt);
            mixerHead.setPosition(getVisualPosition())
                    .nudge(0f, -headOffset, 0f)
                    .setRotationalSpeed(speed * 2f * 6.0f)
                    .setChanged();
        }

        @Override
        public void updateLight(float partialTick) {
            super.updateLight(partialTick);
            relight(pos.below(), mixerHead);
            relight(new FlatLit[]{mixerPole});
        }

        @Override
        protected void _delete() {
            super._delete();
            mixerHead.delete();
            mixerPole.delete();
        }

        @Override
        public void collectCrumblingInstances(Consumer<Instance> consumer) {
            super.collectCrumblingInstances(consumer);
            consumer.accept(mixerHead);
            consumer.accept(mixerPole);
        }
    }

    private static class KineticDynamoRenderer extends KineticBlockEntityRenderer<KineticDynamoBlockEntity> {
        KineticDynamoRenderer(BlockEntityRendererProvider.Context context) {
            super(context);
        }

        @Override
        protected SuperByteBuffer getRotatedModel(KineticDynamoBlockEntity be, BlockState state) {
            return CachedBuffers.partialFacing(
                    AllPartialModels.SHAFT_HALF,
                    state,
                    state.getValue(KineticDynamoBlock.FACING).getOpposite()
            );
        }
    }
}
