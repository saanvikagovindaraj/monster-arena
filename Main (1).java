// Super Monster Smash - ALL IN ONE FILE (Java 8 + Swing). Paste this whole file into JavaFiddle.
import java.awt.*;
import java.awt.*;   // we need this for colors and drawing
import java.awt.*;  // awt has Color, Graphics and other drawing stuff
import java.awt.*;  // use the java drawing stuff
import java.awt.*;  // we need the basic drawing stuff like Graphics2D and Color
import java.awt.Color;
import java.awt.event.*;  // this has the key and action event classes
import java.awt.event.KeyEvent;
import java.awt.geom.AffineTransform;   // for moving, scaling and rotating the drawing
import java.awt.geom.AffineTransform;  // AffineTransform lets us move, spin and scale the drawing
import java.awt.geom.AffineTransform;  // lets us move and scale the drawing
import java.awt.geom.Ellipse2D;
import java.awt.geom.Path2D;  // Path2D lets us draw a shape out of connected points
import java.awt.geom.Rectangle2D;
import java.awt.image.BufferedImage;
import java.awt.image.BufferedImage;   // for the sprite pictures
import java.awt.image.BufferedImage; // needed for the sprite pictures
import java.util.ArrayList;
import java.util.ArrayList;  // ArrayList is a list that can grow
import java.util.ArrayList;  // ArrayList is a list we can grow
import java.util.Collections;  // Collections has shuffle so we can mix up a list
import java.util.HashMap;
import java.util.HashSet;
import java.util.HashSet;  // HashSet stores keys without repeats
import java.util.Iterator;  // Iterator lets us remove things while looping
import java.util.List;
import java.util.List;   // for the list of hitboxes
import java.util.List;  // List is the general list type
import java.util.List;  // List is the type for our lists
import java.util.List;  // we need List for the hitbox lists
import java.util.Map;
import java.util.Random;
import java.util.Random;  // Random is for random numbers (screen shake)
import java.util.Random;  // Random makes random numbers
import java.util.Set;
import java.util.Set;  // Set is the type for the key sets
import java.util.Set;  // we need Set for the keys that are pressed
import javax.sound.sampled.AudioFormat;   // for the sound format
import javax.sound.sampled.AudioSystem;   // for getting a sound line
import javax.sound.sampled.SourceDataLine;   // the line we write sound to
import javax.swing.JFrame;
import javax.swing.JPanel;  // we need JPanel to make the game window area
import javax.swing.SwingUtilities;

// ===================== Main.java =====================
// Super Monster Smash: a two player Smash style monster fighting game (Java 8, Swing)
public class Main {
    public static void main(String[] args) {
        // build the window on the Swing thread so it does not glitch
        SwingUtilities.invokeLater(new Runnable() {
            @Override public void run() {
                JFrame frame = new JFrame("Super Monster Smash"); // the window itself
                GamePanel panel = new GamePanel(); // the panel where the whole game happens
                frame.add(panel); // put the game inside the window
                frame.pack(); // size the window to fit the panel
                frame.setResizable(true); // let the player resize the window
                frame.setLocationRelativeTo(null); // open in the middle of the screen
                frame.setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE); // closing the window quits the program
                frame.setVisible(true); // actually show the window
                panel.requestFocusInWindow(); // so the keys go to the game
            }
        });
    }
}

// ===================== GamePanel.java =====================
// Game loop, input and fight rules. All the screen drawing lives in Screens.java.
@SuppressWarnings("serial")
class GamePanel extends JPanel implements KeyListener, ActionListener {  // the game screen, it listens for keys and timer ticks
    private static final long serialVersionUID = 1L;  // java wants this id number for panels
    static final int W = 960, H = 600;  // W and H are the game width and height in pixels

    enum State { TITLE, HOWTO, SELECT, COUNTDOWN, FIGHT, PAUSED, OVER }  // all the game states (screens) the game can be in

    State state = State.TITLE;  // we start on the title screen
    final Set<Integer> held = new HashSet<Integer>();  // keys that are being held down right now
    final Set<Integer> tapped = new HashSet<Integer>();  // keys that were just pressed this update

    int menuIndex;  // which menu option is highlighted
    final int[] pick = {0, 3};  // which monster each player has picked
    final boolean[] ready = new boolean[2];  // true when a player has locked in their pick
    final Fighter[] roster = new Fighter[Fighter.COUNT];   // one of each monster, for names and stats

    Fighter[] fighters = new Fighter[2];  // the two fighters in the match
    final List<Hitbox> boxes = new ArrayList<Hitbox>();  // all the attack hitboxes that are out right now
    final List<Particle> parts = new ArrayList<Particle>();  // all the little particle effects
    final Arena arena = new Arena();  // the arena (background and ground)
    int winner, tick, shake, hitstop, countdown, goTimer;  // winner is the player number, tick counts updates, shake and hitstop are effect timers, countdown and goTimer are timers
    final Random rand = new Random();  // random number maker
    private final javax.swing.Timer timer = new javax.swing.Timer(8, this);  // timer that calls actionPerformed every 8 milliseconds

    public GamePanel() {  // constructor, runs once when the panel is made
        setBackground(Color.BLACK);  // black background
        applySize(fitScale());  // set the window size so it fits the screen
        setFocusable(true);  // panel must be focusable to get key presses
        addKeyListener(this);  // tell the panel to send key events to us
        addFocusListener(new FocusAdapter() {  // when the window loses focus...
            @Override public void focusLost(FocusEvent e) { held.clear(); }  // forget all held keys so nothing gets stuck
        });
        for (int i = 0; i < Fighter.COUNT; i++) roster[i] = Fighter.make(i, 0);  // make one of every monster for the select screen
        timer.start();  // start the timer so the game runs
    }

    // ================= window size =================

    private double curScale = 1.0;  // how much the window is scaled (1.0 is full size)

    // Biggest scale (up to 100%) that fits on this screen, so the game is not cut off.
    private double fitScale() {  // figure out the biggest scale that fits on the screen
        try {  // try this in case the screen size is not available
            Dimension sc = Toolkit.getDefaultToolkit().getScreenSize();  // get the size of the screen
            return Math.min(1.0, Math.min((sc.width - 60.0) / W, (sc.height - 140.0) / H));  // scale is the smaller of width and height ratios, but never over 1
        } catch (Throwable t) {  // if something went wrong...
            return 1.0;            // no screen info (e.g. headless): use full size
        }
    }

    private void applySize(double s) {  // change the window size to a new scale
        curScale = Math.max(0.4, s);  // scale cannot go below 0.4
        setPreferredSize(new Dimension((int) (W * curScale), (int) (H * curScale)));  // set the panel size using the scale
        java.awt.Window w = javax.swing.SwingUtilities.getWindowAncestor(this);  // find the window that holds this panel
        if (w != null) w.pack();  // if there is a window, resize it to fit the panel
    }

    // F4: make the window smaller step by step (then back to full size).
    private void nextSize() {  // F4 makes the window smaller step by step
        applySize(curScale > 0.9 ? 0.8 : curScale > 0.7 ? 0.65 : curScale > 0.55 ? 0.5 : 1.0);  // pick the next smaller size, or go back to full size
    }

    // ================= input helpers =================

    private boolean tap(int... keys) {  // checks if any of these keys were just pressed
        for (int k : keys) if (tapped.contains(k)) return true;  // loop through the keys and say true if one was tapped
        return false;  // none of them were tapped
    }

    @Override public void keyPressed(KeyEvent e) {  // runs when a key goes down
        int c = e.getKeyCode();  // get which key it was
        if (c == KeyEvent.VK_F3) showFps = !showFps;  // F3 turns the fps display on or off
        if (c == KeyEvent.VK_F4) nextSize();  // F4 shrinks the window
        if (c == KeyEvent.VK_M) Music.toggle();
        Music.start();                                     // sound starts on the first key press
        if (!held.contains(c)) tapped.add(c);  // if the key was not already held, it counts as a new tap
        held.add(c);  // mark the key as held
    }
    @Override public void keyReleased(KeyEvent e) { held.remove(e.getKeyCode()); }  // when a key is let go, remove it from held
    @Override public void keyTyped(KeyEvent e) { }  // we do not use this but have to have it

    // ================= update =================

    private static final double STEP_NS = 1e9 / 60.0;     // the game always advances at 60 updates per second
    private long lastNs = System.nanoTime(), fpsNs = lastNs;  // lastNs is the last time, fpsNs is the last time we counted fps
    private double accNs;  // accumulator holds the leftover time we have not used yet
    private int frames, fps;  // frames counts drawn frames, fps is the last count
    boolean showFps;                                       // press F3 to show the frame rate

    @Override
    public void actionPerformed(ActionEvent e) {  // runs every time the timer ticks
        long now = System.nanoTime();  // get the current time in nanoseconds
        accNs += Math.min(now - lastNs, 250000000L);  // add the time that passed to the accumulator (max 250 ms so it cannot get huge)
        lastNs = now;  // remember this time for next tick
        int steps = 0;  // steps counts how many updates we do this tick
        while (accNs >= STEP_NS && steps < 5) {            // catch up if the computer drew a frame slowly
            step();  // do one game update
            tapped.clear();  // forget the taps so they only count once
            accNs -= STEP_NS;  // take one update's worth of time out
            steps++;  // count the update
        }
        if (steps == 5) accNs = 0;  // if we hit the max steps, throw away the extra time
        if (steps > 0) { frames++; repaint(); }  // if we updated, count a frame and redraw the screen
        if (now - fpsNs >= 1000000000L) { fps = frames; frames = 0; fpsNs = now; }  // once every second save the fps and reset the counter
    }

    // One game update (1/60 second).
    void step() {  // one game update, runs 60 times a second
        tick++;  // count the update
        if (shake > 0) shake--;  // make the screen shake smaller each update
        switch (state) {  // do different things depending on the state
            case TITLE:     updateTitle();     break;  // title screen
            case HOWTO:     updateHowTo();     break;  // how to play screen
            case SELECT:    updateSelect();    break;  // character select screen
            case COUNTDOWN: updateCountdown(); break;  // 3 2 1 countdown
            case FIGHT:     updateFight();     break;  // the actual fight
            case PAUSED:    updatePaused();    break;  // pause screen
            default:        updateOver();      break;  // anything else must be the game over screen
        }
    }

    private void updateTitle() {  // update the title screen
        if (tap(Controls.MENU_UP))   menuIndex = (menuIndex + 1) % 2;  // up moves the highlight (only 2 options so it flips)
        if (tap(Controls.MENU_DOWN)) menuIndex = (menuIndex + 1) % 2;  // down does the same thing
        if (tap(Controls.MENU_SELECT)) {  // if select is pressed...
            if (menuIndex == 0) state = State.SELECT; else state = State.HOWTO;  // first option starts character select, the other shows how to play
        }
    }

    private void updateHowTo() {
        if (tap(Controls.MENU_BACK) || tap(Controls.MENU_SELECT)) state = State.TITLE;  // back or select goes back to the title
    }

    private void updateSelect() {  // update the character select screen
        boolean anyReady = ready[0] || ready[1];  // true if at least one player is ready
        for (int p = 0; p < 2; p++) {  // loop through player 0 and player 1
            int[] k = Controls.KEYS[p];  // get this player's keys
            if (!ready[p]) {  // if the player has not locked in yet
                int col = pick[p] % Screens.COLS, row = pick[p] / Screens.COLS;  // turn the pick number into a column and a row on the grid
                if (tap(k[Controls.LEFT]))  col = (col + Screens.COLS - 1) % Screens.COLS;  // left moves the column back (wraps around)
                if (tap(k[Controls.RIGHT])) col = (col + 1) % Screens.COLS;  // right moves the column forward (wraps around)
                if (tap(k[Controls.UP]) || tap(k[Controls.DOWN])) row = (row + 1) % Screens.rows();  // up or down changes the row (wraps around)
                pick[p] = Math.min(Fighter.COUNT - 1, row * Screens.COLS + col);  // turn the column and row back into a pick number, not past the last monster
                if (tap(k[Controls.ATTACK])) ready[p] = true;  // attack key locks in the pick
                else if (tap(k[Controls.SHIELD]) && !anyReady) state = State.TITLE;  // shield key goes back to the title if nobody is ready
            } else if (tap(k[Controls.SHIELD])) {  // if already ready, shield cancels the ready
                ready[p] = false;  // not ready anymore
            }
        }
        if (tap(KeyEvent.VK_ESCAPE)) { ready[0] = ready[1] = false; state = State.TITLE; }  // escape clears both ready flags and goes to the title
        if (ready[0] && ready[1]) startFight();  // if both players are ready, start the fight
    }

    private void startFight() {  // set up a new match
        for (int p = 0; p < 2; p++) fighters[p] = Fighter.make(pick[p], p);  // make each fighter from the picked monster
        fighters[0].foe = fighters[1];  // player 0 aims at player 1
        fighters[1].foe = fighters[0];  // player 1 aims at player 0
        double gy = arena.groundY();  // get the y of the ground
        fighters[0].place(300, gy - fighters[0].h, 1);  // put player 0 on the ground on the left, facing right
        fighters[1].place(660, gy - fighters[1].h, -1);  // put player 1 on the ground on the right, facing left
        boxes.clear();  // remove old hitboxes
        parts.clear();  // remove old particles
        hitstop = 0;  // no freeze
        countdown = 180;  // countdown is 180 updates, which is 3 seconds
        goTimer = 0;  // the GO text timer starts at 0
        state = State.COUNTDOWN;  // go to the countdown state
    }

    private void updateCountdown() {  // update the countdown
        for (Fighter f : fighters) f.animTick++;  // keep the fighter animations moving
        if (--countdown <= 0) { state = State.FIGHT; goTimer = 50; }  // subtract 1 from the countdown, when it hits 0 the fight starts and GO shows for 50 updates
    }

    private void updatePaused() {  // update the pause screen
        if (tap(Controls.PAUSE)) state = State.FIGHT;  // pause key again goes back to the fight
        if (tap(Controls.MENU_BACK)) { ready[0] = ready[1] = false; state = State.SELECT; }  // back key quits to character select
    }

    private void updateOver() {  // update the game over screen
        for (Fighter f : fighters) f.animTick++;  // keep the fighter animations moving
        if (tap(Controls.MENU_SELECT)) startFight();  // select key starts a rematch
        if (tap(Controls.MENU_BACK)) { ready[0] = ready[1] = false; state = State.SELECT; }  // back key goes to character select
    }

    private void updateFight() {  // update the fight, this has the main rules
        if (tap(Controls.PAUSE)) { state = State.PAUSED; return; }  // if pause is pressed, pause and stop here
        if (goTimer > 0) goTimer--;  // count down the GO text timer

        for (Iterator<Particle> it = parts.iterator(); it.hasNext();) if (!it.next().update()) it.remove();  // update every particle and remove the ones that are done
        if (hitstop > 0) { hitstop--; return; }          // tiny freeze on big hits

        for (Fighter f : fighters) f.update(held, tapped, arena, boxes);  // let each fighter move and attack

        for (Hitbox hb : boxes) {  // check every hitbox
            hb.update();  // move the hitbox forward in time
            if (!hb.active() || hb.visualOnly) continue;  // skip hitboxes that are off or just for looks
            for (Fighter f : fighters) {  // check every fighter against this hitbox
                if (f == hb.owner || f.invuln > 0 || hb.already.contains(f)) continue;  // skip the owner, fighters that cannot be hit right now, and fighters already hit by this box
                if (!hb.bounds().intersects(f.getBounds())) continue;  // skip if the hitbox does not touch the fighter's body (this is the hit detection)
                hb.already.add(f);  // remember this fighter was hit so it only gets hit once
                double kx = hb.radial ? (f.getCx() < hb.owner.getCx() ? -1 : 1) * Math.abs(hb.kx) : hb.kx;  // work out knockback x, radial hits push away from the owner
                boolean blocked = f.takeHit(hb.damage, kx, hb.ky);  // hurt the fighter, it says true if they blocked
                double hx = (hb.cx + f.getCx()) / 2, hy = (hb.cy + f.getCy()) / 2;  // hit spot is halfway between the hitbox and the fighter
                if (blocked) {  // if the hit was blocked...
                    Particle.burst(parts, hx, hy, new Color(170, 220, 255), 6, 3);  // small blue sparks
                } else {  // otherwise the hit landed
                    Particle.burst(parts, hx, hy, hb.color, 12, 5);  // colored sparks
                    Particle.burst(parts, hx, hy, Color.WHITE, 5, 4);  // white sparks
                    hitstop = Math.min(8, 2 + (int) (hb.damage / 3));  // freeze the game a tiny bit, more for bigger damage
                    shake = Math.max(shake, 3 + (int) (hb.damage / 3));  // shake the screen, more for bigger damage
                }
                if (!hb.pierce) hb.life = 0;  // hitbox disappears after one hit unless it pierces
            }
        }
        for (Iterator<Hitbox> it = boxes.iterator(); it.hasNext();) if (it.next().life <= 0) it.remove();  // remove hitboxes that ran out of life

        for (int i = 0; i < 2; i++) {  // check each fighter for a knockout
            Fighter f = fighters[i];  // get this fighter
            if (f.x < -140 || f.x > W + 140 || f.y > H + 140 || f.y < -150) knockOut(i);  // if the fighter flew too far off any side of the screen, they are knocked out
        }
    }

    private void knockOut(int i) {  // a fighter got knocked out
        Fighter f = fighters[i];  // get the fighter
        double bx = Math.max(20, Math.min(W - 20, f.getCx()));  // keep the effect spot inside the screen (x)
        double by = Math.max(20, Math.min(H - 20, f.getCy()));  // keep the effect spot inside the screen (y)
        Particle.burst(parts, bx, by, Fighter.PLAYER_COLORS[i], 40, 9);  // big burst in the player's color
        Particle.burst(parts, bx, by, Color.WHITE, 16, 6);  // white burst too
        shake = 18;  // big screen shake
        f.stocks--;  // lose one stock (life)
        if (f.stocks <= 0) {  // if no stocks are left...
            winner = 1 - i;  // the other player wins
            state = State.OVER;  // go to the game over screen
        } else {  // otherwise the fighter still has stocks
            f.respawn(W / 2.0 - f.w / 2.0, 60);  // put the fighter back near the top middle
        }
    }

    // ================= drawing =================

    @Override
    protected void paintComponent(Graphics g0) {  // draws everything on the screen
        super.paintComponent(g0);  // clear the panel first
        Graphics2D g = (Graphics2D) g0;  // change to Graphics2D so we can scale and shake
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);  // smooth edges on shapes
        g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);  // smooth edges on text
        g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_NEAREST_NEIGHBOR);  // keep scaled pictures sharp and blocky
        double sc = Math.min(getWidth() / (double) W, getHeight() / (double) H);   // scale the whole game to fit the window
        if (sc > 0) { g.translate((getWidth() - W * sc) / 2, (getHeight() - H * sc) / 2); g.scale(sc, sc); }  // if the size is okay, center the game and scale it
        arena.drawSky(g, W, H);  // draw the sky background
        if (showFps) { g.setFont(new Font("SansSerif", Font.BOLD, 12)); g.setColor(Color.WHITE); g.drawString(fps + " fps", 8, 16); }  // if F3 is on, show the fps in the corner

        switch (state) {  // menu states draw their own screen and then stop
            case TITLE:  Screens.title(g, this);  return;  // draw the title screen
            case HOWTO:  Screens.howTo(g, this);  return;  // draw the how to play screen
            case SELECT: Screens.select(g, this); return;  // draw the select screen
            default: break;  // every other state keeps going
        }

        AffineTransformHolder.shake(g, shake, rand);  // start the screen shake
        arena.draw(g);  // draw the arena
        for (Hitbox hb : boxes) hb.draw(g);  // draw every hitbox
        for (Fighter f : fighters) f.draw(g);  // draw both fighters
        for (Particle p : parts) p.draw(g);  // draw every particle
        AffineTransformHolder.reset(g);  // stop the shake so the HUD stays still

        Screens.hud(g, this);  // draw the HUD (names, damage, stocks)
        if (state == State.COUNTDOWN) Screens.countdown(g, this);  // show the countdown numbers
        if (state == State.FIGHT && goTimer > 0) Screens.go(g, this);  // show GO for a moment when the fight starts
        if (state == State.PAUSED)    Screens.pause(g, this);  // show the pause screen
        if (state == State.OVER)      Screens.over(g, this);  // show the game over screen
    }
}

// Screen shake helper: remembers the original transform so it can be restored.
final class AffineTransformHolder {  // helper class for the screen shake
    private static java.awt.geom.AffineTransform saved;  // stores the normal transform so we can go back to it
    private AffineTransformHolder() { }  // private so nobody makes one of these
    static void shake(Graphics2D g, int amount, Random r) {  // moves the screen a random amount
        saved = g.getTransform();  // save the normal transform first
        if (amount > 0) g.translate(r.nextInt(amount * 2 + 1) - amount, r.nextInt(amount * 2 + 1) - amount);  // if shake is on, move the drawing by a random x and y
    }
    static void reset(Graphics2D g) { g.setTransform(saved); }  // put the saved transform back
}

// ===================== Screens.java =====================
// everything drawn on top of the stage: menus, HUD, countdown, pause and winner screens
final class Screens {
    private Screens() { } // nobody should make a Screens object, its all static

    private static final int W = GamePanel.W, H = GamePanel.H; // screen size copied from GamePanel
    private static final Font BIG = new Font("SansSerif", Font.BOLD, 52); // huge font for titles
    private static final Font H1 = new Font("SansSerif", Font.BOLD, 30); // big heading font
    private static final Font H2 = new Font("SansSerif", Font.BOLD, 20); // smaller heading font
    private static final Font BODY = new Font("SansSerif", Font.PLAIN, 15); // normal text font
    private static final Font SMALL = new Font("SansSerif", Font.PLAIN, 12); // tiny text font
    private static final Font SMALLB = new Font("SansSerif", Font.BOLD, 12); // tiny bold font
    private static final Color DIM = new Color(205, 198, 235); // soft light purple for less important text

    // ---------- helpers ----------

    static void center(Graphics2D g, String s, int cx, int y) {
        // shift left by half the text width so it sits in the middle of cx
        g.drawString(s, cx - g.getFontMetrics().stringWidth(s) / 2, y);
    }

    static void shadow(Graphics2D g, String s, int cx, int y, Color c) {
        g.setColor(new Color(0, 0, 0, 150)); // see-through black for the shadow
        center(g, s, cx + 3, y + 3); // draw the shadow a little down and right
        g.setColor(c); // switch to the real text color
        center(g, s, cx, y); // draw the real text on top
    }

    // word-wraps text into a box and returns the y for the next line
    static int wrap(Graphics2D g, String text, int x, int y, int maxW, int lineH) {
        FontMetrics fm = g.getFontMetrics(); // lets us measure how wide text is
        String line = ""; // the line we are building up
        for (String word : text.split(" ")) { // go through each word
            String test = line.isEmpty() ? word : line + " " + word; // try adding the word to the line
            if (fm.stringWidth(test) > maxW) { // too wide so start a new line
                g.drawString(line, x, y); // draw the line we had before
                y += lineH; // move down to the next line
                line = word; // new line starts with this word
            } else {
                line = test; // it fits so keep it
            }
        }
        g.drawString(line, x, y); // draw the last leftover line
        return y + lineH; // tell the caller where the next line would go
    }

    private static void panel(Graphics2D g, int x, int y, int w, int h) {
        g.setColor(new Color(10, 8, 30, 170)); // dark see-through background color
        g.fillRoundRect(x, y, w, h, 22, 22); // draw a rounded box
    }

    private static void bar(Graphics2D g, int x, int y, int w, double frac, Color c) {
        g.setColor(new Color(255, 255, 255, 40)); // faint white for the empty part of the bar
        g.fillRoundRect(x, y, w, 8, 8, 8); // draw the full-width background
        g.setColor(c); // the color of the filled part
        // fill amount is frac, kept between 8% and 100% so it never vanishes
        g.fillRoundRect(x, y, (int) (w * Math.max(0.08, Math.min(1, frac))), 8, 8, 8);
    }

    // ---------- title ----------

    static void title(Graphics2D g, GamePanel p) {
        g.setFont(BIG); // use the huge font
        shadow(g, "SUPER MONSTER", W / 2, 110, new Color(255, 226, 90)); // yellow title words
        shadow(g, "SMASH", W / 2, 168, Color.WHITE); // white second title line
        g.setFont(BODY); // normal font for the subtitle
        g.setColor(DIM); // soft purple color
        center(g, "A two-player monster brawl", W / 2, 198); // subtitle under the title

        String[] items = {"PLAY", "HOW TO PLAY"}; // the two menu choices
        g.setFont(H1); // heading font for the menu
        for (int i = 0; i < items.length; i++) { // draw each menu item
            boolean sel = i == p.menuIndex; // is this the highlighted one
            int y = 270 + i * 58; // each item is 58 pixels below the last
            if (sel) { // extra stuff only for the selected item
                g.setColor(new Color(255, 255, 255, 36)); // faint white highlight
                g.fillRoundRect(W / 2 - 150, y - 36, 300, 50, 24, 24); // highlight box behind the text
                g.setColor(new Color(255, 226, 90)); // yellow for the arrow
                int bob = (int) (Math.sin(p.tick * 0.2) * 3); // makes the arrow wiggle left and right
                // little triangle arrow pointing at the selected item
                g.fillPolygon(new int[]{W / 2 - 130 + bob, W / 2 - 130 + bob, W / 2 - 116 + bob},
                              new int[]{y - 22, y - 2, y - 12}, 3);
            }
            g.setColor(sel ? Color.WHITE : DIM); // selected is white, others dim
            center(g, items[i], W / 2, y); // draw the menu text in the middle
        }

        g.setFont(SMALL); // tiny font for the help line
        g.setColor(DIM); // soft purple
        center(g, "Arrow keys: choose      Enter / F / , : select      Esc / G / . : back", W / 2, 420); // key hints

        for (int i = 0; i < p.roster.length; i++) { // show every monster along the bottom
            // spread them evenly across the screen and animate each one a bit differently
            p.roster[i].drawBig(g, 150 + i * (W - 300) / Math.max(1, p.roster.length - 1), 560, 2, p.tick + i * 25);
        }
    }

    // ---------- how to play ----------

