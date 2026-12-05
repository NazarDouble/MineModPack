package net.classrules;

import java.util.List;
import java.util.Map;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.attachment.AttachmentType;
import net.neoforged.neoforge.event.entity.living.LivingDropsEvent;
import net.neoforged.neoforge.registries.DeferredRegister;
import net.neoforged.neoforge.registries.NeoForgeRegistries;

final class BossProgression {
    private static final int STAGE_ONE_END = 7;
    private static final int STAGE_TWO_END = 11;
    private static final DeferredRegister<AttachmentType<?>> ATTACHMENTS =
        DeferredRegister.create(NeoForgeRegistries.ATTACHMENT_TYPES, ClassRules.ID);
    private static final java.util.function.Supplier<AttachmentType<Integer>> STAGE =
        ATTACHMENTS.register("stage_one_progress", () -> AttachmentType.builder(() -> 0)
            .serialize(com.mojang.serialization.Codec.INT).copyOnDeath().build());
    private static final List<ResourceLocation> BOSSES = List.of(
        ResourceLocation.parse("legendary_monsters:ancient_guardian"),
        ResourceLocation.parse("legendary_monsters:frostbitten_golem"),
        ResourceLocation.parse("legendary_monsters:overgrown_colossus"),
        ResourceLocation.parse("legendary_monsters:posessed_paladin"),
        ResourceLocation.parse("block_factorys_bosses:sandworm"),
        ResourceLocation.parse("block_factorys_bosses:yeti"),
        ResourceLocation.parse("cataclysm:ancient_remnant"),
        ResourceLocation.parse("irons_spellbooks:dead_king"),
        ResourceLocation.parse("bosses_of_mass_destruction:void_blossom"),
        ResourceLocation.parse("legendary_monsters:cloud_golem"),
        ResourceLocation.parse("block_factorys_bosses:infernal_dragon"),
        ResourceLocation.parse("legendary_monsters:lava_eater"),
        ResourceLocation.parse("bosses_of_mass_destruction:gauntlet"),
        ResourceLocation.parse("legendary_monsters:withered_abomination"),
        ResourceLocation.parse("irons_spellbooks:fire_boss"),
        ResourceLocation.parse("cataclysm:netherite_monstrosity"),
        ResourceLocation.parse("block_factorys_bosses:underworld_knight"),
        ResourceLocation.parse("cataclysm:ignis")
    );

    private static final java.util.function.Supplier<AttachmentType<Long>> BRANCH_PROGRESS =
        ATTACHMENTS.register("branch_boss_progress", () -> AttachmentType.builder(() -> 0L)
            .serialize(com.mojang.serialization.Codec.LONG).copyOnDeath().build());

    static void register(IEventBus modBus, IEventBus gameBus) {
        ATTACHMENTS.register(modBus);
        gameBus.addListener(BossProgression::onBossDrops);
    }

    static int unlockedEarlyStage(ServerPlayer player) {
        int defeated = player.getData(STAGE);
        if (defeated >= STAGE_TWO_END) return 3;
        if (defeated >= STAGE_ONE_END) return 2;
        return 1;
    }

    private static ResourceLocation advancementFor(int index) {
        if (index < STAGE_ONE_END) {
            return ResourceLocation.fromNamespaceAndPath(ClassRules.ID, "stage1/boss_" + (index + 1));
        }
        if (index < STAGE_TWO_END) {
            return ResourceLocation.fromNamespaceAndPath(ClassRules.ID, "stage2/boss_" + (index - STAGE_ONE_END + 1));
        }
        int stageThreeBoss = switch (index) {
            case 13 -> 7;
            case 14 -> 3;
            case 15 -> 4;
            case 16 -> 5;
            case 17 -> 6;
            default -> index - 10;
        };
        return ResourceLocation.fromNamespaceAndPath(ClassRules.ID, "stage3/boss_" + stageThreeBoss);
    }

    private record BranchBoss(int bit, long requiredBits, String advancement, String dimension, boolean requiresDragon) {
        long mask() {
            return 1L << bit;
        }
    }

