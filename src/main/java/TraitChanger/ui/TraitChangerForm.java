package thealmightylootius.traitchanger.ui;

import java.awt.Rectangle;
import java.util.ArrayList;
import java.util.HashSet;
import necesse.engine.gameLoop.tickManager.TickManager;
import necesse.engine.localization.message.GameMessage;
import necesse.engine.localization.message.StaticMessage;
import necesse.engine.network.client.Client;
import necesse.engine.window.GameWindow;
import necesse.entity.mobs.PlayerMob;
import necesse.gfx.PlayerSprite;
import necesse.gfx.forms.ContainerComponent;
import necesse.gfx.forms.Form;
import necesse.gfx.forms.FormSwitcher;
import necesse.gfx.forms.components.FormContentBox;
import necesse.gfx.forms.components.FormCustomDraw;
import necesse.gfx.forms.components.FormFlow;
import necesse.gfx.forms.components.localComponents.FormLocalLabel;
import necesse.gfx.forms.presets.containerComponent.settlement.SettlementContainerForm;
import necesse.gfx.forms.presets.containerComponent.settlement.SettlementSubForm;
import necesse.gfx.gameFont.FontOptions;
import necesse.inventory.container.settlement.SettlementContainer;
import necesse.inventory.container.settlement.data.SettlementSettlerData;
import thealmightylootius.traitchanger.network.NetworkSettlerTraits;
import thealmightylootius.traitchanger.network.NetworkTraitInfo;
import thealmightylootius.traitchanger.network.PacketReassignTrait;
import thealmightylootius.traitchanger.network.PacketRemoveTrait;
import thealmightylootius.traitchanger.network.PacketRequestAllTraitOptions;
import thealmightylootius.traitchanger.network.PacketRequestTraitSync;
import thealmightylootius.traitchanger.util.CoinSource;
import thealmightylootius.traitchanger.util.TraitCaps;

public class TraitChangerForm extends FormSwitcher implements SettlementSubForm {
    private static TraitChangerForm openInstance;
    private static ArrayList<NetworkTraitInfo> allTraitOptions = new ArrayList<>();

    // Warm gold / red text tones — pulled to roughly match the accent colors other
    // Necesse UI mods use for "good"/"bad" state text (see SettlementInspectorColors'
    // positiveValue / negativeValue fields if you want to cross-check against a
    // GameInterfaceStyle-aware palette instead of hardcoding these). Only used for
    // per-trait coin cost now — tune brightness here if it's still hard to read
    // against your panel background.
    private static final int[] GOLD_RGB = {255, 221, 120};
    private static final int[] RED_RGB = {255, 90, 80};

    private final Client client;
    private final SettlementContainer container;
    private final SettlementContainerForm containerForm;
    private final Form mainForm;
    private final FormContentBox statsContent;
    private final FormContentBox settlerListContent;
    private final FormContentBox traitListContent;

    private ArrayList<NetworkSettlerTraits> settlers = new ArrayList<>();
    private int selectedMobUniqueID = -1;
    private int selectedSlotIndex = -1; // -1 = adding a new trait
    private boolean showingPicker = false;

    public TraitChangerForm(Client client, SettlementContainer container, SettlementContainerForm containerForm) {
        this.client = client;
        this.container = container;
        this.containerForm = containerForm;
        // Roughly 2x the original footprint, and the list boxes now claim almost
        // all of it — mainForm's height is snapped to the flow below instead of
        // being left at a fixed value, so there's no leftover dead panel space
        // regardless of how tall the lists end up being.
        this.mainForm = (Form) this.addComponent(new Form("traitChangerRoot", 900, 300));

        FormFlow flow = new FormFlow(4);
        this.mainForm.addComponent(new FormLocalLabel(new StaticMessage("Trait Changer"), new FontOptions(22), -1, 10, flow.next(32)));

        // Stats/cost row sits directly under the title, above the two list boxes.
        this.statsContent = (FormContentBox) this.mainForm.addComponent(new FormContentBox(0, flow.next(24), this.mainForm.getWidth(), 24));
        int listsY = flow.next(480);
        this.settlerListContent = (FormContentBox) this.mainForm.addComponent(new FormContentBox(0, listsY, 260, 480));
        this.traitListContent = (FormContentBox) this.mainForm.addComponent(new FormContentBox(270, listsY, this.mainForm.getWidth() - 270, 480));
        this.mainForm.setHeight(flow.next());
        this.refreshStats();

        // Center mainForm in the inventory/container area, same mechanism vanilla
        // container forms use — see onWindowResized below for the ongoing hook.
        ContainerComponent.setPosInventory(this.mainForm);

        this.requestSync();
        this.client.network.sendPacket(new PacketRequestAllTraitOptions());
    }

