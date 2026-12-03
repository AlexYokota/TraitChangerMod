package thealmightylootius.traitchanger.ui;

import java.awt.Color;
import java.awt.Rectangle;
import java.util.List;
import necesse.engine.gameLoop.tickManager.TickManager;
import necesse.engine.input.InputEvent;
import necesse.engine.input.controller.ControllerEvent;
import necesse.entity.mobs.PlayerMob;
import necesse.gfx.forms.components.FormComponent;
import necesse.gfx.forms.controller.ControllerFocus;
import necesse.gfx.forms.controller.ControllerNavigationHandler;
import necesse.gfx.ui.HUD;

public class SelectRow extends FormComponent {
    private static final Color SELECTED_COLOR = new Color(255, 255, 255);
    private static final Color HOVER_COLOR = new Color(214, 178, 92);

    private final Rectangle bounds;
    private final Runnable onClick;
    private boolean selected;
    private boolean hovered;

    public SelectRow(int x, int y, int width, int height, Runnable onClick) {
        this.bounds = new Rectangle(x, y, width, height);
        this.onClick = onClick;
        this.canBePutOnTopByClick = false;
    }

    public void setSelected(boolean selected) {
        this.selected = selected;
    }

    public boolean isSelected() {
        return this.selected;
    }

    @Override
    public void handleInputEvent(InputEvent event, TickManager tickManager, PlayerMob playerMob) {
        if (event == null) return;
        this.hovered = this.isMouseOver(event);
        if (this.onClick == null) return;
        if (!event.isMouseClickEvent() || !event.state) return;
        if (!this.isMouseOver(event)) return;
        this.onClick.run();
        event.use();
    }

    @Override
    public void handleControllerEvent(ControllerEvent event, TickManager tickManager, PlayerMob playerMob) {
    }

    @Override
    public void addNextControllerFocus(List<ControllerFocus> list, int x, int y, ControllerNavigationHandler nav, Rectangle bounds, boolean reverse) {
    }

    @Override
    public void draw(TickManager tickManager, PlayerMob playerMob, Rectangle renderBox) {
        Rectangle box = this.getBoundingBox();
        if (this.selected) {
            HUD.selectBoundOptions(SELECTED_COLOR, false, box).draw();
        } else if (this.hovered) {
            HUD.selectBoundOptions(HOVER_COLOR, false, box).draw();
        }
    }

    @Override
    public List<Rectangle> getHitboxes() {
        return SelectRow.singleBox(new Rectangle(this.bounds));
    }

    @Override
    public Rectangle getBoundingBox() {
        return new Rectangle(this.bounds);
    }
}