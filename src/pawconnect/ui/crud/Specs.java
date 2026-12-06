package pawconnect.ui.crud;

/** TableSpec definitions for every base table of the PawConnect schema. */
public final class Specs {

    private Specs() { }

    // ------------------------------------------------------------- lookups
    public static final String ANIMAL_LOOKUP =
            "SELECT animal_ID, CONCAT(name,' (',species,', #',animal_ID,')') FROM ANIMAL ORDER BY name";
    public static final String ADOPTER_LOOKUP =
            "SELECT adopter_ID, CONCAT(first_Name,' ',last_Name,' (#',adopter_ID,')') FROM ADOPTER ORDER BY first_Name, last_Name";
    public static final String VOLUNTEER_LOOKUP =
            "SELECT volunteer_ID, CONCAT(first_Name,' ',last_Name,' (#',volunteer_ID,')') FROM VOLUNTEER ORDER BY first_Name, last_Name";
    public static final String ACTIVITY_LOOKUP =
            "SELECT activity_ID, CONCAT(activity_name,' - ',activity_date,' (#',activity_ID,')') FROM VOLUNTEER_ACTIVITY ORDER BY activity_date";

    private static final String[] SPECIES = { "Dog", "Cat", "Rabbit", "Bird" };

    private static String yesNo(String col, String alias) {
        return "CASE " + col + " WHEN 1 THEN 'Yes' WHEN 0 THEN 'No' ELSE 'Unknown' END AS `" + alias + "`";
    }

    // -------------------------------------------------------------- tables

    public static TableSpec animals() {
        return new TableSpec("ANIMAL", "Animals", "Every animal in the shelter. Adoption status changes to Adopted only through the adoption workflow.",
                "SELECT animal_ID, name AS `Name`, species AS `Species`, breed AS `Breed`, sex AS `Sex`, "
              + "date_of_birth AS `Date of birth`, estimated_age AS `Est. age at arrival (months)`, color AS `Color`, "
              + "arrival_date AS `Arrival`, rescue_location AS `Rescued in`, adoption_status AS `Status`, "
              + yesNo("good_with_dogs", "Good with dogs") + ", " + yesNo("good_with_cats", "Good with cats")
              + " FROM ANIMAL ORDER BY animal_ID", true, "animal_ID")
            .add(Field.text("name", "Name").required(),
                 Field.choice("species", "Species", SPECIES).required().editable(),
                 Field.text("breed", "Breed"),
                 Field.choice("sex", "Sex", "Male", "Female"),
                 Field.date("date_of_birth", "Date of birth").hint("yyyy-mm-dd (leave empty if unknown)"),
                 Field.integer("estimated_age", "Estimated age at arrival").hint("months (if DOB unknown)"),
                 Field.text("color", "Color"),
                 Field.date("arrival_date", "Arrival date").required(),
                 Field.text("rescue_location", "Rescue location"),
                 Field.choice("adoption_status", "Adoption status", "Available", "On Hold").required(),
                 Field.triBool("good_with_dogs", "Good with dogs"),
                 Field.triBool("good_with_cats", "Good with cats"));
    }

    public static TableSpec adopters() {
        return new TableSpec("ADOPTER", "Adopters", "People who apply to adopt, book meet-and-greets and set alerts.",
                "SELECT adopter_ID, first_Name AS `First name`, last_Name AS `Last name`, phone AS `Phone`, email AS `Email`, "
              + "address AS `Address`, housing_type AS `Housing`, CASE has_pets WHEN 1 THEN 'Yes' ELSE 'No' END AS `Has pets` "
              + "FROM ADOPTER ORDER BY adopter_ID", true, "adopter_ID")
            .add(Field.text("first_Name", "First name").required(),
                 Field.text("last_Name", "Last name").required(),
                 Field.text("phone", "Phone"),
                 Field.text("email", "Email").required(),
                 Field.text("address", "Address"),
                 Field.choice("housing_type", "Housing type", "Apartment", "House").editable(),
                 Field.bool("has_pets", "Has other pets"));
    }

    public static TableSpec applications() {
        TableSpec s = new TableSpec("ADOPTION_APPLICATION", "Applications & Adoptions",
                "Create applications here. Use the workflow buttons to approve (adopt), decline, withdraw or record a return.",
                "SELECT P.application_ID, CONCAT(D.first_Name,' ',D.last_Name) AS `Adopter`, A.name AS `Animal`, "
              + "A.species AS `Species`, P.application_date AS `Applied`, P.status AS `Status`, P.adoption_date AS `Adopted on`, "
              + "P.adoption_fee AS `Fee`, P.return_date AS `Returned on`, P.return_reason AS `Return reason`, P.comments AS `Comments` "
              + "FROM ADOPTION_APPLICATION P, ADOPTER D, ANIMAL A "
              + "WHERE P.adopter_ID=D.adopter_ID AND P.animal_ID=A.animal_ID ORDER BY P.application_ID", true, "application_ID");
        s.add(Field.fk("adopter_ID", "Adopter", ADOPTER_LOOKUP).required(),
              Field.fk("animal_ID", "Animal", ANIMAL_LOOKUP).required(),
              Field.date("application_date", "Application date").required(),
              Field.choice("status", "Status", "Submitted", "Under Review", "Declined", "Withdrawn").required(),
              Field.longText("comments", "Comments"));
        s.beforeSave = v -> {
            if ("Approved".equals(v.get("status")))
                throw new Exception("Use the 'Approve adoption' button to approve an application.");
        };
        return s;
    }

