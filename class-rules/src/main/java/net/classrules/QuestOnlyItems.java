package net.classrules;

import net.minecraft.network.chat.Component;
import net.minecraft.server.packs.PackType;
import net.minecraft.server.packs.repository.Pack;
import net.minecraft.server.packs.repository.PackSource;
import net.neoforged.neoforge.event.AddPackFindersEvent;

final class QuestOnlyItems {
    private QuestOnlyItems() {}

    static void registerPack(AddPackFindersEvent event) {
        event.addPackFinders(ClassRules.id("packs/quest_only_items"), PackType.SERVER_DATA,
            Component.literal("MineModPack: quest-only items"), PackSource.BUILT_IN, true, Pack.Position.TOP);
    }
}
