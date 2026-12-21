package space.vexo.music;

import static space.vexo.music.Visuals.*;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.drawable.GradientDrawable;
import android.text.InputType;
import android.view.*;
import android.widget.*;

final class ProfilePanel extends MusicSurface {
  interface Listener {
    void photo();

    void removePhoto();

    void save(String name);

    void back();
  }

  private final EditText name;
  private final FrameLayout avatar;
  private final UserProfile profile;

  ProfilePanel(Context c, UserProfile profile, boolean first, String draft, Listener listener) {
    super(c);
    this.profile = profile;
    setBackground(new HomeGradient(light, getResources().getDisplayMetrics().density));
    body.setPadding(dp(18), dp(10), dp(18), dp(32));
    if (!first) {
      LinearLayout bar = row();
      Icon back = new Icon(c, "back", TEXT);
      back.setContentDescription("Back");
      back.setOnClickListener(v -> listener.back());
      back.setBackground(touch(softSurface(), dp(16)));
      bar.addView(back, new LinearLayout.LayoutParams(dp(48), dp(48)));
      TextView heading = text("Your profile", 18, TEXT, true);
      heading.setGravity(Gravity.CENTER);
      bar.addView(heading, new LinearLayout.LayoutParams(0, -2, 1));
      bar.addView(new Space(c), new LinearLayout.LayoutParams(dp(48), 1));
      body.addView(bar);
    } else {
      TextView label = text("VEXO MUSIC", 12, LIME, true);
      label.setLetterSpacing(.15f);
      body.addView(label);
      gap(body, 24);
      body.addView(text("Make yourself at home.", 30, TEXT, true));
      gap(body, 12);
      body.addView(text("What should we call you?", 16, MUTED, false));
    }
    gap(body, 14);
    avatar = new FrameLayout(c);
    GradientDrawable oval = new GradientDrawable();
    oval.setShape(GradientDrawable.OVAL);
    oval.setColor(PANEL);
    avatar.setBackground(oval);
    avatar.setClipToOutline(true);
    FrameLayout halo = new FrameLayout(c);
    for (int side : new int[] {148, 128}) {
      View ring = new View(c);
      GradientDrawable circle = new GradientDrawable();
      circle.setShape(GradientDrawable.OVAL);
      circle.setStroke(Math.max(1, dp(.75f)), light ? 0x40532f54 : 0x48f2c8ff);
      ring.setBackground(circle);
      halo.addView(ring, new FrameLayout.LayoutParams(dp(side), dp(side), Gravity.CENTER));
    }
    halo.addView(avatar, new FrameLayout.LayoutParams(dp(108), dp(108), Gravity.CENTER));
    body.addView(halo, new LinearLayout.LayoutParams(-1, dp(148)));
    avatar.setOnClickListener(v -> listener.photo());
    avatar.setContentDescription("Choose profile photo");
    refreshPhoto();
    if (!first) {
      TextView display = text(profile.name(), 23, TEXT, true);
      display.setGravity(Gravity.CENTER);
      display.setMaxLines(2);
      display.setEllipsize(android.text.TextUtils.TruncateAt.END);
      body.addView(display, new LinearLayout.LayoutParams(-1, -2));
      gap(body, 14);
      try {
        LibraryStore library = new LibraryStore(c);
        LinearLayout stats = row();
        stat(stats, "Playlists", library.playlists().size());
        stat(stats, "Likes", library.tracks("favourites").size());
        stat(stats, "Recent", library.tracks("history").size());
        body.addView(stats, new LinearLayout.LayoutParams(-1, -2));
      } catch (IllegalStateException unavailable) {
        // Editing a profile must also work while private library storage is unavailable.
      }
    }
    gap(body, 16);
    TextView choose = action("Choose profile photo", false, listener::photo);
    choose.setBackground(touch(PANEL, dp(16)));
    body.addView(choose);
    gap(body, 8);
    TextView remove = action("Remove photo", false, listener::removePhoto);
    remove.setBackground(touch(PANEL, dp(16)));
    remove.setVisibility(profile.hasPhoto() ? View.VISIBLE : View.GONE);
    remove.setTag("remove_photo");
    body.addView(remove);
    gap(body, 20);
    body.addView(text("Your name", 13, TEXT, true));
    gap(body, 8);
    name = new EditText(c);
    name.setTextColor(TEXT);
    name.setHintTextColor(MUTED);
    name.setTextSize(18);
    name.setSingleLine();
    name.setHint("Enter your name");
    name.setText(draft);
    name.setContentDescription("Your name");
    name.addTextChangedListener(
        new android.text.TextWatcher() {
          public void beforeTextChanged(CharSequence s, int start, int count, int after) {}

          public void onTextChanged(CharSequence s, int start, int before, int count) {
            name.setError(null);
          }

          public void afterTextChanged(android.text.Editable text) {}
        });
    name.setPadding(dp(16), dp(15), dp(16), dp(15));
    name.setBackground(surface(PANEL, dp(14)));
    name.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_CAP_WORDS);
    name.setImeOptions(android.view.inputmethod.EditorInfo.IME_ACTION_DONE);
    name.setOnEditorActionListener(
        (v, action, event) -> {
          if (action == android.view.inputmethod.EditorInfo.IME_ACTION_DONE) {
            listener.save(name.getText().toString());
            return true;
          }
          return false;
        });
    body.addView(name, new LinearLayout.LayoutParams(-1, -2));
    gap(body, 20);
    TextView done =
        action(
            first ? "Let’s listen" : "Save profile",
            true,
            () -> listener.save(name.getText().toString()));
    done.setBackground(sunset(dp(26)));
    done.setTextColor(android.graphics.Color.WHITE);
    body.addView(done);
    gap(body, 16);
    body.addView(
        text("Your name and photo stay on this phone. No account is needed.", 12, MUTED, false));
  }

  private void stat(LinearLayout row, String label, int count) {
    LinearLayout block = column();
    block.setGravity(Gravity.CENTER);
    block.setBackground(surface(PANEL, dp(16)));
    block.setPadding(dp(2), dp(12), dp(2), dp(12));
    TextView value = text(String.valueOf(count), 18, TEXT, true);
    value.setGravity(Gravity.CENTER);
    block.addView(value, new LinearLayout.LayoutParams(-1, -2));
    gap(block, 4);
    TextView caption = text(label, 12, MUTED, false);
    caption.setGravity(Gravity.CENTER);
    block.addView(caption);
    LinearLayout.LayoutParams slot = new LinearLayout.LayoutParams(0, -1, 1);
    if (row.getChildCount() > 0) slot.setMarginStart(dp(6));
    row.addView(block, slot);
  }

  String draft() {
    return name.getText().toString();
  }

  void nameError() {
    name.setError("Enter a name between 1 and 40 characters");
    name.requestFocus();
  }

  void refreshPhoto() {
    avatar.removeAllViews();
    Bitmap bitmap = profile.avatar();
    if (bitmap != null) {
      ImageView image = new ImageView(getContext());
      image.setImageBitmap(bitmap);
      image.setScaleType(ImageView.ScaleType.CENTER_CROP);
      avatar.addView(image, new FrameLayout.LayoutParams(-1, -1));
    } else {
      TextView initial = text("V", 40, LIME, true);
      initial.setGravity(Gravity.CENTER);
      avatar.addView(initial, new FrameLayout.LayoutParams(-1, -1));
    }
    View remove = body.findViewWithTag("remove_photo");
    if (remove != null) remove.setVisibility(profile.hasPhoto() ? View.VISIBLE : View.GONE);
  }
}
