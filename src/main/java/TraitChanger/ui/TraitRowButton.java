package thealmightylootius.traitchanger.ui;

import necesse.gfx.forms.components.FormContentButton;
import necesse.gfx.forms.components.FormInputSize;
import necesse.gfx.gameFont.FontManager;
import necesse.gfx.gameFont.FontOptions;
import necesse.gfx.ui.ButtonColor;

public class TraitRowButton extends FormContentButton {
    private final String label;
    private final FontOptions labelFont;
    private final String costText;
    private final FontOptions costFont;

    public TraitRowButton(int x, int y, int width, String label, FontOptions labelFont) {
        this(x, y, width, label, labelFont, null, null);
    }

    public TraitRowButton(int x, int y, int width, String label, FontOptions labelFont, String costText, FontOptions costFont) {
        super(x, y, width, FormInputSize.SIZE_24, ButtonColor.BASE);
        this.label = label;
        this.labelFont = labelFont;
        this.costText = costText;
        this.costFont = costFont;
    }

    @Override
    protected void drawContent(int x, int y, int width, int height) {
        FontManager.bit.drawString(x + 8, y + height / 2 - this.labelFont.getSize() / 2, this.label, this.labelFont);
        if (this.costText != null) {
            int costWidth = FontManager.bit.getWidthCeil(this.costText, this.costFont);
            FontManager.bit.drawString(x + width - costWidth - 8, y + height / 2 - this.costFont.getSize() / 2, this.costText, this.costFont);
        }
    }
}