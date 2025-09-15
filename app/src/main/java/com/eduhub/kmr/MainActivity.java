package com.eduhub.kmr;

import android.app.Activity;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.net.Uri;
import android.os.AsyncTask;
import android.os.Bundle;
import android.support.v4.widget.DrawerLayout;
import android.support.v4.widget.SwipeRefreshLayout;
import android.text.Editable;
import android.text.TextWatcher;
import android.util.Log;
import android.view.Gravity;
import android.view.LayoutInflater;
import android.view.MenuItem;
import android.view.View;
import android.view.ViewGroup;
import android.widget.AdapterView;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.EditText;
import android.widget.HorizontalScrollView;
import android.widget.LinearLayout;
import android.widget.ListView;
import android.widget.ProgressBar;
import android.widget.TextView;
import android.widget.Toast;

import org.xmlpull.v1.XmlPullParser;
import org.xmlpull.v1.XmlPullParserFactory;

import java.io.BufferedInputStream;
import java.io.InputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.Date;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;

public class MainActivity extends Activity {
    private DrawerLayout drawerLayout;
    private ListView navList;
    private LinearLayout postsContainer;
    private ListView suggestionList;
    private SwipeRefreshLayout swipeRefresh;
    private ProgressBar progressBar;
    private Typeface fontAwesome;
    private static final String TAG = "MainActivity";
    private String[] navItems = {
		"\uf015 Home",
		"\uf0f1 NEET Resources",
		"\uf19d JEE Resources",
		"\uf0e0 Contact Us",
		"\uf02e Bookmarks"
    };
    private String[] navTooltips = {
		"Home Screen",
		"Opening NEET Resources",
		"Opening JEE Resources",
		"Opening Contact Page",
		"Opening Bookmarks"
    };
    private Button[] bottomButtons;
    private List<PostItem> allPosts = new ArrayList<>();
    private SharedPreferences prefs;
    private boolean isSearchInputVisible = false;

    static class PostItem {
        String title;
        String description;
        String pubDate;
        String relativeDate;
        String link;
    }

    static class SuggestionItem {
        String title;
        boolean isPost; // true for PostItem, false for nav item
        PostItem post; // null if nav item
        int navPosition; // -1 if post

