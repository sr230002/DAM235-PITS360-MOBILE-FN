package com.dramos.pits360.data.util;

import android.content.Context;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ArrayAdapter;
import android.widget.AutoCompleteTextView;

import com.dramos.pits360.R;

import java.util.List;

/** Adapter unico de los combos de catalogo (marca, modelo, anio) del alta y del detalle. */
public final class DropdownCatalogo {

    private DropdownCatalogo() {}

    /** Fila propia (item_dropdown) con check y resaltado del valor actual del campo. */
    public static ArrayAdapter<String> adaptador(Context ctx, List<String> items,
                                                 AutoCompleteTextView campo) {
        return new ArrayAdapter<String>(ctx, R.layout.item_dropdown,
                R.id.tv_dropdown_item, items) {
            @Override public View getView(int position, View convert, ViewGroup parent) {
                return bind(super.getView(position, convert, parent), getItem(position));
            }
            @Override public View getDropDownView(int position, View convert, ViewGroup parent) {
                return bind(super.getDropDownView(position, convert, parent), getItem(position));
            }
            private View bind(View row, String texto) {
                boolean sel = texto != null && texto.equalsIgnoreCase(campo.getText().toString().trim());
                row.setActivated(sel);
                row.findViewById(R.id.iv_check).setVisibility(sel ? View.VISIBLE : View.GONE);
                return row;
            }
        };
    }
}
