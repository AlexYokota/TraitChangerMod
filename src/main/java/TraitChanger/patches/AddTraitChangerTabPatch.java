package thealmightylootius.traitchanger.patches;

import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.LinkedList;
import necesse.engine.modLoader.annotations.ModMethodPatch;
import necesse.gfx.forms.FormSwitcher;
import necesse.gfx.forms.components.FormComponent;
import necesse.gfx.forms.presets.containerComponent.settlement.SettlementContainerForm;
import necesse.inventory.container.settlement.SettlementContainer;
import net.bytebuddy.asm.Advice;
import thealmightylootius.traitchanger.ui.TraitChangerForm;

@ModMethodPatch(target = SettlementContainerForm.class, name = "init", arguments = {})
public class AddTraitChangerTabPatch {

    @Advice.OnMethodExit
    public static void addTab(@Advice.This SettlementContainerForm form) {
        doAddTab(form);
    }

    public static void doAddTab(SettlementContainerForm form) {
        try {
            TraitChangerForm traitForm = new TraitChangerForm(form.getClient(), (SettlementContainer) form.getContainer(), form);
            Field menusField = SettlementContainerForm.class.getDeclaredField("menus");
            menusField.setAccessible(true);
            ((LinkedList) menusField.get(form)).add(traitForm);
            Field switcherField = SettlementContainerForm.class.getDeclaredField("contentSwitcher");
            switcherField.setAccessible(true);
            FormSwitcher contentSwitcher = (FormSwitcher) switcherField.get(form);
            contentSwitcher.addComponent((FormComponent) traitForm, (c, active) -> traitForm.onSetCurrent(active));
            Method updateMenuBar = SettlementContainerForm.class.getDeclaredMethod("updateMenuBar", new Class[0]);
            updateMenuBar.setAccessible(true);
            updateMenuBar.invoke(form, new Object[0]);
        } catch (Exception e) {
            e.printStackTrace();
        }
    }
}