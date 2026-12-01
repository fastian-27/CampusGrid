package com.campusgrid.model;

public class Booking {
    private int bookingId;
    private int roomId;
    private int instructorId;
    private int cohortId;
    private int courseId;
    private String day;       // MON, TUE, WED, THU, FRI, SAT
    private String startTime; // HH:mm
    private String endTime;   // HH:mm
    private boolean requiresSmartboard;

    public Booking(int roomId, int instructorId, int cohortId, int courseId,
                   String day, String startTime, String endTime, boolean requiresSmartboard) {
        this.roomId = roomId;
        this.instructorId = instructorId;
        this.cohortId = cohortId;
        this.courseId = courseId;
        this.day = day;
        this.startTime = startTime;
        this.endTime = endTime;
        this.requiresSmartboard = requiresSmartboard;
    }

    public int getBookingId() { return bookingId; }
    public void setBookingId(int bookingId) { this.bookingId = bookingId; }
    public int getRoomId() { return roomId; }
    public int getInstructorId() { return instructorId; }
    public int getCohortId() { return cohortId; }
    public int getCourseId() { return courseId; }
    public String getDay() { return day; }
    public String getStartTime() { return startTime; }
    public String getEndTime() { return endTime; }
    public boolean isRequiresSmartboard() { return requiresSmartboard; }
}