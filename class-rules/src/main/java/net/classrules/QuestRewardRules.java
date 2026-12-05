package net.classrules;

import dev.architectury.event.EventResult;
import dev.ftb.mods.ftbquests.events.ClaimRewardEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;

final class QuestRewardRules {
    private static final long AETHER_COMPASS = 0x73A4000000000029L;
    private static final ResourceLocation AETHER_DIMENSION = ResourceLocation.parse("aether:the_aether");
    private static final ResourceLocation AETHER_VISIT = ResourceLocation.parse("aether:enter_aether");

    private QuestRewardRules() {}

    static void register() {
        ClaimRewardEvent.Pre.EVENT.register((reward, player) -> {
            if (reward.getId() == AETHER_COMPASS && !visitedAether(player)) {
                player.displayClientMessage(Component.literal("Спочатку увійдіть до Aether, щоб забрати компас."), true);
                return EventResult.interruptFalse();
            }
            var line = ClassQuestLines.byChapter(reward.getQuestChapter().getId());
            if (line == null) return EventResult.pass();

            if (ClassRules.primary(player) != line.classBit()) {
                player.displayClientMessage(Component.literal(
                    "Нагороди цієї лінії доступні основному класу " + line.className() + "."), true);
                return EventResult.interruptFalse();
            }
            if (!ClassQuestLines.finished(player, line, reward.getQuest().getId())) {
                player.displayClientMessage(Component.literal("Спочатку виконайте це завдання особисто."), true);
                return EventResult.interruptFalse();
            }
            return EventResult.pass();
        });
    }

    private static boolean visitedAether(ServerPlayer player) {
        if (player.level().dimension().location().equals(AETHER_DIMENSION)) return true;
        var advancement = player.getServer().getAdvancements().get(AETHER_VISIT);
        return advancement != null && player.getAdvancements().getOrStartProgress(advancement).isDone();
    }
}
