package net.classrules;

import java.util.function.Predicate;
import net.minecraft.advancements.AdvancementHolder;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.ShieldItem;
import net.minecraft.world.item.SwordItem;

final class PersonalPaths {
    private static final String IRONS = "irons_spellbooks:";
    private static final TagKey<Item> UNIQUE_WEAPONS = TagKey.create(
        Registries.ITEM, ResourceLocation.parse("simplyswords:lootable_uniques"));

    private PersonalPaths() {}

    static void tick(ServerPlayer player) {
        String path = switch (ClassRules.primary(player)) {
            case ClassChoice.MAGE -> "mage";
            case ClassChoice.SWORDSMAN -> "swordsman";
            case ClassChoice.RANGED -> "ranged";
            default -> null;
        };
        if (path == null) return;
        award(player, path, "start");
        if (path.equals("mage")) MageQuestProgress.tick(player);

        if (!done(player, path, "1")) {
            boolean matches = switch (path) {
                case "mage" -> has(player, IRONS + "arcane_essence", 8) && has(player, IRONS + "common_ink", 1);
                case "swordsman" -> has(player, PersonalPaths::isSwordsmanSword, 1)
                    && has(player, stack -> stack.getItem() instanceof ShieldItem
                        && ClassChoice.permits(ClassChoice.SWORDSMAN, EquipmentRules.required(stack)), 1);
                case "ranged" -> has(player, "create:andesite_alloy", 4) && has(player, "create:shaft", 1);
                default -> false;
            };
            if (matches) award(player, path, "1");
        } else if (!done(player, path, "2")) {
            boolean matches = switch (path) {
                case "mage" -> has(player, PersonalPaths::isIronSpellbook, 1) && has(player, IRONS + "rare_ink", 1);
                case "swordsman" -> has(player, PersonalPaths::isHeavyChestplate, 1);
                case "ranged" -> has(player, "create:mechanical_press", 1) && has(player, "create:cogwheel", 1);
                default -> false;
            };
            if (matches) award(player, path, "2");
        } else if (path.equals("swordsman") && !done(player, path, "3")
                && has(player, stack -> stack.is(UNIQUE_WEAPONS), 1)) {
            award(player, path, "3");
        }
    }

    static void onRareSpell(ServerPlayer player) {
        finishAction(player, ClassChoice.MAGE, "mage");
    }

    static void onGunFired(ServerPlayer player) {
        finishAction(player, ClassChoice.RANGED, "ranged");
    }

    private static void finishAction(ServerPlayer player, int requiredClass, String path) {
        if (ClassRules.primary(player) == requiredClass && done(player, path, "2")) {
            award(player, path, "3");
        }
    }

    private static AdvancementHolder advancement(ServerPlayer player, String path, String step) {
        return player.getServer().getAdvancements().get(ClassRules.id("paths/" + path + "/" + step));
    }

    private static boolean done(ServerPlayer player, String path, String step) {
        var advancement = advancement(player, path, step);
        return advancement != null && player.getAdvancements().getOrStartProgress(advancement).isDone();
    }

    private static void award(ServerPlayer player, String path, String step) {
        var advancement = advancement(player, path, step);
        if (advancement != null) player.getAdvancements().award(advancement, "completed");
    }

    static boolean has(ServerPlayer player, String itemId, int amount) {
        var id = ResourceLocation.parse(itemId);
        return has(player, stack -> BuiltInRegistries.ITEM.getKey(stack.getItem()).equals(id), amount);
    }

    private static boolean has(ServerPlayer player, Predicate<ItemStack> condition, int amount) {
        var inventory = player.getInventory();
        int found = 0;
        for (int slot = 0; slot < inventory.getContainerSize(); slot++) {
            var stack = inventory.getItem(slot);
            if (!stack.isEmpty() && condition.test(stack)) {
                found += stack.getCount();
                if (found >= amount) return true;
            }
        }
        return false;
    }

    private static boolean isSwordsmanSword(ItemStack stack) {
        return stack.getItem() instanceof SwordItem
            && ClassChoice.permits(ClassChoice.SWORDSMAN, EquipmentRules.required(stack));
    }

    private static boolean isIronSpellbook(ItemStack stack) {
        var id = BuiltInRegistries.ITEM.getKey(stack.getItem());
        return id.getNamespace().equals("irons_spellbooks") && id.getPath().endsWith("_spell_book");
    }

    private static boolean isHeavyChestplate(ItemStack stack) {
        if (stack.is(Items.DIAMOND_CHESTPLATE) || stack.is(Items.NETHERITE_CHESTPLATE)) return true;
        return switch (BuiltInRegistries.ITEM.getKey(stack.getItem()).toString()) {
            case "paladins:paladin_armor_chest", "paladins:crusader_armor_chest",
                "paladins:netherite_crusader_armor_chest" -> true;
            default -> false;
        };
    }
}
