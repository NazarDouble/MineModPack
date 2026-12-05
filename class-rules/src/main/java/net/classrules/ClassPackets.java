package net.classrules;

import java.util.function.Consumer;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.PacketDistributor;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;

public final class ClassPackets {
    static Consumer<State> clientReceiver = state -> {};

    private ClassPackets() {}

    public static void register(RegisterPayloadHandlersEvent event) {
        var registrar = event.registrar("2");
        registrar.playToClient(State.TYPE, State.CODEC, (state, context) -> clientReceiver.accept(state));
        registrar.playToServer(Choose.TYPE, Choose.CODEC, (choice, context) -> {
            if (context.player() instanceof ServerPlayer player) ClassRules.choose(player, choice.mask(), choice.primary());
        });
    }

    public static void sendState(ServerPlayer player, boolean openMenu) {
        PacketDistributor.sendToPlayer(player, new State(ClassRules.choice(player), ClassRules.primary(player), openMenu));
    }

    public record State(int mask, int primary, boolean openMenu) implements CustomPacketPayload {
        static final Type<State> TYPE = new Type<>(ClassRules.id("state"));
        static final StreamCodec<RegistryFriendlyByteBuf, State> CODEC = StreamCodec.composite(
            ByteBufCodecs.VAR_INT, State::mask, ByteBufCodecs.VAR_INT, State::primary, ByteBufCodecs.BOOL, State::openMenu, State::new
        );

        @Override
        public Type<State> type() { return TYPE; }
    }

    public record Choose(int mask, int primary) implements CustomPacketPayload {
        static final Type<Choose> TYPE = new Type<>(ClassRules.id("choose"));
        static final StreamCodec<RegistryFriendlyByteBuf, Choose> CODEC = StreamCodec.composite(
            ByteBufCodecs.VAR_INT, Choose::mask, ByteBufCodecs.VAR_INT, Choose::primary, Choose::new
        );

        @Override
        public Type<Choose> type() { return TYPE; }
    }
}
