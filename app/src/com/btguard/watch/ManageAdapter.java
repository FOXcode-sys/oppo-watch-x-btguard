package com.btguard.watch;

import android.content.Context;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.BaseAdapter;
import android.widget.ImageView;
import android.widget.Switch;
import android.widget.TextView;

import java.util.List;

final class ManageAdapter extends BaseAdapter {
    private final Context context;
    private final LayoutInflater inflater;
    private final List<AppEntry> items;

    ManageAdapter(Context context, List<AppEntry> items) {
        this.context = context.getApplicationContext();
        this.inflater = LayoutInflater.from(context);
        this.items = items;
    }

    @Override
    public int getCount() {
        return items.size();
    }

    @Override
    public AppEntry getItem(int position) {
        return items.get(position);
    }

    @Override
    public long getItemId(int position) {
        return position;
    }

    @Override
    public View getView(int position, View convertView, ViewGroup parent) {
        Holder holder;
        if (convertView == null) {
            convertView = inflater.inflate(R.layout.item_manage_app, parent, false);
            holder = new Holder();
            holder.icon = (ImageView) convertView.findViewById(R.id.row_icon);
            holder.name = (TextView) convertView.findViewById(R.id.row_name);
            holder.toggle = (Switch) convertView.findViewById(R.id.row_switch);
            convertView.setTag(holder);
        } else {
            holder = (Holder) convertView.getTag();
        }
        AppEntry entry = items.get(position);
        holder.icon.setImageDrawable(entry.icon);
        holder.name.setText(entry.label);
        holder.toggle.setChecked(entry.hidden);
        return convertView;
    }

    private static final class Holder {
        ImageView icon;
        TextView name;
        Switch toggle;
    }
}
