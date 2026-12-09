package com.zacmods.goldgrabber.core;

/** One tick of input for the runner (or a guard's chosen action). Guards never dig. */
public enum Move {
    NONE, LEFT, RIGHT, UP, DOWN, DIG_LEFT, DIG_RIGHT
}
