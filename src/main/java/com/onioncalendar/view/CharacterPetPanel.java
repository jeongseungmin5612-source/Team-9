package com.onioncalendar.view;

import javax.swing.*;
import java.awt.*;
import java.awt.event.ActionEvent;
import java.awt.event.ActionListener;
import java.io.File;

public class CharacterPetPanel extends JPanel {
    
    // 캐릭터의 상태 정의
    public enum CharacterState {
        NORMAL,     // 평범한 상태
        URGENT,     // 과제가 임박하거나 진행도가 너무 낮을 때 (활발히/초조하게 움직임)
        DEPRESSED   // 과제가 한동안 없을 때 (우울해함)
    }

    private CharacterState currentState = CharacterState.NORMAL;
    private int xOffset = 0;
    private int yOffset = 0;
    private boolean movingRight = true;
    private Timer animationTimer;

    public CharacterPetPanel() {
        setPreferredSize(new Dimension(200, 200));
        setOpaque(false); // 투명 배경

        // 50ms마다 화면을 갱신하여 애니메이션 효과 생성
        animationTimer = new Timer(50, new ActionListener() {
            @Override
            public void actionPerformed(ActionEvent e) {
                animateCharacter();
                repaint();
            }
        });
        animationTimer.start();
    }

    // Controller에서 로직에 따라 캐릭터 상태를 업데이트 해주는 메서드
    public void setCharacterState(CharacterState state) {
        this.currentState = state;
    }

    private void animateCharacter() {
        switch (currentState) {
            case URGENT:
                // 바쁘게 좌우로 빠르게 움직임
                if (movingRight) xOffset += 10;
                else xOffset -= 10;
                
                if (xOffset > 50) movingRight = false;
                if (xOffset < -50) movingRight = true;
                yOffset = (int)(Math.random() * 5); // 덜덜 떠는 효과
                break;
                
            case DEPRESSED:
                // 움직임이 없고 아래로 처짐
                xOffset = 0;
                yOffset = 20; 
                break;
                
            case NORMAL:
            default:
                // 천천히 숨쉬는 듯한 움직임 (상하 이동)
                xOffset = 0;
                yOffset = (int) (Math.sin(System.currentTimeMillis() / 300.0) * 5);
                break;
        }
    }

    @Override
    protected void paintComponent(Graphics g) {
        super.paintComponent(g);
        
        String imageName;
        String emotionText;

        // 상태에 따른 이미지와 텍스트 매핑 (팀원 제공 이미지 파일명 적용)
        if (currentState == CharacterState.URGENT) {
            imageName = "angry_onion_tantruming.gif"; // 화내면서 난리치는 이미지
            emotionText = "과제해!! 빨리!!! (🔥)";
            g.setColor(Color.RED);
        } else if (currentState == CharacterState.DEPRESSED) {
            imageName = "Lv6_onion_glum.gif"; // 우울하고 시무룩한 이미지
            emotionText = "할 일이 없네... (💧)";
            g.setColor(Color.GRAY);
        } else {
            imageName = "Lv1_onion_happy.gif"; // 평온하고 행복한 이미지
            emotionText = "평-온 (🧅)";
            g.setColor(new Color(255, 140, 0)); // 주황색
        }

        String imagePath = "src/main/resources/images/" + imageName;
        File imgFile = new File(imagePath);

        int centerX = getWidth() / 2 + xOffset;
        int centerY = getHeight() / 2 + yOffset;

        if (imgFile.exists()) {
            ImageIcon icon = new ImageIcon(imagePath);
            Image img = icon.getImage();

            // 캐릭터 이미지 크기 (적당한 비율로 조정)
            int imgW = 120; 
            int imgH = 120;
            int drawX = centerX - (imgW / 2);
            int drawY = centerY - (imgH / 2);

            // ImageIcon의 이미지를 넘기면 GIF 애니메이션도 자동으로 렌더링됩니다.
            g.drawImage(img, drawX, drawY, imgW, imgH, this);
        } else {
            // 이미지가 없을 때를 대비한 임시 도형
            g.fillOval(centerX - 25, centerY - 25, 50, 50);
        }
        
        // 텍스트 그리기 (캐릭터 머리 위쪽에 중앙 정렬하여 배치)
        g.setFont(new Font("맑은 고딕", Font.BOLD, 14));
        FontMetrics fm = g.getFontMetrics();
        int textWidth = fm.stringWidth(emotionText);
        g.drawString(emotionText, centerX - (textWidth / 2), centerY - 70);
    }
}