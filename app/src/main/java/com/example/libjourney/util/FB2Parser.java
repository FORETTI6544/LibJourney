package com.example.libjourney.util;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.net.Uri;
import android.util.Base64;
import android.util.Log;
import android.util.Xml;

import com.example.libjourney.model.Book.BookMetadata;

import org.xmlpull.v1.XmlPullParser;
import org.xmlpull.v1.XmlPullParserException;

import java.io.IOException;
import java.io.InputStream;
import java.util.HashMap;
import java.util.Map;

public class FB2Parser {
    
    private static final String TAG = "FB2Parser";
    
    private static final String TAG_TITLE_INFO = "title-info";
    private static final String TAG_BOOK_TITLE = "book-title";
    private static final String TAG_AUTHOR = "author";
    private static final String TAG_FIRST_NAME = "first-name";
    private static final String TAG_MIDDLE_NAME = "middle-name";
    private static final String TAG_LAST_NAME = "last-name";
    private static final String TAG_GENRE = "genre";
    private static final String TAG_ANNOTATION = "annotation";
    private static final String TAG_COVERPAGE = "coverpage";
    private static final String TAG_IMAGE = "image";
    private static final String TAG_BINARY = "binary";
    
    private static final String FB2_NAMESPACE = "http://www.gribuser.ru/xml/fictionbook/2.0";
    private static final String XLINK_NAMESPACE = "http://www.w3.org/1999/xlink";

    public static BookMetadata parse(Context context, Uri uri) {
        try (InputStream inputStream = context.getContentResolver().openInputStream(uri)) {
            if (inputStream == null) {
                return null;
            }
            return parseStream(inputStream);
        } catch (IOException e) {
            e.printStackTrace();
            return null;
        }
    }
    

