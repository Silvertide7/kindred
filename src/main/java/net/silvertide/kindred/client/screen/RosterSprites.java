package net.silvertide.kindred.client.screen;

import com.mojang.blaze3d.systems.RenderSystem;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.silvertide.kindred.Kindred;

public final class RosterSprites {
    private RosterSprites() {}

    public static final ResourceLocation PANEL = rosterSprite("panel");
    public static final ResourceLocation SEPARATOR = rosterSprite("separator");
    public static final ResourceLocation ROW = rosterSprite("row");
    public static final ResourceLocation ROW_HIGHLIGHTED = rosterSprite("row_highlighted");
    public static final ResourceLocation ROW_SELECTED = rosterSprite("row_selected");
    public static final ResourceLocation STAR_ACTIVE = rosterSprite("star_active");
    public static final ResourceLocation STAR_INACTIVE = rosterSprite("star_inactive");
    public static final ResourceLocation CHECKBOX = rosterSprite("checkbox");
    public static final ResourceLocation CHECKBOX_HIGHLIGHTED = rosterSprite("checkbox_highlighted");
    public static final ResourceLocation CHECKBOX_SELECTED = rosterSprite("checkbox_selected");
    public static final ResourceLocation CHECKBOX_SELECTED_HIGHLIGHTED = rosterSprite("checkbox_selected_highlighted");
    public static final ResourceLocation BUTTON_ACCENT_ACTIVE = rosterSprite("button_accent_active");
    public static final ResourceLocation BUTTON_ACCENT_BREAK = rosterSprite("button_accent_break");
    public static final ResourceLocation BUTTON_HOLD_PROGRESS = rosterSprite("button_hold_progress");
    private static final ResourceLocation COOLDOWN_SWEEP = rosterSprite("cooldown_sweep");

    public static final int STAR_SIZE = 5;
    private static final int COOLDOWN_SWEEP_FRAME_SIZE = 11;
    private static final int COOLDOWN_SWEEP_FRAMES_PER_ROW = 8;
    private static final int COOLDOWN_SWEEP_FRAME_COUNT = 64;
    private static final int COOLDOWN_SWEEP_SHEET_SIZE = COOLDOWN_SWEEP_FRAME_SIZE * COOLDOWN_SWEEP_FRAMES_PER_ROW;

    private static ResourceLocation rosterSprite(String name) {
        return ResourceLocation.fromNamespaceAndPath(Kindred.MODID, "roster/" + name);
    }

    public static void draw(GuiGraphics graphics, ResourceLocation sprite, int x, int y, int w, int h) {
        RenderSystem.enableBlend();
        graphics.blitSprite(sprite, x, y, w, h);
    }

    public static void drawCooldownSweep(GuiGraphics graphics, int centerX, int centerY, float remainingFraction) {
        int frame = Mth.clamp(Mth.ceil(remainingFraction * COOLDOWN_SWEEP_FRAME_COUNT), 1, COOLDOWN_SWEEP_FRAME_COUNT) - 1;
        RenderSystem.enableBlend();
        graphics.blitSprite(COOLDOWN_SWEEP, COOLDOWN_SWEEP_SHEET_SIZE, COOLDOWN_SWEEP_SHEET_SIZE,
                frame % COOLDOWN_SWEEP_FRAMES_PER_ROW * COOLDOWN_SWEEP_FRAME_SIZE,
                frame / COOLDOWN_SWEEP_FRAMES_PER_ROW * COOLDOWN_SWEEP_FRAME_SIZE,
                centerX - COOLDOWN_SWEEP_FRAME_SIZE / 2, centerY - COOLDOWN_SWEEP_FRAME_SIZE / 2,
                COOLDOWN_SWEEP_FRAME_SIZE, COOLDOWN_SWEEP_FRAME_SIZE);
    }
}
