package com.onioncalendar.util;

import javax.sound.sampled.AudioFormat;
import javax.sound.sampled.AudioInputStream;
import javax.sound.sampled.AudioSystem;
import javax.sound.sampled.Clip;
import javax.sound.sampled.LineEvent;
import java.io.File;
import java.util.Random;

/** 강제 알림 소리 재생. */
public final class SoundUtil {
    private static final String AUDIO_DIR = "src/main/resources/audio/";
    private static final String[] SOUND_FILES = {
            "siren.wav",
            "soundbyman.wav",
            "whilhelm_scream.wav"
    };
    private static final Random RANDOM = new Random();

    /** 지금 재생 중인 소리. 없으면 null. */
    private static Clip current;

    private SoundUtil() { }

    /**
     * 알림 소리 하나를 무작위로 골라 재생한다.
     * 재생 장치가 받지 못하는 형식(24비트 등)에 대비해 16비트 PCM으로 바꿔서 연다.
     */
    public static synchronized void playAlertSound() {
        stopAlertSound();
        File file = new File(AUDIO_DIR + SOUND_FILES[RANDOM.nextInt(SOUND_FILES.length)]);
        try (AudioInputStream source = AudioSystem.getAudioInputStream(file);
             AudioInputStream pcm = AudioSystem.getAudioInputStream(playable(source.getFormat()), source)) {
            Clip clip = AudioSystem.getClip();
            clip.addLineListener(e -> {
                if (e.getType() == LineEvent.Type.STOP) clip.close();
            });
            clip.open(pcm);
            clip.start();
            current = clip;
        } catch (Exception e) {
            System.err.println("[sound] 재생 실패: " + file.getPath() + " - " + e);
        }
    }

    /** 재생 중인 알림 소리를 멈추고 장치를 반납한다. */
    public static synchronized void stopAlertSound() {
        if (current != null) {
            current.stop();
            current.close();
            current = null;
        }
    }

    /** 원본과 같은 샘플링 주파수·채널 수의 16비트 PCM 형식. */
    private static AudioFormat playable(AudioFormat base) {
        return new AudioFormat(AudioFormat.Encoding.PCM_SIGNED, base.getSampleRate(), 16,
                base.getChannels(), base.getChannels() * 2, base.getSampleRate(), false);
    }
}
