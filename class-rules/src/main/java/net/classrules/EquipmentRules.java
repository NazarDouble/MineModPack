package net.classrules;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ProjectileWeaponItem;
import net.minecraft.world.item.ShieldItem;
import net.minecraft.world.item.SwordItem;
import net.minecraft.world.item.TridentItem;
import net.minecraft.world.item.MaceItem;

public final class EquipmentRules {
    private static final TagKey<Item> SHARED = tag("shared");
    private static final TagKey<Item> MAGE = tag("mage");
    private static final TagKey<Item> SWORDSMAN = tag("swordsman");
    private static final TagKey<Item> RANGED = tag("ranged");

    private EquipmentRules() {}

    private static TagKey<Item> tag(String name) {
        return TagKey.create(Registries.ITEM, ClassRules.id(name));
    }

    public static int required(ItemStack stack) {
        if (stack.isEmpty()) return 0;
        Item item = stack.getItem();
        ResourceLocation id = BuiltInRegistries.ITEM.getKey(item);
        if (ClassRules.PALADINS_MOD_ID.equals(id.getNamespace())) return ClassChoice.SWORDSMAN;
        if (stack.is(SHARED)) return 0;
        int tagged = (stack.is(MAGE) ? ClassChoice.MAGE : 0)
            | (stack.is(SWORDSMAN) ? ClassChoice.SWORDSMAN : 0)
            | (stack.is(RANGED) ? ClassChoice.RANGED : 0);
        if (tagged != 0) return tagged;

        if (item instanceof ProjectileWeaponItem || item instanceof TridentItem) return ClassChoice.RANGED;
        if (item instanceof ArmorItem) {
            return switch (id.getNamespace()) {
                case "scguns" -> ClassChoice.RANGED;
                case "irons_spellbooks" -> ClassChoice.MAGE;
                default -> ClassChoice.SWORDSMAN;
            };
        }
        if (item instanceof SwordItem || item instanceof ShieldItem || item instanceof MaceItem) return ClassChoice.SWORDSMAN;
        return 0;
    }
}
