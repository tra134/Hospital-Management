package com.Hospital.api.constant;

import com.Hospital.api.error.BadRequestException;
import org.springframework.stereotype.Component;

import java.time.Duration;
import java.util.Calendar;
import java.util.Date;
import java.util.HashMap;
import java.util.Map;

@Component
public class DateCommon {

    public static int compareDate(Date date1,
                                  Date date2) {
        return getCalendar(date1).compareTo(getCalendar(date2));
    }

    public static Date getToday() {
        return new Date();
    }

    public static Date getYesterday() {
        Calendar calendar = Calendar.getInstance();
        calendar.setTime(getToday());
        calendar.add(Calendar.DATE, -1);
        return calendar.getTime();
    }

    /**
     * Returns a Calendar for the given date with the time reset to 00:00:00.000 (start of day).
     */
    public static Calendar getCalendar(Date date) {
        Calendar calendar = Calendar.getInstance();
        calendar.setTime(date);
        calendar.set(Calendar.HOUR_OF_DAY, 0);
        calendar.set(Calendar.MINUTE, 0);
        calendar.set(Calendar.SECOND, 0);
        calendar.set(Calendar.MILLISECOND, 0);
        return calendar;
    }

    public static Date getStartOfDay(Date date) {
        return getCalendar(date).getTime();
    }

    public static Date getEndOfDay(Date date) {
        Calendar calendar = getCalendar(date);
        calendar.set(Calendar.HOUR_OF_DAY, 23);
        calendar.set(Calendar.MINUTE, 59);
        calendar.set(Calendar.SECOND, 59);
        calendar.set(Calendar.MILLISECOND, 999);
        return calendar.getTime();
    }

    public static Map<String, Date> getStartAndEndOfWeek(Integer week,
                                                         Integer year) {
        Calendar calendar = Calendar.getInstance();
        calendar.set(Calendar.DAY_OF_WEEK, Calendar.MONDAY);

        int resolvedYear = year == null ? calendar.get(Calendar.YEAR) : year;
        int resolvedWeek = week == null ? calendar.get(Calendar.WEEK_OF_YEAR) : week;

        if (resolvedWeek < 1 || resolvedWeek > 53 || resolvedYear < 1970 || resolvedYear > 2100) {
            throw new BadRequestException("Invalid week");
        }
        calendar.set(Calendar.WEEK_OF_YEAR, resolvedWeek);
        calendar.set(Calendar.YEAR, resolvedYear);

        Date startOfWeek = getStartOfDay(calendar.getTime());
        calendar.add(Calendar.DATE, 6);
        Date endOfWeek = getEndOfDay(calendar.getTime());

        Map<String, Date> result = new HashMap<>();
        result.put("startOfWeek", startOfWeek);
        result.put("endOfWeek", endOfWeek);
        return result;
    }

    public static long getDaysBetween(Date startDate,
                                      Date endDate) {
        long diff = getCalendar(getStartOfDay(endDate)).getTimeInMillis()
                - getCalendar(getStartOfDay(startDate)).getTimeInMillis();
        return Duration.ofMillis(diff).toDays();
    }

    public static boolean isNotTodayOrYesterday(Date date) {
        Date todayEnd = getEndOfDay(getToday());
        Date yesterdayStart = getStartOfDay(getYesterday());
        return date.compareTo(todayEnd) > 0 || date.compareTo(yesterdayStart) < 0;
    }
}