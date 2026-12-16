package com.chillbroz.huskychat;
import android.content.Context;
import android.content.SharedPreferences;
import org.json.JSONObject;
import java.util.HashSet;
import java.util.Set;

final class RoomState {
    static SharedPreferences prefs(Context c) { return c.getSharedPreferences("MainActivity",Context.MODE_PRIVATE); }
    private static String key(Context c,String room,String field) { return "room:"+prefs(c).getString("room_profile","guest")+":"+room+":"+field; }
    static boolean pinned(Context c,String room) { return prefs(c).getBoolean(key(c,room,"pin"),false); }
    static void pin(Context c,String room,boolean pin) { prefs(c).edit().putBoolean(key(c,room,"pin"),pin).apply(); }
    static long mutedUntil(Context c,String room) { return prefs(c).getLong(key(c,room,"mute"),0); }
    static boolean muted(Context c,String room) { return RoomRules.muted(mutedUntil(c,room),System.currentTimeMillis()); }
    static void mute(Context c,String room,long until) { prefs(c).edit().putLong(key(c,room,"mute"),until).apply(); if(until>0)cancel(c,room); }
    static boolean mentions(Context c,String room) { return prefs(c).getBoolean(key(c,room,"mentions"),false); }
    static void mentions(Context c,String room,boolean on) { prefs(c).edit().putBoolean(key(c,room,"mentions"),on).apply(); }
    static boolean alert(Context c,String room,boolean mentioned) { return RoomRules.alert(prefs(c).getBoolean("notif_enabled",true),mutedUntil(c,room),System.currentTimeMillis(),mentions(c,room),mentioned); }
    static boolean locked(Context c,String room) { return prefs(c).getBoolean(key(c,room,"locked"),false); }
    static boolean preview(Context c,String room) { return RoomRules.preview(prefs(c).getBoolean("notif_preview",true),locked(c,room)); }
    static long latest(Context c,String room) { return prefs(c).getLong(key(c,room,"latest"),0); }
    static String body(Context c,String room) { return prefs(c).getString(key(c,room,"body"),""); }
    static long activity(Context c,String room,long fallback) { return Math.max(fallback,prefs(c).getLong(key(c,room,"activity"),0)); }
    static synchronized int unread(Context c, String room) {
        SharedPreferences p = prefs(c);
        long after = Math.max(p.getLong(key(c,room,"opened"),0), p.getLong(key(c,room,"listId"),0));
        return p.getInt(key(c,room,"unread"),0)
            + Unread.pending(p.getStringSet(key(c,room,"seen"),Set.of()), after, Long.MAX_VALUE);
    }

    static synchronized void forget(Context c, String room) {
        SharedPreferences.Editor edit = prefs(c).edit();
        for (String field : new String[]{"seen","opened","latest","activity","body","listId","total","unread"})
            edit.remove(key(c,room,field));
        edit.apply();
        cancel(c,room);
    }

    static synchronized void reconcile(Context c,JSONObject room) {
        String id=room.optString("id"); long serverId=room.optLong("lastMessageId");
        SharedPreferences.Editor edit=prefs(c).edit().putBoolean(key(c,id,"locked"),room.optBoolean("hasPassword"));
        if (room.has("isJoined") && !room.optBoolean("isJoined")) {
            if (prefs(c).contains(key(c,id,"listId")) || prefs(c).contains(key(c,id,"opened")) ||
                    prefs(c).contains(key(c,id,"latest"))) forget(c,id);
            return;
        }
        if (room.optBoolean("isJoined") && room.has("messageCount") && room.has("lastMessageId")) {
            SharedPreferences p = prefs(c);
            int total = room.optInt("messageCount");
            int count = Unread.fromList(p.getLong(key(c,id,"opened"),0), p.getLong(key(c,id,"listId"),0),
                p.getInt(key(c,id,"total"),-1), p.getInt(key(c,id,"unread"),0), serverId, total,
                p.getStringSet(key(c,id,"seen"),Set.of()));
            edit.putLong(key(c,id,"listId"),serverId).putInt(key(c,id,"total"),total)
                .putInt(key(c,id,"unread"),count);
        }
        if(latest(c,id)<=serverId) {
            edit.putLong(key(c,id,"latest"),serverId);
            JSONObject message=room.optJSONObject("lastMessage");
            String body=message==null?"":message.optString("displayName");
            if(message!=null)body=(body.isEmpty()?"":body+": ")+("gif".equals(message.optString("kind"))&&!room.optBoolean("hasPassword")?"Sent a GIF/Sticker":message.optString("text"));
            edit.putString(key(c,id,"body"),body).putLong(key(c,id,"activity"),room.optLong("lastActivityAt",room.optLong("createdAt")));
        }
        edit.apply();
    }
    static synchronized boolean receive(Context c,String room,long id,long stamp,String body,boolean locked) {
        SharedPreferences p=prefs(c);
        Set<String> seen=new HashSet<>(p.getStringSet(key(c,room,"seen"),Set.of()));
        if(id<=p.getLong(key(c,room,"opened"),0)||!seen.add(String.valueOf(id)))return false;
        if(seen.size()>200) { long floor=Math.max(0,id-200);seen.removeIf(s->{try{return Long.parseLong(s)<floor;}catch(NumberFormatException e){return true;}}); }
        SharedPreferences.Editor edit=p.edit().putStringSet(key(c,room,"seen"),seen).putBoolean(key(c,room,"locked"),locked);
        if(id>=latest(c,room))edit.putLong(key(c,room,"latest"),id).putLong(key(c,room,"activity"),stamp).putString(key(c,room,"body"),locked?"Message received":body);
        edit.apply();
        return true;
    }
    static synchronized void opened(Context c,String room,long id) {
        SharedPreferences p = prefs(c);
        long read = Math.max(id,p.getLong(key(c,room,"opened"),0));
        Set<String> pending = new HashSet<>(p.getStringSet(key(c,room,"seen"),Set.of()));
        pending.removeIf(raw -> Long.parseLong(raw) <= read);
        p.edit().putLong(key(c,room,"opened"),read).putInt(key(c,room,"unread"),0)
            .putStringSet(key(c,room,"seen"),pending).apply();
        cancel(c,room);
    }
    static void cancel(Context c,String room) { android.app.NotificationManager manager=c.getSystemService(android.app.NotificationManager.class);if(manager!=null)manager.cancel("room:"+room,1); }
}
