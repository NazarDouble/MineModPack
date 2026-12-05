package net.classrules;

public final class ClassChoice {
    public static final int MAGE = 1;
    public static final int SWORDSMAN = 2;
    public static final int RANGED = 4;
    public static final int ALL = MAGE | SWORDSMAN | RANGED;

    public static final double HEALTH_BONUS = 0.5;
    public static final double SPEED_BONUS = 0.1;

    private ClassChoice() {}

    public static boolean valid(int mask) {
        return mask > 0 && mask < ALL;
    }

    public static boolean single(int mask) {
        return valid(mask) && Integer.bitCount(mask) == 1;
    }

    public static boolean permits(int chosen, int required) {
        return required == 0 || (valid(chosen) && (chosen & required) != 0);
    }

    public static String names(int mask) {
        StringBuilder names = new StringBuilder();
        append(names, mask, MAGE, "Маг");
        append(names, mask, SWORDSMAN, "Мечник");
        append(names, mask, RANGED, "Дальник");
        return names.isEmpty() ? "Клас не обрано" : names.toString();
    }

    private static void append(StringBuilder names, int mask, int bit, String name) {
        if ((mask & bit) != 0) {
            if (!names.isEmpty()) names.append(" / ");
            names.append(name);
        }
    }
}
