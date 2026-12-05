package net.classrules;

import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.player.ItemTooltipEvent;
import net.neoforged.neoforge.network.PacketDistributor;

@Mod(value = ClassRules.ID, dist = Dist.CLIENT)
public final class ClassClient {
    private static int chosen = -1;
    private static int primary;
    private static boolean pendingMenu;

    public ClassClient() {
        ClassPackets.clientReceiver = ClassClient::receive;
        NeoForge.EVENT_BUS.addListener(this::tick);
        NeoForge.EVENT_BUS.addListener(this::tooltip);
        NeoForge.EVENT_BUS.addListener(this::logout);
    }

    private static void receive(ClassPackets.State state) {
        chosen = state.mask();
        primary = state.primary();
        Minecraft client = Minecraft.getInstance();
        pendingMenu = state.openMenu() && !(client.screen instanceof SelectionScreen);
        if (state.openMenu()) {
            if (client.screen instanceof SelectionScreen screen) screen.resetWaiting();
        } else if (client.screen instanceof SelectionScreen) {
            client.setScreen(null);
        }
    }

    private void tick(ClientTickEvent.Post event) {
        Minecraft client = Minecraft.getInstance();
        if (pendingMenu && client.player != null && client.level != null && client.screen == null) {
            pendingMenu = false;
            client.setScreen(new SelectionScreen(chosen, primary));
        }
    }

    private void logout(ClientPlayerNetworkEvent.LoggingOut event) {
        pendingMenu = false;
        chosen = -1;
        primary = 0;
    }

    private void tooltip(ItemTooltipEvent event) {
        int required = EquipmentRules.required(event.getItemStack());
        if (required != 0) {
            boolean permitted = ClassChoice.permits(chosen, required);
            event.getToolTip().add(Component.literal("Клас: " + ClassChoice.names(required))
                .withStyle(chosen == -1 ? ChatFormatting.GRAY : permitted ? ChatFormatting.GREEN : ChatFormatting.RED));
        }
    }

    private static final class SelectionScreen extends Screen {
        private static final int[] ROLES = { ClassChoice.MAGE, ClassChoice.SWORDSMAN, ClassChoice.RANGED };
        private static final int BUTTON_GAP = 4;
        private final int previousMask;
        private final boolean viewOnly;
        private int mainClass;
        private int secondaryClass;
        private boolean waiting;
        private Button confirm;
        private final Button[] mainOptions = new Button[ROLES.length];
        private final Button[] secondaryOptions = new Button[ROLES.length];

        SelectionScreen(int chosen, int primary) {
            super(Component.literal(primary == 0 ? "Оберіть класи" : "Ваші класи"));
            previousMask = chosen;
            viewOnly = primary != 0;
            mainClass = primary;
            secondaryClass = primary == 0 ? 0 : chosen & ~primary;
        }

        @Override
        protected void init() {
            int buttonWidth = Math.min(90, (width - 24 - BUTTON_GAP * 2) / 3);
            int x = (width - buttonWidth * 3 - BUTTON_GAP * 2) / 2;
            int y = height / 2;
            for (int i = 0; i < ROLES.length; i++) {
                int role = ROLES[i];
                int left = x + i * (buttonWidth + BUTTON_GAP);
                mainOptions[i] = addRenderableWidget(Button.builder(Component.empty(), button -> {
                    mainClass = role;
                    if (previousMask != 0) {
                        secondaryClass = previousMask & ~role;
                    } else if (secondaryClass == role) {
                        secondaryClass = 0;
                    }
                    refresh();
                }).bounds(left, y - 54, buttonWidth, 20).build());
                secondaryOptions[i] = addRenderableWidget(Button.builder(Component.empty(), button -> {
                    secondaryClass = secondaryClass == role ? 0 : role;
                    refresh();
                }).bounds(left, y - 12, buttonWidth, 20).build());
            }
            confirm = addRenderableWidget(Button.builder(Component.empty(), button -> {
                if (viewOnly) {
                    onClose();
                    return;
                }
                waiting = true;
                refresh();
                PacketDistributor.sendToServer(new ClassPackets.Choose(mainClass | secondaryClass, mainClass));
            }).bounds(width / 2 - 88, y + 49, 176, 20).build());
            refresh();
        }

        void resetWaiting() {
            waiting = false;
            refresh();
        }

        private void refresh() {
            for (int i = 0; i < ROLES.length; i++) {
                int role = ROLES[i];
                mainOptions[i].setMessage(roleLabel(role, mainClass));
                secondaryOptions[i].setMessage(roleLabel(role, secondaryClass));
                mainOptions[i].active = !viewOnly && !waiting && (previousMask == 0 || (previousMask & role) != 0);
                secondaryOptions[i].active = !viewOnly && !waiting && previousMask == 0
                    && mainClass != 0 && mainClass != role;
            }
            confirm.setMessage(Component.literal(viewOnly ? "Закрити" : waiting ? "Зберігаю…" : "Підтвердити"));
            confirm.active = viewOnly || (!waiting && mainClass != 0);
        }

        private Component roleLabel(int role, int selected) {
            var label = Component.literal(ClassChoice.names(role));
            return role == selected ? label.withStyle(ChatFormatting.GREEN, ChatFormatting.BOLD) : label;
        }

        @Override
        public boolean isPauseScreen() { return false; }

        @Override
        public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
            super.render(graphics, mouseX, mouseY, partialTick);
            int y = height / 2;
            graphics.drawCenteredString(font, title, width / 2, y - 89, 0xffffff);
            graphics.drawCenteredString(font, "Основний клас", width / 2, y - 67, 0xffffff);
            graphics.drawCenteredString(font, "Додатковий клас (за бажанням)", width / 2, y - 25, 0xc6c6c6);
            String bonus = mainClass == 0 ? "Основний клас визначає лінію розвитку"
                : secondaryClass == 0 ? "+50% здоров’я · +10% швидкості ходьби"
                : "Спорядження двох класів · звичайні характеристики";
            graphics.drawCenteredString(font, bonus, width / 2, y + 20, 0xffdd86);
            graphics.drawCenteredString(font, "Особиста лінія розвитку в меню досягнень", width / 2, y + 34, 0xc6c6c6);
        }
    }
}
