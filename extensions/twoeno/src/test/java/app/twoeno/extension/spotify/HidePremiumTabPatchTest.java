package app.twoeno.extension.spotify;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;

import java.util.concurrent.atomic.AtomicReference;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

/**
 * Tests the Premium tab removal and the {@code prepareTabs}/{@code nextTab}/{@code finishTabs}
 * bytecode-patch sequence of {@link HidePremiumTabPatch}.
 */
class HidePremiumTabPatchTest {
    /**
     * Stands in for the app's navigation tab object, whose enum field contains the
     * {@code PREMIUM} constant that {@code getTabTypeField} finds via reflection.
     */
    private static final class FakeTab {
        private enum TabType { HOME, SEARCH, YOUR_LIBRARY, PREMIUM, CREATE }

        private final TabType type;

        private FakeTab(TabType type) {
            this.type = type;
        }

        @Override
        public String toString() {
            return type.name();
        }
    }

    private static FakeTab tab(FakeTab.TabType type) {
        return new FakeTab(type);
    }

    @AfterEach
    void clearPendingTabs() {
        // A tab set without the Premium tab clears any pending sequence.
        HidePremiumTabPatch.prepareTabs(null, null, null, null, null);
    }

    @Test
    void returnsNullWhenNoneOfTheTabsIsPremium() {
        assertNull(HidePremiumTabPatch.filterTabs(
                tab(FakeTab.TabType.HOME), tab(FakeTab.TabType.SEARCH),
                tab(FakeTab.TabType.YOUR_LIBRARY), tab(FakeTab.TabType.CREATE), null));
    }

    @Test
    void removesThePremiumTabAndPadsWithNull() {
        FakeTab home = tab(FakeTab.TabType.HOME);
        FakeTab search = tab(FakeTab.TabType.SEARCH);
        FakeTab library = tab(FakeTab.TabType.YOUR_LIBRARY);
        FakeTab create = tab(FakeTab.TabType.CREATE);

        Object[] tabs = HidePremiumTabPatch.filterTabs(home, search, tab(FakeTab.TabType.PREMIUM), library, create);

        assertNotNull(tabs);
        assertEquals(5, tabs.length);
        // The kept tabs are compacted and the freed slot is padded at the end.
        assertSame(home, tabs[0]);
        assertSame(search, tabs[1]);
        assertSame(library, tabs[2]);
        assertSame(create, tabs[3]);
        assertNull(tabs[4]);
    }

    @Test
    void keepsTheOrderOfTheRemainingTabsWhenPremiumIsFirst() {
        FakeTab search = tab(FakeTab.TabType.SEARCH);
        FakeTab library = tab(FakeTab.TabType.YOUR_LIBRARY);
        FakeTab create = tab(FakeTab.TabType.CREATE);

        Object[] tabs = HidePremiumTabPatch.filterTabs(
                tab(FakeTab.TabType.PREMIUM), search, library, create, null);

        assertNotNull(tabs);
        assertSame(search, tabs[0]);
        assertSame(library, tabs[1]);
        assertSame(create, tabs[2]);
        assertNull(tabs[3]);
        assertNull(tabs[4]);
    }

    @Test
    void compactsNullSlotsWhenThePremiumTabIsRemoved() {
        FakeTab home = tab(FakeTab.TabType.HOME);
        FakeTab library = tab(FakeTab.TabType.YOUR_LIBRARY);

        Object[] tabs = HidePremiumTabPatch.filterTabs(
                home, null, tab(FakeTab.TabType.PREMIUM), library, null);

        assertNotNull(tabs);
        assertSame(home, tabs[0]);
        assertSame(library, tabs[1]);
        assertNull(tabs[2]);
        assertNull(tabs[3]);
        assertNull(tabs[4]);
    }

    @Test
    void filterFlagsClearsOnlyThePremiumBits() {
        assertEquals(0, HidePremiumTabPatch.filterFlags(8 | 16));
        assertEquals(0, HidePremiumTabPatch.filterFlags(0));
        assertEquals(1 | 2 | 4 | 32 | 64 | 128,
                HidePremiumTabPatch.filterFlags(1 | 2 | 4 | 8 | 16 | 32 | 64 | 128));
    }

