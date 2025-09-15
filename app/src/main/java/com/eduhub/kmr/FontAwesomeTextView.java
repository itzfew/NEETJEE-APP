package com.eduhub.kmr;

import android.content.Context;
import android.graphics.Typeface;
import android.util.AttributeSet;
import android.util.Log;
import android.widget.TextView;

public class FontAwesomeTextView extends TextView {
    private static final String TAG = "FontAwesomeTextView";

    public FontAwesomeTextView(Context context) {
        super(context);
        init();
    }

    public FontAwesomeTextView(Context context, AttributeSet attrs) {
        super(context, attrs);
        init();
    }

    public FontAwesomeTextView(Context context, AttributeSet attrs, int defStyle) {
        super(context, attrs, defStyle);
        init();
    }

    private void init() {
        try {
            Typeface typeface = Typeface.createFromAsset(getContext().getAssets(), "fonts/fontawesome-webfont.ttf");
            setTypeface(typeface);
        } catch (Exception e) {
            Log.e(TAG, "Failed to load FontAwesome font", e);
            setTypeface(Typeface.DEFAULT);
        }
    }
}
