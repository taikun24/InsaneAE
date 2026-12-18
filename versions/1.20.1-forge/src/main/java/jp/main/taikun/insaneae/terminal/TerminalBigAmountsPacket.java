package jp.main.taikun.insaneae.terminal;

import appeng.api.stacks.AEKey;
import java.math.BigInteger;
import java.util.HashMap;
import java.util.Map;
import jp.main.taikun.insaneae.InsaneAE;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.network.NetworkDirection;
import net.minecraftforge.network.NetworkRegistry;
import net.minecraftforge.network.PacketDistributor;
import net.minecraftforge.network.simple.SimpleChannel;

/** ターミナルの、longを超える量。中身は {@link TerminalBigAmounts}。 */
public record TerminalBigAmountsPacket(int containerId, Map<AEKey, BigInteger> amounts) {

    private static final String VERSION = "1";
    private static final SimpleChannel CHANNEL = NetworkRegistry.newSimpleChannel(
            ResourceLocation.fromNamespaceAndPath(InsaneAE.MODID, "terminal"), () -> VERSION,
            NetworkRegistry.acceptMissingOr(VERSION), NetworkRegistry.acceptMissingOr(VERSION));

    public static void register(IEventBus bus) {
        CHANNEL.messageBuilder(TerminalBigAmountsPacket.class, 0, NetworkDirection.PLAY_TO_CLIENT)
                .encoder(TerminalBigAmountsPacket::write)
                .decoder(TerminalBigAmountsPacket::read)
                .consumerMainThread((packet, context) ->
                        TerminalBigAmounts.accept(packet.containerId(), packet.amounts()))
                .add();
    }

    public static void send(ServerPlayer player, int containerId, Map<AEKey, BigInteger> amounts) {
        CHANNEL.send(PacketDistributor.PLAYER.with(() -> player), new TerminalBigAmountsPacket(containerId, amounts));
    }

    private void write(FriendlyByteBuf buffer) {
        buffer.writeVarInt(containerId);
        buffer.writeVarInt(amounts.size());
        amounts.forEach((key, amount) -> {
            AEKey.writeKey(buffer, key);
            buffer.writeByteArray(amount.toByteArray());
        });
    }

    private static TerminalBigAmountsPacket read(FriendlyByteBuf buffer) {
        int containerId = buffer.readVarInt();
        int size = buffer.readVarInt();
        Map<AEKey, BigInteger> amounts = new HashMap<>();
        for (int i = 0; i < size; i++) {
            AEKey key = AEKey.readKey(buffer);
            BigInteger amount = new BigInteger(buffer.readByteArray());
            // 外したModのキーは読めないので飛ばす
            if (key != null) {
                amounts.put(key, amount);
            }
        }
        return new TerminalBigAmountsPacket(containerId, amounts);
    }
}