    @Test
    void nextTabWithoutPendingTabsReturnsTheOriginal() {
        FakeTab original = tab(FakeTab.TabType.HOME);
        assertSame(original, HidePremiumTabPatch.nextTab(original));
    }

    @Test
    void finishTabsWithoutPendingTabsKeepsTheFlags() {
        assertEquals(24, HidePremiumTabPatch.finishTabs(24));
    }

    @Test
    void nextTabServesTheFilteredTabsInOrderAfterPrepareTabs() {
        FakeTab home = tab(FakeTab.TabType.HOME);
        FakeTab search = tab(FakeTab.TabType.SEARCH);
        FakeTab premium = tab(FakeTab.TabType.PREMIUM);
        FakeTab library = tab(FakeTab.TabType.YOUR_LIBRARY);
        FakeTab create = tab(FakeTab.TabType.CREATE);

        HidePremiumTabPatch.prepareTabs(home, search, premium, library, create);

        assertSame(home, HidePremiumTabPatch.nextTab(home));
        assertSame(search, HidePremiumTabPatch.nextTab(search));
        // The compacted sequence replaces the removed premium tab's slot with the next kept tab.
        assertSame(library, HidePremiumTabPatch.nextTab(premium));
        assertSame(create, HidePremiumTabPatch.nextTab(library));
        assertNull(HidePremiumTabPatch.nextTab(create));
    }

    @Test
    void nextTabPadsMissingTabsWithNull() {
        FakeTab home = tab(FakeTab.TabType.HOME);
        FakeTab search = tab(FakeTab.TabType.SEARCH);

        HidePremiumTabPatch.prepareTabs(home, search, tab(FakeTab.TabType.PREMIUM), null, null);

        assertSame(home, HidePremiumTabPatch.nextTab(home));
        assertSame(search, HidePremiumTabPatch.nextTab(search));
        assertNull(HidePremiumTabPatch.nextTab(null));
        assertNull(HidePremiumTabPatch.nextTab(null));
        assertNull(HidePremiumTabPatch.nextTab(null));
    }

    @Test
    void finishTabsClearsThePremiumFlagsAndThePendingState() {
        FakeTab home = tab(FakeTab.TabType.HOME);

        HidePremiumTabPatch.prepareTabs(home, tab(FakeTab.TabType.SEARCH),
                tab(FakeTab.TabType.PREMIUM), tab(FakeTab.TabType.YOUR_LIBRARY), tab(FakeTab.TabType.CREATE));

        int flags = HidePremiumTabPatch.finishTabs(1 | 8 | 16);

        assertEquals(1, flags);
        // The pending sequence was consumed, so nextTab hands back the original tab again.
        assertSame(home, HidePremiumTabPatch.nextTab(home));
    }

    @Test
    void prepareTabsWithoutPremiumClearsAPreviouslyPendingSequence() {
        FakeTab home = tab(FakeTab.TabType.HOME);
        FakeTab search = tab(FakeTab.TabType.SEARCH);

        HidePremiumTabPatch.prepareTabs(home, search, tab(FakeTab.TabType.PREMIUM),
                tab(FakeTab.TabType.YOUR_LIBRARY), tab(FakeTab.TabType.CREATE));
        HidePremiumTabPatch.prepareTabs(home, search,
                tab(FakeTab.TabType.YOUR_LIBRARY), tab(FakeTab.TabType.CREATE), null);

        assertSame(home, HidePremiumTabPatch.nextTab(home));
    }

    @Test
    void thePendingSequenceIsNotSharedAcrossThreads() throws InterruptedException {
        FakeTab home = tab(FakeTab.TabType.HOME);
        FakeTab create = tab(FakeTab.TabType.CREATE);

        HidePremiumTabPatch.prepareTabs(home, tab(FakeTab.TabType.SEARCH),
                tab(FakeTab.TabType.PREMIUM), tab(FakeTab.TabType.YOUR_LIBRARY), create);

        AtomicReference<Object> otherThreadSaw = new AtomicReference<>();
        Thread thread = new Thread(() -> otherThreadSaw.set(HidePremiumTabPatch.nextTab(create)));
        thread.start();
        thread.join();

        // No pending state on the other thread, so it sees its original tab...
        assertSame(create, otherThreadSaw.get());
        // ...while the main thread still serves its pending sequence.
        assertSame(home, HidePremiumTabPatch.nextTab(create));
    }
}
