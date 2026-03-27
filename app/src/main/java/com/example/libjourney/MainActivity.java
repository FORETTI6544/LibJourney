package com.example.libjourney;

import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.view.MenuItem;
import android.view.View;
import android.widget.Button;
import android.widget.ImageButton;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.appcompat.app.AppCompatActivity;
import androidx.drawerlayout.widget.DrawerLayout;
import androidx.lifecycle.ViewModelProvider;
import androidx.navigation.NavController;
import androidx.navigation.Navigation;
import androidx.navigation.fragment.NavHostFragment;
import androidx.navigation.ui.NavigationUI;

import com.google.android.material.navigation.NavigationView;

import com.example.libjourney.databinding.ActivityMainBinding;
import com.example.libjourney.viewmodel.SharedViewModel;
import androidx.core.view.GravityCompat;

public class MainActivity extends AppCompatActivity {

    private ActivityMainBinding binding;
    private DrawerLayout drawerLayout;
    private NavigationView navigationView;
    private SharedViewModel sharedViewModel;
    private NavController navController;
    
    private ActivityResultLauncher<Intent> filePickerLauncher;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        sharedViewModel = new ViewModelProvider(this).get(SharedViewModel.class);
        
        sharedViewModel.initialize();
        
        binding = ActivityMainBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        drawerLayout = binding.drawerLayout;
        navigationView = binding.navView;
        ImageButton menuButton = binding.menu;
        menuButton.setOnClickListener(v -> {
            drawerLayout.openDrawer(GravityCompat.END);
        });

        ImageButton btnBack = binding.btnBack;
        btnBack.setOnClickListener(v -> {
            if (navController != null && navController.getCurrentDestination() != null) {
                if (navController.getCurrentDestination().getId() == R.id.ReadingBookFragment) {
                    navController.popBackStack();
                }
            }
        });
        
        filePickerLauncher = registerForActivityResult(
                new ActivityResultContracts.StartActivityForResult(),
                result -> {
                    if (result.getResultCode() == android.app.Activity.RESULT_OK && result.getData() != null) {
                        Uri uri = result.getData().getData();
                        if (uri != null) {
                            String fileName = getFileNameFromUri(uri);
                            if (fileName != null && fileName.toLowerCase().endsWith(".fb2")) {
                                String uriString = uri.toString();
                                if (sharedViewModel.isBookExists(uriString)) {
                                    android.widget.Toast.makeText(this, 
                                        "Эта книга уже добавлена в библиотеку", 
                                        android.widget.Toast.LENGTH_SHORT).show();
                                } else {
                                    sharedViewModel.processBookUri(uri, this);
                                }
                            } else {
                                android.widget.Toast.makeText(this, 
                                    "Пожалуйста, выберите файл с расширением .fb2", 
                                    android.widget.Toast.LENGTH_SHORT).show();
                            }
                        }
                    }
                }
        );

        NavHostFragment navHostFragment =
                (NavHostFragment) getSupportFragmentManager()
                        .findFragmentById(R.id.nav_host_fragment_content_main);

        navController = navHostFragment.getNavController();
        
        navController.addOnDestinationChangedListener((controller, destination, arguments) -> {
            updateToolbar(destination.getId());
        });
        navigationView.setNavigationItemSelectedListener(new NavigationView.OnNavigationItemSelectedListener() {
            @Override
            public boolean onNavigationItemSelected(MenuItem item) {
                int id = item.getItemId();
                
                if (id == R.id.nav_catalog) {
                    navController.navigate(R.id.CatalogFragment);
                } else if (id == R.id.nav_quotes) {
                    navController.navigate(R.id.QuotesFragment);
                } else if (id == R.id.nav_load) {
                    openFilePicker();
                } else if (id == R.id.nav_settings) {
                    navController.navigate(R.id.SettingsFragment);
                }

                drawerLayout.closeDrawer(GravityCompat.END);
                return true;
            }
        });
    }
    
    private void openFilePicker() {
        Intent intent = new Intent(Intent.ACTION_OPEN_DOCUMENT);
        intent.addCategory(Intent.CATEGORY_OPENABLE);
        intent.setType("*/*");
        intent.putExtra(Intent.EXTRA_MIME_TYPES, new String[]{"application/xml", "text/xml", "application/octet-stream"});
        intent.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION | Intent.FLAG_GRANT_PERSISTABLE_URI_PERMISSION);
        filePickerLauncher.launch(intent);
    }
    
    private String getFileNameFromUri(Uri uri) {
        String fileName = null;
        
        if (uri.getScheme() != null && uri.getScheme().equals("content")) {
            android.database.Cursor cursor = null;
            try {
                cursor = getContentResolver().query(uri, null, null, null, null);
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
    
    private void updateToolbar(int destinationId) {
        ImageButton btnBack = binding.btnBack;
        android.widget.TextView toolbarTitle = binding.toolbarTitle;
        
        if (destinationId == R.id.ReadingBookFragment) {
            btnBack.setVisibility(View.VISIBLE);
            toolbarTitle.setText("Чтение книги");
        } else if (destinationId == R.id.CatalogFragment) {
            btnBack.setVisibility(View.INVISIBLE);
            toolbarTitle.setText("Каталог");
        } else if (destinationId == R.id.QuotesFragment) {
            btnBack.setVisibility(View.INVISIBLE);
            toolbarTitle.setText("Цитаты");
        } else if (destinationId == R.id.SettingsFragment) {
            btnBack.setVisibility(View.INVISIBLE);
            toolbarTitle.setText("Настройки");
        } else {
            btnBack.setVisibility(View.INVISIBLE);
            toolbarTitle.setText("Библиотека");
        }
    }
}
