package com.courseqa.common;

import java.time.LocalDateTime;
import java.time.ZoneOffset;

public final class TimeUtil {

    private TimeUtil() {
    }

    public static LocalDateTime nowUtc() {
        return LocalDateTime.now(ZoneOffset.UTC);
    }
}
