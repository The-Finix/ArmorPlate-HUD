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
    private static final int YELLOW = 0xFFFFFF55;
    private static final int GREEN = 0xFF55FF55;
    private static final int WHITE = 0xFFFFFFFF;
    private static final int GRAY_BORDER = 0xFF777777;
    private static final int DARK_BACKGROUND = 0xFF202020;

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
        boolean lowActive = false;
        boolean lowTriggered = false;

        for (int i = 0; i < ARMOR_SLOTS.length; i++) {

            ItemStack stack =
                minecraft.player.getItemBySlot(ARMOR_SLOTS[i]);

            int x = startX + (i * SLOT_SPACING);

            if (stack.isEmpty()) {
                PREVIOUS_DURABILITY[i] = 101;
                continue;
            }

            // Armor slot background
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

            // Percentage color priority
            int percentageColor;

            if (percent <= 5) {
                percentageColor = RED;
            } else if (percent <= 20) {
                percentageColor = ORANGE;
            } else if (percent <= 50) {
                percentageColor = YELLOW;
            } else if (percent >= 81) {
                percentageColor = GREEN;
            } else {
                percentageColor = WHITE;
            }

            // Smaller percentage text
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

            if (percent <= 5) {
                criticalActive = true;
            } else if (percent <= 20) {
                lowActive = true;

                if (previous > 20) {
                    lowTriggered = true;
                }
            }

            PREVIOUS_DURABILITY[i] = percent;
        }

        // Critical warning always has priority
        if (criticalActive) {
            warningText = CRITICAL_WARNING;
            warningUntil = 0;

        } else if (warningText.equals(CRITICAL_WARNING)) {

            // Critical piece was removed or repaired.
            // Show low warning if another piece is still low.
            if (lowActive) {
                warningText = LOW_WARNING;
                warningUntil = now + 10000;
            } else {
                warningText = "";
                warningUntil = 0;
            }

        } else if (lowTriggered) {
            warningText = LOW_WARNING;
            warningUntil = now + 10000;
        }

        // Low warning expires after 10 seconds
        if (!criticalActive
            && warningText.equals(LOW_WARNING)
            && now >= warningUntil) {
            warningText = "";
        }

        // Advancement-style warning popup
        if (!warningText.isEmpty()) {

            int textWidth = minecraft.font.width(warningText);
            int boxWidth = textWidth + 12;
            int boxHeight = 18;

            int warningX = graphics.guiWidth() - boxWidth - 3;
            int warningY = 3;

            int borderColor =
                warningText.equals(CRITICAL_WARNING)
                ? RED : ORANGE;

            // Outer colored border with one-step corners
            for (int row = 0; row < boxHeight; row++) {

                int inset =
                    (row == 0 || row == boxHeight - 1) ? 1 : 0;

                int left = warningX + inset;
                int right = warningX + boxWidth - inset;

                // 1px red/orange outer edge
                graphics.fill(
                    left,
                    warningY + row,
                    right,
                    warningY + row + 1,
                    borderColor
                );

                // Inner gray border
                if (row > 0 && row < boxHeight - 1) {

                    if (row == 1 || row == boxHeight - 2) {
                        graphics.fill(
                            left + 1,
                            warningY + row,
                            right - 1,
                            warningY + row + 1,
                            GRAY_BORDER
                        );
                    } else {
                        graphics.fill(
                            left + 1,
                            warningY + row,
                            left + 2,
                            warningY + row + 1,
                            GRAY_BORDER
                        );

                        graphics.fill(
                            right - 2,
                            warningY + row,
                            right - 1,
                            warningY + row + 1,
                            GRAY_BORDER
                        );

                        // Dark center
                        graphics.fill(
                            left + 2,
                            warningY + row,
                            right - 2,
                            warningY + row + 1,
                            DARK_BACKGROUND
                        );
                    }
                }
            }

            // White warning text
            graphics.text(
                minecraft.font,
                warningText,
                warningX + 6,
                warningY + 5,
                WHITE,
                false
            );
        }
    }
                          }
