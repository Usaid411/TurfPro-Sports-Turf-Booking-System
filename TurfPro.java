import javax.swing.*;
import java.awt.*;
import java.io.*;
import java.time.*;
import java.util.Comparator;
import java.util.Iterator;

public class TurfPro extends JFrame {

    //  DATA STRUCTURES (Linked List / FIFO Queue, models) 
    static class Node<T> { T v; Node<T> next; Node(T v) { this.v = v; } }
    static class LList<T> implements Iterable<T> {
        Node<T> head, tail; int size;
        void add(T v) { Node<T> n = new Node<>(v); if (head == null) head = tail = n; else { tail.next = n; tail = n; } size++; }
        T removeFirst() { if (head == null) return null; T v = head.v; head = head.next; if (head == null) tail = null; size--; return v; }
        T peek() { return head == null ? null : head.v; }
        boolean remove(T v) {
            Node<T> p = null, c = head;
            while (c != null) { if (c.v == v) { if (p == null) head = c.next; else p.next = c.next; if (c == tail) tail = p; size--; return true; } p = c; c = c.next; }
            return false;
        }
        public Iterator<T> iterator() { return new Iterator<T>() { Node<T> c = head; public boolean hasNext() { return c != null; } public T next() { T v = c.v; c = c.next; return v; } }; }
    }
    static class Court { int id, price; String name, sport, loc; Court(int i, String n, String s, String l, int p) { id = i; name = n; sport = s; loc = l; price = p; } }
    static class Booking { int id, courtId, hour, hours, amt, used, rating; String user, date, method, status, ref = "-";
        Booking(int i, String u, int c, String d, int h, int hs, String m, int a, String s) { id = i; user = u; courtId = c; date = d; hour = h; hours = hs; method = m; amt = a; status = s; } }
    static class User { String name, email, pass; User(String n, String e, String p) { name = n; email = e; pass = p; } }

    // 2. CONSTANTS & THEME (light: #F5F8FC primary, #1769AA secondary, #64B5F6 accent) 
    static final String[] SPORTS = {"Cricket", "Futsal", "Padel", "Badminton", "Basketball", "Tennis"};
    static final String[] METHODS = {"JazzCash", "Easypaisa", "Card", "NayaPay", "Raast", "Bank Transfer"};
    static final Color DG = new Color(0xF5, 0xF8, 0xFC), LG = DG, TWI = DG, ACC = new Color(0x17, 0x69, 0xAA), ACCENT = new Color(0x64, 0xB5, 0xF6), CARD = Color.WHITE, GOLD = ACC, SEC = ACC,
            G = new Color(0x0D, 0x2F, 0x4F), ICE = DG, TXT = new Color(0x10, 0x24, 0x3B), INK = TXT, WHT = Color.WHITE, MUTED = new Color(0x4A, 0x5E, 0x76), GRN = new Color(0x1E, 0x8E, 0x5A), AMB = new Color(0xB2, 0x6A, 0x00),
            RED = new Color(200, 35, 35), ERR = new Color(0xC6, 0x28, 0x28), HINT = new Color(0x7A, 0x8B, 0xA0), HOVER = new Color(0xE3, 0xEF, 0xFB);
    static final String LOGO = "Modern Sports Courts Triptych.png";

    //  2b. TYPOGRAPHY SCALE (one font family, consistent sizes) 
    static final String FAM = pickFont();
    static String pickFont() {
        java.util.Set<String> have = new java.util.HashSet<>(java.util.Arrays.asList(GraphicsEnvironment.getLocalGraphicsEnvironment().getAvailableFontFamilyNames()));
        for (String f : new String[]{"Segoe UI", "Helvetica Neue", "SF Pro Text", "Roboto", "Ubuntu", "Noto Sans", "Arial"}) if (have.contains(f)) return f;
        return "SansSerif";
    }
    static Font F(int style, int size) { return new Font(FAM, style, size); }
    static Font ratingFont(int size) {
        String[] fonts = {"Segoe UI Symbol", "DejaVu Sans", "Arial Unicode MS", "SansSerif"};
        for (String name : fonts) {
            Font font = new Font(name, Font.BOLD, size);
            if (font.canDisplay('\u2605')) return font;
        }
        return F(Font.BOLD, size);
    }
    static final int BODY = 14, LABEL = 13, CAP = 12, H2 = 18, H1 = 26;

    // 3. APPLICATION STATE 
    LList<Court> courts = new LList<>(); LList<Booking> pending = new LList<>(), history = new LList<>(); LList<User> users = new LList<>();
    int nextCourt = 1, nextBooking = 1; User me;
    CardLayout rootCL = new CardLayout(), custCL = new CardLayout(), adminCL = new CardLayout(); JPanel root = new JPanel(rootCL), custBody = new JPanel(custCL), adminBody = new JPanel(adminCL);
    JLabel hello = new JLabel(), wxBar = new JLabel(" ");
    JTextField searchF = new Field("Search court or area", 12); JComboBox<String> sortBox = new JComboBox<>(new String[]{"Sort by: Default (ID)", "Price: Low to High", "Name: A-Z", "Rating: High to Low"}), sportBox;
    JPanel cardsP = new JPanel(new GridLayout(0, 3, 16, 16)), mineP = vlist(); LocalDate selDate = LocalDate.now(); int selHour = -1;
    JToggleButton[] slotBtns = new JToggleButton[24]; int dur = 1; JComboBox<String> durBox = new JComboBox<>(new String[]{"1 hour", "2 hours", "3 hours", "4 hours"});
    JPanel heatP; JLabel peakL = new JLabel(); JPanel anaP = new JPanel(), pendP = vlist(), cancP = vlist(); JTable courtT = new JTable(), allT = new JTable(), payT = new JTable(); JTextField allSearch = new Field("Court, user or date", 14); int allSort = 0;

