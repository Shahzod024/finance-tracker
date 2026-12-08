package com.example.expensetracker;

import java.text.SimpleDateFormat;
import java.util.Calendar;
import java.util.Date;
import java.util.Locale;

// Выбранный период: день, неделя, месяц или год.
// offset = 0 текущий период, -1 предыдущий и т.д.
public class Period {

    public static final int DAY = 0;
    public static final int WEEK = 1;
    public static final int MONTH = 2;
    public static final int YEAR = 3;

    public int type = MONTH;
    public int offset = 0;

    private Calendar startCalendar() {
        Calendar c = Calendar.getInstance();
        c.setFirstDayOfWeek(Calendar.MONDAY);
        c.set(Calendar.HOUR_OF_DAY, 0);
        c.set(Calendar.MINUTE, 0);
        c.set(Calendar.SECOND, 0);
        c.set(Calendar.MILLISECOND, 0);

        if (type == DAY) {
            c.add(Calendar.DAY_OF_YEAR, offset);
        } else if (type == WEEK) {
            c.set(Calendar.DAY_OF_WEEK, Calendar.MONDAY);
            c.add(Calendar.WEEK_OF_YEAR, offset);
        } else if (type == MONTH) {
            c.set(Calendar.DAY_OF_MONTH, 1);
            c.add(Calendar.MONTH, offset);
        } else {
            c.set(Calendar.DAY_OF_YEAR, 1);
            c.add(Calendar.YEAR, offset);
        }
        return c;
    }

    public long getStart() {
        return startCalendar().getTimeInMillis();
    }

    public long getEnd() {
        Calendar c = startCalendar();
        if (type == DAY) {
            c.add(Calendar.DAY_OF_YEAR, 1);
        } else if (type == WEEK) {
            c.add(Calendar.WEEK_OF_YEAR, 1);
        } else if (type == MONTH) {
            c.add(Calendar.MONTH, 1);
        } else {
            c.add(Calendar.YEAR, 1);
        }
        return c.getTimeInMillis();
    }

    public String getLabel() {
        Locale ru = Locale.forLanguageTag("ru");
        Date start = new Date(getStart());

        if (type == DAY) {
            if (offset == 0) {
                return "Сегодня";
            }
            if (offset == -1) {
                return "Вчера";
            }
            return new SimpleDateFormat("d MMMM yyyy", ru).format(start);
        }

        if (type == WEEK) {
            if (offset == 0) {
                return "Эта неделя";
            }
            Calendar end = startCalendar();
            end.add(Calendar.DAY_OF_YEAR, 6);
            SimpleDateFormat format = new SimpleDateFormat("d MMM", ru);
            return format.format(start) + " – " + format.format(end.getTime());
        }

        if (type == MONTH) {
            if (offset == 0) {
                return "Этот месяц";
            }
            String s = new SimpleDateFormat("LLLL yyyy", ru).format(start);
            return s.substring(0, 1).toUpperCase() + s.substring(1);
        }

        if (offset == 0) {
            return "Этот год";
        }
        return new SimpleDateFormat("yyyy", ru).format(start);
    }
}
