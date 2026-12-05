package net.classrules;

import com.mojang.serialization.MapCodec;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.storage.loot.LootContext;
import net.minecraft.world.level.storage.loot.LootTable;
import net.minecraft.world.level.storage.loot.parameters.LootContextParamSets;
import net.minecraft.world.level.storage.loot.predicates.LootItemCondition;
import net.minecraft.world.level.storage.loot.predicates.LootItemConditionType;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredRegister;

final class ChestLootCondition implements LootItemCondition {
    private static final MapCodec<ChestLootCondition> CODEC = MapCodec.unit(new ChestLootCondition());
    private static final DeferredRegister<LootItemConditionType> CONDITIONS =
        DeferredRegister.create(Registries.LOOT_CONDITION_TYPE, ClassRules.ID);
    private static final LootItemConditionType TYPE = new LootItemConditionType(CODEC);

    static void register(IEventBus modBus) {
        CONDITIONS.register("world_chest", () -> TYPE);
        CONDITIONS.register(modBus);
    }

    @Override
    public LootItemConditionType getType() {
        return TYPE;
    }

    @Override
    public boolean test(LootContext context) {
        ResourceLocation id = context.getQueriedLootTableId();
        // Some mods put container tables outside chests/; others rely on the path and omit the type.
        if (id.getPath().startsWith("chests/") || id.getPath().startsWith("chest/")) {
            return true;
        }

        ResourceKey<LootTable> key = ResourceKey.create(Registries.LOOT_TABLE, id);
        return context.getResolver().get(Registries.LOOT_TABLE, key)
            .map(table -> table.value().getParamSet() == LootContextParamSets.CHEST)
            .orElse(false);
    }
}
