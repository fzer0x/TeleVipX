package io.github.fzer0x.televipx.settings.adapter;

import android.content.Context;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import io.github.fzer0x.televipx.settings.controller.SettingsController;
import io.github.fzer0x.televipx.settings.ui.SettingsAdapter;
import io.github.fzer0x.televipx.virtuals.TeleVip.Bridge.Bridge;
import io.github.fzer0x.televipx.ui.Cells.ExpandableTextCheckCell;
import io.github.fzer0x.televipx.virtuals.ui.Cells.HeaderCell;
import io.github.fzer0x.televipx.virtuals.ui.Cells.ShadowSectionCell;
import io.github.fzer0x.televipx.virtuals.ui.Cells.TextCheckCell;
import io.github.fzer0x.televipx.ui.Cells.TextInfoCell;
import io.github.fzer0x.televipx.virtuals.ui.Cells.TextSettingsCell;

public class ListAdapter extends RecyclerView.Adapter<RecyclerView.ViewHolder> {


    public Context MContext;
    SettingsController settingsController;

    public ListAdapter(Context context, SettingsController settingsController) {
        MContext = context;
        this.settingsController = settingsController;
    }

    @Override
    public int getItemViewType(int position) {
        return SettingsAdapter.getRow(position);
    }


    @Override
    public void onBindViewHolder(@NonNull RecyclerView.ViewHolder holder, int position) {
        int viewType = getItemViewType(position);
        SettingsAdapter.onBindViewHolder(holder, settingsController, position, viewType);
    }

    @Override
    public int getItemCount() {
        return SettingsAdapter.getRowCount();
    }

    @NonNull
    @Override
    public RecyclerView.ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        switch (viewType) {

            case 1:
                TextCheckCell textCheckCell = Bridge.createTextCheckCell(MContext);
                return new TextCheckCellHolder(textCheckCell.getView(), textCheckCell.textCell);
            case 2:
                TextSettingsCell textSettingsCell = Bridge.createTextSettingsCell(MContext);
                return new TextSettingsCellHolder(textSettingsCell.getView(), textSettingsCell.textSettingsCell);
            case 3:
                return new ShadowSectionCellHolder(new ShadowSectionCell(MContext).getView());
            case 4:
                TextInfoCell textInfoCell = Bridge.createTextInfoCell(MContext);
                return new TextInfoCellHolder(textInfoCell);
                case 5:
                ExpandableTextCheckCell expandableTextCheckCell = Bridge.createExpandableTextCheckCell(MContext);
                return new ExpandableTextCheckCellHolder(expandableTextCheckCell, expandableTextCheckCell);
            case 0:
            default:
                HeaderCell headerCell = Bridge.createHeaderCell(MContext);
                return new HeaderCellHolder(headerCell.getView(), headerCell.headerCell);
        }
    }


    public static class TextCheckCellHolder extends RecyclerView.ViewHolder {

        public final Object textCheckCell;

        public TextCheckCellHolder(View view, Object textCheckCell) {
            super(view);
            this.textCheckCell = textCheckCell;
        }
    }

    public static class ExpandableTextCheckCellHolder extends RecyclerView.ViewHolder {

        public final ExpandableTextCheckCell expandableTextCheckCell;

        public ExpandableTextCheckCellHolder(View view, ExpandableTextCheckCell expandableTextCheckCell) {
            super(view);
            this.expandableTextCheckCell = expandableTextCheckCell;
        }
    }

    public static class HeaderCellHolder extends RecyclerView.ViewHolder {

        public final Object headerCell;

        public HeaderCellHolder(View view, Object headerCell) {
            super(view);
            this.headerCell = headerCell;
        }
    }

    public static class TextSettingsCellHolder extends RecyclerView.ViewHolder {

        public final Object textSettingsCell;

        public TextSettingsCellHolder(View view, Object textSettingsCell) {
            super(view);
            this.textSettingsCell = textSettingsCell;
        }
    }

    public static class ShadowSectionCellHolder extends RecyclerView.ViewHolder {

        public final View view;

        public ShadowSectionCellHolder(View view) {
            super(view);
            this.view = view;
        }
    }

    public static class TextInfoCellHolder extends RecyclerView.ViewHolder {

        public final TextInfoCell view;

        public TextInfoCellHolder(TextInfoCell view) {
            super(view);
            this.view = view;
        }

    }
}