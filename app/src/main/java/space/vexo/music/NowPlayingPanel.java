package space.vexo.music;

import static space.vexo.music.Visuals.*;

import android.content.Context;
import android.graphics.Outline;
import android.graphics.Color;
import android.graphics.drawable.ClipDrawable;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.LayerDrawable;
import android.graphics.Typeface;
import android.text.TextUtils;
import android.view.*;
import android.widget.*;

/** The actual player view, independently measurable without a media-session connection. */
public final class NowPlayingPanel extends LinearLayout {
  public interface Actions {
    void action(String name);

    void seek(int progress, boolean finished);
  }

  public final ImageView art;
  public final TextView title, artist, elapsed, duration, state, speed, radioStatus;
  public final Icon favourite, shuffle, play, repeat;
  public final SeekBar seek;
  public final View cover;
  public final ScrollView scroll;
  private android.graphics.Bitmap tintedArtwork;
  private int availableHeight;
  private int tintColor;
  private android.animation.ValueAnimator tintAnimation;
  private android.graphics.drawable.GradientDrawable atmosphere;

  @Override protected void onDetachedFromWindow() {
    if (tintAnimation != null) tintAnimation.cancel();
    animate().cancel();
    super.onDetachedFromWindow();
  }

  @Override
  protected void onMeasure(int width, int height) {
    availableHeight = Math.max(0, MeasureSpec.getSize(height) - getPaddingTop() - getPaddingBottom());
    super.onMeasure(width, height);
  }

  private void tint(int color) {
    int target = light ? ArtworkPalette.lightShade(color) : color;
    if (tintAnimation != null) tintAnimation.cancel();
    if (atmosphere == null) {
      atmosphere = new android.graphics.drawable.GradientDrawable();
      atmosphere.setOrientation(android.graphics.drawable.GradientDrawable.Orientation.TOP_BOTTOM);
      setBackground(atmosphere);
    }
    if (!isAttachedToWindow() || !android.animation.ValueAnimator.areAnimatorsEnabled()) {
      applyTint(target);
      return;
    }
    tintAnimation = android.animation.ValueAnimator.ofArgb(tintColor, target);
    tintAnimation.setDuration(260);
    tintAnimation.addUpdateListener(frame -> applyTint((Integer) frame.getAnimatedValue()));
    tintAnimation.start();
  }

  private void applyTint(int color) {
    tintColor = color;
    atmosphere.setColors(new int[] {color, PLAYER_MID, BG});
  }

  static String statusSummary(String value) {
    if (value == null) return "";
    int line = value.indexOf('\n');
    String message = line >= 0 ? value.substring(line + 1) : value;
    return message.replace(
        "Autoplay on · related songs follow your queue", "Related songs follow · View queue");
  }

  private int dp(int n) {
    return Math.round(n * getResources().getDisplayMetrics().density);
  }

  private LinearLayout row() {
    LinearLayout r = new LinearLayout(getContext());
    r.setGravity(Gravity.CENTER_VERTICAL);
    return r;
  }

  private TextView text(String label, int size, int color, boolean bold) {
    TextView t = new TextView(getContext());
    t.setText(label);
    t.setTextSize(size);
    t.setTextColor(color);
    t.setIncludeFontPadding(false);
    if (bold) t.setTypeface(null, Typeface.BOLD);
    return t;
  }

  private void gap(LinearLayout parent, int height) {
    parent.addView(new View(getContext()), new LayoutParams(1, dp(height)));
  }

  private Icon icon(String name, int color, Actions actions) {
    Icon v = new Icon(getContext(), name, color);
    v.setLayoutParams(new LayoutParams(dp(48), dp(48)));
    v.setFocusable(true);
    v.setBackground(touch(android.graphics.Color.TRANSPARENT, dp(24)));
    v.setOnClickListener(w -> actions.action(name));
    return v;
  }

