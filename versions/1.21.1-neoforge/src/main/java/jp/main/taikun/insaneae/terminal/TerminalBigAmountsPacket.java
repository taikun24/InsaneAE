package jp.main.taikun.insaneae.terminal;

import appeng.api.stacks.AEKey;
import java.math.BigInteger;
import java.util.HashMap;
import java.util.Map;
import jp.main.taikun.insaneae.InsaneAE;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.network.PacketDistributor;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;

/** ターミナルの、longを超える量。中身は {@link TerminalBigAmounts}。 */
public record TerminalBigAmountsPacket(int containerId, Map<AEKey, BigInteger> amounts)
        implements CustomPacketPayload {

    public static final Type<TerminalBigAmountsPacket> TYPE =
            new Type<>(ResourceLocation.fromNamespaceAndPath(InsaneAE.MODID, "terminal_big_amounts"));

    private static final StreamCodec<RegistryFriendlyByteBuf, TerminalBigAmountsPacket> STREAM_CODEC =
            StreamCodec.of((buffer, packet) -> packet.write(buffer), TerminalBigAmountsPacket::read);

    public static void register(IEventBus bus) {
        bus.addListener(RegisterPayloadHandlersEvent.class, event -> event.registrar("1").optional()
                .playToClient(TYPE, STREAM_CODEC,
                        (packet, context) -> TerminalBigAmounts.accept(packet.containerId(), packet.amounts())));
    }

    public static void send(ServerPlayer player, int containerId, Map<AEKey, BigInteger> amounts) {
        PacketDistributor.sendToPlayer(player, new TerminalBigAmountsPacket(containerId, amounts));
    }

    private void write(RegistryFriendlyByteBuf buffer) {
        buffer.writeVarInt(containerId);
        buffer.writeVarInt(amounts.size());
        amounts.forEach((key, amount) -> {
            AEKey.writeKey(buffer, key);
            buffer.writeByteArray(amount.toByteArray());
        });
    }

    private static TerminalBigAmountsPacket read(RegistryFriendlyByteBuf buffer) {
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

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
