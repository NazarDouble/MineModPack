package net.classrules;

import java.util.List;
import net.minecraft.advancements.AdvancementHolder;
import net.minecraft.server.level.ServerPlayer;

/**
 * Personal quest lines of the primary classes. Each FTB Quests chapter listed here is
 * completed through hidden advancements that only the player who owns the class can earn,
 * so team progress never unlocks another class's rewards.
 */
final class ClassQuestLines {
    record Goal(long questId, String key, String item, int count, String... prerequisites) {}

    record Line(long chapterId, int classBit, String className, String folder, List<Goal> goals) {}

    static final Line MAGE = new Line(0x73B1000000000001L, ClassChoice.MAGE, "Маг", "runes_magic", List.of(
        new Goal(0x73B1000000000011L, "magic_essence", "irons_spellbooks:arcane_essence", 4),
        new Goal(0x73B1000000000012L, "magic_inscription", "irons_spellbooks:inscription_table", 1, "magic_essence"),
        new Goal(0x73B1000000000013L, "magic_book", "irons_spellbooks:copper_spell_book", 1, "magic_inscription"),
        new Goal(0x73B1000000000014L, "magic_diamond_book", "irons_spellbooks:diamond_spell_book", 1, "magic_book"),
        new Goal(0x73B1000000000015L, "magic_netherite_book", "irons_spellbooks:netherite_spell_book", 1, "magic_diamond_book"),
        new Goal(0x73B1000000000016L, "magic_cauldron", "irons_spellbooks:alchemist_cauldron", 1, "magic_essence"),
        new Goal(0x73B1000000000017L, "magic_scroll_forge", "irons_spellbooks:scroll_forge", 1, "magic_inscription"),
        new Goal(0x73B1000000000018L, "magic_anvil", "irons_spellbooks:arcane_anvil", 1, "magic_scroll_forge"),
        new Goal(0x73B1000000000019L, "magic_upgrade_orb", "irons_spellbooks:upgrade_orb", 1, "magic_anvil")
    ));

    static final Line RANGED = new Line(0x73C1000000000001L, ClassChoice.RANGED, "Дальник", "ranged_tech", List.of(
        new Goal(0x73C1000000000101L, "create_andesite", "create:andesite_alloy", 16),
        new Goal(0x73C1000000000102L, "create_water_wheel", "create:water_wheel", 1, "create_andesite"),
        new Goal(0x73C1000000000103L, "create_press", "create:mechanical_press", 1, "create_water_wheel"),
        new Goal(0x73C1000000000104L, "create_mixer", "create:mechanical_mixer", 1, "create_press"),
        new Goal(0x73C1000000000105L, "create_brass", "create:brass_ingot", 8, "create_mixer"),
        new Goal(0x73C1000000000106L, "create_precision", "create:precision_mechanism", 1, "create_brass"),
        new Goal(0x73C1000000000107L, "create_steam", "create:steam_engine", 1, "create_precision"),
        new Goal(0x73C1000000000108L, "guns_bench", "scguns:gun_bench", 1, "create_andesite"),
        new Goal(0x73C1000000000109L, "guns_flintlock", "scguns:flintlock_pistol", 1, "guns_bench"),
        new Goal(0x73C100000000010AL, "guns_parts", "scguns:gun_parts", 4, "guns_bench", "create_press"),
        new Goal(0x73C100000000010BL, "guns_ammo", "scguns:standard_copper_round", 32, "guns_parts"),
        new Goal(0x73C100000000010CL, "guns_copper", "scguns:makeshift_rifle", 1, "guns_parts"),
        new Goal(0x73C100000000010DL, "guns_iron", "scguns:defender_pistol", 1, "guns_copper"),
        new Goal(0x73C100000000010EL, "guns_heavy_parts", "scguns:heavy_gun_parts", 1, "guns_iron", "create_precision"),
        new Goal(0x73C100000000010FL, "ca_spool", "createaddition:copper_spool", 1, "create_press"),
        new Goal(0x73C1000000000110L, "ca_alternator", "createaddition:alternator", 1, "ca_spool", "create_brass"),
        new Goal(0x73C1000000000111L, "ca_motor", "createaddition:electric_motor", 1, "ca_alternator"),
        new Goal(0x73C1000000000112L, "ca_tesla", "createaddition:tesla_coil", 1, "ca_motor"),
        new Goal(0x73C1000000000113L, "cbc_cast_iron", "createbigcannons:cast_iron_ingot", 8, "create_mixer"),
        new Goal(0x73C1000000000114L, "cbc_mount", "createbigcannons:cannon_mount", 1, "cbc_cast_iron"),
        new Goal(0x73C1000000000115L, "cbc_charge", "createbigcannons:powder_charge", 4, "cbc_mount"),
        new Goal(0x73C1000000000116L, "cbc_shot", "createbigcannons:solid_shot", 4, "cbc_charge"),
        new Goal(0x73C1000000000117L, "cbc_drill", "createbigcannons:cannon_drill", 1, "cbc_mount"),
        new Goal(0x73C1000000000118L, "cbc_steel", "createbigcannons:steel_ingot", 8, "cbc_drill", "create_steam"),
        new Goal(0x73C1000000000119L, "aero_assembler", "simulated:physics_assembler", 1, "create_brass"),
        new Goal(0x73C100000000011AL, "aero_propeller", "aeronautics:propeller_bearing", 1, "aero_assembler"),
        new Goal(0x73C100000000011BL, "aero_envelope", "aeronautics:white_envelope", 8, "aero_assembler"),
        new Goal(0x73C100000000011CL, "aero_burner", "aeronautics:adjustable_burner", 1, "aero_envelope"),
        new Goal(0x73C100000000011DL, "aero_wheel", "simulated:steering_wheel", 1, "aero_propeller"),
        new Goal(0x73C100000000011EL, "aero_levitite", "aeronautics:levitite_blend_bucket", 1, "aero_wheel", "create_precision")
    ));

    static final List<Line> LINES = List.of(MAGE, RANGED);

    private ClassQuestLines() {}

    static void tick(ServerPlayer player) {
        int primary = ClassRules.primary(player);
        for (Line line : LINES) {
            if (line.classBit() == primary) tick(player, line);
        }
    }

    private static void tick(ServerPlayer player, Line line) {
        for (Goal goal : line.goals()) {
            var proof = proof(player, line, goal.key());
            if (proof == null || player.getAdvancements().getOrStartProgress(proof).isDone()) continue;
            if (!prerequisitesDone(player, line, goal)) continue;
            if (PersonalPaths.has(player, goal.item(), goal.count())) {
                player.getAdvancements().award(proof, "collected");
            }
        }
    }

    private static boolean prerequisitesDone(ServerPlayer player, Line line, Goal goal) {
        for (String prerequisite : goal.prerequisites()) {
            if (!done(player, line, prerequisite)) return false;
        }
        return true;
    }

    static Line byChapter(long chapterId) {
        for (Line line : LINES) {
            if (line.chapterId() == chapterId) return line;
        }
        return null;
    }

    static boolean finished(ServerPlayer player, Line line, long questId) {
        return line.goals().stream().anyMatch(goal -> goal.questId() == questId && done(player, line, goal.key()));
    }

    private static boolean done(ServerPlayer player, Line line, String key) {
        var proof = proof(player, line, key);
        return proof != null && player.getAdvancements().getOrStartProgress(proof).isDone();
    }

    private static AdvancementHolder proof(ServerPlayer player, Line line, String key) {
        return player.getServer().getAdvancements().get(ClassRules.id(line.folder() + "/" + key));
    }
}
