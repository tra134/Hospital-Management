package com.Hospital.api.common.util;

import com.Hospital.api.common.exception.BadRequestException;
import org.springframework.stereotype.Component;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.ZoneId;
import java.time.temporal.ChronoUnit;
import java.time.temporal.WeekFields;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;

@Component
public class DateCommon {

    public static final ZoneId ZONE = ZoneId.of("Asia/Ho_Chi_Minh");

    public static long getDaysBetween(LocalDate startDate, LocalDate endDate) {
        return ChronoUnit.DAYS.between(startDate, endDate);
    }

    public static boolean isNotTodayOrYesterday(LocalDate date) {
        LocalDate today = LocalDate.now(ZONE);
        return date.isAfter(today) || date.isBefore(today.minusDays(1));
    }

    /**
     * Monday and the following Sunday of the given week of the year, returned as calendar dates.
     * Week numbering follows the JVM default locale and "today" uses the JVM default time zone,
     * exactly as the original Calendar-based version did.
     */
    // TODO: use ZONE instead of the JVM default zone once the owner confirms the deployment time zone.
    public static Map<String, LocalDate> getStartAndEndOfWeekAsLocalDate(Integer week, Integer year) {
        WeekFields weekFields = WeekFields.of(Locale.getDefault());
        int mondayIndex = (DayOfWeek.MONDAY.getValue() - weekFields.getFirstDayOfWeek().getValue() + 7) % 7 + 1;

        LocalDate mondayThisWeek = LocalDate.now(ZoneId.systemDefault()).with(weekFields.dayOfWeek(), mondayIndex);

        int resolvedYear = year == null ? mondayThisWeek.getYear() : year;
        int resolvedWeek = week == null ? mondayThisWeek.get(weekFields.weekOfYear()) : week;

        if (resolvedWeek < 1 || resolvedWeek > 53 || resolvedYear < 1970 || resolvedYear > 2100) {
            throw new BadRequestException("Invalid week");
        }

        LocalDate startOfWeek = LocalDate.of(resolvedYear, 1, 1)
                .with(weekFields.weekOfYear(), resolvedWeek)
                .with(weekFields.dayOfWeek(), mondayIndex);

        Map<String, LocalDate> result = new HashMap<>();
        result.put("startOfWeek", startOfWeek);
        result.put("endOfWeek", startOfWeek.plusDays(6));
        return result;
    }
}
