package io.github.fzer0x.televipx.virtuals.androidx;

import android.view.View;

import androidx.recyclerview.widget.RecyclerView;

import io.github.fzer0x.televipx.xposed.ReflectHelper;

public class ViewHolder {

    private final Object viewHolder;

    public ViewHolder(Object view) {
        viewHolder = view;
    }

    public View getItemView() {
        if (viewHolder instanceof RecyclerView.ViewHolder) {
            return ((RecyclerView.ViewHolder) viewHolder).itemView;
        }
        return (View) ReflectHelper.getObjectField(viewHolder, "itemView");
    }

    public int getAdapterPosition() {
        if (viewHolder instanceof RecyclerView.ViewHolder) {
            return ((RecyclerView.ViewHolder) viewHolder).getAdapterPosition();
        }
        return (int) ReflectHelper.callMethod(viewHolder, "getAdapterPosition");
    }

}
