package pawconnect.ui.crud;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * Metadata for one base table: how to list it, which columns form the key, and which fields the form edits.
 * Only the fields listed here are written by INSERT/UPDATE.
 */
public final class TableSpec {

    /** Optional validation/normalisation run before saving; throw to block the save. */
    public interface BeforeSave { void apply(Map<String, Object> values) throws Exception; }

    public final String table;
    public final String title;
    public final String subtitle;
    public final String[] pkColumns;
    public final boolean autoId;     // single INT key computed as MAX+1
    public final String listSql;     // must return the key columns under their real names
    public final List<Field> fields = new ArrayList<>();
    public BeforeSave beforeSave;
    public boolean allowInsert = true, allowEdit = true, allowDelete = true;

    public TableSpec(String table, String title, String subtitle, String listSql, boolean autoId, String... pkColumns) {
        this.table = table;
        this.title = title;
        this.subtitle = subtitle;
        this.listSql = listSql;
        this.autoId = autoId;
        this.pkColumns = pkColumns;
    }

    public TableSpec add(Field... f) {
        for (Field x : f) fields.add(x);
        return this;
    }
}
