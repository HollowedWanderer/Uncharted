package net.hollowed.uncharted.worldgen.tree;

import com.google.common.collect.Lists;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.hollowed.uncharted.index.UnchartedTrunkPlacerTypes;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Vec3i;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.LevelSimulatedReader;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.feature.TreeFeature;
import net.minecraft.world.level.levelgen.feature.configurations.TreeConfiguration;
import net.minecraft.world.level.levelgen.feature.foliageplacers.FoliagePlacer;
import net.minecraft.world.level.levelgen.feature.trunkplacers.TrunkPlacer;
import net.minecraft.world.level.levelgen.feature.trunkplacers.TrunkPlacerType;
import org.jetbrains.annotations.NotNull;

import java.util.List;
import java.util.function.BiConsumer;

public class BetterDarkOakTrunkPlacer extends TrunkPlacer {
    public static final MapCodec<BetterDarkOakTrunkPlacer> CODEC = RecordCodecBuilder.mapCodec(instance ->
            trunkPlacerParts(instance).apply(instance, BetterDarkOakTrunkPlacer::new));

    public BetterDarkOakTrunkPlacer(int baseHeight, int firstRandomHeight, int secondRandomHeight) {
        super(baseHeight, firstRandomHeight, secondRandomHeight);
    }

    @Override
    protected @NotNull TrunkPlacerType<?> type() {
        return UnchartedTrunkPlacerTypes.BETTER_DARK_OAK_TRUNK_PLACER;
    }

    @Override
    public @NotNull List<FoliagePlacer.FoliageAttachment> placeTrunk(@NotNull LevelSimulatedReader world, @NotNull BiConsumer<BlockPos, BlockState> replacer, @NotNull RandomSource random, int height, @NotNull BlockPos startPos, @NotNull TreeConfiguration config) {
        List<FoliagePlacer.FoliageAttachment> foliageNodes = Lists.newArrayList();

        // Set rooted dirt for the 2x2 base
        setToRootedDirt(replacer, startPos.below());
        setToRootedDirt(replacer, startPos.below().south());
        setToRootedDirt(replacer, startPos.below().east());
        setToRootedDirt(replacer, startPos.below().south().east());

        int lastBranchY = -1;

        // Generate the trunk and roots for the 2x2 base
        for (int i = 0; i < height; ++i) {
            BlockPos currentPos = startPos.above(i);
            placeLog(world, replacer, random, currentPos, config);
            placeLog(world, replacer, random, currentPos.east(), config);
            placeLog(world, replacer, random, currentPos.south(), config);
            placeLog(world, replacer, random, currentPos.east().south(), config);

            // Slightly randomized thickening near the top
            if (i > height * 2 / 3 && random.nextFloat() < 0.5) {
                thickenTrunkTop(world, replacer, random, currentPos, config);
            }

            // Add branches in the middle of the tree
            if (i > 3 && i < height - 2) {
                float rand = random.nextFloat();
                if (rand >= 0.1) {
                    boolean branchAdded = false;
                    for (Direction direction : Direction.Plane.HORIZONTAL) {
                        boolean branchBool = random.nextBoolean();
                        if (!branchAdded && branchBool) {
                            boolean randBool = random.nextBoolean();
                            BlockPos branchBasePos = currentPos.offset(direction.getUnitVec3i());
                            if (randBool) branchBasePos = branchBasePos.relative(direction.getClockWise());
                            switch (direction) {
                                case EAST -> branchBasePos = branchBasePos.relative(Direction.EAST);
                                case SOUTH -> branchBasePos = branchBasePos.relative(Direction.EAST).relative(Direction.SOUTH);
                                case WEST -> branchBasePos = branchBasePos.relative(Direction.SOUTH);
                            }

                            // Ensure vertical space between branches
                            if (TreeFeature.isAirOrLeaves(world, branchBasePos) && (i > lastBranchY + 2)) {
                                foliageNodes.addAll(generateBranch(world, replacer, random, branchBasePos, config, direction));
                                branchAdded = true;
                                lastBranchY = i;
                            }
                        }
                    }
                } else if (i + 1 == height) {
                    for (Direction direction : Direction.Plane.HORIZONTAL) {
                        BlockPos branchBasePos = currentPos.offset(direction.getUnitVec3i());
                        if (TreeFeature.isAirOrLeaves(world, branchBasePos)) {
                            foliageNodes.addAll(generateBranch(world, replacer, random, branchBasePos, config, direction));
                        }
                    }
                }
            }

            // Generate roots and thicken the trunk at the base
            if (i == 0) {
                thickenBaseAndGenerateRoots(world, replacer, random, startPos, config);
            }
        }

        // Add top foliage
        foliageNodes.add(new FoliagePlacer.FoliageAttachment(startPos.above(height), 6, true));
        return foliageNodes;
    }

