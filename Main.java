/*
2410110572 Lakshminarayan Siddarth Chunduri
GA2: WackAMole.
*/

/*
evrything in one file as packages unavble to be read by java/vs code (?)
*/



import java.awt.*;
import java.io.*;
import java.util.*;
import java.util.List;
import java.util.concurrent.atomic.AtomicBoolean;
import javax.swing.*;

class occ {
    protected boolean v = true;
    protected int t;
    occ(int tt) { t = tt; }
    boolean vis() { return v && t > 0; }
    void tick() { if(t > 0) t--; if(t <= 0) v = false; }
    void hide() { v = false; t = 0; }
    int whack() { hide(); return 0; }
    String txt() { return ""; }
    String type() { return ""; }
}

class mol extends occ implements Serializable {
    private int s;
    mol(int tt, int ss) { super(tt); s = ss; }
    int whack() { hide(); return s; }
    String txt() { return "😋"; }
    String type() { return "mole"; }
}

class bmb extends occ implements Serializable {
    private int p;
    bmb(int tt, int pp) { super(tt); p = pp; }
    int whack() { hide(); return -Math.abs(p); }
    String txt() { return "💣"; }
    String type() { return "bomb"; }
}

class bns extends occ implements Serializable {
    private int b;
    bns(int tt, int bb) { super(tt); b = bb; }
    int whack() { hide(); return b; }
    String txt() { return "✨"; }
    String type() { return "bonus"; }
}

class hse extends Exception {
    hse(String s) { super(s); }
    hse(String s, Throwable t) { super(s, t); }
}

class ps implements Serializable {
    private final String n;
    private final int sc;
    ps(String name, int s) { n = name; sc = s; }
    String name() { return n; }
    int score() { return sc; }
    public String toString() { return n + " : " + sc; }
}

class hsm {
    private final File f;
    hsm(String fn) { f = new File(fn); }

    synchronized void save(List<ps> list) throws hse {
        try (ObjectOutputStream o = new ObjectOutputStream(new FileOutputStream(f))) {
            o.writeObject(list);
        } catch(Exception e) { throw new hse("save fail", e); }
    }

    @SuppressWarnings("unchecked")
    synchronized List<ps> load() throws hse {
        if(!f.exists()) return new ArrayList<>();
        try (ObjectInputStream o = new ObjectInputStream(new FileInputStream(f))) {
            return (List<ps>) o.readObject();
        } catch(Exception e) { throw new hse("load fail", e); }
    }
}

class ge {
    private final gamepanel p;
    private final occ[] arr;
    private final AtomicBoolean run = new AtomicBoolean(false);
    private final Random r = new Random();
    private int delay = 500;
    private int chance = 30;

    ge(gamepanel gp, int holes) {
        p = gp;
        arr = new occ[holes];
    }

    synchronized occ get(int i) { return arr[i]; }
    synchronized void setAt(int i, occ o) { arr[i] = o; }

    void start() { run.set(true); new Thread(this::loop).start(); }
    void stop() { run.set(false); }

    private void loop() {
        while(run.get()) {
            try {
                tickAll();
                spawn();
                SwingUtilities.invokeLater(() -> p.refresh());
                Thread.sleep(delay);
            } catch(Exception e) { run.set(false); }
        }
    }

    private synchronized void tickAll() {
        for(int i = 0; i < arr.length; i++) {
            if(arr[i] != null) {
                arr[i].tick();
                if(!arr[i].vis()) arr[i] = null;
            }
        }
    }

    private synchronized void spawn() {
        for(int i = 0; i < arr.length; i++) {
            if(arr[i] == null && r.nextInt(100) < chance) {
                arr[i] = mk();
            }
        }
    }

    private occ mk() {
        int p = r.nextInt(100);
        if(p < 65) return new mol(8,10);
        if(p < 85) return new bns(6,25);
        return new bmb(5,50);
    }
}

class gamepanel extends JPanel {
    int rows = 3, cols = 4;
    JButton[] btn;
    ge engine;
    int score = 0, time = 60;
    javax.swing.Timer tmr;
    hsm mgr = new hsm("scores.dat");

    JLabel hl, sl, tl;

    Color bg = Color.decode("#0F2526");
    Color cyan = Color.decode("#00f5ff");
    Color pink = Color.decode("#ff6ec7");
    Color yellow = Color.decode("#ffd700");

    Font tf = new Font("ms gothic", Font.BOLD, 18);
    Font emojiFont = new Font("segoe ui emoji", Font.PLAIN, 48);

