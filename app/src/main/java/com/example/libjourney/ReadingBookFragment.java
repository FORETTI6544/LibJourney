package com.example.libjourney;

import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.net.Uri;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.util.Base64;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.ImageView;
import android.widget.TextView;
import android.widget.Toast;
import android.graphics.Paint;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.ViewModelProvider;
import androidx.navigation.fragment.NavHostFragment;

import com.example.libjourney.databinding.FragmentReadingBookBinding;
import com.example.libjourney.model.Book;
import com.example.libjourney.model.Quote;
import com.example.libjourney.util.FB2Parser;
import com.example.libjourney.viewmodel.SharedViewModel;
import com.example.libjourney.model.AppSettings;

public class ReadingBookFragment extends Fragment {

    private FragmentReadingBookBinding binding;
    private SharedViewModel viewModel;
    
    private static final int CHARS_PER_PAGE = 2000;
    private String fullBookText = "";
    private int currentPage = 1;
    private int totalPages = 1;

    @Override
    public View onCreateView(
            @NonNull LayoutInflater inflater, ViewGroup container,
            Bundle savedInstanceState
    ) {
        binding = FragmentReadingBookBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    public void onViewCreated(@NonNull View view, Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        viewModel = new ViewModelProvider(requireActivity()).get(SharedViewModel.class);

        viewModel.getCurrentBook().observe(getViewLifecycleOwner(), book -> {
            if (book != null) {
                displayBook(book);
            } else {
                NavHostFragment.findNavController(this).popBackStack();
            }
        });

        viewModel.getSettings().observe(getViewLifecycleOwner(), settings -> {
            applySettings(settings);
        });
        
        binding.btnPrevPage.setOnClickListener(v -> {
            if (currentPage > 1) {
                currentPage--;
                updatePage();
            }
        });
        
        binding.btnNextPage.setOnClickListener(v -> {
            if (currentPage < totalPages) {
                currentPage++;
                updatePage();
            }
        });
        
        binding.bookContent.setCustomSelectionActionModeCallback(new android.view.ActionMode.Callback() {
            @Override
            public boolean onCreateActionMode(android.view.ActionMode mode, android.view.Menu menu) {
                int start = binding.bookContent.getSelectionStart();
                int end = binding.bookContent.getSelectionEnd();
                
                if (start >= 0 && end > start) {
                    CharSequence selectedText = binding.bookContent.getText().subSequence(start, end);
                    showQuoteSavePanel(selectedText.toString());
                }
                return true;
            }
            
            @Override
            public boolean onPrepareActionMode(android.view.ActionMode mode, android.view.Menu menu) {
                return false;
            }
            
            @Override
            public boolean onActionItemClicked(android.view.ActionMode mode, android.view.MenuItem item) {
                return false;
            }
            
            @Override
            public void onDestroyActionMode(android.view.ActionMode mode) {
                hideQuoteSavePanel();
            }
        });
        
        binding.bookContent.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {}
            
            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {}
            
            @Override
            public void afterTextChanged(Editable s) {
                int start = binding.bookContent.getSelectionStart();
                int end = binding.bookContent.getSelectionEnd();
                
                if (start >= 0 && end > start) {
                    CharSequence selectedText = binding.bookContent.getText().subSequence(start, end);
                    showQuoteSavePanel(selectedText.toString());
                } else {
                    hideQuoteSavePanel();
                }
            }
        });
        
