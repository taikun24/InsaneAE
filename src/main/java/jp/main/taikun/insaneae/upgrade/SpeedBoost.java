package jp.main.taikun.insaneae.upgrade;

import appeng.api.stacks.AEKeyType;
import appeng.api.stacks.AEKeyTypes;
import appeng.api.upgrades.IUpgradeInventory;
import appeng.api.upgrades.IUpgradeableObject;

import java.lang.reflect.Field;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import jp.main.taikun.insaneae.registries.ModUpgrades;
import jp.main.taikun.insaneae.util.SaturatingMath;

/**
 * 取り付けられている加速カードから機械の速度倍率を求めるヘルパー。Mixinから呼ばれる。
 */
public final class SpeedBoost {

    /**
     * 速度倍率を注入するMixinの優先度。既定 (1000) より高くすること。
     *
     * <p>IOポートや刻印機の速度をいじるModは他にもあり、たとえばIO Port Super Speedなど、
     * 相手が対象メソッドを {@code @Overwrite} 等で差し替えると、そのメソッドには
     * {@code @MixinMerged} が付く。Mixinはマージ済みメソッドへの注入を
     * 「自分のpriorityが相手より高い」ときしか許さない
     * {@code InjectionInfo#checkTarget}が{@code mergedPriority >= ourPriority}で
     * {@code InvalidInjectionException} を投げる)。しかもこれは注入点を数える前の
     * 準備段階の例外なので、{@code require = 0} では抑止できない。</p>
     *
     * <p>よって相手より高くしておく。既定は1000で、そのうえで各注入を{@code require = 0}に
     * してある。こうすると「相手が定数ごと消していた場合は黙って諦める。加速カードが効かない
     * だけ)」に収まり、起動時クラッシュにはならない。</p>
     */
    public static final int MIXIN_PRIORITY = 1500;

    /**
     * 超次元加速カードを倍率として見せるときの値。専用の処理を持たない機械 (主に他のアドオンの機械) が使う。
     *
     * <p>速度値から消費電力を int で計算する機械があり ({@code 10 * speedFactor} など)、
     * {@code Integer.MAX_VALUE} にすると溢れて負になり止まる。速度値 50 に掛けて 10 倍しても
     * int に収まる大きさにしてある。</p>
     */
    public static final int INSANE_MULTIPLIER = 1 << 16;

    /** 追いtickの回数の下限。刻印機は1個作るのに16 tick要るので、超次元加速カードでは設定より優先する。 */
    public static final int INSANE_MIN_BURST = 17;

    private static long insaneTransferAmount;

    private SpeedBoost() {
    }

    public static boolean isInsane(IUpgradeInventory upgrades) {
        return upgrades != null && upgrades.getInstalledUpgrades(ModUpgrades.INSANE_ACCELERATION_CARD.get()) > 0;
    }

    /**
     * 超次元加速カードを挿したIOポートが1 tickに動かす量 (操作数)。AE2は操作数に
     * {@code getAmountPerOperation()} を掛けてから long で扱うので、どの種類でも溢れない最大にする。
     */
    public static long insaneTransferAmount() {
        if (insaneTransferAmount == 0) {
            int perOperation = 1;
            for (AEKeyType type : AEKeyTypes.getAll()) {
                perOperation = Math.max(perOperation, type.getAmountPerOperation());
            }
            insaneTransferAmount = Long.MAX_VALUE / perOperation;
        }
        return insaneTransferAmount;
    }

    /**
     * 分子組立装置の速度値。超次元加速カードでは1 tickで進捗が100に届く値にする。
     * 消費電力は速度値に比例するので、1個あたりの電力は素のAE2と変わらない。
     */
    public static int assemblerBonus(int bonusValue, IUpgradeInventory upgrades) {
        if (isInsane(upgrades)) {
            return Math.max(bonusValue, 100);
        }
        return saturatingMultiply(bonusValue, multiplier(upgrades));
    }

    /** 刻印機の速度値。超次元加速カードでは1 tickで加工時間を満たす値にする。 */
    public static int inscriberSpeed(int speed, int maxProcessingTime, IUpgradeInventory upgrades) {
        if (isInsane(upgrades)) {
            return Math.max(speed, maxProcessingTime + 1);
        }
        return saturatingMultiply(speed, multiplier(upgrades));
    }

    /**
     * この機械に掛ける速度倍率。カードが無ければ1で、素のAE2の挙動になる。
     * 複数種を挿した場合は掛け算になる。
     */
    public static int multiplier(IUpgradeInventory upgrades) {
        if (upgrades == null) {
            return 1;
        }
        if (isInsane(upgrades)) {
            return INSANE_MULTIPLIER;
        }
        int total = 1;
        for (InsaneSpeedCardType type : InsaneSpeedCardType.values()) {
            int installed = upgrades.getInstalledUpgrades(type.item());
            for (int i = 0; i < installed; i++) {
                total = saturatingMultiply(total, type.multiplier());
            }
        }
        return total;
    }

    /**
     * 「{@code host} フィールドに機械本体を持つ作業スレッド」から速度倍率を求める。
     *
     * <p>ExtendedAEの {@code InscriberThread} のように、速度計算が機械本体ではなく
     * 内部スレッドのクラスにあり、しかも {@code host} フィールドの型が相手Modのクラス
     * コンパイル時に参照できない場合に使う。フィールドはクラスごとに1回だけ
     * リフレクションで探して覚えておくので、毎tick呼んでも軽い。</p>
     *
     * <p>hostが見つからない、または{@link IUpgradeableObject}でない場合は1。効かないだけ。</p>
     */
    public static int multiplierFromHost(Object owner) {
        IUpgradeInventory upgrades = upgradesFromHost(owner);
        return upgrades != null ? multiplier(upgrades) : 1;
    }

    /** {@link #multiplierFromHost} と同じ探し方で、機械のアップグレード枠を返す。見つからなければnull。 */
    public static IUpgradeInventory upgradesFromHost(Object owner) {
        Field field = HOST_FIELDS.computeIfAbsent(owner.getClass(), SpeedBoost::findHostField);
        if (field == MISSING) {
            return null;
        }
        try {
            return field.get(owner) instanceof IUpgradeableObject upgradeable ? upgradeable.getUpgrades() : null;
        } catch (IllegalAccessException e) {
            return null;
        }
    }

    /** {@code host}フィールドが無いクラスの印。ConcurrentHashMapはnullを持てないため。 */
    private static final Field MISSING;

    static {
        try {
            MISSING = SpeedBoost.class.getDeclaredField("HOST_FIELDS");
        } catch (NoSuchFieldException e) {
            throw new IllegalStateException(e);
        }
    }

    private static final Map<Class<?>, Field> HOST_FIELDS = new ConcurrentHashMap<>();

    private static Field findHostField(Class<?> type) {
        for (Class<?> c = type; c != null && c != Object.class; c = c.getSuperclass()) {
            try {
                Field field = c.getDeclaredField("host");
                field.setAccessible(true);
                return field;
            } catch (NoSuchFieldException ignored) {
                // 親クラスを見る
            } catch (RuntimeException e) {
                break;  // InaccessibleObjectExceptionなど。効かないだけに留める
            }
        }
        return MISSING;
    }

    /** intの範囲で頭打ちにする掛け算。オーバーフローで速度が負になるのを防ぐ。 */
    public static int saturatingMultiply(int value, int multiplier) {
        long result = (long) value * multiplier;
        return (int) Math.min(result, Integer.MAX_VALUE);
    }

    public static long saturatingMultiply(long value, int multiplier) {
        return SaturatingMath.multiply(value, multiplier);
    }
}
