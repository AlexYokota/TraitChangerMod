package thealmightylootius.traitchanger;

import necesse.engine.modLoader.annotations.ModEntry;
import necesse.engine.registries.PacketRegistry;
import thealmightylootius.traitchanger.config.TraitChangerConfig;
import thealmightylootius.traitchanger.network.PacketHumanPersonalityUpdate;
import thealmightylootius.traitchanger.network.PacketReassignTrait;
import thealmightylootius.traitchanger.network.PacketRemoveTrait;
import thealmightylootius.traitchanger.network.PacketRequestTraitSync;
import thealmightylootius.traitchanger.network.PacketTraitSyncUpdate;
import thealmightylootius.traitchanger.network.PacketRequestAllTraitOptions;
import thealmightylootius.traitchanger.network.PacketAllTraitOptionsUpdate;


@ModEntry
public class TraitChangerMod {
    public void init() {
    TraitChangerConfig.load();
    PacketRegistry.registerPacket(PacketRequestTraitSync.class);
    PacketRegistry.registerPacket(PacketTraitSyncUpdate.class);
    PacketRegistry.registerPacket(PacketReassignTrait.class);
    PacketRegistry.registerPacket(PacketRemoveTrait.class);
    PacketRegistry.registerPacket(PacketHumanPersonalityUpdate.class);
    PacketRegistry.registerPacket(PacketRequestAllTraitOptions.class);
    PacketRegistry.registerPacket(PacketAllTraitOptionsUpdate.class);
	}

    public void initResources() {
    }
}