    static void howTo(Graphics2D g, GamePanel p) {
        g.setFont(H1); // heading font
        shadow(g, "HOW TO PLAY", W / 2, 58, Color.WHITE); // page title
        panel(g, 40, 80, 880, 470); // big dark box behind all the text

        g.setFont(H2); // section heading font
        g.setColor(new Color(255, 226, 90)); // yellow for headings
        g.drawString("Goal", 66, 112); // the Goal heading
        g.setFont(BODY); // normal text font
        g.setColor(Color.WHITE); // white text
        // explain the goal, wrapped to fit the box
        wrap(g, "Hits raise your rival's damage %. The higher it is, the farther they fly. Knock them off the "
                + "screen to take a stock. Everyone has 3 stocks. Last monster standing wins.", 66, 136, 828, 20);

        g.setFont(H2); // heading font again
        g.setColor(new Color(255, 226, 90)); // yellow
        g.drawString("Controls", 66, 202); // the Controls heading
        String[][] rows = { // table of controls: action, player 1 key, player 2 key
            {"", "Player 1", "Player 2"},
            {"Move", "A  D", "Left  Right"},
            {"Jump (press twice to double jump)", "W", "Up"},
            {"Down (drop through floating platforms)", "S", "Down"},
            {"Attack", "F", ",  (comma)"},
            {"Shield", "G", ".  (period)"},
            {"Special", "H", "/  (slash)"},
            {"Taunt", "T", ";  (semicolon)"},
        };
        for (int r = 0; r < rows.length; r++) { // draw each row of the table
            g.setFont(r == 0 ? SMALLB : BODY); // first row is the small bold header
            g.setColor(r == 0 ? DIM : Color.WHITE); // header is dim, the rest white
            g.drawString(rows[r][0], 66, 228 + r * 21); // action name in the first column
            g.setColor(r == 0 ? Fighter.PLAYER_COLORS[0] : Color.WHITE); // header uses player 1 color
            g.drawString(rows[r][1], 420, 228 + r * 21); // player 1 keys in the middle column
            g.setColor(r == 0 ? Fighter.PLAYER_COLORS[1] : Color.WHITE); // header uses player 2 color
            g.drawString(rows[r][2], 560, 228 + r * 21); // player 2 keys in the last column
        }

        g.setFont(H2); // heading font
        g.setColor(new Color(255, 226, 90)); // yellow
        g.drawString("Moves", 66, 420); // the Moves heading
        g.setFont(BODY); // normal text font
        g.setColor(Color.WHITE); // white text
        String[] moves = { // lines explaining the moves
            "Attack alone = neutral attack (short range)",
            "Hold a direction + Attack = side (long range), up or down attack",
            "Special key = your monster's special  (Attack + Shield together works too)",
            "Hold Shield to block. The bubble shrinks as it takes hits, and it breaks if it runs out!",
            "Taunt key = taunt  (Down + Shield works too)          Space = pause",
        };
        for (int i = 0; i < moves.length; i++) g.drawString(moves[i], 66, 444 + i * 21); // draw each line 21 pixels apart

        g.setFont(SMALL); // tiny font for the bottom hint
        g.setColor(DIM); // soft purple
        // menu help line at the bottom
        center(g, "Menus: arrow keys move, Enter / F / , select, Esc / G / . go back      F4: window size      M: mute", W / 2, 578);
    }

    // ---------- character select ----------

    static final int COLS = 4; // how many monster cards in each row
    static int rows() { return (Fighter.COUNT + COLS - 1) / COLS; } // number of rows, rounded up

    static void select(Graphics2D g, GamePanel p) {
        g.setFont(H1); // heading font
        shadow(g, "CHOOSE YOUR MONSTER", W / 2, 44, Color.WHITE); // screen title

        // n monsters, gap between cards, and the size of each card
        int n = p.roster.length, gap = 14, cardW = (W - 40 - gap * (COLS - 1)) / COLS, cardH = 128;
        // startX centers the grid, top is where the first row starts
        int startX = (W - (COLS * cardW + (COLS - 1) * gap)) / 2, top = 58;
        for (int i = 0; i < n; i++) { // one card per monster
            Fighter f = p.roster[i]; // the monster for this card
            // work out the card position from its column and row
            int x = startX + (i % COLS) * (cardW + gap), y = top + (i / COLS) * (cardH + 10);
            panel(g, x, y, cardW, cardH); // dark box for the card
            for (int pl = 0; pl < 2; pl++) { // check both players
                if (p.pick[pl] == i) { // this player is hovering this card
                    g.setColor(Fighter.PLAYER_COLORS[pl]); // outline in the players color
                    g.setStroke(new BasicStroke(4f)); // thick outline
                    int in = pl * 6; // player 2 outline is smaller so both can be seen
                    g.drawRoundRect(x + in, y + in, cardW - 2 * in, cardH - 2 * in, 22, 22); // draw the outline
                }
            }
            f.drawBig(g, x + cardW / 2.0, y + 98, 2, p.tick + i * 20); // draw the monster in the card
            g.setFont(H2); // heading font for the name
            g.setColor(Color.WHITE); // white name
            center(g, f.name(), x + cardW / 2, y + 121); // monster name at the bottom of the card
        }

        // one detail panel per player, for the monster they are hovering
        // dy is where the panels start, dw is the width of each one
        int dy = top + rows() * (cardH + 10) + 4, dw = (W - 40 - 14) / 2;
        String[] labels = {"Neutral", "Side", "Up", "Down", "Special"}; // names of the 5 attack types
        String[] st = {"Speed", "Weight", "Jump"}; // names of the 3 stats
        for (int pl = 0; pl < 2; pl++) { // one panel for each player
            Fighter f = p.roster[p.pick[pl]]; // the monster this player is hovering
            int x = 20 + pl * (dw + 14); // left edge of this players panel
            panel(g, x, dy, dw, 188); // dark box for the details
            g.setColor(Fighter.PLAYER_COLORS[pl]); // players color for the border
            g.setStroke(new BasicStroke(2f)); // thinner border
            g.drawRoundRect(x, dy, dw, 188, 22, 22); // draw the border
            f.drawBig(g, x + 56, dy + 118, 2, p.tick + pl * 30); // monster picture on the left side

            g.setFont(H2); // heading font
            g.setColor(Fighter.PLAYER_COLORS[pl]); // players color for the name
            // show player number, monster name, and READY! once they confirm
            g.drawString("P" + (pl + 1) + "  " + f.name() + (p.ready[pl] ? "   READY!" : ""), x + 116, dy + 30);
            g.setFont(SMALL); // tiny font for the description
            g.setColor(DIM); // soft purple
            wrap(g, f.blurb(), x + 116, dy + 50, dw - 130, 15); // short description of the monster

            // turn each stat into a 0 to 1 number for the bars
            double[] val = {(f.speed - 3.5) / 3.0, (f.weight - 0.6) / 0.8, (f.jumpPower - 10) / 4.0};
            for (int s = 0; s < 3; s++) { // draw each stat bar
                g.setFont(SMALL); // tiny font
                g.setColor(DIM); // soft purple
                g.drawString(st[s], x + 116, dy + 104 + s * 18); // stat name
                bar(g, x + 166, dy + 96 + s * 18, 96, val[s], new Color(120, 220, 160)); // green stat bar
            }
            String[] mv = f.moveNames(); // names of this monsters 5 moves
            for (int m = 0; m < 5; m++) { // list each move
                g.setFont(SMALL); // tiny font
                g.setColor(DIM); // soft purple
                g.drawString(labels[m], x + 270, dy + 104 + m * 18); // the attack type label
                g.setFont(SMALLB); // bold for the move name
                g.setColor(Color.WHITE); // white
                g.drawString(mv[m], x + 322, dy + 104 + m * 18); // the move name next to its label
            }
        }

        g.setFont(SMALL); // tiny font for help text
        g.setColor(DIM); // soft purple
        // controls for both players
        center(g, "P1:  A / D / W / S choose,  F confirm,  G cancel          P2:  arrow keys choose,  ,  confirm,  .  cancel", W / 2, 548);
        center(g, "Esc: back to title", W / 2, 568); // how to go back
    }

    // ---------- fight overlays ----------

    static void hud(Graphics2D g, GamePanel p) {
        for (int pl = 0; pl < 2; pl++) { // draw a box for each player
            Fighter f = p.fighters[pl]; // this players fighter
            int x0 = pl == 0 ? 24 : W - 24 - 280, y0 = H - 104; // p1 on the left, p2 on the right, both at the bottom
            panel(g, x0, y0, 280, 92); // dark box for the HUD
            g.setColor(Fighter.PLAYER_COLORS[pl]); // players color
            g.setStroke(new BasicStroke(2f)); // thin border
            g.drawRoundRect(x0, y0, 280, 92, 22, 22); // draw the border

            g.drawImage(Sprites.raw(f.spriteIndex), x0 + 10, y0 + 22, null); // small picture of the monster
            g.setFont(SMALLB); // tiny bold font
            g.setColor(Fighter.PLAYER_COLORS[pl]); // players color
            g.drawString("P" + (pl + 1) + "  " + f.name(), x0 + 12, y0 + 18); // player number and monster name

            int g2 = (int) Math.max(60, 255 - f.percent * 1.5); // green and blue amount, lower as damage goes up
            g.setFont(new Font("SansSerif", Font.BOLD, 34)); // big font for the damage number
            g.setColor(new Color(255, g2, g2)); // text gets redder with more damage
            g.drawString((int) f.percent + "%", x0 + 68, y0 + 60); // show the damage percent

            for (int s = 0; s < f.stocks; s++) { // one dot for each life left
                g.setColor(Fighter.PLAYER_COLORS[pl]); // players color
                g.fillOval(x0 + 190 + s * 26, y0 + 38, 18, 18); // the stock circle
                g.setColor(Color.WHITE); // white
                g.fillOval(x0 + 194 + s * 26, y0 + 42, 6, 6); // little shine spot on it
            }
            g.setFont(SMALL); // tiny font
            g.setColor(DIM); // soft purple
            g.drawString("Shield", x0 + 68, y0 + 80); // label for the shield bar
            bar(g, x0 + 112, y0 + 72, 150, f.shieldHP / 100.0, new Color(120, 190, 255)); // blue shield bar
        }
    }

    static void countdown(Graphics2D g, GamePanel p) {
        int num = (p.countdown - 1) / 60 + 1; // which number to show (3, 2, 1)
        double t = (p.countdown - 1) % 60 / 60.0; // how far through the current second we are
        float size = (float) (90 + 50 * t); // number starts big and shrinks each second
        g.setFont(BIG.deriveFont(Font.BOLD, size)); // use the changing size
        shadow(g, String.valueOf(num), W / 2, 250, new Color(255, 226, 90)); // draw the number in yellow
    }

    static void go(Graphics2D g, GamePanel p) {
        g.setFont(BIG.deriveFont(Font.BOLD, 96f)); // really big font
        shadow(g, "GO!", W / 2, 250, new Color(120, 255, 150)); // green GO! text
    }

    static void pause(Graphics2D g, GamePanel p) {
        g.setColor(new Color(0, 0, 0, 160)); // see-through black
        g.fillRect(0, 0, W, H); // darken the whole screen
        g.setFont(BIG); // huge font
        shadow(g, "PAUSED", W / 2, 230, Color.WHITE); // pause title
        g.setFont(H2); // heading font
        g.setColor(Color.WHITE); // white
        center(g, "Space: resume", W / 2, 290); // how to continue
        center(g, "Esc / G / . : quit to monster select", W / 2, 322); // how to quit
        g.setFont(SMALL); // tiny font
        g.setColor(DIM); // soft purple
        // reminder of the move keys
        center(g, "Special key = special      Taunt key = taunt      direction + Attack = side / up / down attack", W / 2, 380);
    }

    static void over(Graphics2D g, GamePanel p) {
        g.setColor(new Color(0, 0, 0, 165)); // see-through black
        g.fillRect(0, 0, W, H); // darken the whole screen
        int w = p.winner; // which player won (0 or 1)
        g.setFont(BIG); // huge font
        shadow(g, "P" + (w + 1) + " WINS!", W / 2, 140, Fighter.PLAYER_COLORS[w]); // winner text in their color
        p.fighters[w].drawBig(g, W / 2.0, 360, 4, p.tick); // big picture of the winning monster
        g.setFont(H2); // heading font
        g.setColor(Color.WHITE); // white
        center(g, p.fighters[w].name() + " rules the arena", W / 2, 408); // winner name text
        g.setFont(BODY); // normal font
        g.setColor(DIM); // soft purple
        center(g, "Enter / F / , : rematch          Esc / G / . : back to monster select", W / 2, 460); // what to press next
    }
}

// ===================== Arena.java =====================
// the stage: one big island plus three floating platforms, sky is drawn once and saved
class Arena {
    final List<Rectangle2D.Double> platforms = new ArrayList<Rectangle2D.Double>(); // all the platforms players can stand on
    private BufferedImage sky; // the saved sky picture so we dont redraw it every frame

    public Arena() {
        platforms.add(new Rectangle2D.Double(170, 430, 620, 40));   // main stage
        platforms.add(new Rectangle2D.Double(215, 350, 130, 12));   // left floating
        platforms.add(new Rectangle2D.Double(615, 350, 130, 12));   // right floating
        platforms.add(new Rectangle2D.Double(405, 270, 150, 12));   // top floating
    }

    // y of the top of the main stage
    public double groundY() { return platforms.get(0).y; } // the main stage is the first platform

    private void buildSky(int w, int h) {
        sky = new BufferedImage(w, h, BufferedImage.TYPE_INT_RGB); // blank picture the size of the screen
        Graphics2D g = sky.createGraphics(); // so we can draw onto the picture
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON); // make edges smooth
        // fade from dark blue at the top to purple at the bottom
        g.setPaint(new GradientPaint(0, 0, new Color(18, 20, 58), 0, h, new Color(120, 74, 140)));
        g.fillRect(0, 0, w, h); // fill the whole picture with the gradient
        Random r = new Random(7); // fixed seed so the stars are always in the same spots
        for (int i = 0; i < 90; i++) { // make 90 stars
            int s = 1 + r.nextInt(3); // random star size from 1 to 3
            g.setColor(new Color(255, 255, 255, 90 + r.nextInt(150))); // white with random see-through amount
            g.fillOval(r.nextInt(w), r.nextInt(h - 220), s, s); // put the star somewhere in the upper sky
        }
        g.setColor(new Color(244, 238, 208)); // pale yellow for the moon
        g.fillOval(770, 60, 80, 80); // draw the full moon circle
        g.setColor(new Color(30, 30, 70, 130)); // dark sky color to cut out a crescent
        g.fillOval(792, 54, 80, 80); // cover part of the moon so it looks like a crescent
        // distant hills
        g.setColor(new Color(56, 40, 96)); // purple for the far hills
        int[] hx = {0, 120, 250, 380, 520, 660, 800, 960, 960, 0}; // x points of the far hill shape
        int[] hy = {470, 400, 450, 380, 440, 390, 450, 410, h, h}; // y points of the far hill shape
        g.fillPolygon(hx, hy, hx.length); // draw the far hills
        g.setColor(new Color(40, 28, 78)); // darker purple for the closer hills
        int[] fx = {0, 160, 330, 480, 640, 820, 960, 960, 0}; // x points of the near hill shape
        int[] fy = {520, 470, 510, 465, 505, 470, 515, h, h}; // y points of the near hill shape
        g.fillPolygon(fx, fy, fx.length); // draw the near hills
        g.dispose(); // done drawing on the picture
    }

    public void drawSky(Graphics2D g, int w, int h) {
        if (sky == null) buildSky(w, h); // only build the sky the first time
        g.drawImage(sky, 0, 0, null); // paint the saved sky on the screen
    }

    public void draw(Graphics2D g) {
        Rectangle2D.Double m = platforms.get(0); // grab the main stage
        int x = (int) m.x, y = (int) m.y, w = (int) m.width; // its position and width as whole numbers
        // rocky underside
        g.setColor(new Color(70, 50, 66)); // dark brown for the rock under the island
        // the points that make the hanging rock shape
        g.fillPolygon(new int[]{x + 20, x + w - 20, x + w - 150, x + w / 2 + 40, x + 170},
                      new int[]{y + 30, y + 30, y + 120, y + 165, y + 110}, 5);
        g.setColor(new Color(112, 82, 74)); // lighter brown for the dirt
        g.fillRoundRect(x, y, w, 50, 22, 22); // draw the dirt part of the stage
        g.setColor(new Color(92, 196, 96)); // green for the grass
        g.fillRoundRect(x, y - 2, w, 16, 14, 14); // draw the grass on top
        g.setColor(new Color(132, 224, 128)); // light green for a shiny strip
        g.fillRect(x + 10, y - 1, w - 20, 3); // thin highlight along the top of the grass

        for (int i = 1; i < platforms.size(); i++) { // loop over the floating platforms (skip the main one)
            Rectangle2D.Double p = platforms.get(i); // the current platform
            g.setColor(new Color(138, 108, 172)); // purple for the platform body
            g.fillRoundRect((int) p.x, (int) p.y, (int) p.width, (int) p.height, 10, 10); // draw the platform
            g.setColor(new Color(196, 166, 226)); // lighter purple for the top edge
            g.fillRoundRect((int) p.x, (int) p.y, (int) p.width, 4, 4, 4); // thin light strip on top
        }
    }
}

// ===================== Fighter.java =====================
// base class for every monster (smash style)
//
// controls (see Controls.java):
//   attack = neutral attack
//   direction + attack = side, up or down attack
//   attack + shield together = that monster's special
//   hold shield = shield bubble
//   down + shield = taunt
//
// each monster only sets its stats, its five moves and how it looks
abstract class Fighter {  // every monster extends this class
    // how many monsters there are, has to match the sprites in Sprites.java
    public static final int COUNT = Sprites.COUNT;  // same number as the sprites
    public static final Color[] PLAYER_COLORS = {new Color(255, 96, 96), new Color(96, 168, 255)};  // colors for player 1 (red) and player 2 (blue)
    public static final double GRAVITY = 0.95;  // gravity: how much we fall faster every frame, big so jumps feel snappy
    public static final double JUMP_MULT = 1.1;  // jump multiplier: makes every jump a bit stronger
    public static final double SPEED_MULT = 1.1;  // speed multiplier: makes everyone run a bit faster
    public static final double AIR_MULT = 0.75;  // air multiplier: in the air you move slower so jumps are not too wide

    // attackKind values
    public static final int NEUTRAL = 1, SIDE = 2, UP = 3, DOWN = 4, SPECIAL = 5;  // the numbers for each kind of attack

    public static Fighter make(int index, int player) {  // makes the monster for a menu pick and a player number
        switch (index) {  // check which monster was picked
            case 0:  return new Dracohm(player);  // 0 is Dracohm
            case 1:  return new Fawna(player);  // 1 is Fawna
            case 2:  return new Hissteria(player);  // 2 is Hissteria
            case 3:  return new Abracat(player);  // 3 is Abracat
            case 4:  return new Spoink(player);  // 4 is Spoink
            case 5:  return new Vulpyre(player);  // 5 is Vulpyre
            case 6:  return new Krillionaire(player);  // 6 is Krillionaire
            default: return new Frostarch(player);  // anything else is Frostarch
        }
    }

    protected double x, y, vx, vy;  // position (x, y) and speed (vx, vy)
    protected int w = 48, h = 58;  // hitbox size, each monster sets it from its sprite
    protected double gravScale = 1.0;  // gravity scale for this monster, lower means floatier
    protected double moveScale = 1.0;  // makes attack ranges and sizes fit the art
    protected int facing = 1;  // which way we face, 1 is right and -1 is left
    // the other fighter, set when the match starts, specials use it to aim
    public Fighter foe;  // the other player
    protected boolean onGround, moving, shielding;  // true or false: on the ground, running, shield up
    protected int jumpsLeft = 2, groundIdx = -1;  // jumps we have left (double jump) and which platform we stand on

    protected double percent, shieldHP = 100;  // percent is damage taken, shieldHP is how strong the shield is
    protected int stocks = 3;  // lives we have left
    protected int hitstun, stunned, invuln, animTick, flash;  // timers: stuck from a hit, stunned, cant be hit, animation, white flash
    protected int lag, lagTotal, attackKind, attackT, tauntT, dashTimer, dropT, specialCd;  // timers: move lag, attack time, taunt, dash, dropping through a platform, special cooldown
    protected double dashSpeed;  // speed during a dash move

    // frames of end lag after each move, the index is the attackKind
    protected final int[] lagOf = {0, 14, 18, 22, 22, 36};  // lag for each move kind, special is the longest
    protected int specialCdMax = 90;  // how long to wait before using the special again
    protected double speed = 5, jumpPower = 12.5, weight = 1.0;  // this monster's run speed, jump strength and how heavy it is

    protected final int player;  // which player this is (0 or 1)
    protected final int[] keys;  // the keys this player uses

    protected Fighter(int player) {  // constructor for a fighter
        this.player = player;  // save the player number
        this.keys = Controls.KEYS[player];  // get this player's keys from Controls
    }

    // ---- defined by each monster ----
    public abstract String name();  // each monster gives its own name
    public abstract String blurb();  // and a short description
    // names of the moves: neutral, side, up, down, special
    public abstract String[] moveNames();  // and the names of its five moves
    protected abstract void neutral(List<Hitbox> boxes);  // the neutral attack
    protected abstract void side(List<Hitbox> boxes);  // the side attack
    protected abstract void up(List<Hitbox> boxes);  // the up attack
    protected abstract void down(List<Hitbox> boxes);  // the down attack
    protected abstract void special(List<Hitbox> boxes);  // the special attack
    // draw with the feet at (0,0), body going up (negative y), facing right, about 60px wide
    protected abstract void paintBody(Graphics2D g, int t);  // each monster draws its own body

    // ---- small helpers ----
    public double getCx() { return x + w / 2.0; }  // x of the center of the monster
    public double getCy() { return y + h / 2.0; }  // y of the center of the monster
    public java.awt.geom.Rectangle2D getBounds() { return new java.awt.geom.Rectangle2D.Double(x + 4, y, w - 8, h); }  // the box used to check hits, a bit skinnier than the monster
    public boolean isHurt() { return hitstun > 0 || stunned > 0; }  // true if we are stuck from a hit or stunned
    // how far through the current move we are, from 0 to 1
    protected double progress() { return lagTotal == 0 ? 1 : Math.min(1.0, (double) attackT / lagTotal); }  // how far through the move, 1 if no move is going

    public void place(double nx, double ny, int face) {  // puts the monster at a spot
        x = nx; y = ny; vx = 0; vy = 0; facing = face;  // set position, stop moving and face a direction
    }

    public void respawn(double nx, double ny) {  // brings the monster back after losing a life
        place(nx, ny, facing);  // put it at the spawn spot
        percent = 0; shieldHP = 100;  // reset damage and the shield
        invuln = 130; hitstun = 0; stunned = 0; lag = 0; attackKind = 0;  // invincible for a bit and cancel any stun or move
        dashTimer = 0; tauntT = 0; jumpsLeft = 2;  // cancel dash and taunt and give back both jumps
    }

    // a hitbox that stays stuck to the monster (swipes, kicks), fwd and up are offsets from the body center
    protected Hitbox melee(double fwd, double upOff, int bw, int bh, int life,  // makes a melee hitbox
                           double dmg, double kx, double ky, Color c, List<Hitbox> boxes) {  // (these are the rest of the inputs: size, time, damage, knockback, color, list)
        fwd *= moveScale; upOff *= moveScale; bw = (int) (bw * moveScale); bh = (int) (bh * moveScale);  // scale the offsets and size to match the art
        Hitbox hb = new Hitbox(this, getCx() + facing * fwd, getCy() + upOff, bw, bh, life, dmg, kx * facing, ky, c);  // make the hitbox in front of us, knockback flips with the way we face
        hb.follow = true;  // tell it to follow the monster
        hb.relX = facing * fwd;  // remember how far in front it should stay
        hb.relY = upOff;  // and how high up
        boxes.add(hb);  // add it to the list of hitboxes
        return hb;  // give it back so the move can change it more
    }

    // a hitbox that flies on its own (fireballs, bubbles, gusts)
    protected Hitbox projectile(double fwd, double upOff, int bw, int bh, double sx, double sy,  // makes a projectile hitbox
                                double grav, int life, double dmg, double kx, double ky,  // (more inputs: speed, gravity, time, damage, knockback, goes through or not)
                                boolean pierce, Color c, List<Hitbox> boxes) {  // (color and the list)
        fwd *= moveScale; upOff *= moveScale; bw = (int) (bw * moveScale); bh = (int) (bh * moveScale);  // scale the offsets and size to match the art
        Hitbox hb = new Hitbox(this, getCx() + facing * fwd, getCy() + upOff, bw, bh, life, dmg, kx * facing, ky, c);  // make the hitbox in front of us
        hb.vx = sx * facing;  // its sideways speed, flipped by facing
        hb.vy = sy;  // its up and down speed
        hb.grav = grav;  // how much gravity pulls on it
        hb.pierce = pierce;  // if true it goes through enemies
        hb.hold = true;  // waits next to us while the move winds up
        hb.relX = facing * fwd;  // remember its spot next to us
        hb.relY = upOff;  // and how high up
        boxes.add(hb);  // add it to the list of hitboxes
        return hb;  // give it back
    }

    protected void startMove(int kind, List<Hitbox> boxes) {  // starts an attack move
        attackKind = kind;  // remember which kind of attack
        attackT = 0;  // attack timer starts at 0
        lag = lagTotal = lagOf[kind];  // set the lag for this move from the lag table
        switch (kind) {  // pick the right move to run
            case NEUTRAL: neutral(boxes); break;  // neutral attack
            case SIDE:    side(boxes);    break;  // side attack
            case UP:      up(boxes);      break;  // up attack
            case DOWN:    down(boxes);    break;  // down attack
            default:      special(boxes); break;  // anything else is the special
        }
    }

