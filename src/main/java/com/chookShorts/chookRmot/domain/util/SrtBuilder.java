package com.chookShorts.chookRmot.domain.util;

import java.util.ArrayList;
import java.util.List;

public class SrtBuilder {

    public static class Cue {
        public final double startSec;
        public final double endSec;
        public final String text;

        public Cue(double startSec, double endSec, String text) {
            this.startSec = startSec;
            this.endSec = endSec;
            this.text = text;
        }
    }

    public static String build(List<Cue> cues) {
        StringBuilder sb = new StringBuilder();
        int idx = 1;
        for (Cue c : cues) {
            sb.append(idx++).append("\n");
            sb.append(fmt(c.startSec)).append(" --> ").append(fmt(c.endSec)).append("\n");
            sb.append(c.text).append("\n\n");
        }
        return sb.toString();
    }

    private static String fmt(double sec) {
        if (sec < 0) sec = 0;
        int totalMs = (int) Math.round(sec * 1000.0);

        int ms = totalMs % 1000;
        int totalS = totalMs / 1000;
        int s = totalS % 60;
        int totalM = totalS / 60;
        int m = totalM % 60;
        int h = totalM / 60;

        return String.format("%02d:%02d:%02d,%03d", h, m, s, ms);
    }

    public static String autoFromLines(List<String> lines, double start, double perLineSec) {
        List<Cue> cues = new ArrayList<>();
        double t = start;

        for (String line : lines) {
            double dur = Math.max(0.9, Math.min(1.6, perLineSec));
            cues.add(new Cue(t, t + dur, line));
            t += dur;
        }
        return build(cues);
    }
}