    @Override
    public void onWindowResized(GameWindow window) {
        super.onWindowResized(window);
        ContainerComponent.setPosInventory(this.mainForm);
    }

    private void requestSync() {
        openInstance = this;
        this.client.network.sendPacket(new PacketRequestTraitSync(this.container.getSettlementUniqueID()));
    }

    public static void applySync(int settlementUniqueID, ArrayList<NetworkSettlerTraits> settlers) {
        if (openInstance == null) return;
        openInstance.settlers = settlers;
        openInstance.rebuildSettlerList();
        openInstance.rebuildTraitList();
    }

    public static void applyAllTraitOptions(ArrayList<NetworkTraitInfo> traits) {
        allTraitOptions = traits;
        if (openInstance != null) openInstance.rebuildTraitList();
    }

    /**
     * Settler rows mirror vanilla's own "Settlers (N)" list visually — portrait,
     * name, profession (data.settler.getGenericMobName(), e.g. "Farmer") — but the
     * portrait is drawn with a plain FormCustomDraw instead of FormSettlerDataIcon,
     * since FormSettlerDataIcon bakes in its own onClicked that toggles vanilla's
     * selectedSettlers (opening the settler's own command panel and closing this
     * one) and only covers its own 32x32 box.
     *
     * SelectRow is the only thing that handles clicks, and is added LAST (after
     * the portrait/labels) so it's topmost for hit-testing across the whole row —
     * clicks land on it even over the portrait or text, since it's checked before
     * components added earlier. Its own draw() only paints thin corner brackets
     * when hovered/selected, not a filled rectangle, so it doesn't visually cover
     * anything despite being drawn on top.
     */
    private void rebuildSettlerList() {
        this.settlerListContent.clearComponents();
        FormFlow flow = new FormFlow(3);
        int rowWidth = this.settlerListContent.getWidth() - this.settlerListContent.getScrollBarWidth();
        int rowHeight = 40;

        for (NetworkSettlerTraits s : this.settlers) {
            final int mobUniqueID = s.mobUniqueID;
            int y = flow.next(rowHeight);
            boolean selected = mobUniqueID == this.selectedMobUniqueID;

            final SettlementSettlerData data = this.containerForm.dataManager.getSettler(mobUniqueID);
            if (data != null) {
                this.settlerListContent.addComponent(new FormCustomDraw(4, y + 4, 32, 32) {
                    @Override
                    public void draw(TickManager tickManager, PlayerMob perspective, Rectangle renderBox) {
                        PlayerSprite.drawInForms((drawX, drawY) -> data.getIconDrawOptions(TraitChangerForm.this.client.getLevel(), 32, drawX, drawY).draw(), this.getX(), this.getY());
                    }
                });
                this.settlerListContent.addComponent(new FormLocalLabel(new StaticMessage(s.settlerName), new FontOptions(14), -1, 42, y + 4));
                String job = data.settler.getGenericMobName();
                this.settlerListContent.addComponent(new FormLocalLabel(new StaticMessage(job), new FontOptions(12).alphaf(0.7f), -1, 42, y + 22));
            } else {
                // Settler data hasn't synced from the server yet — fall back to the
                // name-only text we already have from our own trait-sync packet.
                this.settlerListContent.addComponent(new FormLocalLabel(new StaticMessage(s.settlerName), new FontOptions(14), -1, 8, y + rowHeight / 2 - 7));
            }

            SelectRow row = new SelectRow(0, y, rowWidth, rowHeight, () -> {
                this.selectedMobUniqueID = mobUniqueID;
                this.selectedSlotIndex = -1;
                this.showingPicker = false;
                this.rebuildTraitList();
                this.rebuildSettlerList(); // refresh so the highlight moves to the new selection
            });
            row.setSelected(selected);
            this.settlerListContent.addComponent(row);
        }
        int contentHeight = Math.max(flow.next(), this.settlerListContent.getHeight());
        this.settlerListContent.setContentBox(new Rectangle(0, 0, this.settlerListContent.getWidth(), contentHeight));
    }