    // ---- per-frame update ----
    public void update(Set<Integer> held, Set<Integer> tapped, Arena arena, List<Hitbox> boxes) {  // runs every frame to update the monster
        animTick++;  // count frames for animation
        if (invuln > 0) invuln--;  // invincible timer counts down
        if (hitstun > 0) hitstun--;  // hitstun timer counts down
        if (stunned > 0) stunned--;  // stun timer counts down
        if (specialCd > 0) specialCd--;  // special cooldown counts down
        if (dropT > 0) dropT--;  // platform drop timer counts down
        if (flash > 0) flash--;  // white flash timer counts down
        if (tauntT > 0) tauntT--;  // taunt timer counts down
        if (lag > 0) { lag--; attackT++; if (lag == 0) attackKind = 0; }  // move lag counts down, when it ends the attack is over

        boolean kL = held.contains(keys[Controls.LEFT]);  // is left held
        boolean kR = held.contains(keys[Controls.RIGHT]);  // is right held
        boolean kU = held.contains(keys[Controls.UP]);  // is up held
        boolean kD = held.contains(keys[Controls.DOWN]);  // is down held
        boolean kA = held.contains(keys[Controls.ATTACK]);  // is attack held
        boolean kS = held.contains(keys[Controls.SHIELD]);  // is shield held
        boolean tA = tapped.contains(keys[Controls.ATTACK]);  // was attack just tapped
        boolean tS = tapped.contains(keys[Controls.SHIELD]);  // was shield just tapped
        boolean tSp = tapped.contains(keys[Controls.SPECIAL]);  // was the special key just tapped
        boolean tT = tapped.contains(keys[Controls.TAUNT]);  // was the taunt key just tapped
        boolean tU = tapped.contains(keys[Controls.UP]);  // was up just tapped (for jumping)
        boolean tD = tapped.contains(keys[Controls.DOWN]);  // was down just tapped
        int dir = (kR ? 1 : 0) - (kL ? 1 : 0);  // dir is 1 for right, -1 for left, 0 for none

        boolean busy = hitstun > 0 || stunned > 0 || lag > 0 || dashTimer > 0 || tauntT > 0;  // busy means we cant move freely (hurt, stunned, in a move, dashing, taunting)
        shielding = !busy && onGround && kS && !kA && shieldHP > 0;  // shield is up if not busy, on the ground, holding shield, not attacking and the shield is not empty

        if (shielding) {  // if the shield is up
            shieldHP -= 0.3;  // it slowly wears down
            if (shieldHP <= 0) breakShield();  // if it hits 0 the shield breaks
        } else if (shieldHP < 100) {  // otherwise if it is not full
            shieldHP = Math.min(100, shieldHP + 0.2);  // it slowly fills back up
        }

        boolean fastFall = false;  // fast fall is off to start
        if (dashTimer > 0) {  // if we are dashing
            dashTimer--;  // dash timer counts down
            vx = dashSpeed * 1.05 * facing;  // move fast in the facing direction
            vy = 0;  // no up or down speed during a dash
        } else if (!busy) {  // otherwise if we are free to act
            boolean special = tSp || (tA && kS) || (tS && kA);  // special is the special key, or attack + shield together
            if (special && specialCd == 0) {  // if special was asked for and is not on cooldown
                startMove(SPECIAL, boxes);  // do the special move
                specialCd = specialCdMax;  // start the cooldown
            } else if ((tT || (tS && kD && !kA)) && onGround) {  // taunt key, or down + shield, only on the ground
                tauntT = 55;  // start the taunt timer
                vx = 0;  // stand still while taunting
            } else if (tA && !kS) {  // if attack was tapped and shield is not held
                int kind = kU ? UP : kD ? DOWN : dir != 0 ? SIDE : NEUTRAL;  // pick the kind: up, down, side (if holding left or right) or neutral
                if (kind == SIDE) facing = dir;  // side attacks turn us to the direction we hold
                startMove(kind, boxes);  // start the move
            } else if (shielding) {  // if the shield is up
                vx *= 0.7;  // slow down so we stop fast
            } else {  // otherwise we can walk and jump
                if (dir != 0) facing = dir;  // turn to the direction we are pressing
                double accel = onGround ? 0.4 : 0.2;  // how fast we speed up, faster on the ground
                vx += (dir * speed * SPEED_MULT * (onGround ? 1.0 : AIR_MULT) - vx) * accel;  // ease our speed toward the target speed (slower in the air)
                if (!onGround && vy > 0 && kD) fastFall = true;  // hold Down in the air while falling to drop faster
                if (tU && jumpsLeft > 0) {  // if we tapped up and have jumps left
                    vy = -jumpPower * JUMP_MULT;  // jump by going up (negative y)
                    jumpsLeft--;  // use up one jump
                    onGround = false;  // we are not on the ground anymore
                }
                if (tD && onGround && groundIdx > 0 && !kS) dropT = 14;  // tap Down on a thin platform to fall through it
            }
        } else if (lag > 0) {  // if we are in the middle of a move
            vx *= onGround ? 0.85 : 0.99;  // slow down a bit, more on the ground
        } else if (tauntT > 0) {  // if we are taunting
            vx *= 0.8;  // slow down fast
        } else {  // otherwise we are hurt
            vx *= stunned > 0 ? 0.9 : 0.985;  // slide through the air from the hit, stunned slows faster
        }

        if (dashTimer == 0) vy += GRAVITY * gravScale;  // gravity pulls us down, unless we are dashing
        if (fastFall) vy = Math.min(vy + 1.0, 22);  // fast fall: fall faster up to a max of 22
        else if (vy > 17) vy = 17;  // otherwise the normal max fall speed is 17

        double prevBottom = y + h;  // remember where our feet were before we moved
        x += vx;  // move sideways
        y += vy;  // move up or down

        onGround = false;  // assume we are in the air
        groundIdx = -1;  // and not on any platform
        if (vy >= 0) {  // only land if we are falling or still
            for (int i = 0; i < arena.platforms.size(); i++) {  // go through every platform
                if (i > 0 && dropT > 0) continue;  // skip the thin platforms while dropping through
                java.awt.geom.Rectangle2D.Double p = arena.platforms.get(i);  // get this platform
                boolean overX = x + w - 6 > p.x && x + 6 < p.x + p.width;  // are we over the platform sideways (a little slack on each side)
                if (overX && prevBottom <= p.y + 1 && y + h >= p.y) {  // did our feet go from above the top to touching it
                    y = p.y - h;  // put our feet on top of the platform
                    vy = 0;  // stop falling
                    onGround = true;  // we are on the ground now
                    groundIdx = i;  // remember which platform
                    jumpsLeft = 2;  // give back both jumps
                }
            }
        }
        moving = onGround && Math.abs(vx) > 0.8 && !shielding;  // running means on the ground, moving fast enough and no shield
    }

    private void breakShield() {  // what happens when the shield breaks
        shieldHP = 35;  // shield comes back at 35
        shielding = false;  // shield is off
        stunned = 110;  // stunned for a long time
        vy = -9;  // pop up into the air
        onGround = false;  // not on the ground anymore
    }

    // returns true if the shield blocked the hit
    public boolean takeHit(double dmg, double kx, double ky) {  // called when this monster gets hit
        flash = 6;  // white flash for 6 frames
        if (shielding) {  // if the shield is up
            shieldHP -= dmg * 3.2;  // shield takes extra damage from the hit
            vx = Math.signum(kx) * 2;  // get pushed back a tiny bit
            if (shieldHP <= 0) breakShield();  // if the shield is gone it breaks
            return true;  // tell the hit it was blocked
        }
        percent += dmg;  // add damage to the percent
        double scale = (1 + percent / 45.0) / weight;  // knockback gets bigger with more percent, heavy monsters get pushed less
        vx = Math.max(-30, Math.min(30, kx * scale));  // set sideways knockback speed, max 30 either way
        vy = Math.max(-34, Math.min(34, ky * scale));  // set up or down knockback speed, max 34 either way
        hitstun = Math.min(45, 10 + (int) (percent / 7));  // hitstun gets longer with more percent, max 45 frames
        lag = 0; attackKind = 0; dashTimer = 0; tauntT = 0;  // cancel any move, dash and taunt
        onGround = false;  // we fly into the air
        return false;  // tell the hit it was not blocked
    }

    // ---- drawing ----
    public void draw(Graphics2D g) {  // draws the monster on the screen
        if (invuln > 0 && (invuln / 4) % 2 == 0) return;  // blink when invincible by skipping some frames
        if (shielding) {  // if the shield is up draw the bubble
            double r = Math.max(w, h) * 0.6 + shieldHP * 0.12;  // bubble size, bigger when the shield is strong
            Art.glow(g, getCx(), getCy(), r + 10, PLAYER_COLORS[player]);  // glow around the bubble
            g.setColor(Art.alpha(Art.light(PLAYER_COLORS[player], 0.4), 90));  // fill the bubble with a see through light color
            g.fill(Art.oval(getCx(), getCy(), r, r));  // draw the filled circle
            g.setColor(Art.alpha(Color.WHITE, 170));  // white outline color, see through
            g.setStroke(new BasicStroke(2.5f));  // outline is a bit thick
            g.draw(Art.oval(getCx(), getCy(), r, r));  // draw the outline circle
        }
        drawAt(g, getCx(), y + h, 1.0, facing, animTick);  // draw the monster with its feet at the bottom of the hitbox

        g.setColor(PLAYER_COLORS[player]);  // use the player color
        int tx = (int) getCx(), ty = (int) y - 22;  // spot for the arrow, above the head
        g.fillPolygon(new int[]{tx - 7, tx + 7, tx}, new int[]{ty - 10, ty - 10, ty}, 3);  // draw a little triangle arrow over the monster to show which player it is
    }

    // draws the monster with its feet at (fx, fy), the menus use this too
    public void drawAt(Graphics2D g, double fx, double fy, double scale, int face, int t) {  // the drawing method with feet position, size, direction and time
        AffineTransform old = g.getTransform();  // save the old drawing setup so we can put it back
        g.translate(fx, fy);  // move the drawing to the feet spot
        g.scale(scale * face, scale);  // scale it and flip it if facing left
        g.setPaint(new Color(0, 0, 0, 55));  // dark see through color for the shadow
        g.fill(Art.oval(0, 1, 26, 5));  // draw a little shadow oval under the feet
        AffineTransform body = g.getTransform();  // save this setup
        paintBody(g, t);  // the monster draws its own body
        g.setTransform(body);  // go back to the saved setup
        g.setTransform(old);  // and back to the old one so other drawing is not messed up
    }

    // which sprite this monster uses (menus and the HUD)
    public int spriteIndex = 0;

    // big nice picture for the menus, sprite monsters change this
    public void drawBig(Graphics2D g, double cx, double footY, int k, int t) { }
}

// ===================== SpriteFighter.java =====================
// A Fighter drawn from pixel art (see Sprites.java).
// Moves that have an animation clip play it frame by frame while the move happens.
// Everything else (walking, jumping, moves with no clip) is animated by code
// using squash and stretch, lunges, tilts, spins and flashes.
abstract class SpriteFighter extends Fighter {   // extends Fighter so it gets all the fight stuff
    // how much we make the 48x48 art bigger in the game
    public static final double SPR = 2.0;   // art is drawn 2 times bigger

    private final BufferedImage img, white;   // img is the normal picture, white is an all white copy for flashing
    private final int bx0, by0, bx1, by1;    // visible bounds in the scaled image
    protected final Color aura;   // color of the glow for specials
    // one animation clip for each attack kind (null means we animate it in code), plus one for shielding
    protected final Clip[] clipOf = new Clip[6];   // 6 slots, one for each attack kind
    protected Clip shieldClip;   // the clip used while shielding
    // how it moves on the ground: 0 = trot, 1 = slither (snakes), 2 = waddle, 3 = bounce
    protected int moveStyle = 0;   // starts as trot

    protected SpriteFighter(int player, int sprite, Color aura) {   // constructor, sets up this monster
        super(player);   // let Fighter do its setup first
        this.spriteIndex = sprite;   // remember which sprite we use
        this.aura = aura;   // remember the glow color
        moveScale = SPR / 1.5;      // attack ranges were tuned for 1.5x art, so they grow with it
        img = Sprites.scaled(sprite, SPR, false);   // make the normal big picture
        white = Sprites.scaled(sprite, SPR, true);   // make the white big picture
        int[] b = Sprites.bounds(sprite);   // get the visible edges of the sprite
        bx0 = (int) (b[0] * SPR); by0 = (int) (b[1] * SPR);   // left and top edges, scaled up
        bx1 = (int) Math.ceil(b[2] * SPR); by1 = (int) Math.ceil(b[3] * SPR);   // right and bottom edges, scaled up (rounded up)
        w = (int) ((bx1 - bx0) * 0.78);   // hitbox width is a bit smaller than the picture
        h = (int) ((by1 - by0) * 0.92);   // hitbox height is a bit smaller than the picture
        clipOf[NEUTRAL] = Sprites.clip(sprite, "neutral");   // load the neutral attack clip
        clipOf[SIDE] = Sprites.clip(sprite, "side");   // load the side attack clip
        clipOf[UP] = Sprites.clip(sprite, "up");   // load the up attack clip
        clipOf[DOWN] = Sprites.clip(sprite, "down");   // load the down attack clip
        clipOf[SPECIAL] = Sprites.clip(sprite, "special");   // load the special attack clip
        shieldClip = Sprites.clip(sprite, "shield");   // load the shield clip
    }

    // tells how many game frames after the move starts an animation frame shows up (used to time hitboxes)
    protected int at(int kind, int frame) {   // get the clip for this attack
        Clip c = clipOf[kind];   // no clip means no delay, otherwise spread frames over the length of the move
        return c == null ? 0 : (int) Math.round(frame * (double) lagOf[kind] / c.n);
    }

    // shoots the projectile that is drawn in the move's animation.
    // It leaves the body on the launch frame and then flies by itself.
    protected Hitbox shoot(int kind, double sx, double sy, double grav, int life, double dmg, double kx, double ky,   // parameters are the speed, gravity, life, damage, knockback and color of the shot
                           boolean pierce, Color col, List<Hitbox> b) {
        Clip c = clipOf[kind];   // get the clip for this attack
        if (c == null || !c.hasShot()) return projectile(38, -30, 36, 36, sx, sy, grav, life, dmg, kx, ky, pierce, col, b);   // if there is no clip or no shot picture, make a plain projectile instead
        BufferedImage[] fr = c.shot();   // the pictures of the shot
        double fwdPx = (c.pcx - c.ax) * SPR;   // how far forward the shot starts, in pixels
        double upPx = h / 2.0 + (c.pcy - c.ay) * SPR;      // from the body's middle (down is +)
        int bw = Math.max(24, (int) (fr[0].getWidth() * 0.7)), bh = Math.max(24, (int) (fr[0].getHeight() * 0.7));   // shot hitbox size is 70 percent of the picture but at least 24
        Hitbox hb = projectile(fwdPx / moveScale, upPx / moveScale, (int) (bw / moveScale), (int) (bh / moveScale),   // make the projectile (divide by moveScale because ranges were tuned for smaller art)
                               sx, sy, grav, life, dmg, kx, ky, pierce, col, b);
        hb.frames = fr;   // use the shot pictures for drawing
        hb.delay = at(kind, c.launch);   // wait until the launch frame to appear
        return hb;   // give back the finished hitbox
    }

    // a hitbox that the animation already shows, so we draw nothing extra. It starts when that frame shows.
    protected Hitbox hit(Hitbox hb, int kind, int frame) {
        hb.hidden = true;   // don't draw this hitbox
        hb.delay = at(kind, frame);   // delay it until the animation frame shows
        return hb;   // give back the hitbox
    }

    // draws a see-through glowing copy of this monster (used by specials that make clones)
    void paintClone(Graphics2D g, double fx, double fy, int face, float alpha, Color tint) {
        AffineTransform old = g.getTransform();   // save the old position and rotation so we can undo our changes
        Composite oc = g.getComposite();   // save the old see-through setting
        g.translate(fx, fy);   // move to where the clone is
        g.scale(face, 1);   // flip left or right depending on which way it faces
        g.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, Math.max(0f, Math.min(1f, alpha * 0.75f))));   // make it see-through, alpha is kept between 0 and 1
        int cx = (bx0 + bx1) / 2;   // middle of the sprite sideways
        g.drawImage(img, -cx, -by1, null);   // draw the normal picture with its feet at the origin
        g.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, Math.max(0f, Math.min(1f, alpha * 0.35f))));   // now make a fainter layer for the glow
        g.drawImage(white, -cx, -by1, null);   // draw the white copy on top so it looks glowy
        g.setComposite(oc);   // put the see-through setting back
        g.setTransform(old);   // put the position back
    }

    private void drawClip(Graphics2D g, Clip c, int fi) {   // draws one frame of a clip
        int x = -(int) Math.round(c.ax * SPR), y = -(int) Math.round(c.ay * SPR);   // position so the clip's anchor point lands at the origin
        g.drawImage(c.frame(fi), x, y, null);   // draw the frame
        if (flash > 0) {   // if we are flashing from getting hit
            Composite old = g.getComposite();   // save the old see-through setting
            g.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, Math.min(1f, flash * 0.14f)));   // flash gets less strong as the number goes down
            g.drawImage(c.white(fi), x, y, null);   // draw the white copy on top
            g.setComposite(old);   // put the see-through setting back
        }
    }

    private double bodyH() { return by1 - by0; }   // height of the visible sprite

    @Override
    protected void paintBody(Graphics2D g, int t) {   // draws the monster (t is the frame counter)
        double p = progress(), s = Math.sin(p * Math.PI);   // p is how far through the move we are (0 to 1), s is a smooth bump that goes 0 up to 1 and back to 0
        boolean air = !onGround, hurt = isHurt();   // air is true if off the ground, hurt is true if getting knocked back
        double sx = 1, sy = 1, dx = 0, dy = 0, rot = 0, shx = 0;   // sx, sy = squash/stretch, dx, dy = shift, rot = tilt, shx = lean

        if (!hurt) {                                       // the monster's own animation, if it has one
            if (attackKind >= NEUTRAL && clipOf[attackKind] != null) {
                Clip c = clipOf[attackKind];   // use the clip for this attack
                drawClip(g, c, Math.min(c.n - 1, (int) (p * c.n)));   // pick the frame from progress, never past the last one
                return;   // clip is drawn so we are done
            }
            if (shielding && shieldClip != null) {
                drawClip(g, shieldClip, 1 + (t / 3) % (shieldClip.n - 1));   // loop the defense, skipping the idle first frame
                return;   // shield clip is drawn so we are done
            }
        }
        if (hurt) {
            rot = -0.28;   // tilt backwards when hurt
            dx = (t % 4 < 2) ? -2 : 2;   // shake left and right every 2 frames
        } else if (tauntT > 0) {
            dy = -Math.abs(Math.sin(t * 0.3)) * 9;   // taunt: hop up and down
            sx = Math.cos(t * 0.35);   // taunt: spin around by squeezing the width (cos goes from 1 to -1)
            if (Math.abs(sx) < 0.12) sx = 0.12;   // don't let the width get too close to 0
        } else if (attackKind == NEUTRAL) {
            dx = 9 * s; rot = 0.07 * s;   // neutral attack: lunge forward 9 and tilt a little
        } else if (attackKind == SIDE) {
            dx = 13 * s; rot = 0.22 * s;   // side attack: lunge forward 13 and tilt more
        } else if (attackKind == UP) {
            sy = 1 + 0.18 * s; sx = 1 - 0.06 * s; dy = -6 * s;   // up attack: stretch tall, get thinner, and jump up 6
        } else if (attackKind == DOWN) {
            sy = 1 - 0.2 * s; sx = 1 + 0.14 * s; rot = 0.2 * s;   // down attack: squash short, get wider, and tilt
        } else if (attackKind == SPECIAL) {
            dx = Math.sin(t * 1.4) * 2; sx = sy = 1 + 0.09 * s;   // special: shake a bit and grow 9 percent
        } else if (air) {
            if (vy < 0) { sy = 1.09; sx = 0.94; } else { sy = 0.96; sx = 1.04; }   // going up: stretch tall and thin, going down: squash short and wide
            rot = Math.max(-0.2, Math.min(0.2, vx * 0.02));   // tilt a little with sideways speed, limited to +/- 0.2
        } else if (moving) {
            if (moveStyle == 1) {                       // slither: S-shaped wave, no hopping
                shx = 0.2 * Math.sin(t * 0.33);   // lean back and forth like an S shape
                dx = 3 * Math.sin(t * 0.33 + 1.2);   // slide sideways a little
                sx = 1 + 0.05 * Math.sin(t * 0.66);   // width wiggles twice as fast
            } else if (moveStyle == 2) {                // waddle: rock side to side
                rot = 0.12 * Math.sin(t * 0.3);   // tilt left and right
                dy = -Math.abs(Math.sin(t * 0.3)) * 1.5;   // small bob up each step
            } else if (moveStyle == 3) {                // bounce
                dy = -Math.abs(Math.sin(t * 0.3)) * 7;   // big hop of 7 pixels
                sy = 1 + 0.06 * Math.cos(t * 0.6);   // squash and stretch a tiny bit while bouncing
            } else {                                    // trot: lean into the run, quick light bob
                rot = 0.08 + 0.03 * Math.sin(t * 0.8);   // lean forward 0.08 plus a small wobble
                dy = -Math.abs(Math.sin(t * 0.55)) * 1.5;   // small bob of 1.5 pixels
                sx = 1 + 0.035 * Math.sin(t * 1.1);   // width wiggles a tiny bit
            }
        } else {   // standing still
            sy = 1 + 0.025 * Math.sin(t * 0.12);   // slow tiny breathing, 2.5 percent
        }

        // glowing aura for specials and taunts
        if (attackKind == SPECIAL || tauntT > 0) {
            double r = bodyH() * (0.7 + 0.1 * Math.sin(t * 0.4));   // aura radius is about the body height and pulses
            Art.glow(g, 0, -bodyH() / 2, r, aura);   // draw the glow in the middle of the body
            for (int i = 0; i < 5; i++) {   // 5 little squares that circle around
                double a = t * 0.12 + i * Math.PI * 2 / 5;   // angle for this square, they spin over time and are spaced evenly
                g.setPaint(Art.light(aura, 0.5));   // make the square a light version of the aura color
                g.fillRect((int) (Math.cos(a) * r * 0.9) - 2, (int) (-bodyH() / 2 + Math.sin(a) * r * 0.9) - 2, 5, 5);   // put the square on the circle
            }
        }

        g.translate(dx, dy);   // move by dx, dy
        g.rotate(rot, 0, -bodyH() / 2);   // tilt around the middle of the body
        if (shx != 0) g.shear(shx, 0);   // lean sideways if needed
        g.scale(sx, sy);   // squash and stretch
        int cx = (bx0 + bx1) / 2;   // middle of the sprite sideways
        g.drawImage(img, -cx, -by1, null);   // draw the sprite with its feet at the origin
        if (flash > 0) {   // if flashing from a hit
            Composite old = g.getComposite();   // save the old see-through setting
            g.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, Math.min(1f, flash * 0.14f)));   // flash fades as the number goes down
            g.drawImage(white, -cx, -by1, null);   // draw the white copy on top
            g.setComposite(old);   // put the see-through setting back
        }
    }

    @Override
    public void drawBig(Graphics2D g, double cx, double footY, int k, int t) {   // draws a big version for menus, k is the scale
        BufferedImage big = Sprites.frontScaled(spriteIndex, k);      // menus show the front view
        int[] b = Sprites.bounds(Sprites.front(spriteIndex));   // edges of the front picture
        double bob = Math.sin(t * 0.08) * 3;   // slow up and down floating
        AffineTransform old = g.getTransform();   // save the old position
        g.translate(cx, footY + bob);   // move to the spot, plus the float
        g.setPaint(new Color(0, 0, 0, 70));   // dark see-through color for the shadow
        g.fill(Art.oval(0, -bob + 2, (b[2] - b[0]) * k * 0.4, 7));   // draw a small oval shadow on the ground
        g.drawImage(big, (int) (-(b[0] + b[2]) * k / 2.0), -b[3] * k, null);   // draw the big picture centered with feet on the ground
        g.setTransform(old);   // put the position back
    }
}

// ===================== Dracohm.java =====================
// Electric dragon. Balanced all around, with a fast lightning bolt special.
class Dracohm extends SpriteFighter {
    private static final Color ZAP = new Color(255, 232, 70);  // yellow electric color
    private static final Color BLUE = new Color(90, 200, 255);  // cyan color for the scales and bolts

    public Dracohm(int player) {
        super(player, 0, ZAP);  // sprite 0 and main color
        speed = 5.2;  // how fast it runs, middle of the pack
        jumpPower = 12.4;  // how high it jumps
        weight = 1.0;  // normal weight
        lagOf[NEUTRAL] = 20; lagOf[SIDE] = 26; lagOf[UP] = 22; lagOf[DOWN] = 26; lagOf[SPECIAL] = 48;  // how many frames each move takes, in order neutral, side, up, down, special
        specialCdMax = 90;  // frames to wait before the special can be used again
    }

    // name shown in the menu
    @Override public String name() { return "Dracohm"; }
    // short description on the select screen
    @Override public String blurb() { return "Electric dragon. Balanced, with glowing cyan scale markings."; }
    // names of the 5 moves in order
    @Override public String[] moveNames() {
        return new String[]{"Volt Claw", "Thunderbolt", "Sky Spark", "Static Field", "Heaven's Wrath"};
    }

    // quick claw swipe in front, knocks the enemy back a bit
    @Override protected void neutral(List<Hitbox> b) {
        hit(melee(30, -22, 70, 42, 9, 6, 6.5, -4, ZAP, b), NEUTRAL, 5);  // box 30 in front, 70x42 big, lasts 9 frames, 6 damage, knocks back and a little up, starts on animation frame 5
    }
    // shoots a fast blue bolt forward that goes through enemies
    @Override protected void side(List<Hitbox> b) {
        shoot(SIDE, 12, 0, 0, 38, 6, 6, -3, true, BLUE, b);  // bolt speed 12 straight, no gravity, lives 38 frames, 6 damage, true means it pierces
    }
    // zap above the head that launches the enemy straight up
    @Override protected void up(List<Hitbox> b) {
        melee(0, -52, 64, 62, 10, 7, 0, -9.5, ZAP, b).delay = 5;  // big box above the head, 7 damage, sends them straight up, waits 5 frames before the hit
    }
    // wide shock around the feet that hits both sides
    @Override protected void down(List<Hitbox> b) {
        Hitbox hb = melee(0, -10, 112, 36, 12, 6, 4.5, -4, BLUE, b);  // very wide flat box around the body, lasts 12 frames, 6 damage
        hb.delay = 6;  // waits 6 frames before the hit starts
        hb.radial = true;  // radial means it pushes enemies away from the middle, either side
    }
    // calls down lightning from the sky
    @Override protected void special(List<Hitbox> b) {
        Specials.lightning(this, b, at(SPECIAL, 5), BLUE);  // lightning starts at animation frame 5 of the special
    }
}

// ===================== Fawna.java =====================
// Young forest deer. Fast and light, rushes in with its antlers and throws a fan of leaves.
class Fawna extends SpriteFighter {
    private static final Color LEAF = new Color(120, 224, 110);  // green color for leaves
    private static final Color BARK = new Color(190, 130, 80);  // brown color for antlers and rocks

    public Fawna(int player) {
        super(player, 1, LEAF);  // sprite 1 and main color
        speed = 5.9;  // fast runner
        jumpPower = 13.2;  // jumps pretty high
        weight = 0.9;  // light, so it gets knocked back more
        lagOf[NEUTRAL] = 22; lagOf[SIDE] = 28; lagOf[UP] = 22; lagOf[DOWN] = 24; lagOf[SPECIAL] = 46;  // how many frames each move takes, in order neutral, side, up, down, special
        specialCdMax = 80;  // frames to wait before the special can be used again, short so special comes back fast
    }

    // name shown in the menu
    @Override public String name() { return "Fawna"; }
    // short description on the select screen
    @Override public String blurb() { return "Young forest deer. Fast and light, rushes in with its antlers."; }
    // names of the 5 moves in order
    @Override public String[] moveNames() {
        return new String[]{"Antler Sweep", "Leaf Barrage", "Antler Toss", "Hoof Quake", "Boulder Burst"};
    }

