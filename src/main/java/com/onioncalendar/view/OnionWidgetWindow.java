package com.onioncalendar.view;

import com.onioncalendar.controller.ScheduleController;
import com.onioncalendar.model.Onion;
import com.onioncalendar.model.OnionStage;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.io.File;
import java.net.URL;

/**
 * 바탕화면 상단에 항상 위에 뜨는 양파 캐릭터 잔소리/진행도 오버레이 위젯 UI 클래스입니다.
 */
public class OnionWidgetWindow extends JWindow {
    private Point initialClick;
    private final JLabel speechBubbleLabel = new JLabel("", SwingConstants.CENTER);
    private final JLabel onionImageLabel = new JLabel("", SwingConstants.CENTER);
    private final JLabel progressLabel = new JLabel("", SwingConstants.CENTER);
    private final JPanel contentPanel;
    private Color currentThemeColor = new Color(235, 165, 65);

    /**
     * [핵심] ScheduleController와 클릭 콜백을 인자로 받는 연동용 생성자
     */
    public OnionWidgetWindow(ScheduleController controller, Runnable onClickCallback) {
        this(onClickCallback);
        if (controller != null) {
            int progress = controller.getOnionStatus().progress();
            updateOnionStage(progress);
            controller.addListener(() -> {
                int updatedProg = controller.getOnionStatus().progress();
                updateOnionStage(updatedProg);
            });
        }
    }

    /**
     * 기본 생성자 (클릭 콜백 전달)
     */
    public OnionWidgetWindow(Runnable onClickCallback) {
        setSize(180, 230);
        setBackground(new Color(0, 0, 0, 0)); // 투명 배경

        // 둥근 사각형 커스텀 패널 생성
        contentPanel = new JPanel() {
            @Override
            protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g2.setColor(new Color(255, 255, 255, 245));
                g2.fillRoundRect(0, 0, getWidth() - 1, getHeight() - 1, 18, 18);
                g2.setColor(currentThemeColor);
                g2.drawRoundRect(0, 0, getWidth() - 1, getHeight() - 1, 18, 18);
                g2.dispose();
                super.paintComponent(g);
            }
        };
        contentPanel.setOpaque(false);
        contentPanel.setLayout(new BorderLayout(0, 4));
        contentPanel.setBorder(new EmptyBorder(10, 10, 8, 10));

        speechBubbleLabel.setFont(new Font("맑은 고딕", Font.BOLD, 12));
        progressLabel.setFont(new Font("맑은 고딕", Font.BOLD, 11));

        onionImageLabel.setHorizontalAlignment(SwingConstants.CENTER);
        onionImageLabel.setVerticalAlignment(SwingConstants.CENTER);

        contentPanel.add(speechBubbleLabel, BorderLayout.NORTH);
        contentPanel.add(onionImageLabel, BorderLayout.CENTER);
        contentPanel.add(progressLabel, BorderLayout.SOUTH);

        // 마우스 드래그로 위젯 이동 가능하도록 처리
        contentPanel.addMouseListener(new MouseAdapter() {
            @Override
            public void mousePressed(MouseEvent e) { initialClick = e.getPoint(); }
            @Override
            public void mouseClicked(MouseEvent e) { if (onClickCallback != null) onClickCallback.run(); }
        });

        contentPanel.addMouseMotionListener(new MouseAdapter() {
            @Override
            public void mouseDragged(MouseEvent e) {
                int thisX = getLocation().x;
                int thisY = getLocation().y;
                int xMoved = e.getX() - initialClick.x;
                int yMoved = e.getY() - initialClick.y;
                setLocation(thisX + xMoved, thisY + yMoved);
            }
        });

        add(contentPanel);

        // 화면 우측 하단 배치 및 항상 위에 표시
        Dimension screenSize = Toolkit.getDefaultToolkit().getScreenSize();
        setLocation(screenSize.width - 210, screenSize.height - 270);
        setAlwaysOnTop(true);

