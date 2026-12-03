package thealmightylootius.traitchanger.util;

import necesse.engine.registries.ItemRegistry;
import necesse.inventory.InventoryItem;
import necesse.inventory.PlayerInventory;
import necesse.inventory.PlayerInventoryManager;
import necesse.inventory.item.miscItem.CoinPouch;

public class CoinSource {

    public static int countAvailableCoins(PlayerInventoryManager invManager) {
        int total = invManager.getAmount(ItemRegistry.getItem("coin"), true, true, true, true, "traitchanger");
        total += countPouchCoins(invManager);
        return total;
    }

    private static int countPouchCoins(PlayerInventoryManager invManager) {
        int[] total = { 0 };
        invManager.streamInventories(true, true, true).forEach(inv -> {
            for (int i = 0; i < inv.getSize(); i++) {
                InventoryItem item = inv.getItem(i);
                if (item != null && item.item instanceof CoinPouch) {
                    total[0] += CoinPouch.getCurrentCoins(item);
                }
            }
        });
        return total[0];
    }

    public static int removeCoins(PlayerInventoryManager invManager, int amount) {
        int[] remaining = { amount };
        remaining[0] -= invManager.removeItems(
            ItemRegistry.getItem("coin"), remaining[0], true, true, false, false, "traitchanger");

        invManager.streamInventories(true, false, false).forEach(inv -> {
            for (int i = 0; i < inv.getSize() && remaining[0] > 0; i++) {
                InventoryItem item = inv.getItem(i);
                if (item != null && item.item instanceof CoinPouch) {
                    int fromPouch = CoinPouch.removeCoins(item, remaining[0]);
                    if (fromPouch > 0) {
                        inv.markDirty(i);
                        remaining[0] -= fromPouch;
                    }
                }
            }
        });

        return amount - remaining[0];
    }
}