package thealmightylootius.traitchanger.util;

import java.lang.reflect.Field;
import necesse.entity.mobs.friendly.human.HumanMob;

public class BoostedSettler {
    private static final Field INCURSION_PERK_FIELD = findField("morePersonalitiesFromIncursionPerk");
    private static final Field VILLAGE_QUEST_FIELD = findField("recruitOnlyByVillageQuest");

    private static Field findField(String name) {
        try {
            Field field = HumanMob.class.getDeclaredField(name);
            field.setAccessible(true);
            return field;
        } catch (ReflectiveOperationException | RuntimeException e) {
            return null;
        }
    }

    private static boolean read(Field field, HumanMob mob) {
        if (field == null) return false;
        try {
            return field.getBoolean(mob);
        } catch (IllegalAccessException e) {
            return false;
        }
    }

    public static boolean isBoosted(HumanMob mob) {
        return read(INCURSION_PERK_FIELD, mob) || read(VILLAGE_QUEST_FIELD, mob);
    }

    public static int extraSlots(HumanMob mob) {
        return isBoosted(mob) ? 1 : 0;
    }
}
