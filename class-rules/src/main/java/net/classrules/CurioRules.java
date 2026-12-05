package net.classrules;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.common.util.TriState;
import top.theillusivec4.curios.api.CuriosApi;
import top.theillusivec4.curios.api.event.CurioCanEquipEvent;

final class CurioRules {
    static void register(IEventBus game) {
        game.addListener(EventPriority.LOWEST, (CurioCanEquipEvent event) -> {
            if (event.getEntity() instanceof ServerPlayer player
                    && ClassRules.deny(player, EquipmentRules.required(event.getStack()))) {
                event.setEquipResult(TriState.FALSE);
            }
        });
    }

    static void removeInvalidCurios(ServerPlayer player) {
        CuriosApi.getCuriosInventory(player).ifPresent(curious -> curious.getCurios().forEach((slot, handler) -> {
            var stacks = handler.getStacks();
            for (int index = 0; index < stacks.getSlots(); index++) {
                ItemStack stack = stacks.getStackInSlot(index);
                if (ClassRules.deny(player, EquipmentRules.required(stack))) {
                    ItemStack removed = stack.copy();
                    curious.setEquippedCurio(slot, index, ItemStack.EMPTY);
                    ClassRules.returnGear(player, removed);
                }
            }
        }));
    }
}
