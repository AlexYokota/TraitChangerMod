package thealmightylootius.traitchanger.network;

import java.util.ArrayList;
import necesse.engine.network.NetworkPacket;
import necesse.engine.network.Packet;
import necesse.engine.network.PacketReader;
import necesse.engine.network.PacketWriter;
import necesse.engine.network.client.Client;
import thealmightylootius.traitchanger.ui.TraitChangerForm;

public class PacketTraitSyncUpdate extends Packet {
    public final int settlementUniqueID;
    public final ArrayList<NetworkSettlerTraits> settlers;

    public PacketTraitSyncUpdate(byte[] data) {
        super(data);
        PacketReader reader = new PacketReader(this);
        this.settlementUniqueID = reader.getNextInt();
        int count = reader.getNextShortUnsigned();
        this.settlers = new ArrayList<>(count);
        for (int i = 0; i < count; i++) this.settlers.add(NetworkSettlerTraits.read(reader));
    }

    public PacketTraitSyncUpdate(int settlementUniqueID, ArrayList<NetworkSettlerTraits> settlers) {
        this.settlementUniqueID = settlementUniqueID;
        this.settlers = settlers;
        PacketWriter writer = new PacketWriter(this);
        writer.putNextInt(settlementUniqueID);
        writer.putNextShortUnsigned(settlers.size());
        for (NetworkSettlerTraits s : settlers) s.write(writer);
    }

    public void processClient(NetworkPacket packet, Client client) {
        TraitChangerForm.applySync(this.settlementUniqueID, this.settlers);
    }
}