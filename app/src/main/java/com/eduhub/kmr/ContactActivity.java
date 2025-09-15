package com.eduhub.kmr;

import android.app.*;
import android.os.*;
import android.view.*;
import android.widget.*;
import android.content.Intent;
import android.net.Uri;
import android.support.v4.widget.DrawerLayout;
import android.graphics.Typeface;
import android.util.Log;
import android.view.ViewGroup;

public class ContactActivity extends Activity 
{
    private DrawerLayout drawerLayout;
    private ListView navList;
    private Typeface fontAwesome;
    private static final String TAG = "ContactActivity";
    private String[] navItems = {
        "\uf015 Home", // fa-home
        "\uf0f1 NEET Resources", // fa-stethoscope
        "\uf19d JEE Resources", // fa-graduation-cap
        "\uf0e0 Contact Us" // fa-envelope
    };
    private String[] navTooltips = {
        "Home Screen",
        "Opening NEET Resources",
        "Opening JEE Resources",
        "Opening Contact Page"
    };
    private Button[] bottomButtons;

    @Override
    protected void onCreate(Bundle savedInstanceState)
    {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.contact);

        // Load FontAwesome font
        try {
            fontAwesome = Typeface.createFromAsset(getAssets(), "fonts/fontawesome-webfont.ttf");
        } catch (Exception e) {
            Log.e(TAG, "Failed to load FontAwesome font", e);
            fontAwesome = Typeface.DEFAULT;
        }

        // Set ActionBar with hamburger icon
        ActionBar actionBar = getActionBar();
        if (actionBar != null) {
            actionBar.setDisplayHomeAsUpEnabled(false);
            actionBar.setDisplayShowTitleEnabled(true);
            FontAwesomeTextView hamburger = new FontAwesomeTextView(this);
            hamburger.setText(R.string.fa_bars);
            hamburger.setTextSize(24);
            hamburger.setTextColor(getResources().getColor(R.color.text_primary));
            hamburger.setPadding(16, 8, 16, 8);
            ActionBar.LayoutParams params = new ActionBar.LayoutParams(
                ActionBar.LayoutParams.WRAP_CONTENT,
                ActionBar.LayoutParams.WRAP_CONTENT,
                Gravity.START | Gravity.CENTER_VERTICAL
            );
            actionBar.setCustomView(hamburger, params);
            actionBar.setDisplayShowCustomEnabled(true);

            hamburger.setOnClickListener(new View.OnClickListener() {
					@Override
					public void onClick(View v) {
						try {
							if (drawerLayout.isDrawerOpen(Gravity.LEFT)) {
								drawerLayout.closeDrawer(Gravity.LEFT);
							} else {
								drawerLayout.openDrawer(Gravity.LEFT);
								Toast.makeText(ContactActivity.this, "Menu", Toast.LENGTH_SHORT).show();
							}
						} catch (Exception e) {
							Log.e(TAG, "Error handling hamburger click", e);
						}
					}
				});
        } else {
            Log.e(TAG, "ActionBar is null");
        }

        drawerLayout = (DrawerLayout) findViewById(R.id.drawer_layout);
        navList = (ListView) findViewById(R.id.nav_list);

        // Set up the navigation drawer
        ArrayAdapter<String> adapter = new ArrayAdapter<String>(this, 
																R.layout.nav_item, R.id.nav_item_text, navItems) {
            @Override
            public View getView(int position, View convertView, ViewGroup parent) {
                View view = super.getView(position, convertView, parent);
                FontAwesomeTextView textView = view.findViewById(R.id.nav_item_text);
                textView.setTypeface(fontAwesome);
                textView.setSelected(position == 3); // Highlight Contact as active
                return view;
            }
        };
        navList.setAdapter(adapter);
        navList.setItemChecked(3, true); // Set Contact as active

