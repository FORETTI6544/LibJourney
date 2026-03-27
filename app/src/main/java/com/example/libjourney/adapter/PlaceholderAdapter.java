package com.example.libjourney.adapter;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.example.libjourney.R;

public class PlaceholderAdapter extends RecyclerView.Adapter<PlaceholderAdapter.PlaceholderViewHolder> {

    private String message;
    private boolean showButton = false;
    private OnAddClickListener listener;

    public interface OnAddClickListener {
        void onAddClick();
    }

    public void setMessage(String message) {
        this.message = message;
        notifyDataSetChanged();
    }

    public void setShowButton(boolean show) {
        this.showButton = show;
        notifyDataSetChanged();
    }

    public void setOnAddClickListener(OnAddClickListener listener) {
        this.listener = listener;
    }

    @NonNull
    @Override
    public PlaceholderViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_empty_placeholder, parent, false);
        return new PlaceholderViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull PlaceholderViewHolder holder, int position) {
        holder.bind(message, showButton);
    }

    @Override
    public int getItemCount() {
        return 1;
    }

    class PlaceholderViewHolder extends RecyclerView.ViewHolder {
        private final TextView messageText;
        private final Button addButton;

        PlaceholderViewHolder(@NonNull View itemView) {
            super(itemView);
            messageText = itemView.findViewById(R.id.placeholderText);
            addButton = itemView.findViewById(R.id.placeholderButton);

            LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT,
                    ViewGroup.LayoutParams.MATCH_PARENT
            );
            itemView.setLayoutParams(params);
        }

        void bind(String message, boolean showButton) {
            messageText.setText(message);
            
            if (showButton && addButton != null) {
                addButton.setVisibility(View.VISIBLE);
                addButton.setOnClickListener(v -> {
                    if (listener != null) {
                        listener.onAddClick();
                    }
                });
            } else if (addButton != null) {
                addButton.setVisibility(View.GONE);
            }
        }
    }
}