        SuggestionItem(String title, boolean isPost, PostItem post, int navPosition) {
            this.title = title;
            this.isPost = isPost;
            this.post = post;
            this.navPosition = navPosition;
        }
    }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.main);

        prefs = getSharedPreferences("bookmarks", MODE_PRIVATE);

        // Load FontAwesome font
        try {
            fontAwesome = Typeface.createFromAsset(getAssets(), "fonts/fontawesome-webfont.ttf");
        } catch (Exception e) {
            Log.e(TAG, "Failed to load FontAwesome font", e);
            fontAwesome = Typeface.DEFAULT;
        }

        // Initialize views
        drawerLayout = findViewById(R.id.drawer_layout);
        navList = findViewById(R.id.nav_list);
        postsContainer = findViewById(R.id.posts_container);
        suggestionList = findViewById(R.id.suggestion_list);
        swipeRefresh = findViewById(R.id.swipe_refresh);
        progressBar = findViewById(R.id.progress_bar);

        // Set up swipe refresh
        swipeRefresh.setOnRefreshListener(new SwipeRefreshLayout.OnRefreshListener() {
				@Override
				public void onRefresh() {
					new FetchRSS().execute();
				}
			});

        // Set ActionBar with custom view
        final android.app.ActionBar actionBar = getActionBar();
        if (actionBar != null) {
            actionBar.setDisplayHomeAsUpEnabled(false);
            actionBar.setDisplayShowTitleEnabled(false);
            actionBar.setDisplayShowCustomEnabled(true);
            View customView = getLayoutInflater().inflate(R.layout.action_bar_layout, null);
            actionBar.setCustomView(customView);

            FontAwesomeTextView hamburger = customView.findViewById(R.id.hamburger);
            hamburger.setTypeface(fontAwesome);
            hamburger.setOnClickListener(new View.OnClickListener() {
					@Override
					public void onClick(View v) {
						if (drawerLayout.isDrawerOpen(Gravity.LEFT)) {
							drawerLayout.closeDrawer(Gravity.LEFT);
						} else {
							drawerLayout.openDrawer(Gravity.LEFT);
							Toast.makeText(MainActivity.this, "Menu", Toast.LENGTH_SHORT).show();
						}
					}
				});

            final EditText searchInput = customView.findViewById(R.id.search_input);
            final Button searchButton = customView.findViewById(R.id.search_button);
            searchButton.setTypeface(fontAwesome);

            searchButton.setOnClickListener(new View.OnClickListener() {
					@Override
					public void onClick(View v) {
						if (!isSearchInputVisible) {
							searchInput.setVisibility(View.VISIBLE);
							searchInput.requestFocus();
							isSearchInputVisible = true;
						} else {
							performSearch();
							searchInput.setText("");
							searchInput.setVisibility(View.GONE);
							isSearchInputVisible = false;
						}
					}
				});

            searchInput.addTextChangedListener(new TextWatcher() {
					@Override
					public void beforeTextChanged(CharSequence s, int start, int count, int after) {
					}

					@Override
					public void onTextChanged(CharSequence s, int start, int before, int count) {
						String query = s.toString().toLowerCase();
						if (query.isEmpty()) {
							hideSuggestions();
							showAllPosts();
						} else {
							List<SuggestionItem> filtered = new ArrayList<>();
							// Add posts
							for (PostItem p : allPosts) {
								if (p.title != null && p.title.toLowerCase().contains(query) || 
									(p.description != null && p.description.toLowerCase().contains(query))) {
									filtered.add(new SuggestionItem(p.title, true, p, -1));
								}
							}
							// Add navigation items
							for (int i = 0; i < navItems.length; i++) {
								String navTitle = navItems[i].substring(navItems[i].indexOf(" ") + 1).toLowerCase();
								if (navTitle.contains(query)) {
									filtered.add(new SuggestionItem(navItems[i], false, null, i));
								}
							}
							showSuggestions(filtered);
						}
					}

					@Override
					public void afterTextChanged(Editable s) {
					}
				});

            searchInput.setOnEditorActionListener(new android.widget.TextView.OnEditorActionListener() {
					@Override
					public boolean onEditorAction(android.widget.TextView v, int actionId, android.view.KeyEvent keyEvent) {
						if (actionId == android.view.inputmethod.EditorInfo.IME_ACTION_SEARCH) {
							performSearch();
							searchInput.setText("");
							searchInput.setVisibility(View.GONE);
							isSearchInputVisible = false;
							return true;
						}
						return false;
					}
				});
        } else {
            Log.e(TAG, "ActionBar is null");
        }

        // Set up navigation drawer
        ArrayAdapter<String> navAdapter = new ArrayAdapter<String>(this,
																   R.layout.nav_item, R.id.nav_item_text, navItems) {
            @Override
            public View getView(int position, View convertView, ViewGroup parent) {
                View view = super.getView(position, convertView, parent);
                FontAwesomeTextView textView = view.findViewById(R.id.nav_item_text);
                textView.setTypeface(fontAwesome);
                textView.setSelected(position == 0);
                return view;
            }
        };
        navList.setAdapter(navAdapter);
        navList.setItemChecked(0, true);

        navList.setOnItemClickListener(new AdapterView.OnItemClickListener() {
				@Override
				public void onItemClick(AdapterView<?> parent, View view, int position, long id) {
					navList.setItemChecked(position, true);
					for (int i = 0; i < navList.getChildCount(); i++) {
						navList.getChildAt(i).setSelected(i == position);
					}
					drawerLayout.closeDrawer(Gravity.LEFT);
					Toast.makeText(MainActivity.this, navTooltips[position], Toast.LENGTH_SHORT).show();
					handleMenuItemClick(position);
				}
			});

        // Set up suggestion list
        suggestionList.setOnItemClickListener(new AdapterView.OnItemClickListener() {
				@Override
				public void onItemClick(AdapterView<?> parent, View view, int position, long id) {
					final SuggestionItem item = (SuggestionItem) parent.getItemAtPosition(position);
					EditText searchInput = actionBar.getCustomView().findViewById(R.id.search_input);
					searchInput.setText("");
					searchInput.setVisibility(View.GONE);
					isSearchInputVisible = false;
					hideSuggestions();
					if (item.isPost && item.post != null) {
						Intent intent = new Intent(MainActivity.this, PostDetailActivity.class);
						intent.putExtra("title", item.post.title);
						intent.putExtra("desc", item.post.description);
						intent.putExtra("link", item.post.link);
						startActivity(intent);
					} else if (!item.isPost) {
						handleMenuItemClick(item.navPosition);
					}
				}
			});

        // Set up quick action buttons
        findViewById(R.id.tests_btn).setOnClickListener(new View.OnClickListener() {
				@Override
				public void onClick(View v) {
					Toast.makeText(MainActivity.this, "Opening Mock Tests...", Toast.LENGTH_SHORT).show();
				}
			});
        findViewById(R.id.resources_btn).setOnClickListener(new View.OnClickListener() {
				@Override
				public void onClick(View v) {
					Toast.makeText(MainActivity.this, "Opening Resources...", Toast.LENGTH_SHORT).show();
				}
			});
        findViewById(R.id.doubts_btn).setOnClickListener(new View.OnClickListener() {
				@Override
				public void onClick(View v) {
					Toast.makeText(MainActivity.this, "Opening Ask Doubts...", Toast.LENGTH_SHORT).show();
				}
			});
        findViewById(R.id.calendar_btn).setOnClickListener(new View.OnClickListener() {
				@Override
				public void onClick(View v) {
					Toast.makeText(MainActivity.this, "Opening Schedule...", Toast.LENGTH_SHORT).show();
				}
			});

        // Set up bottom menu buttons
        bottomButtons = new Button[] {
			findViewById(R.id.bottom_home),
			findViewById(R.id.bottom_neet),
			findViewById(R.id.bottom_jee),
			findViewById(R.id.bottom_contact)
        };

        for (Button button : bottomButtons) {
            if (button != null) {
                button.setTypeface(fontAwesome);
            }
        }
        updateBottomButtonsText();
        bottomButtons[0].setSelected(true);

        for (int i = 0; i < bottomButtons.length; i++) {
            final int pos = i;
            bottomButtons[i].setOnClickListener(new View.OnClickListener() {
					@Override
					public void onClick(View v) {
						setActiveTab(pos);
						Toast.makeText(MainActivity.this, navTooltips[pos], Toast.LENGTH_SHORT).show();
						handleMenuItemClick(pos);
					}
				});
        }

        // Setup calendar
        setupCalendar();

        // Initial fetch
        progressBar.setVisibility(View.VISIBLE);
        new FetchRSS().execute();
    }

    private void updateBottomButtonsText() {
        bottomButtons[0].setText(getString(R.string.fa_home) + "\nHome");
        bottomButtons[1].setText(getString(R.string.fa_stethoscope) + "\nNEET");
        bottomButtons[2].setText(getString(R.string.fa_graduation_cap) + "\nJEE");
        bottomButtons[3].setText(getString(R.string.fa_envelope) + "\nContact");
    }

    private void setupCalendar() {
        final LinearLayout container = findViewById(R.id.calendar_container);
        container.removeAllViews();

        Calendar today = Calendar.getInstance();
        final int centerPos = 3;
        for (int i = 0; i < 7; i++) {
            Calendar cal = (Calendar) today.clone();
            cal.add(Calendar.DAY_OF_MONTH, i - 3);

            TextView dayView = new TextView(this);
            String dayStr = String.valueOf(cal.get(Calendar.DAY_OF_MONTH)) + "\n" +
				new SimpleDateFormat("EEE", Locale.getDefault()).format(cal.getTime());
            dayView.setText(dayStr);

            GradientDrawable drawable = new GradientDrawable();
            drawable.setShape(GradientDrawable.OVAL);
            drawable.setStroke(2, getResources().getColor(R.color.text_secondary));
            if (i == centerPos) {
                drawable.setColor(getResources().getColor(R.color.colorPrimary));
                dayView.setTextColor(getResources().getColor(R.color.white));
            } else {
                drawable.setColor(getResources().getColor(R.color.white));
                dayView.setTextColor(getResources().getColor(R.color.text_primary));
            }
            dayView.setBackground(drawable);
            dayView.setGravity(android.view.Gravity.CENTER);
            dayView.setPadding(0, 0, 0, 0);
            LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(
				(int) (70 * getResources().getDisplayMetrics().density),
				(int) (70 * getResources().getDisplayMetrics().density)
            );
            params.setMargins(12, 12, 12, 12);
            dayView.setLayoutParams(params);
            dayView.setTypeface(null, Typeface.BOLD);

            container.addView(dayView);
        }

        container.post(new Runnable() {
				@Override
				public void run() {
					HorizontalScrollView scroll = findViewById(R.id.calendar_scroll);
					View centerView = container.getChildAt(centerPos);
					int scrollX = centerView.getLeft() - (scroll.getWidth() / 2) + (centerView.getWidth() / 2);
					scroll.scrollTo(scrollX, 0);
				}
			});
    }

    private void performSearch() {
        android.app.ActionBar actionBar = getActionBar();
        if (actionBar != null) {
            EditText searchInput = actionBar.getCustomView().findViewById(R.id.search_input);
            String query = searchInput.getText().toString().toLowerCase();
            List<PostItem> filteredPosts = new ArrayList<>();
            for (PostItem p : allPosts) {
                if (p.title != null && p.title.toLowerCase().contains(query) || 
                    (p.description != null && p.description.toLowerCase().contains(query))) {
                    filteredPosts.add(p);
                }
            }
            hideSuggestions();
            setupFeaturedPosts(new ArrayList<>());
            findViewById(R.id.featured_posts_scroll).setVisibility(View.GONE);
            setupPostsList(filteredPosts);
        }
    }

    private void showAllPosts() {
        findViewById(R.id.featured_posts_scroll).setVisibility(View.VISIBLE);
        setupFeaturedPosts(allPosts);
        setupPostsList(allPosts);
    }

    private void showSuggestions(final List<SuggestionItem> filtered) {
        ArrayAdapter<SuggestionItem> adapter = new ArrayAdapter<SuggestionItem>(this,
																				R.layout.post_list_item, R.id.post_title, filtered) {
            @Override
            public View getView(int position, View convertView, ViewGroup parent) {
                if (convertView == null) {
                    convertView = LayoutInflater.from(getContext()).inflate(R.layout.post_list_item, parent, false);
                }
                final SuggestionItem item = getItem(position);
                FontAwesomeTextView icon = convertView.findViewById(R.id.post_icon);
                TextView title = convertView.findViewById(R.id.post_title);
                TextView category = convertView.findViewById(R.id.post_category);
                TextView date = convertView.findViewById(R.id.post_date);
                final Button saveButton = convertView.findViewById(R.id.action_save);

                icon.setTypeface(fontAwesome);
                saveButton.setTypeface(fontAwesome);

                title.setText(item.title);
                if (item.isPost && item.post != null) {
                    icon.setText(R.string.fa_dna);
                    category.setText("NEET");
                    date.setText(item.post.relativeDate);
                    saveButton.setVisibility(View.VISIBLE);
                    final boolean isBookmarked = prefs.getStringSet("posts", new HashSet<>()).contains(item.post.title);
                    saveButton.setText(isBookmarked ? R.string.fa_bookmark : R.string.fa_bookmark_o);

                    GradientDrawable iconBg = (GradientDrawable) icon.getBackground();
                    iconBg.setColor(getResources().getColor(R.color.neet_icon_bg));
                    GradientDrawable categoryBg = (GradientDrawable) category.getBackground();
                    categoryBg.setColor(getResources().getColor(R.color.neet_category_bg));

                    saveButton.setOnClickListener(new View.OnClickListener() {
							@Override
							public void onClick(View v) {
								if (isBookmarked) {
									removeBookmark(item.post.title);
									saveButton.setText(R.string.fa_bookmark_o);
								} else {
									addBookmark(item.post.title);
									saveButton.setText(R.string.fa_bookmark);
								}
								notifyDataSetChanged();
							}
						});
                } else {
                    icon.setText(navItems[item.navPosition].substring(0, navItems[item.navPosition].indexOf(" ")));
                    category.setText("");
                    date.setText("");
                    saveButton.setVisibility(View.GONE);
                    GradientDrawable iconBg = (GradientDrawable) icon.getBackground();
                    iconBg.setColor(getResources().getColor(R.color.colorPrimary));
                }

                return convertView;
            }
        };
        suggestionList.setAdapter(adapter);
        suggestionList.setVisibility(View.VISIBLE);
    }

    private void hideSuggestions() {
        suggestionList.setVisibility(View.GONE);
    }

    private void setupFeaturedPosts(final List<PostItem> posts) {
        LinearLayout container = findViewById(R.id.featured_posts_container);
        container.removeAllViews();
        int count = Math.min(4, posts.size());
        for (int i = 0; i < count; i++) {
            final PostItem post = posts.get(i);
            View card = getLayoutInflater().inflate(R.layout.featured_post_card, null);

            TextView title = card.findViewById(R.id.post_title);
            TextView category = card.findViewById(R.id.post_category);
            TextView time = card.findViewById(R.id.post_time);

            title.setText(post.title);
            category.setText("NEET");
            time.setText(post.relativeDate);

            GradientDrawable drawable = (GradientDrawable) card.getBackground();
            drawable.setColors(new int[]{
								   getResources().getColor(R.color.neet_card_bg),
								   getResources().getColor(R.color.neet_card_bg_end)
							   });

            card.setOnClickListener(new View.OnClickListener() {
					@Override
					public void onClick(View v) {
						Intent intent = new Intent(MainActivity.this, PostDetailActivity.class);
						intent.putExtra("title", post.title);
						intent.putExtra("desc", post.description);
						intent.putExtra("link", post.link);
						startActivity(intent);
					}
				});

            LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(
				(int) (getResources().getDisplayMetrics().widthPixels * 0.75),
				LinearLayout.LayoutParams.WRAP_CONTENT
            );
            params.setMargins(0, 0, 16, 0);
            card.setLayoutParams(params);

            container.addView(card);
        }
    }

    private void setupPostsList(final List<PostItem> posts) {
        LinearLayout container = findViewById(R.id.posts_container);
        container.removeAllViews();
        LayoutInflater inflater = LayoutInflater.from(this);
        for (final PostItem post : posts) {
            View postView = inflater.inflate(R.layout.post_list_item, container, false);

            FontAwesomeTextView icon = postView.findViewById(R.id.post_icon);
            TextView title = postView.findViewById(R.id.post_title);
            TextView category = postView.findViewById(R.id.post_category);
            TextView date = postView.findViewById(R.id.post_date);
            final Button saveButton = postView.findViewById(R.id.action_save);

            icon.setTypeface(fontAwesome);
            saveButton.setTypeface(fontAwesome);

            icon.setText(R.string.fa_dna);
            title.setText(post.title);
            category.setText("NEET");
            date.setText(post.relativeDate);

            final boolean isBookmarked = prefs.getStringSet("posts", new HashSet<>()).contains(post.title);
            saveButton.setText(isBookmarked ? R.string.fa_bookmark : R.string.fa_bookmark_o);

            GradientDrawable iconBg = (GradientDrawable) icon.getBackground();
            iconBg.setColor(getResources().getColor(R.color.neet_icon_bg));
            GradientDrawable categoryBg = (GradientDrawable) category.getBackground();
            categoryBg.setColor(getResources().getColor(R.color.neet_category_bg));

            saveButton.setOnClickListener(new View.OnClickListener() {
					@Override
					public void onClick(View v) {
						if (isBookmarked) {
							removeBookmark(post.title);
							saveButton.setText(R.string.fa_bookmark_o);
						} else {
							addBookmark(post.title);
							saveButton.setText(R.string.fa_bookmark);
						}
						setupPostsList(posts); // Refresh the list
					}
				});

            postView.setOnClickListener(new View.OnClickListener() {
					@Override
					public void onClick(View v) {
						Intent intent = new Intent(MainActivity.this, PostDetailActivity.class);
						intent.putExtra("title", post.title);
						intent.putExtra("desc", post.description);
						intent.putExtra("link", post.link);
						startActivity(intent);
					}
				});

            container.addView(postView);
        }
    }

    private void setActiveTab(int position) {
        for (int i = 0; i < bottomButtons.length; i++) {
            bottomButtons[i].setSelected(i == position);
            bottomButtons[i].setTextColor(getResources().getColor(i == position ? R.color.colorPrimary : R.color.text_secondary));
            GradientDrawable bg = new GradientDrawable();
            bg.setColor(getResources().getColor(R.color.background_main));
            if (i == position) {
                bg.setStroke(2, getResources().getColor(R.color.colorPrimary));
            }
            bottomButtons[i].setBackground(bg);
        }
        navList.setItemChecked(position, true);
        for (int i = 0; i < navList.getChildCount(); i++) {
            navList.getChildAt(i).setSelected(i == position);
        }
    }

    private void handleMenuItemClick(int position) {
        try {
            switch (position) {
                case 0: // Home
                    showAllPosts();
                    break;
                case 1: // NEET Resources
                    startActivity(new Intent(Intent.ACTION_VIEW, Uri.parse("https://neet.nta.nic.in/")));
                    break;
                case 2: // JEE Resources
                    startActivity(new Intent(Intent.ACTION_VIEW, Uri.parse("https://jeemain.nta.nic.in/")));
                    break;
                case 3: // Contact Us
                    startActivity(new Intent(this, ContactActivity.class));
                    break;
                case 4: // Bookmarks
                    showBookmarks();
                    break;
            }
        } catch (Exception e) {
            Log.e(TAG, "Error handling menu item click", e);
            Toast.makeText(this, "Error opening page", Toast.LENGTH_SHORT).show();
        }
    }

    private void showBookmarks() {
        Set<String> bookmarks = prefs.getStringSet("posts", new HashSet<>());
        List<PostItem> bookmarkedPosts = new ArrayList<>();
        for (PostItem p : allPosts) {
            if (bookmarks.contains(p.title)) {
                bookmarkedPosts.add(p);
            }
        }
        findViewById(R.id.featured_posts_scroll).setVisibility(View.GONE);
        setupPostsList(bookmarkedPosts);
    }

    private void addBookmark(String title) {
        Set<String> bookmarks = new HashSet<>(prefs.getStringSet("posts", new HashSet<>()));
        bookmarks.add(title);
        prefs.edit().putStringSet("posts", bookmarks).apply();
        Toast.makeText(this, "Bookmarked: " + title, Toast.LENGTH_SHORT).show();
    }

    private void removeBookmark(String title) {
        Set<String> bookmarks = new HashSet<>(prefs.getStringSet("posts", new HashSet<>()));
        bookmarks.remove(title);
        prefs.edit().putStringSet("posts", bookmarks).apply();
        Toast.makeText(this, "Removed bookmark: " + title, Toast.LENGTH_SHORT).show();
    }

    private int getTodayPostsCount() {
        Calendar today = Calendar.getInstance();
        today.set(Calendar.HOUR_OF_DAY, 0);
        today.set(Calendar.MINUTE, 0);
        today.set(Calendar.SECOND, 0);
        today.set(Calendar.MILLISECOND, 0);
        long todayStart = today.getTimeInMillis();
        today.add(Calendar.DAY_OF_MONTH, 1);
        long todayEnd = today.getTimeInMillis();

        int count = 0;
        SimpleDateFormat sdf = new SimpleDateFormat("EEE, dd MMM yyyy HH:mm:ss z", Locale.ENGLISH);
        for (PostItem post : allPosts) {
            try {
                Date pubDate = sdf.parse(post.pubDate);
                long pubTime = pubDate.getTime();
                if (pubTime >= todayStart && pubTime < todayEnd) {
                    count++;
                }
            } catch (Exception e) {
                Log.e(TAG, "Error parsing date: " + post.pubDate, e);
            }
        }
        return count;
    }

    @Override
    public boolean onOptionsItemSelected(MenuItem item) {
        return super.onOptionsItemSelected(item);
    }

    @Override
    public void onBackPressed() {
        if (drawerLayout.isDrawerOpen(Gravity.LEFT)) {
            drawerLayout.closeDrawer(Gravity.LEFT);
        } else if (isSearchInputVisible) {
            EditText searchInput = getActionBar().getCustomView().findViewById(R.id.search_input);
            searchInput.setText("");
            searchInput.setVisibility(View.GONE);
            isSearchInputVisible = false;
            hideSuggestions();
            showAllPosts();
        } else {
            super.onBackPressed();
        }
    }

    private class FetchRSS extends AsyncTask<Void, Void, List<PostItem>> {
        @Override
        protected List<PostItem> doInBackground(Void... voids) {
            List<PostItem> posts = new ArrayList<>();
            HttpURLConnection conn = null;
            InputStream inputStream = null;
            try {
                URL url = new URL("https://edu-hubs.pages.dev/rss.xml");
                conn = (HttpURLConnection) url.openConnection();
                conn.setRequestMethod("GET");
                conn.connect();

                inputStream = new BufferedInputStream(conn.getInputStream());
                XmlPullParserFactory factory = XmlPullParserFactory.newInstance();
                factory.setNamespaceAware(false);
                XmlPullParser parser = factory.newPullParser();
                parser.setInput(inputStream, null);

                int eventType = parser.getEventType();
                PostItem currentPost = null;
                boolean inItem = false;

                while (eventType != XmlPullParser.END_DOCUMENT) {
                    String name = parser.getName();
                    if (eventType == XmlPullParser.START_TAG) {
                        if ("item".equals(name)) {
                            inItem = true;
                            currentPost = new PostItem();
                        } else if (inItem && currentPost != null) {
                            if ("title".equals(name)) {
                                currentPost.title = parser.nextText();
                            } else if ("description".equals(name)) {
                                StringBuilder description = new StringBuilder();
                                eventType = parser.next();
                                while (eventType != XmlPullParser.END_TAG || !"description".equals(parser.getName())) {
                                    if (eventType == XmlPullParser.TEXT) {
                                        description.append(parser.getText());
                                    }
                                    eventType = parser.next();
                                }
                                currentPost.description = description.toString();
                            } else if ("pubDate".equals(name)) {
                                currentPost.pubDate = parser.nextText();
                            } else if ("link".equals(name)) {
                                currentPost.link = parser.nextText();
                            }
                        }
                    } else if (eventType == XmlPullParser.END_TAG && "item".equals(name) && inItem) {
                        if (currentPost != null && currentPost.title != null && currentPost.title.toLowerCase().contains("neet")) {
                            currentPost.relativeDate = getRelativeDate(currentPost.pubDate);
                            posts.add(0, currentPost);
                        }
                        inItem = false;
                    }
                    eventType = parser.next();
                }
            } catch (Exception e) {
                Log.e(TAG, "Error fetching RSS", e);
            } finally {
                if (inputStream != null) {
                    try {
                        inputStream.close();
                    } catch (Exception e) {
                        Log.e(TAG, "Error closing input stream", e);
                    }
                }
                if (conn != null) {
                    conn.disconnect();
                }
            }
            return posts;
        }

        @Override
        protected void onPostExecute(List<PostItem> result) {
            swipeRefresh.setRefreshing(false);
            progressBar.setVisibility(View.GONE);
            if (result != null && !result.isEmpty()) {
                allPosts = result;
                TextView postsCount = findViewById(R.id.posts_count);
                postsCount.setText(String.valueOf(result.size()));
                TextView todayPostsCount = findViewById(R.id.today_posts_count);
                todayPostsCount.setText(String.valueOf(getTodayPostsCount()));
                showAllPosts();
            } else {
                Toast.makeText(MainActivity.this, "Failed to load posts", Toast.LENGTH_SHORT).show();
            }
        }
    }

    private String getRelativeDate(String pubDateStr) {
        try {
            SimpleDateFormat sdf = new SimpleDateFormat("EEE, dd MMM yyyy HH:mm:ss z", Locale.ENGLISH);
            Date pubDate = sdf.parse(pubDateStr);
            long diffInMillis = System.currentTimeMillis() - pubDate.getTime();
            long diffInDays = diffInMillis / (1000 * 60 * 60 * 24);
            if (diffInDays == 0) return "Today";
            return diffInDays + " days ago";
        } catch (Exception e) {
            return pubDateStr;
        }
    }
}