    gamepanel() {
        setLayout(new BorderLayout());
        setBackground(bg);

        JPanel top = new JPanel(new FlowLayout(FlowLayout.LEFT, 20, 10));
        top.setBackground(bg);

        hl = new JLabel("high: --- (0)");
        hl.setForeground(yellow);
        hl.setFont(tf);

        sl = new JLabel("score: 0");
        sl.setForeground(cyan);
        sl.setFont(tf);

        tl = new JLabel("time: 60");
        tl.setForeground(pink);
        tl.setFont(tf);

        top.add(hl);
        top.add(sl);
        top.add(tl);
        add(top, BorderLayout.NORTH);

        try {
            List<ps> l = mgr.load();
            if(!l.isEmpty()) {
                l.sort((a,b)->Integer.compare(b.score(),a.score()));
                ps best = l.get(0);
                hl.setText("high: " + best.name() + " (" + best.score() + ")");
            }
        } catch(Exception ignored) {}

        JPanel wrap = new JPanel(new GridBagLayout());
        wrap.setBackground(bg);

        JPanel grid = new JPanel(new GridLayout(rows, cols, 12, 12));
        grid.setBackground(bg);

        btn = new JButton[rows*cols];

        for(int i = 0; i < btn.length; i++) {
            JButton b = new JButton("");
            b.setFont(emojiFont);
            b.setBackground(new Color(25,45,48));
            b.setForeground(Color.white);
            b.setFocusPainted(false);
            b.setBorder(BorderFactory.createLineBorder(Color.black, 3));

            final int idx = i;

            b.addActionListener(e -> {
                occ o = engine.get(idx);
                if(o != null && o.vis()) {
                    score += o.whack();
                    sl.setText("score: " + score);
                    engine.setAt(idx, null);
                    refresh();
                }
            });

            btn[i] = b;
            grid.add(b);
        }

        wrap.add(grid);
        add(wrap, BorderLayout.CENTER);

        JPanel bot = new JPanel(new FlowLayout(FlowLayout.CENTER, 15, 10));
        bot.setBackground(bg);

        JButton stop = new JButton("stop");
        stop.setFont(new Font("ms gothic", Font.BOLD, 20));
        stop.setBackground(Color.decode("#9ffff0"));
        stop.setBorder(BorderFactory.createLineBorder(Color.black, 3));
        stop.setFocusPainted(false);

        stop.addActionListener(e -> {
            engine.stop();
            stopTimer();
            gameOver();
        });

        bot.add(stop);
        add(bot, BorderLayout.SOUTH);
    }

    void startGame() {
        score = 0;
        sl.setText("score: 0");
        time = 60;
        tl.setText("time: 60");

        engine = new ge(this, rows*cols);
        engine.start();
        startTimer();
    }

    void startTimer() {
        if(tmr != null) tmr.stop();
        tmr = new javax.swing.Timer(1000, e -> {
            time--;
            tl.setText("time: " + time);
            if(time <= 0) {
                engine.stop();
                tmr.stop();
                gameOver();
            }
        });
        tmr.start();
    }

    void stopTimer() {
        if(tmr != null) tmr.stop();
    }

    void refresh() {
        for(int i = 0; i < btn.length; i++) {
            occ o = engine.get(i);
            JButton b = btn[i];

            if(o != null && o.vis()) {
                b.setEnabled(true);
                b.setText(o.txt());
                b.setFont(emojiFont);

                if(o.type().equals("bomb")) {
                    b.setBackground(new Color(60,20,20));
                    b.setForeground(Color.pink);
                }
                else if(o.type().equals("bonus")) {
                    b.setBackground(new Color(30,50,30));
                    b.setForeground(Color.yellow);
                }
                else {
                    b.setBackground(new Color(35,55,60));
                    b.setForeground(Color.cyan);
                }
            }
            else {
                b.setEnabled(false);
                b.setText("");
                b.setBackground(new Color(25,45,48));
            }
        }
    }

    void gameOver() {
        String name = JOptionPane.showInputDialog(this, "game over! enter name:");
        if(name == null || name.trim().isEmpty()) name = "player";

        List<ps> l = new ArrayList<>();
        try { l = mgr.load(); } catch(Exception ignored) {}

        l.add(new ps(name, score));

        try {
            mgr.save(l);
            l.sort((a,b)->Integer.compare(b.score(),a.score()));
            ps best = l.get(0);
            hl.setText("high: " + best.name() + " (" + best.score() + ")");
        } catch(Exception ignored) {}

        JOptionPane.showMessageDialog(this, "your score: " + score);
        Main.switchCard("menu");
    }

