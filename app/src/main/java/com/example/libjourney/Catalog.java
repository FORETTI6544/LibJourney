package com.example.libjourney;

import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.NonNull;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.ViewModelProvider;
import androidx.navigation.fragment.NavHostFragment;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.example.libjourney.adapter.BookAdapter;
import com.example.libjourney.adapter.PlaceholderAdapter;
import com.example.libjourney.databinding.FragmentCatalogBinding;
import com.example.libjourney.model.Book;
import com.example.libjourney.viewmodel.SharedViewModel;

import java.util.List;

public class Catalog extends Fragment {

    private FragmentCatalogBinding binding;
    private SharedViewModel viewModel;
    
    private BookAdapter libraryAdapter;
    private BookAdapter recommendationsAdapter;
    private PlaceholderAdapter libraryPlaceholderAdapter;
    private PlaceholderAdapter recommendationsPlaceholderAdapter;
    
    private ActivityResultLauncher<Intent> filePickerLauncher;

    @Override
    public View onCreateView(
            @NonNull LayoutInflater inflater, ViewGroup container,
            Bundle savedInstanceState
    ) {

        binding = FragmentCatalogBinding.inflate(inflater, container, false);
        return binding.getRoot();

    }

    public void onViewCreated(@NonNull View view, Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        filePickerLauncher = registerForActivityResult(
                new ActivityResultContracts.StartActivityForResult(),
                result -> {
                    if (result.getResultCode() == android.app.Activity.RESULT_OK && result.getData() != null) {
                        Uri uri = result.getData().getData();
                        if (uri != null) {
                            String fileName = getFileNameFromUri(uri);
                            if (fileName != null && fileName.toLowerCase().endsWith(".fb2")) {
                                handleSelectedFile(uri);
                            } else {
                                Toast.makeText(requireContext(), 
                                    "Пожалуйста, выберите файл с расширением .fb2", 
                                    Toast.LENGTH_SHORT).show();
                            }
                        }
                    }
                }
        );

        viewModel = new ViewModelProvider(requireActivity()).get(SharedViewModel.class);

        setupAdapters();

        observeData();

        binding.continueBtn.setOnClickListener(v -> {
            Book lastBook = viewModel.getLastOpenedBook();
            if (lastBook != null) {
                viewModel.setCurrentBook(lastBook);
                NavHostFragment.findNavController(this).navigate(R.id.ReadingBookFragment);
            } else {
                Toast.makeText(requireContext(), "Нет книги для продолжения", Toast.LENGTH_SHORT).show();
            }
        });
    }

    private void handleSelectedFile(Uri uri) {
        if (uri == null) {
            return;
        }
        
        String uriString = uri.toString();
        if (viewModel.isBookExists(uriString)) {
            Toast.makeText(requireContext(), "Эта книга уже добавлена в библиотеку", Toast.LENGTH_SHORT).show();
            return;
        }
        
        Book newBook = viewModel.processBookUri(uri, requireContext());
        
        if (newBook != null) {
            String title = newBook.hasMetadata() ? newBook.getMetadata().getTitle() : "Книга";
            Toast.makeText(requireContext(), "Добавлено: " + title, Toast.LENGTH_SHORT).show();
        } else {
            Toast.makeText(requireContext(), "Не удалось добавить книгу. Убедитесь, что это FB2 файл.", Toast.LENGTH_LONG).show();
        }
    }
    
    private String getFileNameFromUri(Uri uri) {
        String fileName = null;
        
        if (uri.getScheme() != null && uri.getScheme().equals("content")) {
            android.database.Cursor cursor = null;
            try {
                cursor = requireContext().getContentResolver().query(uri, null, null, null, null);
                if (cursor != null && cursor.moveToFirst()) {
                    int nameIndex = cursor.getColumnIndex(android.provider.OpenableColumns.DISPLAY_NAME);
                    if (nameIndex != -1) {
                        fileName = cursor.getString(nameIndex);
                    }
                }
            } finally {
                if (cursor != null) {
                    cursor.close();
                }
            }
        }
        
        if (fileName == null) {
            fileName = uri.getLastPathSegment();
        }
        
        return fileName;
    }

