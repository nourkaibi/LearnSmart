package com.learnsmart.gui;

import java.awt.Toolkit;
import javax.sound.sampled.AudioFormat;
import javax.sound.sampled.AudioSystem;
import javax.sound.sampled.SourceDataLine;

/**
 * Small, soft bell melodies made in code (no sound files): a happy rising
 * arpeggio when a focus block ends and a gentle "ready?" call when a break ends.
 * If the computer has no sound device, a simple beep is used instead.
 */
final class Chime {
    private static final float RATE = 44_100f;

    /** Notes as frequencies in Hz, each played for the given milliseconds. */
    enum Tune {
        FOCUS_DONE(new double[]{523.25, 659.25, 783.99, 1046.50}, 150),  // C5 E5 G5 C6
        BREAK_DONE(new double[]{783.99, 659.25, 880.00, 1046.50}, 170),  // G5 E5 A5 C6
        CELEBRATE(new double[]{659.25, 783.99, 1046.50, 1318.51}, 110);  // E5 G5 C6 E6

        private final double[] notes;
        private final int noteMs;

        Tune(double[] notes, int noteMs) {
            this.notes = notes;
            this.noteMs = noteMs;
        }
    }

    private Chime() { }

    /** Plays without blocking the window. */
    static void play(Tune tune) {
        Thread player = new Thread(() -> {
            try {
                byte[] sound = render(tune);
                AudioFormat format = new AudioFormat(RATE, 16, 1, true, false);
                try (SourceDataLine line = AudioSystem.getSourceDataLine(format)) {
                    line.open(format);
                    line.start();
                    line.write(sound, 0, sound.length);
                    line.drain();
                }
            } catch (Exception | LinkageError ex) {
                Toolkit.getDefaultToolkit().beep();
            }
        }, "chime");
        player.setDaemon(true);
        player.start();
    }

    /** Each note is a soft bell: a sine with a little octave, quick attack and a long fade. */
    static byte[] render(Tune tune) {
        int step = (int) (RATE * tune.noteMs / 1000);
        int ring = (int) (RATE * 0.9);                       // each note keeps ringing under the next
        int total = step * (tune.notes.length - 1) + ring;
        double[] mix = new double[total];
        for (int n = 0; n < tune.notes.length; n++) {
            double f = tune.notes[n];
            int start = n * step;
            for (int i = 0; i < ring && start + i < total; i++) {
                double t = i / RATE;
                double attack = Math.min(1.0, t / 0.006);
                double decay = Math.exp(-t * 5.5);
                double tone = Math.sin(2 * Math.PI * f * t) + 0.3 * Math.sin(4 * Math.PI * f * t)
                        + 0.08 * Math.sin(6 * Math.PI * f * t);
                mix[start + i] += tone * attack * decay;
            }
        }
        byte[] out = new byte[total * 2];
        for (int i = 0; i < total; i++) {
            int v = (int) Math.max(-32767, Math.min(32767, mix[i] * 0.22 * 32767));
            out[2 * i] = (byte) v;
            out[2 * i + 1] = (byte) (v >> 8);
        }
        return out;
    }
}
