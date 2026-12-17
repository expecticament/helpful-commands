package com.expecticament.helpfulcommands;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public final class Constants {
    private Constants() {
        throw new AssertionError("This class cannot be instantiated");
    }

    public static final String MOD_ID = "helpfulcommands";
    public static final String MOD_SHORT_ID = "hc";
    public static final String MOD_NAME = "Helpful Commands";
    public static final String FOLDER_NAME = MOD_ID + "5";

    public static final Logger LOGGER = LoggerFactory.getLogger(MOD_NAME);
}