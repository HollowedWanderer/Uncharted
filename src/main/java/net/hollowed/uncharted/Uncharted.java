package net.hollowed.uncharted;

import net.fabricmc.api.ModInitializer;

import net.hollowed.uncharted.index.UnchartedTrunkPlacerTypes;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class Uncharted implements ModInitializer {
	public static final String MOD_ID = "uncharted";

	public static final Logger LOGGER = LoggerFactory.getLogger(MOD_ID);

	@Override
	public void onInitialize() {
		UnchartedTrunkPlacerTypes.register();
	}
}