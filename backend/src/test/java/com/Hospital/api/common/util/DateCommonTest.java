package com.Hospital.api.common.util;

import com.Hospital.api.common.exception.BadRequestException;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.time.ZoneId;
import java.util.Calendar;
import java.util.Date;
import java.util.Locale;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class DateCommonTest {

    private Locale originalLocale;

    @BeforeEach
    void saveLocale() {
        originalLocale = Locale.getDefault();
    }

    @AfterEach
    void restoreLocale() {
        Locale.setDefault(originalLocale);
    }

    /** The original Calendar-based calculation, kept here only to prove the java.time version matches it. */
    private static LocalDate[] legacyWeek(Integer week, Integer year) {
        Calendar calendar = Calendar.getInstance();
        calendar.set(Calendar.DAY_OF_WEEK, Calendar.MONDAY);
        int resolvedYear = year == null ? calendar.get(Calendar.YEAR) : year;
        int resolvedWeek = week == null ? calendar.get(Calendar.WEEK_OF_YEAR) : week;
        calendar.set(Calendar.WEEK_OF_YEAR, resolvedWeek);
        calendar.set(Calendar.YEAR, resolvedYear);

        Date start = calendar.getTime();
        calendar.add(Calendar.DATE, 6);
        Date end = calendar.getTime();
        ZoneId zone = ZoneId.systemDefault();
        return new LocalDate[]{
                start.toInstant().atZone(zone).toLocalDate(),
                end.toInstant().atZone(zone).toLocalDate()
        };
    }

    @Test
    @DisplayName("Week range matches the original Calendar logic for every week and several locales")
    void weekRangeMatchesLegacyBehavior() {
        for (Locale locale : new Locale[]{
                Locale.forLanguageTag("vi-VN"), Locale.US, Locale.GERMANY, Locale.FRANCE, Locale.UK}) {
            Locale.setDefault(locale);
            for (int year = 2020; year <= 2030; year++) {
                for (int week = 1; week <= 53; week++) {
                    LocalDate[] expected = legacyWeek(week, year);
                    Map<String, LocalDate> actual = DateCommon.getStartAndEndOfWeekAsLocalDate(week, year);

                    assertThat(actual.get("startOfWeek"))
                            .as("start %s week %d/%d", locale, week, year).isEqualTo(expected[0]);
                    assertThat(actual.get("endOfWeek"))
                            .as("end %s week %d/%d", locale, week, year).isEqualTo(expected[1]);
                }
            }
        }
    }

    @Test
    @DisplayName("Defaults to the current week when week and year are missing")
    void defaultsToCurrentWeek() {
        for (Locale locale : new Locale[]{Locale.forLanguageTag("vi-VN"), Locale.US, Locale.GERMANY}) {
            Locale.setDefault(locale);
            LocalDate[] expected = legacyWeek(null, null);
            Map<String, LocalDate> actual = DateCommon.getStartAndEndOfWeekAsLocalDate(null, null);

            assertThat(actual.get("startOfWeek")).as("start %s", locale).isEqualTo(expected[0]);
            assertThat(actual.get("endOfWeek")).as("end %s", locale).isEqualTo(expected[1]);
        }
    }

    @Test
    @DisplayName("Invalid week or year is rejected")
    void invalidInputRejected() {
        assertThatThrownBy(() -> DateCommon.getStartAndEndOfWeekAsLocalDate(0, 2026))
                .isInstanceOf(BadRequestException.class);
        assertThatThrownBy(() -> DateCommon.getStartAndEndOfWeekAsLocalDate(54, 2026))
                .isInstanceOf(BadRequestException.class);
        assertThatThrownBy(() -> DateCommon.getStartAndEndOfWeekAsLocalDate(10, 1969))
                .isInstanceOf(BadRequestException.class);
        assertThatThrownBy(() -> DateCommon.getStartAndEndOfWeekAsLocalDate(10, 2101))
                .isInstanceOf(BadRequestException.class);
    }

    @Test
    @DisplayName("Days between counts whole calendar days")
    void daysBetween() {
        assertThat(DateCommon.getDaysBetween(LocalDate.of(2026, 11, 1), LocalDate.of(2026, 11, 4))).isEqualTo(3);
        assertThat(DateCommon.getDaysBetween(LocalDate.of(2026, 11, 4), LocalDate.of(2026, 11, 4))).isZero();
    }

    @Test
    @DisplayName("Only today and yesterday are allowed")
    void isNotTodayOrYesterday() {
        LocalDate today = LocalDate.now(DateCommon.ZONE);

        assertThat(DateCommon.isNotTodayOrYesterday(today)).isFalse();
        assertThat(DateCommon.isNotTodayOrYesterday(today.minusDays(1))).isFalse();
        assertThat(DateCommon.isNotTodayOrYesterday(today.minusDays(2))).isTrue();
        assertThat(DateCommon.isNotTodayOrYesterday(today.plusDays(1))).isTrue();
    }
}
