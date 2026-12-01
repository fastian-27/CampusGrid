package com.campusgrid.model;

public class BookingDetail {
    private final int bookingId;
    private final String buildingName;
    private final String roomName;
    private final String roomType;
    private final String courseTitle;
    private final String courseType;
    private final String department;
    private final String instructorName;
    private final String cohortName;
    private final int studentCount;
    private final String day;
    private final String startTime;
    private final String endTime;

    public BookingDetail(int bookingId, String buildingName, String roomName, String roomType,
                         String courseTitle, String courseType, String department,
                         String instructorName, String cohortName, int studentCount,
                         String day, String startTime, String endTime) {
        this.bookingId = bookingId;
        this.buildingName = buildingName;
        this.roomName = roomName;
        this.roomType = roomType;
        this.courseTitle = courseTitle;
        this.courseType = courseType;
        this.department = department;
        this.instructorName = instructorName;
        this.cohortName = cohortName;
        this.studentCount = studentCount;
        this.day = day;
        this.startTime = startTime;
        this.endTime = endTime;
    }

    public int getBookingId() { return bookingId; }
    public String getBuildingName() { return buildingName; }
    public String getRoomName() { return roomName; }
    public String getRoomType() { return roomType; }
    public String getCourseTitle() { return courseTitle; }
    public String getCourseType() { return courseType; }
    public String getDepartment() { return department; }
    public String getInstructorName() { return instructorName; }
    public String getCohortName() { return cohortName; }
    public int getStudentCount() { return studentCount; }
    public String getDay() { return day; }
    public String getStartTime() { return startTime; }
    public String getEndTime() { return endTime; }
}