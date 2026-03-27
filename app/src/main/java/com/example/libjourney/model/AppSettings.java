package com.example.libjourney.model;


public class AppSettings {
    private boolean darkMode;
    private int fontSize;
    private int lineSpacing;
    private int textAlignment;

    public static final int TEXT_ALIGN_LEFT = 0;
    public static final int TEXT_ALIGN_CENTER = 1;
    public static final int TEXT_ALIGN_JUSTIFY = 2;

    public AppSettings() {
        this.darkMode = false;
        this.fontSize = 16;
        this.lineSpacing = 1;
        this.textAlignment = TEXT_ALIGN_LEFT;
    }

    public boolean isDarkMode() {
        return darkMode;
    }

    public int getFontSize() {
        return fontSize;
    }

    public int getLineSpacing() {
        return lineSpacing;
    }

    public int getTextAlignment() {
        return textAlignment;
    }

    public void setDarkMode(boolean darkMode) {
        this.darkMode = darkMode;
    }

    public void setFontSize(int fontSize) {
        this.fontSize = fontSize;
    }

    public void setLineSpacing(int lineSpacing) {
        this.lineSpacing = lineSpacing;
    }

    public void setTextAlignment(int textAlignment) {
        this.textAlignment = textAlignment;
    }
}
