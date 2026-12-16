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
        "! Armor durability is low!";

    private static final int RED = 0xFFFF3030;
    private static final int ORANGE = 0xFFFFA52E;
    private static final int WHITE = 0xFFFFFFFF;

    private static final int SLOT_WIDTH = 23;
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
        int y = graphics.guiHeight() - 34;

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

            graphics.fill(
                x, y,
                x + SLOT_WIDTH, y + SLOT_HEIGHT,
                0x80000000
            );

            graphics.outline(
                x, y,
                SLOT_WIDTH, SLOT_HEIGHT,
                WHITE
            );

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

            // Red takes priority over orange.
            int percentageColor;

            if (percent <= 5) {
                percentageColor = RED;
            } else if (percent <= 20) {
                percentageColor = ORANGE;
            } else {
                percentageColor = WHITE;
            }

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
                percentageColor,
                false
            );

            graphics.pose().popMatrix();

            int previous = PREVIOUS_DURABILITY[i];

            if (previous > 5 && percent <= 5) {
                criticalActive = true;
            }

            if (previous > 20 && percent <= 20
                && percent > 5) {
                lowTriggered = true;
            }

            PREVIOUS_DURABILITY[i] = percent;

            if (percent <= 5) {
                criticalActive = true;
            }
        }

        // Critical warning has priority.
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

        // Minecraft advancement-style warning toast.
        if (!warningText.isEmpty()) {

            int textWidth = minecraft.font.width(warningText);

            int boxWidth = textWidth + 32;
            int boxHeight = 26;

            int warningX = graphics.guiWidth() - boxWidth - 3;
            int warningY = 3;

            int borderColor =
                warningText.equals(CRITICAL_WARNING)
                ? RED : ORANGE;

            // Outer shadow
            graphics.fill(
                warningX - 1,
                warningY - 1,
                warningX + boxWidth + 1,
                warningY + boxHeight + 1,
                0xFF080808
            );

            // Thick colored border
            graphics.fill(
                warningX,
                warningY,
                warningX + boxWidth,
                warningY + boxHeight,
                borderColor
            );

            // Dark inner frame
            graphics.fill(
                warningX + 3,
                warningY + 3,
                warningX + boxWidth - 3,
                warningY + boxHeight - 3,
                0xFF555555
            );

            // Main charcoal background
            graphics.fill(
                warningX + 5,
                warningY + 5,
                warningX + boxWidth - 5,
                warningY + boxHeight - 5,
                0xFF242424
            );

            // Warning text
            graphics.text(
                minecraft.font,
                warningText,
                warningX + 12,
                warningY + 9,
                WHITE,
                false
            );
        }
    }
        }