    private static BookMetadata parseStream(InputStream inputStream) {
        BookMetadata metadata = new BookMetadata();
        
        Map<String, String> binaryMap = new HashMap<>();
        String coverId = null;
        
        try {
            XmlPullParser parser = Xml.newPullParser();
            parser.setFeature(XmlPullParser.FEATURE_PROCESS_NAMESPACES, false);
            parser.setInput(inputStream, null);
            
            int eventType = parser.getEventType();
            boolean inTitleInfo = false;
            boolean inAnnotation = false;
            boolean inCoverpage = false;
            boolean inAuthor = false;
            boolean inFirstName = false;
            boolean inMiddleName = false;
            boolean inLastName = false;
            boolean inBinary = false;
            
            StringBuilder annotationText = new StringBuilder();
            String firstName = "";
            String middleName = "";
            String lastName = "";
            String currentBinaryId = null;
            
            while (eventType != XmlPullParser.END_DOCUMENT) {
                String tagName = parser.getName();
                
                switch (eventType) {
                    case XmlPullParser.START_TAG:
                        if (tagName == null) {
                            break;
                        }
                        
                        if (TAG_TITLE_INFO.equals(tagName)) {
                            inTitleInfo = true;
                            Log.d(TAG, "Found title-info");
                        } else if (TAG_BOOK_TITLE.equals(tagName) && inTitleInfo) {
                            if (parser.next() == XmlPullParser.TEXT) {
                                String title = parser.getText();
                                if (title != null) {
                                    title = title.trim();
                                    if (!title.isEmpty()) {
                                        metadata.setTitle(title);
                                        Log.d(TAG, "Found title: " + title);
                                    }
                                }
                            }
                        } else if (TAG_GENRE.equals(tagName) && inTitleInfo) {
                            if (parser.next() == XmlPullParser.TEXT) {
                                String genre = parser.getText();
                                if (genre != null && !genre.trim().isEmpty()) {
                                    metadata.setGenre(genre.trim());
                                    Log.d(TAG, "Found genre: " + genre);
                                }
                            }
                        } else if (TAG_AUTHOR.equals(tagName) && inTitleInfo) {
                            inAuthor = true;
                            Log.d(TAG, "Found author (in title-info)");
                        } else if (TAG_FIRST_NAME.equals(tagName) && inAuthor) {
                            inFirstName = true;
                        } else if (TAG_MIDDLE_NAME.equals(tagName) && inAuthor) {
                            inMiddleName = true;
                        } else if (TAG_LAST_NAME.equals(tagName) && inAuthor) {
                            inLastName = true;
                        } else if (TAG_ANNOTATION.equals(tagName)) {
                            inAnnotation = true;
                        } else if (TAG_COVERPAGE.equals(tagName)) {
                            inCoverpage = true;
                            Log.d(TAG, "Found coverpage");
                        } else if (TAG_IMAGE.equals(tagName)) {
                            String href = getAttributeValue(parser, "href", "l:href");
                            
                            Log.d(TAG, "Found image, href: " + href);
                            
                            if (href != null && inCoverpage) {
                                if (href.startsWith("#")) {
                                    coverId = href.substring(1);
                                } else {
                                    coverId = href;
                                }
                                Log.d(TAG, "Cover ID: " + coverId);
                            }
                        } else if (TAG_BINARY.equals(tagName)) {
                            String binaryId = getAttributeValue(parser, "id");
                            String contentType = getAttributeValue(parser, "content-type");
                            
                            if (binaryId != null && contentType != null && contentType.startsWith("image/")) {
                                currentBinaryId = binaryId;
                                inBinary = true;
                                Log.d(TAG, "Found binary image, id: " + binaryId);
                            }
                        }
                        break;
                        
                    case XmlPullParser.TEXT:
                        String text = parser.getText();
                        if (text != null && !text.trim().isEmpty()) {
                            if (inFirstName) {
                                firstName = text.trim();
                                inFirstName = false;
                                Log.d(TAG, "First name: " + firstName);
                            } else if (inMiddleName) {
                                middleName = text.trim();
                                inMiddleName = false;
                                Log.d(TAG, "Middle name: " + middleName);
                            } else if (inLastName) {
                                lastName = text.trim();
                                inLastName = false;
                                Log.d(TAG, "Last name: " + lastName);
                            } else if (inAnnotation) {
                                annotationText.append(text);
                            } else if (inBinary && currentBinaryId != null) {
                                binaryMap.put(currentBinaryId, text.trim());
                                inBinary = false;
                                currentBinaryId = null;
                            }
                        }
                        break;
                        
                    case XmlPullParser.END_TAG:
                        if (tagName == null) {
                            break;
                        }
                        
                        if (TAG_TITLE_INFO.equals(tagName)) {
                            inTitleInfo = false;
                        } else if (TAG_AUTHOR.equals(tagName)) {
                            // Формируем полное имя автора только если мы внутри title-info
                            if (inTitleInfo) {
                                // Проверяем, что это настоящее имя (не программа/редактор)
                                // Имя не должно содержать даты или слова типа "Editor", "Release"
                                boolean isValidAuthor = true;
                                String lowerFirstName = firstName.toLowerCase();
                                String lowerLastName = lastName.toLowerCase();
                                
                                if (firstName.matches(".*\\d{4}.*") || lastName.matches(".*\\d{4}.*")) {
                                    isValidAuthor = false;
                                }
                                if (lowerFirstName.contains("editor") || lowerFirstName.contains("release") || 
                                    lowerLastName.contains("editor") || lowerLastName.contains("release")) {
                                    isValidAuthor = false;
                                }
                                
                                String existingAuthor = metadata.getAuthor();
                                if (existingAuthor != null && !existingAuthor.isEmpty()) {
                                    isValidAuthor = false;
                                }
                                
                                if (isValidAuthor) {
                                    String author = "";
                                    if (!firstName.isEmpty()) {
                                        author = firstName;
                                    }
                                    if (!middleName.isEmpty()) {
                                        if (!author.isEmpty()) {
                                            author += " ";
                                        }
                                        author += middleName;
                                    }
                                    if (!lastName.isEmpty()) {
                                        if (!author.isEmpty()) {
                                            author += " ";
                                        }
                                        author += lastName;
                                    }
                                    metadata.setAuthor(author);
                                    Log.d(TAG, "Full author: " + author);
                                } else {
                                    Log.d(TAG, "Skipping invalid author: first=" + firstName + ", last=" + lastName);
                                }
                            }
                            inAuthor = false;
                            firstName = "";
                            middleName = "";
                            lastName = "";
                        } else if (TAG_ANNOTATION.equals(tagName)) {
                            String annotation = annotationText.toString().trim();
                            // Удаляем лишние переносы строк
                            annotation = annotation.replaceAll("\\s+", " ");
                            metadata.setDescription(annotation);
                            inAnnotation = false;
                            annotationText.setLength(0);
                        } else if (TAG_COVERPAGE.equals(tagName)) {
                            inCoverpage = false;
                        }
                        break;
                }
                
                eventType = parser.next();
            }
            
            Log.d(TAG, "Looking for cover with id: " + coverId);
            Log.d(TAG, "Binary map keys: " + binaryMap.keySet());
            
            metadata.setCoverId(coverId);
            
            if (coverId != null && binaryMap.containsKey(coverId)) {
                String coverBase64 = binaryMap.get(coverId);
                metadata.setCoverBase64(coverBase64);
                Log.d(TAG, "Cover found! coverId=" + coverId);
            } else {
                Log.w(TAG, "Cover not found! coverId=" + coverId + ", hasKey=" + (coverId != null ? binaryMap.containsKey(coverId) : "null"));
            }
            
            Log.d(TAG, "Final metadata: title=" + metadata.getTitle() + ", author=" + metadata.getAuthor());
            return metadata;
            
        } catch (XmlPullParserException | IOException e) {
            Log.e(TAG, "Error parsing FB2: " + e.getMessage());
            e.printStackTrace();
            return null;
        }
    }

