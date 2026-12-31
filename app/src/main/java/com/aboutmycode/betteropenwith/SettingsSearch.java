package com.aboutmycode.betteropenwith;

import android.app.AlertDialog;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.WindowManager;
import android.widget.*;

import java.util.*;

/** Only index fixed labels, never saved rules, sites or user-entered app names. */
final class SettingsSearch {
    interface Destination {
        void scrollTo(String label);
    }

    private final Surface owner;
    private final Map<String, Runnable> pages = new TreeMap<>();

    SettingsSearch(Surface owner) {
        this.owner = owner;
    }

    void add(Runnable page, String... labels) {
        for (String label : labels) pages.put(label, page);
    }

    void show(Destination destination) {
        LinearLayout body = owner.box(false, 12);
        EditText field = new EditText(owner);
        field.setHint("Find a setting");
        field.setSingleLine();
        body.addView(field);
        ListView list = new ListView(owner);
        body.addView(list, -1, owner.dp(280));
        TextView empty = owner.text("No matching settings", 15, owner.muted, false);
        body.addView(empty);
        list.setEmptyView(empty);
        ArrayAdapter<String> results =
                new ArrayAdapter<>(owner, android.R.layout.simple_list_item_1);
        list.setAdapter(results);
        AlertDialog dialog =
                new AlertDialog.Builder(owner).setTitle("Search settings").setView(body).create();
        field.addTextChangedListener(
                new TextWatcher() {
                    public void beforeTextChanged(
                            CharSequence s, int start, int count, int after) {}

                    public void onTextChanged(CharSequence s, int start, int before, int count) {}

                    public void afterTextChanged(Editable s) {
                        String query = s.toString().trim().toLowerCase(Locale.ROOT);
                        results.setNotifyOnChange(false);
                        results.clear();
                        for (String name : pages.keySet())
                            if (name.toLowerCase(Locale.ROOT).contains(query)) results.add(name);
                        results.notifyDataSetChanged();
                    }
                });
        field.setText("");
        list.setOnItemClickListener(
                (parent, view, index, id) -> {
                    String name = results.getItem(index);
                    dialog.dismiss();
                    pages.get(name).run();
                    destination.scrollTo(name);
                });
        dialog.getWindow()
                .setSoftInputMode(
                        WindowManager.LayoutParams.SOFT_INPUT_STATE_ALWAYS_VISIBLE
                                | WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE);
        dialog.show();
        field.requestFocus();
    }
}
