package com.onioncalendar.view;

import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JPanel;
import java.awt.BorderLayout;
import java.awt.CardLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import javax.swing.Icon;
import java.util.LinkedHashMap;
import java.util.Map;

/** 메인 창. 상단 메뉴(캘린더/시간표/공유)와 CardLayout으로 화면을 바꾼다. 설정은 오른쪽 위 작은 버튼 → 팝업. */
public class MainFrame extends JFrame {
    public static final String CALENDAR = "calendar";
    public static final String TIMETABLE = "timetable";
    public static final String SHARE = "share";
    /** 공유 화면에서 들어가는 공통 공강시간 화면 (상단 메뉴에는 없음, 공유 메뉴가 선택된 상태) */
    public static final String FREE_TIME = "freetime";

    private final CardLayout cardLayout = new CardLayout();
    private final JPanel cards = new JPanel(cardLayout);
    private final Map<String, NavButton> navButtons = new LinkedHashMap<>();
    private final JButton addButton = UiStyle.accentButton("+ 일정 추가");
    /** 설정 팝업을 여는 작은 버튼 (메뉴 탭과 구분되게 오른쪽 위에 둠) */
    private final JButton settingsButton =
            UiStyle.button("설정", UiStyle.NAVY, Color.WHITE, new Color(255, 255, 255, 110));

    public MainFrame() {
        super("CAMPLE - 캘린더");
        setDefaultCloseOperation(JFrame.DISPOSE_ON_CLOSE);
        setMinimumSize(new Dimension(980, 680));
        setSize(1180, 800);
        setLocationRelativeTo(null);
        getContentPane().setBackground(UiStyle.BG);
        setLayout(new BorderLayout());
        add(buildHeader(), BorderLayout.NORTH);
        cards.setBackground(UiStyle.BG);
        add(cards, BorderLayout.CENTER);
    }

    private JPanel buildHeader() {
        JPanel header = new JPanel(new BorderLayout());
        header.setBackground(UiStyle.NAVY);
        header.setBorder(BorderFactory.createEmptyBorder(10, 24, 10, 24));

        JPanel left = new JPanel();
        left.setOpaque(false);
        left.setLayout(new BoxLayout(left, BoxLayout.X_AXIS));
        JLabel brand = new JLabel("CAMPLE");
        brand.setFont(UiStyle.font(20, true));
        brand.setForeground(Color.WHITE);
        left.add(brand);
        left.add(Box.createHorizontalStrut(20));
        String[][] menus = {{CALENDAR, "캘린더"}, {TIMETABLE, "시간표"}, {SHARE, "공유"}};
        for (String[] m : menus) {
            NavButton b = new NavButton(m[1]);
            b.addActionListener(e -> showPanel(m[0]));
            navButtons.put(m[0], b);
            left.add(b);
            left.add(Box.createHorizontalStrut(4));
        }
        header.add(left, BorderLayout.WEST);

        JPanel right = new JPanel(new FlowLayout(FlowLayout.RIGHT, 10, 0));
        right.setOpaque(false);
        settingsButton.setIcon(new GearIcon());
        settingsButton.setIconTextGap(6);
        settingsButton.setFont(UiStyle.font(13, false));
        settingsButton.setToolTipText("설정");
        settingsButton.setPreferredSize(new Dimension(84, 40));
        addButton.setPreferredSize(new Dimension(130, 40));
        right.add(settingsButton);
        right.add(addButton);
        header.add(right, BorderLayout.EAST);
        return header;
    }

    /** 메뉴 이름(CALENDAR 등)으로 화면을 등록한다 */
    public void addPanel(String name, Component panel) {
        cards.add(panel, name);
    }

    public void showPanel(String name) {
        cardLayout.show(cards, name);
        String menu = FREE_TIME.equals(name) ? SHARE : name;
        navButtons.forEach((k, b) -> b.setSelected(k.equals(menu)));
        addButton.setVisible(CALENDAR.equals(name));
    }

    /** 상단 [+ 일정 추가] 버튼 */
    public JButton getAddButton() { return addButton; }

    /** 상단 오른쪽 [설정] 버튼 (누르면 설정 팝업) */
    public JButton getSettingsButton() { return settingsButton; }

    /** 흰색 톱니 아이콘 (글꼴에 ⚙ 기호가 없을 수 있어서 직접 그림) */
    private static final class GearIcon implements Icon {
        @Override
        public void paintIcon(Component c, Graphics g, int x, int y) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setColor(Color.WHITE);
            double cx = x + 8, cy = y + 8;
            for (int i = 0; i < 8; i++) {                       // 톱니 8개
                Graphics2D t = (Graphics2D) g2.create();
                t.rotate(Math.PI / 4 * i, cx, cy);
                t.fillRect((int) cx - 2, (int) cy - 8, 4, 4);
                t.dispose();
            }
            g2.fillOval((int) cx - 6, (int) cy - 6, 12, 12);   // 몸통
            g2.setColor(UiStyle.NAVY);
            g2.fillOval((int) cx - 2, (int) cy - 2, 4, 4);     // 가운데 구멍
            g2.dispose();
        }

        @Override public int getIconWidth() { return 16; }
        @Override public int getIconHeight() { return 16; }
    }

    /** 선택되면 흰 바탕 + 남색 글씨가 되는 상단 메뉴 버튼 */
    private static final class NavButton extends JButton {
        NavButton(String text) {
            super(text);
            setFont(UiStyle.font(15, false));
            setForeground(Color.WHITE);
            setContentAreaFilled(false);
            setBorderPainted(false);
            setFocusPainted(false);
            setOpaque(false);
            setBorder(BorderFactory.createEmptyBorder(8, 16, 8, 16));
            setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        }

        @Override
        public void setSelected(boolean b) {
            super.setSelected(b);
            setForeground(b ? UiStyle.NAVY : Color.WHITE);
            setFont(UiStyle.font(15, b));
            repaint();
        }

        @Override
        protected void paintComponent(Graphics g) {
            if (isSelected()) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g2.setColor(Color.WHITE);
                g2.fillRoundRect(0, 0, getWidth(), getHeight(), 10, 10);
                g2.dispose();
            }
            super.paintComponent(g);
        }
    }
}
