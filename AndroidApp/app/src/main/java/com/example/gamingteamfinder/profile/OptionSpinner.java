package com.example.gamingteamfinder.profile;

import android.widget.ArrayAdapter;
import android.widget.Spinner;

import java.util.ArrayList;
import java.util.List;

/**
 * A Spinner with a placeholder first item ("Select rank") followed by
 * fixed options. A value saved by an older version of the app that is
 * not one of the options is kept as an extra item, so saving the
 * profile again does not erase it.
 */
public final class OptionSpinner {

    private final Spinner spinner;
    private final List<String> items = new ArrayList<>();

    public OptionSpinner(Spinner spinner) {
        this.spinner = spinner;
    }

    public Spinner getSpinner() {
        return spinner;
    }

    /**
     * Replaces the options and selects the one matching selectedValue.
     * Leaves the placeholder selected when selectedValue is empty.
     */
    public void setOptions(String placeholder, List<String> options, String selectedValue) {
        setOptions(placeholder, options, selectedValue, true);
    }

    /**
     * Same as above. With keepUnknown false, a value that is not one of the
     * options is not added to the list; the placeholder stays selected.
     * Returns true when an option was selected.
     */
    public boolean setOptions(String placeholder, List<String> options, String selectedValue,
                              boolean keepUnknown) {
        items.clear();
        items.add(placeholder);
        items.addAll(options);

        int position = 0;
        String match = GameOptions.match(selectedValue, options);
        if (match != null) {
            position = items.indexOf(match);
        } else if (keepUnknown && selectedValue != null && !selectedValue.trim().isEmpty()) {
            // Keep an older free-text value instead of dropping it
            items.add(selectedValue.trim());
            position = items.size() - 1;
        }

        ArrayAdapter<String> adapter = new ArrayAdapter<>(
                spinner.getContext(),
                android.R.layout.simple_spinner_item,
                new ArrayList<>(items)
        );
        adapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        spinner.setAdapter(adapter);
        spinner.setSelection(position, false);
        return position > 0;
    }

    /** The chosen value, or "" when the placeholder is selected. */
    public String getValue() {
        int position = spinner.getSelectedItemPosition();
        if (position <= 0 || position >= items.size()) {
            return "";
        }
        return items.get(position);
    }
}
