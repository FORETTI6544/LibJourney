package com.example.libjourney.adapter;

import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.util.Base64;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.example.libjourney.R;
import com.example.libjourney.model.Book;

import java.util.ArrayList;
import java.util.List;

public class BookAdapter extends RecyclerView.Adapter<BookAdapter.BookViewHolder> {

    private List<Book> books = new ArrayList<>();
    private OnBookClickListener bookListener;
    private OnRemoveClickListener removeListener;

    public interface OnBookClickListener {
        void onBookClick(Book book);
    }
    public interface OnRemoveClickListener {
        void onRemoveClick(Book book);
    }


    public void setOnBookClickListener(OnBookClickListener listener) {
        this.bookListener = listener;
    }
    public void setOnRemoveClickListener(OnRemoveClickListener listener) {
        this.removeListener = listener;
    }

    public void setBooks(List<Book> books) {
        this.books = books != null ? books : new ArrayList<>();
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public BookViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_book, parent, false);
        return new BookViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull BookViewHolder holder, int position) {
        Book book = books.get(position);
        holder.bind(book);
    }

    @Override
    public int getItemCount() {
        return books.size();
    }

    class BookViewHolder extends RecyclerView.ViewHolder {
        private final ImageView coverImage;
        private final TextView titleText;
        private final TextView authorText;
        private final View deleteBtn;

        BookViewHolder(@NonNull View itemView) {
            super(itemView);
            coverImage = itemView.findViewById(R.id.bookCover);
            titleText = itemView.findViewById(R.id.bookTitle);
            authorText = itemView.findViewById(R.id.bookAuthor);
            deleteBtn = itemView.findViewById(R.id.deleteBtn);

            int screenWidth = itemView.getContext().getResources().getDisplayMetrics().widthPixels;
            int itemWidth = screenWidth / 3;
            
            LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(itemWidth, ViewGroup.LayoutParams.WRAP_CONTENT);
            itemView.setLayoutParams(params);

            itemView.setOnClickListener(v -> {
                int position = getAdapterPosition();
                if (position != RecyclerView.NO_POSITION && bookListener != null) {
                    bookListener.onBookClick(books.get(position));
                }
            });

            deleteBtn.setOnClickListener(v -> {
                int position = getAdapterPosition();
                if (position != RecyclerView.NO_POSITION && removeListener != null) {
                    removeListener.onRemoveClick(books.get(position));
                }
            });
        }

        void bind(Book book) {
            if (book.hasMetadata() && book.getMetadata() != null) {
                titleText.setText(book.getMetadata().getTitle());
                authorText.setText(book.getMetadata().getAuthor());
                
                String coverBase64 = book.getMetadata().getCoverBase64();
                if (coverBase64 != null && !coverBase64.isEmpty()) {
                    try {
                        byte[] coverBytes = Base64.decode(coverBase64, Base64.DEFAULT);
                        Bitmap coverBitmap = BitmapFactory.decodeByteArray(coverBytes, 0, coverBytes.length);
                        if (coverBitmap != null) {
                            coverImage.setImageBitmap(coverBitmap);
                        } else {
                            coverImage.setImageResource(android.R.color.darker_gray);
                        }
                    } catch (Exception e) {
                        e.printStackTrace();
                        coverImage.setImageResource(android.R.color.darker_gray);
                    }
                } else {
                    coverImage.setImageResource(android.R.color.darker_gray);
                }
            } else {
                String fileName = book.getFilePath();
                if (fileName != null && fileName.contains("/")) {
                    fileName = fileName.substring(fileName.lastIndexOf("/") + 1);
                }
                titleText.setText(fileName);
                authorText.setText("Загрузка...");
                coverImage.setImageResource(android.R.color.darker_gray);
            }
        }
    }
}