    private NetworkSettlerTraits getSelectedSettler() {
        for (NetworkSettlerTraits s : this.settlers) if (s.mobUniqueID == this.selectedMobUniqueID) return s;
        return null;
    }

    private String labelFor(NetworkTraitInfo trait) {
        return (trait.isBonusPerk ? "(*) " : "    ") + trait.displayName;
    }

    /** How many coins the player is currently carrying. Mirrors the check PacketReassignTrait does server-side. */
    /** Coins available to spend, counting both loose coins and any coin pouches. Mirrors the check PacketReassignTrait does server-side. */
	private int getPlayerCoinCount() {
    if (this.client == null || this.client.getPlayer() == null) return 0;
    return CoinSource.countAvailableCoins(this.client.getPlayer().getInv());
	}

    private int[] countMajorMinor(NetworkSettlerTraits settler) {
        int major = 0, minor = 0;
        for (NetworkTraitInfo t : settler.traits) {
            if (t.isBonusPerk) major++; else minor++;
        }
        return new int[] { major, minor };
    }

    /**
     * Shows only the Major/Minor slot counts now — per-trait cost is shown on each
     * row in the picker instead, since major vs. minor traits cost differently.
     */
    private void refreshStats() {
        this.statsContent.clearComponents();

        NetworkSettlerTraits settler = this.getSelectedSettler();
        int major = 0, minor = 0, extraSlots = 0;
        if (settler != null) {
            int[] counts = this.countMajorMinor(settler);
            major = counts[0];
            minor = counts[1];
            extraSlots = settler.extraSlots;
        }

        String text = String.format("Major (%d/%d)    Minor (%d/%d)",
            major, TraitCaps.maxBonus(minor, major, extraSlots),
            minor, TraitCaps.maxRegular(minor, major, extraSlots));
        if (TraitCaps.overCap(minor, major) < extraSlots) {
            text += "    +1 either";
        }

        // Plain black — this line is no longer a cost indicator, so it doesn't need
        // the gold/red treatment.
        FontOptions font = new FontOptions(14).color(0, 0, 0);
        this.statsContent.addComponent(new FormLocalLabel(new StaticMessage(text), font, -1, 0, 2));
    }