    // dashes forward and hits with its antlers
    @Override protected void neutral(List<Hitbox> b) {
        dashTimer = 8;  // dashes for 8 frames while attacking
        dashSpeed = 6;  // speed of the dash
        hit(melee(34, -24, 66, 44, 9, 6, 6, -3.5, BARK, b), NEUTRAL, 4);  // antler box 34 in front, 66x44, lasts 9 frames, 6 damage, starts on animation frame 4
    }
    // throws a leaf that drifts forward and sinks a little
    @Override protected void side(List<Hitbox> b) {
        shoot(SIDE, 9, -0.5, 0.12, 42, 5, 5, -3, false, LEAF, b);  // leaf speed 9, floats up a tiny bit then falls (gravity 0.12), lives 42 frames, 5 damage, does not pierce
    }
    // antler toss, hits above and launches the enemy up
    @Override protected void up(List<Hitbox> b) {
        melee(10, -54, 62, 60, 9, 7, 0.5, -10, BARK, b).delay = 4;  // box above and a bit in front, 7 damage, knocks almost straight up, waits 4 frames
    }
    // stomps the ground, hits a wide area on both sides
    @Override protected void down(List<Hitbox> b) {
        Hitbox hb = melee(0, -8, 98, 30, 10, 6, 4, -4, LEAF, b);  // wide low box around the feet, 6 damage
        hb.delay = 6;  // waits 6 frames before the hit starts
        hb.radial = true;  // radial means it pushes enemies away from the middle
    }
    // boulder burst, rocks fly out
    @Override protected void special(List<Hitbox> b) {
        Specials.boulder(this, b, at(SPECIAL, 6), BARK);  // boulders start at animation frame 6 of the special
    }
}

// ===================== Hissteria.java =====================
// Purple viper. Big, slow and heavy, with long reach and an arcing venom glob.
class Hissteria extends SpriteFighter {
    private static final Color ACID = new Color(176, 240, 60);  // toxic green color
    private static final Color PURPLE = new Color(170, 90, 230);  // purple color for the snake

    public Hissteria(int player) {
        super(player, 2, ACID);  // sprite 2 and main color
        speed = 4.2;  // slow runner
        jumpPower = 11.6;  // low jump
        weight = 1.25;  // heavy, so it takes less knockback
        lagOf[NEUTRAL] = 22; lagOf[SIDE] = 28; lagOf[UP] = 26; lagOf[DOWN] = 24; lagOf[SPECIAL] = 46;  // how many frames each move takes, in order neutral, side, up, down, special
        specialCdMax = 95;  // frames to wait before the special can be used again
        moveStyle = 1;  // 1 means it slithers when it walks instead of hopping
    }

    // name shown in the menu
    @Override public String name() { return "Hissteria"; }
    // short description on the select screen
    @Override public String blurb() { return "Poison snake with a rattling tail. Slow and heavy, but huge reach."; }
    // names of the 5 moves in order
    @Override public String[] moveNames() {
        return new String[]{"Venomous Snap", "Toxic Torrent", "Cobra Rise", "Poison Pool", "Rattle Shock"};
    }

    // long snake bite with a big box far in front
    @Override protected void neutral(List<Hitbox> b) {
        hit(melee(44, -34, 80, 50, 8, 7, 6.5, -4, ACID, b), NEUTRAL, 5);  // box 44 in front (long reach), 80x50, lasts 8 frames, 7 damage, starts on animation frame 5
    }
    // spits a venom glob that arcs through the air
    @Override protected void side(List<Hitbox> b) {
        shoot(SIDE, 8.5, -1, 0.25, 46, 6, 5.5, -3, false, ACID, b);  // glob goes up a little (-1) then falls fast (gravity 0.25), lives 46 frames, 6 damage
    }
    // cobra rise, a tall hit above that launches the enemy up
    @Override protected void up(List<Hitbox> b) {
        melee(6, -62, 46, 66, 10, 8, 0, -10.5, PURPLE, b).delay = 6;  // tall thin box above, 8 damage, launches straight up, waits 6 frames
    }
    // poison puddle, hits low on both sides
    @Override protected void down(List<Hitbox> b) {
        Hitbox hb = melee(0, -8, 104, 28, 12, 5, 4, -5, ACID, b);  // wide flat box low down, lasts 12 frames, only 5 damage
        hb.delay = 5;  // waits 5 frames before the hit starts
        hb.radial = true;  // radial means it pushes enemies away from the middle
    }
    // rattle shock, rings of poison go out
    @Override protected void special(List<Hitbox> b) {
        Specials.rings(this, b, at(SPECIAL, 6), ACID, PURPLE);  // rings start at animation frame 6, uses both colors
    }
}

// ===================== Abracat.java =====================
// Ghost cat wizard. Light and floaty, with tricky wand spells and a clone special.
class Abracat extends SpriteFighter {
    private static final Color MAGIC = new Color(236, 150, 255);  // pink purple magic color
    private static final Color SPARK = new Color(255, 230, 140);  // yellow color for the paw hit

    public Abracat(int player) {
        super(player, 3, MAGIC);  // sprite 3 and main color
        speed = 5.0;  // normal run speed
        jumpPower = 12.8;  // jumps kind of high
        weight = 0.8;  // very light, gets knocked far
        gravScale = 0.9;  // a bit less gravity so it floats
        lagOf[NEUTRAL] = 20; lagOf[SIDE] = 26; lagOf[UP] = 21; lagOf[DOWN] = 22; lagOf[SPECIAL] = 52;  // how many frames each move takes, in order neutral, side, up, down, special, special is slow
        specialCdMax = 100;  // frames to wait before the special can be used again, pretty long
    }

    // name shown in the menu
    @Override public String name() { return "Abracat"; }
    // short description on the select screen
    @Override public String blurb() { return "Ghost-sheet cat magician. Floaty, with tricky wand spells."; }
    // names of the 5 moves in order
    @Override public String[] moveNames() {
        return new String[]{"Phantom Paw", "Spectral Spark", "Star Burst", "Hex Ring", "Abraca-BOO!"};
    }

    // quick paw swipe in front
    @Override protected void neutral(List<Hitbox> b) {
        hit(melee(36, -30, 58, 46, 10, 5, 4.5, -3, SPARK, b), NEUTRAL, 4);  // box 36 in front, 58x46, lasts 10 frames, 5 damage, starts on animation frame 4
    }
    // shoots a slow but strong magic spark
    @Override protected void side(List<Hitbox> b) {
        shoot(SIDE, 7, 0, 0, 70, 7, 6, -4, false, MAGIC, b);  // slow orb (speed 7), no gravity, lives 70 frames so it goes far, 7 damage
    }
    // star burst above the head that launches up
    @Override protected void up(List<Hitbox> b) {
        melee(0, -48, 58, 58, 9, 6, 0, -9.5, MAGIC, b).delay = 4;  // square box above, 6 damage, knocks straight up, waits 4 frames
    }
    // hex ring around the cat, hits both sides
    @Override protected void down(List<Hitbox> b) {
        Hitbox hb = melee(0, -20, 92, 58, 10, 5, 4.5, -5, MAGIC, b);  // big box centered on the cat, 5 damage
        hb.delay = 5;  // waits 5 frames before the hit starts
        hb.radial = true;  // radial means it pushes enemies away from the middle
    }
    // Abraca-BOO, makes ghost clones
    @Override protected void special(List<Hitbox> b) {
        Specials.clones(this, b, at(SPECIAL, 4), MAGIC, false);  // clones show up at animation frame 4, false means ghost clones not fire
    }
}

// ===================== Spoink.java =====================
// Angel piglet on spring legs. Super bouncy, with a glowing pearl shot and a tornado bounce special.
class Spoink extends SpriteFighter {
    private static final Color PINK = new Color(255, 150, 205);  // pink color of the pig
    private static final Color PEARL = new Color(255, 190, 240);  // light pink for the pearl

    public Spoink(int player) {
        super(player, 4, PINK);  // sprite 4 and main color
        speed = 5.1;  // normal run speed
        jumpPower = 14.2;  // highest jump of everyone
        weight = 0.95;  // a little bit light
        lagOf[NEUTRAL] = 22; lagOf[SIDE] = 26; lagOf[UP] = 24; lagOf[DOWN] = 24; lagOf[SPECIAL] = 44;  // how many frames each move takes, in order neutral, side, up, down, special
        specialCdMax = 85;  // frames to wait before the special can be used again
        moveStyle = 3;  // 3 means it bounces when it walks
    }

    // name shown in the menu
    @Override public String name() { return "Spoink"; }
    // short description on the select screen
    @Override public String blurb() { return "Piglet on a spring. Bounces higher than anyone."; }
    // names of the 5 moves in order
    @Override public String[] moveNames() {
        return new String[]{"Spring Slam", "Snout Shot", "Spring Launch", "Pogo Drop", "Tornado Bounce"};
    }

    // spring slam, hits all around the pig
    @Override protected void neutral(List<Hitbox> b) {
        Hitbox hb = hit(melee(0, -30, 100, 90, 8, 6, 6, -4.5, PINK, b), NEUTRAL, 6);  // big 100x90 box on the pig, lasts 8 frames, 6 damage, starts on animation frame 6
        hb.radial = true;  // radial means it pushes enemies away from the middle
    }
    // shoots a pearl straight forward
    @Override protected void side(List<Hitbox> b) {
        shoot(SIDE, 10, 0, 0, 50, 6, 5.5, -3.5, false, PEARL, b);  // pearl speed 10 straight, no gravity, lives 50 frames, 6 damage
    }
    // springs up into the air and hits above
    @Override protected void up(List<Hitbox> b) {
        vy = -16;                                  // springs you up into the hit
        onGround = false;  // now it counts as in the air
        melee(0, -50, 60, 64, 10, 7, 0, -10, Color.WHITE, b).delay = 2;  // white box above, 7 damage, knocks straight up, waits only 2 frames
    }
    // pogo drop, stomps down onto the enemy
    @Override protected void down(List<Hitbox> b) {
        if (!onGround) vy = 17;                    // pogo stomp
        Hitbox hb = melee(0, 4, 90, 40, 12, 7, 4, -5, PINK, b);  // box low at the feet, 7 damage, lasts 12 frames
        hb.radial = true;  // radial means it pushes enemies away from the middle
    }
    // tornado bounce
    @Override protected void special(List<Hitbox> b) {
        Specials.tornado(this, b, at(SPECIAL, 6), PINK);  // tornado starts at animation frame 6
    }
}

// ===================== Vulpyre.java =====================
// Fire fox with three blazing tails. Very fast and light, with a flamethrower and fire clones.
class Vulpyre extends SpriteFighter {
    private static final Color FIRE = new Color(255, 140, 40);  // orange fire color
    private static final Color GOLD = new Color(255, 220, 90);  // gold color for embers

    public Vulpyre(int player) {
        super(player, 5, FIRE);  // sprite 5 and main color
        speed = 6.1;  // fastest runner
        jumpPower = 13.4;  // jumps high
        weight = 0.85;  // light, gets knocked back a lot
        lagOf[NEUTRAL] = 20; lagOf[SIDE] = 24; lagOf[UP] = 22; lagOf[DOWN] = 24; lagOf[SPECIAL] = 52;  // how many frames each move takes, in order neutral, side, up, down, special
        specialCdMax = 80;  // frames to wait before the special can be used again, short
    }

    // name shown in the menu
    @Override public String name() { return "Vulpyre"; }
    // short description on the select screen
    @Override public String blurb() { return "Three-tailed fire fox. Fast, light and fiery."; }
    // names of the 5 moves in order
    @Override public String[] moveNames() {
        return new String[]{"Flamethrower", "Triple Ember", "Flame Spin", "Ember Burst", "Supernova Clones"};
    }

    // breathes a flamethrower in front
    @Override protected void neutral(List<Hitbox> b) {
        Specials.flame(this, b, at(NEUTRAL, 4));  // flames start at animation frame 4 of the neutral
    }
    // shoots a fast golden ember
    @Override protected void side(List<Hitbox> b) {
        shoot(SIDE, 12, 0, 0, 40, 6, 5, -3, false, GOLD, b);  // ember speed 12 straight, no gravity, lives 40 frames, 6 damage
    }
    // flame spin above, launches the enemy up
    @Override protected void up(List<Hitbox> b) {
        melee(0, -44, 70, 66, 10, 7, 0, -9.5, GOLD, b).delay = 3;  // box above the fox, 7 damage, knocks straight up, waits 3 frames
    }
    // ember burst around the fox, hits both sides
    @Override protected void down(List<Hitbox> b) {
        Hitbox hb = melee(0, -8, 100, 34, 12, 6, 4.5, -4.5, FIRE, b);  // wide flat box around the body, 6 damage
        hb.delay = 6;  // waits 6 frames before the hit starts
        hb.radial = true;  // radial means it pushes enemies away from the middle
    }
    // supernova clones, makes fire clones
    @Override protected void special(List<Hitbox> b) {
        Specials.clones(this, b, at(SPECIAL, 3), FIRE, true);  // clones show up at animation frame 3, true means fire clones
    }
}

// ===================== Krillionaire.java =====================
// Pirate coconut crab. Slow and heavy, with huge claws and a shell piled with treasure.
class Krillionaire extends SpriteFighter {
    private static final Color CLAW = new Color(90, 190, 255);  // blue color of the claws
    private static final Color GOLD = new Color(255, 215, 80);  // gold color for treasure

    public Krillionaire(int player) {
        super(player, 6, GOLD);  // sprite 6 and main color
        speed = 4.5;  // slow runner
        jumpPower = 11.8;  // low jump
        weight = 1.3;  // heaviest, takes the least knockback
        lagOf[NEUTRAL] = 22; lagOf[SIDE] = 28; lagOf[UP] = 26; lagOf[DOWN] = 26; lagOf[SPECIAL] = 46;  // how many frames each move takes, in order neutral, side, up, down, special
        specialCdMax = 100;  // frames to wait before the special can be used again, long
        moveStyle = 2;  // 2 means it waddles side to side when it walks
    }

    // name shown in the menu
    @Override public String name() { return "Krillionaire"; }
    // short description on the select screen
    @Override public String blurb() { return "Treasure crab with a peg leg. Slow, heavy, huge claws."; }
    // names of the 5 moves in order
    @Override public String[] moveNames() {
        return new String[]{"Deep Cut", "Pearl Launcher", "Coin Shower", "Peg Stomp", "Blinded by Treasure"};
    }

    // big claw cut in front and a DEEP CUT shout
    @Override protected void neutral(List<Hitbox> b) {
        hit(melee(38, -26, 66, 56, 9, 7, 6.5, -4, CLAW, b), NEUTRAL, 2);  // claw box 38 in front, 66x56, lasts 9 frames, 7 damage, starts on animation frame 2
        Specials.shout(this, "DEEP CUT!", b, at(NEUTRAL, 2), new Color(150, 70, 230), new Color(255, 215, 80));  // shows the DEEP CUT text at the same frame, purple fill with a gold outline
    }
    // launches a spinning pearl forward
    @Override protected void side(List<Hitbox> b) {
        shoot(SIDE, 9, 0, 0, 50, 6, 5, -3, false, CLAW, b).spin = 0.35;  // pearl speed 9 straight, no gravity, lives 50 frames, 6 damage, spin makes it rotate
    }
    // coin shower, big hit above the crab
    @Override protected void up(List<Hitbox> b) {
        melee(0, -56, 70, 70, 10, 7, 0, -9.5, GOLD, b).delay = 5;  // big square box above, 7 damage, knocks straight up, waits 5 frames
    }
    // peg leg stomp, wide hit on both sides
    @Override protected void down(List<Hitbox> b) {
        Hitbox hb = melee(0, -6, 110, 32, 12, 7, 4.5, -4.5, GOLD, b);  // very wide flat box at the feet, 7 damage
        hb.delay = 6;  // waits 6 frames before the hit starts
        hb.radial = true;  // radial means it pushes enemies away from the middle
    }
    // blinded by treasure, a gold wave goes out
    @Override protected void special(List<Hitbox> b) {
        Specials.wave(this, b, at(SPECIAL, 6), GOLD, new Color(255, 236, 150), true, 13);  // gold wave starts at animation frame 6, two colors, true means gold version, 13 damage
    }
}

// ===================== Frostarch.java =====================
// Royal ice penguin. Long reach beak slide and a blizzard of ice shards, sturdy.
class Frostarch extends SpriteFighter {
    private static final Color ICE = new Color(120, 230, 255);  // icy blue color
    private static final Color FROST = new Color(210, 250, 255);  // almost white frost color

    public Frostarch(int player) {
        super(player, 7, ICE);  // sprite 7 and main color
        speed = 4.9;  // a bit slow
        jumpPower = 12.0;  // medium jump
        weight = 1.15;  // fairly heavy
        lagOf[NEUTRAL] = 22; lagOf[SIDE] = 28; lagOf[UP] = 22; lagOf[DOWN] = 26; lagOf[SPECIAL] = 46;  // how many frames each move takes, in order neutral, side, up, down, special
        specialCdMax = 95;  // frames to wait before the special can be used again
        moveStyle = 2;  // 2 means it waddles side to side when it walks
    }

    // name shown in the menu
    @Override public String name() { return "Frostarch"; }
    // short description on the select screen
    @Override public String blurb() { return "Emperor penguin with an ice crown. Long reach and sturdy."; }
    // names of the 5 moves in order
    @Override public String[] moveNames() {
        return new String[]{"Penguin Slide", "Snowball Effect", "Ice Spike", "Frost Slam", "Absolute Zero"};
    }

    // slides forward on its belly and hits with the beak
    @Override protected void neutral(List<Hitbox> b) {
        dashTimer = 10;  // slides for 10 frames while attacking
        dashSpeed = 7;  // speed of the slide
        hit(melee(30, -14, 76, 36, 12, 6, 6, -3, ICE, b), NEUTRAL, 2);  // low beak box 30 in front, 76x36, lasts 12 frames, 6 damage, starts on animation frame 2
    }
    // throws a spinning snowball that drops a little
    @Override protected void side(List<Hitbox> b) {
        shoot(SIDE, 9, -0.5, 0.2, 46, 7, 6.5, -4, false, FROST, b).spin = 0.3;  // snowball speed 9, goes up a tiny bit then falls (gravity 0.2), lives 46 frames, 7 damage, spins
    }
    // ice spike, tall hit above that launches up
    @Override protected void up(List<Hitbox> b) {
        melee(6, -58, 52, 70, 10, 7, 0.5, -10, ICE, b).delay = 5;  // tall box above, 7 damage, knocks almost straight up, waits 5 frames
    }
    // frost slam, wide hit on both sides
    @Override protected void down(List<Hitbox> b) {
        Hitbox hb = melee(0, -8, 104, 36, 12, 7, 4.5, -4, ICE, b);  // wide box around the feet, 7 damage
        hb.delay = 6;  // waits 6 frames before the hit starts
        hb.radial = true;  // radial means it pushes enemies away from the middle
    }
    // absolute zero, an icy wave goes out
    @Override protected void special(List<Hitbox> b) {
        Specials.wave(this, b, at(SPECIAL, 4), ICE, FROST, false, 13);  // wave starts at animation frame 4, two colors, false means ice version, 13 damage
    }
}

// ===================== Hitbox.java =====================
// any damaging area: a kick, a fireball, a gust of wind
class Hitbox {
    final Fighter owner; // who made this hitbox (so it cannot hit them)
    double cx, cy, vx, vy, grav, relX, relY; // center, speed, gravity, and offset from the owner
    int bw, bh; // box width and height
    int life; // frames left before it disappears
    final int maxLife; // starting life, used for fading
    final double damage, kx, ky; // damage and knockback in x and y
    boolean follow;   // sticks to the owner (melee moves)
    boolean pierce;   // keeps flying after it hits someone
    boolean radial;   // knockback pushes away from the owner instead of a fixed direction
    int delay;        // startup frames before the hitbox becomes active
    boolean hold;     // a projectile that waits at the owner's side until it launches (after the delay)
    boolean hidden;   // draw nothing (the monster's own animation shows the attack)
    BufferedImage[] frames;   // picture for a projectile (from a Clip); null = glowing orb
    int imgT; // counter to flip through the picture frames
    int age;                  // frames since it became active (drives the big effects' animation)
    double spin;              // radians per frame that a picture-projectile rotates (rolling snowballs, spinning pearls)
    double grow;              // pixels per frame that the box widens and heightens (expanding rings)
    boolean visualOnly;       // never hurts anyone (ghost copies, warnings)
    private boolean started; // true once the effect has launched
    // optional custom behavior and drawing for big special effects
    abstract static class Fx {
        void launch(Hitbox h) { } // runs once when the hitbox becomes active
        abstract void paint(Graphics2D g, Hitbox h); // each effect draws itself
    }
    Fx fx; // the custom effect, null if this is a normal hitbox
    boolean active() { return delay <= 0; } // active once the startup delay is over
    final Color color;
    final Set<Fighter> already = new HashSet<>(); // fighters this box already hit, so no double hits

    Hitbox(Fighter owner, double cx, double cy, int bw, int bh, int life,
           double damage, double kx, double ky, Color color) {
        this.owner = owner; // save all the starting values
        this.cx = cx;
        this.cy = cy;
        this.bw = bw;
        this.bh = bh;
        this.life = life;
        this.maxLife = life; // remember the full life
        this.damage = damage;
        this.kx = kx;
        this.ky = ky;
        this.color = color;
    }

    // run once every frame
    void update() {
        if (delay > 0) { // still in startup
            delay--; // count the delay down
            if (follow || hold) { cx = owner.getCx() + relX; cy = owner.getCy() + relY; } // stay next to the owner while waiting
            return; // nothing else until the delay is over
        }
        if (!started) { started = true; if (fx != null) fx.launch(this); } // first active frame, start the effect
        age++; // one more frame active
        bw = (int) (bw + grow); bh = (int) (bh + grow); // grow the box (for rings)
        if (follow) { // melee box stays on the owner
            cx = owner.getCx() + relX; // follow the owner sideways
            cy = owner.getCy() + relY; // follow the owner up and down
        } else { // projectile flies by itself
            cx += vx; // move sideways
            cy += vy; // move up or down
            vy += grav; // gravity pulls it down
        }
        life--; // one less frame to live
    }

    // the rectangle used to check if it touches someone
    Rectangle2D bounds() {
        return new Rectangle2D.Double(cx - bw / 2.0, cy - bh / 2.0, bw, bh); // cx and cy are the center so shift to the corner
    }

    void draw(Graphics2D g) {
        if (!active()) return; // do not draw during startup
        if (fx != null) { fx.paint(g, this); return; } // custom effects draw themselves
        if (hidden && follow) return; // the monster animation already shows it
        double lf = (double) life / maxLife; // how much life is left (1 to 0)
        int a = (int) (70 + 150 * lf); // fades out as life runs down
        double x = cx - bw / 2.0, y = cy - bh / 2.0; // top left corner of the box
        if (follow) {
            // melee: a bright slash arc in front of the monster
            g.setColor(Art.alpha(color, a / 3)); // faint fill color
            g.fillOval((int) x, (int) y, bw, bh); // faint oval behind the slash
            g.setStroke(new BasicStroke(5f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND)); // thick rounded line
            g.setColor(Art.alpha(Art.light(color, 0.45), a + 30)); // brighter color for the slash line
            if (radial) {
                g.drawOval((int) x, (int) y, bw, bh); // full circle for attacks that hit all around
            } else {
                int start = relX >= 0 ? -70 : 110; // pick the arc start for facing right or left
                g.drawArc((int) x, (int) y, bw, bh, start, 140); // draw the slash arc
            }
        } else if (frames != null) {
            // projectile with a picture from the monster's animation, flying the way it was shot
            Art.glow(g, cx, cy, Math.max(bw, bh) * 0.7, color); // glow behind the picture
            BufferedImage im = frames[(imgT++ / 3) % frames.length]; // change picture every 3 frames
            java.awt.geom.AffineTransform old = g.getTransform(); // save the transform to restore later
            g.translate(cx, cy); // move the origin to the projectile
            if (vx < 0) g.scale(-1, 1); // flip the picture if it flies left
            if (spin != 0) g.rotate(imgT * spin * (vx < 0 ? -1 : 1)); // spin it, other way when flying left
            g.drawImage(im, -im.getWidth() / 2, -im.getHeight() / 2, null); // draw the picture centered
            g.setTransform(old); // put the transform back
        } else {
            // projectile: glowing orb
            Art.glow(g, cx, cy, Math.max(bw, bh) * 0.8, color); // outer glow
            g.setColor(Art.alpha(Art.light(color, 0.3), a + 20)); // lighter color for the orb
            g.fillOval((int) x, (int) y, bw, bh); // the orb
            g.setColor(Art.alpha(Color.WHITE, a)); // white for the shiny middle
            g.fillOval((int) (cx - bw / 4.0), (int) (cy - bh / 4.0), bw / 2, bh / 2); // small white dot in the center
        }
    }
}

// ===================== Particle.java =====================
// a tiny spark used for hit effects and knockouts
final class Particle {
    double x, y, vx, vy, size; // position, speed and how big it is
    int life; // frames left before it disappears
    final int maxLife; // the starting life, used to fade it out
    final Color color;

    Particle(double x, double y, double vx, double vy, double size, int life, Color color) {
        this.x = x; // save all the starting values
        this.y = y;
        this.vx = vx;
        this.vy = vy;
        this.size = size;
        this.life = life;
        this.maxLife = life; // remember the full life
        this.color = color;
    }

    // shoot out n sparks in random directions from one spot
    static void burst(List<Particle> out, double x, double y, Color c, int n, double speed) {
        for (int i = 0; i < n; i++) { // one spark each loop
            double ang = Math.random() * Math.PI * 2; // random direction in a circle
            double sp = speed * (0.3 + Math.random() * 0.7); // random speed so it looks messy
            // turn the angle into x and y speed, random size and life
            out.add(new Particle(x, y, Math.cos(ang) * sp, Math.sin(ang) * sp,
                    3 + Math.random() * 4, 20 + (int) (Math.random() * 20), c));
        }
    }

    // move the spark one frame, returns false when it is finished
    boolean update() {
        x += vx; // move sideways
        y += vy; // move up or down
        vy += 0.2; // gravity pulls it down
        vx *= 0.96; // slow down a little (air drag)
        return --life > 0; // lose one life, false if it ran out
    }

    // draw the spark, it gets smaller and fainter as it ages
    void draw(Graphics2D g) {
        double f = (double) life / maxLife; // how much life is left (1 to 0)
        g.setColor(Art.alpha(color, (int) (255 * f))); // fade out as life drops
        double s = size * f + 1; // shrink as life drops
        g.fill(new Ellipse2D.Double(x - s, y - s, s * 2, s * 2)); // draw the little circle
    }
}

