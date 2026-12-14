package com.chillbroz.huskychat;
import java.util.regex.Pattern;

final class RoomRules {
    private static final String MENTION_START = "(?<![\\p{L}\\p{N}_])@";
    private static final String MENTION_END = "(?![\\p{L}\\p{N}_])";
    private static final int MENTION_FLAGS = Pattern.CASE_INSENSITIVE | Pattern.UNICODE_CASE;
    private static final Pattern EVERYONE = Pattern.compile(MENTION_START + "all" + MENTION_END, MENTION_FLAGS);

    static boolean muted(long until, long now) { return until > now; }
    static boolean alert(boolean enabled, long until, long now, boolean mentionOverride, boolean mentioned) {
        return enabled && (!muted(until, now) || (mentionOverride && mentioned));
    }
    static boolean preview(boolean enabled, boolean locked) { return enabled && !locked; }
    static int compare(boolean pinnedA,long activityA,long createdA,String idA,boolean pinnedB,long activityB,long createdB,String idB) {
        if(pinnedA != pinnedB) return pinnedA ? -1 : 1;
        int result=Long.compare(activityB,activityA);
        if(result==0) result=Long.compare(createdB,createdA);
        return result==0 ? idA.compareTo(idB) : result;
    }
    static boolean mentioned(String text,String name) {
        if (text == null || name == null || name.isEmpty()) return false;
        return EVERYONE.matcher(text).find()
            || Pattern.compile(MENTION_START + Pattern.quote(name) + MENTION_END, MENTION_FLAGS).matcher(text).find();
    }

    static int mentionStart(CharSequence text, int cursor) {
        if (cursor <= 0 || cursor > text.length()) return -1;
        for (int index = cursor - 1; index >= 0; index--) {
            char ch = text.charAt(index);
            if (ch == '\n' || ch == '\r') return -1;
            if (ch != '@') continue;
            if (index == 0) return index;
            int before = Character.codePointBefore(text, index);
            return Character.isLetterOrDigit(before) || before == '_' ? -1 : index;
        }
        return -1;
    }
}
