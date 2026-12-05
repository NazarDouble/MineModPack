package net.classrules;

import io.redspace.ironsspellbooks.api.events.SpellOnCastEvent;
import io.redspace.ironsspellbooks.api.events.SpellPreCastEvent;
import io.redspace.ironsspellbooks.api.registry.SpellRegistry;
import io.redspace.ironsspellbooks.api.spells.SpellRarity;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.IEventBus;
import net.spell_engine.api.spell.event.SpellEvents;
import net.spell_engine.internals.casting.SpellCast;
import top.ribs.scguns.event.GunFireEvent;
import top.ribs.scguns.event.GunReloadEvent;

final class CombatIntegrations {
    static void addIrons(IEventBus game) {
        game.addListener(EventPriority.HIGHEST, (SpellPreCastEvent event) -> {
            if (!(event.getEntity() instanceof ServerPlayer player)) return;
            if (ClassRules.deny(player, ClassChoice.MAGE)) {
                event.setCanceled(true);
                return;
            }

            int stage = BossProgression.unlockedEarlyStage(player);
            if (stage >= 3) return;

            var spell = SpellRegistry.getSpell(event.getSpellId());
            var rarity = spell.getRarity(event.getSpellLevel());
            int requiredStage = switch (rarity) {
                case LEGENDARY -> 3;
                case EPIC -> 2;
                default -> 1;
            };
            if (stage >= requiredStage) return;

            event.setCanceled(true);
            player.displayClientMessage(Component.literal(requiredStage == 3
                ? "Легендарні закляття відкриються на етапі 3 після перемоги над Ashlord."
                : "Епічні закляття відкриються на етапі 2 після перемоги над Ancient Remnant."), true);
        });
        game.addListener(EventPriority.LOWEST, (SpellOnCastEvent event) -> {
            if (event.getEntity() instanceof ServerPlayer player && ClassRules.primary(player) == ClassChoice.MAGE) {
                var rarity = SpellRegistry.getSpell(event.getSpellId()).getRarity(event.getSpellLevel());
                if (rarity.compareRarity(SpellRarity.RARE) >= 0) PersonalPaths.onRareSpell(player);
            }
        });
    }

    static void addScorchedGuns(IEventBus game) {
        game.addListener(EventPriority.HIGHEST, (GunFireEvent.Pre event) -> {
            if (event.getEntity() instanceof ServerPlayer player && ClassRules.deny(player, ClassChoice.RANGED)) {
                event.setCanceled(true);
            }
        });
        game.addListener((GunFireEvent.Post event) -> {
            if (!event.isClient() && event.getEntity() instanceof ServerPlayer player) {
                PersonalPaths.onGunFired(player);
            }
        });
        game.addListener(EventPriority.HIGHEST, (GunReloadEvent.Pre event) -> {
            if (event.getEntity() instanceof ServerPlayer player && ClassRules.deny(player, ClassChoice.RANGED)) {
                event.setCanceled(true);
            }
        });
    }

    static void addSpellEngine() {
        SpellEvents.CASTING_ATTEMPT.PRE.register(args -> {
            if (!(args.caster() instanceof ServerPlayer player)) return null;
            int itemRole = EquipmentRules.required(args.itemStack());
            if (ClassRules.deny(player, itemRole)) return SpellCast.Attempt.none();

            ResourceLocation spell = args.spell().unwrapKey().orElseThrow().location();
            int role = switch (spell.getNamespace()) {
                case ClassRules.PALADINS_MOD_ID -> ClassChoice.SWORDSMAN;
                case "rogues" -> ClassChoice.SWORDSMAN;
                default -> 0;
            };
            return ClassRules.deny(player, role) ? SpellCast.Attempt.none() : null;
        });
    }
}
