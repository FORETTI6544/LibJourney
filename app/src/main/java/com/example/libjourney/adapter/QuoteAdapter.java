package com.example.libjourney.adapter;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageButton;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.example.libjourney.R;
import com.example.libjourney.model.Quote;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Locale;

public class QuoteAdapter extends RecyclerView.Adapter<QuoteAdapter.QuoteViewHolder> {

    private List<Quote> quotes = new ArrayList<>();
    private final SimpleDateFormat dateFormat = new SimpleDateFormat("dd.MM.yyyy HH:mm", Locale.getDefault());
    private OnRemoveClickListener removeListener;

    public interface OnRemoveClickListener {
        void onRemoveClick(Quote quote);
    }

    public void setOnRemoveClickListener(OnRemoveClickListener listener) {
        this.removeListener = listener;
    }

    public void setQuotes(List<Quote> quotes) {
        this.quotes = quotes != null ? quotes : new ArrayList<>();
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public QuoteViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_quote, parent, false);
        return new QuoteViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull QuoteViewHolder holder, int position) {
        Quote quote = quotes.get(position);
        holder.bind(quote);
    }

    @Override
    public int getItemCount() {
        return quotes.size();
    }
    class QuoteViewHolder extends RecyclerView.ViewHolder {
        private final TextView tvBookTitle;
        private final TextView tvQuoteText;
        private final TextView tvCreatedAt;
        private final ImageButton deleteBtn;

        QuoteViewHolder(@NonNull View itemView) {
            super(itemView);
            tvBookTitle = itemView.findViewById(R.id.tvBookTitle);
            tvQuoteText = itemView.findViewById(R.id.tvQuoteText);
            tvCreatedAt = itemView.findViewById(R.id.tvCreatedAt);
            deleteBtn = itemView.findViewById(R.id.deleteBtn);

            deleteBtn.setOnClickListener(v -> {
                int position = getAdapterPosition();
                if (position != RecyclerView.NO_POSITION && removeListener != null) {
                    removeListener.onRemoveClick(quotes.get(position));
                }
            });
        }

        void bind(Quote quote) {
            tvBookTitle.setText(quote.getBookTitle());
            tvQuoteText.setText(quote.getText());
            
            String dateStr = dateFormat.format(new Date(quote.getCreatedAt()));
            tvCreatedAt.setText(dateStr);
        }
    }
}
