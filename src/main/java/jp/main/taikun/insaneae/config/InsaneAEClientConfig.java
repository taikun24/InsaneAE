package jp.main.taikun.insaneae.config;

import org.apache.commons.lang3.tuple.Pair;
//? if >=1.21 {
import net.neoforged.neoforge.common.ModConfigSpec;
//?}
//? if <1.21 {
/*import net.minecraftforge.common.ForgeConfigSpec;
*///?}

/**
 * 見た目だけの設定 ({@code config/insaneae-client.toml})。サーバーの動作は変えない。
 * 値はAE2のターミナル設定の画面からも切り替えられる。
 */
public final class InsaneAEClientConfig {

    private static final Client CLIENT;
    //? if >=1.21 {
    public static final ModConfigSpec SPEC;
    //?} else {
    /*public static final ForgeConfigSpec SPEC;
    *///?}

    static {
        //? if >=1.21 {
        Pair<Client, ModConfigSpec> pair = new ModConfigSpec.Builder().configure(Client::new);
        //?} else {
        /*Pair<Client, ForgeConfigSpec> pair = new ForgeConfigSpec.Builder().configure(Client::new);
        *///?}
        CLIENT = pair.getLeft();
        SPEC = pair.getRight();
    }

    private InsaneAEClientConfig() {
    }

    public static boolean terminalBigAmounts() {
        // 読み込み前に get() を呼ぶと例外になる
        return !SPEC.isLoaded() || CLIENT.terminalBigAmounts.get();
    }

    public static void setTerminalBigAmounts(boolean value) {
        if (!SPEC.isLoaded()) {
            return;
        }
        CLIENT.terminalBigAmounts.set(value);
        CLIENT.terminalBigAmounts.save();
    }

    private static final class Client {

        //? if >=1.21 {
        private final ModConfigSpec.BooleanValue terminalBigAmounts;

        private Client(ModConfigSpec.Builder builder) {
        //?} else {
        /*private final ForgeConfigSpec.BooleanValue terminalBigAmounts;

        private Client(ForgeConfigSpec.Builder builder) {
        *///?}
            builder.comment("ME ターミナル").push("terminal");
            terminalBigAmounts = builder
                    .comment("超次元 ME ストレージセルのように long を超える量を持つセルの中身を、",
                            "ターミナルで long の上限 (922 京) に止めずに表示する。")
                    .define("bigAmounts", true);
            builder.pop();
        }
    }
}