        updateOnionStage(Onion.NO_DATA); // 컨트롤러 연결 전에는 기본 양파
    }

    /**
     * 레포의 src/main/resources/images에서 양파 이미지를 읽는다 (실행 위치 = 프로젝트 폴더, run.bat 기준).
     * 클래스패스에 resources가 잡혀 있으면 그것도 찾는다.
     */
    private Image loadOnionImage(String fileName) {
        File f = new File("src/main/resources/images/" + fileName);
        if (f.isFile()) return Toolkit.getDefaultToolkit().getImage(f.getAbsolutePath());
        URL classUrl = getClass().getResource("/images/" + fileName);
        if (classUrl != null) return Toolkit.getDefaultToolkit().getImage(classUrl);
        return null;
    }

    /**
     * 진행도(%)에 따라 대사·색·그림을 바꾼다.
     * 단계 기준은 Onion.getStage, 그림은 ProgressOnionPanel.imageOf (메인 화면·친구 창과 같은 기준).
     */
    public void updateOnionStage(int progress) {
        OnionStage stage = Onion.getStage(progress);

        String dialogue;
        Color themeColor;
        switch (stage) {
            case LV1: dialogue = "완벽해! 이대로만 가자!";  themeColor = new Color(2, 136, 209);  break;
            case LV2: dialogue = "잘하고 있어! 화이팅!";    themeColor = new Color(56, 142, 60);  break;
            case LV3: dialogue = "조금만 더 집중하자!";     themeColor = new Color(251, 192, 45); break;
            case LV4: dialogue = "이러다 큰일 난다...";     themeColor = new Color(245, 124, 0);  break;
            case LV5: dialogue = "빨리 공부해라!";          themeColor = new Color(230, 81, 0);   break;
            case LV6: dialogue = "자냐? 지금 잠이 오냐??";  themeColor = new Color(211, 47, 47);  break;
            default:  dialogue = "일정을 등록해 줘!";       themeColor = new Color(120, 120, 120); break;
        }
        this.currentThemeColor = themeColor;

        speechBubbleLabel.setText("<html><center><b>\"" + dialogue + "\"</b></center></html>");
        speechBubbleLabel.setForeground(themeColor);

        progressLabel.setText(progress == Onion.NO_DATA ? "[ 진행도: 일정 없음 ]" : "[ 양파 진행도: " + progress + "% ]");
        progressLabel.setForeground(themeColor);

        Image rawImg = loadOnionImage(ProgressOnionPanel.imageOf(stage));
        if (rawImg != null) {
            onionImageLabel.setIcon(new AnimatedIcon(rawImg, 120, 120));
            onionImageLabel.setText("");
        } else {
            onionImageLabel.setIcon(null);
            onionImageLabel.setText("<html><pre style='font-family:monospace;font-size:10px;color:"
                    + String.format("#%06x", themeColor.getRGB() & 0xFFFFFF) + ";'>"
                    + "   /\\_/\\\n"
                    + "  ( o.o )\n"
                    + "   &gt; ^ &lt; \n"
                    + "  [ONION]"
                    + "</pre></html>");
        }
        contentPanel.repaint();
    }

    /**
     * 크기를 줄여도 GIF 애니메이션이 멈추지 않게 그리는 아이콘.
     * (getScaledInstance로 줄이면 첫 프레임만 남아서 멈춘다)
     */
    private static final class AnimatedIcon extends ImageIcon {
        private final int w, h;

        // ImageIcon을 상속해야 JLabel이 "내 아이콘의 이미지"로 알아보고 프레임마다 다시 그린다
        AnimatedIcon(Image img, int w, int h) { super(img); this.w = w; this.h = h; }

        @Override
        public synchronized void paintIcon(Component c, Graphics g, int x, int y) {
            g.drawImage(getImage(), x, y, w, h, c);
        }

        @Override public int getIconWidth() { return w; }
        @Override public int getIconHeight() { return h; }
    }
}