    private void rebuildTraitList() {
        this.traitListContent.clearComponents();
        this.refreshStats();
        NetworkSettlerTraits settler = this.getSelectedSettler();
        if (settler == null) return;

        int[] counts = this.countMajorMinor(settler);
        int majorCount = counts[0], minorCount = counts[1];
        int totalCount = settler.traits.size();
        int playerCoins = this.getPlayerCoinCount();

        FormFlow flow = new FormFlow(3);
        int rowWidth = this.traitListContent.getWidth() - this.traitListContent.getScrollBarWidth();

        if (this.showingPicker) {
            // If we're replacing an existing slot, swapping to the SAME type never
            // changes the major/minor counts, so it's always allowed regardless of
            // caps. Only a type-changing swap (or a fresh add) needs to respect the
            // cap of the new trait's type.
            Boolean replacingIsBonus = null;
            if (this.selectedSlotIndex != -1 && this.selectedSlotIndex < settler.traits.size()) {
                replacingIsBonus = settler.traits.get(this.selectedSlotIndex).isBonusPerk;
            }

            HashSet<String> owned = new HashSet<>();
            for (NetworkTraitInfo t : settler.traits) owned.add(t.stringID);

            for (NetworkTraitInfo option : allTraitOptions) {
                if (owned.contains(option.stringID)) continue;

                boolean sameTypeAsSlotBeingReplaced = replacingIsBonus != null && replacingIsBonus == option.isBonusPerk;
                if (!sameTypeAsSlotBeingReplaced) {
                    int resultingMinor = minorCount + (option.isBonusPerk ? 0 : 1) - (replacingIsBonus != null && !replacingIsBonus ? 1 : 0);
                    int resultingMajor = majorCount + (option.isBonusPerk ? 1 : 0) - (replacingIsBonus != null && replacingIsBonus ? 1 : 0);
                    if (!TraitCaps.isChangeAllowed(minorCount, majorCount, resultingMinor, resultingMajor, settler.extraSlots)) continue;
                }

                int cost = PacketReassignTrait.computeCost(totalCount, option.isBonusPerk);
                boolean afford = playerCoins >= cost;

                int[] rgb = afford ? GOLD_RGB : RED_RGB;
                FontOptions costFont = new FontOptions(14).color(rgb[0], rgb[1], rgb[2]).outline();
                String costText = String.format("%,d coin%s", cost, cost == 1 ? "" : "s");

                TraitRowButton row = new TraitRowButton(0, flow.next(28), rowWidth, this.labelFor(option), new FontOptions(14).color(0, 0, 0), costText, costFont);
                row.setActive(afford);
                row.onClicked(e -> {
                    this.confirmReassign(option.stringID);
                    this.showingPicker = false;
                });
                this.traitListContent.addComponent(row);
            }

            // Only offered when replacing an existing slot (selectedSlotIndex != -1) —
            // there's nothing to remove when this picker was opened via "+ Add New
            // Trait". Restricted traits never reach this picker in the first place
            // (their row in the non-picker list has no onClicked at all), so no
            // extra restricted-trait check is needed here.
            if (this.selectedSlotIndex != -1) {
                int removalCost = PacketReassignTrait.computeRemovalCost(totalCount);
                boolean affordRemoval = playerCoins >= removalCost;
                int[] removalRgb = affordRemoval ? GOLD_RGB : RED_RGB;
                FontOptions removalCostFont = new FontOptions(14).color(removalRgb[0], removalRgb[1], removalRgb[2]).outline();
                String removalCostText = String.format("%,d coin%s", removalCost, removalCost == 1 ? "" : "s");

                TraitRowButton removeRow = new TraitRowButton(0, flow.next(28), rowWidth, "Remove Trait", new FontOptions(14).color(0, 0, 0), removalCostText, removalCostFont);
                removeRow.setActive(affordRemoval);
                removeRow.onClicked(e -> {
                    this.confirmRemove();
                    this.showingPicker = false;
                });
                this.traitListContent.addComponent(removeRow);
            }
        } else {
            int slot = 0;
            for (NetworkTraitInfo trait : settler.traits) {
                final int thisSlot = slot++;
                boolean restricted = PacketRequestAllTraitOptions.RESTRICTED_TRAITS.contains(trait.stringID);

                TraitRowButton row = new TraitRowButton(0, flow.next(28), rowWidth, this.labelFor(trait), new FontOptions(14).color(0, 0, 0));
                row.setActive(!restricted);
                if (!restricted) {
                    row.onClicked(e -> {
                        this.selectedSlotIndex = thisSlot;
                        this.showingPicker = true;
                        this.rebuildTraitList();
                    });
                }
                this.traitListContent.addComponent(row);
            }

            boolean bothCapped = !TraitCaps.isChangeAllowed(minorCount, majorCount, minorCount + 1, majorCount, settler.extraSlots)
                && !TraitCaps.isChangeAllowed(minorCount, majorCount, minorCount, majorCount + 1, settler.extraSlots);
            if (!bothCapped) {
                TraitRowButton addRow = new TraitRowButton(0, flow.next(28), rowWidth, "+ Add New Trait", new FontOptions(14).color(0, 0, 0));
                addRow.onClicked(e -> {
                    this.selectedSlotIndex = -1;
                    this.showingPicker = true;
                    this.rebuildTraitList();
                });
                this.traitListContent.addComponent(addRow);
            }
        }

        int contentHeight = Math.max(flow.next(), this.traitListContent.getHeight());
        this.traitListContent.setContentBox(new Rectangle(0, 0, this.traitListContent.getWidth(), contentHeight));
    }

    private void confirmReassign(String newTraitStringID) {
        if (this.selectedMobUniqueID == -1) return;
        this.client.network.sendPacket(new PacketReassignTrait(
            this.container.getSettlementUniqueID(), this.selectedMobUniqueID, this.selectedSlotIndex, newTraitStringID));
    }

    private void confirmRemove() {
        if (this.selectedMobUniqueID == -1 || this.selectedSlotIndex == -1) return;
        this.client.network.sendPacket(new PacketRemoveTrait(
            this.container.getSettlementUniqueID(), this.selectedMobUniqueID, this.selectedSlotIndex));
    }

    public GameMessage getMenuButtonName() {
    return new StaticMessage("Trait Changer");
	}

    public String getTypeString() {
        return "traitchanger";
    }

    public void onMenuButtonClicked(FormSwitcher switcher) {
        switcher.makeCurrent(this);
    }

    public void onSetCurrent(boolean current) {
        if (current) {
            this.requestSync();
            this.makeCurrent(this.mainForm);
        }
    }
}