// ===================== Controls.java =====================
// all the key bindings are in here so changing a key is a one line edit
final class Controls {
    private Controls() { } // private so nobody makes a Controls object

    // indexes into the key arrays below
    public static final int LEFT = 0, RIGHT = 1, UP = 2, DOWN = 3, ATTACK = 4, SHIELD = 5, SPECIAL = 6, TAUNT = 7;

    // one row of keys for each player
    public static final int[][] KEYS = {
        // Player 1: WASD + F (attack) + G (shield) + H (special) + T (taunt)
        {KeyEvent.VK_A, KeyEvent.VK_D, KeyEvent.VK_W, KeyEvent.VK_S, KeyEvent.VK_F, KeyEvent.VK_G, KeyEvent.VK_H, KeyEvent.VK_T},
        // Player 2: arrow keys + , (attack) + . (shield) + / (special) + ; (taunt)
        {KeyEvent.VK_LEFT, KeyEvent.VK_RIGHT, KeyEvent.VK_UP, KeyEvent.VK_DOWN, KeyEvent.VK_COMMA, KeyEvent.VK_PERIOD, KeyEvent.VK_SLASH, KeyEvent.VK_SEMICOLON}
    };

    // the key names to show on screen, same order as KEYS
    public static final String[][] LABELS = {
        {"A", "D", "W", "S", "F", "G", "H", "T"},
        {"Left", "Right", "Up", "Down", ",", ".", "/", ";"}
    };

    // menus accept either player's keys (plus Enter / Escape)
    public static final int[] MENU_UP = {KeyEvent.VK_UP, KeyEvent.VK_W}; // move up in a menu
    public static final int[] MENU_DOWN = {KeyEvent.VK_DOWN, KeyEvent.VK_S}; // move down in a menu
    public static final int[] MENU_SELECT = {KeyEvent.VK_ENTER, KeyEvent.VK_F, KeyEvent.VK_COMMA}; // pick an option
    public static final int[] MENU_BACK = {KeyEvent.VK_ESCAPE, KeyEvent.VK_G, KeyEvent.VK_PERIOD}; // go back

    public static final int PAUSE = KeyEvent.VK_SPACE; // space pauses the game
}

// ===================== Art.java =====================
// small drawing helpers (colors, ovals, glows), kept light so it runs smoothly in a browser
final class Art {
    private Art() { } // private so nobody makes an Art object

    // blend color a into color b, t is how far (0 = all a, 1 = all b)
    static Color mix(Color a, Color b, double t) {
        t = Math.max(0, Math.min(1, t)); // keep t between 0 and 1
        // blend red, green and blue one at a time
        return new Color((int) (a.getRed() + (b.getRed() - a.getRed()) * t),
                         (int) (a.getGreen() + (b.getGreen() - a.getGreen()) * t),
                         (int) (a.getBlue() + (b.getBlue() - a.getBlue()) * t));
    }
    static Color light(Color c, double t) { return mix(c, Color.WHITE, t); } // make a color lighter
    static Color dark(Color c, double t) { return mix(c, Color.BLACK, t); } // make a color darker
    // same color but with see-through amount a (0 to 255)
    static Color alpha(Color c, int a) {
        return new Color(c.getRed(), c.getGreen(), c.getBlue(), Math.max(0, Math.min(255, a))); // clamp a so it stays valid
    }

    // make an oval from its center and its two radii
    static Ellipse2D oval(double cx, double cy, double rx, double ry) {
        return new Ellipse2D.Double(cx - rx, cy - ry, rx * 2, ry * 2); // the shape wants the top left corner and full size
    }

    // soft glow made of a few stacked see-through circles (cheaper than a gradient)
    static void glow(Graphics2D g, double cx, double cy, double r, Color c) {
        for (int i = 4; i >= 1; i--) { // biggest circle first, smaller ones on top
            g.setPaint(alpha(c, 22 + (4 - i) * 14)); // smaller circles are less see-through
            double rr = r * i / 4.0; // radius for this layer
            g.fill(oval(cx, cy, rr, rr)); // draw this layer
        }
    }
}

// ===================== Sprites.java =====================
/**
 * GENERATED by tools/make_sprites.py from sprites/monsters.json - do not edit by hand.
 * All pixel art and animation frames are stored as compressed text (see Inflate.java), so the game needs no image files.
 * Roster order: dracohm, fawna, hissteria, abracat, spoink, vulpyre, krillionaire, frostarch
 */
final class Sprites {
    static final int COUNT = 8;
    private static final String ABC = "ABCDEFGHIJKLMNOPQRSTUVWXYZabcdefghijklmnopqrstuvwxyz0123456789+/";

    /** One monster's data: palette, compressed picture bytes, and the animation clips. */
    private static final class Mon {
        final String id, pal;
        final int rawSize;
        final String[] blob;
        final Clip[] clips;
        BufferedImage eastImg, frontImg;
        boolean ready;
        Mon(String id, String pal, int rawSize, String[] blob, Clip[] clips) {
            this.id = id; this.pal = pal; this.rawSize = rawSize; this.blob = blob; this.clips = clips;
        }
    }

