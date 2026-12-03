package thealmightylootius.traitchanger.util;

public class TraitCaps {
    public static final int BASE_REGULAR = 5;
    public static final int BASE_BONUS = 2;

    public static int overCap(int regular, int bonus) {
        return Math.max(0, regular - BASE_REGULAR) + Math.max(0, bonus - BASE_BONUS);
    }

    public static boolean isChangeAllowed(int regular, int bonus, int newRegular, int newBonus, int extraSlots) {
        int resulting = overCap(newRegular, newBonus);
        return resulting <= extraSlots || resulting <= overCap(regular, bonus);
    }

    public static int maxRegular(int regular, int bonus, int extraSlots) {
        int freeExtra = Math.max(0, extraSlots - Math.max(0, bonus - BASE_BONUS));
        return Math.max(regular, BASE_REGULAR + freeExtra);
    }

    public static int maxBonus(int regular, int bonus, int extraSlots) {
        int freeExtra = Math.max(0, extraSlots - Math.max(0, regular - BASE_REGULAR));
        return Math.max(bonus, BASE_BONUS + freeExtra);
    }
}
