package jp.main.taikun.insaneae.integration.aco;

import com.mojang.logging.LogUtils;
import jp.main.taikun.insaneae.crafting.IBigCraftingCapacity;
import org.slf4j.Logger;

/**
 * Registers InsaneAE's exact {@link IBigCraftingCapacity} with ACO API v5 (capacity contract) by
 * reflection only. Without ACO 3.x nothing is registered and InsaneAE keeps its own behaviour.
 * Call {@link #initialize()} once from {@code InsaneAE#commonSetup}.
 */
public final class InsaneAeV5Bootstrap {

    private static final Logger LOGGER = LogUtils.getLogger();

    private InsaneAeV5Bootstrap() {
    }

    public static void initialize() {
        if (!AcoV5Bridge.isAvailable()) {
            return;
        }
        final boolean registered = AcoV5Bridge.registerCapacityProvider(cpu ->
                cpu instanceof IBigCraftingCapacity cap ? cap.insaneae$exactStorageCapacity() : null);
        LOGGER.info("InsaneAE: ACO API v5 capacity bridge active (capacity={})", registered);
    }
}
