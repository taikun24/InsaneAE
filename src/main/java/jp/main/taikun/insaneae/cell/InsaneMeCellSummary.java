package jp.main.taikun.insaneae.cell;

import appeng.api.stacks.AEKey;
import java.math.BigInteger;
import java.util.Map;
//? if >=1.21 {
import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
//?}

/**
 * 超次元MEセルのアイテム側に写す要約。クライアントには保存データが無いので、
 * ツールチップはこれだけを見る。総数はlongに収まらないので、保存と通信は10進の文字列で持つ。
 */
public record InsaneMeCellSummary(int types, BigInteger total) {

    //? if >=1.21 {
    private static final Codec<BigInteger> BIG_INTEGER = Codec.STRING.xmap(BigInteger::new, BigInteger::toString);

    public static final Codec<InsaneMeCellSummary> CODEC = RecordCodecBuilder.create(builder -> builder.group(
            Codec.INT.fieldOf("types").forGetter(InsaneMeCellSummary::types),
            BIG_INTEGER.fieldOf("total").forGetter(InsaneMeCellSummary::total))
            .apply(builder, InsaneMeCellSummary::new));

    public static final StreamCodec<ByteBuf, InsaneMeCellSummary> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.VAR_INT, InsaneMeCellSummary::types,
            ByteBufCodecs.STRING_UTF8.map(BigInteger::new, BigInteger::toString), InsaneMeCellSummary::total,
            InsaneMeCellSummary::new);
    //?}

    public static InsaneMeCellSummary of(Map<AEKey, BigInteger> amounts) {
        BigInteger total = BigInteger.ZERO;
        for (BigInteger amount : amounts.values()) {
            total = total.add(amount);
        }
        return new InsaneMeCellSummary(amounts.size(), total);
    }
}
