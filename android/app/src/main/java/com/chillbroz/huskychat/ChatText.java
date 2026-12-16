package com.chillbroz.huskychat;

import android.app.Activity;
import android.content.Intent;
import android.graphics.*;
import android.graphics.drawable.BitmapDrawable;
import android.net.Uri;
import android.text.SpannableStringBuilder;
import android.text.Spanned;
import android.text.style.StyleSpan;
import android.view.ActionMode;
import android.view.Menu;
import android.view.MenuItem;
import android.widget.EditText;
import android.widget.TextView;
import android.widget.Toast;
import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

final class ChatText {
    private static final Pattern EMPHASIS = Pattern.compile("(?<!\\*)(\\*{1,3})([^*]+?)\\1(?!\\*)");
    private static final Pattern WORD = Pattern.compile("[\\p{L}\\p{N}]+");

    static CharSequence render(String raw) {
        SpannableStringBuilder result = new SpannableStringBuilder();
        Matcher match = EMPHASIS.matcher(raw);
        int previous = 0;
        while (match.find()) {
            result.append(raw, previous, match.start());
            int start = result.length();
            result.append(match.group(2));
            int style = switch (match.group(1).length()) {
                case 1 -> Typeface.ITALIC;
                case 2 -> Typeface.BOLD;
                default -> Typeface.BOLD_ITALIC;
            };
            result.setSpan(new StyleSpan(style), start, result.length(), Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
            previous = match.end();
        }
        return result.append(raw, previous, raw.length());
    }

    static void selection(Activity activity, TextView view) {
        view.setCustomSelectionActionModeCallback(new ActionMode.Callback() {
            MenuItem bold, italic, search;
            public boolean onCreateActionMode(ActionMode mode, Menu menu) {
                if (view instanceof EditText) {
                    bold = menu.add("Bold");
                    italic = menu.add("Italic");
                }
                search = menu.add("Web search");
                return true;
            }
            public boolean onPrepareActionMode(ActionMode mode, Menu menu) { return false; }
            public void onDestroyActionMode(ActionMode mode) {}
            public boolean onActionItemClicked(ActionMode mode, MenuItem item) {
                int start = Math.min(view.getSelectionStart(), view.getSelectionEnd());
                int end = Math.max(view.getSelectionStart(), view.getSelectionEnd());
                if (start < 0 || start == end) return false;
                String selected = view.getText().subSequence(start, end).toString();
                if (item == search) {
                    Uri url = Uri.parse("https://www.google.com/search").buildUpon()
                        .appendQueryParameter("q", selected).build();
                    try { activity.startActivity(new Intent(Intent.ACTION_VIEW, url)); }
                    catch (android.content.ActivityNotFoundException e) {
                        Toast.makeText(activity, "No browser available", Toast.LENGTH_SHORT).show();
                    }
                } else if (view instanceof EditText editor && (item == bold || item == italic)) {
                    String marker = item == bold ? "**" : "*";
                    if (editor.length() + marker.length() * 2 > 255) {
                        Toast.makeText(activity, "Formatting would exceed 255 characters", Toast.LENGTH_SHORT).show();
                        return true;
                    }
                    editor.getText().replace(start, end, marker + selected + marker);
                    editor.setSelection(end + marker.length() * 2);
                } else return false;
                mode.finish();
                return true;
            }
        });
    }

    static String initials(String name) {
        Matcher words = WORD.matcher(name.toUpperCase(Locale.ROOT));
        if (!words.find()) return "?";
        String first = words.group(), last = null;
        while (words.find()) last = words.group();
        if (last == null) return first.substring(0, first.offsetByCodePoints(0, Math.min(2, first.codePointCount(0, first.length()))));
        return first.substring(0, first.offsetByCodePoints(0, 1)) + last.substring(0, last.offsetByCodePoints(0, 1));
    }

    static void badge(TextView title, String name) {
        // Fit the existing sender line without changing the bubble's vertical metrics.
        int size = title.getLineHeight();
        Bitmap bitmap = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888);
        Canvas canvas = new Canvas(bitmap);
        Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
        paint.setColor(Color.HSVToColor(new float[]{Math.floorMod(name.hashCode(), 360), .68f, .56f}));
        float center = size / 2f;
        canvas.drawCircle(center, center, center, paint);
        paint.setColor(Color.WHITE);
        paint.setTextAlign(Paint.Align.CENTER);
        paint.setTypeface(Typeface.DEFAULT_BOLD);
        paint.setTextSize(size * .53f);
        String letters = initials(name);
        paint.setTextSize(paint.getTextSize() * Math.min(1f, size * .85f / paint.measureText(letters)));
        canvas.drawText(letters, center, center - (paint.ascent() + paint.descent()) / 2, paint);
        title.setCompoundDrawablesRelativeWithIntrinsicBounds(new BitmapDrawable(title.getResources(), bitmap), null, null, null);
        title.setCompoundDrawablePadding(size / 4);
    }
}
