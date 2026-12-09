package jp.main.taikun.insaneae.integration.aco;

/**
 * ACOのクラスを名前で指すときの文字列をまとめる。
 *
 * <p>ACOは任意依存なので、こちら側は型に触らず {@code Class.forName} で引く。
 * 同じ完全修飾名があちこちに散らばると、ACO側のパッケージが動いたときに
 * 直し漏れが出る。しかも「連携が黙って外れる」だけで気付けないので、1か所に置く。</p>
 *
 * <p>ここにあるのは {@code String} 定数だけなので、ACOが入っていない環境でも
 * 安全に読み込める。定数はコンパイル時に埋め込まれるため、参照側に負担も無い。</p>
 */
public final class AcoClassNames {

    /** BigInteger連携の公開窓口。連携が生きているかの判定もここから引く。 */
    public static final String BIG_CRAFTING_ENGINE_API =
            "com.syaru.ae2craftingoptimizer.api.big.BigCraftingEngineApi";

    /** ACO 3.x の公開API v5の窓口。あればBigInteger連携はこちらを使う。 */
    public static final String ACO_V5_API = "com.syaru.ae2craftingoptimizer.unified.AcoV5";

    /** API v5の成果物台帳。{@code AcoV5.createOutputLedger()} が返す型。 */
    public static final String ACO_V5_OUTPUT_LEDGER =
            "com.syaru.ae2craftingoptimizer.v3.api.v5.AcoOutputLedger";

    /** API v5の計画の見え方。{@code AcoV5.inspectPlan(Object)} の中身の型。 */
    public static final String ACO_V5_PLAN_VIEW = "com.syaru.ae2craftingoptimizer.v3.api.v5.AcoPlanView";

    private AcoClassNames() {
    }
}