        binding.btnSaveQuote.setOnClickListener(v -> {
            String selectedText = binding.tvSelectedQuote.getText().toString();
            saveQuote(selectedText);
        });
    }
    
    private void showQuoteSavePanel(String selectedText) {
        if (selectedText != null && !selectedText.isEmpty()) {
            binding.tvSelectedQuote.setText(selectedText);
            binding.quoteSaveLayout.setVisibility(View.VISIBLE);
        }
    }
    
    private void hideQuoteSavePanel() {
        binding.quoteSaveLayout.setVisibility(View.GONE);
    }
    
    private void saveQuote(String text) {
        Book book = viewModel.getCurrentBook().getValue();
        String bookTitle = "";
        
        if (book != null && book.hasMetadata()) {
            bookTitle = book.getMetadata().getTitle();
            if (bookTitle == null || bookTitle.isEmpty()) {
                bookTitle = "Без названия";
            }
        }
        
        Quote quote = new Quote(bookTitle, text);
        viewModel.addQuote(quote);
        
        Toast.makeText(requireContext(), "Цитата сохранена", Toast.LENGTH_SHORT).show();
        hideQuoteSavePanel();
    }

    private void displayBook(Book book) {
        String title = book.hasMetadata() && book.getMetadata().getTitle() != null 
            ? book.getMetadata().getTitle() 
            : "Без названия";
        binding.bookTitle.setText(title);

        String author = book.hasMetadata() && book.getMetadata().getAuthor() != null 
            ? book.getMetadata().getAuthor() 
            : "Неизвестный автор";
        binding.bookAuthor.setText(author);

        if (book.hasMetadata() && book.getMetadata().getCoverBase64() != null) {
            try {
                byte[] coverBytes = Base64.decode(book.getMetadata().getCoverBase64(), Base64.DEFAULT);
                Bitmap coverBitmap = BitmapFactory.decodeByteArray(coverBytes, 0, coverBytes.length);
                binding.bookCover.setImageBitmap(coverBitmap);
            } catch (Exception e) {
                binding.bookCover.setImageResource(android.R.drawable.ic_menu_gallery);
            }
        } else {
            binding.bookCover.setImageResource(android.R.drawable.ic_menu_gallery);
        }

        loadBookText(book.getFilePath());
        
        binding.bookContent.setTextIsSelectable(true);
    }

    private void loadBookText(String filePath) {
        try {
            Uri uri = Uri.parse(filePath);
            fullBookText = FB2Parser.extractBookText(requireContext(), uri);
            
            if (fullBookText != null && !fullBookText.isEmpty()) {
                totalPages = (int) Math.ceil((double) fullBookText.length() / CHARS_PER_PAGE);
                if (totalPages < 1) totalPages = 1;
                
                Book book = viewModel.getCurrentBook().getValue();
                if (book != null) {
                    currentPage = book.getCurrentPage();
                    if (currentPage < 1) currentPage = 1;
                    if (currentPage > totalPages) currentPage = totalPages;
                } else {
                    currentPage = 1;
                }
                
                updatePage();
            } else {
                binding.bookContent.setText("Не удалось загрузить текст книги");
            }
        } catch (Exception e) {
            binding.bookContent.setText("Ошибка загрузки книги: " + e.getMessage());
        }
    }
    
    private void updatePage() {
        int startIndex = (currentPage - 1) * CHARS_PER_PAGE;
        int endIndex = Math.min(startIndex + CHARS_PER_PAGE, fullBookText.length());
        
        String pageText = fullBookText.substring(startIndex, endIndex);
        binding.bookContent.setText(pageText);
        
        binding.tvPageInfo.setText("Стр. " + currentPage + "/" + totalPages);
        
        binding.btnPrevPage.setEnabled(currentPage > 1);
        binding.btnNextPage.setEnabled(currentPage < totalPages);
        
        if (viewModel.getCurrentBook().getValue() != null) {
            viewModel.updateBookPage(viewModel.getCurrentBook().getValue().getFilePath(), currentPage);
        }
        
        binding.scrollView.scrollTo(0, 0);
    }

    private void applySettings(AppSettings settings) {
        if (settings == null) return;

        binding.bookContent.setTextSize(settings.getFontSize());
        binding.bookContent.setLineSpacing(0, settings.getLineSpacing());

        int alignment = settings.getTextAlignment();
        if (alignment == AppSettings.TEXT_ALIGN_CENTER) {
            binding.bookContent.setGravity(android.view.Gravity.CENTER_HORIZONTAL);
        } else if (alignment == AppSettings.TEXT_ALIGN_JUSTIFY) {
            binding.bookContent.setGravity(android.view.Gravity.LEFT);
            binding.bookContent.setJustificationMode(android.text.Layout.JUSTIFICATION_MODE_INTER_WORD);
        } else {
            binding.bookContent.setGravity(android.view.Gravity.LEFT);
            binding.bookContent.setJustificationMode(android.text.Layout.JUSTIFICATION_MODE_NONE);
        }
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }
}
