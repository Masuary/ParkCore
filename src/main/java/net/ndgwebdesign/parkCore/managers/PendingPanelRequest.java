package net.ndgwebdesign.parkCore.managers;

public class PendingPanelRequest {

    private final String attractionName;

    public PendingPanelRequest(String attractionName) {
        this.attractionName = attractionName;
    }

    public String getAttractionName() {
        return attractionName;
    }
}
