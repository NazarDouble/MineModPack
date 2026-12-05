package net.classrules;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.serialization.Codec;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Supplier;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.arguments.EntityArgument;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.core.Holder;
import net.minecraft.world.item.AxeItem;
import net.minecraft.world.item.ItemStack;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModList;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.attachment.AttachmentType;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.common.util.TriState;
import net.neoforged.neoforge.event.RegisterCommandsEvent;
import net.neoforged.neoforge.event.entity.living.LivingEntityUseItemEvent;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
import net.neoforged.neoforge.event.entity.player.AttackEntityEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;
import net.neoforged.neoforge.registries.DeferredRegister;
import net.neoforged.neoforge.registries.NeoForgeRegistries;

@Mod(ClassRules.ID)
public final class ClassRules {
    public static final String ID = "classrules";
    static final String PALADINS_MOD_ID = "paladins";
    private static final ResourceLocation HEALTH = id("specialist_health");
    private static final ResourceLocation SPEED = id("specialist_speed");
    private static final ResourceLocation CHOSEN = id("chosen");
    private static final EquipmentSlot[] ARMOR = { EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET };
    private static final DeferredRegister<AttachmentType<?>> ATTACHMENTS =
        DeferredRegister.create(NeoForgeRegistries.ATTACHMENT_TYPES, ID);
    private static final Supplier<AttachmentType<Integer>> CHOICE = ATTACHMENTS.register("choice",
        () -> AttachmentType.builder(() -> 0).serialize(Codec.INT).copyOnDeath().build());
    private static final Supplier<AttachmentType<Integer>> PRIMARY = ATTACHMENTS.register("primary_class",
        () -> AttachmentType.builder(() -> 0).serialize(Codec.INT).copyOnDeath().build());
    private static final Supplier<AttachmentType<List<ItemStack>>> STORED_GEAR = ATTACHMENTS.register("stored_gear",
        () -> AttachmentType.builder(() -> List.<ItemStack>of()).serialize(ItemStack.CODEC.listOf()).copyOnDeath().build());
    private static final Supplier<AttachmentType<Long>> LAST_NOTICE = ATTACHMENTS.register("last_notice",
        () -> AttachmentType.builder(() -> -100L).build());

    public ClassRules(IEventBus modBus) {
        ATTACHMENTS.register(modBus);
        BossProgression.register(modBus, NeoForge.EVENT_BUS);
        ChestLootCondition.register(modBus);
        modBus.addListener(ClassPackets::register);
        modBus.addListener(QuestOnlyItems::registerPack);
        IEventBus game = NeoForge.EVENT_BUS;
        game.addListener(this::login);
        game.addListener(this::respawn);
        game.addListener(this::attack);
        game.addListener(this::useItem);
        game.addListener(this::useBlock);
        game.addListener(this::startItem);
        game.addListener(this::incomingDamage);
        game.addListener(this::playerTick);
        game.addListener(this::registerCommands);
        if (ModList.get().isLoaded("irons_spellbooks")) CombatIntegrations.addIrons(game);
        if (ModList.get().isLoaded("scguns")) CombatIntegrations.addScorchedGuns(game);
        if (ModList.get().isLoaded("spell_engine")) CombatIntegrations.addSpellEngine();
        if (ModList.get().isLoaded("curios")) CurioRules.register(game);
        if (ModList.get().isLoaded("ftbquests")) QuestRewardRules.register();
    }

    public static ResourceLocation id(String path) { return ResourceLocation.fromNamespaceAndPath(ID, path); }

    public static int choice(ServerPlayer player) {
        int mask = player.getData(CHOICE);
        return ClassChoice.valid(mask) ? mask : 0;
    }

    public static int primary(ServerPlayer player) {
        int mask = choice(player);
        if (ClassChoice.single(mask)) return mask;
        int stored = player.getData(PRIMARY);
        return ClassChoice.single(stored) && (mask & stored) != 0 ? stored : 0;
    }

