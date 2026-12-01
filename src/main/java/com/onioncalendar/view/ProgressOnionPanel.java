package com.onioncalendar.view;

import com.onioncalendar.model.Onion;
import com.onioncalendar.model.OnionStage;

import javax.swing.*;
import java.awt.*;
import java.io.File;

public class ProgressOnionPanel extends JPanel {
    
    // 현재 과제 진행도. Onion.NO_DATA(-1)이면 일정 없음
    private double progressPercentage = Onion.NO_DATA;
    public ProgressOnionPanel() {
        // 패널 기본 크기 설정
        setPreferredSize(new Dimension(300, 300));
    }

    // Controller에서 호출할 진행도 업데이트 메서드 (Onion.NO_DATA를 넘기면 기본 양파)
    public void updateProgress(double percentage) {
        this.progressPercentage = percentage < 0 ? Onion.NO_DATA : Math.min(100.0, percentage);
        repaint(); // 화면 다시 그리기
    }

    /** 단계별 그림 파일 (단계 기준은 Onion.getStage 한 곳에서 정함) */
    public static String imageOf(OnionStage stage) {
        switch (stage) {
            case LV1: return "Lv1_onion_happy.gif";
            case LV2: return "Lv2_onion_lying.gif";
            case LV3: return "Lv3_onion_sick.gif";
            case LV4: return "Lv4_onion_upset.gif";
            case LV5: return "Lv5_onion_sad.gif";
            case LV6: return "Lv6_onion_dying.gif";
            default:  return "Lv2_onion_lyingDown.png";   // 일정 없음 (임시: 양파 파트와 상의)
        }
    }

    @Override
    protected void paintComponent(Graphics g) {
        super.paintComponent(g);
        Graphics2D g2d = (Graphics2D) g;
        
        int width = getWidth();
        int height = getHeight();

        // 배경색 설정 (원하는 색상으로 변경 가능)
        if (isOpaque()) {
            g2d.setColor(new Color(240, 248, 255));
            g2d.fillRect(0, 0, width, height);
        }

        // 단계 판정은 Onion.getStage에 맡긴다 (친구 정보 창과 같은 기준)
        OnionStage stage = Onion.getStage((int) Math.round(progressPercentage));
        String imageName = imageOf(stage);

        String imagePath = "src/main/resources/images/" + imageName;

        File imgFile = new File(imagePath);
        if (imgFile.exists()) {
            // 이미지가 존재하면 화면 중앙에 그리기
            ImageIcon icon = new ImageIcon(imagePath);
            Image img = icon.getImage();
            
            // 이미지 크기 조절 (패널이 작으면 맞춰서 줄임)
            int imgW = Math.min(200, Math.min(width, height) - 10);
            int imgH = imgW;
            int x = (width - imgW) / 2;
            int y = (height - imgH) / 2;
            
            g2d.drawImage(img, x, y, imgW, imgH, this);
        } else {
            // 이미지가 없을 때를 대비한 임시 텍스트 표시 (테스트 확인용)
            g2d.setColor(Color.DARK_GRAY);
            g2d.setFont(new Font("맑은 고딕", Font.BOLD, 14));
            g2d.drawString("이미지 파일 없음: " + imageName, width / 2 - 80, height / 2 - 20);
            g2d.drawString("현재 진행도: " + progressPercentage + "%", width / 2 - 60, height / 2 + 10);
            g2d.drawString("현재 단계: " + stage.getLabel(), width / 2 - 60, height / 2 + 40);
        }
    }
}