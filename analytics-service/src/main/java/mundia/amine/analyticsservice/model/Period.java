package mundia.amine.analyticsservice.model;

import java.time.LocalDate;
import java.time.YearMonth;

public enum Period {
    DAY, MONTH;

    /** Exemple : DAY|2026-12-31 ou MONTH|2026-12. */
    public String key(LocalDate date) {
        return name() + "|" + (this == DAY ? date : YearMonth.from(date));
    }
}