    // Thickens the trunk top randomly and extends logs up and possibly down
    private void thickenTrunkTop(LevelSimulatedReader world, BiConsumer<BlockPos, BlockState> replacer,
                                 RandomSource random, BlockPos currentPos, TreeConfiguration config) {

        List<Vec3i> offsets = List.of(
                new Vec3i(2, 0, 2), new Vec3i(1, 0, 2), new Vec3i(0, 0, 2),
                new Vec3i(-1, 0, 2), new Vec3i(-1, 0, 1), new Vec3i(-1, 0, 0),
                new Vec3i(-1, 0, -1), new Vec3i(0, 0, -1), new Vec3i(1, 0, -1),
                new Vec3i(2, 0, -1), new Vec3i(2, 0, 0), new Vec3i(2, 0, 1)
        );

        // One block wide random thickening at top
        for (Vec3i offset : offsets) {
            if (random.nextFloat() < 0.7) {
                BlockPos pos = currentPos.offset(offset);
                placeLog(world, replacer, random, pos, config);
                placeLog(world, replacer, random, pos.above(), config);
                if (random.nextFloat() < 0.4) {
                    placeLog(world, replacer, random, pos.below(1), config);
                    if (random.nextFloat() < 0.5) {
                        placeLog(world, replacer, random, pos.below(2), config);
                    }
                }
            }
        }

        // Extra static corner thickening
        for (Direction direction : Direction.Plane.HORIZONTAL) {
            BlockPos tempCurrent = currentPos.above();
            switch (direction) {
                case NORTH -> tempCurrent = tempCurrent.relative(Direction.EAST);
                case EAST -> tempCurrent = tempCurrent.relative(Direction.EAST).relative(Direction.SOUTH);
                case SOUTH -> tempCurrent = tempCurrent.relative(Direction.SOUTH);
            }

            placeLog(world, replacer, random, tempCurrent.relative(direction, 2).relative(direction.getCounterClockWise(), 2), config);
            placeLog(world, replacer, random, tempCurrent.relative(direction, 2).relative(direction.getCounterClockWise(), 3), config);
            placeLog(world, replacer, random, tempCurrent.relative(direction, 2).relative(direction.getCounterClockWise(), 3).below(), config);
            placeLog(world, replacer, random, tempCurrent.relative(direction).relative(direction.getCounterClockWise(), 3), config);
        }
    }

    // Ensures roots are randomly generated and extend downwards, thickening the 2x2 tree base
    private void thickenBaseAndGenerateRoots(LevelSimulatedReader world, BiConsumer<BlockPos, BlockState> replacer,
                                             RandomSource random, BlockPos basePos, TreeConfiguration config) {

        BlockPos[] baseCorners = new BlockPos[] {
                basePos,
                basePos.east(),
                basePos.south(),
                basePos.south().east()
        };

        // Randomized thickening around the entire 2x2 base
        for (BlockPos corner : baseCorners) {
            for (Direction direction : Direction.Plane.HORIZONTAL) {
                if (random.nextFloat() > 0.6) {
                    placeLog(world, replacer, random, corner.offset(direction.getUnitVec3i()), config);
                    placeLog(world, replacer, random, corner.offset(direction.getUnitVec3i()).below(), config);
                    if (random.nextFloat() > 0.4) {
                        placeLog(world, replacer, random, corner.offset(direction.getUnitVec3i()).below(2), config);
                        if (random.nextFloat() > 0.5) {
                            placeLog(world, replacer, random, corner.offset(direction.getUnitVec3i()).below(3), config);
                            if (random.nextFloat() > 0.6) {
                                placeLog(world, replacer, random, corner.offset(direction.getUnitVec3i()).below(4), config);
                            }
                        }
                    }
                    if (random.nextBoolean()) {
                        placeLog(world, replacer, random, corner.offset(direction.getUnitVec3i()).above(), config);
                    }
                }
            }
        }

        // Randomized root generation with a chance to spawn
        for (BlockPos corner : baseCorners) {
            for (Direction direction : Direction.Plane.HORIZONTAL) {
                if (random.nextFloat() > 0.6) {
                    BlockPos rootPos = corner.offset(direction.getUnitVec3i());
                    generateRandomizedRoots(world, replacer, random, rootPos, config);
                }
            }
        }
    }

