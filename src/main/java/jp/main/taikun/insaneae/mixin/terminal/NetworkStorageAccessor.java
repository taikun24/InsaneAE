package jp.main.taikun.insaneae.mixin.terminal;

import appeng.api.storage.MEStorage;
import appeng.me.storage.NetworkStorage;
import java.util.List;
import java.util.NavigableMap;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

/** ターミナルの量の数え直しで、ネットワークのストレージを1つずつ見るため。 */
@Mixin(value = NetworkStorage.class, remap = false)
public interface NetworkStorageAccessor {

    @Accessor("priorityInventory")
    NavigableMap<Integer, List<MEStorage>> insaneae$priorityInventory();

    /** AE2が申告の再入を止めている印。ストレージバスが自分のネットワークを指していても無限に回らない。 */
    @Accessor("mountsInUse")
    boolean insaneae$mountsInUse();

    @Accessor("mountsInUse")
    void insaneae$setMountsInUse(boolean inUse);
}
