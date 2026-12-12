package jp.main.taikun.insaneae.integration.aco;

import com.mojang.logging.LogUtils;
import jp.main.taikun.insaneae.crafting.IBigCraftingCapacity;
import org.slf4j.Logger;

/**
 * InsaneAE の正確な CPU 容量 ({@link IBigCraftingCapacity}) と加工バッチを、ACO 3.x の公開API v5 へ
 * 反射だけで登録する。ACO 3.x が無ければ何も登録せず、InsaneAE は従来どおり動く。
 * {@code InsaneAE#commonSetup} から 1 回だけ呼ぶ。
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
        final boolean batch = AcoV5BatchBridge.register();
        LOGGER.info("InsaneAE: ACO API v5 bridge active (capacity={}, batch={})", registered, batch);
    }
}
