package wardentools.block;

import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.*;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.SimpleWaterloggedBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.Property;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.level.pathfinder.PathComputationType;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;
import wardentools.client.color.ColorUtils;
import wardentools.misc.Crystal;
import wardentools.particle.options.PrismaticFireflyOptions;

public class FireflyHut extends Block implements SimpleWaterloggedBlock {
    public static final MapCodec<FireflyHut> CODEC = simpleCodec(FireflyHut::new);
    public static final BooleanProperty HANGING = BlockStateProperties.HANGING;
    public static final BooleanProperty WATERLOGGED = BlockStateProperties.WATERLOGGED;

    protected static final VoxelShape AABB = Shapes.or(
            Block.box(5.0F, 0.0F, 5.0F, 11.0F, 8.0F, 11.0F),
            Block.box(4.0F, 8.0F, 4.0F, 12.0F, 9.0F, 12.0F),
            Block.box(6.0F, 9.0F, 6.0F, 10.0F, 10.0F, 10.0F));
    protected static final VoxelShape HANGING_AABB = Shapes.or(
            Block.box(5.0F, 0.0F, 5.0F, 11.0F, 9.0F, 11.0F),
            Block.box(5.0F, 9.0F, 5.0F, 12.0F, 10.0F, 12.0F),
            Block.box(7.0F, 10.0F, 7.0F, 10.0F, 11.0F, 10.0F));

    private static final int PARTICLE_RADIUS = 3;

    public @NotNull MapCodec<FireflyHut> codec() {
        return CODEC;
    }


    public FireflyHut(Properties properties) {
        super(properties);
        this.registerDefaultState(this.stateDefinition.any()
                .setValue(HANGING, false)
                .setValue(WATERLOGGED, false)
                .setValue(Crystal.VARIANT, 0));
    }

    @Nullable
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        FluidState fluidstate = context.getLevel().getFluidState(context.getClickedPos());
        for(Direction direction : context.getNearestLookingDirections()) {
            if (direction.getAxis() == Direction.Axis.Y) {
                BlockState blockstate = this.defaultBlockState().setValue(HANGING, direction == Direction.UP);
                if (blockstate.canSurvive(context.getLevel(), context.getClickedPos())) {
                    return getRandomColoredState(context.getLevel().getRandom())
                            .setValue(WATERLOGGED, fluidstate.getType() == Fluids.WATER);
                }
            }
        }
        return null;
    }

    public static @NotNull BlockState getRandomColoredState(@NotNull RandomSource random) {
        return BlockRegistry.FIREFLY_HUT.get().defaultBlockState()
                .setValue(Crystal.VARIANT,
                        Crystal.VARIANT.getPossibleValues().stream()
                                .toList().get(random.nextInt(1, Crystal.VARIANT.getPossibleValues().size())));
    }


    protected @NotNull VoxelShape getShape(BlockState state, @NotNull BlockGetter level,
                                           @NotNull BlockPos pos, @NotNull CollisionContext context) {
        return state.getValue(HANGING) ? HANGING_AABB : AABB;
    }

    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(new Property[]{HANGING, WATERLOGGED, Crystal.VARIANT});
    }

    protected boolean canSurvive(@NotNull BlockState state, @NotNull LevelReader level, BlockPos pos) {
        Direction direction = getConnectedDirection(state).getOpposite();
        return Block.canSupportCenter(level, pos.relative(direction), direction.getOpposite());
    }

    protected static Direction getConnectedDirection(BlockState state) {
        return (Boolean)state.getValue(HANGING) ? Direction.DOWN : Direction.UP;
    }

    protected @NotNull BlockState updateShape(BlockState state, @NotNull Direction direction,
                                              @NotNull BlockState neighborState, @NotNull LevelAccessor level,
                                              @NotNull BlockPos pos, @NotNull BlockPos neighborPos) {
        if ((Boolean)state.getValue(WATERLOGGED)) {
            level.scheduleTick(pos, Fluids.WATER, Fluids.WATER.getTickDelay(level));
        }

        return getConnectedDirection(state).getOpposite() == direction && !state.canSurvive(level, pos) ?
                Blocks.AIR.defaultBlockState() :
                super.updateShape(state, direction, neighborState, level, pos, neighborPos);
    }

    protected @NotNull FluidState getFluidState(BlockState state) {
        return (Boolean)state.getValue(WATERLOGGED) ? Fluids.WATER.getSource(false) : super.getFluidState(state);
    }

    protected boolean isPathfindable(@NotNull BlockState state, @NotNull PathComputationType pathComputationType) {
        return false;
    }


    public static int getColor(@NotNull BlockState state,
                               @Nullable BlockAndTintGetter blockAndTintGetter,
                               @Nullable BlockPos blockPos, int index) {
        if (index != 1) return -1;
        if (!state.hasProperty(Crystal.VARIANT)) return -1;
        return ColorUtils.desaturate(Crystal.fromBlockProperty(state).getColor(), 0.25F);
    }

    public static int getColor(ItemStack stack, int index) {
        return ColorUtils.desaturate(Crystal.getDefault().getColor(), 0.25F);
    }

    @Override
    protected void randomTick(@NotNull BlockState state, @NotNull ServerLevel level,
                              @NotNull BlockPos pos, @NotNull RandomSource random) {
        super.randomTick(state, level, pos, random);
        level.setBlock(pos, getRandomColoredState(random)
                .setValue(HANGING, state.getValue(HANGING))
                .setValue(WATERLOGGED, state.getValue(WATERLOGGED)), Block.UPDATE_CLIENTS);
    }

    @Override
    public void animateTick(@NotNull BlockState state, @NotNull Level level,
                            @NotNull BlockPos pos, @NotNull RandomSource random) {
        super.animateTick(state, level, pos, random);
        level.addParticle(new PrismaticFireflyOptions(false,
                        Crystal.fromBlockProperty(state).getColor()),
                pos.getX() + 0.5F + (random.nextDouble() - 0.5F) * (float)PARTICLE_RADIUS * 2F,
                pos.getY() + 0.5F + random.nextDouble() * (float)PARTICLE_RADIUS / 2F,
                pos.getZ() + 0.5F + (random.nextDouble() - 0.5F) * (float)PARTICLE_RADIUS * 2F,
                0, 0, 0);
    }

}