        navList.setOnItemClickListener(new AdapterView.OnItemClickListener() {
				@Override
				public void onItemClick(AdapterView<?> parent, View view, int position, long id) {
					navList.setItemChecked(position, true);
					for (int i = 0; i < navList.getChildCount(); i++) {
						navList.getChildAt(i).setSelected(i == position);
					}
					Toast.makeText(ContactActivity.this, navTooltips[position], Toast.LENGTH_SHORT).show();
					handleMenuItemClick(position);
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
            if (button != null) button.setTypeface(fontAwesome);
        }
        bottomButtons[3].setSelected(true); // Highlight Contact button

        bottomButtons[0].setOnClickListener(new View.OnClickListener() {
				@Override
				public void onClick(View v) {
					setActiveTab(0);
					Toast.makeText(ContactActivity.this, navTooltips[0], Toast.LENGTH_SHORT).show();
					handleMenuItemClick(0);
				}
			});

        bottomButtons[1].setOnClickListener(new View.OnClickListener() {
				@Override
				public void onClick(View v) {
					setActiveTab(1);
					Toast.makeText(ContactActivity.this, navTooltips[1], Toast.LENGTH_SHORT).show();
					handleMenuItemClick(1);
				}
			});

        bottomButtons[2].setOnClickListener(new View.OnClickListener() {
				@Override
				public void onClick(View v) {
					setActiveTab(2);
					Toast.makeText(ContactActivity.this, navTooltips[2], Toast.LENGTH_SHORT).show();
					handleMenuItemClick(2);
				}
			});

        bottomButtons[3].setOnClickListener(new View.OnClickListener() {
				@Override
				public void onClick(View v) {
					setActiveTab(3);
					Toast.makeText(ContactActivity.this, navTooltips[3], Toast.LENGTH_SHORT).show();
					handleMenuItemClick(3);
				}
			});

        // Set up contact buttons
        Button emailButton = findViewById(R.id.email_button);
        Button telegramButton = findViewById(R.id.telegram_button);
        final EditText feedbackEdit = findViewById(R.id.feedback_edit);
        Button feedbackButton = findViewById(R.id.feedback_button);

        emailButton.setTypeface(fontAwesome);
        telegramButton.setTypeface(fontAwesome);

        emailButton.setOnClickListener(new View.OnClickListener() {
				@Override
				public void onClick(View v) {
					Intent intent = new Intent(Intent.ACTION_SENDTO);
					intent.setData(Uri.parse("mailto:itzme.eduhub.contact@gmail.com"));
					startActivity(intent);
				}
			});

        telegramButton.setOnClickListener(new View.OnClickListener() {
				@Override
				public void onClick(View v) {
					Intent intent = new Intent(Intent.ACTION_VIEW, Uri.parse("https://t.me/itzfew"));
					startActivity(intent);
				}
			});

        feedbackButton.setOnClickListener(new View.OnClickListener() {
				@Override
				public void onClick(View v) {
					String feedback = feedbackEdit.getText().toString();
					if (feedback.isEmpty()) {
						Toast.makeText(ContactActivity.this, "Please enter feedback", Toast.LENGTH_SHORT).show();
						return;
					}
					Intent intent = new Intent(Intent.ACTION_SEND);
					intent.setType("text/plain");
					intent.putExtra(Intent.EXTRA_EMAIL, new String[] {"itzme.eduhub.contact@gmail.com"});
					intent.putExtra(Intent.EXTRA_SUBJECT, "Feedback for NEETJEE App");
					intent.putExtra(Intent.EXTRA_TEXT, feedback);
					startActivity(intent);
				}
			});
    }

    @Override
    protected void onResume() {
        super.onResume();
        setActiveTab(3); // Ensure Contact tab is active when resuming
    }

    private void setActiveTab(int position) {
        for (int i = 0; i < bottomButtons.length; i++) {
            bottomButtons[i].setSelected(i == position);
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
                    Intent intent = new Intent(ContactActivity.this, MainActivity.class);
                    intent.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP | Intent.FLAG_ACTIVITY_SINGLE_TOP);
                    startActivity(intent);
                    finish();
                    break;
                case 1: // NEET Resources
                    startActivity(new Intent(Intent.ACTION_VIEW, 
											 Uri.parse("https://neet.nta.nic.in/")));
                    break;
                case 2: // JEE Resources
                    startActivity(new Intent(Intent.ACTION_VIEW, 
											 Uri.parse("https://jeemain.nta.nic.in/")));
                    break;
                case 3: // Contact Us
                    drawerLayout.closeDrawers();
                    break;
            }
            if (position != 0) {
                drawerLayout.closeDrawers();
            }
        } catch (Exception e) {
            Log.e(TAG, "Error handling menu item click", e);
        }
    }

    @Override
    public boolean onOptionsItemSelected(MenuItem item) {
        return super.onOptionsItemSelected(item);
    }

    @Override
    public void onBackPressed() {
        if (drawerLayout.isDrawerOpen(Gravity.LEFT)) {
            drawerLayout.closeDrawer(Gravity.LEFT);
        } else {
            super.onBackPressed();
        }
    }
}
