package io.github.fzer0x.televipx.virtuals.ui.Components;

import android.content.Context;
import android.view.View;

import androidx.recyclerview.widget.RecyclerView;

import io.github.fzer0x.televipx.virtuals.androidx.Adapter;

public class RecyclerListView {

    public final RecyclerView recyclerListView;

    public RecyclerListView(Context context) {
        recyclerListView = new RecyclerView(context);
    }

    public void setAdapter(RecyclerView.Adapter<?> adapter) {
        recyclerListView.setAdapter(adapter);
    }

    public Adapter getAdapter() {
        return new Adapter(recyclerListView.getAdapter());
    }

    public void setBackgroundColor(int color) {
        recyclerListView.setBackgroundColor(color);
    }

    public void setVerticalScrollBarEnabled(boolean b) {
        recyclerListView.setVerticalScrollBarEnabled(b);
    }

    public void setLayoutManager(RecyclerView.LayoutManager layout) {
        recyclerListView.setLayoutManager(layout);
    }

    public View getRecyclerListView() {
        return recyclerListView;
    }

}