    private static final Map<ResourceLocation, BranchBoss> BRANCH_BOSSES = Map.ofEntries(
        Map.entry(ResourceLocation.parse("cataclysm:the_harbinger"), new BranchBoss(0, 0L, "stage4/harbinger", null, false)),
        Map.entry(ResourceLocation.parse("aether:slider"), new BranchBoss(1, 1L, "stage4/aether_slider", "aether:the_aether", false)),
        Map.entry(ResourceLocation.parse("aether:valkyrie_queen"), new BranchBoss(2, 3L, "stage4/aether_valkyrie_queen", "aether:the_aether", false)),
        Map.entry(ResourceLocation.parse("aether:sun_spirit"), new BranchBoss(3, 7L, "stage4/aether_sun_spirit", "aether:the_aether", false)),
        Map.entry(ResourceLocation.parse("eternal_starlight:the_gatekeeper"), new BranchBoss(4, 1L, "stage4/gatekeeper", null, false)),
        Map.entry(ResourceLocation.parse("eternal_starlight:starlight_golem"), new BranchBoss(5, 17L, "stage4/starlight_golem", "eternal_starlight:starlight", false)),
        Map.entry(ResourceLocation.parse("eternal_starlight:lunar_monstrosity"), new BranchBoss(6, 49L, "stage4/lunar_monstrosity", "eternal_starlight:starlight", false)),
        Map.entry(ResourceLocation.parse("eternal_starlight:permafrost"), new BranchBoss(7, 17L, "stage4/permafrost", "eternal_starlight:starlight", false)),
        Map.entry(ResourceLocation.parse("bosses_of_mass_destruction:lich"), new BranchBoss(8, 255L, "stage4/night_lich", null, false)),
        Map.entry(ResourceLocation.parse("legendary_monsters:endersent"), new BranchBoss(9, 256L, "stage5/chorusent", null, true)),
        Map.entry(ResourceLocation.parse("bosses_of_mass_destruction:obsidilith"), new BranchBoss(10, 256L, "stage5/obsidilith", null, true)),
        Map.entry(ResourceLocation.parse("legendary_monsters:the_obliterator"), new BranchBoss(11, 1792L, "stage5/obliterator", null, true)),
        Map.entry(ResourceLocation.parse("cataclysm:scylla"), new BranchBoss(12, 2048L, "stage6/scylla", null, false)),
        Map.entry(ResourceLocation.parse("cataclysm:maledictus"), new BranchBoss(13, 4096L, "stage6/maledictus", null, false)),
        Map.entry(ResourceLocation.parse("block_factorys_bosses:kraken"), new BranchBoss(14, 12288L, "stage6/nerakyss", null, false)),
        Map.entry(ResourceLocation.parse("cataclysm:the_leviathan"), new BranchBoss(15, 28672L, "stage6/leviathan", null, false))
    );

    private static void onBossDrops(LivingDropsEvent event) {
        LivingEntity boss = event.getEntity();
        ResourceLocation entityId = net.minecraft.core.registries.BuiltInRegistries.ENTITY_TYPE.getKey(boss.getType());
        int index = BOSSES.indexOf(entityId);
        BranchBoss branchBoss = BRANCH_BOSSES.get(entityId);
        if (index < 0 && branchBoss == null) return;

        net.minecraft.world.entity.LivingEntity credit = boss.getKillCredit();
        Object killer = event.getSource().getEntity();
        if (!(killer instanceof ServerPlayer) && credit instanceof ServerPlayer) killer = credit;
        if (!(killer instanceof ServerPlayer player)) {
            event.getDrops().clear();
            return;
        }

        if (index >= 0) {
            int progress = player.getData(STAGE);
            if (progress < index) {
                denyDrops(event, player);
                return;
            }
            if (progress == index) {
                var advancement = player.getServer().getAdvancements().get(advancementFor(index));
                if (advancement != null) player.getAdvancements().award(advancement, "defeated");
                player.setData(STAGE, progress + 1);
            }
            return;
        }
        handleBranchBoss(event, player, boss, branchBoss);
    }

    private static void handleBranchBoss(LivingDropsEvent event, ServerPlayer player, LivingEntity boss, BranchBoss branchBoss) {
        if (player.getData(STAGE) < BOSSES.size()) {
            denyDrops(event, player);
            return;
        }
        long progress = player.getData(BRANCH_PROGRESS);
        if ((progress & branchBoss.requiredBits()) != branchBoss.requiredBits()) {
            denyDrops(event, player);
            return;
        }
        if (branchBoss.dimension() != null
            && !boss.level().dimension().location().equals(ResourceLocation.parse(branchBoss.dimension()))) {
            denyDrops(event, player);
            return;
        }
        if (branchBoss.requiresDragon() && !hasAdvancement(player, "minecraft:end/kill_dragon")) {
            denyDrops(event, player);
            return;
        }
        if ((progress & branchBoss.mask()) == 0L) {
            var advancement = player.getServer().getAdvancements().get(
                ResourceLocation.fromNamespaceAndPath(ClassRules.ID, branchBoss.advancement())
            );
            if (advancement != null) player.getAdvancements().award(advancement, "defeated");
            player.setData(BRANCH_PROGRESS, progress | branchBoss.mask());
        }
    }

    private static boolean hasAdvancement(ServerPlayer player, String id) {
        var advancement = player.getServer().getAdvancements().get(ResourceLocation.parse(id));
        return advancement != null && player.getAdvancements().getOrStartProgress(advancement).isDone();
    }

    private static void denyDrops(LivingDropsEvent event, ServerPlayer player) {
        event.getDrops().clear();
        player.sendSystemMessage(net.minecraft.network.chat.Component.literal(
            "Переможи босів попередніх випробувань, щоб отримати цю здобич."
        ));
    }
}
