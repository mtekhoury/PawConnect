package pawconnect.logic;

import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDate;

import pawconnect.db.Database;
import pawconnect.db.QueryResult;

/**
 * Adoption workflow. Each operation is a single transaction that keeps
 * ADOPTION_APPLICATION and ANIMAL.adoption_status consistent (see the integrity audits in the SQL script).
 * SELECT ... FOR UPDATE locks the animal row so two staff members cannot adopt out the same animal at once.
 */
public final class AdoptionService {

    private AdoptionService() { }

    /** Thrown when a business rule (checked in Java, before the DB constraints) is not met. */
    public static class RuleException extends Exception {
        public RuleException(String msg) { super(msg); }
    }

    /** Returns "Name (notes)" of the bonded partner of an animal, or null if it has none. */
    public static String bondedPartner(int animalId) throws SQLException {
        QueryResult r = Database.query(
                "SELECT A.name, A.adoption_status, B.bond_notes FROM BONDED_PAIR B, ANIMAL A "
              + "WHERE (B.animal_1_ID=? AND A.animal_ID=B.animal_2_ID) OR (B.animal_2_ID=? AND A.animal_ID=B.animal_1_ID)",
                animalId, animalId);
        if (r.isEmpty()) return null;
        Object notes = r.get(0, "bond_notes");
        return r.get(0, "name") + " [" + r.get(0, "adoption_status") + "]"
                + (notes == null ? "" : " - " + notes);
    }

    public static void approve(int applicationId, LocalDate adoptionDate, BigDecimal fee,
                               boolean declineOtherOpenApplications) throws Exception {
        Database.inTransaction(c -> {
            int animalId;
            LocalDate applicationDate;
            String status;
            try (PreparedStatement ps = c.prepareStatement(
                    "SELECT animal_ID, application_date, status FROM ADOPTION_APPLICATION WHERE application_ID=? FOR UPDATE")) {
                ps.setInt(1, applicationId);
                try (ResultSet rs = ps.executeQuery()) {
                    if (!rs.next()) throw new RuleException("Application #" + applicationId + " does not exist.");
                    animalId = rs.getInt(1);
                    applicationDate = rs.getDate(2).toLocalDate();
                    status = rs.getString(3);
                }
            }
            if (!status.equals("Submitted") && !status.equals("Under Review"))
                throw new RuleException("Only Submitted or Under Review applications can be approved (this one is " + status + ").");
            if (adoptionDate.isBefore(applicationDate))
                throw new RuleException("Adoption date cannot be before the application date (" + applicationDate + ").");
            if (fee != null && fee.signum() < 0)
                throw new RuleException("Adoption fee cannot be negative.");

            String animalStatus;
            try (PreparedStatement ps = c.prepareStatement(
                    "SELECT adoption_status FROM ANIMAL WHERE animal_ID=? FOR UPDATE")) {
                ps.setInt(1, animalId);
                try (ResultSet rs = ps.executeQuery()) {
                    rs.next();
                    animalStatus = rs.getString(1);
                }
            }
            if (animalStatus.equals("Adopted"))
                throw new RuleException("This animal has already been adopted.");
            if (count(c, "SELECT COUNT(*) FROM ACTIVE_ADOPTIONS WHERE animal_ID=?", animalId) > 0)
                throw new RuleException("This animal already has an active adoption.");

            exec(c, "UPDATE ADOPTION_APPLICATION SET status='Approved', adoption_date=?, adoption_fee=? WHERE application_ID=?",
                    java.sql.Date.valueOf(adoptionDate), fee, applicationId);
            exec(c, "UPDATE ANIMAL SET adoption_status='Adopted' WHERE animal_ID=?", animalId);
            if (declineOtherOpenApplications) {
                exec(c, "UPDATE ADOPTION_APPLICATION SET status='Declined', "
                      + "comments=CONCAT_WS(' | ', comments, 'Animal adopted by another applicant') "
                      + "WHERE animal_ID=? AND application_ID<>? AND status IN ('Submitted','Under Review')",
                        animalId, applicationId);
            }
            return null;
        });
    }

    public static void recordReturn(int applicationId, LocalDate returnDate, String reason) throws Exception {
        Database.inTransaction(c -> {
            int animalId;
            LocalDate adoptionDate;
            try (PreparedStatement ps = c.prepareStatement(
                    "SELECT animal_ID, adoption_date, return_date FROM ADOPTION_APPLICATION WHERE application_ID=? FOR UPDATE")) {
                ps.setInt(1, applicationId);
                try (ResultSet rs = ps.executeQuery()) {
                    if (!rs.next()) throw new RuleException("Application #" + applicationId + " does not exist.");
                    animalId = rs.getInt(1);
                    java.sql.Date ad = rs.getDate(2);
                    if (ad == null) throw new RuleException("This application has no adoption to return.");
                    if (rs.getDate(3) != null) throw new RuleException("A return was already recorded for this adoption.");
                    adoptionDate = ad.toLocalDate();
                }
            }
            if (returnDate.isBefore(adoptionDate))
                throw new RuleException("Return date cannot be before the adoption date (" + adoptionDate + ").");
            exec(c, "UPDATE ADOPTION_APPLICATION SET return_date=?, return_reason=? WHERE application_ID=?",
                    java.sql.Date.valueOf(returnDate), reason == null || reason.isBlank() ? null : reason.trim(), applicationId);
            exec(c, "UPDATE ANIMAL SET adoption_status='Available' WHERE animal_ID=?", animalId);
            return null;
        });
    }

    /** Moves an open application to Under Review, Declined or Withdrawn. */
    public static void setStatus(int applicationId, String newStatus) throws Exception {
        Database.inTransaction(c -> {
            String status = null;
            try (PreparedStatement ps = c.prepareStatement(
                    "SELECT status FROM ADOPTION_APPLICATION WHERE application_ID=? FOR UPDATE")) {
                ps.setInt(1, applicationId);
                try (ResultSet rs = ps.executeQuery()) { if (rs.next()) status = rs.getString(1); }
            }
            if (status == null) throw new RuleException("Application #" + applicationId + " does not exist.");
            if (status.equals("Approved"))
                throw new RuleException("Approved applications cannot change status. Record a return instead.");
            exec(c, "UPDATE ADOPTION_APPLICATION SET status=? WHERE application_ID=?", newStatus, applicationId);
            return null;
        });
    }

    private static int count(Connection c, String sql, Object... p) throws SQLException {
        try (PreparedStatement ps = c.prepareStatement(sql)) {
            for (int i = 0; i < p.length; i++) ps.setObject(i + 1, p[i]);
            try (ResultSet rs = ps.executeQuery()) { rs.next(); return rs.getInt(1); }
        }
    }

    private static void exec(Connection c, String sql, Object... p) throws SQLException {
        try (PreparedStatement ps = c.prepareStatement(sql)) {
            for (int i = 0; i < p.length; i++) {
                if (p[i] == null) ps.setNull(i + 1, java.sql.Types.NULL);
                else ps.setObject(i + 1, p[i]);
            }
            ps.executeUpdate();
        }
    }
}
