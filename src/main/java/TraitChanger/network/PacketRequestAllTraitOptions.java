package thealmightylootius.traitchanger.network;

import necesse.engine.network.NetworkPacket;
import necesse.engine.network.Packet;
import necesse.engine.network.server.Server;
import necesse.engine.network.server.ServerClient;
import necesse.engine.registries.SettlerPersonalityRegistry;
import necesse.level.maps.levelData.settlementData.settler.personalities.SettlerPersonality;

import java.util.ArrayList;
import java.util.Set;

public class PacketRequestAllTraitOptions extends Packet {
    public static final Set<String> RESTRICTED_TRAITS = Set.of(
        "elder", "gamedevonnecesse", "friendlywitch", "exoticmerchant", "pawnbroker"
    );

    public PacketRequestAllTraitOptions(byte[] data) {
        super(data);
    }

    public PacketRequestAllTraitOptions() {
    }

    public void processServer(NetworkPacket packet, Server server, ServerClient client) {
        if (server == null || client == null) return;
        ArrayList<NetworkTraitInfo> all = new ArrayList<>();

        int id = 0;
        while (true) {
            String stringID;
            try {
                stringID = SettlerPersonalityRegistry.getSettlerPersonalityStringID(id);
            } catch (Exception e) {
                break; // id is out of bounds — we've enumerated everything
            }
            if (stringID == null) break;

            if (!RESTRICTED_TRAITS.contains(stringID)) {
                boolean isBonus = SettlerPersonalityRegistry.isBonusPerk(id);
                // Use the personality instance's own name resolution instead of guessing
                // the lang key — dynamically-built personalities (furniture/wall set
                // preferences) don't have a static "personalities.<id>" entry.
                SettlerPersonality instance = SettlerPersonalityRegistry.getNewSettlerPersonality(id, null);
                String displayName = instance != null ? instance.getName().translate() : stringID;
                all.add(new NetworkTraitInfo(stringID, displayName, isBonus));
            }
            id++;
        }

        client.sendPacket(new PacketAllTraitOptionsUpdate(all));
    }
}