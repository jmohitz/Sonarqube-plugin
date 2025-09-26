package org.sonarsource.plugins.secai.features.ai;

public enum AIModel {
    CUSTOM ("Custom"),
    CHATGPT ("ChatGPT 4");

    private final String displayName;
    AIModel(String displayName) {
        this.displayName = displayName;
    }

    public String displayName() {
        return displayName;
    }

    public static AIModel getByDisplayName(String displayName) {
        for (AIModel model : AIModel.values()) {
            if (model.displayName().equals(displayName)) {
                return model;
            }
        }
        return null;
    }
}
