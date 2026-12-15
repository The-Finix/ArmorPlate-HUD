package hud.armorplate;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.hud.VanillaHudElements;

import net.minecraft.client.Minecraft;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemStack;

public class ArmorPlateHUDClient implements ClientModInitializer {

    private static final EquipmentSlot[] ARMOR_SLOTS = {
        EquipmentSlot.HEAD,
        EquipmentSlot.CHEST,
        EquipmentSlot.LEGS,
        EquipmentSlot.FEET
    };

    private static final int[] PREVIOUS_DURABILITY = {
        101, 101, 101, 101
    };

    private static long warningUntil = 0;
    private static String warningText = "";

    private static final String CRITICAL_WARNING =
        "CRITICAL ARMOR DURABILITY!";

    private static final String LOW_WARNING =
        "Armor durability is low!";

    private static final int GREEN = 0xFF35D05A;
    private static final int YELLOW = 0xFFFFFF35;
    private static final int ORANGE = 0xFFFFA52E;
    private static final int RED = 0xFFFF3030;
    private static final int WHITE = 0xFFFFFFFF;

    @Override
    public void onInitializeClient() {
        HudElementRegistry.attachElementBefore(
            VanillaHudElements.CHAT,
            ArmorPlateHUD.id("armor_hud"),
            ArmorPlateHUDClient::renderArmorHUD
        );
    }

    private static void renderArmorHUD(
        GuiGraphicsExtractor graphics,
        DeltaTracker deltaTracker
    ) {
        Minecraft minecraft = Minecraft.getInstance();

        if (minecraft.player == null) {
            return;
        }

        long now = System.currentTimeMillis();

        int startX = graphics.guiWidth() / 2 + 94;
        int y = graphics.guiHeight() - 30;

        boolean criticalTriggered = false;
        boolean lowTriggered = false;

        for (int i = 0; i < ARMOR_SLOTS.length; i++) {

            ItemStack stack =
                minecraft.player.getItemBySlot(ARMOR_SLOTS[i]);

            int x = startX + (i * 20);

            // Slot background
            graphics.fill(
                x, y, x + 18, y + 27,
                0x90000000
            );

            graphics.outline(
                x, y, 18, 27,
                0xFF555555
            );

            if (stack.isEmpty()) {
                PREVIOUS_DURABILITY[i] = 101;
                continue;
            }

            // Armor icon
            graphics.item(stack, x + 1, y + 1);

            if (!stack.isDamageableItem()) {
                PREVIOUS_DURABILITY[i] = 101;

                graphics.text(
                    minecraft.font,
                    "∞",
                    x + 5,
                    y + 18,
                    WHITE,
                    false
                );

                continue;
            }

            int maxDamage = stack.getMaxDamage();
            int damage = stack.getDamageValue();

            if (maxDamage <= 0) {
                continue;
            }

            int remaining = Math.max(0, maxDamage - damage);

            int percent = Math.round(
                remaining * 100.0f / maxDamage
            );

            percent = Math.max(0, Math.min(100, percent));

            int color = getDurabilityColor(percent);

            // Durability bar background
            graphics.fill(
                x + 2, y + 20,
                x + 16, y + 23,
                0xFF333333
            );

            // Colored durability bar
            int barWidth = Math.round(
                14 * percent / 100.0f
            );

            if (barWidth > 0) {
                graphics.fill(
                    x + 2, y + 20,
                    x + 2 + barWidth, y + 23,
                    color
                );
            }

            // Durability percentage
            String percentage = percent + "%";

            graphics.text(
                minecraft.font,
                percentage,
                x + 9 - minecraft.font.width(percentage) / 2,
                y + 23,
                WHITE,
                false
            );

            // Detect threshold crossings
            int previous = PREVIOUS_DURABILITY[i];

            if (previous > 5 && percent <= 5) {
                criticalTriggered = true;
            } else if (previous > 20 && percent <= 20) {
                lowTriggered = true;
            }

            PREVIOUS_DURABILITY[i] = percent;

            // Persistent critical indicator
            if (percent <= 5) {
                graphics.fill(
                    x + 13, y - 2,
                    x + 18, y + 3,
                    RED
                );
            }
        }

        // Warning priority: CRITICAL > LOW
        if (criticalTriggered) {

            warningText = CRITICAL_WARNING;
            warningUntil = now + 10000;

        } else if (lowTriggered) {

            boolean criticalAlreadyActive =
                warningText.equals(CRITICAL_WARNING)
                && now < warningUntil;

            if (!criticalAlreadyActive) {
                warningText = LOW_WARNING;
                warningUntil = now + 10000;
            }
        }

        // Display one notification at a time
        if (now < warningUntil) {

            int textWidth = minecraft.font.width(warningText);

            int boxWidth = textWidth + 16;
            int boxHeight = 20;

            int warningX = graphics.guiWidth() - boxWidth - 8;
            int warningY = 8;

            int borderColor =
                warningText.equals(CRITICAL_WARNING)
                ? RED : ORANGE;

            graphics.fill(
                warningX,
                warningY,
                warningX + boxWidth,
                warningY + boxHeight,
                0xDD171717
            );

            graphics.outline(
                warningX,
                warningY,
                boxWidth,
                boxHeight,
                borderColor
            );

            graphics.text(
                minecraft.font,
                warningText,
                warningX + 8,
                warningY + 6,
                WHITE,
                false
            );
        }
    }

    private static int getDurabilityColor(int percent) {

        if (percent <= 20) {
            return RED;
        }

        if (percent <= 40) {
            return ORANGE;
        }

        if (percent <= 60) {
            return YELLOW;
        }

        return GREEN;
    }
}