    private void setupAdapters() {
        libraryAdapter = new BookAdapter();
        libraryAdapter.setOnBookClickListener(book -> {
            viewModel.setCurrentBook(book);
            NavHostFragment.findNavController(this).navigate(R.id.ReadingBookFragment);
        });
        libraryAdapter.setOnRemoveClickListener(book -> {
            viewModel.removeBook(book);
            Toast.makeText(requireContext(), "Книга удалена", Toast.LENGTH_SHORT).show();
        });

        recommendationsAdapter = new BookAdapter();
        recommendationsAdapter.setOnBookClickListener(book -> {
            boolean added = viewModel.addBook(book);
            if (added) {
                Toast.makeText(requireContext(), "Добавлено в библиотеку", Toast.LENGTH_SHORT).show();
            } else {
                Toast.makeText(requireContext(), "Эта книга уже добавлена в библиотеку", Toast.LENGTH_SHORT).show();
            }
        });

        libraryPlaceholderAdapter = new PlaceholderAdapter();
        libraryPlaceholderAdapter.setMessage("Добавьте книги в библиотеку");
        libraryPlaceholderAdapter.setShowButton(true);
        libraryPlaceholderAdapter.setOnAddClickListener(() -> {
            Intent intent = new Intent(Intent.ACTION_OPEN_DOCUMENT);
            intent.addCategory(Intent.CATEGORY_OPENABLE);
            intent.setType("*/*");
            intent.putExtra(Intent.EXTRA_MIME_TYPES, new String[]{"application/xml", "text/xml", "application/octet-stream"});
            intent.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION | Intent.FLAG_GRANT_PERSISTABLE_URI_PERMISSION);
            filePickerLauncher.launch(intent);
        });

        recommendationsPlaceholderAdapter = new PlaceholderAdapter();
        recommendationsPlaceholderAdapter.setMessage("Рекомендации скоро появятся");

        binding.libraryRecyclerView.setLayoutManager(
                new LinearLayoutManager(requireContext(), LinearLayoutManager.HORIZONTAL, false));
        
        binding.recommendationsRecyclerView.setLayoutManager(
                new LinearLayoutManager(requireContext(), LinearLayoutManager.HORIZONTAL, false));
    }

    private void observeData() {
        viewModel.getLibrary().observe(getViewLifecycleOwner(), books -> {
            updateLibraryView(books);
        });

        viewModel.getRecommendations().observe(getViewLifecycleOwner(), books -> {
            updateRecommendationsView(books);
        });

        viewModel.getCurrentBook().observe(getViewLifecycleOwner(), book -> {
            if (book != null) {
                binding.continueBtn.setText("Продолжить: " + (book.hasMetadata() ? book.getMetadata().getTitle() : "Чтение"));
                binding.continueBtn.setEnabled(true);
            } else {
                binding.continueBtn.setText("Нет книги для чтения");
                binding.continueBtn.setEnabled(false);
            }
        });
    }

    private void updateLibraryView(List<Book> books) {
        if (books == null || books.isEmpty()) {
            binding.libraryRecyclerView.setAdapter(libraryPlaceholderAdapter);
        } else {
            libraryAdapter.setBooks(books);
            binding.libraryRecyclerView.setAdapter(libraryAdapter);
        }
    }

    private void updateRecommendationsView(List<Book> books) {
        if (books == null || books.isEmpty()) {
            binding.recommendationsRecyclerView.setAdapter(recommendationsPlaceholderAdapter);
        } else {
            recommendationsAdapter.setBooks(books);
            binding.recommendationsRecyclerView.setAdapter(recommendationsAdapter);
        }
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }
}