    // Generate the roots - except - they are random    crazy I know
    private void generateRandomizedRoots(LevelSimulatedReader world, BiConsumer<BlockPos, BlockState> replacer,
                                         RandomSource random, BlockPos rootPos, TreeConfiguration config) {
        placeLog(world, replacer, random, rootPos, config);

        for (int i = 2; i < 4; i++) {
            if (world.isStateAtPosition(rootPos.below(i), state -> state.is(Blocks.DIRT))) {
                replacer.accept(rootPos.below(i), Blocks.ROOTED_DIRT.defaultBlockState());
                if (world.isStateAtPosition(rootPos.below(i + 1), BlockBehaviour.BlockStateBase::isAir)) {
                    replacer.accept(rootPos.below(i + 1), Blocks.HANGING_ROOTS.defaultBlockState());
                }
            }
        }

        placeLog(world, replacer, random, rootPos.below(1), config);

        if (random.nextFloat() < 0.4) {
            placeLog(world, replacer, random, rootPos.below(3), config);
            if (random.nextFloat() < 0.3) {
                placeLog(world, replacer, random, rootPos.below(4), config);
            }
        }

        if (random.nextFloat() < 0.2) {
            placeLog(world, replacer, random, rootPos.above(1), config);
        }
    }


    private List<FoliagePlacer.FoliageAttachment> generateBranch(LevelSimulatedReader world, BiConsumer<BlockPos, BlockState> replacer,
                                                        RandomSource random, BlockPos trunkPos, TreeConfiguration config, Direction direction) {
        List<FoliagePlacer.FoliageAttachment> branchNodes = Lists.newArrayList();
        int branchLength = random.nextInt(3) + 2;
        BlockPos.MutableBlockPos branchPos = trunkPos.mutable();

        if (!TreeFeature.isAirOrLeaves(world, branchPos)) {
            return branchNodes;
        }

        float decayed = random.nextFloat();

        if (decayed > 0.85) {
            placeDirectionalDecayedLog(world, replacer, branchPos, direction.getAxis());
        } else {
            placeDirectionalLog(world, replacer, random, branchPos, config, direction.getAxis());
        }

        for (int i = 1; i < branchLength; i++) {
            if (i > 1 && random.nextFloat() < 0.6) {
                direction = Direction.Plane.HORIZONTAL.getRandomDirection(random);
            }
            branchPos.move(direction);

            if (!TreeFeature.isAirOrLeaves(world, branchPos)) {
                break;
            }

            if (decayed > 0.85) {
                placeDirectionalDecayedLog(world, replacer, branchPos, direction.getAxis());
            } else {
                placeDirectionalLog(world, replacer, random, branchPos, config, direction.getAxis());
            }

            if (i == branchLength - 1) {
                branchNodes.add(new FoliagePlacer.FoliageAttachment(branchPos.above(2), 0, false));
            }
        }
        return branchNodes;
    }

    private void setToRootedDirt(BiConsumer<BlockPos, BlockState> replacer, BlockPos pos) {
        replacer.accept(pos, Blocks.ROOTED_DIRT.defaultBlockState());
    }

    private void placeDirectionalLog(LevelSimulatedReader world, BiConsumer<BlockPos, BlockState> replacer, RandomSource random, BlockPos pos, TreeConfiguration config, Direction.Axis axis) {
        if (TreeFeature.isAirOrLeaves(world, pos)) {
            replacer.accept(pos, config.trunkProvider.getState(random, pos).setValue(RotatedPillarBlock.AXIS, axis));
        }
    }

    private void placeDirectionalDecayedLog(LevelSimulatedReader world, BiConsumer<BlockPos, BlockState> replacer, BlockPos pos, Direction.Axis axis) {
        if (TreeFeature.isAirOrLeaves(world, pos)) {
            replacer.accept(pos, Blocks.STRIPPED_DARK_OAK_LOG.defaultBlockState().setValue(RotatedPillarBlock.AXIS, axis));
        }
    }
}