package thealmightylootius.traitchanger.network;

import java.util.ArrayList;
import necesse.engine.network.NetworkPacket;
import necesse.engine.network.Packet;
import necesse.engine.network.PacketReader;
import necesse.engine.network.PacketWriter;
import necesse.engine.network.server.Server;
import necesse.engine.network.server.ServerClient;
import necesse.engine.registries.SettlerPersonalityRegistry;
import necesse.entity.mobs.friendly.human.HumanMob;
import thealmightylootius.traitchanger.util.BoostedSettler;
import necesse.level.maps.levelData.settlementData.LevelSettler;
import necesse.level.maps.levelData.settlementData.ServerSettlementData;
import necesse.level.maps.levelData.settlementData.settler.SettlerMob;
import necesse.level.maps.levelData.settlementData.settler.personalities.SettlerPersonality;
import necesse.engine.world.worldData.SettlementsWorldData;

public class PacketRequestTraitSync extends Packet {
    private final int settlementUniqueID;

    public PacketRequestTraitSync(byte[] data) {
        super(data);
        PacketReader reader = new PacketReader(this);
        this.settlementUniqueID = reader.getNextInt();
    }

    public PacketRequestTraitSync(int settlementUniqueID) {
        this.settlementUniqueID = settlementUniqueID;
        PacketWriter writer = new PacketWriter(this);
        writer.putNextInt(this.settlementUniqueID);
    }

    public void processServer(NetworkPacket packet, Server server, ServerClient client) {
        if (server == null || client == null) return;
        ServerSettlementData serverData = SettlementsWorldData.getSettlementsData(server).getOrLoadServerData(this.settlementUniqueID);
        if (serverData == null || !serverData.networkData.doesClientHaveAccess(client)) return;

        ArrayList<NetworkSettlerTraits> settlers = new ArrayList<>();
        for (LevelSettler levelSettler : serverData.getSettlers()) {
            SettlerMob settlerMob = levelSettler.getMob();
            if (!(settlerMob instanceof HumanMob)) continue;
            HumanMob humanMob = (HumanMob) settlerMob;
            ArrayList<NetworkTraitInfo> traits = new ArrayList<>();
            for (SettlerPersonality p : humanMob.getPersonalities()) {
                traits.add(new NetworkTraitInfo(p.getStringID(), p.getName().translate(), p.isBonusPerk()));
            }
            settlers.add(new NetworkSettlerTraits(levelSettler.mobUniqueID, humanMob.getSettlerName(), traits, BoostedSettler.extraSlots(humanMob)));
        }
        client.sendPacket(new PacketTraitSyncUpdate(this.settlementUniqueID, settlers));
    }
}