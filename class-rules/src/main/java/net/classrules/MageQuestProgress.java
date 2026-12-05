package net.classrules;

import java.util.List;
import net.minecraft.advancements.AdvancementHolder;
import net.minecraft.server.level.ServerPlayer;

final class MageQuestProgress {
    private record Goal(long questId, String key, String item, int count, String prerequisite) {}

    private static final List<Goal> GOALS = List.of(
        new Goal(0x73B1000000000011L, "magic_essence", "irons_spellbooks:arcane_essence", 4, null),
        new Goal(0x73B1000000000012L, "magic_inscription", "irons_spellbooks:inscription_table", 1, "magic_essence"),
        new Goal(0x73B1000000000013L, "magic_book", "irons_spellbooks:copper_spell_book", 1, "magic_inscription"),
        new Goal(0x73B1000000000014L, "magic_diamond_book", "irons_spellbooks:diamond_spell_book", 1, "magic_book"),
        new Goal(0x73B1000000000015L, "magic_netherite_book", "irons_spellbooks:netherite_spell_book", 1, "magic_diamond_book"),
        new Goal(0x73B1000000000016L, "magic_cauldron", "irons_spellbooks:alchemist_cauldron", 1, "magic_essence"),
        new Goal(0x73B1000000000017L, "magic_scroll_forge", "irons_spellbooks:scroll_forge", 1, "magic_inscription"),
        new Goal(0x73B1000000000018L, "magic_anvil", "irons_spellbooks:arcane_anvil", 1, "magic_scroll_forge"),
        new Goal(0x73B1000000000019L, "magic_upgrade_orb", "irons_spellbooks:upgrade_orb", 1, "magic_anvil")
    );

    private MageQuestProgress() {}

    static void tick(ServerPlayer player) {
        for (Goal goal : GOALS) {
            var proof = proof(player, goal.key());
            if (proof == null || player.getAdvancements().getOrStartProgress(proof).isDone()) continue;
            if (goal.prerequisite() != null && !done(player, goal.prerequisite())) continue;
            if (PersonalPaths.has(player, goal.item(), goal.count())) {
                player.getAdvancements().award(proof, "collected");
            }
        }
    }

    static boolean finished(ServerPlayer player, long questId) {
        return GOALS.stream().anyMatch(goal -> goal.questId() == questId && done(player, goal.key()));
    }

    private static boolean done(ServerPlayer player, String key) {
        var proof = proof(player, key);
        return proof != null && player.getAdvancements().getOrStartProgress(proof).isDone();
    }

    private static AdvancementHolder proof(ServerPlayer player, String key) {
        return player.getServer().getAdvancements().get(ClassRules.id("runes_magic/" + key));
    }
}
