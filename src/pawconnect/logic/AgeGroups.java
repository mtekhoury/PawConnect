package pawconnect.logic;

import java.time.LocalDate;
import java.time.Period;

/**
 * Age is derived, not stored (avoids a value that goes stale every month):
 *  - if date_of_birth is known: months from DOB to today;
 *  - else if estimated_age (months at arrival) is known: estimated_age + months since arrival_date;
 *  - else unknown (null).
 * Groups: Young &lt; 12 months, Adult 12-95 months, Senior &gt;= 96 months (8 years).
 */
public final class AgeGroups {

    public static final int ADULT_FROM_MONTHS = 12;
    public static final int SENIOR_FROM_MONTHS = 96;

    private AgeGroups() { }

    public static Integer ageInMonths(LocalDate dob, Integer estimatedAtArrival, LocalDate arrival, LocalDate today) {
        if (dob != null) return Math.max(0, (int) Period.between(dob, today).toTotalMonths());
        if (estimatedAtArrival != null && arrival != null)
            return estimatedAtArrival + Math.max(0, (int) Period.between(arrival, today).toTotalMonths());
        return null;
    }

    public static String group(Integer months) {
        if (months == null) return null;
        if (months < ADULT_FROM_MONTHS) return "Young";
        if (months < SENIOR_FROM_MONTHS) return "Adult";
        return "Senior";
    }

    public static String describe(Integer months) {
        if (months == null) return "Unknown";
        int y = months / 12, m = months % 12;
        if (y == 0) return m + " mo";
        return y + " yr" + (m > 0 ? " " + m + " mo" : "");
    }
}
