package com.chillbroz.huskychat;

import java.util.Set;
import org.junit.Test;
import static org.junit.Assert.assertEquals;

public class UnreadTest {
    @Test public void firstSyncDoesNotCountOldHistory() {
        assertEquals(0, Unread.fromList(0,0,-1,0,500,75,Set.of()));
    }
    @Test public void roomTotalsHandleGapsAndRepeatedRefreshes() {
        assertEquals(2, Unread.fromList(14,14,5,0,800,7,Set.of()));
        assertEquals(2, Unread.fromList(14,800,7,2,800,7,Set.of()));
    }
    @Test public void openingClearsCountAndIgnoresStaleResults() {
        assertEquals(0, Unread.fromList(80,50,2,2,80,3,Set.of("80")));
        assertEquals(0, Unread.fromList(80,80,3,0,50,2,Set.of()));
    }
    @Test public void delayedAndOverlappingPushesOnlyCountOnce() {
        Set<String> ids=Set.of("14","15","19","22");
        int batch=Unread.fromList(14,14,5,0,19,7,ids);
        assertEquals(2,batch);
        assertEquals(3,batch+Unread.pending(ids,19,Long.MAX_VALUE));
        assertEquals(3,Unread.fromList(14,19,7,batch,22,8,ids));
    }
    @Test public void reopeningBetweenListUpdatesUsesKnownMessages() {
        assertEquals(2,Unread.fromList(30,10,4,0,42,12,Set.of("32","42")));
        assertEquals(1,Unread.fromList(30,10,4,0,42,12,Set.of()));
    }
    @Test public void deletionsAndBadgeLimit() {
        assertEquals(0,Unread.fromList(5,9,3,1,5,2,Set.of()));
        assertEquals("99",Unread.badge(99));
        assertEquals("99+",Unread.badge(100));
    }
}