    public static boolean deny(ServerPlayer player, int required) {
        if (ClassChoice.permits(choice(player), required)) return false;
        long now = player.serverLevel().getGameTime();
        if (now - player.getData(LAST_NOTICE) >= 24) {
            player.setData(LAST_NOTICE, now);
            player.displayClientMessage(Component.literal(choice(player) == 0
                ? "Спочатку оберіть клас. Меню: /class"
                : "Потрібен клас: " + ClassChoice.names(required)), true);
        }
        return true;
    }

    public static void choose(ServerPlayer player, int mask, int primary) {
        int previous = choice(player);
        if (!ClassChoice.valid(mask) || !ClassChoice.single(primary) || (mask & primary) == 0
                || (previous != 0 && (previous != mask || primary(player) != 0))) {
            ClassPackets.sendState(player, primary(player) == 0);
            return;
        }
        player.setData(CHOICE, mask);
        player.setData(PRIMARY, primary);
        applyBonuses(player, previous == 0);
        removeInvalidArmor(player);
        releaseGear(player);
        awardIntro(player);
        PersonalPaths.tick(player);
        ClassPackets.sendState(player, false);
        int secondary = mask & ~primary;
        player.sendSystemMessage(Component.literal("Основний клас: " + ClassChoice.names(primary)
            + (secondary == 0 ? "." : ". Додатковий: " + ClassChoice.names(secondary) + ".")
            + " Особиста лінія розвитку — у меню досягнень."));
    }

    private static void awardIntro(ServerPlayer player) {
        var intro = player.getServer().getAdvancements().get(CHOSEN);
        if (intro != null) player.getAdvancements().award(intro, "class_chosen");
    }

    private static void applyBonuses(ServerPlayer player, boolean fillIncrease) {
        boolean specialist = ClassChoice.single(choice(player));
        float healthBefore = player.getHealth();
        float maxBefore = player.getMaxHealth();
        setModifier(player, Attributes.MAX_HEALTH, HEALTH, ClassChoice.HEALTH_BONUS, specialist);
        setModifier(player, Attributes.MOVEMENT_SPEED, SPEED, ClassChoice.SPEED_BONUS, specialist);
        float maxAfter = player.getMaxHealth();
        if (maxAfter != maxBefore || healthBefore > maxAfter) {
            float extra = fillIncrease ? Math.max(0f, maxAfter - maxBefore) : 0f;
            player.setHealth(Math.min(maxAfter, healthBefore + extra));
        }
    }

    private static void setModifier(ServerPlayer player, Holder<Attribute> attribute, ResourceLocation id, double amount, boolean active) {
        AttributeInstance instance = player.getAttribute(attribute);
        if (instance == null) return;
        if (active && instance.getModifier(id) == null) {
            instance.addPermanentModifier(new AttributeModifier(id, amount, AttributeModifier.Operation.ADD_MULTIPLIED_BASE));
        } else if (!active) {
            instance.removeModifier(id);
        }
    }

