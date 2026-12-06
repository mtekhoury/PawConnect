package pawconnect.ui.crud;

/** Describes one column of a table as it appears in a data-entry form. */
public final class Field {

    public enum Kind { TEXT, LONGTEXT, INT, DECIMAL, DATE, DATETIME, BOOL, TRIBOOL, CHOICE, FK }

    public final String column;
    public final String label;
    public final Kind kind;
    public boolean required;
    public boolean pk;              // part of a composite primary key typed by the user
    public boolean editableChoice;  // CHOICE combo that also accepts free text
    public String[] options = new String[0];
    public String lookupSql;        // FK: SELECT id, label ...
    public String hint;

    private Field(String column, String label, Kind kind) {
        this.column = column;
        this.label = label;
        this.kind = kind;
    }

    public static Field text(String col, String label)     { return new Field(col, label, Kind.TEXT); }
    public static Field longText(String col, String label) { return new Field(col, label, Kind.LONGTEXT); }
    public static Field integer(String col, String label)  { return new Field(col, label, Kind.INT); }
    public static Field decimal(String col, String label)  { return new Field(col, label, Kind.DECIMAL); }
    public static Field date(String col, String label)     { Field f = new Field(col, label, Kind.DATE); f.hint = "yyyy-mm-dd"; return f; }
    public static Field dateTime(String col, String label) { Field f = new Field(col, label, Kind.DATETIME); f.hint = "yyyy-mm-dd hh:mm"; return f; }
    public static Field bool(String col, String label)     { return new Field(col, label, Kind.BOOL); }
    public static Field triBool(String col, String label)  { return new Field(col, label, Kind.TRIBOOL); }

    public static Field choice(String col, String label, String... options) {
        Field f = new Field(col, label, Kind.CHOICE);
        f.options = options;
        return f;
    }

    public static Field fk(String col, String label, String lookupSql) {
        Field f = new Field(col, label, Kind.FK);
        f.lookupSql = lookupSql;
        return f;
    }

    public Field required()       { this.required = true; return this; }
    public Field pk()             { this.pk = true; this.required = true; return this; }
    public Field editable()       { this.editableChoice = true; return this; }
    public Field hint(String h)   { this.hint = h; return this; }
}
