package net.hollowed.uncharted.index;

import net.hollowed.uncharted.Uncharted;
import net.hollowed.uncharted.mixin.TrunkPlacerTypeInvoker;
import net.hollowed.uncharted.worldgen.tree.BetterDarkOakTrunkPlacer;
import net.minecraft.world.level.levelgen.feature.trunkplacers.TrunkPlacerType;
import org.jetbrains.annotations.NotNull;

public class UnchartedTrunkPlacerTypes {
    public static final TrunkPlacerType<@NotNull BetterDarkOakTrunkPlacer> BETTER_DARK_OAK_TRUNK_PLACER = TrunkPlacerTypeInvoker.register("uncharted:better_dark_oak_trunk_placer", BetterDarkOakTrunkPlacer.CODEC);

    public static void register() {
        Uncharted.LOGGER.info("Registering Trunk Placers for " + Uncharted.MOD_ID);
    }
}