    //4. TOAST NOTIFICATIONS (green = success, amber = warning) 
    String tx; float al; int tick; Color tc = GRN;
    final JComponent toast = new JComponent() { public boolean contains(int x, int y) { return false; } protected void paintComponent(Graphics g0) { if (tx == null) return; Graphics2D g = (Graphics2D) g0; g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON); g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
        g.setFont(F(Font.BOLD, BODY)); int w = g.getFontMetrics().stringWidth(tx) + 70, x = (getWidth() - w) / 2, y = getHeight() - 90; g.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, Math.max(0f, Math.min(1f, al))));
        g.setColor(G); g.fillRoundRect(x, y, w, 46, 22, 22); g.setColor(tc); g.setStroke(new BasicStroke(2f)); g.drawRoundRect(x, y, w, 46, 22, 22); g.fillOval(x + 18, y + 18, 10, 10); g.setColor(WHT); g.drawString(tx, x + 40, y + 28); } };
    final javax.swing.Timer tmr = new javax.swing.Timer(30, e -> { if (++tick > 120) al -= 0.06f; if (al <= 0) { tx = null; ((javax.swing.Timer) e.getSource()).stop(); } toast.repaint(); });
    void msg(String s) { msg(s, s.toLowerCase().matches("(?s).*(invalid|already|enter |select|please|cannot|required|booked|past|match).*") ? AMB : GRN); }
    void msg(String s, Color c) { tc = c; tx = s.replace("\n", "  |  "); al = 1; tick = 0; tmr.restart(); toast.repaint(); }

    //  5. IMAGE LOADING 
    static final java.awt.image.BufferedImage IMG = loadImg();
    static java.awt.image.BufferedImage loadImg() {
        java.util.List<File> c = new java.util.ArrayList<>(); c.add(new File(LOGO));
        try { File loc = new File(TurfPro.class.getProtectionDomain().getCodeSource().getLocation().toURI()); if (loc.isDirectory()) c.add(new File(loc, LOGO)); c.add(new File(loc.getParentFile(), LOGO)); } catch (Exception e) { }
        for (File f : c) try { if (f.exists()) return javax.imageio.ImageIO.read(f); } catch (Exception e) { }
        try (java.io.InputStream in = TurfPro.class.getResourceAsStream("/" + LOGO)) { if (in != null) return javax.imageio.ImageIO.read(in); } catch (Exception e) { }
        return null;
    }

    //  6. STARTUP 
    public static void main(String[] a) {
        System.setProperty("awt.useSystemAAFontSettings", "on"); System.setProperty("swing.aatext", "true");
        for (Object k : java.util.Collections.list(UIManager.getDefaults().keys())) if (k.toString().endsWith(".font")) UIManager.put(k, new javax.swing.plaf.FontUIResource(F(Font.PLAIN, BODY)));
        javax.swing.border.Border fb = BorderFactory.createCompoundBorder(BorderFactory.createLineBorder(ACC, 2), BorderFactory.createEmptyBorder(7, 10, 7, 10));
        Object[] kv = {"Label.foreground", TXT, "Panel.background", DG, "OptionPane.background", DG, "OptionPane.messageForeground", TXT, "Viewport.background", DG, "CheckBox.foreground", TXT, "CheckBox.background", DG,
            "TextField.background", Color.WHITE, "TextField.foreground", TXT, "TextField.caretForeground", TXT, "PasswordField.background", Color.WHITE, "PasswordField.foreground", TXT, "PasswordField.caretForeground", TXT,
            "FormattedTextField.background", Color.WHITE, "FormattedTextField.foreground", TXT, "ComboBox.background", Color.WHITE, "ComboBox.foreground", TXT, "ComboBox.selectionBackground", ACCENT, "ComboBox.selectionForeground", TXT,
            "ToggleButton.background", Color.WHITE, "ToggleButton.foreground", TXT, "ToggleButton.select", ACCENT, "Table.background", CARD, "Table.foreground", INK, "Table.gridColor", DG, "Spinner.background", Color.WHITE, "Spinner.foreground", TXT, "ToggleButton.disabledText", HINT, "TextField.border", fb, "PasswordField.border", fb};
        for (int i = 0; i < kv.length; i += 2) UIManager.put(kv[i], kv[i + 1]);
        SwingUtilities.invokeLater(TurfPro::new);
    }
    TurfPro() {
        super("Turf Pro - Court Management System"); load(); seed(); refreshWx(); new javax.swing.Timer(1800000, e -> refreshWx()).start();
        root.add(loginPanel(), "login"); root.add(customerPanel(), "cust"); root.add(adminPanel(), "admin");
        setContentPane(root); setGlassPane(toast); toast.setVisible(true); setMinimumSize(new Dimension(1000, 640)); setSize(1160, 740); setLocationRelativeTo(null); setDefaultCloseOperation(EXIT_ON_CLOSE); setVisible(true);
    }
    void seed() {
        if (courts.size > 0) return;
        Object[][] d = {{"Ball Peak", "Futsal", "PECHS", 4500}, {"FBS", "Futsal", "Korangi", 4000}, {"Gulshan Arena", "Cricket", "Gulshan", 5000}, {"Padel Pro 1", "Padel", "DHA", 5500},
                {"Smash Badminton", "Badminton", "PECHS", 1500}, {"Hoops Court", "Basketball", "Clifton", 2500}, {"Ace Tennis", "Tennis", "DHA", 3000}, {"Urban Turf", "Futsal", "DHA", 5500}, {"Maidan", "Cricket", "Kashmir Road", 4500}};
        for (Object[] x : d) courts.add(new Court(nextCourt++, (String) x[0], (String) x[1], (String) x[2], (Integer) x[3]));
        save();
    }

    //  7. REUSABLE UI COMPONENTS 
    static class RBtn extends JButton {
        Color bg; RBtn(String t, Color bg, Color fg) { super(t); this.bg = bg; setForeground(fg); setContentAreaFilled(false); setBorderPainted(false); setFocusPainted(false);
            setFont(F(Font.BOLD, LABEL)); setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR)); setMargin(new Insets(9, 18, 9, 18)); }
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create(); g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setColor(!isEnabled() ? new Color(0xD5, 0xDE, 0xE9) : getModel().isPressed() ? bg.darker() : getModel().isRollover() ? bg.brighter() : bg); g2.fillRoundRect(0, 0, getWidth(), getHeight(), 14, 14);
            setForeground(!isEnabled() ? HINT : (0.299 * bg.getRed() + 0.587 * bg.getGreen() + 0.114 * bg.getBlue()) > 150 ? TXT : WHT);
            if (isFocusOwner()) { g2.setColor(ACCENT); g2.drawRoundRect(1, 1, getWidth() - 3, getHeight() - 3, 12, 12); } g2.dispose(); super.paintComponent(g);
        }
    }
    static class RP extends JPanel {
        Color c; RP(Color c) { this.c = c; setOpaque(false); }
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create(); g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setColor(c); g2.fillRoundRect(0, 0, getWidth() - 1, getHeight() - 1, 20, 20);
            boolean hot = c == HOVER; g2.setStroke(new BasicStroke(hot ? 2f : 1f)); g2.setColor(hot ? ACCENT : new Color(0x17, 0x69, 0xAA, 60)); g2.drawRoundRect(0, 0, getWidth() - 1, getHeight() - 1, 20, 20); g2.dispose(); super.paintComponent(g);
        }
    }
    static class Field extends JTextField {
        String h; Field(String h, int c) { super(c); this.h = h; setFont(F(Font.PLAIN, BODY)); addFocusListener(new java.awt.event.FocusAdapter() { public void focusGained(java.awt.event.FocusEvent e) { repaint(); } public void focusLost(java.awt.event.FocusEvent e) { repaint(); } }); }
        protected void paintComponent(Graphics g) {
            super.paintComponent(g); Graphics2D g2 = (Graphics2D) g; g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
            if (getText().isEmpty() && !isFocusOwner()) { g2.setColor(HINT); g2.setFont(getFont()); FontMetrics m = g2.getFontMetrics(); g2.drawString(h, getInsets().left, (getHeight() + m.getAscent() - m.getDescent()) / 2); }
            if (isFocusOwner()) { g2.setColor(ACC); g2.setStroke(new BasicStroke(2f)); g2.drawRect(1, 1, getWidth() - 3, getHeight() - 3); }
        }
    }
    static RBtn dbtn(String t) { return new RBtn(t, G, WHT); }
    static RBtn btn(String t) { return new RBtn(t, GOLD, WHT); }
    static JLabel badge(String t, Color bg, Color fg) { JLabel l = new JLabel(t, SwingConstants.CENTER); l.setOpaque(true); l.setBackground(bg); l.setForeground(fg); l.setFont(F(Font.BOLD, LABEL)); l.setBorder(BorderFactory.createEmptyBorder(6, 12, 6, 12)); return l; }
    static JPanel vlist() { JPanel p = new JPanel(); p.setLayout(new BoxLayout(p, BoxLayout.Y_AXIS)); p.setBackground(LG); return p; }
    static JLabel title(String t, Color c) { JLabel l = new JLabel(t); l.setFont(F(Font.BOLD, H1)); l.setForeground(c); l.setBorder(BorderFactory.createEmptyBorder(0, 0, 10, 0)); return l; }
    JLabel sec(String t) { JLabel l = new JLabel(t); l.setFont(F(Font.BOLD, CAP)); l.setForeground(MUTED); l.setBorder(BorderFactory.createEmptyBorder(10, 0, 6, 0)); return l; }
    static JPanel banner(String t, String sub) {
        JPanel p = new JPanel() { protected void paintComponent(Graphics g0) {
            Graphics2D g2 = (Graphics2D) g0; g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON); g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
            g2.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BICUBIC); int w = getWidth(), h = getHeight();
            if (IMG != null) { double sc = Math.max(w / (double) IMG.getWidth(), h / (double) IMG.getHeight()); int iw = (int) Math.ceil(IMG.getWidth() * sc), ih = (int) Math.ceil(IMG.getHeight() * sc); g2.drawImage(IMG, (w - iw) / 2, (h - ih) / 2 - h / 6, iw, ih, null); } else { g2.setColor(G); g2.fillRect(0, 0, w, h); }
            g2.setFont(F(Font.BOLD, 28)); int tw = g2.getFontMetrics().stringWidth(t); g2.setFont(F(Font.PLAIN, BODY)); int sw = g2.getFontMetrics().stringWidth(sub); int pw = Math.max(tw, sw) + 40;
            g2.setColor(new Color(6, 16, 32, 235)); g2.fillRoundRect(18, h - 88, pw, 70, 16, 16); g2.setColor(ACCENT); g2.setStroke(new BasicStroke(1.5f)); g2.drawRoundRect(18, h - 88, pw, 70, 16, 16);
            g2.setFont(F(Font.BOLD, 28)); g2.setColor(WHT); g2.drawString(t, 38, h - 51); g2.setFont(F(Font.PLAIN, BODY)); g2.setColor(ACCENT); g2.drawString(sub, 38, h - 30); } };
        p.setPreferredSize(new Dimension(0, 130)); p.setMaximumSize(new Dimension(Integer.MAX_VALUE, 130)); p.setAlignmentX(0f); return p;
    }
    static JPanel qr(long seed) {
        JPanel q = new JPanel() { protected void paintComponent(Graphics g) {
            super.paintComponent(g); java.util.Random r = new java.util.Random(seed); int n = 21, s = 9; g.setColor(Color.WHITE); g.fillRect(0, 0, 210, 210); g.setColor(TXT);
            for (int i = 0; i < n; i++) for (int j = 0; j < n; j++) { boolean fin = (i < 7 && j < 7) || (i < 7 && j >= n - 7) || (i >= n - 7 && j < 7), on;
                if (fin) { int a = i < 7 ? i : i - (n - 7), c = j < 7 ? j : j - (n - 7); on = a == 0 || a == 6 || c == 0 || c == 6 || (a >= 2 && a <= 4 && c >= 2 && c <= 4); } else on = r.nextBoolean();
                if (on) g.fillRect(10 + j * s, 10 + i * s, s, s); } } };
        q.setPreferredSize(new Dimension(210, 210)); return q;
    }
    boolean yes(String s) { return JOptionPane.showConfirmDialog(this, s, "Confirm", JOptionPane.YES_NO_OPTION) == JOptionPane.YES_OPTION; }
    JPanel row(String html, Component... r) {
        RP p = new RP(CARD); p.setLayout(new BorderLayout(10, 0)); p.setBorder(BorderFactory.createEmptyBorder(12, 16, 12, 16));
        JLabel jl = new JLabel(html); jl.setForeground(INK); p.add(jl); JPanel e = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0)); e.setOpaque(false); for (Component c : r) e.add(c); p.add(e, BorderLayout.EAST);
        p.setMaximumSize(new Dimension(Integer.MAX_VALUE, 84)); return p;
    }
    JScrollPane scroll(JComponent c) { JScrollPane s = new JScrollPane(c); s.setBorder(null); s.getVerticalScrollBar().setUnitIncrement(16); return s; }
    void style(JTable t) { t.setRowHeight(40); t.setShowVerticalLines(false); t.getTableHeader().setBackground(G); t.getTableHeader().setForeground(WHT); t.getTableHeader().setFont(F(Font.BOLD, LABEL)); t.getTableHeader().setPreferredSize(new Dimension(0, 40)); t.setSelectionBackground(ACC); t.setSelectionForeground(WHT); t.setFont(F(Font.PLAIN, BODY));
        t.setDefaultRenderer(Object.class, new javax.swing.table.DefaultTableCellRenderer() { public Component getTableCellRendererComponent(JTable tb, Object v, boolean s, boolean f, int r, int c) {
            super.getTableCellRendererComponent(tb, v, s, f, r, c); String x = String.valueOf(v); setBorder(BorderFactory.createEmptyBorder(0, 12, 0, 12));
            if (!s) { setBackground(r % 2 == 0 ? CARD : new Color(0xF1, 0xF6, 0xFB)); setForeground(x.matches("APPROVED|VERIFIED|PAID") ? GRN : x.matches("PENDING|RECEIVED.*") ? AMB : x.matches("CANCELLED|REJECTED|REFUNDED") ? ERR : INK); } return this; } }); }
    javax.swing.table.DefaultTableModel mdl(String... c) { return new javax.swing.table.DefaultTableModel(c, 0) { public boolean isCellEditable(int r, int k) { return false; } }; }
    JPanel stat(String t, String v, Color c) { RP p = new RP(CARD); p.setLayout(new GridLayout(2, 1)); p.setBorder(BorderFactory.createEmptyBorder(12, 14, 12, 14)); JLabel a = new JLabel(t); a.setFont(F(Font.PLAIN, LABEL)); a.setForeground(MUTED); JLabel b = new JLabel(v); b.setFont(F(Font.BOLD, H2)); b.setToolTipText(v); b.setForeground(c == RED ? ERR : INK); p.add(a); p.add(b); return p; }
    static String tm(int h) { h %= 24; return (h % 12 == 0 ? 12 : h % 12) + ":00 " + (h < 12 ? "AM" : "PM"); }
    static String span(Booking b) { return tm(b.hour) + " - " + tm(b.hour + b.hours) + " (" + b.hours + "h)"; }
    static String pay(Booking b) { return b.status.equals("APPROVED") ? "PAID" : b.status.equals("PENDING") ? "RECEIVED" : "REFUNDED"; }
    String desc(Booking b) { return "<html><b style='font-size:14px'>" + cname(b.courtId) + " - " + b.user + "</b><br><span style='color:#4A5E76;font-size:13px'>" + b.date + " | " + span(b) + " | Rs " + b.amt + " via " + b.method + " | Ref " + b.ref + "</span></html>"; }

    // 8. DATA VALIDATION
    static boolean okName(String s) { return s.matches("[A-Za-z][A-Za-z0-9_ ]{2,19}"); }
    static boolean okMail(String s) { return s.length() <= 60 && s.matches("^[A-Za-z0-9._%+-]+@[A-Za-z0-9-]+(\\.[A-Za-z0-9-]+)*\\.[A-Za-z]{2,}$"); }
    static boolean okPass(String s) { return s.length() >= 6 && s.length() <= 30 && !s.contains(",") && !s.contains(" "); }
    static String clean(String s) { return s.trim().replaceAll("\\s+", " "); }
    String check(String n, String m, String p, String p2) {
        if (!okName(n)) return "Username: 3-20 chars, start with a letter; letters, digits, _ or space only.";
        if (n.equalsIgnoreCase("admin")) return "This username is reserved.";
        if (!okMail(m)) return "Enter a valid email (name@example.com).";
        if (!okPass(p)) return "Password: 6-30 chars, no spaces or commas.";
        if (!p.equals(p2)) return "Passwords do not match.";
        for (User x : users) { if (x.name.equalsIgnoreCase(n)) return "Username already taken."; if (x.email.equalsIgnoreCase(m)) return "Email already registered."; }
        return null;
    }
    static boolean luhn(String d) { int s = 0; boolean alt = false; for (int i = d.length() - 1; i >= 0; i--) { int n = d.charAt(i) - '0'; if (alt) { n *= 2; if (n > 9) n -= 9; } s += n; alt = !alt; } return s % 10 == 0; }
    static boolean valid(String m, String v) { String d = v.replaceAll("\\D", ""); if (m.equals("Card")) return d.length() == 16 && luhn(d); if (m.equals("Bank Transfer") || m.equals("Raast")) return v.trim().length() >= 8; return d.length() == 11 && d.startsWith("03"); }
    static String hint(String m) { return m.equals("Card") ? "Card number (16 digits)" : m.equals("Bank Transfer") || m.equals("Raast") ? "Account / IBAN / Raast ID (min 8 chars)" : "Mobile account number (03XXXXXXXXX)"; }

    //  9. WEATHER (live data from the Open-Meteo REST API, Karachi)
    static volatile int[] RAIN, TEMP; static volatile LocalDate WX_DAY;
    static int[] arr(String j, String k) {
        int i = j.indexOf("\"" + k + "\":["); if (i < 0) return null; int a = j.indexOf('[', i) + 1; String[] v = j.substring(a, j.indexOf(']', a)).split(","); int[] r = new int[v.length];
        for (int n = 0; n < r.length; n++) { String s = v[n].trim(); r[n] = s.equals("null") ? -1 : (int) Math.round(Double.parseDouble(s)); } return r;
    }
    static void fetchRain() {
        try { java.net.HttpURLConnection u = (java.net.HttpURLConnection) new java.net.URL("https://api.open-meteo.com/v1/forecast?latitude=24.86&longitude=67.01&daily=precipitation_probability_max,temperature_2m_max&forecast_days=7&timezone=Asia%2FKarachi").openConnection();
            u.setConnectTimeout(5000); u.setReadTimeout(5000); u.setRequestProperty("User-Agent", "TurfPro/1.0"); if (u.getResponseCode() != 200) return;
            String j = new String(u.getInputStream().readAllBytes(), "UTF-8"); int[] r = arr(j, "precipitation_probability_max"), t = arr(j, "temperature_2m_max"); if (r == null) return; TEMP = t; RAIN = r; WX_DAY = LocalDate.now();
        } catch (Exception e) { } // offline: RAIN stays null / last good data is kept
    }
    void refreshWx() { new Thread(() -> { fetchRain(); SwingUtilities.invokeLater(() -> { if (me != null) refreshCustomer(); }); }).start(); }
    static int idx(LocalDate d) { if (RAIN == null || WX_DAY == null) return -1; long o = d.toEpochDay() - WX_DAY.toEpochDay(); return o >= 0 && o < RAIN.length ? (int) o : -1; }
    static int rain(LocalDate d) { int i = idx(d); return i < 0 ? -1 : RAIN[i]; }          // -1 = unavailable
    static String tp(LocalDate d) { int i = idx(d); return i < 0 || TEMP == null || i >= TEMP.length || TEMP[i] < 0 ? "" : " | " + TEMP[i] + "\u00B0C"; }
    static String rl(LocalDate d) { int r = rain(d); return r < 0 ? "n/a" : r + "%"; }
    static boolean outdoor(Court c) { return c.sport.equals("Cricket") || c.sport.equals("Tennis"); }
    static String wx(Court c, LocalDate d) { if (!outdoor(c)) return " "; int r = rain(d); return r < 0 ? "Weather unavailable (offline)" : (r >= 50 ? "! Rain " + r + "% - free reschedule" : "Weather OK (" + r + "% rain)") + tp(d); }

    // 10. SEARCH, SORT & LOOKUP (Binary Search, Bubble Sort) 
    static <T> void bubble(T[] a, Comparator<T> c) { for (int i = 0; i < a.length - 1; i++) for (int j = 0; j < a.length - 1 - i; j++) if (c.compare(a[j], a[j + 1]) > 0) { T t = a[j]; a[j] = a[j + 1]; a[j + 1] = t; } }
    Court[] courtArr() { Court[] a = new Court[courts.size]; int i = 0; for (Court c : courts) a[i++] = c; return a; }
    Booking[] bookingArr() { Booking[] a = new Booking[history.size + pending.size]; int i = 0; for (Booking b : history) a[i++] = b; for (Booking b : pending) a[i++] = b; return a; }
    Court findCourt(int id) {
        Court[] a = courtArr(); int lo = 0, hi = a.length - 1;
        while (lo <= hi) { int m = (lo + hi) / 2; if (a[m].id == id) return a[m]; if (a[m].id < id) lo = m + 1; else hi = m - 1; }
        return null;
    }
    String cname(int id) { Court c = findCourt(id); return c == null ? "(deleted)" : c.name; }
    boolean booked(int cid, String d, int h, int n) { for (Booking b : history) if (b.status.equals("APPROVED") && b.courtId == cid && b.date.equals(d) && h < b.hour + b.hours && b.hour < h + n) return true; return false; }

    //  11. PRICING, LOYALTY & RATINGS 
    static int rate(Court c, int h) { return h >= 18 && h < 23 ? c.price * 125 / 100 : h >= 6 && h < 12 ? c.price * 80 / 100 : c.price; }
    static int total(Court c, int h, int n) { int t = 0; for (int i = 0; i < n; i++) t += rate(c, h + i); return t; }
    int pts(String u) { int p = 0; for (Booking b : bookingArr()) if (b.user.equals(u)) { if (b.status.equals("APPROVED")) p += b.amt / 100; if (b.status.equals("APPROVED") || b.status.equals("PENDING")) p -= b.used; } return Math.max(0, p); }
    static String tier(int p) { return p >= 150 ? "GOLD" : p >= 50 ? "SILVER" : "BRONZE"; }
    static int disc(int p) { return p >= 150 ? 10 : p >= 50 ? 5 : 0; }
    static int cost(int p) { return p >= 150 ? 150 : p >= 50 ? 50 : 0; }
    double[] rs(int cid) { double s = 0, n = 0; for (Booking b : bookingArr()) if (b.courtId == cid && b.rating > 0) { s += b.rating; n++; } return new double[]{n == 0 ? 0 : s / n, n}; }
    String rc(int cid) {
        double[] r = rs(cid);
        return r[1] == 0 ? "No ratings yet"
                : "\u2605 " + String.format(java.util.Locale.ROOT, "%.1f", r[0]) + " (" + (int) r[1] + ")";
    }

    // 12. LOGIN & REGISTRATION
    JPanel loginPanel() {
        final java.awt.image.BufferedImage img = IMG; final Image[] cache = new Image[1]; final int[] cs = new int[2];
        JPanel left = new JPanel() { protected void paintComponent(Graphics g0) {
            Graphics2D g2 = (Graphics2D) g0; g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON); g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
            g2.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BICUBIC); g2.setRenderingHint(RenderingHints.KEY_RENDERING, RenderingHints.VALUE_RENDER_QUALITY); int w = getWidth(), h = getHeight();
            if (img != null) { double sc = Math.max(w / (double) img.getWidth(), h / (double) img.getHeight()); int iw = (int) Math.ceil(img.getWidth() * sc), ih = (int) Math.ceil(img.getHeight() * sc);
                if (cache[0] == null || cs[0] != iw || cs[1] != ih) { cache[0] = img.getScaledInstance(iw, ih, Image.SCALE_SMOOTH); cs[0] = iw; cs[1] = ih; }
                g2.drawImage(cache[0], (w - iw) / 2, (h - ih) / 2, null); } else { g2.setColor(G); g2.fillRect(0, 0, w, h); }
            String t = "TURF PRO", s = "Elite Court Management System", k = "Cricket  \u2022  Futsal  \u2022  Padel  \u2022  Badminton  \u2022  Tennis";
            g2.setFont(F(Font.BOLD, 46)); int tw = g2.getFontMetrics().stringWidth(t); g2.setFont(F(Font.PLAIN, BODY)); int kw = g2.getFontMetrics().stringWidth(k);
            int pw = Math.max(tw, kw) + 70, ph = 170, px = (w - pw) / 2, py = h - ph - 36, y = py + 68;
            g2.setColor(new Color(6, 16, 32, 235)); g2.fillRoundRect(px, py, pw, ph, 22, 22); g2.setColor(ACCENT); g2.setStroke(new BasicStroke(2f)); g2.drawRoundRect(px, py, pw, ph, 22, 22);
            g2.setFont(F(Font.BOLD, 46)); g2.setColor(WHT); g2.drawString(t, (w - tw) / 2, y);
            g2.setColor(ACCENT); g2.fillRoundRect(w / 2 - 35, y + 14, 70, 4, 4, 4);
            g2.setFont(F(Font.BOLD, H2)); g2.setColor(ACCENT); g2.drawString(s, (w - g2.getFontMetrics().stringWidth(s)) / 2, y + 48);
            g2.setFont(F(Font.PLAIN, BODY)); g2.setColor(WHT); g2.drawString(k, (w - kw) / 2, y + 78); } };
        JPanel right = new JPanel(new GridBagLayout()); right.setBackground(DG);
        RP form = new RP(CARD); form.setLayout(new GridBagLayout()); form.setBorder(BorderFactory.createEmptyBorder(28, 32, 28, 32));
        GridBagConstraints g = new GridBagConstraints(); g.gridx = 0; g.fill = GridBagConstraints.HORIZONTAL; g.weightx = 1; g.insets = new Insets(5, 0, 5, 0);
        Field u = new Field("Username or email", 18); JPasswordField pw = new JPasswordField(18); JCheckBox sh = new JCheckBox("Show password"); sh.setOpaque(false); sh.setForeground(TXT); sh.setFont(F(Font.PLAIN, LABEL)); char ec = pw.getEchoChar(); sh.addActionListener(e -> pw.setEchoChar(sh.isSelected() ? (char) 0 : ec));
        RBtn in = btn("LOGIN"), reg = new RBtn("Create New Account", G, WHT);
        JLabel w = title("Welcome Back", TXT), sub = new JLabel("Sign in to book your court"); sub.setForeground(MUTED); sub.setFont(F(Font.PLAIN, BODY));
        form.add(w, g); form.add(sub, g); form.add(sec("USERNAME / EMAIL"), g); form.add(u, g); form.add(sec("PASSWORD"), g); form.add(pw, g); form.add(sh, g); g.insets = new Insets(12, 0, 5, 0); form.add(in, g); g.insets = new Insets(5, 0, 5, 0); form.add(reg, g);
        right.add(form);
        in.addActionListener(e -> {
            String id = u.getText().trim(), p = new String(pw.getPassword());
            if (id.isEmpty() || p.isEmpty()) { msg("Enter your username/email and password."); return; }
            if (id.equals("admin") && p.equals("admin123")) { refreshAdmin(); rootCL.show(root, "admin"); }
            else { if (!okName(id) && !okMail(id)) { msg("Enter a valid username or email."); return; }
                User f = null; for (User x : users) if ((x.email.equalsIgnoreCase(id) || x.name.equalsIgnoreCase(id)) && x.pass.equals(p)) f = x;
                if (f == null) { msg("Invalid credentials. Create an account first."); return; } me = f; selHour = -1; refreshCustomer(); rootCL.show(root, "cust"); }
            u.setText(""); pw.setText("");
        });
        pw.addActionListener(e -> in.doClick()); u.addActionListener(e -> pw.requestFocus());
        reg.addActionListener(e -> register());
        JPanel p = new JPanel(new GridBagLayout()); GridBagConstraints c = new GridBagConstraints(); c.fill = GridBagConstraints.BOTH; c.weighty = 1; c.weightx = 0.6; p.add(left, c); c.weightx = 0.4; p.add(right, c); return p;
    }
    void register() {
        Field n = new Field("3-20 letters, digits or _", 18), em = new Field("name@example.com", 18); JPasswordField p = new JPasswordField(), p2 = new JPasswordField(); JLabel err = new JLabel(" "); err.setForeground(ERR);
        while (true) {
            if (JOptionPane.showConfirmDialog(this, new Object[]{"Username", n, "Email", em, "Password (min 6 chars)", p, "Confirm password", p2, err}, "Create Account", JOptionPane.OK_CANCEL_OPTION) != JOptionPane.OK_OPTION) return;
            String nm = clean(n.getText()), mail = em.getText().trim().toLowerCase(), ps = new String(p.getPassword()), er = check(nm, mail, ps, new String(p2.getPassword()));
            if (er != null) { err.setText("<html>" + er + "</html>"); continue; }
            users.add(new User(nm, mail, ps)); save(); msg("Account created. Please login."); return;
        }
    }

    //  13. CUSTOMER DASHBOARD 
    JPanel topBar(Component... mid) {
        JPanel b = new JPanel(new BorderLayout()); b.setBackground(G); b.setBorder(BorderFactory.createEmptyBorder(12, 20, 12, 20)); JLabel l = new JLabel("TURF PRO"); l.setForeground(WHT); l.setFont(F(Font.BOLD, 22));
        JPanel m = new JPanel(new FlowLayout(FlowLayout.CENTER, 12, 0)); m.setOpaque(false); for (Component c : mid) m.add(c);
        JPanel r = new JPanel(new FlowLayout(FlowLayout.RIGHT, 10, 0)); r.setOpaque(false); hello.setForeground(WHT); hello.setFont(F(Font.PLAIN, BODY));
        RBtn out = new RBtn("Sign Out", RED, Color.WHITE); out.addActionListener(e -> rootCL.show(root, "login")); r.add(hello); r.add(out);
        b.add(l, BorderLayout.WEST); b.add(m); b.add(r, BorderLayout.EAST); return b;
    }
    JPanel customerPanel() {
        JPanel p = new JPanel(new BorderLayout()); RBtn find = new RBtn("Find a Court", SEC, WHT), mine = new RBtn("My Bookings", CARD, TXT);
        find.addActionListener(e -> { custCL.show(custBody, "find"); find.bg = SEC; mine.bg = CARD; refreshCustomer(); find.repaint(); mine.repaint(); });
        mine.addActionListener(e -> { custCL.show(custBody, "mine"); mine.bg = SEC; find.bg = CARD; refreshCustomer(); find.repaint(); mine.repaint(); });
        p.add(topBar(find, mine), BorderLayout.NORTH);
        JPanel side = new JPanel(); side.setLayout(new BoxLayout(side, BoxLayout.Y_AXIS)); side.setBackground(DG); side.setBorder(BorderFactory.createEmptyBorder(14, 14, 14, 14)); side.setPreferredSize(new Dimension(300, 0));
        String[] sp = new String[SPORTS.length + 1]; sp[0] = "All Sports"; System.arraycopy(SPORTS, 0, sp, 1, SPORTS.length); sportBox = new JComboBox<>(sp);
        side.add(sec("SEARCH & SORT")); side.add(searchF); side.add(Box.createVerticalStrut(6)); side.add(sportBox); side.add(Box.createVerticalStrut(6)); side.add(sortBox);
        searchF.getDocument().addDocumentListener(new javax.swing.event.DocumentListener() { public void insertUpdate(javax.swing.event.DocumentEvent e) { refreshCards(); } public void removeUpdate(javax.swing.event.DocumentEvent e) { refreshCards(); } public void changedUpdate(javax.swing.event.DocumentEvent e) { } });
        sportBox.addActionListener(e -> refreshCards()); sortBox.addActionListener(e -> refreshCards());
        side.add(Box.createVerticalStrut(14)); side.add(sec("SELECT DATE"));
        JPanel dates = new JPanel(new GridLayout(1, 7, 3, 0)); dates.setOpaque(false); ButtonGroup dg = new ButtonGroup();
        for (int i = 0; i < 7; i++) { LocalDate d = LocalDate.now().plusDays(i); JToggleButton t = new JToggleButton("<html><center><span style='font-size:10px'>" + d.getDayOfWeek().toString().substring(0, 3) + "</span><br><b>" + d.getDayOfMonth() + "</b></center></html>", i == 0);
            t.setMargin(new Insets(4, 0, 4, 0)); t.setFocusPainted(false); t.addActionListener(e -> { selDate = d; refreshSlots(); refreshCards(); }); dg.add(t); dates.add(t); }
        side.add(dates); side.add(Box.createVerticalStrut(6)); wxBar.setFont(F(Font.PLAIN, CAP)); side.add(wxBar);
        side.add(Box.createVerticalStrut(10)); side.add(sec("DURATION")); side.add(durBox); durBox.addActionListener(e -> { dur = durBox.getSelectedIndex() + 1; refreshCards(); }); side.add(Box.createVerticalStrut(10)); side.add(sec("START TIME"));
        JPanel slots = new JPanel(new GridLayout(0, 2, 6, 6)); ButtonGroup sg = new ButtonGroup();
        for (int h = 0; h < 24; h++) { final int hh = h; JToggleButton t = new JToggleButton(tm(h)); t.setFont(F(Font.PLAIN, LABEL)); t.setFocusPainted(false); t.addActionListener(e -> { selHour = hh; refreshCards(); }); sg.add(t); slotBtns[h] = t; slots.add(t); }
        JScrollPane ss = scroll(slots); ss.setPreferredSize(new Dimension(260, 300)); side.add(ss);
        JPanel find2 = new JPanel(new BorderLayout()); find2.add(banner("Book Your Court", "Cricket  \u2022  Futsal  \u2022  Padel  \u2022  Badminton  \u2022  Tennis"), BorderLayout.NORTH); find2.add(side, BorderLayout.WEST); cardsP.setBackground(LG); JPanel wrap = new JPanel(new BorderLayout()); wrap.setBackground(LG); wrap.setBorder(BorderFactory.createEmptyBorder(16, 16, 16, 16)); wrap.add(cardsP, BorderLayout.NORTH);
        find2.add(scroll(wrap)); JPanel mw = new JPanel(new BorderLayout()); mw.setBackground(LG); mw.setBorder(BorderFactory.createEmptyBorder(16, 22, 16, 22)); mw.add(title("My Bookings", TXT), BorderLayout.NORTH); mw.add(scroll(mineP));
        custBody.add(find2, "find"); custBody.add(mw, "mine"); p.add(custBody); return p;
    }
    void refreshSlots() {
        boolean today = selDate.equals(LocalDate.now()); int now = LocalTime.now().getHour();
        for (int h = 0; h < 24; h++) { slotBtns[h].setEnabled(!(today && h <= now)); if (!slotBtns[h].isEnabled() && slotBtns[h].isSelected()) selHour = -1; }
        if (selHour < 0) for (JToggleButton b : slotBtns) b.getModel().setSelected(false);
        int r = rain(selDate);
        wxBar.setForeground(r >= 50 ? AMB : MUTED);
        wxBar.setText(r < 0 ? "<html>Weather unavailable - check internet</html>" : "<html>Karachi" + tp(selDate) + " | Rain chance " + r + "%" + (r >= 50 ? " (rain likely)" : "") + "<br><span style='color:#4A5E76'>Live forecast: Open-Meteo</span></html>");
    }
    void refreshCustomer() { hello.setText("Hello, " + me.name + "  |  " + tier(pts(me.name)) + " " + pts(me.name) + " pts"); refreshSlots(); refreshCards(); refreshMine(); }
    void refreshCards() {
        String sp = (String) sportBox.getSelectedItem(), q = searchF.getText().trim().toLowerCase(); Court[] a = courtArr(); int n = 0; Court[] f = new Court[a.length];
        for (Court c : a) if ((sp.equals("All Sports") || c.sport.equals(sp)) && (q.isEmpty() || (c.name + c.loc).toLowerCase().contains(q))) f[n++] = c;
        Court[] r = java.util.Arrays.copyOf(f, n); int s = sortBox.getSelectedIndex();
        if (s == 1) bubble(r, (x, y) -> x.price - y.price); else if (s == 2) bubble(r, (x, y) -> x.name.compareToIgnoreCase(y.name)); else if (s == 3) bubble(r, (x, y) -> Double.compare(rs(y.id)[0], rs(x.id)[0]));
        cardsP.removeAll();
        if (r.length == 0) { JPanel e0 = vlist(); JLabel l0 = new JLabel("No courts match your filters."); RBtn x = btn("Clear filters"); l0.setAlignmentX(0f); x.setAlignmentX(0f);
            x.addActionListener(e -> { searchF.setText(""); sportBox.setSelectedIndex(0); sortBox.setSelectedIndex(0); }); e0.add(l0); e0.add(Box.createVerticalStrut(8)); e0.add(x); cardsP.add(e0); }
        for (Court c : r) cardsP.add(card(c)); for (int i = Math.max(r.length, 1); i < 3; i++) cardsP.add(new JLabel()); cardsP.revalidate(); cardsP.repaint();
    }
    JPanel card(Court c) {
        RP p = new RP(CARD); p.setLayout(new BoxLayout(p, BoxLayout.Y_AXIS)); p.setBorder(BorderFactory.createEmptyBorder(16, 12, 16, 12));
        boolean sel = selHour >= 0, peak = sel && selHour >= 18 && selHour < 23; String d = selDate.toString();
        JLabel n = new JLabel(c.name); n.setFont(F(Font.BOLD, H2)); n.setForeground(INK); JLabel l = new JLabel(c.sport + "  |  " + c.loc); l.setForeground(MUTED); l.setFont(F(Font.PLAIN, BODY));
        JLabel pr = badge(sel ? "Rs " + total(c, selHour, dur) + " / " + dur + "h" : "From Rs " + c.price * 80 / 100 + "/hr", G, WHT);
        JLabel tag = new JLabel(!sel ? "Smart pricing by time of day" : peak ? "PEAK +25%" : selHour >= 6 && selHour < 12 ? "OFF-PEAK -20%" : "STANDARD RATE"); tag.setFont(F(Font.BOLD, CAP)); tag.setForeground(peak ? ERR : sel && selHour >= 6 && selHour < 12 ? GRN : MUTED);
        JLabel rt = new JLabel(rc(c.id)); rt.setForeground(new Color(0xF5, 0xA6, 0x23)); rt.setFont(ratingFont(LABEL)); JLabel wxl = new JLabel(wx(c, selDate)); wxl.setFont(F(Font.PLAIN, CAP)); wxl.setForeground(rain(selDate) >= 50 ? AMB : MUTED);
        for (JComponent x : new JComponent[]{n, l, rt, pr, tag, wxl}) x.setAlignmentX(Component.CENTER_ALIGNMENT);
        p.add(n); p.add(Box.createVerticalStrut(2)); p.add(l); p.add(Box.createVerticalStrut(2)); p.add(rt); p.add(Box.createVerticalStrut(8)); p.add(pr); p.add(Box.createVerticalStrut(2)); p.add(tag); p.add(wxl); p.add(Box.createVerticalStrut(8));
        if (sel && booked(c.id, d, selHour, dur)) {
            JLabel bk = badge("BOOKED", RED, Color.WHITE); bk.setAlignmentX(Component.CENTER_ALIGNMENT); p.add(bk);
            int nf = -1; for (int h = selHour + 1; h + dur <= 24; h++) if (!booked(c.id, d, h, dur)) { nf = h; break; }
            JLabel f = new JLabel(nf < 0 ? "Fully booked today" : "Next free: " + tm(nf)); f.setForeground(MUTED); f.setFont(F(Font.PLAIN, LABEL)); f.setAlignmentX(Component.CENTER_ALIGNMENT); p.add(f);
        } else { RBtn b = sel ? btn("Request Booking") : dbtn("Select a start time first"); b.setToolTipText(sel ? "Open checkout" : "Select a start time first"); b.addActionListener(e -> request(c)); b.setAlignmentX(Component.CENTER_ALIGNMENT); p.add(b); }
        p.addMouseListener(new java.awt.event.MouseAdapter() { public void mouseEntered(java.awt.event.MouseEvent e) { p.c = HOVER; p.repaint(); } public void mouseExited(java.awt.event.MouseEvent e) { p.c = CARD; p.repaint(); } });
        return p;
    }
    void refreshMine() {
        mineP.removeAll(); int pt = pts(me.name);
        mineP.add(row("<html><b style='font-size:14px'>" + tier(pt) + " MEMBER</b> &nbsp; " + pt + " loyalty points<br><span style='color:#4A5E76;font-size:13px'>1 pt per Rs 100. Optional at checkout: Silver costs 50 pts for 5% off, Gold costs 150 pts for 10% off.</span></html>")); mineP.add(Box.createVerticalStrut(10)); boolean any = false;
        for (Booking b : bookingArr()) { if (!b.user.equals(me.name)) continue; any = true; String s = b.status; Color c = s.equals("APPROVED") ? GRN : s.equals("PENDING") ? AMB : ERR;
            JLabel bd = badge(s.equals("PENDING") ? "PENDING APPROVAL" : s + " (" + pay(b) + ")", CARD, c); bd.setBorder(BorderFactory.createCompoundBorder(BorderFactory.createLineBorder(c), BorderFactory.createEmptyBorder(5, 10, 5, 10)));
            if (s.equals("APPROVED") || s.equals("PENDING")) { RBtn x0 = new RBtn("Cancel & Refund", RED, Color.WHITE); x0.addActionListener(e -> { if (askCancel(b)) refreshCustomer(); });
                JPanel x = new JPanel(new FlowLayout(FlowLayout.RIGHT, 6, 0)); x.setOpaque(false); Court cc = findCourt(b.courtId);
                if (cc != null && outdoor(cc) && rain(LocalDate.parse(b.date)) >= 50) { RBtn rw = dbtn("Reschedule (Rain)"); rw.addActionListener(e -> resched(b)); x.add(rw); } x.add(x0);
                if (s.equals("APPROVED")) { RBtn tk = dbtn("E-Ticket"); tk.addActionListener(e -> ticket(b));
                    RBtn rt = dbtn(b.rating > 0 ? "\u2605 " + b.rating + " (change)" : "Rate"); rt.setFont(ratingFont(LABEL)); rt.setToolTipText("Rate this court from 1 to 5");
                    rt.addActionListener(e -> rateIt(b));
                    mineP.add(row(desc(b), bd, tk, rt, x)); } else mineP.add(row(desc(b), bd, x)); } else mineP.add(row(desc(b), bd));
            mineP.add(Box.createVerticalStrut(10)); }
        if (!any) { JLabel l0 = new JLabel("No bookings yet."); RBtn go = btn("Find a Court"); l0.setAlignmentX(0f); go.setAlignmentX(0f); go.addActionListener(e -> custCL.show(custBody, "find")); mineP.add(l0); mineP.add(Box.createVerticalStrut(8)); mineP.add(go); }
        mineP.revalidate(); mineP.repaint();
    }
    void rateIt(Booking b) {
        Object o = JOptionPane.showInputDialog(this, "Rate " + cname(b.courtId) + " (5 = best)", "Rating", JOptionPane.PLAIN_MESSAGE, null, new String[]{"5", "4", "3", "2", "1"}, String.valueOf(b.rating > 0 ? b.rating : 5));
        if (o == null) return; b.rating = Integer.parseInt((String) o); save(); refreshCustomer(); msg("Thanks! You rated " + cname(b.courtId) + " " + b.rating + "/5.");
    }

    //  14. BOOKING, PAYMENT, CANCEL & RESCHEDULE 
    void request(Court c) {
        if (selHour < 0) { msg("Please select a start time first."); return; }
        if (selHour + dur > 24) { msg("Booking cannot go past midnight."); return; }
        String d = selDate.toString(); if (booked(c.id, d, selHour, dur)) { msg("This slot is already BOOKED."); refreshCards(); return; }
        for (Booking b : pending) if (b.user.equals(me.name) && b.courtId == c.id && b.date.equals(d) && b.hour == selHour) { msg("You already requested this slot."); return; }
        if (outdoor(c) && rain(selDate) >= 50 && JOptionPane.showOptionDialog(this, "Rain expected on " + d + " (" + rain(selDate) + "% chance).\nYou can reschedule this booking for free later.", "Weather alert", JOptionPane.DEFAULT_OPTION, JOptionPane.WARNING_MESSAGE, null, new String[]{"Book anyway", "Pick another day"}, "Pick another day") != 0) return;
        int base = total(c, selHour, dur), p = pts(me.name), off = disc(p), cost = cost(p);
        JComboBox<String> mb = new JComboBox<>(METHODS); JSpinner sp = new JSpinner(new SpinnerNumberModel(1, 1, 22, 1)); JLabel per = new JLabel(); per.setForeground(TXT); JSpinner wk = new JSpinner(new SpinnerNumberModel(1, 1, 4, 1));
        JCheckBox ck = new JCheckBox(off > 0 ? "Use " + cost + " pts for " + off + "% off (you have " + p + ")" : "Discount unlocks at 50 pts (you have " + p + ")"); ck.setOpaque(false); ck.setForeground(TXT); ck.setEnabled(off > 0);
        int[] amt = {base};
        Runnable up = () -> { int w = (Integer) wk.getValue(), bk = w >= 4 ? 10 : w >= 2 ? 5 : 0; amt[0] = (ck.isSelected() ? base * (100 - off) / 100 : base) * (100 - bk) / 100; int tot = amt[0] * w, k = (Integer) sp.getValue(); per.setText("Total Rs " + tot + (bk > 0 ? " (" + bk + "% recurring discount)" : "") + " | Each player pays: Rs " + (tot + k - 1) / k); };
        sp.addChangeListener(e -> up.run()); wk.addChangeListener(e -> up.run()); ck.addActionListener(e -> up.run()); up.run();
        Object[] f = {"<html><b>" + c.name + "</b><br>" + d + " | " + tm(selHour) + " - " + tm(selHour + dur) + " (" + dur + "h)<br>Base Rs " + base + "<br><i>Pay by QR. Admin approves once payment is received.</i></html>", ck, "Payment method", mb, "Repeat weekly for (weeks): 2 wks 5% off, 4 wks 10% off", wk, "Split between players", sp, per};
        if (JOptionPane.showConfirmDialog(this, f, "Checkout", JOptionPane.OK_CANCEL_OPTION) != JOptionPane.OK_OPTION) return;
        int W = (Integer) wk.getValue(), T = amt[0] * W;
        for (int i = 0; i < W; i++) if (booked(c.id, selDate.plusWeeks(i).toString(), selHour, dur)) { msg("Slot on " + selDate.plusWeeks(i) + " is already BOOKED."); return; }
        String m = (String) mb.getSelectedItem(), ref = m.substring(0, 2).toUpperCase() + (100000 + new java.util.Random().nextInt(900000));
        int K = (Integer) sp.getValue(), per1 = (T + K - 1) / K; JTextField det = new Field(hint(m), 14); JCheckBox[] pc = new JCheckBox[K]; JPanel tp = new JPanel(); tp.setLayout(new BoxLayout(tp, BoxLayout.Y_AXIS));
        tp.add(new JLabel("<html><b>Pay Rs " + T + " via " + m + "</b> | Ref: " + ref + "</html>")); tp.add(Box.createVerticalStrut(6)); tp.add(qr(nextBooking * 7919L + ref.hashCode())); tp.add(Box.createVerticalStrut(6)); tp.add(new JLabel(hint(m))); tp.add(det); tp.add(Box.createVerticalStrut(6)); tp.add(new JLabel("Share codes - booking confirms when ALL shares are paid:"));
        for (int i = 0; i < K; i++) { pc[i] = new JCheckBox("Player " + (i + 1) + " | code " + ref + "-P" + (i + 1) + " | Rs " + per1 + " | unpaid"); pc[i].setOpaque(false); pc[i].setForeground(TXT); final JCheckBox cb = pc[i]; cb.addActionListener(e -> cb.setText(cb.getText().replaceAll("\\| (un)?paid$", cb.isSelected() ? "| PAID" : "| unpaid"))); tp.add(pc[i]); }
        for (Component z : tp.getComponents()) ((JComponent) z).setAlignmentX(0f);
        while (true) { if (JOptionPane.showOptionDialog(this, tp, m + " Payment", JOptionPane.DEFAULT_OPTION, JOptionPane.PLAIN_MESSAGE, null, new String[]{"Confirm Booking", "Cancel"}, "Confirm Booking") != 0) return;
            if (!valid(m, det.getText())) { JOptionPane.showMessageDialog(this, "Invalid " + hint(m)); continue; } int n = 0; for (JCheckBox x : pc) if (x.isSelected()) n++;
            if (n < K) { JOptionPane.showMessageDialog(this, n + "/" + K + " shares paid. Waiting for all players."); continue; } break; }
        for (int i = 0; i < W; i++) { Booking nb = new Booking(nextBooking++, me.name, c.id, selDate.plusWeeks(i).toString(), selHour, dur, m, amt[0], "PENDING"); nb.ref = ref; nb.used = i == 0 && ck.isSelected() ? cost : 0; pending.add(nb); }
        save(); refreshCustomer(); msg("Payment of Rs " + T + " received (Ref " + ref + ") for " + W + " booking(s). Awaiting admin approval." + (ck.isSelected() ? "\n" + cost + " points deducted." : ""));
    }
    void resched(Booking b) {
        JComboBox<String> dc = new JComboBox<>(); for (int i = 0; i < 7; i++) dc.addItem(LocalDate.now().plusDays(i) + " (rain " + rl(LocalDate.now().plusDays(i)) + ")");
        JSpinner hs = new JSpinner(new SpinnerNumberModel(Math.min(Math.max(b.hour, 6), 24 - b.hours), 0, 24 - b.hours, 1));
        if (JOptionPane.showConfirmDialog(this, new Object[]{"Free reschedule - new date", dc, "Start hour (0-23)", hs}, "Reschedule", JOptionPane.OK_CANCEL_OPTION) != JOptionPane.OK_OPTION) return;
        String nd = ((String) dc.getSelectedItem()).substring(0, 10); int nh = (Integer) hs.getValue();
        if (nd.equals(LocalDate.now().toString()) && nh <= LocalTime.now().getHour()) { msg("Pick a future time."); return; }
        String old = b.status; b.status = "X"; boolean bk = booked(b.courtId, nd, nh, b.hours); b.status = old; if (bk) { msg("That slot is BOOKED."); return; }
        b.date = nd; b.hour = nh; save(); refreshCustomer(); msg("Rescheduled for free to " + nd + " " + tm(nh) + ".");
    }
    void ticket(Booking b) {
        JPanel q = qr(b.id * 7919L + b.courtId * 31L);
        JLabel info = new JLabel("<html><center><b>" + cname(b.courtId) + "</b><br>" + b.date + " | " + span(b) + "<br>Player: " + b.user + " | PAID Rs " + b.amt + "<br><span style='color:#4A5E76'>Show this code at the venue</span></center></html>", SwingConstants.CENTER);
        JPanel p = new JPanel(new BorderLayout(0, 8)); p.add(q); p.add(info, BorderLayout.SOUTH); JOptionPane.showMessageDialog(this, p, "E-Ticket #" + b.id, JOptionPane.PLAIN_MESSAGE);
    }
    void cancel(Booking b) {
        if (b.status.equals("PENDING")) { pending.remove(b); history.add(b); }
        b.status = "CANCELLED"; save();
    }
    boolean askCancel(Booking b) {
        if (!yes("Permanently cancel this booking?\nRs " + b.amt + " will be refunded to " + b.method + "." + (b.used > 0 ? "\n" + b.used + " loyalty points will be returned." : ""))) return false;
        cancel(b); msg("Booking cancelled. Refund of Rs " + b.amt + " issued."); return true;
    }

    //  15. ADMIN DASHBOARD 
    JPanel adminPanel() {
        JPanel p = new JPanel(new BorderLayout()); JPanel nav = new JPanel(); nav.setLayout(new BoxLayout(nav, BoxLayout.Y_AXIS)); nav.setBackground(TWI); nav.setPreferredSize(new Dimension(220, 0)); nav.setBorder(BorderFactory.createEmptyBorder(20, 12, 20, 12));
        JLabel h = new JLabel("<html><center>ADMIN<br>DASHBOARD</center></html>"); h.setForeground(TXT); h.setFont(F(Font.BOLD, 20)); h.setAlignmentX(0.5f); nav.add(h); nav.add(Box.createVerticalStrut(24));
        String[][] pg = {{"Analytics Home", "ana"}, {"Manage Courts", "courts"}, {"Payments", "pay"}, {"Heatmap", "heat"}, {"Pending Requests", "pend"}, {"All Bookings", "all"}, {"Cancel Bookings", "canc"}};
        for (String[] x : pg) { RBtn b = new RBtn(x[0], x == pg[0] ? ACC : CARD, TXT); b.setMaximumSize(new Dimension(Integer.MAX_VALUE, 42));
            b.addActionListener(e -> { for (Component c : nav.getComponents()) if (c instanceof RBtn && ((RBtn) c).bg != RED) ((RBtn) c).bg = CARD; b.bg = ACC; nav.repaint(); refreshAdmin(); adminCL.show(adminBody, x[1]); }); nav.add(b); nav.add(Box.createVerticalStrut(10)); }
        nav.add(Box.createVerticalGlue()); RBtn lo = new RBtn("Logout", RED, Color.WHITE); lo.setMaximumSize(new Dimension(Integer.MAX_VALUE, 42)); lo.addActionListener(e -> rootCL.show(root, "login")); nav.add(lo);
        anaP.setLayout(new BoxLayout(anaP, BoxLayout.Y_AXIS)); anaP.setBackground(LG); anaP.setBorder(BorderFactory.createEmptyBorder(20, 24, 20, 24));
        adminBody.add(anaP, "ana"); adminBody.add(courtsPage(), "courts"); adminBody.add(payPage(), "pay"); adminBody.add(heatPage(), "heat"); adminBody.add(listPage("Pending Requests (payment received)", TXT, pendP), "pend"); adminBody.add(allPage(), "all"); adminBody.add(listPage("Cancellation Mode", ERR, cancP), "canc");
        p.add(nav, BorderLayout.WEST); p.add(adminBody); return p;
    }
    JPanel listPage(String t, Color c, JPanel list) { JPanel p = new JPanel(new BorderLayout()); p.setBackground(LG); p.setBorder(BorderFactory.createEmptyBorder(20, 24, 20, 24)); p.add(title(t, c), BorderLayout.NORTH); p.add(scroll(list)); return p; }
    JPanel courtsPage() {
        JPanel p = new JPanel(new BorderLayout(0, 10)); p.setBackground(LG); p.setBorder(BorderFactory.createEmptyBorder(20, 24, 20, 24)); JPanel top = new JPanel(new BorderLayout()); top.setOpaque(false); top.add(title("Manage Courts", TXT), BorderLayout.WEST);
        JPanel bs = new JPanel(); bs.setOpaque(false); RBtn add = btn("+ New Court"), del = new RBtn("Delete Court", RED, Color.WHITE); bs.add(add); bs.add(del); top.add(bs, BorderLayout.EAST);
        add.addActionListener(e -> {
            JTextField n = new Field("Court name", 14), l = new Field("Area", 14), pr = new Field("e.g. 4500", 14); JComboBox<String> s = new JComboBox<>(SPORTS);
            if (JOptionPane.showConfirmDialog(this, new Object[]{"Name", n, "Sport", s, "Location", l, "Price per hour", pr}, "New Court", JOptionPane.OK_CANCEL_OPTION) != JOptionPane.OK_OPTION) return;
            String nm = clean(n.getText()).replace(",", ""), lc = clean(l.getText()).replace(",", "");
            if (nm.isEmpty() || lc.isEmpty()) { msg("Name and location are required."); return; }
            try { int pv = Integer.parseInt(pr.getText().trim()); if (pv <= 0 || pv > 100000) throw new NumberFormatException(); courts.add(new Court(nextCourt++, nm, (String) s.getSelectedItem(), lc, pv)); save(); refreshAdmin(); } catch (NumberFormatException x) { msg("Enter a valid price (1-100000)."); }
        });
        del.addActionListener(e -> { int r = courtT.getSelectedRow(); if (r < 0) { msg("Select a court."); return; } Court c = findCourt(Integer.parseInt((String) courtT.getValueAt(r, 0)));
            if (c != null && yes("Delete " + c.name + "?")) { courts.remove(c); save(); refreshAdmin(); } });
        style(courtT); p.add(top, BorderLayout.NORTH); p.add(new JScrollPane(courtT)); return p;
    }
    JPanel payPage() {
        JPanel p = new JPanel(new BorderLayout(0, 10)); p.setBackground(LG); p.setBorder(BorderFactory.createEmptyBorder(20, 24, 20, 24));
        p.add(title("Incoming Payments", TXT), BorderLayout.NORTH); style(payT); p.add(new JScrollPane(payT)); return p;
    }
    int[][] occ() { int[][] o = new int[7][24]; LocalDate t = LocalDate.now(); for (Booking b : history) if (b.status.equals("APPROVED")) for (int d = 0; d < 7; d++) if (b.date.equals(t.plusDays(d).toString())) for (int h = b.hour; h < b.hour + b.hours && h < 24; h++) o[d][h]++; return o; }
    JPanel heatPage() {
        heatP = new JPanel() { protected void paintComponent(Graphics g0) { Graphics2D g = (Graphics2D) g0; g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON); g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON); g.setColor(DG); g.fillRect(0, 0, getWidth(), getHeight());
            int[][] o = occ(); int lw = 80, tp = 26, cw = (getWidth() - lw) / 24, ch = (getHeight() - tp) / 7, mx = Math.max(1, courts.size); LocalDate t = LocalDate.now(); g.setFont(F(Font.PLAIN, CAP));
            for (int h = 0; h < 24; h++) { g.setColor(TXT); g.drawString("" + h, lw + h * cw + 2, 18); }
            for (int d = 0; d < 7; d++) { LocalDate x = t.plusDays(d); g.setColor(TXT); g.drawString(x.getDayOfWeek().toString().substring(0, 3) + " " + x.getDayOfMonth(), 6, tp + d * ch + ch / 2 + 4);
                for (int h = 0; h < 24; h++) { float f = Math.min(1f, o[d][h] / (float) mx); g.setColor(new Color((int) (0xE3 + f * (0x17 - 0xE3)), (int) (0xEF + f * (0x69 - 0xEF)), (int) (0xFB + f * (0xAA - 0xFB)))); g.fillRoundRect(lw + h * cw + 1, tp + d * ch + 1, cw - 2, ch - 2, 6, 6); } } } };
        peakL.setFont(F(Font.PLAIN, LABEL));
        JPanel p = new JPanel(new BorderLayout(0, 10)); p.setBackground(LG); p.setBorder(BorderFactory.createEmptyBorder(20, 24, 20, 24)); p.add(title("Availability Heatmap", TXT), BorderLayout.NORTH); p.add(heatP); p.add(peakL, BorderLayout.SOUTH); return p;
    }
    JPanel allPage() {
        JPanel p = new JPanel(new BorderLayout(0, 10)); p.setBackground(LG); p.setBorder(BorderFactory.createEmptyBorder(20, 24, 20, 24)); JPanel top = new JPanel(new BorderLayout()); top.setOpaque(false); top.add(title("All Bookings", TXT), BorderLayout.WEST);
        JPanel bs = new JPanel(); bs.setOpaque(false); RBtn s = btn("Search"), sn = btn("Sort Name"), sd = btn("Sort Date"); bs.add(allSearch); bs.add(s); bs.add(sn); bs.add(sd); top.add(bs, BorderLayout.EAST);
        s.addActionListener(e -> refreshAll()); allSearch.addActionListener(e -> refreshAll()); sn.addActionListener(e -> { allSort = 1; refreshAll(); }); sd.addActionListener(e -> { allSort = 2; refreshAll(); }); style(allT);
        p.add(top, BorderLayout.NORTH); p.add(new JScrollPane(allT)); return p;
    }
    void refreshAll() {
        String q = allSearch.getText().trim().toLowerCase(); Booking[] a = bookingArr(); int n = 0; Booking[] f = new Booking[a.length];
        for (Booking b : a) if (q.isEmpty() || (cname(b.courtId) + b.user + b.date).toLowerCase().contains(q)) f[n++] = b;
        Booking[] r = java.util.Arrays.copyOf(f, n);
        if (allSort == 1) bubble(r, (x, y) -> cname(x.courtId).compareToIgnoreCase(cname(y.courtId))); else if (allSort == 2) bubble(r, (x, y) -> { int c = x.date.compareTo(y.date); return c != 0 ? c : x.hour - y.hour; });
        javax.swing.table.DefaultTableModel m = mdl("ID", "Court Name", "Customer", "Date", "Time Slot", "Amount", "Status", "Payment");
        for (Booking b : r) m.addRow(new Object[]{String.format("%02d", b.id), cname(b.courtId), b.user, b.date, span(b), b.amt, b.status, pay(b)}); allT.setModel(m);
    }
    void refreshAdmin() {
        int rev = 0, ap = 0, ref = 0; int[] cnt = new int[nextCourt + 1];
        for (Booking b : history) { if (b.status.equals("APPROVED")) { rev += b.amt; ap++; if (b.courtId < cnt.length) cnt[b.courtId]++; } else if (b.status.equals("CANCELLED") || b.status.equals("REJECTED")) ref += b.amt; }
        String pop = "-"; int best = 0; for (Court c : courts) if (cnt[c.id] > best) { best = cnt[c.id]; pop = c.name; }
        anaP.removeAll(); anaP.add(banner("Admin Dashboard", "Live bookings, revenue and court activity")); anaP.add(Box.createVerticalStrut(12)); anaP.add(title("Analytics Overview", TXT)); anaP.add(Box.createVerticalStrut(10)); JPanel g = new JPanel(new GridLayout(1, 5, 12, 0)); g.setOpaque(false); g.setMaximumSize(new Dimension(Integer.MAX_VALUE, 100));
        g.add(stat("Total Revenue", "Rs " + rev, GRN)); g.add(stat("Total Bookings", "" + ap, TXT)); g.add(stat("Most Popular", pop, TXT)); g.add(stat("Pending", "" + pending.size, TXT)); g.add(stat("Refunded", "Rs " + ref, RED));
        anaP.add(g); anaP.add(Box.createVerticalStrut(16)); JLabel ct = new JLabel("Revenue by Sport"); ct.setFont(F(Font.BOLD, H2)); anaP.add(ct); anaP.add(Box.createVerticalStrut(8));
        final int[] rs = new int[SPORTS.length]; for (Booking b : history) if (b.status.equals("APPROVED")) { Court cc = findCourt(b.courtId); if (cc != null) for (int i = 0; i < SPORTS.length; i++) if (SPORTS[i].equals(cc.sport)) rs[i] += b.amt; }
        JPanel ch = new JPanel() { protected void paintComponent(Graphics g2) { Graphics2D gr = (Graphics2D) g2; gr.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON); gr.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON); gr.setColor(CARD); gr.fillRoundRect(0, 0, getWidth(), getHeight(), 20, 20); gr.setFont(F(Font.PLAIN, LABEL));
            int mx = 1; for (int v : rs) mx = Math.max(mx, v); int w = getWidth() / SPORTS.length;
            for (int i = 0; i < SPORTS.length; i++) { int bh = (int) ((getHeight() - 70) * (rs[i] / (double) mx)); gr.setColor(i % 2 == 0 ? ACC : ACCENT); gr.fillRoundRect(i * w + w / 4, getHeight() - 30 - bh, w / 2, bh, 12, 12); gr.setColor(INK); gr.drawString(SPORTS[i], i * w + w / 4, getHeight() - 12); gr.drawString("Rs " + rs[i], i * w + w / 4, getHeight() - 36 - bh); } } };
        ch.setOpaque(false); ch.setPreferredSize(new Dimension(600, 260)); ch.setMaximumSize(new Dimension(Integer.MAX_VALUE, 280)); anaP.add(ch); anaP.add(Box.createVerticalGlue()); for (Component x : anaP.getComponents()) ((JComponent) x).setAlignmentX(0f); anaP.revalidate(); anaP.repaint();
        javax.swing.table.DefaultTableModel m = mdl("Court ID", "Name", "Sport", "Location", "Price / Hr"); for (Court c : courts) m.addRow(new Object[]{String.format("%02d", c.id), c.name, c.sport, c.loc, c.price}); courtT.setModel(m);
        javax.swing.table.DefaultTableModel pm = mdl("Booking", "Customer", "Court", "Method", "Amount", "Reference", "Points Used", "Status");
        for (Booking b : bookingArr()) pm.addRow(new Object[]{String.format("%02d", b.id), b.user, cname(b.courtId), b.method, "Rs " + b.amt, b.ref, b.used, b.status.equals("PENDING") ? "RECEIVED - AWAITING APPROVAL" : b.status.equals("APPROVED") ? "VERIFIED" : "REFUNDED"}); payT.setModel(pm);
        int[] hs = new int[24]; for (int[] r : occ()) for (int h = 0; h < 24; h++) hs[h] += r[h]; StringBuilder sb = new StringBuilder("<html>Lighter = free, darker = busier. Peak hours: "); boolean[] u = new boolean[24];
        for (int k = 0; k < 3; k++) { int bh = -1; for (int h = 0; h < 24; h++) if (!u[h] && hs[h] > 0 && (bh < 0 || hs[h] > hs[bh])) bh = h; if (bh < 0) break; u[bh] = true; sb.append(k > 0 ? ", " : "").append(tm(bh)).append(" (").append(hs[bh]).append(")"); }
        if (sb.toString().endsWith(": ")) sb.append("none yet"); peakL.setText(sb + "</html>"); heatP.repaint();
        pendP.removeAll(); boolean first = true;
        for (Booking b : pending) { RBtn ok = new RBtn("Approve", new Color(0x1F, 0x8A, 0x5B), Color.WHITE), no = new RBtn("Reject", RED, Color.WHITE); ok.setEnabled(first); no.setEnabled(first); String tt = first ? null : "Handle earlier requests first (FIFO queue)"; ok.setToolTipText(tt); no.setToolTipText(tt); first = false; ok.addActionListener(e -> process(true)); no.addActionListener(e -> process(false)); pendP.add(row(desc(b), ok, no)); pendP.add(Box.createVerticalStrut(10)); }
        if (pending.size == 0) pendP.add(new JLabel("No pending requests."));
        cancP.removeAll(); for (Booking b : bookingArr()) if (b.status.equals("APPROVED") || b.status.equals("PENDING")) { RBtn x = new RBtn("Cancel Booking", RED, Color.WHITE); x.addActionListener(e -> { if (askCancel(b)) refreshAdmin(); }); cancP.add(row(desc(b), x)); cancP.add(Box.createVerticalStrut(10)); }
        pendP.revalidate(); pendP.repaint(); cancP.revalidate(); cancP.repaint(); refreshAll();
    }
    void process(boolean ok) {
        Booking b = pending.removeFirst(); if (b == null) return;
        if (ok && booked(b.courtId, b.date, b.hour, b.hours)) { ok = false; msg("Slot already BOOKED - request #" + b.id + " rejected and payment refunded."); }
        b.status = ok ? "APPROVED" : "REJECTED"; history.add(b); save(); refreshAdmin();
    }

    //  16. CSV PERSISTENCE 
    void save() {
        try (PrintWriter w = new PrintWriter("users.csv")) { for (User u : users) w.println(u.name + "," + u.email + "," + u.pass); } catch (IOException e) { }
        try (PrintWriter w = new PrintWriter("courts.csv")) { for (Court c : courts) w.println(c.id + "," + c.name + "," + c.sport + "," + c.loc + "," + c.price); } catch (IOException e) { }
        try (PrintWriter w = new PrintWriter("bookings.csv")) { for (Booking b : bookingArr()) w.println(b.id + "," + b.user + "," + b.courtId + "," + b.date + "," + b.hour + "," + b.hours + "," + b.method + "," + b.amt + "," + b.status + "," + b.used + "," + b.ref + "," + b.rating); } catch (IOException e) { }
    }
    void load() {
        try (BufferedReader r = new BufferedReader(new FileReader("users.csv"))) { String l; while ((l = r.readLine()) != null) { try { String[] s = l.split(","); if (s.length >= 3) users.add(new User(s[0], s[1], s[2])); } catch (Exception x) { } } } catch (Exception e) { }
        try (BufferedReader r = new BufferedReader(new FileReader("courts.csv"))) { String l; while ((l = r.readLine()) != null) { try { String[] s = l.split(","); int id = Integer.parseInt(s[0]); courts.add(new Court(id, s[1], s[2], s[3], Integer.parseInt(s[4]))); nextCourt = Math.max(nextCourt, id + 1); } catch (Exception x) { } } } catch (Exception e) { }
        try (BufferedReader r = new BufferedReader(new FileReader("bookings.csv"))) { String l; while ((l = r.readLine()) != null) { try { String[] s = l.split(","); int id = Integer.parseInt(s[0]);
            Booking b = new Booking(id, s[1], Integer.parseInt(s[2]), s[3], Integer.parseInt(s[4]), Integer.parseInt(s[5]), s[6], Integer.parseInt(s[7]), s[8]); if (s.length > 10) { b.used = Integer.parseInt(s[9]); b.ref = s[10]; } if (s.length > 11) b.rating = Integer.parseInt(s[11]); if (b.status.equals("PENDING")) pending.add(b); else history.add(b); nextBooking = Math.max(nextBooking, id + 1); } catch (Exception x) { } } } catch (Exception e) { }
    }
}