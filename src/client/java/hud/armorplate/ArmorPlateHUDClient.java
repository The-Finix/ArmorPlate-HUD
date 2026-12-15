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
        "⚠ CRITICAL ARMOR DURABILITY!";

    private static final String LOW_WARNING =
        "⚠ Armor durability is low!";

    private static final int RED = 0xFFFF3030;
    private static final int ORANGE = 0xFFFFA52E;
    private static final int WHITE = 0xFFFFFFFF;

    private static final int SLOT_WIDTH = 24;
    private static final int SLOT_HEIGHT = 32;
    private static final int SLOT_SPACING = 25;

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

        int startX = graphics.guiWidth() / 2 + 100;
        int y = graphics.guiHeight() - 35;

        boolean criticalActive = false;
        boolean lowTriggered = false;

        for (int i = 0; i < ARMOR_SLOTS.length; i++) {

            ItemStack stack =
                minecraft.player.getItemBySlot(ARMOR_SLOTS[i]);

            int x = startX + (i * SLOT_SPACING);

            if (stack.isEmpty()) {
                PREVIOUS_DURABILITY[i] = 101;
                continue;
            }

            // Dark slot background
            graphics.fill(
                x, y,
                x + SLOT_WIDTH, y + SLOT_HEIGHT,
                0x80000000
            );

            // White border
            graphics.outline(
                x, y,
                SLOT_WIDTH, SLOT_HEIGHT,
                WHITE
            );

            // Armor icon
            graphics.item(stack, x + 3, y + 2);

            if (!stack.isDamageableItem()) {
                PREVIOUS_DURABILITY[i] = 101;
                continue;
            }

            int maxDamage = stack.getMaxDamage();
            int damage = stack.getDamageValue();

            if (maxDamage <= 0) {
                PREVIOUS_DURABILITY[i] = 101;
                continue;
            }

            int remaining = Math.max(0, maxDamage - damage);

            int percent = Math.round(
                remaining * 100.0f / maxDamage
            );

            percent = Math.max(0, Math.min(100, percent));

            String percentage = percent + "%";

            // Smaller white percentage text
            graphics.pose().pushMatrix();

            graphics.pose().translate(
                x + SLOT_WIDTH / 2.0f,
                y + 23
            );

            graphics.pose().scale(0.75f, 0.75f);

            graphics.text(
                minecraft.font,
                percentage,
                -minecraft.font.width(percentage) / 2,
                0,
                WHITE,
                false
            );

            graphics.pose().popMatrix();

            int previous = PREVIOUS_DURABILITY[i];

            if (percent <= 5) {
                criticalActive = true;
            }

            if (previous > 20 && percent <= 20
                && percent > 5) {
                lowTriggered = true;
            }

            PREVIOUS_DURABILITY[i] = percent;
        }

        // Critical warning stays until repaired above 5%.
        if (criticalActive) {
            warningText = CRITICAL_WARNING;
        } else if (warningText.equals(CRITICAL_WARNING)) {
            warningText = "";
            warningUntil = 0;
        } else if (lowTriggered) {
            warningText = LOW_WARNING;
            warningUntil = now + 10000;
        }

        // Low warning disappears after 10 seconds.
        if (!criticalActive && now >= warningUntil
            && warningText.equals(LOW_WARNING)) {
            warningText = "";
        }

        // Draw warning message
        if (!warningText.isEmpty()) {
            int textWidth = minecraft.font.width(warningText);
            int boxWidth = textWidth + 16;
            int boxHeight = 20;

            int warningX = graphics.guiWidth() - boxWidth - 8;
            int warningY = 3;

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
}
