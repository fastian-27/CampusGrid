package com.campusgrid.model;

public class FilterCriteria {
    private Integer buildingId;
    private String roomType;
    private Integer instructorId;
    private Integer cohortId;
    private String day;

    public Integer getBuildingId() { return buildingId; }
    public void setBuildingId(Integer buildingId) { this.buildingId = buildingId; }
    public String getRoomType() { return roomType; }
    public void setRoomType(String roomType) { this.roomType = roomType; }
    public Integer getInstructorId() { return instructorId; }
    public void setInstructorId(Integer instructorId) { this.instructorId = instructorId; }
    public Integer getCohortId() { return cohortId; }
    public void setCohortId(Integer cohortId) { this.cohortId = cohortId; }
    public String getDay() { return day; }
    public void setDay(String day) { this.day = day; }
}