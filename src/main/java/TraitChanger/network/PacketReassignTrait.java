package thealmightylootius.traitchanger.network;

import java.util.ArrayList;
import necesse.engine.GameLog;
import necesse.engine.network.NetworkPacket;
import necesse.engine.network.Packet;
import necesse.engine.network.PacketReader;
import necesse.engine.network.PacketWriter;
import necesse.engine.network.server.Server;
import necesse.engine.network.server.ServerClient;
import necesse.engine.registries.ItemRegistry;
import necesse.engine.registries.SettlerPersonalityRegistry;
import necesse.entity.mobs.friendly.human.HumanMob;
import necesse.level.maps.levelData.settlementData.LevelSettler;
import necesse.level.maps.levelData.settlementData.ServerSettlementData;
import necesse.level.maps.levelData.settlementData.settler.SettlerMob;
import necesse.level.maps.levelData.settlementData.settler.personalities.SettlerPersonality;
import necesse.engine.world.worldData.SettlementsWorldData;
import thealmightylootius.traitchanger.config.TraitChangerConfig;
import thealmightylootius.traitchanger.util.BoostedSettler;
import thealmightylootius.traitchanger.util.CoinSource;
import thealmightylootius.traitchanger.util.TraitCaps;
import necesse.inventory.PlayerInventoryManager;

public class PacketReassignTrait extends Packet {
    public static final int MAX_REGULAR_TRAITS = TraitCaps.BASE_REGULAR;
    public static final int MAX_BONUS_TRAITS = TraitCaps.BASE_BONUS;

    private static final int COST_BASE = 15625; // 1.5625 * 10000
    private static final int MAJOR_COST_MULTIPLIER = 2;

    private final int settlementUniqueID;
    private final int mobUniqueID;
    private final int slotIndex;
    private final String newPersonalityStringID;

    public PacketReassignTrait(byte[] data) {
        super(data);
        PacketReader reader = new PacketReader(this);
        this.settlementUniqueID = reader.getNextInt();
        this.mobUniqueID = reader.getNextInt();
        this.slotIndex = reader.getNextInt();
        this.newPersonalityStringID = reader.getNextString();
    }

    public PacketReassignTrait(int settlementUniqueID, int mobUniqueID, int slotIndex, String newPersonalityStringID) {
        this.settlementUniqueID = settlementUniqueID;
        this.mobUniqueID = mobUniqueID;
        this.slotIndex = slotIndex;
        this.newPersonalityStringID = newPersonalityStringID;
        PacketWriter writer = new PacketWriter(this);
        writer.putNextInt(settlementUniqueID);
        writer.putNextInt(mobUniqueID);
        writer.putNextInt(slotIndex);
        writer.putNextString(newPersonalityStringID);
    }

    /**
     * Cost to add/reassign a trait, based on how many traits the settler currently
     * holds (before this change) and whether the new trait is a major (bonus) perk.
     * Same formula whether adding a new slot or replacing an existing one — the
     * settler's current trait count doesn't change either way.
     *
     * TraitChangerConfig.costMultiplier replaces what used to be a hardcoded /2;
     * default 0.5 reproduces the original numbers exactly (6 owned, minor ->
     * 1,000,000. 6 owned, major -> 2,000,000. 7 owned (full), major -> 4,000,000).
     */
    public static int computeCost(int currentTraitCount, boolean isBonusPerk) {
        double cost = COST_BASE * Math.pow(2, currentTraitCount) * (isBonusPerk ? MAJOR_COST_MULTIPLIER : 1) * TraitChangerConfig.costMultiplier;
        return (int) Math.round(cost);
    }

    /**
     * Cost to remove a trait outright (no replacement) — half of what a minor
     * trait would currently cost to add, at the settler's present trait count.
     * Uses computeCost's own minor-trait math so it stays proportional if
     * TraitChangerConfig.costMultiplier changes, rather than duplicating the
     * formula here.
     */
    public static int computeRemovalCost(int currentTraitCount) {
        return (int) Math.round(computeCost(currentTraitCount, false) / 2.0);
    }

