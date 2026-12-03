package thealmightylootius.traitchanger.ui;

import java.awt.Color;
import java.awt.Rectangle;
import java.util.List;
import necesse.engine.gameLoop.tickManager.TickManager;
import necesse.engine.input.InputEvent;
import necesse.engine.input.controller.ControllerEvent;
import necesse.entity.mobs.PlayerMob;
import necesse.gfx.Renderer;
import necesse.gfx.drawOptions.texture.SharedTextureDrawOptions;
import necesse.gfx.forms.components.FormComponent;
import necesse.gfx.forms.controller.ControllerFocus;
import necesse.gfx.forms.controller.ControllerNavigationHandler;

public class HoverRow extends FormComponent {
    // Warm, low-saturation tones closer to the vanilla settlement UI than flat grey.
    // Exact vanilla hex values weren't available to cross-check against your assets —
    // tweak these three if they don't sit right next to the base game's panels.
    protected static final Color PANEL_BORDER = new Color(20, 14, 10, 180);
    protected static final Color PANEL_BORDER_HOVER = new Color(214, 178, 92, 220); // gold accent on hover
    // Blue accent so "selected" reads as distinctly different from "hovered" gold.
    protected static final Color PANEL_BORDER_SELECTED = new Color(92, 168, 214, 230);

    private final Rectangle bounds;
    private final Color baseColor;
    private final Color hoverColor;
    private boolean hovered;
    private boolean enabled = true;
    private boolean selected;

    public HoverRow(int x, int y, int width, int height, Color baseColor, Color hoverColor) {
        this.bounds = new Rectangle(x, y, width, height);
        this.baseColor = baseColor;
        this.hoverColor = hoverColor;
        this.canBePutOnTopByClick = false;
    }

    public void setEnabled(boolean enabled) {
        this.enabled = enabled;
    }

    public boolean isEnabled() {
        return this.enabled;
    }

    public boolean isHovered() {
        return this.hovered;
    }

    public void setHovered(boolean hovered) {
        this.hovered = hovered;
    }

    public void setSelected(boolean selected) {
        this.selected = selected;
    }

    public boolean isSelected() {
        return this.selected;
    }

    public void handleInputEvent(InputEvent event, TickManager tickManager, PlayerMob playerMob) {
        if (event != null) {
            this.hovered = this.isMouseOver(event);
        }
    }

    public void handleControllerEvent(ControllerEvent event, TickManager tickManager, PlayerMob playerMob) {
    }

    public void addNextControllerFocus(List<ControllerFocus> list, int x, int y, ControllerNavigationHandler nav, Rectangle bounds, boolean reverse) {
    }

    public void draw(TickManager tickManager, PlayerMob playerMob, Rectangle renderBox) {
        Rectangle box = this.getBoundingBox();
        boolean showHover = this.hovered && this.enabled;
        boolean showSelected = this.selected && this.enabled;

        Color fill;
        if (showHover) {
            fill = this.hoverColor;
        } else if (showSelected) {
            // Halfway between base and hover so a selected-but-not-hovered row
            // still reads clearly against the rest of the list.
            fill = mix(this.baseColor, this.hoverColor, 0.5f);
        } else {
            fill = this.baseColor;
        }

        if (!this.enabled) {
            // Dim disabled rows (e.g. already-owned, unaffordable, or restricted
            // traits) instead of hiding them, so the layout stays predictable.
            fill = new Color(fill.getRed() / 2, fill.getGreen() / 2, fill.getBlue() / 2, fill.getAlpha());
        }

        Color border = showHover ? PANEL_BORDER_HOVER : (showSelected ? PANEL_BORDER_SELECTED : PANEL_BORDER);

        SharedTextureDrawOptions options = new SharedTextureDrawOptions(Renderer.getQuadTexture());
        options.addFull().size(box.width, box.height)
            .color((float) fill.getRed() / 255.0f, (float) fill.getGreen() / 255.0f, (float) fill.getBlue() / 255.0f, (float) fill.getAlpha() / 255.0f)
            .pos(box.x, box.y);
        // 1px border strips, top/bottom/left/right, to fake a panel outline without a texture asset.
        options.addFull().size(box.width, 1).color((float) border.getRed() / 255.0f, (float) border.getGreen() / 255.0f, (float) border.getBlue() / 255.0f, (float) border.getAlpha() / 255.0f).pos(box.x, box.y);
        options.addFull().size(box.width, 1).color((float) border.getRed() / 255.0f, (float) border.getGreen() / 255.0f, (float) border.getBlue() / 255.0f, (float) border.getAlpha() / 255.0f).pos(box.x, box.y + box.height - 1);
        options.addFull().size(1, box.height).color((float) border.getRed() / 255.0f, (float) border.getGreen() / 255.0f, (float) border.getBlue() / 255.0f, (float) border.getAlpha() / 255.0f).pos(box.x, box.y);
        options.addFull().size(1, box.height).color((float) border.getRed() / 255.0f, (float) border.getGreen() / 255.0f, (float) border.getBlue() / 255.0f, (float) border.getAlpha() / 255.0f).pos(box.x + box.width - 1, box.y);
        options.draw();
    }

    private static Color mix(Color a, Color b, float t) {
        int r = (int) (a.getRed() + (b.getRed() - a.getRed()) * t);
        int g = (int) (a.getGreen() + (b.getGreen() - a.getGreen()) * t);
        int bl = (int) (a.getBlue() + (b.getBlue() - a.getBlue()) * t);
        int al = (int) (a.getAlpha() + (b.getAlpha() - a.getAlpha()) * t);
        return new Color(r, g, bl, al);
    }

    public List<Rectangle> getHitboxes() {
        return HoverRow.singleBox((Rectangle)this.bounds);
    }

    public Rectangle getBoundingBox() {
        return new Rectangle(this.bounds);
    }
}