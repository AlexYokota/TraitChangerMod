package thealmightylootius.traitchanger.network;

import java.util.ArrayList;
import necesse.engine.network.NetworkPacket;
import necesse.engine.network.Packet;
import necesse.engine.network.PacketReader;
import necesse.engine.network.PacketWriter;
import necesse.engine.network.client.Client;
import thealmightylootius.traitchanger.ui.TraitChangerForm;

public class PacketAllTraitOptionsUpdate extends Packet {
    public final ArrayList<NetworkTraitInfo> traits;

    public PacketAllTraitOptionsUpdate(byte[] data) {
        super(data);
        PacketReader reader = new PacketReader(this);
        int count = reader.getNextShortUnsigned();
        this.traits = new ArrayList<>(count);
        for (int i = 0; i < count; i++) this.traits.add(NetworkTraitInfo.read(reader));
    }

    public PacketAllTraitOptionsUpdate(ArrayList<NetworkTraitInfo> traits) {
        this.traits = traits;
        PacketWriter writer = new PacketWriter(this);
        writer.putNextShortUnsigned(traits.size());
        for (NetworkTraitInfo t : traits) t.write(writer);
    }

    public void processClient(NetworkPacket packet, Client client) {
        TraitChangerForm.applyAllTraitOptions(this.traits);
    }
}