    private static final Mon[] MON = {
        mon("dracohm", "185f6d03f5fc101538fbfedc010205196b730b0f28195969161b45080b1a04fbfa010209fcfdf5153f5c081e4f18689a010715184c6401050613335101010e131d3d7c9baf1a3e471ba69e010a0e11294c05424d07080d1b535e52fde91b7c800a2c5d209091000000042767f3fedc09ebfd01111812214901050d0c2d340105032acfdb0d77de15181a14bbe7119ede108bd6016cd21574c3031f2503f1f201060903e8ee05060676a2bc01f3eabbdb95355b367c95a370a9c50194bc6cfee51e554e25272a3d41415be2e907526df8feee4a46110b67850a4586024b727d7f7e151601030b62ecffd4282c152aacb75fdca0031860010658171c300312256bb7ce00d1f5032c80e5db50125fac02e2f801e0ed28c8bb59d1e601abd103ace60104485f602010a4b0014666b0f487f3f85903caea0498ed011674d8d99d1fe6d526e8e60164c7c0f5632aedf40565816f7eba064e5805399e03587705d9eb0376a70d607e8def9e04578f0361980d91a31db7c7e8ea4c00d2fa09579e", 153604,
            new String[]{
                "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",
                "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"
            },
            new Clip[]{
            new Clip("neutral", 64, 9, 32.0, 51.0, -1, 0.0, 0.0, 0, 0, 0, 5),
            new Clip("shield", 64, 9, 32.0, 51.0, -1, 0.0, 0.0, 0, 0, 0, 2),
            new Clip("side", 64, 9, 32.0, 51.0, 4, 58.5, 29.0, 11, 28, 5, 3),
            new Clip("special", 64, 9, 32.0, 51.0, -1, 0.0, 0.0, 0, 0, 0, 7)
            }),
        mon("fawna", "050201000000a55829a25628090201783a1f02050277371b0605021e41243b662d93917b040304502b1b5c4f44e3dcc3466f35050505588238885c3e4a28192147279d5429a2592dc0723faf724a56fe05294d2b7b523909050221462b8e4d29cf8551ca7b46608a3b6c351e71371e0d050238602f37592efbfaf9a9643851793a793e2309050423432a6f4832592e1b431c0d1f0b06c47e4d5e7c4362331f553220203d27844727537d365f3a270409052d1108224b269a6746391c110305041b2e1b24492ed38f5c0609027e6f65130602638646875536affe046d3a24af824a3de4165f863fa0ff02a5f15a877e707bfb0f2b180f98552d0d06050d170b9d59310f1d108efd0150f00b9ef84a3fee148c3d18b3813d2b492f506844f5dfc93dda1d0d02018c86760e200e030a02a4ea6096fc3a9c7a506f645a433730f3efe254e010161c23c1632c0f200e685a4e36782f42cd239142140e270b1018123d3a3736322f771e0b42403d32302e1222115af4215a5d3c66e920e0fdc4", 172464,
            new String[]{
                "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",
                "KVa7j5K4aNnDt8Jw1+Mq2+7XhKEENXVcAZgBNyzf+6lixh5BZnFR1NGtm3f/xDyeq1j+ycROZDCtC67wMPTrzPZ44kKhUFjNFAqZ0NFRaLFgiPWF7VFjrXBUzQRDrd9+jSWs1Kx9bHW12sxQjXf47dNFjyLuRQ/q1YxeCAZRA6ObglUvYwF/emrwAAwDo2K4yB8o+U37qQcR9qc6Dp1NJb3SRrHIc/aEgqurXrIpcR8QhgLl4+l0hFZoHxQymdbxsee81gCRGoYk5VEEl900TzRzujuT3ShStgFn6U4c6y01TNMwZh8UVn7sdBMyggdRlNZZOpLt1KIYMRZJG8asoku/MYUBBCWEx4gsQhjqlc+WsbJ6FlvZnhq5aNe6ts3sOHAO49as5/mGsdUSmKgmGu1MzlOD+aj/2BHLldrjx52RuLWMrhcpUCuKQVaJx9Ny3bCo4WTvscvxazXrebBXPl0udzrTanK5Lhaecg0GGkH+HyXu4YmcO53u1ENiD96wDGlga+mUuAcTOdci6WgZpl32hkI7HA2cUwR1jvRBYa9yedaFowvD6aQdHhSiZDchOsIRnPN52YtPPyX1EuX+IaYU1IxIPh+J5D2lpCYNLrKk6YfVtYyNAt2I/CXQKVGWOgHiQfivw8LiBxAxTuSzWpt6Pye1c/JpemEJtFbbW2JsgNYwDyKHTMxD7UuHB418BopFp2C6dEcy1zWM2B40dS8aAsMgAxnKwtO2vWk0C463B4bvEzEvGgG2xysjQB+QMeefIB98jzm+8UrETUYwsNbwfvWfGiY8tQ+eKsDxBw1Zc/pcx31cevvtsbm/3q7f9AeNUSEhQGcVG3srMewxPOha83mQ3/7/tv8D"
            },
            new Clip[]{
            new Clip("neutral", 68, 9, 33.5, 56.0, -1, 0.0, 0.0, 0, 0, 0, 5),
            new Clip("shield", 68, 9, 33.5, 56.0, -1, 0.0, 0.0, 0, 0, 0, 6),
            new Clip("side", 68, 9, 33.5, 56.0, 4, 43.5, 21.0, 29, 16, 3, 7),
            new Clip("special", 68, 9, 33.5, 56.0, -1, 0.0, 0.0, 0, 0, 0, 7)
            }),
        mon("hissteria", "300a4b530680020105040107fbfdf1360c538233a1782f9605010a4e09776e268d0000007b489a2907417f359db364d16f2e8d4e146d6628823c0c597a3796601d7f431160582075561576893ea76e3f8c491567090113b05dcf9547b303000906010d490a6fa95bc74e226b8b50a909020e87fe38040505b069ce0605099e50bc9c5dba5e30797bf427a7fe313929fd99f239ac31d03c14565efd0a3f38fdfbfee6f5fd1f220932fcfeceea25fe56dd28d809fe2c0dec02060308040df42dfd9505fe66f41ae0f124a9fb4ab004fc92f827cb04fdfbfe3cb81cf67a21a159009cfbffb7e409ffc82cfdfceff9190baee7fe30be03fc8dfe234a4bfd584cff09005ce02afef866fdf9fec377fd11231ad76d05b12402b4fcb9fcb82de2f083ff2111e209016808004ffce3fbf3f4f862f11f3928f1fa6ffd2f1ae5545c919439be0f0380fbc6fcb4fe37fa8afe7418956501a30b01738c29adfbd8fcfc96fe7e03c3fbfea7d1fe254a2c5e66128f9e0ee0f9ff8e40d516fb7afdfb56ff", 171312,
            new String[]{
                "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",
                "BomIv/vupxs3fjr+6dV3YN9/L0nf/ySlwlI3bnz3009//ukYTr9xY+34p++/b7X+/MdjcidNOO+nn/5yfAyekI+//PWvf/yPP9648e83iOPxpO++e/Xqj3/5/rvvPr/x03ff/dtfQ1iM/PUGMonYxU8vbvwB2cf1NWjIjc//Cj6++/7Gd6Q8CDb863/4w3i5fuP/Hrfg8z8v//FzhhywffbZyMONz5n/+vzzcvnzG1B/PcV9Tdrw//3XjRt//Pxf/ir99Y+tFiiDwv/4D3KSgV3c+PzzP8JtaO6ANf/4OXSlxPzHvzcJWQ6+jj9/B634lz8nH8yU0Q35NwYuh8jJOnIBQ+Kv//e776SJvuXPfwYvf/7zn0lkdevIBxrZf/3uL3+cfOYatKHJPCEDdevr6EpufHfjv8DPv0x9KPx4nTBpF7oS6V+++7cb//7dX/7yl8+lGSefkXcoje7Djb/e+P77v/xlKlE9aglpM2CQ/duNPyIn/4Ke+GbalsQ+wMnn//b/t3f+v2kr2QIHfwEC00RpneSSiiaFjWIKKSaVq1utyFUkVF1D5eeVgFAZwjchBHIVvvTSXtzX/df3nLH5lgTb2X1vd3/gtPeGBvzxmTNnzoxnDjMAub39AvWx2D7bjWEHKJvhIy1ZK8vttgz/Li8aGu84oSNqpS9IOZ/fijNaEljFSHZLmHFg1amLIqKu3ybJ1YLh40SNOqcGi/wQxnjRZjhBuNd6Limfr9yJaLpeLvcMAwtUkll3Bl6TTGZWtSWikZPKUCBwXEjeJB4YPk4rAeMc7XtltQuWM3rlnEw1AYgHBmnLyBDBuSB0WGlWZNyHiDwGm5R6XhjsWIcPZ0rJXA6ijyRRxyDtMrzUsXZEL3qMNbxVr48BTNZ0SaNdmyEnwSTo6e4IH9smJRpEwZSSkTMgEBosGFZugcvyfNqDGmBLPYcMrmJYkusb4zZryHoJzErt6tpeSFtPolV5YjMMzWi3RaOFVYOZdVBnroyx3v/ao8lEhFQqxng8NmA9SsuV+5ZBzt2bLdSL3KelgepkrTFDS2pBvch9ijj30DeNDbkv97A03S4OGqBzgzoqU9WAkPXSTxJD0jU5SzWhFElP6l91CshkvPXWxBijO+FFPPQDMIBJAgSs0emXILx6Yeg50jZ08Isx9RLQIpcryxBFwN9zPYno7ogW+DhpdzKdVp/2ELxOxxsQzTBEy1wrl3OlwGcAAtI2/hfKTw0JXo4jl35fFvHdZMtVkx7c6fzcICTTNtCK8JcKOgwici13BjTXzPm51mq1WLKQK5wb4voeCmIZNZlstYwvtFBLAWTLB+XwxkCTtHz67S29VrIZ9Fr4+aTBLdVj+Xr7uLCVrWxlK1tZPFPNJftPXZ7NZu7JUwEZa+iwJvnM03RYLhEuOm5Y68tnn2CF90vAPZhnQ9iLnSsAe9WS/+xxwiDP20+W9Lq0fX26y9NkA+KpIPPnSniK4wcDHE1Rxq+7794NrDL96lULQKQHFPMnVWQAK21/HQxQryvnaYPMsiD46e4AhAx4CoM5JfiZHFhPmK4luepaY8KL5JcvyXdX/A+RPs7RX54NuqKbGj76PS3UYzD42h18SV6QTponHByMAl8Wo9WcdVHjA32+REsOvgwG3S51i4sBj7NBndeY70RI3oXhs/WgRjg7sx4UyC5ahCOvgeLyLIUOajPAooOz7nKO0vJ2znJ7h6aTnZuD2gM1Gay6FKT3weNIVxSdFFkUxcclwbHQL+7tLY56iB8cGWhz0XbSATAgi+3hZGkePvYj48ig+R/cBToDdfTkA6/MOFiVFoW8txQZUKtSTPfqYXtwZvBWXZALaKpdRMAE8HrcyGQcGHnKGNgugZp0/xxYTr9GcWV05yGC/HmbTFtGgejDr0zfujFeLxg+cvWOn8eQte/xuDDIWsOGdkJb+2AdknG26RX/VVybhxigt/HrEBfGwPogPsRdEWutYPwVwwBPwynxygB3tqKfVRlk3LU0oQwMHS7+gaHvvRWzznAeiliucsZ3reLQgroxbgko3bXqFELQmM4HXXSXirhM+CGDWAUf3EIYhD98B7KMruAVP8ASvXdnwMXpNDLEgS3dLs0PwpIgxAPjA4bRLibjkMFCMD9ogOEVNSQu7ZYaJJ3kk7QWCYF+jXYvhPyZpIz3lIHRbvNoJEMHHelk18rjswcNaWx74GiDMoCIrYZDQLV66bPkSmc/SFq9k+XwxGr5GZeeMn1mxx5aQUl8nQYNLjDT+crFGnNF0LvoTdNJq8enfy6wtykTGvo/ODLyeatPgL6aL+MsstXkIMYnaTz7TIcFjkOqD+8p413nDFUfDObt9Z0VzqxRze/OI81Pn6gihHoHjYGDeRBKl8Ura3iYdR3Z5X+8x2/pk4WTXUBjSSN3PsJ0RXz6kccENisfeVW62OLyeS9DXUzl/R2rFfLZUDAvGXKGINnJ99lzftDnT79TTSBD8ds3SBNCxLdPloqfnjBOpoZFD/tsUT/Yo4L8kwbb+bzFWZGnj/rpc0d27eFh+yi2la1sZSv/GYG0j+y/CnBYQ3Pvss+dAfms49vzxI97n4Fjxjk8btx+mvh47gq59wG4XJJgkRCeURdLc26Q9bcJgaVfyKYp4xIwrAez1pySC2TtTRESUUplXbYIlsjiQ2UdEBzqoGn0SsCM2wCERW6fC2T1LdIry3VYTO5VZINq0unEYpBvRJwZq2+BKeqQVwRXdjgN1rbKUq79/XusL2GigM+RsUBg/ock5TpwvfbakLSYLJ2//fixo8kiTYrYBFn5PQdLwahEP6fltE7bkH6D/Im/vn3bwnqOXW1krP6ek0tSXWoZGi7xiyysDHMwqfS2AnbRtDJZu99mBlzdgXJo1qNlpaLprdbbNhp3LF9tLMw6A2uiLs0zaiBVCvR5e8phTeNXxrwwxpKc6+RsNdZy26xcko2MlYYiSe1cB25aJz7XCnjwW+sariIZUkeq1+ublrAdGFe6/eU/qFrAgCL1x/OjNjNEXbb320FF4C9kxEiPrsg7MFry/Dtn7d4Y61GW67r+yDyyE0Oaf7OEVBDSafdpQh5hPTO4JcPHdowWNNyKDG2+jBmO3suy/IYLx1aoX0IOGMbDEvHI6MixtRSKMVhEqlR6ZQyIxBvDWP8kJIFgeaR2qYeBmXhhsO0crUmrQ7B20Gm3pJzc6VlG8cIACxC4vo/JCW17/6BOCxsgpKPJkuiJYWgQuiS5XpeMvq5b+UExDM1t6CPKXhik0+Zycqml93pGP9ce6xWsUraSA8MiY1k3DnpghCiB6hXwzna9reuVCiTDVnKa1Aaj5iQPDCJqeqlXkl53OhUqulbpdCij14F0krIHhliBXDxwhR5nMyptiwGJKJ21inFiGPVSvVzC3pW1dcFXmgbhBBpOzpVxjnr09LpewrzCHmftDKNLdZl2dPV+P0ce61bvMyo9va9B1ABMqdeD7q0O9SpLUN8YGiUPDJ/Y1sbjviZDs5doG5EwZ0sDBiJaxOfKOPdx7Uq/r/UwS0jScn0YwEDKlibXex1ISdN0FzUsiCZCz6iPJcNo6djhQmJfCZRARL2uc5obA9/RAAJi9Cs96OT6Y4imdNyAiXHya62uac4Ii2FgrhbUanuMHXYbjKnRbrb/OgZdRV3SnMcwWQoBMaBrbFNBL4MqhQxaTkMEVcRtMEUZ8HENB5QgBP8Hr/F3dc3nNpSib2cRIdMb0svqmi2+er1keBlcYmkMzaeVSvTqui30/vDTC8Ia7MOA3LqzJfa1mwbSHobKHju4TRT48dbTBS5jxPPzc0/ab2UrW9nKf6Fk76XVYKzOektnyebpTH8W5f4sPfz2u6ebzxNzvvGPiM/3zZXhtLoyp/jyLvk0jndYQBzulF1+dnlM2U4MTzrjlhTbZptmne4RIGdEvWk21D/ubhV2lZ/PO9qCXyBYTlXVZrPRbKooeEb6PSUfYaxrIVJCrXqn2tJoMKz1CZeSLBAcEorFqgJX/6GqUwZObvtDtdZvnSfxlgVp3KlT80ZRGGWEmih4WuntTYNzhORX9WRvbmrNpqLACa2nNVClqYyEl+EinJwiztesNlXsXA04nqhZVQFRazRG4WJDUG8U2Fphtzi9sffodmLMTydqmqrKMA211qiFRyN1R0HGd2Z6MzJjxGmfmIU1TkH5WkOBi1X4qllxNGrAsWLAAMPA/pDEaQ50UWs76nSqhlV1VAMb/sYWizWoGWCYN2Bc1StDqSoMXMjZ24Jwo5EJjNguGMnyksdaHr9aZztFpWqG1VqNW5kG/S2TYUnWaS+kNcapYk4VKIs65dYSRFy23FnzG26kFsEe02lNecrGY7x1RtziSCxwLKhaKM4puzlmPsIg5uJ8dkEpqlCaEW2xT2M05p/nwkpNNRm1Wq3VzMd2ft/MUJdf/mMAosTjDWi+TfXBbuf8plhGRsryNCOuODWnqhquNqnco/C+zMbTxcyl2pyItatCDKn+NM3m+rlP/MboztZuVk8G45jRqHoDoQPiYdM0WU8MMjLVnbW9bxhoOFCgZgMxnCc9iubNDg3oO/Y2/CzHFMEscUQ0f4qeGDUlxnGn5k9wsZrVqYjAuFGZatNsmJw3xnQHLr8xFbWmKAqdVUJXgdZ6c3d358LIW4zijtL8iTYoKkpxBO0cz5tnlCoqcnenissosZER24GODRQpmqZZhD9mkYHzxdDdGPA1s8HejzQPuxfCmtOm2lRjRVtME87ABj2g3TDgI00XBipCIOiad3eKslNcSDh+WqxViyoDFVP1xlCqtSb0a9DXMwxlwEljRer0jWp14WaP91LfkMEyZnU6NZt30D0p9HTUnZ2aOq1iNInXTFNlndSwjEqYYtWEaI597U+I4XdoXewpixjPQVYY+U19JVdUgDCqjhTThD5aUc1iddqcqhbC5Fb6oYxvs4MoUAnQOd3cYNNvqtVpdapOG2ET46KlBm755Ns47Kpe74AhTVBmpGBbU4CDplHiZgPi2Y65MhTawLjmr6938Dz3IhjgxqwpaBgkxE0cwsRM2NV53qM+XrkZn3LLX5tYG6DMCNuLAiVTpkU0hRmL4cbQfzetwdaGmkHl+P+he4wDZwQC3gFKYcWAv1g7mJumgxqYrod4097ufGd+eq4l1i8XQ76NA0N4Fz9yfV29fihnUI7rBWLzCBXexm3g0+bPn/Q6ZQ6gBr+mpvhMtdg8nqb+jh80TftCeq39Kr0Y4jiu4eaxnDzvOIzFtB+Xpxe8B++AyXvLdHqYpJSf10PG8/cC1p7BMOFrYcRtttJWtrKVpwrvGiC95sw8AeP7/6f8H8TDjOOET2bVgps/Bl8gd3uyXK8B9vRNDA46Wzuv3uEO/AMCLABNJq8mk0QiOVl7Mv7Ou/jB8iCXYDD4KlFIJIJ7e3vBeX6Qz2U+Z/U9EQiJRPjkFfzcO9gLBicgos9xkHsPwU0m6XRcOA6FQsFk6CAeOE4kXi0hvAcPImCH8PAkEtkNHSWAU/Dv7vpPLicTu0AffriqQSaTcCo1HO7u7nKzSCiUGEZ//dvfdsOzyeXlhHiaN+AKhcRxYTj0/xLaD8fjod3JXuQC5jKPZhNGcGSszBLOErNJKBDY3z/aD7Pxo8mbUMj3MfvxxavJbLdBPE1fcJOTghCKHB3thziWxOLxEzxRL3sexropeGOcThim4N8/OHpOR/lcPB4MDg+zGZwzdD7obFWP4cnQHw8dkLnDhsPDQjY7mYQ40eeNcRofToaBUFxgV04fgnliUcz6nL1shVGYhYf+g4ODKHtvrtmNsTpZMIlP/AfR6PMQuz6T553h44aFSTCwd/DseXQ5CZPZPAm1ejzc4qV/Ei8M/XvPD54d7D1lszA2ckKWJ3oXZsOo/zidfv78kPVOYXdnl8v5oHghPhn6/XupRCo18X5CIhsZLhsDJ4Sj0YOQ/yRBxfNpjdyskFrZlko42N/fE4STk0QkkkiJTjN7K3M38eHlStk54ejo+KQABUokX4UixBPD96bATLjVrE//bFYIhfypvRCUx5tpOWGGDGxZ8/kgIV5ggv4gNYqnrcNYgSlA2xzuRSKRsGVGMTCLBkGTk8NIxFPtEEHgZvv7weEsIkSGQ+oYrJ/WMtaPJwYb4ArHqegRmCASEYRDASMwJ4SOC5SREj2dvxmKpCCMC9HoYWAmHB4GBJacCpF4JLCXSBzue7EqeR5NnKSCnB8kABKN+v27rBA5Gob8oSF4mnurZf3x4CyVihQoxBZgCCcQTlKJxDHxxjiOQsdSgGNNbQR3ygozJhTxH0PVOOvBW4xokInPUmno4Ib0aFTuNBpiToYF6PCe//JLyAOD+IXQbCJAtaRAsHub+Q9nwWBBiEQCz14ehFgPAZkVhoIwPDoRItHDdDoxLMyEVPQkHoKiPHv58oU3/xACs8N45EgI7R2HD+PBxAwQ4VA44j989vJ51Ev7ZxguEADPAveaxYOh0GF8Fk6B2wPi4C9/+YVjPCBOAOIP+P1QIlAfUHuh48iLyC50eS9f7r0Jg7jFdJi4CYcxoy8gBAQB7x+IvHhxKLw8ONh/wXEwAghfMnbnzm9eJAzDB+NxGAcCBfwUHSQCOrwEAgrcxR4fbGYwhRkywvEwNxfMIXvDoYZhZjlachjUMZeXcD3+R/WhPEtAQ1oOn+O8FP09Tmb5ZpeXeNtwxL6eXhtmVhG8a79PjTt/HWYejF953ts6jtMImPe6GPTg6cnT1mGwEXbW6aEj6y1PiN/0LJbFHS//2WcefEagy/T/xofKrfy3yD8A"
            },
            new Clip[]{
            new Clip("neutral", 68, 9, 33.0, 56.0, -1, 0.0, 0.0, 0, 0, 0, 4),
            new Clip("shield", 68, 9, 33.0, 56.0, -1, 0.0, 0.0, 0, 0, 0, 6),
            new Clip("side", 68, 9, 33.0, 56.0, 5, 55.0, 38.0, 2, 30, 4, 5),
            new Clip("special", 68, 9, 33.0, 56.0, -1, 0.0, 0.0, 0, 0, 0, 7)
            }),
        mon("abracat", "e4ebfc000000aab3c5e5ecfd292734a5afc20202057d8a9e1d1b2905050723202e291e59584b93030505171523fafdfeadb7c845271557454b3d4454623c24fafefcde30ff0602029502fe6a8ad6d53bfd7a4e313438468360f421174c8d0efdc5cee1fdfcfd8b67f6de91ff9ba3b4db98fc4d56688c62fceecc748192bdd392fd8494af8451f9e0a0fe8564def9e68cc886fcfdfcfe55301d7787b29d72fb26195d1f0c6b6f83ba94a0b9806bbe68432d7188c8a578f98195da99a1b39a6afd353945d0d8eadae0f1fcf2ff09051d648ce58514eed6deee839fdd969dae1c143fcc9dfbd71efe711bfcbac2d37e827a15054d7b8aa8dbccfe7020de33256b53321c9072fa361c104d3f8b351c0f8611fe50547b8aa3d9a56ff8ce24fba29fab8254e68367d2686e7fb208ffc513ff0c012a76809ee6cdfef4d980865feae8bb577c869972798b0f043c6143d48588dbba90fdc940ee636b7fc397ff8836ff7d7d902e0b825009cb868ea07f57380e04304638818890a37c84963d24b0", 111402,
            new String[]{
                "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"
            },
            new Clip[]{
            new Clip("neutral", 56, 9, 26.0, 48.0, -1, 0.0, 0.0, 0, 0, 0, 6),
            new Clip("shield", 56, 9, 26.0, 48.0, -1, 0.0, 0.0, 0, 0, 0, 4),
            new Clip("side", 56, 8, 26.0, 48.0, 5, 47.5, 36.5, 5, 17, 2, 5),
            new Clip("special", 56, 8, 25.0, 48.0, -1, 0.0, 0.0, 0, 0, 0, 4)
            }),
        mon("spoink", "ef99a5060505c24e66fbfdfad15f74de4996615e7bffeeec554f6eeb909d0b090a5c213933202f602e45fadedd1c0e12d0ddecf4cacde98492f689b372718df4a7af72283c9f9fba9391abf53f9fe17282e6686bc6c3d67b2a3fdb4b8dfa709cf8babf86839eb9b7ceba3f5cfdc6f48e374badacc11e172efca9c8f981b4fa799efdbff3a5475f3f1723ffa3c2ffbfe1f9caee483e54d9516b4a1b2fe486aeecd4ddede5eed0456ef897b9cf7386a03a53361420adcfdcda5166403549838383807e83491b2e7e808a2f111cfcaacca43750e778aa34204440172450192cea5aa2fbaecdfb99ba382e36ffc9df4a122add5a86fd8cb4482032907f83f368a8ea649ecd3e5cfe82aaad334ca62f52a07d8de2aac0f07ba7e05a8a88264ecd8aa2d44b82b47a8bf254aa708ea2352f3a96b2c56d163241283aa27985d583a1b45190be7996fb7cb4a06a7a8f81863d041aae3c76f876b0e7c7dcc12a918d1b57ce3e9559595ad044949e2a51e23c70e8b6e2c59caac74f99b08897c3387d", 152680,
            new String[]{
                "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"
            },
            new Clip[]{
            new Clip("neutral", 64, 9, 30.5, 54.0, -1, 0.0, 0.0, 0, 0, 0, 7),
            new Clip("shield", 64, 9, 30.5, 54.0, -1, 0.0, 0.0, 0, 0, 0, 2),
            new Clip("side", 64, 9, 30.5, 54.0, 5, 53.5, 30.0, 7, 22, 4, 3),
            new Clip("special", 64, 9, 30.5, 54.0, -1, 0.0, 0.0, 0, 0, 0, 7)
            }),
        mon("vulpyre", "d9390c0601019c1b0e0a0101fdba0ed6390df56e0ff87807fdbe0cfcb412f68f11fdfc10a320100d0101c9340ef1590fb1270ff8a315ed6211e2450a110101f97e07000000bc2d0fee770efdc10c591205eb4e0b420b03f8f0115112071601019b1f12f2800cfbfdfa42262ce75712340a051a0100481006270502cf3e13fd0e05fd3b01861d10ff29010e04021f0201d94c1272190b060204fcee0cff4a17611709931f14fdd40cfcffcefbfed7fed517e76d129e8880fcfdfbfcfef8fde102fe470a0b0505810d02de5c1b040503fcf203ff5301fbfce1472326fede06fdcd63fbfcecfbcc74f3e307f9fe45b03216fcfc04fcd578b61803c33b15fdea06fcfec2f31604800b02810b01ffce34e5881e6d0703ce2504fdfe95690605810c081e9ad99e2818fed105610200fcfcb6c82104bd1907d02406fdfeeaf23000f33f0eb116048a0801fed767fe2902fbfea9fcd051fbfd68cc4d1b020106e42802dc6502f6e870e02908e50901fbfed6fdd95ac41b02fcfcc4fdd92049eaf2", 158787,
            new String[]{
                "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",
                "Q8FkH8ptj0m1zl/qkwIPaEsWPX6gST1bOa/oDMfk3ofK0RhtnZCEuPAUCbWYB20lPOhdqGglViF5whSOluFByQ05pI6pHINbJycnuc/uL9biVjxoFatYxSpWceVofAGJq2vU3av3jEcyDWWyXE2o3WwGgeJeCQe1K+RuIctXGkpdxtRdVCqNzSvkB9VZPswnzd6Xyg+qs67z4qUUo6Xyg+qezJJq9EtMKQMP2kSSVD1O7lEkWVSQ6tTL5ZbKD3qqqKrq1NsdPFwroQMgpFN2UD17kzKks5B9LV4Skkbe0UBz9KE/zj2KedD1eU3K6k06mjLthyZtCzRUhYbRrbfa2XhQbpMyrGiODfYgRxABD5GHUbsNGNOe5kGpTUvqFYU0UEaEKZdPXesVuYNDrDgJEVrMg4iXQsNs6MGmWDFoJmhK4FM6Kwj4hAelidRwTpU3tX1dVAzJy5t+5KHcYuj2Ps0PStXYbOGkahDjcg3MKY3/r71z/00b2/Y4mG3sbQ/GbLCDAR8eaniURglBSuaHphpFKaMpJ2qDJocrcu/AFAl0NTPJ5c4oak6Ocv/1u9a2E8zDYMr8MEdiSTRNWn+yX37sr9cjARWBCpXKkWfH6+pBr/2rN5Ulqhwfm7JkJ8C0hFdSCqgHhWpJkUrH1Wq+zIvWG/560L6/HqSV0HtLCh8Zif8gK/Wg1/67DlQ8wWcrrKEC8nV6EGhKMroHbaMHgW+PJC/oQdqCHrTaPyi2qAeFl+hBzRVXRSHG9aDY0orzUz1onfuIVw/y8Q8KBa04v0oPCloOa5UetEm1eD89KHhlr6V6UEX4S+hBWlCGvx5kBC1LPq8HvfgHhW2DbFBv3tWD9gS3RhmULIsTrhAFAFyEXP8gQp4P2PvXL87fQGNOJAJAoCLH3iksxlzO0YP2P4K33/duF5qJaCq3/sEB4jMFrgelUirqQfvwgiyqP79+eq9Bzu31LcmpZthlqM59dY8dTE91wVQl4Y+1EHh5gQdH/8vRg77fs6hnSvdKVmPtM0xOd5yLwHuUn2DfKxLd9xx1FD/e21QP0nPwkOi5xQqBinwtqze/04N2trO/tP3kprpDx138/B2//m36QUfH6QfqOcLnGLziwb81dIBf4ftv5j7osMo/3zhf+bF/c8Kw5/0mv3FieEN//w5+33fO26/v8K3P3GfWvnv5CPDBurh4P8VN2/R+hqRv+buO0LfTD9aWxbcOzrfO2yVU7r/1ULcxvOQtb8/Odraz0L9XVN2qzEVBqy5nLd+N5B9BBa+saYIwAjlW+Hc3MwiHIawXvLKWbFmmZeXnOyU4gldzTUBciUuqKCFS0bIQoi4IXsIPqxk3DkOWHSVyZor2fvjBOjgMNYvFNZ7l/NfmwR3MohlKZ3oDgldJip0LxXSQt5EnuZzcEKklWvlZhlqKaUSrrH2Chcgr0Kty4FSGjOoso4qC10VlzdzmTyxLeXtiggeRRUt2I+vZc8WzXJ/R17QjfwFjCaW+sqaM4W1ls/TSksNi9LVT83t/NSRbgkmVYSxsEzrztmzRZ2n2vMjlidevk3r0R2ElQlTegraSobW0qbwtNFT6rIiSIm6lY8YfAoCMVUuUKhfZk1MQRo2EbH4q7DOl8ozA/Xj4dRMEr6j+2X/zmxXp25O3Iv1RRMbr2mvTdKW782IxEkdpAQQvIxrNffKXACl9C5xjDNdMWIVYzmw8C8TGVPB6jYLXsR8kT6mVfQvqsmxV0gktlmtUXv7N+PQieIGEdVx478vIyAcHlmU1aglkfK54zlqjEHMErxMUvA78HjXyJQhWLNbKZVARjz5VPnvaqxVhT1/ggtcF6F3HvjOTb3ABMGp8SqcBYcAuXuP1p4mRKMa4wT+Q1Q5QBXDfzOnR8NGnROJz4SSN6l30gGiNJJakBwSM7OG6HeEn0BAxpK+gESMG6t1LcB4P84uEYV7WXphhWXAlEjTV4r4+q71FdJjdZHotYy+WwHMTEJXwgnq3r8hikq1/I7K3FwcT3pNieN6AQUWFBXmr0mxy9a7oKG+ehkT1faWkJDdQ73g7oumIh3KwL4tvD98HZ8R42GM+gtJXmGt40QJ4qbw9DG3IALdBbvzVRrTQkBvaBrdu3pfoqaEZ1UikiD5Q0aN0rqFt8p6KoHp4qp0Wi5pWdBjGp0pghMovF8D4bMDhxUOQ3ghKb6RQLG6gjZxz+U6Dg4r8HIcXG2FD4MBgloSLBZylRUKwJ07PeExssWgEbsUFZ5AQMAyHSRLhQmgPG3URFLJfeI19OGwU3auVcPD6EES9CMsFLbeby1VKKR4Sx/gYNkKF0+hh6L2alnNBm5GDW20DR++QqZrjmnW6D+1IqRk1KAMiBCnX67Q4U5EF3yc5Qw1eOTiXpCqDc0v7Mf4jH5F9Sm/29hq53AZLvaCe/o5D4VyRYURK2JLn7wLaISEz5zhhBxcbnLG+0GZoZzvb2c52trOdveyoqh4t4yvs1clJUr4/yX6dh1sJn9hO7i2Tx5Ox/EJDmkJAB7t8/gTzEolUXVC5Xr1y3/MGYNV0yKYDKsZcd5ouo/lKWF9jzwhLYYSo9jzj4HyKWvPEH82F8f3nrKoEB0v4fvf9GoWsiuMRasajIOZQSbmvzQ6HeQrZOU5PV23I8lm5pJasagjeZstmzwKGR1VqjvKmNGgKkcQKxkkJ3I5g72jaRpznvlLs+KlHNohXVWkgCFpF8u/LCQRrMgY70LjGGWqprNx7GNEyG8BWM5Ua+DLy96ISL9tlpVciaRgQJmdPWcnTl/GXfBR9efScL+MEwvuy98xmtCQkotFSLlXWmeXZGY1BAAHGly+6n39J1VTMZJUpvyvUEmLxeC5cSVnJqYzyPoJeQ7nUG11PhX0Z1Ly3cTiUhjAYxyuVkeURc0JN2OJBM5rNJoB8YxUhO1L1HkJgpchhORLTEum4FxHjjNTez/9H9DDxc3ikpnxSZUzS+wkyGGixg4JnMEBCgeFMhRs//ww5rcqCj4cchdC+PEwMKErCwNZmvDfO+5HRFxn8TCGy7wuqEEt1kPJAh87AgI21QiyhHRwTdOtwvdPeN2uFMY8IRadCKZf28R4qhxUqJfVcKnVo2xFSyMaTup4coyOWEE8kBoUIjIdsytmRLA8KPnrM+T1cvpJJPRy1awUb9aAUFy3i6XBqDN5LhgHTpUvxQSKpH/swmn0IzEnp6XgaxLBETp/KJ9zDKxJJjKE6QDRWG48j/rJQMwKAdMIgpLKg5YRjifGXEYhbAhGaxmolp9l8j/pHdBEyGuVU3+U1hzn3YUARMpj9wPtC4ri5RbyIvsTAccU830zLidYimA5rXOAMW1Ig/rixoR4UN1BnhEnljFrSpJIpbKTlwG8GN1Zw0zP42PTLumzqwXa5pRfG2O6DG5WmHfI10g/npFwh+J1X425tMXTFehU6P4e/D8BBNKVtsFcH5ycYhZrjzQXfIgNz+2yijgnoYYiuWKdw1KtQEwajSaCkSXMzBjSgeRDR+D0YPEEPBbi9nQbuio6OS3i0UOU9gYeSClwUweMZGcnAjHu+DDSuB/0OF4UUXFhPYrHmjRSsHWcqExgjXPVAyFkp1MylAKRbJSnwcOBTEGfE2Q2/FDZzCtzvU1YpeLKlJgM9CMUtlIXxB5/v6Y0g5FMpPfgCMVik4eR7chSggdijulAjGwlCZE660VgkubUzg6aRrX3Cdrazne1sZzv7i9i08tHXByrCpsvaNlrRhtxGbFtIH0LK1O0gdsIEiJnfri+mvCDDbIgIOwzV3orB5SBlLu5SbbX413o9CEMKQ3wcZbXZp87WVctBBGAIPHOVLLJKxfvjFjAAUhfpKoaNulQVGDJISiZVa2ZtnnFWr9MVDDuLNdaYWmliGnJwNRr3vb0BxNW7VgsC+PwZ1R9VRodmBXanyFBMc6x4GdfIAAilH30ZEFBH6ZDBEDS/QF9U84GJ6gzjHTKuAOVXg7lqqiDjiEO5BgzTNOtd2BKb08jNlsP4BzJavgwqHvSzE2pVmmNT7QKCpSqe0bhufXx3/Y7bdctXD1L7iq0MqUQEWX2AxFd924MAe9d659r11QoGBYZMSJc9qG/G3rEAu3o3NX9GFkcVpoYzvCfLNXbFg3i3vDNlBRgwu6Iqy/0H/aHu1Tiur6+vXMbV1UrGMIFVqMI6lNV66NZd67qMZ8Q7HJXr1nJIRRmKfbgY9/sPDw9wMGOTSRuUzK7QrD9dvwzGP/nI/rN1tdRhwxwOFVzr8GGIaCuOMVi+194BdRrUWuacSFQ6pIybiq1QPEZbrVkC2LKGkBrDXwpDItXqzEtQRApny0/vPKN61Vo+vUKfcYRNyBxjiBMD9r9uN1o+BGcvyC0Eu2RnJFzGNTKcVvz3x4/LOrKkRc7BdRdFOePqpRGtQMrDC4MxnbEnZDyPxllgBofgDDM4gT1d+akVtB3kmVF/ZigfP27WDIK/HxFI4YPC2O2EnyeBR4MvVUQodcIZjF1e8hUeFIGj4Sx35VcMZkPc5eXtR35vCIQwHUa9ThT2mwuEk/jht34l8M3WYeAZryiGO82/kpo4FIMrD7DaBdHRcpQJiA0XgoIepMJQ7P5mBoWcwSmrcoaIDP09nHIg5VCx3X4I3BJFmUw4o91uu6w2QNrtyaQbuDeTCR6ER+GX0Jk+wb/U4MfBG/Kre7ArALHhhP9gKz1I6rvQrYzs9KCd7WxnO9vZX8EOXrYc21iCKVL3y5aQB/Gp9+b37Rj/YuJErG/HGDPlccK2gvwGz3GdzmQbRleCR7DO5e02DNwAdS4vO8Bg5tcz6KXDUL+6L0zpuYxZ+6UeuHvdjNm77HQ69fkVUldc5cOfVXcVJ1B8aKdze3tXn0eIb5z/57d2Hh4U5jx/IuP2ltI35uzzaB3ingDSrWd8FKGxmhFdBDAyjxDJx55mz7w67YkSojKZ5YwH+iR2pwyaydDH2Wdr+HnmEbc11K8dd70P9I4PCGegPfZe+oLDW2cZ2hb1upLJKMubwSa3PZHvAz/XVYTAoNTjz4guoie00xYZE2nmjQ/jttPpoR8dNgYVR5qZtqIbchgTERZwe9LTfdZVB63d7ikA0aEVoj4dCHdGM2IGzoFL+E93yxm3HfVhDDuEHrYk4x16l8HERySgtfVfljGU3uMb1pOgQ1RkbxYYuM+lly9mLpsY2Ms+vulNYFAyOJzDzNB0JSGXYd7RRzwa9svQGnVZZ+qm8kFmk3ZviAz4qHeK2Ovc9jIqgu4UHRKnYS+U9v/A0LGlo9pVKPQC5oW3I5PJKb1OBxUYmGJYXDpM6S1nTDoqDD5bxojjhIq8CiNKyXfibUd0pCCKcy2mxCFn9Bhu3C8vpWWjWu/SzNPj4xNOq9LVqSi6clIGGGCpJ7GN89pu8+aYS6e3DsGZCm8MDAD6s7kMUezy1g2HT21uwFrGYO4qAgVVxBslXCqmohTvoDNKGTq5bItKm5/Ac3ajKO5FqN6tO5ebqTbGW+ecy/x8pqBlBIguemHwozkIOvkIJ8OTiC0NdGnHEXXS6d3xP2lmSGE0Oz1ZCczAdtAMKOSiTp3x6OGMdPjwBGHUu4rTDhCUTPTjhJWH+/V2p81TJgZg1BXFXWsie+BrAwYSTpL2RGT8H9YgFGcwqMu4CznXIxjNy8tJL8OBgboCQcl6Hc+SO/6KgkLjHx66XcU9n4KM6B00Hb+I+L+BkVG69cmE4uKBVtBAs6I/9UTO+IAMBePO6+LTk/zL73gOBJtY9ugweo93fHQ+8IY83rafL0prTYXnqEfel8njIwzxmUwfFbg1wSVOCvrQKWceb29vlbOzu8nkUTw7U0X4/pHdvbnt3JpnZ+sLsZyh6XDTh4PPYAr4F7ig3U6UN/BCxTxzbB0BDM/Ps6mpIjTE+4OVlLPlxjKZYSYow5dyFpwQhLPbFO1sZzvb2b+dVat/BqS/PcMubV8LDlI9W9vWgrNleFG/5XAkgWHZWyIgxbS8DaMaNjH8Xqpu5x6UA4ZctZ/d+zeyG4chY8gZ78xN6GsZqTA+bVuVBQYJGJcQsqNhGRLTUmshuoQ8R72drzhJ+K89CkeRIcqGvTwIT/ALoKumnv9mhHk9Obms2otBeALPNLWckTf/M/Ti6oSMZBIizspzaaou1jBMO2RohzzIDX2MGhUI/qrNNgNSTGEQ3oFPPvS8lTH7+3r4qBISjiGOT6qkZOZxD3IC6GTpAPLypvXljKoFzm88w4wBoUxx2UhAKNTsW3AhWlVLwCCaT5oqcMvhxixwD0rH42SUCs+9SMdAPhsCY3S9IPiULnAEBzhPpAKJpMm4P7+ghEE0P8I4Ft2nL8AQ6b19bMH6PCIDKClHFiNanMAgCMLLLW2IlkqKybLahwxTcjmtJWbymLvBUy4DI7mWMgwoawcMTHMllxNjEks00SNFmFbBJhEMWGsKBEKMljMIZA9XbAmz20aPIFCLQMZwiBjTc5Dr6yUhOjD2fsac6j5ZjY0UREPayf1G1NZTCUhlnnCDztKY25hna8Z2hF9hTnV9eVZjAjGVlGXBLQ9yqsdikBpqGnQGuZAikGIqirFzWF8Pw6+WQoQRj7uFILt4tLYQdAbZnqc51ZN6fzG+6MZpSRSzoefgFwlCbIERMQqwOoCQPZak/mINs5sbnr0dkxjF0yN4l7/AQAhQEokRpFSP63pe8IneFTTMKEWmQWdoA/frF0yqHoMk0UTwyUZ8c7M0cC3yHHGGuaE4QhA2CxiLY5iVE3HWH0E1wmQyvYnXhBt0BkmMHIYdgzUobcAgPIV5eGxESERzOlWRlF5SkQKHexHMaz8KR8vAEAgfVwiVFk1FImSTWC8cCJ6824k4g3TbsLQ2i1uDkDOBNDDYCxlOFrHgjcC+OPn+yb7yzBDIBhFnoYvkRYhk+G8UMgoPG4tAUiOhnzwmwRlmj/ScW2ISGTfn2SjEZ40taT/48grpmZ7ixovBTaAk9dKZt0KoYFnSffBpKWW88WJJHWQZAYPOUtYm8WIHM/FigpVR7r/CP2i2LgSLbJ//excvtrOd7WxnO/szLP9n1JQrZbdmVNXtGbYqD7ZniNsy7JwpqtuJW9kkhDapya3mZmBiVJLMh7W1nR6Utbdh8BREkgyiyvXGR7eePHoQlrWbDx4K8FzYctvh6EFyZVEPCpDi4dqrB1kVHz1I89FhPGv7RQ8qZQ8W9CCCrVnOqOa9OgcyoJAcK9Xm9KD9wQo9qM/rmRkG1kly9KDUaEEPgpTjA+KflCmrlmuVo6Qk6VAqCfQgKVk7MpfqQUTwq7GXZQzS2EC0mmpKRBvFpfSRvqAHgZZjDXA/dC/4iL+K+1Zflo3BCPSgnO6rBxnC8sw/4P8mOu4eVk0bpMloXPDXg5bPbQ19IZS83YfydjZoDCSmbawHHekqlILLsqosmnYC919fpwchQ8EakpCEOZYgc3qQU2NvlR4EVeegN3mseDijB+0nXD3IrbFHVupBUWCwKihAc3rQiNe6IsH0IMiPrLB+vh9AD/oSjiy9DGijlATDAVpfNFwjtTV6kE/hL2E0SukgCH0ZjQSyuR6kiM4i4npQGkZR89WD0slGP6rrtu/+DgdPWKsHoSC0rCuiGFQPImvk+fV60Ab6hY8epCeC60Hasx6kuc3gehCoo4GboXn0IKK96EElRd5cD8KqdJhM2tGDklLQVrAXPQgueXFHy4m+xBkGM3MIw2EO+BpJYlE+qKYJpfZAD9pgRsRhiAx5CigypFwFAXUZlnD6dKNsN+SJzyC5x3Z8EPs5WYAqkZK+gbgl06FHD+LOV3Az6IPAux9Y6isMhzP5g+6BAhIKgTIBm+hBgxk9iEBdB2jRZsFai3rQIPcn6EHaTg/a2c7+FPt/"
            },
            new Clip[]{
            new Clip("neutral", 68, 9, 33.5, 56.0, 4, 62.5, 33.5, 11, 21, 5, 4),
            new Clip("shield", 68, 9, 33.5, 56.0, -1, 0.0, 0.0, 0, 0, 0, 4),
            new Clip("side", 68, 9, 33.5, 56.0, 6, 59.0, 31.0, 4, 36, 3, 5),
            new Clip("special", 68, 6, 33.5, 56.0, -1, 0.0, 0.0, 0, 0, 0, 3)
            }),
        mon("krillionaire", "44c1f4212e5f11738313aaa91d88bc02040301050601050901090de8ae23000000116b7c15a4a4f9f8f30002050602010506062181b0faea45394c89f8d836f2c22b4abceb01090916838dfbf36e179b9e212a4c212d591b213835feef080602394a806c461b08618b01060e8ef4fbfdf897d0971ee0fef72d303d010b147f542f010309fde91c1363740d5467fffedc3dd0fcfefcbfd58730010e101bf5fd0587c34e3b2544a8d11cd8f407799f39cbf90693d0fdf21b7f5410043e4ffedf14b17e26fdfe5809eafb0fd6f9b6b7b725d0fd9efdf308a8e4020f3091602905e1fa1a0f0220eff92d39606cffee49475a69d5f39ef4fa695a581e93e1cdfef6040e30fdfd3d18160b091b29cbfffdaa8d69f880eeb2fefca4f9f92eacdf50d4fcc99b53dba23a515880b99157baa36757505c4edfb50719202d1c07201d1b0cadbc06c1c499a14a0dbbc808adef9bd783c48a1b03476d072e3e31c7c215224e19b5f86386b3249bcf8c847ba76a1e9e714bacf6fd0b93db846553e8a00d", 152208,
            new String[]{
                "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",
                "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"
            },
            new Clip[]{
            new Clip("neutral", 64, 9, 31.5, 53.0, -1, 0.0, 0.0, 0, 0, 0, 2),
            new Clip("shield", 64, 9, 31.5, 53.0, -1, 0.0, 0.0, 0, 0, 0, 4),
            new Clip("side", 64, 9, 31.5, 53.0, 6, 57.0, 30.0, 8, 18, 1, 6),
            new Clip("special", 64, 9, 31.5, 53.0, -1, 0.0, 0.0, 0, 0, 0, 7)
            }),
        mon("frostarch", "eefefe4676c1294788a8dfef86f8f9dcecf605080c050a15c1f1f8e0fcfd75f6f9bbfdfda6bbd384c2deb0e8f491cee5050d1a29447e2c4a8712395d0b0a0d0d20399ed7ea0e30570712230e2b4b090b111c3a70e3eff86ca8cad5fdfe5d99bf4983ab46c1ed39a3e778b5d44f8bb42a719d4397f0050911090e15154167cef5faa1fbfc3c86e36eeaf71e56811f638f090d123aaee8ea50111209094773b855d4f23293dcf48f1920539f174b77f7a519aac9da2c66bb98b3d232658b4a78c00a111e0a0e19234d6ef9be2f275cb02079c8ce511b643b2d55e3fa20c1fd2c3644160e0d4e70aa7783a0f17811235db122b6f42455a484e1f92a83b14f5c690c418c3998f7060e16488bc75b47493197c70c11194b92d90e0f1431559b14a0e90c2e75138ad674879b3c65ac58e1fd2c549c879abc2982d558f2f6c3ddea11519438a0fa1670c810184c3b64a91c4c9c136db5cbdfea4896e97c81923ad4fe3782c41197e2bdd4e731c0f44d76b6798eb2305397137ec62f6ec42e5ba6", 152464,
            new String[]{
                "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",
                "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"
            },
            new Clip[]{
            new Clip("neutral", 64, 9, 29.0, 54.0, -1, 0.0, 0.0, 0, 0, 0, 3),
            new Clip("shield", 64, 9, 29.0, 54.0, -1, 0.0, 0.0, 0, 0, 0, 6),
            new Clip("side", 64, 9, 29.0, 54.0, 7, 54.0, 39.5, 16, 25, 1, 6),
            new Clip("special", 64, 9, 29.0, 54.0, -1, 0.0, 0.0, 0, 0, 0, 3)
            })
    };