    public static TableSpec meetAndGreets() {
        return new TableSpec("MEET_AND_GREET", "Meet & Greets", "Scheduled visits between adopters and animals.",
                "SELECT M.meeting_ID, M.scheduled_at AS `Scheduled`, A.name AS `Animal`, CONCAT(D.first_Name,' ',D.last_Name) AS `Adopter`, "
              + "M.meeting_type AS `Type`, M.outcome AS `Outcome` FROM MEET_AND_GREET M, ANIMAL A, ADOPTER D "
              + "WHERE M.animal_ID=A.animal_ID AND M.adopter_ID=D.adopter_ID ORDER BY M.scheduled_at", true, "meeting_ID")
            .add(Field.fk("adopter_ID", "Adopter", ADOPTER_LOOKUP).required(),
                 Field.fk("animal_ID", "Animal", ANIMAL_LOOKUP).required(),
                 Field.dateTime("scheduled_at", "Scheduled at").required(),
                 Field.choice("meeting_type", "Meeting type", "Introduction", "Shelter visit", "Home visit").required().editable(),
                 Field.longText("outcome", "Outcome"));
    }

    public static TableSpec bondedPairs() {
        TableSpec s = new TableSpec("BONDED_PAIR", "Bonded Pairs", "Animals that must be placed together. An animal can belong to one pair only.",
                "SELECT B.pair_ID, A1.name AS `First animal`, A2.name AS `Second animal`, A1.species AS `Species`, "
              + "A1.adoption_status AS `First status`, A2.adoption_status AS `Second status`, B.bond_notes AS `Notes` "
              + "FROM BONDED_PAIR B, ANIMAL A1, ANIMAL A2 WHERE B.animal_1_ID=A1.animal_ID AND B.animal_2_ID=A2.animal_ID "
              + "ORDER BY B.pair_ID", true, "pair_ID");
        s.add(Field.fk("animal_1_ID", "First animal", ANIMAL_LOOKUP).required(),
              Field.fk("animal_2_ID", "Second animal", ANIMAL_LOOKUP).required(),
              Field.longText("bond_notes", "Bond notes"));
        s.beforeSave = v -> {
            int a = ((Number) v.get("animal_1_ID")).intValue(), b = ((Number) v.get("animal_2_ID")).intValue();
            if (a == b) throw new Exception("An animal cannot be bonded with itself.");
            if (a > b) { v.put("animal_1_ID", b); v.put("animal_2_ID", a); } // satisfies CHECK (animal_1_ID < animal_2_ID)
        };
        return s;
    }

    public static TableSpec medicalRecords() {
        return new TableSpec("MEDICAL_RECORD", "Medical Records", "Exams, checkups and treatments.",
                "SELECT M.record_ID, A.name AS `Animal`, A.species AS `Species`, M.record_date AS `Date`, M.record_type AS `Type`, "
              + "M.diagnosis AS `Diagnosis`, M.treatment AS `Treatment`, M.notes AS `Notes` "
              + "FROM MEDICAL_RECORD M, ANIMAL A WHERE M.animal_ID=A.animal_ID ORDER BY M.record_date DESC", true, "record_ID")
            .add(Field.fk("animal_ID", "Animal", ANIMAL_LOOKUP).required(),
                 Field.date("record_date", "Record date").required(),
                 Field.choice("record_type", "Record type", "Intake Exam", "Checkup", "Treatment", "Surgery").required().editable(),
                 Field.text("diagnosis", "Diagnosis"),
                 Field.text("treatment", "Treatment"),
                 Field.longText("notes", "Notes"));
    }

    public static TableSpec vaccinations() {
        return new TableSpec("VACCINATION", "Vaccinations", "Vaccines given and their next due dates. The volunteer is optional.",
                "SELECT V.vaccination_ID, A.name AS `Animal`, A.species AS `Species`, V.vaccine_name AS `Vaccine`, "
              + "V.date_given AS `Given`, V.next_due_date AS `Next due`, CONCAT(O.first_Name,' ',O.last_Name) AS `Given by` "
              + "FROM VACCINATION V JOIN ANIMAL A ON V.animal_ID=A.animal_ID LEFT OUTER JOIN VOLUNTEER O ON V.volunteer_ID=O.volunteer_ID "
              + "ORDER BY V.next_due_date", true, "vaccination_ID")
            .add(Field.fk("animal_ID", "Animal", ANIMAL_LOOKUP).required(),
                 Field.fk("volunteer_ID", "Administered by", VOLUNTEER_LOOKUP),
                 Field.choice("vaccine_name", "Vaccine", "Rabies", "FVRCP", "DHPP", "RHDV").required().editable(),
                 Field.date("date_given", "Date given").required(),
                 Field.date("next_due_date", "Next due date"));
    }

