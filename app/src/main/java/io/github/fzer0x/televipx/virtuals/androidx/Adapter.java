package io.github.fzer0x.televipx.virtuals.androidx;

import androidx.recyclerview.widget.RecyclerView;

public class Adapter {

    private final RecyclerView.Adapter<?> adapter;

    public Adapter(RecyclerView.Adapter<?> adapter) {
        this.adapter = adapter;
    }

    public void notifyItemChanged(int position) {
        if (adapter != null) {
            adapter.notifyItemChanged(position);
        }
    }

    public void notifyDataSetChanged() {
        if (adapter != null) {
            adapter.notifyDataSetChanged();
        }
    }

}