    private static final Map<String, BufferedImage> CACHE = new HashMap<String, BufferedImage>();

    private Sprites() { }

    private static Mon mon(String id, String pal, int rawSize, String[] blob, Clip[] clips) {
        return new Mon(id, pal, rawSize, blob, clips);
    }

    /** Unpacks one monster the first time it is needed. */
    private static void load(int i) {
        Mon m = MON[i];
        if (m.ready) return;
        StringBuilder sb = new StringBuilder();
        for (String c : m.blob) sb.append(c);
        String t = sb.toString();
        byte[] comp = new byte[t.length() * 3 / 4 + 3];
        int n = 0, acc = 0, bits = 0;
        for (int k = 0; k < t.length(); k++) {
            int v = ABC.indexOf(t.charAt(k));
            if (v < 0) continue;
            acc = (acc << 6) | v;
            bits += 6;
            if (bits >= 8) { bits -= 8; comp[n++] = (byte) (acc >> bits); acc &= (1 << bits) - 1; }
        }
        byte[] raw = Inflate.run(comp, n, m.rawSize);
        int[] argb = new int[m.pal.length() / 6 + 1];
        for (int k = 0; k < argb.length - 1; k++) argb[k + 1] = 0xFF000000 | Integer.parseInt(m.pal.substring(k * 6, k * 6 + 6), 16);
        m.eastImg = decode(raw, 0, 48, 48, argb);
        m.frontImg = decode(raw, 48 * 48, 48, 48, argb);
        int off = 2 * 48 * 48;
        for (Clip c : m.clips) off = c.load(raw, off, argb);
        m.ready = true;
    }

    /** Turns palette numbers (0 = see-through) into an image. */
    static BufferedImage decode(byte[] data, int off, int w, int h, int[] argb) {
        BufferedImage img = new BufferedImage(w, h, BufferedImage.TYPE_INT_ARGB);
        for (int y = 0; y < h; y++) {
            for (int x = 0; x < w; x++) img.setRGB(x, y, argb[data[off + y * w + x] & 0xFF]);
        }
        return img;
    }

    /** The side view (48x48, facing right) used in the fight. */
    static BufferedImage raw(int i) { load(i); return MON[i].eastImg; }

    /** The front view (48x48) used in menus. */
    static BufferedImage front(int i) { load(i); return MON[i].frontImg; }

    /** Animation for a move ("neutral", "side", "up", "down", "special", "shield", "taunt") or null. */
    static Clip clip(int i, String name) {
        load(i);
        for (Clip c : MON[i].clips) if (c.name.equals(name)) return c;
        return null;
    }

    /** Visible pixel bounds {x0, y0, x1, y1} (x1 and y1 exclusive) of any image. */
    static int[] bounds(BufferedImage img) {
        int w = img.getWidth(), h = img.getHeight();
        int x0 = w, y0 = h, x1 = 0, y1 = 0;
        for (int y = 0; y < h; y++) {
            for (int x = 0; x < w; x++) {
                if ((img.getRGB(x, y) >>> 24) != 0) {
                    x0 = Math.min(x0, x); y0 = Math.min(y0, y);
                    x1 = Math.max(x1, x + 1); y1 = Math.max(y1, y + 1);
                }
            }
        }
        return new int[]{x0, y0, x1, y1};
    }

    /** Bounds of the side view. */
    static int[] bounds(int i) { return bounds(raw(i)); }

    /** Crisp nearest-neighbour enlargement done by hand (does not depend on the renderer's smoothing). */
    static BufferedImage scale(BufferedImage src, double f, boolean whiteOnly) {
        int w = (int) Math.round(src.getWidth() * f), h = (int) Math.round(src.getHeight() * f);
        BufferedImage out = new BufferedImage(w, h, BufferedImage.TYPE_INT_ARGB);
        for (int y = 0; y < h; y++) {
            for (int x = 0; x < w; x++) {
                int p = src.getRGB(Math.min(src.getWidth() - 1, (int) (x / f)), Math.min(src.getHeight() - 1, (int) (y / f)));
                if (whiteOnly && (p >>> 24) != 0) p = 0xFFFFFFFF;
                out.setRGB(x, y, p);
            }
        }
        return out;
    }

    /** Side view enlarged by f (cached). */
    static BufferedImage scaled(int i, double f, boolean whiteOnly) {
        String key = i + ":" + f + ":" + whiteOnly;
        BufferedImage out = CACHE.get(key);
        if (out == null) { out = scale(raw(i), f, whiteOnly); CACHE.put(key, out); }
        return out;
    }

    /** Front view enlarged by f (cached). */
    static BufferedImage frontScaled(int i, double f) {
        String key = "front" + i + ":" + f;
        BufferedImage out = CACHE.get(key);
        if (out == null) { out = scale(front(i), f, false); CACHE.put(key, out); }
        return out;
    }
}

// ===================== Clip.java =====================
// one animation for one move, the frames come from Sprites.java
// some clips also have a "shot" picture that leaves the body at frame launch and flies as a projectile
final class Clip {
    final String name; // name of the move this clip is for
    final int size, n, launch; // frame size, number of frames, frame where the shot leaves
    // the frame that looks most like defending, shield clips play up to it and then stay on it
    final int hold;
    // where the monster's feet-center is inside a frame (source pixels), and the shot's center
    final double ax, ay, pcx, pcy;
    private final int pw, ph, np; // shot width, shot height, number of shot frames
    private BufferedImage[] frames, whites, proj; // scaled frames, white flash versions, scaled shot frames
    private BufferedImage[] rawFrames, rawProj; // the small unscaled pictures

    Clip(String name, int size, int n, double ax, double ay, int launch, double pcx, double pcy, int pw, int ph, int np, int hold) {
        this.hold = hold; // save the hold frame
        this.name = name; this.size = size; this.n = n; this.ax = ax; this.ay = ay; // save the basic clip info
        this.launch = launch; this.pcx = pcx; this.pcy = pcy; this.pw = pw; this.ph = ph; this.np = np; // save the shot info
    }

    // reads this clip's pictures from the unpacked data and returns where the next clip starts
    int load(byte[] raw, int off, int[] argb) {
        rawFrames = new BufferedImage[n]; // room for every body frame
        for (int i = 0; i < n; i++, off += size * size) rawFrames[i] = Sprites.decode(raw, off, size, size, argb); // decode each frame, then jump ahead
        rawProj = new BufferedImage[np]; // room for every shot frame
        for (int i = 0; i < np; i++, off += pw * ph) rawProj[i] = Sprites.decode(raw, off, pw, ph, argb); // decode each shot frame
        return off; // where the next clip begins
    }

    boolean hasShot() { return launch >= 0 && np > 0; } // true if this move fires a shot picture

    private void build() {
        if (frames != null) return; // already made, so skip
        frames = new BufferedImage[n]; // normal frames
        whites = new BufferedImage[n]; // all-white frames for the hit flash
        for (int i = 0; i < n; i++) {
            frames[i] = Sprites.scale(rawFrames[i], SpriteFighter.SPR, false); // enlarge to game size
            whites[i] = Sprites.scale(rawFrames[i], SpriteFighter.SPR, true); // same but all white
        }
        proj = new BufferedImage[np]; // shot frames
        for (int i = 0; i < np; i++) proj[i] = Sprites.scale(rawProj[i], SpriteFighter.SPR * 1.5, false);   // shots drawn bigger so they read well
    }

    // frame k, enlarged to game size
    BufferedImage frame(int k) { build(); return frames[Math.max(0, Math.min(n - 1, k))]; } // keep k inside the valid range

    BufferedImage white(int k) { build(); return whites[Math.max(0, Math.min(n - 1, k))]; } // white version of frame k

    // the shot's frames, enlarged to game size
    BufferedImage[] shot() { build(); return proj; } // hand back the shot pictures
}

// ===================== Inflate.java =====================
// a tiny decompressor for deflate data (what zlib, gzip and png use), it unpacks the art in Sprites.java
// written by hand instead of java.util.zip so it works everywhere, even online Java editors
final class Inflate {
    private static final int[] LENS = {3, 4, 5, 6, 7, 8, 9, 10, 11, 13, 15, 17, 19, 23, 27, 31, 35, 43, 51, 59, 67, 83, 99, 115, 131, 163, 195, 227, 258}; // base copy lengths
    private static final int[] LEXT = {0, 0, 0, 0, 0, 0, 0, 0, 1, 1, 1, 1, 2, 2, 2, 2, 3, 3, 3, 3, 4, 4, 4, 4, 5, 5, 5, 5, 0}; // extra bits to read for each length
    private static final int[] DISTS = {1, 2, 3, 4, 5, 7, 9, 13, 17, 25, 33, 49, 65, 97, 129, 193, 257, 385, 513, 769, 1025, 1537, 2049, 3073, 4097, 6145, 8193, 12289, 16385, 24577}; // base distances to look back
    private static final int[] DEXT = {0, 0, 0, 0, 1, 1, 2, 2, 3, 3, 4, 4, 5, 5, 6, 6, 7, 7, 8, 8, 9, 9, 10, 10, 11, 11, 12, 12, 13, 13}; // extra bits for each distance
    private static final int[] ORDER = {16, 17, 18, 0, 8, 7, 9, 6, 10, 5, 11, 4, 12, 3, 13, 2, 14, 1, 15}; // order the code lengths are stored in

    private final byte[] in; // the packed input bytes
    private int pos, bitBuf, bitCnt; // where we are in the input, leftover bits, how many leftover bits
    private final byte[] out; // the unpacked result
    private int outPos; // where the next output byte goes

    private Inflate(byte[] in, int size) {
        this.in = in; // remember the input
        this.out = new byte[size]; // make the output array the right size
    }

    // unpacks raw deflate data into exactly size bytes
    static byte[] run(byte[] data, int len, int size) {
        Inflate f = new Inflate(data, size); // set up a decoder
        f.go(); // do the unpacking
        return f.out; // give back the result
    }

    // read the next few bits from the input
    private int bits(int need) {
        int val = bitBuf; // start with the bits left over
        while (bitCnt < need) { // keep going until we have enough bits
            val |= (in[pos++] & 0xFF) << bitCnt; // add the next byte on top
            bitCnt += 8; // we now have 8 more bits
        }
        bitBuf = val >>> need; // keep the bits we did not use
        bitCnt -= need; // fewer leftover bits now
        return val & ((1 << need) - 1); // only return the bits that were asked for
    }

    // a Huffman table that turns bit codes into symbols
    private static final class Huff {
        final short[] count = new short[16]; // how many codes there are of each length
        final short[] symbol; // the symbols, sorted by code
        Huff(short[] lengths, int off, int n) {
            symbol = new short[n]; // room for all the symbols
            for (int i = 0; i < n; i++) count[lengths[off + i]]++; // count how many codes use each length
            short[] offs = new short[16]; // where each length starts in the symbol list
            for (int len = 1; len < 15; len++) offs[len + 1] = (short) (offs[len] + count[len]); // add up the counts
            for (int i = 0; i < n; i++) {
                if (lengths[off + i] != 0) symbol[offs[lengths[off + i]]++] = (short) i; // put each used symbol in its spot
            }
        }
    }

    // read bits one at a time until they match a code, then return that symbol
    private int decode(Huff h) {
        int code = 0, first = 0, index = 0; // the code so far, first code of this length, position in the list
        for (int len = 1; len <= 15; len++) { // try longer and longer codes
            code |= bits(1); // read one more bit
            int count = h.count[len]; // how many codes have this length
            if (code - count < first) return h.symbol[index + (code - first)]; // our code fits here, so we found the symbol
            index += count; // skip past this length's symbols
            first += count; // the next length's codes start after these
            first <<= 1; // codes get one bit longer
            code <<= 1; // make room for the next bit
        }
        throw new IllegalStateException("bad art data"); // no code matched, so the data is broken
    }

    // the main loop, goes through the blocks of compressed data
    private void go() {
        int last; // 1 if this is the final block
        do {
            last = bits(1); // read the "is this the last block" bit
            int type = bits(2); // read the block type
            if (type == 0) { // type 0 means stored, not compressed
                bitBuf = 0; bitCnt = 0; // throw away the leftover bits
                int len = (in[pos] & 0xFF) | ((in[pos + 1] & 0xFF) << 8); // read how many bytes are stored
                pos += 4; // skip the length and its backup copy
                for (int i = 0; i < len; i++) out[outPos++] = in[pos++]; // copy the bytes straight over
            } else {
                Huff lit, dist; // table for letters and lengths, table for distances
                if (type == 1) { // type 1 uses the fixed built-in tables
                    short[] l = new short[288]; // code lengths for letters and lengths
                    for (int i = 0; i < 144; i++) l[i] = 8; // the first 144 use 8 bits
                    for (int i = 144; i < 256; i++) l[i] = 9; // the next ones use 9 bits
                    for (int i = 256; i < 280; i++) l[i] = 7; // these use 7 bits
                    for (int i = 280; i < 288; i++) l[i] = 8; // the last few use 8 bits
                    lit = new Huff(l, 0, 288); // build the letter table
                    short[] d = new short[30]; // code lengths for distances
                    for (int i = 0; i < 30; i++) d[i] = 5; // every distance code is 5 bits
                    dist = new Huff(d, 0, 30); // build the distance table
                } else { // otherwise the block brings its own tables
                    int nlen = bits(5) + 257, ndist = bits(5) + 1, ncode = bits(4) + 4; // read how many codes of each kind there are
                    short[] lengths = new short[320]; // lengths for the helper table
                    for (int i = 0; i < ncode; i++) lengths[ORDER[i]] = (short) bits(3); // read each helper code length in the special order
                    Huff cl = new Huff(lengths, 0, 19); // build the helper table
                    short[] ll = new short[320]; // the real code lengths we need to read
                    int idx = 0; // how many we have filled in
                    while (idx < nlen + ndist) { // keep reading until all lengths are filled
                        int sym = decode(cl); // read the next helper symbol
                        if (sym < 16) { // a plain length
                            ll[idx++] = (short) sym; // just store it
                        } else { // a repeat instruction
                            int prev = 0, rep; // value to repeat, and how many times
                            if (sym == 16) { prev = ll[idx - 1]; rep = 3 + bits(2); } // repeat the last length 3 to 6 times
                            else if (sym == 17) rep = 3 + bits(3); // repeat zero 3 to 10 times
                            else rep = 11 + bits(7); // repeat zero 11 to 138 times
                            while (rep-- > 0) ll[idx++] = (short) prev; // write out the repeats
                        }
                    }
                    lit = new Huff(ll, 0, nlen); // build the letter table from the first part
                    dist = new Huff(ll, nlen, ndist); // build the distance table from the rest
                }
                for (;;) { // decode symbols until the end marker
                    int sym = decode(lit); // read the next symbol
                    if (sym < 256) { // under 256 is a normal byte
                        out[outPos++] = (byte) sym; // write it to the output
                    } else if (sym == 256) { // 256 means end of block
                        break; // stop this block
                    } else { // otherwise copy bytes from earlier in the output
                        sym -= 257; // turn it into a table index
                        int len = LENS[sym] + bits(LEXT[sym]); // work out how many bytes to copy
                        int ds = decode(dist); // read the distance code
                        int d = DISTS[ds] + bits(DEXT[ds]); // work out how far back to look
                        for (int i = 0; i < len; i++, outPos++) out[outPos] = out[outPos - d]; // copy the bytes one by one
                    }
                }
            }
        } while (last == 0); // keep going until the last block is done
    }
}

// ===================== Specials.java =====================
// Specials: the big special attacks drawn with code on top of each monster's animation.
// Each one is a Hitbox with an Fx that says how it moves and how it is drawn.
// age is how many frames old a thing is, and one frame is one tick of the game.
final class Specials {  // this class holds all the big special attacks
    private Specials() { }  // private constructor so nobody can make a Specials object, we only use the static methods

    static final double GROUND = 430;  // y position of the ground in pixels, stuff lands here

    private static Hitbox box(Fighter o, double cx, double cy, int bw, int bh, int life, double dmg, double kx, double ky, Color c) {  // small helper that makes a Hitbox so we do not type the long call every time
        return new Hitbox(o, cx, cy, bw, bh, life, dmg, kx, ky, c);  // just passes everything along to the Hitbox constructor
    }

    private static void wash(Graphics2D g, Color c, int alpha) {  // helper that covers the whole screen with one color, like a flash
        if (alpha <= 0) return;  // if it is see through completely, do nothing
        g.setColor(Art.alpha(c, Math.min(255, alpha)));  // set the color, with alpha (see through amount) capped at 255
        g.fillRect(-60, -60, 1080, 720);  // fill a rectangle bigger than the screen so every edge is covered
    }

    // ---------- lightning from the sky (Dracohm) ----------
    static void lightning(final Fighter o, List<Hitbox> b, int delay, final Color col) {  // lightning: a warning on the ground first, then a bolt hits the enemy
        Hitbox warn = box(o, 0, 0, 1, 1, delay + 10, 0, 0, 0, col);  // warning box that lasts a bit longer than the delay, size 1 by 1 because it is only for looks
        warn.visualOnly = true;  // visualOnly means it can not hurt anyone
        warn.fx = new Hitbox.Fx() {  // fx says how this thing is drawn
            void paint(Graphics2D g, Hitbox h) {  // this runs every frame to draw the warning
                int t = h.age;  // t is how many frames old the warning is
                wash(g, new Color(10, 20, 60), Math.min(110, t * 6));  // dark blue tint that slowly gets stronger, up to 110 out of 255
                if (o.foe != null) {                       // crosshair on the rival
                    double x = o.foe.getCx(), r = 40 + 10 * Math.sin(t * 0.5);  // x is the enemy's middle, r is the target circle size that pulses bigger and smaller
                    g.setColor(Art.alpha(col, 160));  // use the special color, fairly see through (160)
                    g.setStroke(new BasicStroke(3f));  // line thickness is 3 pixels
                    g.draw(Art.oval(x, GROUND + 4, r, r * 0.25));  // big oval on the ground, flat because it is squished to a quarter of its height
                    g.draw(Art.oval(x, GROUND + 4, r * 0.5, r * 0.12));  // smaller oval inside it, half as big
                }
            }
        };
        b.add(warn);  // add the warning to the list of things in the fight
        final Hitbox bolt = box(o, o.getCx(), 250, 110, 520, 16, 14, 4 * o.facing, -12, col);  // the bolt: tall box (110 wide, 520 tall) that lasts 16 frames and does 14 damage, knocks back up and forward
        bolt.delay = delay + 10;  // it waits until the warning is done before it shows up
        bolt.pierce = true;                              // stays for its whole flash even after it hits
        bolt.fx = new Hitbox.Fx() {  // how the bolt is drawn
            void launch(Hitbox h) { if (o.foe != null) h.cx = o.foe.getCx(); }  // right when it starts, move the bolt to where the enemy is standing
            void paint(Graphics2D g, Hitbox h) {  // this runs every frame to draw the bolt
                int t = h.age;  // t is how old the bolt is
                wash(g, Color.WHITE, 190 - t * 14);  // white flash on the whole screen that fades out fast
                Random r = new Random(1234L + (t / 2) * 977L);  // random shape that changes every 2 frames so the bolt flickers
                Path2D.Double p = new Path2D.Double();  // path is the zigzag line for the bolt
                double x = h.cx;  // x is where the bolt is sideways
                p.moveTo(x, -30);  // start above the top of the screen
                for (double y = 10; y < GROUND; y += 36) p.lineTo(x + (r.nextDouble() - 0.5) * 56, y);  // every 36 pixels going down, jump left or right a bit to make a jagged line
                p.lineTo(x, GROUND);  // end exactly on the ground
                g.setStroke(new BasicStroke(30f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));  // thick round line, 30 pixels wide, for the outer glow
                g.setColor(Art.alpha(col, 70)); g.draw(p);  // draw it in the special color, faint (70)
                g.setStroke(new BasicStroke(14f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));  // medium line, 14 pixels wide
                g.setColor(Art.alpha(new Color(150, 230, 255), 190)); g.draw(p);  // light blue color, brighter (190)
                g.setStroke(new BasicStroke(5f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));  // thin line, 5 pixels wide, for the center
                g.setColor(Color.WHITE); g.draw(p);  // pure white so the middle looks super hot
                for (int k = 0; k < 3; k++) {                // side branches
                    double y0 = 80 + r.nextInt(250), dir = r.nextBoolean() ? 1 : -1;  // pick a random height and left or right direction for each branch
                    g.setStroke(new BasicStroke(3f));  // thin 3 pixel line
                    g.drawLine((int) x, (int) y0, (int) (x + dir * (40 + r.nextInt(50))), (int) (y0 + 30 + r.nextInt(40)));  // draw a short line going out and down from the main bolt
                }
                double rr = 30 + t * 18;  // rr is the size of the shock ring, it grows every frame
                g.setStroke(new BasicStroke(4f));  // ring line is 4 pixels thick
                g.setColor(Art.alpha(Color.WHITE, Math.max(0, 220 - t * 14)));  // white ring that fades away as time goes on
                g.draw(Art.oval(x, GROUND, rr, rr * 0.28));  // draw the flat ring on the ground where the bolt lands
                Art.glow(g, x, GROUND, 90, col);  // glow on the ground where it hits, 90 pixels big
            }
        };
        b.add(bolt);  // add the bolt to the list
    }

    // ---------- giant pink tornado (Spoink) ----------
    static void tornado(final Fighter o, List<Hitbox> b, int delay, final Color col) {  // tornado: a big pink spinning tornado that rolls forward
        double feet = o.y + o.h;  // feet is the y position of the bottom of the monster
        Hitbox hb = box(o, o.getCx() + o.facing * 40, feet - 125, 150, 260, 85, 13, 9 * o.facing, -11, col);  // tall box (150 wide, 260 tall), lasts 85 frames, 13 damage, starts a little in front of the monster
        hb.vx = 7.5 * o.facing;  // moves forward 7.5 pixels each frame
        hb.pierce = true;  // pierce means it keeps hitting and does not disappear after one hit
        hb.delay = delay;  // waits for the delay before it starts
        hb.fx = new Hitbox.Fx() {  // how the tornado is drawn
            void paint(Graphics2D g, Hitbox h) {  // this runs every frame to draw it
                int t = h.age;  // t is how old it is
                double bottom = h.cy + h.bh / 2.0, top = h.cy - h.bh / 2.0;  // find the bottom and top of the tornado
                for (int i = 0; i < 16; i++) {  // draw 16 flat rings stacked up to make the funnel
                    double f = i / 15.0;  // f goes from 0 at the bottom to 1 at the top
                    double y = bottom - f * (bottom - top);  // y is the height of this ring
                    double rx = 14 + f * 62 + 5 * Math.sin(t * 0.3 + i);  // rings get wider going up (14 to 76) and wobble a little
                    double cx = h.cx + Math.sin(t * 0.35 + i * 0.55) * (10 + 14 * f);  // each ring sways side to side, more at the top
                    g.setColor(Art.alpha(i % 2 == 0 ? new Color(255, 110, 190) : new Color(255, 170, 220), 190));  // switch between hot pink and light pink every other ring
                    g.fill(Art.oval(cx, y, rx, 9));  // draw the ring as a flat oval 9 tall
                    g.setColor(Art.alpha(Color.WHITE, 150));  // white swirl lines on top
                    g.setStroke(new BasicStroke(2f));  // 2 pixel thin lines
                    double a = t * 0.5 + i;  // a is the angle for the swirl, it spins over time
                    g.drawArc((int) (cx - rx), (int) (y - 9), (int) (rx * 2), 18, (int) Math.toDegrees(a) % 360, 110);  // draw a small curved piece of the ring (110 degrees long)
                }
                Art.glow(g, h.cx, h.cy, 150, col);  // pink glow behind the tornado
                for (int i = 0; i < 8; i++) {                // flying bits
                    double a = t * 0.2 + i * 0.8;  // each bit goes around in a circle at its own angle
                    g.setColor(Art.alpha(Color.WHITE, 200));  // bright white (200)
                    g.fillRect((int) (h.cx + Math.cos(a) * (70 + 8 * i)), (int) (h.cy - 100 + (i * 29 + t * 3) % 200), 4, 4);  // draw a tiny 4 by 4 square, rising up and wrapping around
                }
            }
        };
        b.add(hb);  // add the tornado to the list
    }

    // ---------- ghost / fire copies that all shoot, then vanish (Abracat, Fire Fox) ----------
    private static final double[][] SPOTS = {{250, 430}, {480, 430}, {710, 430}, {280, 350}, {680, 350}, {480, 270}};  // six spots on the screen (x, y) where the clones can show up, 430 is the ground

