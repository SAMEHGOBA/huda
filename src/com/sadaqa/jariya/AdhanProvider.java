package com.sadaqa.jariya;

import android.content.ContentProvider;
import android.content.ContentValues;
import android.database.Cursor;
import android.net.Uri;
import android.os.ParcelFileDescriptor;
import java.io.File;
import java.io.FileNotFoundException;

public class AdhanProvider extends ContentProvider {
    @Override public boolean onCreate() { return true; }
    @Override public ParcelFileDescriptor openFile(Uri uri, String mode) throws FileNotFoundException {
        // content://com.sadaqa.jariya.adhan/widget/<file>  -> a widget background, decoded by the launcher
        if (uri != null && "widget".equals(uri.getLastPathSegment() == null ? "" : uri.getPathSegments().get(0))) {
            String name = uri.getLastPathSegment();
            File w = new File(getContext().getFilesDir(), name);
            return ParcelFileDescriptor.open(w, ParcelFileDescriptor.MODE_READ_ONLY);
        }
        File f = new File(getContext().getFilesDir(), "adhan_custom");
        return ParcelFileDescriptor.open(f, ParcelFileDescriptor.MODE_READ_ONLY);
    }
    @Override public String getType(Uri uri) {
        if (uri != null && uri.getPathSegments().size() > 1 && "widget".equals(uri.getPathSegments().get(0))) return "image/png";
        return "audio/*";
    }
    @Override public Cursor query(Uri u, String[] p, String s, String[] a, String o) { return null; }
    @Override public Uri insert(Uri u, ContentValues v) { return null; }
    @Override public int delete(Uri u, String s, String[] a) { return 0; }
    @Override public int update(Uri u, ContentValues v, String s, String[] a) { return 0; }
}
