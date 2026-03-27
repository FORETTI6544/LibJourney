package com.example.libjourney.viewmodel;

import android.app.Application;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.net.Uri;

import androidx.annotation.NonNull;
import androidx.lifecycle.AndroidViewModel;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;

import com.example.libjourney.model.AppSettings;
import com.example.libjourney.model.Book;
import com.example.libjourney.model.Quote;
import com.example.libjourney.util.FB2Parser;

import java.util.ArrayList;
import java.util.List;

import android.util.Log;
import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

public class SharedViewModel extends AndroidViewModel {
    
    private static final String PREFS_NAME = "libjourney_prefs";
    private static final String KEY_LIBRARY = "library";
    private static final String KEY_LAST_OPENED_BOOK = "last_opened_book";
    private static final String KEY_QUOTES = "quotes";
    private static final String TAG = "SharedViewModel";
    
    private SharedPreferences prefs;
    private final MutableLiveData<List<Book>> library = new MutableLiveData<>(new ArrayList<>());
    private final MutableLiveData<List<Book>> recommendations = new MutableLiveData<>(new ArrayList<>());
    private final MutableLiveData<Book> currentBook = new MutableLiveData<>();
    private final MutableLiveData<List<Quote>> quotes = new MutableLiveData<>(new ArrayList<>());
    private final MutableLiveData<AppSettings> settings = new MutableLiveData<>(new AppSettings());
    private final MutableLiveData<Boolean> isInitialized = new MutableLiveData<>(false);
    public SharedViewModel(@NonNull Application application) {
        super(application);
        prefs = getApplication().getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);
    }
    public void initialize() {
        loadBooksFromStorage();
        
        loadQuotesFromStorage();
        
        isInitialized.setValue(true);
    }
    
    private void loadBooksFromStorage() {
        String json = prefs.getString(KEY_LIBRARY, null);
        if (json == null || json.isEmpty()) {
            return;
        }
        
        try {
            JSONArray array = new JSONArray(json);
            List<Book> books = new ArrayList<>();
            
            for (int i = 0; i < array.length(); i++) {
                JSONObject obj = array.getJSONObject(i);
                
                String filePath = obj.optString("filePath");
                if (filePath.isEmpty()) continue;
                
                Book book = new Book(filePath);
                
                Book.BookMetadata metadata = new Book.BookMetadata();
                metadata.setTitle(obj.optString("title"));
                metadata.setAuthor(obj.optString("author"));
                String coverId = obj.optString("coverId");
                metadata.setCoverId(coverId);
                metadata.setGenre(obj.optString("genre"));
                metadata.setDescription(obj.optString("description"));
                
                int currentPage = obj.optInt("currentPage", 1);
                book.setCurrentPage(currentPage);
                
                Log.d(TAG, "Попытка загрузки книги, filePath: " + filePath);
                
                boolean fileAccessible = isFileAccessible(getApplication(), filePath);
                Log.d(TAG, "Файл доступен: " + fileAccessible);
                
                if (coverId != null && !coverId.isEmpty()) {
                    try {
                        Uri uri = Uri.parse(filePath);
                        String coverBase64 = FB2Parser.extractCover(getApplication(), uri, coverId);
                        if (coverBase64 != null) {
                            metadata.setCoverBase64(coverBase64);
                            Log.d(TAG, "Обложка подгружена из FB2: filePath=" + filePath + ", coverId=" + coverId);
                        }
                    } catch (Exception e) {
                        e.printStackTrace();
                    }
                }
                
                book.setMetadata(metadata);
                books.add(book);
            }
            
            if (!books.isEmpty()) {
                library.setValue(books);
            }
            
        } catch (JSONException e) {
            e.printStackTrace();
        }
    }

    private void saveBooksToStorage() {
        List<Book> books = library.getValue();
        if (books == null || books.isEmpty()) {
            prefs.edit().remove(KEY_LIBRARY).apply();
            return;
        }
        
        JSONArray array = new JSONArray();
        for (Book book : books) {
            JSONObject obj = new JSONObject();
            try {
                obj.put("filePath", book.getFilePath());
                
                if (book.hasMetadata()) {
                    Book.BookMetadata m = book.getMetadata();
                    obj.put("title", m.getTitle() != null ? m.getTitle() : "");
                    obj.put("author", m.getAuthor() != null ? m.getAuthor() : "");
                    obj.put("coverId", m.getCoverId() != null ? m.getCoverId() : "");
                    obj.put("genre", m.getGenre() != null ? m.getGenre() : "");
                    obj.put("description", m.getDescription() != null ? m.getDescription() : "");
                }
                
                obj.put("currentPage", book.getCurrentPage());
                
                array.put(obj);
            } catch (JSONException e) {
                e.printStackTrace();
            }
        }
        
        prefs.edit().putString(KEY_LIBRARY, array.toString()).apply();
    }

    public LiveData<List<Book>> getLibrary() {
        return library;
    }

    public LiveData<List<Book>> getRecommendations() {
        return recommendations;
    }

    public LiveData<Book> getCurrentBook() {
        return currentBook;
    }

    public LiveData<List<Quote>> getQuotes() {
        return quotes;
    }

    public LiveData<AppSettings> getSettings() {
        return settings;
    }

    public LiveData<Boolean> getIsInitialized() {
        return isInitialized;
    }

    public Book addBookFromUri(Uri uri) {
        Context context = getApplication();
        
        if (!FB2Parser.isFb2File(context, uri)) {
            return null;
        }
        
        String uriString = uri.toString();
        
        if (isBookExists(uriString)) {
            Log.d(TAG, "Книга с таким путём уже существует: " + uriString);
            return null;
        }
        
        Book book = new Book(uriString);
        
        Book.BookMetadata metadata = FB2Parser.parse(context, uri);
        if (metadata != null) {
            book.setMetadata(metadata);
            
            if (metadata.getCoverBase64() != null && !metadata.getCoverBase64().isEmpty()) {
                Log.d(TAG, "Обложка загружена из FB2: filePath=" + uriString + ", coverId=" + metadata.getCoverId());
            }
        }
        
        addBook(book);
        
        return book;
    }
    
    public Book processBookUri(Uri uri, Context context) {
        if (uri == null) {
            return null;
        }
        
        try {
            context.getContentResolver().takePersistableUriPermission(
                uri,
                Intent.FLAG_GRANT_READ_URI_PERMISSION
            );
            Log.d(TAG, "Персистентная пермиссия получена для: " + uri);
        } catch (SecurityException e) {
            Log.w(TAG, "Не удалось получить персистентные права: " + e.getMessage());
        }
        
        return addBookFromUri(uri);
    }
    
    public boolean isBookExists(String filePath) {
        if (filePath == null || filePath.isEmpty()) {
            return false;
        }
        
        List<Book> currentLibrary = library.getValue();
        if (currentLibrary == null || currentLibrary.isEmpty()) {
            return false;
        }
        
        for (Book book : currentLibrary) {
            if (filePath.equals(book.getFilePath())) {
                return true;
            }
        }
        
        return false;
    }

    public boolean addBook(Book book) {
        if (book == null || book.getFilePath() == null) {
            return false;
        }
        
        if (isBookExists(book.getFilePath())) {
            Log.d(TAG, "Книга с таким путём уже существует: " + book.getFilePath());
            return false;
        }
        
        List<Book> currentLibrary = library.getValue();
        if (currentLibrary == null) {
            currentLibrary = new ArrayList<>();
        }
        currentLibrary.add(book);
        library.setValue(currentLibrary);
        
        saveBooksToStorage();
        
        logBookSavedToSp(book);
        
        return true;
    }
    
    private void logBookSavedToSp(Book book) {
        StringBuilder sb = new StringBuilder();
        sb.append("Книга сохранена в SharedPreferences: ");
        sb.append("filePath=").append(book.getFilePath());
        
        if (book.hasMetadata()) {
            Book.BookMetadata m = book.getMetadata();
            sb.append(", title=").append(m.getTitle());
            sb.append(", author=").append(m.getAuthor());
            sb.append(", coverId=").append(m.getCoverId());
            sb.append(", genre=").append(m.getGenre());
            sb.append(", description=").append(m.getDescription());
        }
        
        Log.d(TAG, sb.toString());
    }

    public void removeBook(Book book) {
        List<Book> currentLibrary = library.getValue();
        if (currentLibrary != null) {
            currentLibrary.remove(book);
            library.setValue(currentLibrary);
            
            Book current = currentBook.getValue();
            if (current != null && current.equals(book)) {
                currentBook.setValue(null);
            }
            
            saveBooksToStorage();
        }
    }

    public void setCurrentBook(Book book) {
        if (book != null) {
            book.markAsOpened();
            saveLastOpenedBook(book.getFilePath());
        }
        currentBook.setValue(book);
    }

    public void updateReadingPosition(int position) {
        Book book = currentBook.getValue();
        if (book != null) {
            book.setCurrentPosition(position);
            currentBook.setValue(book);
        }
    }

    public void updateBookPage(String filePath, int page) {
        List<Book> books = library.getValue();
        if (books != null) {
            for (Book book : books) {
                if (book.getFilePath() != null && book.getFilePath().equals(filePath)) {
                    book.setCurrentPage(page);
                    break;
                }
            }
            library.setValue(books);
            saveBooksToStorage();
        }
    }

    public void saveLastOpenedBook(String filePath) {
        prefs.edit().putString(KEY_LAST_OPENED_BOOK, filePath).apply();
    }

    public Book getLastOpenedBook() {
        String lastOpenedPath = prefs.getString(KEY_LAST_OPENED_BOOK, null);
        if (lastOpenedPath == null) {
            return null;
        }
        
        List<Book> books = library.getValue();
        if (books != null) {
            for (Book book : books) {
                if (book.getFilePath() != null && book.getFilePath().equals(lastOpenedPath)) {
                    return book;
                }
            }
        }
        return null;
    }

    public void addQuote(Quote quote) {
        List<Quote> currentQuotes = quotes.getValue();
        if (currentQuotes == null) {
            currentQuotes = new ArrayList<>();
        }
        currentQuotes.add(quote);
        quotes.setValue(currentQuotes);
        
        saveQuotesToStorage();
    }

    public void removeQuote(Quote quote) {
        List<Quote> currentQuotes = quotes.getValue();
        if (currentQuotes != null) {
            currentQuotes.remove(quote);
            quotes.setValue(currentQuotes);
            saveQuotesToStorage();
        }
    }

    private void loadQuotesFromStorage() {
        String json = prefs.getString(KEY_QUOTES, null);
        if (json == null || json.isEmpty()) {
            return;
        }
        
        try {
            JSONArray array = new JSONArray(json);
            List<Quote> loadedQuotes = new ArrayList<>();
            
            for (int i = 0; i < array.length(); i++) {
                JSONObject obj = array.getJSONObject(i);
                
                Quote quote = new Quote();
                quote.setId(obj.optString("id"));
                quote.setBookTitle(obj.optString("bookTitle"));
                quote.setText(obj.optString("text"));
                quote.setCreatedAt(obj.optLong("createdAt", System.currentTimeMillis()));
                
                loadedQuotes.add(quote);
            }
            
            if (!loadedQuotes.isEmpty()) {
                quotes.setValue(loadedQuotes);
            }
            
        } catch (JSONException e) {
            e.printStackTrace();
        }
    }

    private void saveQuotesToStorage() {
        List<Quote> currentQuotes = quotes.getValue();
        if (currentQuotes == null || currentQuotes.isEmpty()) {
            prefs.edit().remove(KEY_QUOTES).apply();
            return;
        }
        
        JSONArray array = new JSONArray();
        for (Quote quote : currentQuotes) {
            JSONObject obj = new JSONObject();
            try {
                obj.put("id", quote.getId());
                obj.put("bookTitle", quote.getBookTitle() != null ? quote.getBookTitle() : "");
                obj.put("text", quote.getText() != null ? quote.getText() : "");
                obj.put("createdAt", quote.getCreatedAt());
                array.put(obj);
            } catch (JSONException e) {
                e.printStackTrace();
            }
        }
        
        prefs.edit().putString(KEY_QUOTES, array.toString()).apply();
    }

    /**
     * Обновить настройки
     */
    public void updateSettings(AppSettings newSettings) {
        settings.setValue(newSettings);
    }

    /**
     * Обновить настройки темной темы
     */
    public void setDarkMode(boolean enabled) {
        AppSettings currentSettings = settings.getValue();
        if (currentSettings != null) {
            currentSettings.setDarkMode(enabled);
            settings.setValue(currentSettings);
        }
    }

    /**
     * Обновить размер шрифта
     */
    public void setFontSize(int size) {
        AppSettings currentSettings = settings.getValue();
        if (currentSettings != null) {
            currentSettings.setFontSize(size);
            settings.setValue(currentSettings);
        }
    }

    public void updateDarkMode(boolean isDark) {
        AppSettings currentSettings = settings.getValue();
        if (currentSettings != null) {
            currentSettings.setDarkMode(isDark);
            settings.setValue(currentSettings);
        }
    }

    public void updateFontSize(int fontSize) {
        AppSettings currentSettings = settings.getValue();
        if (currentSettings != null) {
            currentSettings.setFontSize(fontSize);
            settings.setValue(currentSettings);
        }
    }

    public void updateLineSpacing(float lineSpacing) {
        AppSettings currentSettings = settings.getValue();
        if (currentSettings != null) {
            currentSettings.setLineSpacing((int) lineSpacing);
            settings.setValue(currentSettings);
        }
    }

    public void updateTextAlignment(int alignment) {
        AppSettings currentSettings = settings.getValue();
        if (currentSettings != null) {
            currentSettings.setTextAlignment(alignment);
            settings.setValue(currentSettings);
        }
    }
    
    public Context getAppContext() {
        return getApplication();
    }
    
    /**
     * Проверить доступность файла по URI
     */
    private boolean isFileAccessible(Context context, String uriString) {
        if (uriString == null || uriString.isEmpty()) {
            return false;
        }
        
        try {
            Uri uri = Uri.parse(uriString);
            
            // Пробуем открыть InputStream для проверки доступности
            java.io.InputStream inputStream = context.getContentResolver().openInputStream(uri);
            if (inputStream != null) {
                inputStream.close();
                return true;
            }
            return false;
        } catch (Exception e) {
            Log.w(TAG, "Файл недоступен: " + uriString + ", ошибка: " + e.getMessage());
            return false;
        }
    }
}
