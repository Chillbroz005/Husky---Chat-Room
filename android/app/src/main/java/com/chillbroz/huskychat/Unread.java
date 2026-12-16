package com.chillbroz.huskychat;

import java.util.Set;

final class Unread {
    // IDs span all rooms. Only per-room totals can be subtracted.
    static int fromList(long opened, long previousId, int previousTotal, int previousUnread,
                        long serverId, int total, Set<String> received) {
        if (serverId <= opened || total <= 0) return 0;
        if (previousTotal < 0 || previousId < opened) {
            // No reliable delta after an open, or on the first fetch after upgrading.
            int known = pending(received, opened, serverId);
            return Math.min(total, Math.max(known, opened > 0 ? 1 : 0));
        }
        int estimate = Math.max(0, previousUnread + total - previousTotal);
        if (serverId > previousId) estimate = Math.max(1, estimate);
        return Math.min(total, estimate);
    }

    static int pending(Set<String> received, long after, long through) {
        int count = 0;
        for (String raw : received) {
            long id = Long.parseLong(raw);
            if (id > after && id <= through) count++;
        }
        return count;
    }

    static String badge(int count) {
        return count > 99 ? "99+" : Integer.toString(count);
    }
}