    public static TableSpec alerts() {
        return new TableSpec("ADOPTION_ALERT", "Adoption Alerts", "What each adopter is waiting for. Use 'Find matches' to see suitable available animals.",
                "SELECT L.alert_ID, CONCAT(D.first_Name,' ',D.last_Name) AS `Adopter`, COALESCE(L.preferred_species,'Any') AS `Species`, "
              + "COALESCE(L.preferred_age_group,'Any') AS `Age group`, CASE L.requires_dog_friendly WHEN 1 THEN 'Yes' ELSE 'No' END AS `Needs dog-friendly`, "
              + "CASE L.requires_cat_friendly WHEN 1 THEN 'Yes' ELSE 'No' END AS `Needs cat-friendly`, "
              + "CASE L.is_active WHEN 1 THEN 'Active' ELSE 'Inactive' END AS `State` "
              + "FROM ADOPTION_ALERT L, ADOPTER D WHERE L.adopter_ID=D.adopter_ID ORDER BY L.alert_ID", true, "alert_ID")
            .add(Field.fk("adopter_ID", "Adopter", ADOPTER_LOOKUP).required(),
                 Field.choice("preferred_species", "Preferred species", SPECIES).editable(),
                 Field.choice("preferred_age_group", "Preferred age group", "Young", "Adult", "Senior"),
                 Field.bool("requires_dog_friendly", "Must be good with dogs"),
                 Field.bool("requires_cat_friendly", "Must be good with cats"),
                 Field.bool("is_active", "Alert is active"));
    }

    public static TableSpec volunteers() {
        return new TableSpec("VOLUNTEER", "Volunteers", "Shelter volunteers.",
                "SELECT V.volunteer_ID, V.first_Name AS `First name`, V.last_Name AS `Last name`, V.phone AS `Phone`, V.email AS `Email`, "
              + "V.join_date AS `Joined`, V.availability AS `Availability`, COALESCE(H.total_hours,0) AS `Total hours` "
              + "FROM VOLUNTEER V LEFT OUTER JOIN VOLUNTEER_HOURS H ON V.volunteer_ID=H.volunteer_ID ORDER BY V.volunteer_ID", true, "volunteer_ID")
            .add(Field.text("first_Name", "First name").required(),
                 Field.text("last_Name", "Last name").required(),
                 Field.text("phone", "Phone"),
                 Field.text("email", "Email").required(),
                 Field.date("join_date", "Join date").required(),
                 Field.text("availability", "Availability"));
    }

    public static TableSpec activities() {
        return new TableSpec("VOLUNTEER_ACTIVITY", "Activities", "Events and care shifts volunteers can work on.",
                "SELECT T.activity_ID, T.activity_name AS `Activity`, T.activity_date AS `Date`, T.activity_type AS `Type`, "
              + "COUNT(S.volunteer_ID) AS `Volunteers`, COALESCE(SUM(S.hours_worked),0) AS `Hours` "
              + "FROM VOLUNTEER_ACTIVITY T LEFT OUTER JOIN VOLUNTEER_ASSIGNMENT S ON T.activity_ID=S.activity_ID "
              + "GROUP BY T.activity_ID, T.activity_name, T.activity_date, T.activity_type ORDER BY T.activity_date", true, "activity_ID")
            .add(Field.text("activity_name", "Activity name").required(),
                 Field.date("activity_date", "Date").required(),
                 Field.choice("activity_type", "Type", "Event", "Care").required().editable());
    }

    public static TableSpec assignments() {
        return new TableSpec("VOLUNTEER_ASSIGNMENT", "Volunteer Hours", "Who worked on which activity, and for how long (composite key: volunteer + activity).",
                "SELECT S.volunteer_ID, S.activity_ID, CONCAT(V.first_Name,' ',V.last_Name) AS `Volunteer`, "
              + "T.activity_name AS `Activity`, T.activity_date AS `Date`, S.hours_worked AS `Hours` "
              + "FROM VOLUNTEER_ASSIGNMENT S, VOLUNTEER V, VOLUNTEER_ACTIVITY T "
              + "WHERE S.volunteer_ID=V.volunteer_ID AND S.activity_ID=T.activity_ID ORDER BY T.activity_date, V.first_Name", false,
                "volunteer_ID", "activity_ID")
            .add(Field.fk("volunteer_ID", "Volunteer", VOLUNTEER_LOOKUP).pk(),
                 Field.fk("activity_ID", "Activity", ACTIVITY_LOOKUP).pk(),
                 Field.decimal("hours_worked", "Hours worked").required());
    }
}