    private static String getAttributeValue(XmlPullParser parser, String... attrNames) {
        for (String attrName : attrNames) {
            String value = parser.getAttributeValue(null, attrName);
            if (value != null) {
                return value;
            }
        }
        return null;
    }

    public static boolean isFb2File(Context context, Uri uri) {
        try (InputStream inputStream = context.getContentResolver().openInputStream(uri)) {
            if (inputStream == null) return false;
            
            byte[] header = new byte[100];
            int bytesRead = inputStream.read(header);
            if (bytesRead <= 0) return false;
            
            String headerStr = new String(header, 0, bytesRead);
            return headerStr.contains("FictionBook") || headerStr.contains("fictionbook");
        } catch (IOException e) {
            return false;
        }
    }
    
    public static String extractCover(Context context, Uri uri, String coverId) {
        if (coverId == null || coverId.isEmpty()) {
            return null;
        }
        
        try (InputStream inputStream = context.getContentResolver().openInputStream(uri)) {
            if (inputStream == null) {
                return null;
            }
            return extractCoverFromStream(inputStream, coverId);
        } catch (IOException e) {
            e.printStackTrace();
            return null;
        }
    }
    
    private static String extractCoverFromStream(InputStream inputStream, String coverId) {
        Map<String, String> binaryMap = new HashMap<>();
        
        try {
            XmlPullParser parser = Xml.newPullParser();
            parser.setFeature(XmlPullParser.FEATURE_PROCESS_NAMESPACES, false);
            parser.setInput(inputStream, null);
            
            int eventType = parser.getEventType();
            boolean inBinary = false;
            String currentBinaryId = null;
            
            while (eventType != XmlPullParser.END_DOCUMENT) {
                String tagName = parser.getName();
                
                switch (eventType) {
                    case XmlPullParser.START_TAG:
                        if (TAG_BINARY.equals(tagName)) {
                            String binaryId = parser.getAttributeValue(null, "id");
                            String contentType = parser.getAttributeValue(null, "content-type");
                            
                            if (binaryId != null && contentType != null && contentType.startsWith("image/")) {
                                currentBinaryId = binaryId;
                                inBinary = true;
                            }
                        }
                        break;
                        
                    case XmlPullParser.TEXT:
                        String text = parser.getText();
                        if (inBinary && currentBinaryId != null && text != null) {
                            binaryMap.put(currentBinaryId, text.trim());
                            inBinary = false;
                            currentBinaryId = null;
                        }
                        break;
                }
                
                eventType = parser.next();
            }
            
            if (binaryMap.containsKey(coverId)) {
                return binaryMap.get(coverId);
            }
            
        } catch (XmlPullParserException | IOException e) {
            e.printStackTrace();
        }
        
        return null;
    }
    
    public static String extractBookText(Context context, Uri uri) {
        try (InputStream inputStream = context.getContentResolver().openInputStream(uri)) {
            if (inputStream == null) {
                return null;
            }
            return extractBookTextFromStream(inputStream);
        } catch (IOException e) {
            e.printStackTrace();
            return null;
        }
    }
    
    private static String extractBookTextFromStream(InputStream inputStream) {
        StringBuilder bookText = new StringBuilder();
        
        try {
            XmlPullParser parser = Xml.newPullParser();
            parser.setFeature(XmlPullParser.FEATURE_PROCESS_NAMESPACES, false);
            parser.setInput(inputStream, null);
            
            int eventType = parser.getEventType();
            boolean inBody = false;
            boolean inSection = false;
            
            while (eventType != XmlPullParser.END_DOCUMENT) {
                String tagName = parser.getName();
                
                switch (eventType) {
                    case XmlPullParser.START_TAG:
                        if (tagName != null) {
                            if (tagName.equals("body")) {
                                inBody = true;
                            } else if (tagName.equals("section") && inBody) {
                                inSection = true;
                            } else if ((tagName.equals("p") || tagName.equals("empty-line")) && inSection) {
                                if (parser.next() == XmlPullParser.TEXT) {
                                    String text = parser.getText();
                                    if (text != null && !text.trim().isEmpty()) {
                                        bookText.append(text.trim()).append("\n\n");
                                    }
                                }
                            }
                        }
                        break;
                        
                    case XmlPullParser.END_TAG:
                        if (tagName != null) {
                            if (tagName.equals("body")) {
                                inBody = false;
                                inSection = false;
                            } else if (tagName.equals("section")) {
                                inSection = false;
                            }
                        }
                        break;
                }
                
                eventType = parser.next();
            }
            
            return bookText.toString();
            
        } catch (XmlPullParserException | IOException e) {
            e.printStackTrace();
            return null;
        }
    }
}
