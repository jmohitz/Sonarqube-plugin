package org.sonarsource.plugins.secai.reporting;

public class Parameter {

    private final Location location;
    private final String value;
    private final int index;

    private String jimpleVar = null;

    private Location secondaryLoc = null;

    public Parameter(Location location, String value, int index) {
        this.location = location;
        this.value = value;
        this.index = index;
    }

    public void addJimpleVar(String jimpleVar) {
        this.jimpleVar = jimpleVar;
    }

    public String getJimpleVar() {
        return jimpleVar;
    }

    public boolean isVariable() {
        return value.matches("[\\w&&\\D]\\w*");
    }

    public void addSecondaryLoc(Location location) {
        secondaryLoc = location;
    }

    public Location getSecondaryLoc() {
        return secondaryLoc;
    }

    public Location getLocation() {
        return location;
    }

    public String getValue() {
        return value;
    }

    public int getIndex() {
        return index;
    }

    @Override
    public String toString() {
        return "Parameter{" +
                "location=" + location +
                ", value='" + value + '\'' +
                ", index=" + index +
                '}';
    }
}
