package thealmightylootius.traitchanger.network;

import necesse.engine.network.PacketReader;
import necesse.engine.network.PacketWriter;

public class NetworkTraitInfo {
    public final String stringID;
    public final String displayName;
    public final boolean isBonusPerk;

    public NetworkTraitInfo(String stringID, String displayName, boolean isBonusPerk) {
        this.stringID = stringID;
        this.displayName = displayName;
        this.isBonusPerk = isBonusPerk;
    }

    public void write(PacketWriter writer) {
        writer.putNextString(this.stringID);
        writer.putNextString(this.displayName);
        writer.putNextBoolean(this.isBonusPerk);
    }

    public static NetworkTraitInfo read(PacketReader reader) {
        return new NetworkTraitInfo(reader.getNextString(), reader.getNextString(), reader.getNextBoolean());
    }
}