package com.chillbroz.huskychat;
import android.app.*;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.graphics.drawable.Icon;
import android.media.AudioAttributes;
import android.media.AudioManager;
import android.media.RingtoneManager;
import android.net.Uri;
import android.os.Build;
import android.os.VibrationEffect;
import android.os.VibratorManager;
import java.util.Locale;

final class HuskyNotifications {
    enum VibrationMode {
        DEFAULT("Default"), OFF("Off"), ON("On");

        final String label;

        VibrationMode(String label) {
            this.label = label;
        }

        String channelId(String baseId) {
            return baseId + "_vibration_" + name().toLowerCase(Locale.ROOT);
        }
    }

    static VibrationMode vibrationMode(Context context) {
        return switch (RoomState.prefs(context).getString("notif_vibration", "DEFAULT")) {
            case "OFF" -> VibrationMode.OFF;
            case "ON" -> VibrationMode.ON;
            default -> VibrationMode.DEFAULT;
        };
    }

    static void setVibrationMode(Context context, VibrationMode mode) {
        RoomState.prefs(context).edit().putString("notif_vibration", mode.name()).apply();
    }

    static String ensureMessageChannel(Context context) {
        var prefs = RoomState.prefs(context);
        int generation = prefs.getInt("notif_sound_generation", 0);
        String baseId = generation == 0 ? "husky_messages" : "husky_messages_sound_" + generation;
        VibrationMode mode = vibrationMode(context);
        String channelId = mode.channelId(baseId);
        NotificationManager manager = context.getSystemService(NotificationManager.class);
        if (manager == null) return channelId;

        NotificationChannel previous = manager.getNotificationChannel(baseId);
        if (isBlocked(previous)) return baseId;
        for (VibrationMode candidate : VibrationMode.values()) {
            NotificationChannel existing = manager.getNotificationChannel(candidate.channelId(baseId));
            if (isBlocked(existing)) return existing.getId();
            if (previous == null && existing != null) previous = existing;
        }
        if (manager.getNotificationChannel(channelId) != null) return channelId;

        String saved = prefs.getString("notif_sound_uri", null);
        Uri sound = saved == null ? RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION)
            : (saved.isEmpty() ? null : Uri.parse(saved));
        NotificationChannel channel = new NotificationChannel(channelId, "Room messages · " + mode.label,
            previous == null ? NotificationManager.IMPORTANCE_HIGH : previous.getImportance());
        channel.setDescription("New messages in your active Husky room");
        if (previous == null) {
            channel.setSound(sound, sound == null ? null : notificationAudioAttributes());
        } else {
            channel.setSound(previous.getSound(), previous.getAudioAttributes());
            channel.setShowBadge(previous.canShowBadge());
            channel.enableLights(previous.shouldShowLights());
            channel.setLightColor(previous.getLightColor());
        }
        channel.enableVibration(mode != VibrationMode.OFF);
        manager.createNotificationChannel(channel);
        return channelId;
    }

    private static boolean isBlocked(NotificationChannel channel) {
        return channel != null && channel.getImportance() == NotificationManager.IMPORTANCE_NONE;
    }

    static void vibrateForegroundMessage(Context context) {
        if (vibrationMode(context) == VibrationMode.OFF || !RoomState.prefs(context).getBoolean("notif_enabled", true)) return;
        if (Build.VERSION.SDK_INT >= 33
            && context.checkSelfPermission(android.Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) return;
        NotificationManager manager = context.getSystemService(NotificationManager.class);
        AudioManager audio = context.getSystemService(AudioManager.class);
        if (manager == null || !manager.areNotificationsEnabled() || audio == null
            || audio.getRingerMode() == AudioManager.RINGER_MODE_SILENT) return;
        NotificationChannel channel = manager.getNotificationChannel(ensureMessageChannel(context));
        if (channel == null || channel.getImportance() < NotificationManager.IMPORTANCE_DEFAULT
            || !channel.shouldVibrate()) return;
        int filter = manager.getCurrentInterruptionFilter();
        if (filter != NotificationManager.INTERRUPTION_FILTER_ALL
            && filter != NotificationManager.INTERRUPTION_FILTER_UNKNOWN
            && (filter != NotificationManager.INTERRUPTION_FILTER_PRIORITY || !channel.canBypassDnd())) return;
        VibratorManager vibrators = context.getSystemService(VibratorManager.class);
        if (vibrators != null) {
            vibrators.getDefaultVibrator().vibrate(
                VibrationEffect.createOneShot(120, VibrationEffect.DEFAULT_AMPLITUDE), notificationAudioAttributes());
        }
    }

    static AudioAttributes notificationAudioAttributes() {
        return new AudioAttributes.Builder()
            .setUsage(AudioAttributes.USAGE_NOTIFICATION)
            .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
            .build();
    }

    static void postSystemNotification(android.content.Context context,String title,String body,String tag){
        postSystemNotification(context,title,body,tag,false,false);
    }
    static void postSystemNotification(android.content.Context context, String title, String body, String tag, boolean locked, boolean mentioned) {
        String room=tag.split(":")[0];
        if(room.matches("[A-Z0-9]{6}")&&!RoomState.alert(context,room,mentioned))return;
        if(!RoomRules.preview(context.getSharedPreferences("MainActivity",android.content.Context.MODE_PRIVATE).getBoolean("notif_preview",true),locked||RoomState.locked(context,room)))body="Message received";
        if (!context.getSharedPreferences("MainActivity", android.content.Context.MODE_PRIVATE).getBoolean("notif_enabled", true)) return;
        if (Build.VERSION.SDK_INT >= 33 && context.checkSelfPermission(android.Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) return;
        try {
            NotificationManager nm = context.getSystemService(NotificationManager.class);
            if (nm == null || !nm.areNotificationsEnabled()) return;
            String channelId = ensureMessageChannel(context);
            Intent open = new Intent(context, MainActivity.class).setFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP | Intent.FLAG_ACTIVITY_CLEAR_TOP);

            if (room.matches("[A-Z0-9]{6}")) open.putExtra("notification_room", room);
            PendingIntent pi = PendingIntent.getActivity(context, room.hashCode(), open, PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
            Notification n = new Notification.Builder(context, channelId)
                .setSmallIcon(R.drawable.ic_husky_notification)
                .setLargeIcon(Icon.createWithResource(context, R.drawable.ic_husky))
                .setContentTitle(title)
                .setContentText(body)
                .setStyle(new Notification.BigTextStyle().bigText(body))
                .setCategory(Notification.CATEGORY_MESSAGE)
                .setVisibility(Notification.VISIBILITY_PRIVATE)
                .setAutoCancel(true)
                .setContentIntent(pi)
                .build();
            nm.notify(room.matches("[A-Z0-9]{6}")?"room:"+room:tag, 1, n);
        } catch (Exception error) {
            android.util.Log.w("HuskyNotifications", "Could not post message notification", error);
        }
    }


}
