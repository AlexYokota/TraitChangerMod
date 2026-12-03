package thealmightylootius.traitchanger.ui;

import java.awt.Color;
import necesse.engine.gameLoop.tickManager.TickManager;
import necesse.engine.input.InputEvent;
import necesse.entity.mobs.PlayerMob;

public class ItemRow extends HoverRow {
    private final Runnable onClick;

    public ItemRow(int x, int y, int width, int height, Runnable onClick) {
    super(x, y, width, height, new Color(96, 78, 56, 160), new Color(132, 106, 70, 195));
    this.onClick = onClick;
}

    @Override
    public void handleInputEvent(InputEvent event, TickManager tickManager, PlayerMob playerMob) {
        super.handleInputEvent(event, tickManager, playerMob);
        if (!this.isEnabled()) return;
        if (event == null || this.onClick == null) return;
        if (!event.isMouseClickEvent() || !event.state) return;
        if (!this.isMouseOver(event)) return;
        this.onClick.run();
        event.use();
    }
}