    private void login(PlayerEvent.PlayerLoggedInEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            applyBonuses(player, false);
            ClassPackets.sendState(player, primary(player) == 0);
            if (choice(player) != 0) awardIntro(player);
        }
    }

    private void respawn(PlayerEvent.PlayerRespawnEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            applyBonuses(player, !event.isEndConquered());
            ClassPackets.sendState(player, primary(player) == 0);
        }
    }

    private void attack(AttackEntityEvent event) {
        if (event.getEntity() instanceof ServerPlayer player && deny(player, attackingRequirement(player.getMainHandItem()))) {
            event.setCanceled(true);
        }
    }

    static int attackingRequirement(ItemStack stack) {
        int requirement = EquipmentRules.required(stack);
        return requirement == 0 && stack.getItem() instanceof AxeItem ? ClassChoice.SWORDSMAN : requirement;
    }

    private void useItem(PlayerInteractEvent.RightClickItem event) {
        if (event.getEntity() instanceof ServerPlayer player && deny(player, EquipmentRules.required(event.getItemStack()))) {
            event.setCanceled(true);
        }
    }

    private void useBlock(PlayerInteractEvent.RightClickBlock event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            ItemStack held = event.getItemStack();
            if (deny(player, EquipmentRules.required(held))) event.setUseItem(TriState.FALSE);
        }
    }

    private void startItem(LivingEntityUseItemEvent.Start event) {
        if (event.getEntity() instanceof ServerPlayer player && deny(player, EquipmentRules.required(event.getItem()))) {
            event.setCanceled(true);
        }
    }

    private void incomingDamage(LivingIncomingDamageEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) removeInvalidArmor(player);
        if (event.getSource().getDirectEntity() instanceof ServerPlayer attacker
                && net.minecraft.world.damagesource.DamageTypes.PLAYER_ATTACK.equals(event.getSource().typeHolder().unwrapKey().orElse(null))
                && deny(attacker, attackingRequirement(attacker.getMainHandItem()))) event.setCanceled(true);
    }

    private void playerTick(PlayerTickEvent.Pre event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            removeInvalidArmor(player);
            if (player.tickCount % 20 == 0) PersonalPaths.tick(player);
            if (player.tickCount % 10 == 0) {
                releaseGear(player);
                if (ModList.get().isLoaded("curios")) CurioRules.removeInvalidCurios(player);
            }
        }
    }

    public static boolean canEquip(ServerPlayer player, ItemStack stack) {
        return !deny(player, EquipmentRules.required(stack));
    }

    private static void removeInvalidArmor(ServerPlayer player) {
        int selected = choice(player);
        for (EquipmentSlot slot : ARMOR) {
            ItemStack stack = player.getItemBySlot(slot);
            int required = EquipmentRules.required(stack);
            if (!ClassChoice.permits(selected, required)) {
                ItemStack removed = stack.copy();
                player.setItemSlot(slot, ItemStack.EMPTY);
                returnGear(player, removed);
                deny(player, required);
            }
        }
    }

    static void returnGear(ServerPlayer player, ItemStack stack) {
        int free = player.getInventory().getFreeSlot();
        if (free >= 0) {
            player.getInventory().setItem(free, stack);
            return;
        }
        List<ItemStack> pending = new ArrayList<>(player.getData(STORED_GEAR));
        pending.add(stack);
        player.setData(STORED_GEAR, List.copyOf(pending));
        player.sendSystemMessage(Component.literal("Інвентар повний. Спорядження повернеться, коли звільните місце."));
    }

    private static void releaseGear(ServerPlayer player) {
        if (!player.hasData(STORED_GEAR)) return;
        List<ItemStack> pending = player.getData(STORED_GEAR);
        int moved = 0;
        while (moved < pending.size()) {
            int free = player.getInventory().getFreeSlot();
            if (free < 0) break;
            player.getInventory().setItem(free, pending.get(moved++));
        }
        if (moved > 0) player.setData(STORED_GEAR, List.copyOf(pending.subList(moved, pending.size())));
    }

    private void registerCommands(RegisterCommandsEvent event) {
        CommandDispatcher<CommandSourceStack> dispatcher = event.getDispatcher();
        dispatcher.register(Commands.literal("class").executes(context -> {
            ServerPlayer player = context.getSource().getPlayerOrException();
            ClassPackets.sendState(player, true);
            return 1;
        }));
        dispatcher.register(Commands.literal("classrules")
            .requires(source -> source.hasPermission(2))
            .then(Commands.literal("reset").then(Commands.argument("player", EntityArgument.player()).executes(context -> {
                ServerPlayer player = EntityArgument.getPlayer(context, "player");
                player.setData(CHOICE, 0);
                player.setData(PRIMARY, 0);
                applyBonuses(player, false);
                ClassPackets.sendState(player, true);
                context.getSource().sendSuccess(() -> Component.literal("Вибір класу скинуто для " + player.getScoreboardName() + "."), true);
                return 1;
            }))));
    }
}
