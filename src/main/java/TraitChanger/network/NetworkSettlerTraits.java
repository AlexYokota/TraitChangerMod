package thealmightylootius.traitchanger.network;

import java.util.ArrayList;
import necesse.engine.network.PacketReader;
import necesse.engine.network.PacketWriter;

public class NetworkSettlerTraits {
    public final int mobUniqueID;
    public final String settlerName;
    public final ArrayList<NetworkTraitInfo> traits;
    public final int extraSlots;

    public NetworkSettlerTraits(int mobUniqueID, String settlerName, ArrayList<NetworkTraitInfo> traits, int extraSlots) {
        this.mobUniqueID = mobUniqueID;
        this.settlerName = settlerName;
        this.traits = traits;
        this.extraSlots = extraSlots;
    }

    public void write(PacketWriter writer) {
        writer.putNextInt(this.mobUniqueID);
        writer.putNextString(this.settlerName);
        writer.putNextShortUnsigned(this.traits.size());
        for (NetworkTraitInfo t : this.traits) t.write(writer);
        writer.putNextShortUnsigned(this.extraSlots);
    }

    public static NetworkSettlerTraits read(PacketReader reader) {
        int mobUniqueID = reader.getNextInt();
        String name = reader.getNextString();
        int count = reader.getNextShortUnsigned();
        ArrayList<NetworkTraitInfo> traits = new ArrayList<>(count);
        for (int i = 0; i < count; i++) traits.add(NetworkTraitInfo.read(reader));
        int extraSlots = reader.getNextShortUnsigned();
        return new NetworkSettlerTraits(mobUniqueID, name, traits, extraSlots);
    }
}