  public NowPlayingPanel(Context c, Actions actions) {
    super(c);
    setOrientation(VERTICAL);
    tint(0xff512851);
    LinearLayout top = row();
    top.setPadding(dp(12), dp(2), dp(12), dp(2));
    top.setBackgroundColor(android.graphics.Color.TRANSPARENT);
    Icon close = icon("down", TEXT, actions);
    close.setBackground(surface(softSurface(), dp(15)));
    top.addView(close);
    TextView heading = text("Now playing", 13, Color.WHITE, true);
    heading.setGravity(Gravity.CENTER);
    heading.setPadding(dp(16), dp(8), dp(16), dp(8));
    heading.setBackground(sunset(dp(18)));
    FrameLayout center = new FrameLayout(c);
    center.addView(heading, new FrameLayout.LayoutParams(-2, -2, Gravity.CENTER));
    top.addView(center, new LayoutParams(0, -2, 1));
    Icon queue = icon("queue", TEXT, actions);
    queue.setBackground(surface(softSurface(), dp(15)));
    top.addView(queue);
    addView(top, new LayoutParams(-1, -2));
    scroll = new ScrollView(c);
    scroll.setClipToPadding(true);
    scroll.setClipChildren(true);
    scroll.setFillViewport(false);
    scroll.setVerticalScrollBarEnabled(false);
    scroll.setOverScrollMode(View.OVER_SCROLL_NEVER);
    LinearLayout body =
        new LinearLayout(c) {
          @Override
          protected void onMeasure(int w, int h) {
            super.onMeasure(
                MeasureSpec.makeMeasureSpec(
                    Math.min(MeasureSpec.getSize(w), dp(416)), MeasureSpec.EXACTLY),
                h);
          }
        };
    body.setOrientation(VERTICAL);
    body.setGravity(Gravity.CENTER_HORIZONTAL);
    body.setPadding(0, dp(4), 0, dp(20));
    scroll.addView(body, new FrameLayout.LayoutParams(-1, -2, Gravity.CENTER_HORIZONTAL));
    addView(scroll, new LayoutParams(-1, 0, 1));
    LinearLayout footer = row();
    footer.setPadding(dp(16), dp(4), dp(16), dp(4));
    footer.setBackgroundColor(BG);
    TextView queueGrip = text("Up next  ↑", 13, TEXT, true);
    queueGrip.setGravity(Gravity.CENTER);
    queueGrip.setMinHeight(dp(48));
    queueGrip.setFocusable(true);
    queueGrip.setContentDescription("Open queue. Swipe up or tap");
    queueGrip.setOnClickListener(v -> actions.action("queue"));
    PlayerGestures.expand(queueGrip, () -> actions.action("queue"));
    queueGrip.setBackground(touch(PANEL, dp(16)));
    TextView lyricsTab = text("Lyrics", 13, TEXT, true);
    lyricsTab.setGravity(Gravity.CENTER);
    lyricsTab.setMinHeight(dp(48));
    lyricsTab.setFocusable(true);
    lyricsTab.setContentDescription("Open lyrics");
    lyricsTab.setBackground(touch(PANEL, dp(16)));
    lyricsTab.setOnClickListener(v -> actions.action("lyrics"));
    footer.addView(lyricsTab, new LayoutParams(0, -2, 1));
    footer.addView(new Space(c), new LayoutParams(dp(8), 1));
    footer.addView(queueGrip, new LayoutParams(0, -2, 1));
    addView(footer, new LayoutParams(-1, -2));
    FrameLayout artwork =
        new FrameLayout(c) {
          private final android.graphics.Path clip = new android.graphics.Path();

          @Override
          protected void onSizeChanged(int w, int h, int oldW, int oldH) {
            super.onSizeChanged(w, h, oldW, oldH);
            clip.reset();
            clip.addRoundRect(0, 0, w, h, dp(16), dp(16), android.graphics.Path.Direction.CW);
          }

          @Override
          protected void dispatchDraw(android.graphics.Canvas canvas) {
            int save = canvas.save();
            canvas.clipPath(clip);
            super.dispatchDraw(canvas);
            canvas.restoreToCount(save);
          }

          @Override
          protected void onMeasure(int w, int h) {
            int max =
                getResources().getConfiguration().orientation
                        == android.content.res.Configuration.ORIENTATION_LANDSCAPE
                    ? dp(192)
                    : dp(416);
            // Keep transport controls on screen when the user chooses larger text or a short display.
            if (availableHeight > 0) {
              float scale = Math.max(1f, getResources().getConfiguration().fontScale);
              int spaceForArt = availableHeight - dp(Math.round(274 + 110 * scale));
              max = Math.min(max, Math.max(dp(144), spaceForArt));
            }
            int side = Math.min(MeasureSpec.getSize(w), max);
            super.onMeasure(
                MeasureSpec.makeMeasureSpec(side, MeasureSpec.EXACTLY),
                MeasureSpec.makeMeasureSpec(side, MeasureSpec.EXACTLY));
          }
        };
    artwork.setBackground(round(PANEL, dp(16)));
    GradientDrawable fade = new GradientDrawable(GradientDrawable.Orientation.TOP_BOTTOM,
        new int[] {0, 0, 0, 0, light ? 0x7af9eff7 : 0x9417101e});
    artwork.setForeground(fade);
    artwork.setClipToOutline(true);
    artwork.setOutlineProvider(
        new ViewOutlineProvider() {
          @Override
          public void getOutline(View view, Outline outline) {
            outline.setRoundRect(0, 0, view.getWidth(), view.getHeight(), dp(16));
          }
        });
    art =
        new ImageView(c) {
          @Override
          public void setImageDrawable(android.graphics.drawable.Drawable drawable) {
            super.setImageDrawable(drawable);
            if (drawable instanceof android.graphics.drawable.BitmapDrawable) {
              android.graphics.Bitmap image =
                  ((android.graphics.drawable.BitmapDrawable) drawable).getBitmap();
              if (image != tintedArtwork) {
                tintedArtwork = image;
                tint(ArtworkPalette.shade(image));
              }
            }
          }
        };
    art.setContentDescription("Album artwork");
    art.setScaleType(ImageView.ScaleType.CENTER_CROP);
    artwork.addView(art, new FrameLayout.LayoutParams(-1, -1));
    body.addView(artwork, new LayoutParams(-1, -2));
    cover = artwork;
    LinearLayout details = new LinearLayout(c);
    details.setOrientation(VERTICAL);
    details.setPadding(dp(20), dp(12), dp(20), 0);
    body.addView(details, new LayoutParams(-1, -2));
    LinearLayout titles = row();
    titles.setGravity(Gravity.TOP);
    LinearLayout copy = new LinearLayout(c);
    copy.setOrientation(VERTICAL);
    title = text("", 22, TEXT, true);
    title.setMaxLines(2);
    title.setEllipsize(TextUtils.TruncateAt.END);
    artist = text("", 14, MUTED, false);
    artist.setMaxLines(1);
    artist.setEllipsize(TextUtils.TruncateAt.END);
    copy.addView(title);
    gap(copy, 8);
    copy.addView(artist);
    titles.addView(copy, new LayoutParams(0, -2, 1));
    favourite = icon("heart", LIME, actions);
    LayoutParams fp = new LayoutParams(dp(48), dp(48));
    fp.leftMargin = dp(8);
    favourite.setBackground(surface(softSurface(), dp(16)));
    titles.addView(favourite, fp);
    details.addView(titles, new LayoutParams(-1, -2));
    gap(details, 8);
    seek = new SeekBar(c);
    seek.setMax(1000);
    // Leave room for the entire thumb at both 0% and 100%, including on OEM SeekBars.
    android.graphics.drawable.GradientDrawable thumb =
        new android.graphics.drawable.GradientDrawable();
    thumb.setShape(android.graphics.drawable.GradientDrawable.OVAL);
    thumb.setColor(light ? 0xffbc4017 : 0xffff753a);
    thumb.setStroke(dp(1), Color.WHITE);
    thumb.setSize(dp(18), dp(18));
    seek.setThumbTintList(null);
    seek.setThumb(thumb);
    seek.setThumbOffset(dp(9));
    seek.setPadding(dp(12), 0, dp(12), 0);
    seek.setSplitTrack(false);
    seek.setContentDescription("Song position");
    GradientDrawable played = new GradientDrawable(GradientDrawable.Orientation.LEFT_RIGHT,
        new int[] {0xff843ed0, 0xffd43e7a, 0xffff7b30});
    played.setCornerRadius(dp(4));
    LayerDrawable rail = new LayerDrawable(new android.graphics.drawable.Drawable[] {
        round(BORDER, dp(4)), new ClipDrawable(played, Gravity.START, ClipDrawable.HORIZONTAL)
    });
    rail.setId(0, android.R.id.background);
    rail.setId(1, android.R.id.progress);
    for (int i = 0; i < 2; i++) {
      rail.setLayerHeight(i, dp(7));
      rail.setLayerGravity(i, Gravity.FILL_HORIZONTAL | Gravity.CENTER_VERTICAL);
    }
    seek.setProgressTintList(null);
    seek.setProgressBackgroundTintList(null);
    seek.setProgressDrawable(rail);
    seek.setOnSeekBarChangeListener(
        new SeekBar.OnSeekBarChangeListener() {
          public void onStartTrackingTouch(SeekBar s) {
            actions.action("seek-start");
          }

          public void onStopTrackingTouch(SeekBar s) {
            actions.seek(s.getProgress(), true);
          }

          public void onProgressChanged(SeekBar s, int value, boolean user) {
            if (user) actions.seek(value, false);
          }
        });
    LinearLayout times = row();
    times.setPadding(dp(2), 0, dp(2), 0);
    elapsed = text("0:00", 12, MUTED, false);
    duration = text("--:--", 12, MUTED, false);
    times.addView(elapsed, new LayoutParams(0, -2, 1));
    times.addView(duration);
    details.addView(times, new LayoutParams(-1, -2));
    details.addView(seek, new LayoutParams(-1, dp(48)));
    TransportControls transport = new TransportControls(c);
    transport.setGravity(Gravity.CENTER);
    shuffle = icon("shuffle", MUTED, actions);
    transport.addView(shuffle);
    transport.addView(icon("previous", TEXT, actions));
    play = icon("play", BG, actions);
    play.setGlyphSize(36);
    play.setBackground(touch(TEXT, dp(40)));
    transport.addView(play);
    transport.addView(icon("next", TEXT, actions));
    repeat = icon("repeat", MUTED, actions);
    transport.addView(repeat);
    details.addView(transport, new LayoutParams(-1, dp(72)));
    gap(details, 14);
    LinearLayout tools = row();

    tools.addView(icon("timer", MUTED, actions), new LayoutParams(0, dp(48), 1));
    speed = text("1×", 13, TEXT, true);
    speed.setGravity(Gravity.CENTER);
    speed.setMinHeight(dp(48));

    speed.setContentDescription("Playback speed");
    speed.setFocusable(true);
    speed.setBackground(touch(android.graphics.Color.TRANSPARENT, dp(24)));
    speed.setOnClickListener(v -> actions.action("speed"));
    LayoutParams sp = new LayoutParams(0, dp(48), 1);
    sp.setMargins(0, 0, 0, 0);
    tools.addView(speed, sp);
    tools.addView(icon("more", MUTED, actions), new LayoutParams(0, dp(48), 1));
    for (int i = 0; i < tools.getChildCount(); i++) {
      View tool = tools.getChildAt(i);
      tool.setBackground(new android.graphics.drawable.InsetDrawable(
          touch(softSurface(), dp(14)), dp(6), dp(4), dp(6), dp(4)));
      tool.setPadding(0, 0, 0, 0);
    }
    details.addView(tools, new LayoutParams(-1, -2));
    gap(details, 14);
    radioStatus = text("", 12, MUTED, false);
    radioStatus.setMaxLines(2);
    radioStatus.setEllipsize(TextUtils.TruncateAt.END);
    radioStatus.setPadding(dp(12), dp(10), dp(12), dp(10));
    radioStatus.setMinHeight(dp(48));
    radioStatus.setGravity(Gravity.CENTER_VERTICAL);
    radioStatus.setBackground(round(PANEL, dp(8)));
    radioStatus.setContentDescription("View radio queue");
    radioStatus.setOnClickListener(v -> actions.action("queue"));
    details.addView(radioStatus, new LayoutParams(-1, -2));
    gap(details, 8);
    state = text("", 11, MUTED, false);
    state.setGravity(Gravity.CENTER);
    details.addView(state, new LayoutParams(-1, -2));
  }
}