    public void processServer(NetworkPacket packet, Server server, ServerClient client) {
        if (server == null || client == null) return;
        ServerSettlementData serverData = SettlementsWorldData.getSettlementsData(server).getOrLoadServerData(this.settlementUniqueID);
        if (serverData == null || !serverData.networkData.doesClientHaveAccess(client)) {
            GameLog.out.println("[TraitChanger] reject: no settlement access");
            return;
        }

        LevelSettler levelSettler = serverData.getSettler(this.mobUniqueID);
        if (levelSettler == null) {
            GameLog.out.println("[TraitChanger] reject: settler not found (mobUniqueID=" + this.mobUniqueID + ")");
            return;
        }

        SettlerMob settlerMob = levelSettler.getMob();
        if (!(settlerMob instanceof HumanMob)) {
            GameLog.out.println("[TraitChanger] reject: settler mob is not a HumanMob");
            return;
        }
        HumanMob humanMob = (HumanMob) settlerMob;

        int newID = SettlerPersonalityRegistry.getSettlerPersonalityID(this.newPersonalityStringID);
        if (newID == -1) {
            GameLog.out.println("[TraitChanger] reject: unknown personality stringID \"" + this.newPersonalityStringID + "\"");
            return;
        }

        ArrayList<SettlerPersonality> personalities = humanMob.getPersonalities();
        for (SettlerPersonality p : personalities) {
            if (p.getStringID().equals(this.newPersonalityStringID)) {
                GameLog.out.println("[TraitChanger] reject: settler already has trait \"" + this.newPersonalityStringID + "\"");
                return;
            }
        }

        boolean isBonus = SettlerPersonalityRegistry.isBonusPerk(newID);
        int bonusCount = 0, regularCount = 0;
        for (SettlerPersonality p : personalities) {
            if (p.isBonusPerk()) bonusCount++; else regularCount++;
        }
        int extraSlots = BoostedSettler.extraSlots(humanMob);

        if (this.slotIndex == -1) {
            if (!TraitCaps.isChangeAllowed(regularCount, bonusCount, regularCount + (isBonus ? 0 : 1), bonusCount + (isBonus ? 1 : 0), extraSlots)) {
                GameLog.out.println("[TraitChanger] reject: trait slot cap reached (bonus=" + bonusCount + ", regular=" + regularCount + ")");
                return;
            }
        } else if (this.slotIndex < 0 || this.slotIndex >= personalities.size()) {
            GameLog.out.println("[TraitChanger] reject: invalid slotIndex " + this.slotIndex);
            return;
        } else {
    SettlerPersonality existing = personalities.get(this.slotIndex);

    if (PacketRequestAllTraitOptions.RESTRICTED_TRAITS.contains(existing.getStringID())) {
        GameLog.out.println("[TraitChanger] reject: \"" + existing.getStringID() + "\" is a restricted trait and cannot be removed");
        return;
    }

    // Replacing an existing slot — only block if the swap would push the
    // relevant type (bonus/regular) over its cap.
    boolean existingIsBonus = existing.isBonusPerk();
            if (isBonus != existingIsBonus) {
                int swappedRegular = regularCount + (isBonus ? -1 : 1);
                int swappedBonus = bonusCount + (isBonus ? 1 : -1);
                if (!TraitCaps.isChangeAllowed(regularCount, bonusCount, swappedRegular, swappedBonus, extraSlots)) {
                    GameLog.out.println("[TraitChanger] reject: swap would exceed trait cap");
                    return;
                }
            }
        }

        int cost = computeCost(personalities.size(), isBonus);

        PlayerInventoryManager playerInv = client.playerMob.getInv();
boolean hasCoins = CoinSource.countAvailableCoins(playerInv) >= cost;
if (!hasCoins) {
    GameLog.out.println("[TraitChanger] reject: not enough coins (need " + cost + ")");
    return;
}

CoinSource.removeCoins(playerInv, cost);

        SettlerPersonality newPersonality = SettlerPersonalityRegistry.getNewSettlerPersonality(newID, humanMob);
        if (this.slotIndex == -1) {
            personalities.add(newPersonality);
        } else {
            personalities.set(this.slotIndex, newPersonality);
        }
        humanMob.setPersonalities(personalities);

        GameLog.out.println("[TraitChanger] reassigned trait \"" + this.newPersonalityStringID + "\" to settler mobUniqueID=" + this.mobUniqueID + " for " + cost + " coins");

        if (humanMob.getServer() != null) {
            humanMob.getServer().network.sendToClientsWithEntity(new PacketHumanPersonalityUpdate(humanMob), humanMob);
        }
        new PacketRequestTraitSync(this.settlementUniqueID).processServer(packet, server, client); // push fresh snapshot back
    }
}