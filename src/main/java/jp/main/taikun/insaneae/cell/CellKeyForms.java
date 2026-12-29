package jp.main.taikun.insaneae.cell;

import appeng.api.stacks.AEKey;
import com.mojang.logging.LogUtils;
import java.math.BigInteger;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.function.Function;
import jp.main.taikun.insaneae.InsaneAE;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.event.lifecycle.InterModProcessEvent;
import org.slf4j.Logger;

/**
 * 同じ中身を表すキーの組。ほかの Mod に「何個分かを 1 個にまとめたアイテム」があるとき、
 * 超次元 ME セルの中身をどちらの形でも出し入れできるようにする。
 *
 * <p>相手の Mod がこの Mod のクラスを参照しなくて済むように、IMC で受け取る。</p>
 *
 * <pre>{@code
 * InterModComms.sendTo("insaneae", "cell_key_forms",
 *         () -> (Function<AEKey, Map<AEKey, BigInteger>>) key -> ...);
 * }</pre>
 *
 * <p>関数は、組のどのキーを渡しても組全体を返す。値は 1 個が元のキーの何個分かで、元のキー自身は 1 にする。
 * まとめられないキーには null を返す。在庫を数えるたびに種類の数だけ呼ばれるので、すぐに返すこと。</p>
 */
public final class CellKeyForms {

    public static final String IMC_METHOD = "cell_key_forms";

    private static final Logger LOGGER = LogUtils.getLogger();
    private static final List<Function<AEKey, Map<AEKey, BigInteger>>> SOURCES = new CopyOnWriteArrayList<>();

    /**
     * @param base 保存するときのキー
     * @param unit このキー 1 個が {@code base} の何個分か
     * @param all  組のすべてのキーと、1 個が {@code base} の何個分か
     */
    public record Form(AEKey base, BigInteger unit, Map<AEKey, BigInteger> all) {
    }

    private CellKeyForms() {
    }

    public static void init(IEventBus bus) {
        bus.addListener(CellKeyForms::receive);
    }

    @SuppressWarnings("unchecked")
    private static void receive(InterModProcessEvent event) {
        event.getIMCStream(IMC_METHOD::equals).forEach(message -> {
            Object source = message.messageSupplier().get();
            if (source instanceof Function<?, ?> function) {
                register((Function<AEKey, Map<AEKey, BigInteger>>) function);
                LOGGER.info("{}: cell key forms from {}", InsaneAE.MODID, message.senderModId());
            } else {
                LOGGER.error("{}: {} from {} is not a Function", InsaneAE.MODID, IMC_METHOD, message.senderModId());
            }
        });
    }

    public static void register(Function<AEKey, Map<AEKey, BigInteger>> source) {
        SOURCES.add(source);
    }

    public static boolean isEmpty() {
        return SOURCES.isEmpty();
    }

    /** 組の無いキーは、自分だけの組として返す。 */
    public static Form of(AEKey key) {
        for (Function<AEKey, Map<AEKey, BigInteger>> source : SOURCES) {
            Map<AEKey, BigInteger> all = source.apply(key);
            BigInteger unit = all != null ? all.get(key) : null;
            if (unit == null) {
                continue;
            }
            for (Map.Entry<AEKey, BigInteger> form : all.entrySet()) {
                if (form.getValue().equals(BigInteger.ONE)) {
                    return new Form(form.getKey(), unit, all);
                }
            }
        }
        return new Form(key, BigInteger.ONE, Map.of(key, BigInteger.ONE));
    }
}