    static void clones(final SpriteFighter o, List<Hitbox> b, int delay, final Color col, final boolean fire) {  // clones: three copies of the monster appear, each shoots a ball, then they fade
        List<double[]> spots = new ArrayList<double[]>();  // make a list to hold the spots
        for (double[] s : SPOTS) spots.add(s);  // copy every spot from the SPOTS array into the list
        Collections.shuffle(spots);  // shuffle so the spots are random
        for (int i = 0; i < 3; i++) {  // do this 3 times, once per clone
            final double[] sp = spots.get(i);  // take the next spot from the shuffled list
            int dir = (o.foe != null && o.foe.getCx() < sp[0]) ? -1 : 1;  // face left if the enemy is on the left of the spot, otherwise face right
            final int face = dir;  // save the facing so the drawing code can use it
            final int fireAt = 30 + i * 6;  // frame when this clone shoots, each clone is 6 frames later than the one before
            Hitbox ghost = box(o, sp[0], sp[1] - 40, 1, 1, 70, 0, 0, 0, col);  // clone marker that lasts 70 frames, drawn a bit above the ground
            ghost.visualOnly = true;  // it is only for looks so it does no damage
            ghost.delay = delay;  // wait for the delay first
            ghost.fx = new Hitbox.Fx() {  // how the clone is drawn
                void paint(Graphics2D g, Hitbox h) {  // this runs every frame to draw it
                    int t = h.age;  // t is how old the clone is
                    float a = Math.min(1f, t / 10f);  // a is how solid it looks, fades in over the first 10 frames
                    if (t > 58) a = Math.max(0f, 1f - (t - 58) / 12f);  // after frame 58 it fades back out over 12 frames
                    if (t > fireAt - 8 && t < fireAt + 6) Art.glow(g, sp[0] + face * 30, sp[1] - 50, 40 + (t - fireAt + 8) * 2, col);  // little flash at the mouth right before it shoots
                    Art.glow(g, sp[0], sp[1] - 40, 70, Art.alpha(col, (int) (120 * a)));  // soft glow around the clone
                    o.paintClone(g, sp[0], sp[1], face, a, col);  // draw the monster copy with the see through amount a
                    if (t < 10) {                              // puff of smoke when it appears
                        for (int k = 0; k < 6; k++) {  // 6 puffs of smoke in a row
                            g.setColor(Art.alpha(col, (int) (160 * (1 - t / 10.0))));  // smoke fades out as time goes by
                            g.fill(Art.oval(sp[0] + (k - 2.5) * 12, sp[1] - 30 - t * 2, 10 + t, 10 + t));  // smoke circles get bigger and float up
                        }
                    }
                }
            };
            b.add(ghost);  // add the clone to the list
            final double ox = sp[0] + face * 34, oy = sp[1] - 55;  // ox and oy are where the shot starts, in front of the clone's mouth
            final Hitbox shot = box(o, ox, oy, 80, 70, 70, fire ? 11 : 9, 9 * face, -5, col);  // the shot: 80 by 70 box, lasts 70 frames, fire does 11 damage and ghost does 9
            shot.delay = delay + fireAt;  // it fires at the shoot frame
            shot.fx = new Hitbox.Fx() {  // how the shot is drawn and aimed
                void launch(Hitbox h) {  // right when it is fired, aim it
                    double tx = o.foe != null ? o.foe.getCx() : ox + face * 300, ty = o.foe != null ? o.foe.getCy() : oy;  // tx and ty are where the enemy is (or straight ahead if there is none)
                    double dx = tx - h.cx, dy = ty - h.cy, d = Math.max(1, Math.sqrt(dx * dx + dy * dy));  // dx and dy are the gap to the enemy, d is the distance
                    h.vx = dx / d * 12.5;  // sideways speed is 12.5 pixels per frame toward the enemy
                    h.vy = dy / d * 12.5;  // up and down speed, same idea
                }
                void paint(Graphics2D g, Hitbox h) {  // this runs every frame to draw the shot
                    int t = h.age;  // t is how old the shot is
                    double sp2 = Math.max(1, Math.sqrt(h.vx * h.vx + h.vy * h.vy));  // sp2 is how fast the shot is going
                    for (int k = 5; k >= 1; k--) {              // trail
                        double px = h.cx - h.vx / sp2 * k * 14, py = h.cy - h.vy / sp2 * k * 14;  // each trail dot sits a bit further behind the ball
                        g.setColor(Art.alpha(col, 140 - k * 22));  // farther dots are more see through
                        g.fill(Art.oval(px, py, 26 - k * 3, 22 - k * 3));  // farther dots are also smaller
                    }
                    Art.glow(g, h.cx, h.cy, 60, col);  // glow around the ball
                    g.setColor(Art.alpha(fire ? new Color(255, 200, 70) : Art.light(col, 0.4), 230));  // yellow for fire, light version of the color for ghost
                    g.fill(Art.oval(h.cx, h.cy, 24 + 3 * Math.sin(t * 0.7), 20));  // the ball pulses a little bigger and smaller
                    g.setColor(Color.WHITE);  // white middle
                    g.fill(Art.oval(h.cx, h.cy, 11, 9));  // small white oval for the hot center
                }
            };
            b.add(shot);  // add the shot to the list
        }
    }

    // ---------- sound-wave rings (Hissteria) ----------
    static void rings(final Fighter o, List<Hitbox> b, int delay, final Color col, final Color col2) {  // rings: two sets of sound rings, one going left and one going right
        for (int s = -1; s <= 1; s += 2) {  // s is -1 then 1, so one goes each way
            final int dir = s;  // save the direction
            Hitbox hb = box(o, o.getCx() + dir * 40, o.getCy() - 10, 90, 170, 58, 11, 9 * dir, -7, col);  // box 90 wide and 170 tall, lasts 58 frames, 11 damage
            hb.vx = 9 * dir;  // moves 9 pixels per frame in its direction
            hb.pierce = true;  // pierce so it keeps hitting
            hb.delay = delay;  // wait for the delay
            hb.fx = new Hitbox.Fx() {  // how the rings are drawn
                void paint(Graphics2D g, Hitbox h) {  // this runs every frame to draw them
                    int t = h.age;  // t is how old it is
                    g.setStroke(new BasicStroke(5f));  // 5 pixel lines
                    for (int k = 0; k < 5; k++) {  // 5 rings in a row
                        double cx = h.cx - dir * k * 30, rx = 22 + k * 5, ry = 60 + k * 14 + (t % 6);  // each ring trails behind the last one, gets a bit bigger, and its height jitters with t
                        g.setColor(Art.alpha(k % 2 == 0 ? col : col2, 220 - k * 38));  // rings switch between two colors and fade the farther back they are
                        g.draw(Art.oval(cx, h.cy, rx, ry));  // draw the ring as an oval
                    }
                    for (int k = 0; k < 6; k++) {  // 6 little white sparks
                        g.setColor(Art.alpha(Color.WHITE, 180));  // bright white sparks
                        g.fillRect((int) (h.cx - dir * (k * 17 + t % 9)), (int) (h.cy + Math.sin(t * 0.6 + k * 2) * 70), 4, 4);  // sparks trail behind and wiggle up and down like sound
                    }
                }
            };
            b.add(hb);  // add this side's rings to the list
        }
    }

    // ---------- rolling boulder (Fawna) ----------
    static void boulder(final Fighter o, List<Hitbox> b, int delay, final Color col) {  // boulder: a rock that rolls forward and bounces
        double feet = o.y + o.h;  // feet is the bottom of the monster
        Hitbox hb = box(o, o.getCx() + o.facing * 70, feet - 62, 130, 124, 90, 13, 10 * o.facing, -9, col);  // box 130 by 124, lasts 90 frames, 13 damage, starts in front of the monster on the ground
        hb.vx = 8.5 * o.facing;  // rolls forward 8.5 pixels per frame
        hb.pierce = true;  // pierce so it keeps hitting
        hb.delay = delay;  // wait for the delay
        final int face = o.facing;  // save which way it rolls
        hb.fx = new Hitbox.Fx() {  // how the boulder is drawn
            void paint(Graphics2D g, Hitbox h) {  // this runs every frame to draw it
                int t = h.age;  // t is how old it is
                AffineTransform old = g.getTransform();  // remember the normal drawing position so we can put it back
                g.translate(h.cx, h.cy + Math.abs(Math.sin(t * 0.3)) * -8);  // move to the boulder, with a little bounce up and down
                g.rotate(t * 0.14 * face);  // spin it more every frame
                int n = 11;  // the rock has 11 corners
                int[] xs = new int[n], ys = new int[n];  // arrays to hold the x and y of each corner
                for (int i = 0; i < n; i++) {  // go through every corner
                    double a = i * Math.PI * 2 / n, r = 58 + ((i * 7) % 5) * 3;  // put corners in a circle, radius about 58 but a little different each time so it looks lumpy
                    xs[i] = (int) (Math.cos(a) * r); ys[i] = (int) (Math.sin(a) * r);  // turn the angle and radius into x and y
                }
                g.setColor(new Color(110, 104, 104)); g.fillPolygon(xs, ys, n);  // gray rock color, draw the filled shape
                g.setColor(new Color(150, 142, 138)); g.fillOval(-36, -44, 50, 36);  // lighter gray highlight spot
                g.setColor(new Color(60, 56, 60)); g.setStroke(new BasicStroke(3f));  // dark outline color, 3 pixel line
                g.drawPolygon(xs, ys, n);  // draw the outline
                g.drawLine(-10, -10, 20, 18); g.drawLine(20, 18, 40, 14); g.drawLine(-30, 20, -6, 30);  // three cracks on the rock
                g.setTransform(old);  // put the drawing back to normal
                for (int k = 0; k < 7; k++) {                     // dust and pebbles behind it
                    double px = h.cx - face * (50 + k * 14 + (t * 5) % 20), py = h.cy + 40 - (k * 13 + t * 3) % 40;  // dust bits trail behind the boulder and move around
                    g.setColor(Art.alpha(new Color(170, 150, 120), 150 - k * 15));  // tan dust color that gets fainter for each bit
                    g.fill(Art.oval(px, py, 8 + k, 7 + k));  // dust circles get bigger for each bit
                }
            }
        };
        b.add(hb);  // add the boulder to the list
    }

    // ---------- expanding wave that fills the screen (Frostarch freeze, Krillionaire gold flash) ----------
    static void wave(final Fighter o, List<Hitbox> b, int delay, final Color col, final Color col2, final boolean gold, double dmg) {  // wave: a ring that grows until it fills the screen, ice blue or gold
        Hitbox hb = box(o, o.getCx(), o.getCy(), 60, 60, 38, dmg, 10, -9, col);  // starts small (60 by 60) at the monster, lasts 38 frames
        hb.grow = 26;  // it grows 26 pixels every frame
        hb.radial = true;  // radial means it hits all around in a circle
        hb.pierce = true;  // pierce so it keeps hitting
        hb.delay = delay;  // wait for the delay
        hb.fx = new Hitbox.Fx() {  // how the wave is drawn
            void launch(Hitbox h) { if (gold) Music.shiny(); }  // if it is the gold one, play the shiny sound when it starts
            void paint(Graphics2D g, Hitbox h) {  // this runs every frame to draw it
                int t = h.age;  // t is how old it is
                wash(g, gold ? new Color(255, 245, 190) : new Color(200, 240, 255), 200 - t * 9);  // flash the whole screen light yellow (gold) or light blue (ice), fading out
                double r = h.bw / 2.0;  // r is the radius, half the box width
                Art.glow(g, h.cx, h.cy, r * 0.9, col);  // glow inside the ring
                g.setStroke(new BasicStroke(9f));  // thick 9 pixel ring line
                g.setColor(Art.alpha(col2, Math.max(0, 230 - t * 5)));  // second color, fades as time goes on
                g.draw(Art.oval(h.cx, h.cy, r, r * 0.8));  // draw the outer ring, a bit squished to look like it is on the ground
                g.setStroke(new BasicStroke(4f));  // thinner 4 pixel line
                g.setColor(Art.alpha(Color.WHITE, Math.max(0, 230 - t * 5)));  // white, fades the same way
                g.draw(Art.oval(h.cx, h.cy, r * 0.9, r * 0.72));  // slightly smaller white ring inside
                for (int k = 0; k < 22; k++) {                    // crystals / coins flying outward
                    double a = k * Math.PI * 2 / 22 + (k % 3) * 0.05;  // 22 pieces spread evenly around the circle with a tiny shift
                    double rr = r * (0.55 + (k % 4) * 0.12);  // they sit at different distances from the middle
                    double x = h.cx + Math.cos(a) * rr, y = h.cy + Math.sin(a) * rr * 0.8;  // turn the angle and distance into x and y
                    if (gold) {  // gold version
                        g.setColor(k % 2 == 0 ? new Color(255, 215, 70) : Color.WHITE);  // coins alternate gold and white
                        g.fill(Art.oval(x, y, 7, 7));  // draw each coin as a small circle
                        if (k % 5 == 0) {  // every fifth one is a music note
                            g.setFont(new Font(Font.SANS_SERIF, Font.BOLD, 30));  // big bold letters, size 30
                            g.setColor(new Color(255, 230, 120));  // light gold
                            g.drawString("♪", (int) x, (int) y);  // draw the note
                        }
                    } else {  // ice version
                        int[] px = {(int) x, (int) x + 6, (int) x, (int) x - 6};  // x positions of the 4 corners of a diamond crystal
                        int[] py = {(int) y - 14, (int) y, (int) y + 14, (int) y};  // y positions of the 4 corners, 28 tall and 12 wide
                        g.setColor(k % 2 == 0 ? Color.WHITE : col2);  // crystals alternate white and the second color
                        g.fillPolygon(px, py, 4);  // draw the diamond
                    }
                }
            }
        };
        b.add(hb);  // add the wave to the list
    }

    // ---------- flamethrower stream (Fire Fox short range) ----------
    static void flame(final Fighter o, List<Hitbox> b, int delay) {  // flame: a short fire stream from the mouth
        Hitbox hb = box(o, o.getCx() + o.facing * 120, o.getCy() - 18, 230, 74, 16, 6, 6 * o.facing, -3, new Color(255, 150, 40));  // box 230 by 74, lasts 16 frames, 6 damage, orange color, in front of the monster
        hb.follow = true;  // follow means it stays stuck to the monster
        hb.relX = o.facing * 120;  // how far in front it stays (x)
        hb.relY = -18;  // how far up it stays (y)
        hb.delay = delay;  // wait for the delay
        hb.fx = new Hitbox.Fx() {  // how the flame is drawn
            void paint(Graphics2D g, Hitbox h) {  // this runs every frame to draw it
                int t = h.age;  // t is how old it is
                int dir = h.owner.facing;  // dir is which way the monster faces
                double sx = h.owner.getCx() + dir * 38, sy = h.owner.getCy() - 16;  // sx and sy are where the fire starts at the mouth
                double len = Math.min(240, 60 + t * 40);  // flame length grows 40 pixels per frame, max 240
                Color[] cs = {new Color(220, 50, 20, 170), new Color(255, 140, 30, 200), new Color(255, 220, 80, 230), new Color(255, 255, 220, 240)};  // 4 colors from red on the outside to almost white in the middle
                for (int layer = 0; layer < 4; layer++) {  // draw 4 layers, outside first
                    double wmax = (46 - layer * 10) / 2.0, l = len * (1 - layer * 0.14);  // inner layers are thinner and shorter
                    Path2D.Double p = new Path2D.Double();  // path is the flame shape
                    p.moveTo(sx, sy);  // start at the mouth
                    int n = 8;  // use 8 points along each edge
                    for (int i = 1; i <= n; i++) {  // go along the top edge
                        double f = i / (double) n;  // f is how far along the flame we are
                        p.lineTo(sx + dir * l * f, sy - wmax * f - Math.sin(t * 0.9 + i * 1.7 + layer) * 6 * f);  // top edge gets wider going out and wiggles like fire
                    }
                    p.lineTo(sx + dir * l * 1.05, sy);  // point at the tip of the flame
                    for (int i = n; i >= 1; i--) {  // come back along the bottom edge
                        double f = i / (double) n;  // f is how far along
                        p.lineTo(sx + dir * l * f, sy + wmax * f + Math.sin(t * 0.8 + i * 1.3 + layer) * 6 * f);  // bottom edge wiggles too
                    }
                    p.closePath();  // close the shape
                    g.setColor(cs[layer]);  // use this layer's color
                    g.fill(p);  // fill the flame
                }
                Art.glow(g, sx + dir * len * 0.5, sy, 80, new Color(255, 150, 40));  // orange glow in the middle of the flame
            }
        };
        b.add(hb);
    }

    // ---------- floating text (DEEP CUT!) ----------
    static void shout(final Fighter o, final String text, List<Hitbox> b, int delay, final Color fill, final Color rim) {  // shout: big text that pops up over the monster for a moment
        Hitbox hb = box(o, 0, 0, 1, 1, 26, 0, 0, 0, fill);  // box lasts 26 frames and does nothing, it is only for looks
        hb.visualOnly = true;  // only for looks
        hb.delay = delay;  // wait for the delay
        hb.fx = new Hitbox.Fx() {  // how the text is drawn
            void paint(Graphics2D g, Hitbox h) {  // this runs every frame to draw it
                int t = h.age;  // t is how old it is
                double pop = 1 + 0.5 * Math.max(0, 1 - t / 7.0);  // pop makes the text start 1.5 times big and shrink to normal in 7 frames
                int a = t > 18 ? Math.max(0, 255 - (t - 18) * 32) : 255;  // a is the see through amount, starts solid and fades out after frame 18
                AffineTransform old = g.getTransform();  // remember the normal drawing position
                double x = o.getCx() + o.facing * 50, y = o.y - 40 - Math.min(t, 10);  // put the text above the monster's head, rising up to 10 pixels
                g.translate(x, y);  // move there
                g.scale(pop, pop);  // apply the pop size
                g.rotate(-0.1);  // tilt the text a little to the left
                Font f = new Font(Font.SANS_SERIF, Font.BOLD | Font.ITALIC, 40);  // bold italic font, size 40
                g.setFont(f);  // use that font
                int w = g.getFontMetrics().stringWidth(text);  // w is how wide the text is, so we can center it
                for (int dx = -3; dx <= 3; dx += 3) {  // the outline is made by drawing the text 9 times, shifted by 3 pixels each way
                    for (int dy = -3; dy <= 3; dy += 3) {  // loop for up and down shift
                        g.setColor(Art.alpha(rim, a));  // outline color
                        g.drawString(text, -w / 2 + dx, dy);  // draw the shifted text
                    }
                }
                g.setPaint(new GradientPaint(0, -34, Art.alpha(new Color(190, 110, 255), a), 0, 4, Art.alpha(new Color(110, 40, 190), a)));  // purple gradient from light at the top to dark at the bottom
                g.drawString(text, -w / 2, 0);  // draw the main text on top
                g.setColor(Art.alpha(new Color(255, 230, 140), a));       // hints of gold
                g.fillRect(-w / 2 + 4, 6, w - 8, 3);  // gold stripe under the text
                for (int k = 0; k < 4; k++) g.fillOval(-w / 2 + k * w / 3 - 3, -44 - (k % 2) * 8, 7, 7);  // 4 little gold dots above the text
                g.setTransform(old);  // put the drawing back to normal
            }
        };
        b.add(hb);
    }  // add the text to the list
}

// ===================== Music.java =====================
// Sound for the game. The background song is a short loop made from Pokemon.mp3 (see MusicData.java).
// Everything is wrapped in try/catch so the game still runs if the computer or editor has no sound.
final class Music {   // final so nobody can extend it
    private Music() { }   // private constructor so nobody makes a Music object

    private static final int RATE = 8000;                  // samples per second of the song
    private static volatile boolean muted = false;         // true when the player pressed M
    private static volatile boolean started = false;       // so the music thread is only made once
    private static volatile short[] jingle = null;         // the short sparkle sound
    private static volatile int jingleAt = -1;             // where we are in the sparkle sound (-1 = not playing)

    // lookup tables for decoding the IMA ADPCM song
    private static final int[] STEP = {7, 8, 9, 10, 11, 12, 13, 14, 16, 17, 19, 21, 23, 25, 28, 31, 34, 37, 41, 45,
        50, 55, 60, 66, 73, 80, 88, 97, 107, 118, 130, 143, 157, 173, 190, 209, 230, 253, 279, 307, 337, 371, 408,
        449, 494, 544, 598, 658, 724, 796, 876, 963, 1060, 1166, 1282, 1411, 1552, 1707, 1878, 2066, 2272, 2499,
        2749, 3024, 3327, 3660, 4026, 4428, 4871, 5358, 5894, 6484, 7132, 7845, 8630, 9493, 10442, 11487, 12635,
        13899, 15289, 16818, 18500, 20350, 22385, 24623, 27086, 29794, 32767};
    private static final int[] INDEX = {-1, -1, -1, -1, 2, 4, 6, 8};   // how much the step size index changes for each code
    private static final String ABC = "ABCDEFGHIJKLMNOPQRSTUVWXYZabcdefghijklmnopqrstuvwxyz0123456789+/";   // the 64 letters used by base64

    // M key: mute or unmute
    static void toggle() {
        muted = !muted;   // flip between muted and not muted
    }

    // starts the song on its own thread (only the first call does anything)
    static void start() {
        if (started) return;   // if we already started, stop here
        started = true;   // remember we started
        Thread t = new Thread(new Runnable() {   // make a new thread
            public void run() {
                playLoop();   // play the song forever
            }   // end of run
        });   // end of Runnable
        t.setDaemon(true);                                 // so it never keeps the game open after the window closes
        t.start();   // start the thread
    }

    // plays the sparkle sound once (used by the crab's special)
    static void shiny() {
        jingleAt = 0;   // set the sparkle position to 0 so it starts playing
    }

    // turns the base64 text in MusicData back into sound samples
    private static short[] decodeSong() {
        StringBuilder sb = new StringBuilder();   // holds the whole base64 text
        for (String piece : MusicData.DATA) sb.append(piece);   // glue the pieces together
        String text = sb.toString();   // turn it into one string
        byte[] bytes = new byte[text.length() * 3 / 4 + 3];   // array to hold the decoded bytes
        int count = 0, acc = 0, bits = 0;   // count = bytes made, acc = bits waiting, bits = how many bits are waiting
        for (int i = 0; i < text.length(); i++) {          // base64: every 4 letters become 3 bytes
            int v = ABC.indexOf(text.charAt(i));   // find which number (0 to 63) this letter is
            if (v < 0) continue;   // skip letters that are not base64
            acc = (acc << 6) | v;   // add the 6 new bits
            bits += 6;   // we have 6 more bits now
            if (bits >= 8) {   // if we have a full byte
                bits -= 8;   // use up 8 bits
                bytes[count++] = (byte) (acc >> bits);   // save the top 8 bits as a byte
                acc &= (1 << bits) - 1;   // throw away the bits we used
            }
        }
        short[] out = new short[MusicData.SAMPLES];   // array for the finished sound samples
        int pred = 0, index = 0;                           // ADPCM keeps a guess of the next sample and a step size
        for (int i = 0; i < out.length; i++) {
            int b = bytes[i >> 1];   // get the byte that holds this code
            int code = (i & 1) == 0 ? (b & 15) : ((b >> 4) & 15);   // two 4-bit codes per byte
            int step = STEP[index];   // the current step size
            int diff = step >> 3;   // start the change with step divided by 8
            if ((code & 4) != 0) diff += step;   // if bit 4 is set, add the whole step
            if ((code & 2) != 0) diff += step >> 1;   // if bit 2 is set, add half a step
            if ((code & 1) != 0) diff += step >> 2;   // if bit 1 is set, add a quarter step
            if ((code & 8) != 0) pred -= diff; else pred += diff;   // the sign bit (8) says go down or up
            pred = Math.max(-32768, Math.min(32767, pred));   // keep the guess inside the 16 bit range
            index = Math.max(0, Math.min(88, index + INDEX[code & 7]));   // change the step size index but keep it from 0 to 88
            out[i] = (short) pred;   // save this sample
        }
        return out;   // give back the decoded song
    }

    // makes a little rising "ting ting" sound out of sine waves
    private static short[] makeJingle() {
        int[] notes = {72, 76, 79, 84, 88, 91, 96, 91, 88, 84, 79, 84, 88, 96};   // midi note numbers
        short[] out = new short[(int) (3.2 * RATE)];   // 3.2 seconds of room for the sound
        float[] mix = new float[out.length];   // temporary array so notes can overlap
        for (int n = 0; n < notes.length; n++) {   // go through each note
            double freq = 440.0 * Math.pow(2, (notes[n] - 69) / 12.0);   // turn the midi note number into a pitch in Hz (A is 440)
            int start = (int) (n * 0.16 * RATE);           // each note starts a bit after the last one
            for (int k = 0; k < (int) (0.9 * RATE) && start + k < mix.length; k++) {   // play the note for 0.9 seconds, but stop at the end of the array
                double t = k / (double) RATE;   // time in seconds since the note started
                mix[start + k] += (float) (Math.sin(2 * Math.PI * freq * t) * Math.exp(-t * 4.5) * 0.3);   // add a sine wave that fades out over time
            }
        }
        for (int i = 0; i < out.length; i++) out[i] = (short) (mix[i] * 14000);   // turn the mix into 16 bit numbers, louder
        return out;   // give back the jingle
    }

    // the music thread: keeps feeding the sound card, looping the song forever
    private static void playLoop() {
        try {
            short[] song = decodeSong();   // decode the song once
            jingle = makeJingle();   // make the jingle once
            AudioFormat format = new AudioFormat(RATE, 16, 1, true, false);   // 8000 Hz, 16 bit, mono
            SourceDataLine line = AudioSystem.getSourceDataLine(format);   // get the sound line from the computer
            line.open(format, 4096);   // open it with a small buffer
            line.start();   // start playing
            byte[] buffer = new byte[800];   // a small bunch of bytes to send at a time
            int pos = 0;   // pos is where we are in the song
            while (true) {   // loop forever
                for (int i = 0; i < buffer.length; i += 2) {   // each sample is 2 bytes so go by 2
                    int s = muted ? 0 : (int) (song[pos] * 0.5);     // song at half volume
                    int j = jingleAt;   // copy the sparkle position so it can't change mid way
                    if (j >= 0) {                                    // add the sparkle on top if it is playing
                        if (j < jingle.length) {   // if the sparkle is not done yet
                            if (!muted) s += jingle[j];
                            jingleAt = j + 1;   // move the sparkle on to the next sample
                        } else {
                            jingleAt = -1;
                        }   // sparkle is finished so turn it off
                    }
                    s = Math.max(-32768, Math.min(32767, s));   // keep the sound from going too loud
                    buffer[i] = (byte) s;                            // 16 bit little endian: low byte first
                    buffer[i + 1] = (byte) (s >> 8);
                    pos++;   // go to the next sample of the song
                    if (pos >= song.length) pos = 0;                 // back to the start = loop
                }
                line.write(buffer, 0, buffer.length);   // send the bytes to the speakers
            }
        } catch (Throwable t) {
            // no sound available here, so the game just stays quiet
        }
    }
}

// ===================== MusicData.java =====================
/** GENERATED by tools/make_music.py from music/Pokemon.mp3 - do not edit by hand. */
final class MusicData {
    private MusicData() { }

    // how many 8000 Hz samples the clip has
    static final int SAMPLES = 160000;

    // the clip as IMA ADPCM, base64 text (split in pieces because one Java string can only be so long)
    static final String[] DATA = {
        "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"
    };
}
