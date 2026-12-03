package thealmightylootius.traitchanger.network;

import java.util.ArrayList;
import necesse.engine.network.NetworkPacket;
import necesse.engine.network.Packet;
import necesse.engine.network.PacketReader;
import necesse.engine.network.PacketWriter;
import necesse.engine.network.client.Client;
import necesse.engine.network.packet.PacketRequestMobData;
import necesse.engine.registries.SettlerPersonalityRegistry;
import necesse.engine.util.GameUtils;
import necesse.entity.mobs.Mob;
import necesse.entity.mobs.friendly.human.HumanMob;
import necesse.level.maps.levelData.settlementData.settler.personalities.SettlerPersonality;

public class PacketHumanPersonalityUpdate extends Packet {
    public final int mobUniqueID;
    private final PacketReader reader;

    public PacketHumanPersonalityUpdate(byte[] data) {
        super(data);
        PacketReader reader = new PacketReader(this);
        this.mobUniqueID = reader.getNextInt();
        this.reader = reader;
    }

    public PacketHumanPersonalityUpdate(HumanMob mob) {
        this.mobUniqueID = mob.getUniqueID();
        PacketWriter writer = new PacketWriter(this);
        writer.putNextInt(this.mobUniqueID);
        ArrayList<SettlerPersonality> personalities = mob.getPersonalities();
        writer.putNextShortUnsigned(personalities.size());
        for (SettlerPersonality p : personalities) {
            writer.putNextShortUnsigned(p.getIDData().getID());
            p.setupSpawnPacket(writer);
        }
        this.reader = new PacketReader(writer);
    }

    @Override
    public void processClient(NetworkPacket packet, Client client) {
        if (client.getLevel() == null) return;
        Mob mob = GameUtils.getLevelMob(this.mobUniqueID, client.getLevel());
        if (mob instanceof HumanMob) {
            HumanMob humanMob = (HumanMob) mob;
            PacketReader r = new PacketReader(this.reader);
            int count = r.getNextShortUnsigned();
            ArrayList<SettlerPersonality> newList = new ArrayList<>(count);
            for (int i = 0; i < count; i++) {
                int id = r.getNextShortUnsigned();
                SettlerPersonality p = SettlerPersonalityRegistry.getNewSettlerPersonality(id, humanMob);
                p.applySpawnPacket(r);
                newList.add(p);
            }
            humanMob.setPersonalities(newList);
            mob.refreshClientUpdateTime();
        } else {
            client.network.sendPacket(new PacketRequestMobData(this.mobUniqueID));
        }
    }
}