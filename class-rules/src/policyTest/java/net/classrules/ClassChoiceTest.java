package net.classrules;

import static org.junit.jupiter.api.Assertions.*;
import org.junit.jupiter.api.Test;

class ClassChoiceTest {
    @Test void exactlySixChoicesAreValid() {
        for (int mask = -4; mask < 12; mask++) {
            assertEquals(mask >= 1 && mask <= 6, ClassChoice.valid(mask));
        }
    }

    @Test void onlySpecialistsGetTheirBonusesAndEquipment() {
        for (int mask = 1; mask <= 6; mask++) {
            assertEquals(mask == 1 || mask == 2 || mask == 4, ClassChoice.single(mask));
            for (int role : new int[]{1, 2, 4}) {
                assertEquals((mask & role) != 0, ClassChoice.permits(mask, role));
            }
            assertTrue(ClassChoice.permits(mask, 0));
        }
        assertEquals(0.5, ClassChoice.HEALTH_BONUS);
        assertEquals(0.1, ClassChoice.SPEED_BONUS);
    }

    @Test void neutralItemsWorkBeforeSelectionButRestrictedItemsRequireAValidClass() {
        assertTrue(ClassChoice.permits(0, 0));
        assertFalse(ClassChoice.permits(0, ClassChoice.MAGE));
        assertFalse(ClassChoice.permits(7, ClassChoice.MAGE));
        assertTrue(ClassChoice.permits(ClassChoice.MAGE, ClassChoice.MAGE | ClassChoice.RANGED));
        assertFalse(ClassChoice.permits(ClassChoice.SWORDSMAN, ClassChoice.MAGE | ClassChoice.RANGED));
    }
}
