package com.onioncalendar.view;

import javax.swing.*;
import java.awt.*;
import java.io.File;
import java.util.Random;

public class AlertView {
    public static void showGameAlert() {
        // 1. 화난 양파 gif 파일 이름들을 배열로 저장
        String[] onionGifs = {
            "angry_onion_getAngry.gif",
            "angry_onion_rush.gif",
            "angry_onion_tantruming.gif"
        };
        
        // Random 객체를 사용해 3개 중 하나를 랜덤으로 선택
        Random random = new Random();
        int randomIndex = random.nextInt(onionGifs.length);
        String selectedGif = onionGifs[randomIndex];

        // 선택된 파일로 경로 설정
        String imagePath = "src\\main\\resources\\images\\" + selectedGif;
        ImageIcon onionIcon = null;

        File imgFile = new File(imagePath);
        if (imgFile.exists()) {
            // 2. GIF 애니메이션이 움직이게 하려면 크기 조절(getScaledInstance)을 하면 안 됨
            // 크기 조절을 생략하고 원본 그대로 ImageIcon 객체에 담습니다.
            onionIcon = new ImageIcon(imagePath);
            
            /* 
             * 만약 이미지가 너무 커서 어쩔 수 없이 코드로 줄여야 한다면 아래 주석을 푸세요.
             * (대신 GIF가 움직이지 않고 사진처럼 멈추게 됩니다)
             *
             * Image img = onionIcon.getImage();
             * Image resizedImg = img.getScaledInstance(150, 150, Image.SCALE_SMOOTH);
             * onionIcon = new ImageIcon(resizedImg);
             */
        } else {
            System.out.println("경고: 이미지를 찾을 수 없습니다. 경로를 확인해주세요: " + imagePath);
        }

        // 3. 알림창 내부에 들어갈 패널 생성 (위아래로 배치하기 위해 BoxLayout 사용)
        JPanel panel = new JPanel();
        panel.setLayout(new BoxLayout(panel, BoxLayout.Y_AXIS));
        
        // 창 위에 화난 양파 배치
        if (onionIcon != null) {
            JLabel imageLabel = new JLabel(onionIcon);
            imageLabel.setAlignmentX(Component.CENTER_ALIGNMENT); // 가운데 정렬
            panel.add(imageLabel);
            panel.add(Box.createVerticalStrut(15)); // 이미지와 텍스트 사이의 여백 (15px)
        }

        // 경고 문구 추가
        JLabel textLabel1 = new JLabel("과제 제출 기한이 얼마 안 남았습니다");
        JLabel textLabel2 = new JLabel("게임을 끄고 당장 과제를 시작하세요!");
        
        textLabel1.setAlignmentX(Component.CENTER_ALIGNMENT);
        textLabel2.setAlignmentX(Component.CENTER_ALIGNMENT);
        
        // 텍스트 스타일 설정 (빨간색 굵은 글씨로 강조)
        textLabel1.setForeground(Color.RED);
        textLabel1.setFont(new Font("맑은 고딕", Font.BOLD, 16));
        textLabel2.setFont(new Font("맑은 고딕", Font.BOLD, 14));

        panel.add(textLabel1);
        panel.add(Box.createVerticalStrut(5));
        panel.add(textLabel2);

        // 4. 알림창 띄우기
        // JOptionPane.PLAIN_MESSAGE를 사용하면 자바 기본 경고 아이콘(노란색 삼각형)이 사라져서 양파가 더 돋보입니다.
        JOptionPane.showMessageDialog(
            null, 
            panel, 
            "경고", 
            JOptionPane.PLAIN_MESSAGE
        );
    }
}
