package thealmightylootius.traitchanger.network;

import java.util.ArrayList;
import necesse.engine.GameLog;
import necesse.engine.network.NetworkPacket;
import necesse.engine.network.Packet;
import necesse.engine.network.PacketReader;
import necesse.engine.network.PacketWriter;
import necesse.engine.network.server.Server;
import necesse.engine.network.server.ServerClient;
import necesse.entity.mobs.friendly.human.HumanMob;
import necesse.level.maps.levelData.settlementData.LevelSettler;
import necesse.level.maps.levelData.settlementData.ServerSettlementData;
import necesse.level.maps.levelData.settlementData.settler.SettlerMob;
import necesse.level.maps.levelData.settlementData.settler.personalities.SettlerPersonality;
import necesse.engine.world.worldData.SettlementsWorldData;
import thealmightylootius.traitchanger.util.CoinSource;
import necesse.inventory.PlayerInventoryManager;

public class PacketRemoveTrait extends Packet {
    private final int settlementUniqueID;
    private final int mobUniqueID;
    private final int slotIndex;

    public PacketRemoveTrait(byte[] data) {
        super(data);
        PacketReader reader = new PacketReader(this);
        this.settlementUniqueID = reader.getNextInt();
        this.mobUniqueID = reader.getNextInt();
        this.slotIndex = reader.getNextInt();
    }

    public PacketRemoveTrait(int settlementUniqueID, int mobUniqueID, int slotIndex) {
        this.settlementUniqueID = settlementUniqueID;
        this.mobUniqueID = mobUniqueID;
        this.slotIndex = slotIndex;
        PacketWriter writer = new PacketWriter(this);
        writer.putNextInt(settlementUniqueID);
        writer.putNextInt(mobUniqueID);
        writer.putNextInt(slotIndex);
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

        ArrayList<SettlerPersonality> personalities = humanMob.getPersonalities();
        if (this.slotIndex < 0 || this.slotIndex >= personalities.size()) {
            GameLog.out.println("[TraitChanger] reject: invalid slotIndex " + this.slotIndex);
            return;
        }

        SettlerPersonality existing = personalities.get(this.slotIndex);
        if (PacketRequestAllTraitOptions.RESTRICTED_TRAITS.contains(existing.getStringID())) {
            GameLog.out.println("[TraitChanger] reject: \"" + existing.getStringID() + "\" is a restricted trait and cannot be removed");
            return;
        }

        int cost = PacketReassignTrait.computeRemovalCost(personalities.size());

        PlayerInventoryManager playerInv = client.playerMob.getInv();
        boolean hasCoins = CoinSource.countAvailableCoins(playerInv) >= cost;
        if (!hasCoins) {
            GameLog.out.println("[TraitChanger] reject: not enough coins (need " + cost + ")");
            return;
        }

        CoinSource.removeCoins(playerInv, cost);
        personalities.remove(this.slotIndex);
        humanMob.setPersonalities(personalities);

        GameLog.out.println("[TraitChanger] removed trait \"" + existing.getStringID() + "\" from settler mobUniqueID=" + this.mobUniqueID + " for " + cost + " coins");

        if (humanMob.getServer() != null) {
            humanMob.getServer().network.sendToClientsWithEntity(new PacketHumanPersonalityUpdate(humanMob), humanMob);
        }
        new PacketRequestTraitSync(this.settlementUniqueID).processServer(packet, server, client); // push fresh snapshot back
    }
}