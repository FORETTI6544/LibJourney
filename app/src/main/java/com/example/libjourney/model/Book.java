package com.example.libjourney.model;

public class Book {
    private String filePath;
    private int currentPosition;
    private int currentPage;
    private long lastOpened;
    private boolean isRead;
    
    private BookMetadata metadata;

    public Book() {
        this.currentPosition = 0;
        this.currentPage = 1;
        this.isRead = false;
    }

    public Book(String filePath) {
        this();
        this.filePath = filePath;
    }

    public String getFilePath() {
        return filePath;
    }

    public void setFilePath(String filePath) {
        this.filePath = filePath;
    }

    public int getCurrentPosition() {
        return currentPosition;
    }

    public void setCurrentPosition(int currentPosition) {
        this.currentPosition = currentPosition;
    }

    public int getCurrentPage() {
        return currentPage;
    }

    public void setCurrentPage(int currentPage) {
        this.currentPage = currentPage;
    }

    public long getLastOpened() {
        return lastOpened;
    }

    public void setLastOpened(long lastOpened) {
        this.lastOpened = lastOpened;
    }

    public boolean isRead() {
        return isRead;
    }

    public void setRead(boolean read) {
        isRead = read;
    }

    public BookMetadata getMetadata() {
        return metadata;
    }

    public void setMetadata(BookMetadata metadata) {
        this.metadata = metadata;
    }

    public boolean hasMetadata() {
        return metadata != null;
    }

    public void markAsOpened() {
        this.lastOpened = System.currentTimeMillis();
    }

    public static class BookMetadata {
        private String title;
        private String author;
        private String coverId;
        private String coverBase64;
        private String description;
        private String genre;

        public String getTitle() {
            return title;
        }

        public void setTitle(String title) {
            this.title = title;
        }

        public String getAuthor() {
            return author;
        }

        public void setAuthor(String author) {
            this.author = author;
        }

        public String getCoverId() {
            return coverId;
        }

        public void setCoverId(String coverId) {
            this.coverId = coverId;
        }

        public String getCoverBase64() {
            return coverBase64;
        }

        public void setCoverBase64(String coverBase64) {
            this.coverBase64 = coverBase64;
        }

        public String getDescription() {
            return description;
        }

        public void setDescription(String description) {
            this.description = description;
        }

        public String getGenre() {
            return genre;
        }

        public void setGenre(String genre) {
            this.genre = genre;
        }
    }
}
