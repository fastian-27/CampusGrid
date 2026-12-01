package com.campusgrid.model;

public class EquipmentRequestDetail {
    private final int requestId;
    private final int bookingId;
    private final int equipmentId;
    private final String equipmentName;
    private final int requestedQty;
    private final String status;
    private final String requestedByUsername;
    private final String courseTitle;
    private final String roomName;
    private final String day;
    private final String startTime;
    private final String endTime;

    public EquipmentRequestDetail(int requestId, int bookingId, int equipmentId, String equipmentName,
                                  int requestedQty, String status, String requestedByUsername,
                                  String courseTitle, String roomName, String day,
                                  String startTime, String endTime) {
        this.requestId = requestId;
        this.bookingId = bookingId;
        this.equipmentId = equipmentId;
        this.equipmentName = equipmentName;
        this.requestedQty = requestedQty;
        this.status = status;
        this.requestedByUsername = requestedByUsername;
        this.courseTitle = courseTitle;
        this.roomName = roomName;
        this.day = day;
        this.startTime = startTime;
        this.endTime = endTime;
    }

    public int getRequestId() { return requestId; }
    public int getBookingId() { return bookingId; }
    public int getEquipmentId() { return equipmentId; }
    public String getEquipmentName() { return equipmentName; }
    public int getRequestedQty() { return requestedQty; }
    public String getStatus() { return status; }
    public String getRequestedByUsername() { return requestedByUsername; }
    public String getCourseTitle() { return courseTitle; }
    public String getRoomName() { return roomName; }
    public String getDay() { return day; }
    public String getStartTime() { return startTime; }
    public String getEndTime() { return endTime; }
}