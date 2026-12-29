package jp.main.taikun.insaneae.mixin.cable;

import appeng.api.networking.pathing.ChannelMode;
import appeng.me.Grid;
import appeng.me.GridNode;
import appeng.parts.p2p.MEP2PTunnelPart;
import jp.main.taikun.insaneae.network.HyperCablePart;
import jp.main.taikun.insaneae.network.HyperNetwork;
import jp.main.taikun.insaneae.network.InsaneCablePart;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * 超次元ケーブルと、それにつながるME P2Pトンネルのチャンネル上限を32から引き上げる。
 *
 * <p>AE2 19.2でチャンネルの本数を決めているのは {@code GridNode#getMaxChannels()}
 * ただ1箇所で、経路計算も部分木の上限もこの値の {@code min} を取っていくだけ。
 * したがってここだけを差し替えれば、経路計算・表示・ツールチップまで全部追従する
 * どこを見て確かめたかは{@link HyperNetwork}に書いてある。</p>
 *
 * <h2>対象を狭く保つ</h2>
 * <p>{@code getMaxChannels()} は経路計算のたびに全ノードで呼ばれるので、
 * 最初の {@code instanceof} で落ちる形にしてある。グリッドを引く処理まで進むのは
 * 超次元ケーブルとME P2Pトンネルのノードだけ。</p>
 *
 * <p>条件はそれだけで、ネットワークに何が在るかは見ない。超次元ケーブルは
 * 置いた時点で常にこの本数を運ぶ。コントローラのノードはチャンネルを運ばないので、
 * コントローラの有無で本数を変える意味は無い ({@link HyperNetwork})。</p>
 */
@Mixin(value = GridNode.class, remap = false)
public abstract class GridNodeChannelMixin {

    @Shadow
    public abstract Object getOwner();

    /**
     * {@code myGrid}をそのまま返す。未接続ならnull。
     *
     * <p>{@code getGrid()} の方は破棄済みノードで {@code IllegalStateException} を投げるので、
     * 例外を投げない方を使う。</p>
     */
    @Shadow
    public abstract Grid getInternalGrid();

    @Inject(method = "getMaxChannels", at = @At("HEAD"), cancellable = true)
    private void insaneae$hyperCapacity(CallbackInfoReturnable<Integer> cir) {
        if (getOwner() instanceof InsaneCablePart) {
            // 無制限のケーブル。経路計算は上限をminで削っていくだけなので、ここをMAXにすれば全部追従する
            cir.setReturnValue(Integer.MAX_VALUE);
            return;
        }
        if (getOwner() instanceof MEP2PTunnelPart tunnel) {
            int capacity = HyperNetwork.tunnelCapacity(tunnel, (GridNode) (Object) this);
            if (capacity > 0) {
                cir.setReturnValue(capacity);
            }
            return;
        }
        if (!(getOwner() instanceof HyperCablePart)) {
            return;
        }
        Grid grid = getInternalGrid();
        if (grid == null) {
            return;
        }
        ChannelMode mode = grid.getPathingService().getChannelMode();
        if (mode == ChannelMode.INFINITE) {
            // 無制限設定ではAE2がInteger.MAX_VALUEを返すので、下げてはいけない
            return;
        }
        cir.setReturnValue(HyperNetwork.channelCapacity(mode));
    }
}
