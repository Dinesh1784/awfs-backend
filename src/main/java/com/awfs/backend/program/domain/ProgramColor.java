package com.awfs.backend.program.domain;

import java.util.concurrent.ThreadLocalRandom;

/** Pastel colour key for a program; the UI maps each key to its colours. */
public enum ProgramColor {
    VIOLET, TEAL, AMBER, ROSE, GREEN, BLUE, ORANGE, INDIGO;

    public static ProgramColor random() {
        ProgramColor[] all = values();
        return all[ThreadLocalRandom.current().nextInt(all.length)];
    }
}