    void showLeaderboard() {
        List<ps> l;
        try { l = mgr.load(); }
        catch(Exception e) { l = new ArrayList<>(); }

        l.sort((a,b)->Integer.compare(b.score(),a.score()));

        StringBuilder sb = new StringBuilder("leaderboard\n\n");

        if(l.isEmpty()) sb.append("no scores yet.");
        else {
            for(int i = 0; i < l.size(); i++)
                sb.append(String.format("%2d. %-15s %5d\n",
                    i+1, l.get(i).name(), l.get(i).score()));
        }

        JTextArea a = new JTextArea(sb.toString());
        a.setEditable(false);
        a.setBackground(bg);
        a.setForeground(Color.white);
        a.setFont(new Font("ms gothic", Font.PLAIN, 16));

        JScrollPane pane = new JScrollPane(a);
        pane.setPreferredSize(new Dimension(350,450));

        JOptionPane.showMessageDialog(this, pane, "leaderboard", JOptionPane.PLAIN_MESSAGE);
    }
}

class countdownpanel extends JPanel {
    JLabel text;
    Color bg = Color.decode("#0F2526");
    int count = 5;

    countdownpanel() {
        setLayout(new GridBagLayout());
        setBackground(bg);

        text = new JLabel("starting...");
        text.setForeground(Color.white);
        text.setFont(new Font("ms gothic", Font.BOLD, 30));
        add(text);
    }

    void start() {
        count = 5;
        text.setText("starting...");

        javax.swing.Timer timer = new javax.swing.Timer(1000, e -> {
            if(count > 0) {
                text.setText(count + "...");
                count--;
            } else if(count == 0) {
                text.setText("go!");
                count--;
            } else {
                ((javax.swing.Timer)e.getSource()).stop();
                Main.startGame();
            }
        });
        timer.start();
    }
}

class menupanel extends JPanel {
    Color bg = Color.decode("#0F2526");
    Color cyan = Color.decode("#00f5ff");

    menupanel() {
        setLayout(new BorderLayout());
        setBackground(bg);

        JLabel title = new JLabel("whack · a · mole", SwingConstants.CENTER);
        title.setFont(new Font("ms gothic", Font.BOLD, 38));
        title.setForeground(cyan);
        title.setBorder(BorderFactory.createEmptyBorder(40,0,20,0));
        add(title, BorderLayout.NORTH);

        JPanel center = new JPanel(new GridLayout(3,1,0,15));
        center.setBorder(BorderFactory.createEmptyBorder(10,180,10,180));
        center.setBackground(bg);

        JButton play = neon("play");
        JButton board = neon("leaderboard");
        JButton quit = neon("quit");

        play.addActionListener(e -> Main.switchToCountdown());
        board.addActionListener(e -> Main.game.showLeaderboard());
        quit.addActionListener(e -> System.exit(0));

        center.add(play);
        center.add(board);
        center.add(quit);

        add(center);
    }

    JButton neon(String s) {
        JButton b = new JButton(s);
        b.setFont(new Font("ms gothic", Font.BOLD, 26));
        b.setBackground(Color.decode("#9ffff0"));
        b.setBorder(BorderFactory.createLineBorder(Color.black,3));
        b.setFocusPainted(false);
        return b;
    }
}

public class Main {
    static JFrame frame;
    static CardLayout cards;
    static JPanel container;

    static menupanel menu;
    static countdownpanel countdown;
    static gamepanel game;

    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> {
            frame = new JFrame("whack-a-mole");
            frame.setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
            frame.setSize(760,560);
            frame.setLocationRelativeTo(null);

            try { frame.setIconImage(new ImageIcon("image.png").getImage()); } catch(Exception ignored) {}

            cards = new CardLayout();
            container = new JPanel(cards);

            menu = new menupanel();
            countdown = new countdownpanel();
            game = new gamepanel();

            container.add(menu, "menu");
            container.add(countdown, "countdown");
            container.add(game, "game");

            frame.add(container);
            frame.setVisible(true);

            switchCard("menu");
        });
    }

    static void switchCard(String n) {
        cards.show(container, n);
    }

    static void switchToCountdown() {
        switchCard("countdown");
        countdown.start();
    }

    static void startGame() {
        switchCard("game");
        game.startGame();
    }
}