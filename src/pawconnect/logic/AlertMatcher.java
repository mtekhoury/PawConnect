package pawconnect.logic;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

import pawconnect.db.Database;
import pawconnect.db.QueryResult;

/**
 * Adoption alert matching.
 * Step 1 (SQL): join active alerts with AVAILABLE_ANIMALS on species and dog/cat friendliness.
 * Step 2 (Java): compute each animal's current age and keep it only if it fits the preferred age group.
 * An alert with no preferred age group accepts any age, including unknown ages.
 */
public final class AlertMatcher {

    private AlertMatcher() { }

    public static final String CANDIDATE_SQL =
            "SELECT L.alert_ID, L.adopter_ID, CONCAT(D.first_Name,' ',D.last_Name) AS adopter, D.email, "
          + "A.animal_ID, A.name, A.species, L.preferred_age_group, A.date_of_birth, A.estimated_age, A.arrival_date "
          + "FROM ADOPTION_ALERT L, ADOPTER D, AVAILABLE_ANIMALS A "
          + "WHERE L.adopter_ID=D.adopter_ID AND L.is_active=1 "
          + "AND (L.preferred_species IS NULL OR L.preferred_species=A.species) "
          + "AND (L.requires_dog_friendly=0 OR A.good_with_dogs=1) "
          + "AND (L.requires_cat_friendly=0 OR A.good_with_cats=1) "
          + "ORDER BY L.alert_ID, A.animal_ID";

    public static QueryResult matches(Integer onlyAlertId) throws Exception {
        QueryResult cand = Database.query(CANDIDATE_SQL);
        LocalDate today = LocalDate.now();
        List<String> cols = Arrays.asList("alert_ID", "adopter", "email", "animal_ID", "name", "species",
                "preferred_age_group", "current_age", "age_group");
        List<Object[]> out = new ArrayList<>();
        for (int i = 0; i < cand.rows.size(); i++) {
            int alertId = ((Number) cand.get(i, "alert_ID")).intValue();
            if (onlyAlertId != null && alertId != onlyAlertId) continue;
            Object est = cand.get(i, "estimated_age");
            Integer months = AgeGroups.ageInMonths(
                    (LocalDate) cand.get(i, "date_of_birth"),
                    est == null ? null : ((Number) est).intValue(),
                    (LocalDate) cand.get(i, "arrival_date"), today);
            String group = AgeGroups.group(months);
            String wanted = (String) cand.get(i, "preferred_age_group");
            if (wanted != null && !wanted.equals(group)) continue;
            out.add(new Object[] { alertId, cand.get(i, "adopter"), cand.get(i, "email"),
                    cand.get(i, "animal_ID"), cand.get(i, "name"), cand.get(i, "species"),
                    wanted == null ? "Any" : wanted, AgeGroups.describe(months), group == null ? "Unknown" : group });
        }
        return new QueryResult(cols, out);
    }
}
